package com.seba.mysqlcli.engine.parser

import com.seba.mysqlcli.engine.executor.MysqlErrors
import com.seba.mysqlcli.engine.lexer.Token
import com.seba.mysqlcli.engine.lexer.TokenType
import com.seba.mysqlcli.engine.metadata.ColumnMeta
import com.seba.mysqlcli.engine.metadata.SchemaCatalog

data class SelectColumnPlan(
    val header: String,
    val sqlExpr: String,
    val isDivisionOrAvg: Boolean,
    val isLikelyNumeric: Boolean,
    val isWildcard: Boolean = false
)

data class RewrittenSelect(
    val sql: String,
    val tableName: String?, // null for constant queries like SELECT VERSION();
    val columnPlans: List<SelectColumnPlan>,
    val requiresActiveDb: Boolean
)

/**
 * Rewrites MySQL 5.6 `SELECT` queries into exact SQLite SQL while preserving:
 * - `SELECT DISTINCT(col)` and `SELECT DISTINCT col1, col2`
 * - `SELECT ALL col`
 * - Exact expression column headers (`TotalMarks/500*100`, `AS "BONUS"`)
 * - Floating-point division rewriting (`/` -> `CAST(lhs AS REAL) / rhs`)
 * - Case-insensitive column & table lookup with preserved display casing
 * - Multi-column `ORDER BY col1 DESC, col2 ASC`
 */
object DqlRewriter {

    private val CLAUSE_KEYWORDS = setOf("FROM", "WHERE", "GROUP", "HAVING", "ORDER", "LIMIT")

    fun rewrite(
        tokens: List<Token>,
        activeDatabase: String?,
        resolveTable: (String) -> String?,
        getColumns: (String) -> List<ColumnMeta>
    ): RewrittenSelect? {
        if (tokens.isEmpty() || !tokens[0].isKeyword("SELECT")) return null
        val cur = TokenCursor(tokens)
        cur.expectKeyword("SELECT")

        // Handle DISTINCT / ALL modifiers
        var distinct = false
        if (cur.matchKeyword("DISTINCT") || cur.matchKeyword("DISTINCTROW")) {
            distinct = true
        } else {
            cur.matchKeyword("ALL")
        }

        // Read select list up to top-level FROM/WHERE/GROUP/HAVING/ORDER/LIMIT
        val selectListTokens = cur.readSliceUntilTopLevel { tok ->
            tok.type == TokenType.WORD && tok.value.uppercase() in CLAUSE_KEYWORDS
        }
        if (selectListTokens.isEmpty()) {
            throw MysqlErrors.syntaxError("", "Missing select expression after SELECT.")
        }

        // Parse FROM table first so we can resolve display column casing
        var rawTableName: String? = null
        var resolvedTable: String? = null
        var tableAlias: String? = null
        var tableCols: List<ColumnMeta> = emptyList()
        var fromSql = ""

        if (cur.matchKeyword("FROM")) {
            if (activeDatabase == null) {
                throw MysqlErrors.noDatabaseSelected()
            }
            rawTableName = cur.readIdentifier(context = "table name")
            resolvedTable = resolveTable(rawTableName)
                ?: throw MysqlErrors.tableNotFound(activeDatabase, rawTableName)
            tableCols = getColumns(resolvedTable)

            // Optional alias before clause keyword
            val nextTok = cur.peek()
            if (nextTok != null &&
                nextTok.type == TokenType.WORD &&
                nextTok.value.uppercase() !in CLAUSE_KEYWORDS &&
                !nextTok.isSymbol(",")
            ) {
                if (cur.matchKeyword("AS")) {
                    tableAlias = cur.readIdentifier(context = "table alias")
                } else {
                    tableAlias = cur.readIdentifier(context = "table alias")
                }
            }
            fromSql = if (tableAlias != null) {
                " FROM ${SchemaCatalog.quoteIdent(resolvedTable)} AS ${SchemaCatalog.quoteIdent(tableAlias)}"
            } else {
                " FROM ${SchemaCatalog.quoteIdent(resolvedTable)}"
            }
        }

        val colMap = tableCols.associate { it.colName.lowercase() to it.colName }
        val colMetaMap = tableCols.associateBy { it.colName.lowercase() }

        // Parse select items
        val rawItems = splitTopLevelComma(selectListTokens)
        val columnPlans = mutableListOf<SelectColumnPlan>()
        val sqlSelectItems = mutableListOf<String>()

        for ((idx, itemTokens) in rawItems.withIndex()) {
            if (itemTokens.isEmpty()) continue
            var exprTokens = itemTokens
            // Special SEBA textbook syntax: SELECT DISTINCT(col) FROM tbl;
            // Unwrap outer parentheses on the first item if DISTINCT was used.
            var unwrapDistinctParens = false
            if (distinct && idx == 0 && exprTokens.size >= 3 &&
                exprTokens.first().isSymbol("(") && exprTokens.last().isSymbol(")")
            ) {
                // Verify matching outer parens
                var depth = 0
                var matchesEnd = true
                for (i in 0 until exprTokens.size - 1) {
                    if (exprTokens[i].isSymbol("(")) depth++
                    else if (exprTokens[i].isSymbol(")")) depth--
                    if (depth == 0) {
                        matchesEnd = false
                        break
                    }
                }
                if (matchesEnd) {
                    exprTokens = exprTokens.subList(1, exprTokens.size - 1)
                    unwrapDistinctParens = true
                }
            }

            // Detect alias: `expr AS alias` or `expr alias`
            val (coreTokens, alias) = extractAlias(exprTokens)

            // Handle wildcard `*` or `tbl.*`
            if (coreTokens.size == 1 && coreTokens[0].isSymbol("*")) {
                sqlSelectItems.add("*")
                if (tableCols.isNotEmpty()) {
                    for (c in tableCols) {
                        columnPlans.add(
                            SelectColumnPlan(
                                header = c.colName,
                                sqlExpr = "*",
                                isDivisionOrAvg = false,
                                isLikelyNumeric = c.typeSpec.isNumeric,
                                isWildcard = true
                            )
                        )
                    }
                } else {
                    columnPlans.add(SelectColumnPlan("*", "*", false, false, true))
                }
                continue
            }

            val rewriter = ExpressionRewriter(activeDatabase, colMap)
            val rewrittenExpr = rewriter.rewrite(coreTokens)
            val header = alias ?: compactExpressionHeader(coreTokens)

            // Determine numeric alignment accurately for simple column refs
            val simpleColMeta = if (coreTokens.size == 1 && coreTokens[0].type in setOf(TokenType.WORD, TokenType.BACKTICK)) {
                colMetaMap[coreTokens[0].value.lowercase()]
            } else null
            val isNumeric = simpleColMeta?.typeSpec?.isNumeric ?: rewriter.isLikelyNumeric

            val finalSqlExpr = if (alias != null) {
                "$rewrittenExpr AS ${SchemaCatalog.quoteIdent(alias)}"
            } else if (unwrapDistinctParens) {
                rewrittenExpr
            } else {
                "$rewrittenExpr AS ${SchemaCatalog.quoteIdent(header)}"
            }

            sqlSelectItems.add(finalSqlExpr)
            columnPlans.add(
                SelectColumnPlan(
                    header = header,
                    sqlExpr = rewrittenExpr,
                    isDivisionOrAvg = rewriter.containsDivisionOrAvg,
                    isLikelyNumeric = isNumeric
                )
            )
        }

        val sql = StringBuilder("SELECT ")
        if (distinct) sql.append("DISTINCT ")
        sql.append(sqlSelectItems.joinToString(", "))
        sql.append(fromSql)

        // WHERE
        if (cur.matchKeyword("WHERE")) {
            val whereTokens = cur.readSliceUntilTopLevel { tok ->
                tok.type == TokenType.WORD && tok.value.uppercase() in setOf("GROUP", "HAVING", "ORDER", "LIMIT")
            }
            val rewriter = ExpressionRewriter(activeDatabase, colMap)
            sql.append(" WHERE ").append(rewriter.rewrite(whereTokens))
        }

        // GROUP BY
        if (cur.matchKeywords("GROUP", "BY")) {
            val groupTokens = cur.readSliceUntilTopLevel { tok ->
                tok.type == TokenType.WORD && tok.value.uppercase() in setOf("HAVING", "ORDER", "LIMIT")
            }
            val groupParts = splitTopLevelComma(groupTokens)
            val rewrittenGroup = groupParts.map {
                ExpressionRewriter(activeDatabase, colMap).rewrite(it)
            }
            sql.append(" GROUP BY ").append(rewrittenGroup.joinToString(", "))
        }

        // HAVING
        if (cur.matchKeyword("HAVING")) {
            val havingTokens = cur.readSliceUntilTopLevel { tok ->
                tok.type == TokenType.WORD && tok.value.uppercase() in setOf("ORDER", "LIMIT")
            }
            val rewriter = ExpressionRewriter(activeDatabase, colMap)
            sql.append(" HAVING ").append(rewriter.rewrite(havingTokens))
        }

        // ORDER BY
        if (cur.matchKeywords("ORDER", "BY")) {
            val orderTokens = cur.readSliceUntilTopLevel { tok ->
                tok.type == TokenType.WORD && tok.value.uppercase() == "LIMIT"
            }
            val orderParts = splitTopLevelComma(orderTokens)
            val rewrittenOrder = orderParts.map { part ->
                val pList = part.toMutableList()
                var direction = ""
                if (pList.isNotEmpty() && (pList.last().isKeyword("ASC") || pList.last().isKeyword("DESC"))) {
                    direction = " " + pList.removeAt(pList.lastIndex).value.uppercase()
                }
                val expr = ExpressionRewriter(activeDatabase, colMap).rewrite(pList)
                "$expr$direction"
            }
            sql.append(" ORDER BY ").append(rewrittenOrder.joinToString(", "))
        }

        // LIMIT
        if (cur.matchKeyword("LIMIT")) {
            val limitParts = mutableListOf<Token>()
            while (cur.hasMore()) limitParts.add(cur.next())
            sql.append(" LIMIT ").append(limitParts.joinToString(" ") { it.raw })
        }

        return RewrittenSelect(
            sql = sql.toString(),
            tableName = resolvedTable,
            columnPlans = columnPlans,
            requiresActiveDb = resolvedTable != null
        )
    }

    private fun extractAlias(tokens: List<Token>): Pair<List<Token>, String?> {
        if (tokens.size < 2) return tokens to null
        // Check explicit `AS alias` at top level
        var depth = 0
        for (i in tokens.indices) {
            val t = tokens[i]
            if (t.isSymbol("(")) depth++
            else if (t.isSymbol(")")) depth--
            else if (depth == 0 && t.isKeyword("AS")) {
                val core = tokens.subList(0, i)
                val aliasTokens = tokens.subList(i + 1, tokens.size)
                if (core.isEmpty() || aliasTokens.isEmpty()) {
                    throw MysqlErrors.syntaxError("AS", "Missing column alias after AS.")
                }
                val aliasTok = aliasTokens.first()
                val alias = aliasTok.value
                return core to alias
            }
        }

        // Implicit alias: last token is WORD/STRING/DOUBLE_QUOTED/BACKTICK preceded by a non-operator
        val last = tokens.last()
        val prev = tokens[tokens.size - 2]
        val lastCanBeAlias = last.type in setOf(TokenType.WORD, TokenType.DOUBLE_QUOTED, TokenType.BACKTICK, TokenType.STRING) &&
            !last.isKeyword("NULL") && !last.isKeyword("TRUE") && !last.isKeyword("FALSE") && !last.isKeyword("END")
        val prevEndsExpr = prev.isSymbol(")") ||
            prev.type in setOf(TokenType.WORD, TokenType.NUMBER, TokenType.STRING, TokenType.DOUBLE_QUOTED, TokenType.BACKTICK)
        val prevIsOperatorWord = prev.type == TokenType.WORD &&
            prev.value.uppercase() in setOf("AND", "OR", "NOT", "IS", "LIKE", "IN", "BETWEEN", "DIV", "MOD", "AS")

        if (lastCanBeAlias && prevEndsExpr && !prevIsOperatorWord) {
            return tokens.subList(0, tokens.size - 1) to last.value
        }
        return tokens to null
    }
}

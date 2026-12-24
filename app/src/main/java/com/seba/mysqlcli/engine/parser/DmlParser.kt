package com.seba.mysqlcli.engine.parser

import com.seba.mysqlcli.engine.executor.MysqlErrors
import com.seba.mysqlcli.engine.lexer.Token
import com.seba.mysqlcli.engine.lexer.TokenType

data class ParsedInsert(
    val tableName: String,
    val columns: List<String>?, // null means positional match against all table columns
    val rows: List<List<List<Token>>> // each row is a list of expression token lists
)

data class ParsedAssignment(
    val columnName: String,
    val exprTokens: List<Token>
)

data class ParsedUpdate(
    val tableName: String,
    val assignments: List<ParsedAssignment>,
    val whereTokens: List<Token>?
)

data class ParsedDelete(
    val tableName: String,
    val whereTokens: List<Token>?
)

object DmlParser {

    fun parseInsert(tokens: List<Token>): ParsedInsert? {
        if (tokens.isEmpty() || !tokens[0].isKeyword("INSERT")) return null
        val cur = TokenCursor(tokens)
        cur.expectKeyword("INSERT")
        cur.matchKeyword("INTO")
        val tableName = cur.readIdentifier(context = "table name")

        val cols = if (cur.peek()?.isSymbol("(") == true) {
            val inside = cur.readBalancedParens()
            val parts = splitTopLevelComma(inside)
            parts.map { part ->
                val tc = TokenCursor(part)
                tc.readIdentifier(context = "column name")
            }
        } else null

        if (!cur.matchKeyword("VALUES") && !cur.matchKeyword("VALUE")) {
            throw MysqlErrors.syntaxError(cur.remainingText(), "Expected VALUES keyword in INSERT statement.")
        }

        val rows = mutableListOf<List<List<Token>>>()
        while (cur.hasMore()) {
            if (cur.peek()?.isSymbol("(") != true) {
                throw MysqlErrors.syntaxError(cur.remainingText(), "Expected '(' before row values.")
            }
            val rowInside = cur.readBalancedParens()
            val valueParts = splitTopLevelComma(rowInside)
            if (valueParts.isEmpty()) {
                throw MysqlErrors.syntaxError("()", "Empty VALUES tuple.")
            }
            rows.add(valueParts)
            if (!cur.matchSymbol(",")) break
        }
        if (cur.hasMore()) {
            throw MysqlErrors.syntaxError(cur.remainingText())
        }
        if (rows.isEmpty()) {
            throw MysqlErrors.syntaxError("", "INSERT requires at least one row of values.")
        }
        return ParsedInsert(tableName, cols, rows)
    }

    fun parseUpdate(tokens: List<Token>): ParsedUpdate? {
        if (tokens.isEmpty() || !tokens[0].isKeyword("UPDATE")) return null
        val cur = TokenCursor(tokens)
        cur.expectKeyword("UPDATE")
        val tableName = cur.readIdentifier(context = "table name")
        cur.expectKeyword("SET")

        val setTokens = cur.readSliceUntilTopLevel { it.isKeyword("WHERE") }
        if (setTokens.isEmpty()) {
            throw MysqlErrors.syntaxError("", "Expected column assignments after SET.")
        }
        val assignmentParts = splitTopLevelComma(setTokens)
        val assignments = assignmentParts.map { part ->
            val ac = TokenCursor(part)
            val colName = ac.readIdentifier(context = "column name")
            ac.expectSymbol("=")
            val exprTokens = mutableListOf<Token>()
            while (ac.hasMore()) exprTokens.add(ac.next())
            if (exprTokens.isEmpty()) {
                throw MysqlErrors.syntaxError("=", "Missing expression after '=' for column '$colName'.")
            }
            ParsedAssignment(colName, exprTokens)
        }

        val whereTokens = if (cur.matchKeyword("WHERE")) {
            val rest = mutableListOf<Token>()
            while (cur.hasMore()) rest.add(cur.next())
            if (rest.isEmpty()) {
                throw MysqlErrors.syntaxError("WHERE", "Missing condition after WHERE.")
            }
            rest
        } else null

        return ParsedUpdate(tableName, assignments, whereTokens)
    }

    fun parseDelete(tokens: List<Token>): ParsedDelete? {
        if (tokens.isEmpty() || !tokens[0].isKeyword("DELETE")) return null
        val cur = TokenCursor(tokens)
        cur.expectKeyword("DELETE")
        cur.expectKeyword("FROM")
        val tableName = cur.readIdentifier(context = "table name")

        val whereTokens = if (cur.matchKeyword("WHERE")) {
            val rest = mutableListOf<Token>()
            while (cur.hasMore()) rest.add(cur.next())
            if (rest.isEmpty()) {
                throw MysqlErrors.syntaxError("WHERE", "Missing condition after WHERE.")
            }
            rest
        } else null

        return ParsedDelete(tableName, whereTokens)
    }
}

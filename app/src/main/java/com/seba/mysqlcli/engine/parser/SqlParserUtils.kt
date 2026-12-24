package com.seba.mysqlcli.engine.parser

import com.seba.mysqlcli.engine.executor.MysqlErrors
import com.seba.mysqlcli.engine.lexer.Token
import com.seba.mysqlcli.engine.lexer.TokenType
import com.seba.mysqlcli.engine.metadata.SchemaCatalog

/**
 * Lightweight token stream cursor for clean recursive-descent SQL parsing.
 */
class TokenCursor(private val tokens: List<Token>) {
    var pos: Int = 0
        private set

    fun hasMore(): Boolean = pos < tokens.size
    fun peek(offset: Int = 0): Token? = tokens.getOrNull(pos + offset)
    fun next(): Token = tokens.getOrNull(pos++)
        ?: throw MysqlErrors.syntaxError("", "Unexpected end of SQL statement.")

    fun remainingText(): String =
        if (pos >= tokens.size) "" else tokens.subList(pos, tokens.size).joinToString(" ") { it.raw }

    fun matchKeyword(kw: String): Boolean {
        val tok = peek() ?: return false
        if (tok.isKeyword(kw)) {
            pos++
            return true
        }
        return false
    }

    fun matchKeywords(vararg kws: String): Boolean {
        for (i in kws.indices) {
            val tok = peek(i) ?: return false
            if (!tok.isKeyword(kws[i])) return false
        }
        pos += kws.size
        return true
    }

    fun expectKeyword(kw: String) {
        if (!matchKeyword(kw)) {
            throw MysqlErrors.syntaxError(remainingText(), "Expected keyword '$kw'.")
        }
    }

    fun matchSymbol(sym: String): Boolean {
        val tok = peek() ?: return false
        if (tok.isSymbol(sym)) {
            pos++
            return true
        }
        return false
    }

    fun expectSymbol(sym: String) {
        if (!matchSymbol(sym)) {
            throw MysqlErrors.syntaxError(remainingText(), "Expected '$sym'.")
        }
    }

    fun readIdentifier(rejectReserved: Boolean = false, context: String = "identifier"): String {
        val tok = peek() ?: throw MysqlErrors.syntaxError("", "Expected $context.")
        return when (tok.type) {
            TokenType.BACKTICK -> {
                pos++
                if (tok.value.isEmpty()) throw MysqlErrors.syntaxError(tok.raw, "Empty identifier.")
                tok.value
            }
            TokenType.WORD -> {
                if (rejectReserved && MysqlReservedWords.isReserved(tok.value)) {
                    throw MysqlErrors.syntaxError(
                        tok.raw,
                        "'${tok.value}' is a reserved SQL keyword. Choose a different $context or wrap it in backticks `${tok.value}`."
                    )
                }
                pos++
                tok.value
            }
            TokenType.NUMBER -> {
                throw MysqlErrors.syntaxError(
                    remainingText(),
                    "An unquoted $context cannot start with a digit ('${tok.raw}')."
                )
            }
            else -> throw MysqlErrors.syntaxError(remainingText(), "Expected valid $context.")
        }
    }

    fun readSliceUntilTopLevel(stopFn: (Token) -> Boolean): List<Token> {
        val out = mutableListOf<Token>()
        var depth = 0
        while (hasMore()) {
            val t = peek()!!
            if (depth == 0 && stopFn(t)) break
            if (t.isSymbol("(")) depth++
            else if (t.isSymbol(")")) {
                if (depth == 0) break
                depth--
            }
            out.add(next())
        }
        return out
    }

    fun readBalancedParens(): List<Token> {
        expectSymbol("(")
        val out = mutableListOf<Token>()
        var depth = 1
        while (hasMore()) {
            val t = next()
            if (t.isSymbol("(")) {
                depth++
                out.add(t)
            } else if (t.isSymbol(")")) {
                depth--
                if (depth == 0) return out
                out.add(t)
            } else {
                out.add(t)
            }
        }
        throw MysqlErrors.syntaxError(remainingText(), "Missing closing parenthesis ')'.")
    }

    /**
     * Parses a MySQL data type specification like `INT`, `VARCHAR(20)`, `FLOAT(3,2)`, `CHAR`, `DATE`.
     */
    fun readDataType(): String {
        val tok = peek() ?: throw MysqlErrors.syntaxError("", "Expected data type.")
        if (tok.type != TokenType.WORD) {
            throw MysqlErrors.syntaxError(remainingText(), "Expected a valid data type.")
        }
        pos++
        val base = tok.value
        return if (peek()?.isSymbol("(") == true) {
            val inside = readBalancedParens()
            val args = inside.joinToString("") { it.raw }
            "$base($args)"
        } else {
            base
        }
    }
}

/**
 * Rewrites MySQL SQL expressions into SQLite-compatible expressions while:
 * 1. Converting `/` into floating-point division `(CAST(lhs AS REAL) / rhs)` so
 *    `TotalMarks / 500 * 100` evaluates to `90.0` instead of `0`.
 * 2. Converting double-quoted string literals (`"Anita"`) to SQLite single-quoted `'Anita'`.
 * 3. Preserving backtick identifiers as double-quoted SQLite identifiers (`"col"`).
 * 4. Mapping MySQL functions (`VERSION()`, `DATABASE()`, `CURDATE()`, `NOW()`, `USER()`).
 * 5. Preserving operator precedence accurately via recursive descent.
 */
class ExpressionRewriter(
    private val activeDatabase: String?,
    private val tableColumnMap: Map<String, String> = emptyMap(), // lowercase -> exact display name
    private val mysqlVersion: String = "5.6.51-log"
) {
    var containsDivisionOrAvg: Boolean = false
        private set

    var isLikelyNumeric: Boolean = false
        private set

    fun rewrite(tokens: List<Token>): String {
        if (tokens.isEmpty()) return ""
        val state = State(tokens)
        val expr = state.parseOr()
        return if (state.hasMore()) {
            // Fallback for uncommon constructs: join remaining tokens cleanly
            val rest = rewriteSimpleTokens(tokens.subList(state.pos, tokens.size))
            "$expr $rest"
        } else {
            expr
        }
    }

    private fun rewriteSimpleTokens(tokens: List<Token>): String {
        return tokens.joinToString(" ") { tok ->
            when (tok.type) {
                TokenType.DOUBLE_QUOTED -> SchemaCatalog.sqlLiteral(tok.value)
                TokenType.BACKTICK -> SchemaCatalog.quoteIdent(tok.value)
                TokenType.STRING -> SchemaCatalog.sqlLiteral(tok.value)
                else -> tok.raw
            }
        }
    }

    private inner class State(private val tokens: List<Token>) {
        var pos = 0

        fun hasMore(): Boolean = pos < tokens.size
        fun peek(offset: Int = 0): Token? = tokens.getOrNull(pos + offset)
        fun next(): Token = tokens[pos++]

        fun parseOr(): String {
            var left = parseAnd()
            while (peek()?.isKeyword("OR") == true) {
                next()
                val right = parseAnd()
                left = "$left OR $right"
            }
            return left
        }

        fun parseAnd(): String {
            var left = parseNot()
            while (peek()?.isKeyword("AND") == true) {
                next()
                val right = parseNot()
                left = "$left AND $right"
            }
            return left
        }

        fun parseNot(): String {
            if (peek()?.isKeyword("NOT") == true) {
                next()
                return "NOT ${parseNot()}"
            }
            return parseComparison()
        }

        fun parseComparison(): String {
            val left = parseAdditive()
            val tok = peek() ?: return left

            // IS [NOT] NULL
            if (tok.isKeyword("IS")) {
                next()
                val notNull = if (peek()?.isKeyword("NOT") == true) {
                    next()
                    "NOT "
                } else ""
                if (peek()?.isKeyword("NULL") == true) {
                    next()
                    return "$left IS ${notNull}NULL"
                }
                return "$left IS $notNull${parseAdditive()}"
            }

            // [NOT] BETWEEN low AND high
            // [NOT] LIKE pattern
            // [NOT] IN (...)
            var negated = false
            if (tok.isKeyword("NOT")) {
                val nx = peek(1)
                if (nx != null && (nx.isKeyword("BETWEEN") || nx.isKeyword("LIKE") || nx.isKeyword("IN"))) {
                    negated = true
                    next()
                }
            }

            val opTok = peek() ?: return left
            val notPrefix = if (negated) "NOT " else ""

            if (opTok.isKeyword("BETWEEN")) {
                next()
                val low = parseAdditive()
                if (peek()?.isKeyword("AND") != true) {
                    throw MysqlErrors.syntaxError(opTok.raw, "BETWEEN requires 'AND', e.g., BETWEEN 350 AND 450.")
                }
                next()
                val high = parseAdditive()
                return "$left ${notPrefix}BETWEEN $low AND $high"
            }

            if (opTok.isKeyword("LIKE")) {
                next()
                val pattern = parseAdditive()
                return "$left ${notPrefix}LIKE $pattern"
            }

            if (opTok.isKeyword("IN")) {
                next()
                if (peek()?.isSymbol("(") != true) {
                    throw MysqlErrors.syntaxError(opTok.raw, "IN requires a parenthesized list, e.g., IN ('A', 'B').")
                }
                next()
                val items = mutableListOf<String>()
                if (peek()?.isSymbol(")") != true) {
                    while (true) {
                        items.add(parseOr())
                        if (peek()?.isSymbol(",") == true) {
                            next()
                        } else break
                    }
                }
                if (peek()?.isSymbol(")") == true) next()
                return "$left ${notPrefix}IN (${items.joinToString(", ")})"
            }

            if (opTok.type == TokenType.SYMBOL && opTok.value in setOf("=", "<>", "!=", "<", ">", "<=", ">=")) {
                next()
                val right = parseAdditive()
                return "$left ${opTok.value} $right"
            }

            return left
        }

        fun parseAdditive(): String {
            var left = parseMultiplicative()
            while (true) {
                val tok = peek() ?: break
                if (tok.isSymbol("+") || tok.isSymbol("-")) {
                    next()
                    val right = parseMultiplicative()
                    isLikelyNumeric = true
                    left = "$left ${tok.value} $right"
                } else break
            }
            return left
        }

        fun parseMultiplicative(): String {
            var left = parseUnary()
            while (true) {
                val tok = peek() ?: break
                when {
                    tok.isSymbol("*") -> {
                        next()
                        val right = parseUnary()
                        isLikelyNumeric = true
                        left = "$left * $right"
                    }
                    tok.isSymbol("/") -> {
                        next()
                        val right = parseUnary()
                        containsDivisionOrAvg = true
                        isLikelyNumeric = true
                        // Critical MySQL 5.6 floating-point division fix!
                        left = "(CAST($left AS REAL) / $right)"
                    }
                    tok.isSymbol("%") -> {
                        next()
                        val right = parseUnary()
                        isLikelyNumeric = true
                        left = "$left % $right"
                    }
                    tok.isKeyword("DIV") -> {
                        next()
                        val right = parseUnary()
                        isLikelyNumeric = true
                        left = "(CAST($left AS INTEGER) / CAST($right AS INTEGER))"
                    }
                    tok.isKeyword("MOD") -> {
                        next()
                        val right = parseUnary()
                        isLikelyNumeric = true
                        left = "$left % $right"
                    }
                    else -> break
                }
            }
            return left
        }

        fun parseUnary(): String {
            val tok = peek() ?: return ""
            if (tok.isSymbol("-")) {
                next()
                isLikelyNumeric = true
                return "-${parseUnary()}"
            }
            if (tok.isSymbol("+")) {
                next()
                isLikelyNumeric = true
                return "+${parseUnary()}"
            }
            return parsePrimary()
        }

        fun parsePrimary(): String {
            val tok = peek() ?: return ""
            return when (tok.type) {
                TokenType.NUMBER -> {
                    next()
                    isLikelyNumeric = true
                    tok.value
                }
                TokenType.STRING -> {
                    next()
                    SchemaCatalog.sqlLiteral(tok.value)
                }
                TokenType.DOUBLE_QUOTED -> {
                    next()
                    SchemaCatalog.sqlLiteral(tok.value)
                }
                TokenType.BACKTICK -> {
                    next()
                    val resolved = tableColumnMap[tok.value.lowercase()] ?: tok.value
                    SchemaCatalog.quoteIdent(resolved)
                }
                TokenType.SYMBOL -> {
                    if (tok.isSymbol("(")) {
                        next()
                        // Support parenthesized subquery if starts with SELECT
                        if (peek()?.isKeyword("SELECT") == true) {
                            val subTokens = mutableListOf<Token>()
                            var depth = 1
                            while (hasMore()) {
                                val t = next()
                                if (t.isSymbol("(")) depth++
                                else if (t.isSymbol(")")) {
                                    depth--
                                    if (depth == 0) break
                                }
                                subTokens.add(t)
                            }
                            return "(${rewriteSimpleTokens(subTokens)})"
                        }
                        val inner = parseOr()
                        if (peek()?.isSymbol(")") == true) next()
                        "($inner)"
                    } else if (tok.isSymbol("*")) {
                        next()
                        "*"
                    } else {
                        next()
                        tok.raw
                    }
                }
                TokenType.WORD -> {
                    next()
                    // Function call
                    if (peek()?.isSymbol("(") == true) {
                        next()
                        val upper = tok.value.uppercase()
                        // Handle COUNT(*), DISTINCT inside aggregate, etc.
                        val args = parseFunctionArgs()
                        rewriteFunction(upper, args)
                    } else {
                        // Literals NULL/TRUE/FALSE
                        val upper = tok.value.uppercase()
                        when (upper) {
                            "NULL" -> "NULL"
                            "TRUE" -> "1"
                            "FALSE" -> "0"
                            else -> {
                                // Check table.col qualification
                                if (peek()?.isSymbol(".") == true && peek(1) != null) {
                                    next() // '.'
                                    val colTok = next()
                                    if (colTok.isSymbol("*")) {
                                        "${SchemaCatalog.quoteIdent(tok.value)}.*"
                                    } else {
                                        val resolvedCol = tableColumnMap[colTok.value.lowercase()] ?: colTok.value
                                        "${SchemaCatalog.quoteIdent(tok.value)}.${SchemaCatalog.quoteIdent(resolvedCol)}"
                                    }
                                } else {
                                    val resolved = tableColumnMap[tok.value.lowercase()] ?: tok.value
                                    SchemaCatalog.quoteIdent(resolved)
                                }
                            }
                        }
                    }
                }
                else -> {
                    next()
                    tok.raw
                }
            }
        }

        private fun parseFunctionArgs(): List<String> {
            val args = mutableListOf<String>()
            if (peek()?.isSymbol(")") == true) {
                next()
                return args
            }
            while (hasMore()) {
                val argPrefix = if (peek()?.isKeyword("DISTINCT") == true) {
                    next()
                    "DISTINCT "
                } else ""
                val arg = parseOr()
                args.add(argPrefix + arg)
                if (peek()?.isSymbol(",") == true) {
                    next()
                } else {
                    break
                }
            }
            if (peek()?.isSymbol(")") == true) next()
            return args
        }

        private fun rewriteFunction(upperName: String, args: List<String>): String {
            return when (upperName) {
                "VERSION" -> SchemaCatalog.sqlLiteral(mysqlVersion)
                "DATABASE" -> activeDatabase?.let { SchemaCatalog.sqlLiteral(it) } ?: "NULL"
                "USER", "CURRENT_USER" -> SchemaCatalog.sqlLiteral("root@localhost")
                "CURDATE", "CURRENT_DATE" -> "date('now', 'localtime')"
                "NOW", "SYSDATE" -> "datetime('now', 'localtime')"
                "AVG" -> {
                    containsDivisionOrAvg = true
                    isLikelyNumeric = true
                    "AVG(${args.joinToString(", ")})"
                }
                "SUM", "COUNT" -> {
                    isLikelyNumeric = true
                    "$upperName(${args.joinToString(", ")})"
                }
                "UCASE" -> "UPPER(${args.joinToString(", ")})"
                "LCASE" -> "LOWER(${args.joinToString(", ")})"
                "LEN" -> "LENGTH(${args.joinToString(", ")})"
                "MID" -> "SUBSTR(${args.joinToString(", ")})"
                "IFNULL" -> "COALESCE(${args.joinToString(", ")})"
                "POWER", "POW" -> {
                    // Pure fallback using SQLite math or simple multiply if not present
                    isLikelyNumeric = true
                    "$upperName(${args.joinToString(", ")})"
                }
                else -> "$upperName(${args.joinToString(", ")})"
            }
        }
    }
}

/**
 * Splits a token list by top-level commas, respecting nested parentheses.
 */
fun splitTopLevelComma(tokens: List<Token>): List<List<Token>> {
    val result = mutableListOf<List<Token>>()
    val current = mutableListOf<Token>()
    var depth = 0
    for (tok in tokens) {
        if (tok.isSymbol("(")) {
            depth++
            current.add(tok)
        } else if (tok.isSymbol(")")) {
            depth--
            current.add(tok)
        } else if (tok.isSymbol(",") && depth == 0) {
            result.add(current.toList())
            current.clear()
        } else {
            current.add(tok)
        }
    }
    if (current.isNotEmpty()) {
        result.add(current.toList())
    }
    return result
}

/**
 * Joins tokens compactly to match MySQL 5.6 unaliased expression headers
 * (e.g. `TotalMarks/500*100`, `COUNT(*)`, `Salary+500`).
 */
fun compactExpressionHeader(tokens: List<Token>): String {
    if (tokens.isEmpty()) return ""
    val sb = StringBuilder()
    for (i in tokens.indices) {
        val t = tokens[i]
        val prev = if (i > 0) tokens[i - 1] else null
        val needSpace = prev != null &&
            prev.type == TokenType.WORD &&
            (t.type == TokenType.WORD || t.type == TokenType.NUMBER || t.type == TokenType.STRING || t.type == TokenType.DOUBLE_QUOTED)
        if (needSpace) sb.append(' ')
        sb.append(t.raw)
    }
    return sb.toString()
}

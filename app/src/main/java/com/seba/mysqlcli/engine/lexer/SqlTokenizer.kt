package com.seba.mysqlcli.engine.lexer

enum class TokenType {
    WORD,
    STRING,        // 'single quoted'
    DOUBLE_QUOTED, // "double quoted" (string literal in values/WHERE, alias after AS)
    BACKTICK,      // `backtick quoted`
    NUMBER,
    SYMBOL,        // <=, >=, <>, !=, =, <, >, +, -, *, /, %, (, ), ,, ;, ., :
    CLIENT_CMD     // \g, \G, \c, \h, \q
}

data class Token(
    val type: TokenType,
    val value: String,      // unquoted/unescaped value
    val raw: String,        // original slice (with quotes normalized)
    val start: Int,
    val end: Int
) {
    fun isKeyword(kw: String): Boolean =
        type == TokenType.WORD && value.equals(kw, ignoreCase = true)

    fun isSymbol(sym: String): Boolean =
        type == TokenType.SYMBOL && value == sym
}

data class SplitResult(
    val statements: List<String>,
    val remainingBuffer: String,
    val hasUnterminatedQuoteOrComment: Boolean,
    val cancelled: Boolean = false,
    val quitRequested: Boolean = false,
    val helpRequested: Boolean = false,
    val clearRequested: Boolean = false,
    val loadPreset: String? = null
)

/**
 * Full state-machine SQL lexer & multi-statement splitter replicating MySQL 5.6 CLI rules:
 * - Smart-quote auto-normalization (‘’ -> ', “” -> ")
 * - Single-quoted strings with '' and \' escaping
 * - Double-quoted strings with "" and \" escaping
 * - Backtick-quoted identifiers with `` escaping
 * - Comments: -- line comments, # line comments, and block comments
 * - Multi-statement `;`, `\g`, `\G` splitting outside quotes/comments
 * - Client commands: `\c`, `\h`, `help`, `\q`, `quit`, `exit`, `clear`, `\load <preset>`
 */
object SqlTokenizer {

    fun normalizeSmartQuotes(input: String): String {
        if (input.indexOf('\u2018') == -1 &&
            input.indexOf('\u2019') == -1 &&
            input.indexOf('\u201C') == -1 &&
            input.indexOf('\u201D') == -1
        ) {
            return input
        }
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                '\u2018', '\u2019' -> sb.append('\'')
                '\u201C', '\u201D' -> sb.append('"')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    /**
     * Splits raw user input (possibly containing multiple statements, comments,
     * quotes with embedded semicolons, or client commands like `\c`, `\g`, `\load`).
     */
    fun splitStatements(rawInput: String): SplitResult {
        val input = normalizeSmartQuotes(rawInput)
        val statements = mutableListOf<String>()
        val current = StringBuilder()

        var i = 0
        val n = input.length
        var inSingle = false
        var inDouble = false
        var inBacktick = false
        var inBlockComment = false
        var cancelled = false
        var quitRequested = false
        var helpRequested = false
        var clearRequested = false
        var loadPreset: String? = null

        fun flushCurrent() {
            val stmt = current.toString().trim()
            current.setLength(0)
            if (stmt.isEmpty()) return

            // Check standalone client commands
            val lower = stmt.lowercase()
            when {
                lower == "help" || lower == "\\h" || lower == "\\?" -> helpRequested = true
                lower == "quit" || lower == "exit" || lower == "\\q" -> quitRequested = true
                lower == "clear" -> clearRequested = true
                lower.startsWith("\\load ") -> loadPreset = stmt.substring(6).trim().trim(';', ' ')
                lower == "\\load" -> loadPreset = ""
                else -> {
                    // Check if statement ends with standalone \c inside a line
                    statements.add(stmt)
                }
            }
        }

        // Fast check for standalone client commands without semicolon (when no open quotes/buffer)
        val wholeTrim = input.trim()
        val wholeLower = wholeTrim.lowercase()
        if (wholeLower == "\\c") {
            return SplitResult(emptyList(), "", false, cancelled = true)
        }
        if (wholeLower == "\\h" || wholeLower == "\\?" || wholeLower == "help") {
            return SplitResult(emptyList(), "", false, helpRequested = true)
        }
        if (wholeLower == "\\q" || wholeLower == "quit" || wholeLower == "exit") {
            return SplitResult(emptyList(), "", false, quitRequested = true)
        }
        if (wholeLower == "clear") {
            return SplitResult(emptyList(), "", false, clearRequested = true)
        }
        if (wholeLower.startsWith("\\load") && !wholeLower.contains('\n')) {
            val arg = wholeTrim.removePrefix(wholeTrim.take(5)).trim().trimEnd(';').trim()
            return SplitResult(emptyList(), "", false, loadPreset = arg)
        }

        while (i < n) {
            val ch = input[i]
            val next = if (i + 1 < n) input[i + 1] else '\u0000'

            // Inside block comment /* ... */
            if (inBlockComment) {
                current.append(ch)
                if (ch == '*' && next == '/') {
                    current.append(next)
                    i += 2
                    inBlockComment = false
                    continue
                }
                i++
                continue
            }

            // Inside single-quoted string
            if (inSingle) {
                current.append(ch)
                if (ch == '\\' && i + 1 < n) {
                    current.append(next)
                    i += 2
                    continue
                }
                if (ch == '\'' && next == '\'') {
                    current.append(next)
                    i += 2
                    continue
                }
                if (ch == '\'') {
                    inSingle = false
                }
                i++
                continue
            }

            // Inside double-quoted string
            if (inDouble) {
                current.append(ch)
                if (ch == '\\' && i + 1 < n) {
                    current.append(next)
                    i += 2
                    continue
                }
                if (ch == '"' && next == '"') {
                    current.append(next)
                    i += 2
                    continue
                }
                if (ch == '"') {
                    inDouble = false
                }
                i++
                continue
            }

            // Inside backtick identifier
            if (inBacktick) {
                current.append(ch)
                if (ch == '`' && next == '`') {
                    current.append(next)
                    i += 2
                    continue
                }
                if (ch == '`') {
                    inBacktick = false
                }
                i++
                continue
            }

            // Outside quotes & comments
            // Line comment: --
            if (ch == '-' && next == '-') {
                while (i < n && input[i] != '\n') {
                    current.append(input[i])
                    i++
                }
                continue
            }

            // Line comment: #
            if (ch == '#') {
                while (i < n && input[i] != '\n') {
                    current.append(input[i])
                    i++
                }
                continue
            }

            // Block comment: /*
            if (ch == '/' && next == '*') {
                current.append(ch).append(next)
                inBlockComment = true
                i += 2
                continue
            }

            // Opening quotes
            if (ch == '\'') {
                inSingle = true
                current.append(ch)
                i++
                continue
            }
            if (ch == '"') {
                inDouble = true
                current.append(ch)
                i++
                continue
            }
            if (ch == '`') {
                inBacktick = true
                current.append(ch)
                i++
                continue
            }

            // Backslash client commands (\g, \G, \c, \h, \q)
            if (ch == '\\' && i + 1 < n) {
                when (next) {
                    'g', 'G' -> {
                        flushCurrent()
                        i += 2
                        continue
                    }
                    'c' -> {
                        current.setLength(0)
                        cancelled = true
                        i += 2
                        continue
                    }
                    'h', '?' -> {
                        helpRequested = true
                        current.setLength(0)
                        i += 2
                        continue
                    }
                    'q' -> {
                        quitRequested = true
                        current.setLength(0)
                        i += 2
                        continue
                    }
                }
            }

            // Statement terminator `;`
            if (ch == ';') {
                flushCurrent()
                i++
                continue
            }

            current.append(ch)
            i++
        }

        val remaining = current.toString()
        val hasUnterminated = inSingle || inDouble || inBacktick || inBlockComment
        return SplitResult(
            statements = statements,
            remainingBuffer = if (remaining.isBlank() && !hasUnterminated) "" else remaining,
            hasUnterminatedQuoteOrComment = hasUnterminated,
            cancelled = cancelled,
            quitRequested = quitRequested,
            helpRequested = helpRequested,
            clearRequested = clearRequested,
            loadPreset = loadPreset
        )
    }

    /**
     * Tokenizes a single SQL statement into a flat list of typed tokens, stripping
     * comments and whitespace.
     */
    fun tokenize(rawInput: String): List<Token> {
        val input = normalizeSmartQuotes(rawInput)
        val tokens = mutableListOf<Token>()
        var i = 0
        val n = input.length

        while (i < n) {
            val ch = input[i]
            val next = if (i + 1 < n) input[i + 1] else '\u0000'

            // Whitespace
            if (ch.isWhitespace()) {
                i++
                continue
            }

            // Line comment --
            if (ch == '-' && next == '-') {
                while (i < n && input[i] != '\n') i++
                continue
            }

            // Line comment #
            if (ch == '#') {
                while (i < n && input[i] != '\n') i++
                continue
            }

            // Block comment /* ... */
            if (ch == '/' && next == '*') {
                i += 2
                while (i + 1 < n && !(input[i] == '*' && input[i + 1] == '/')) i++
                i = if (i + 1 < n) i + 2 else n
                continue
            }

            // Single-quoted string
            if (ch == '\'') {
                val start = i
                i++
                val sb = StringBuilder()
                while (i < n) {
                    val c = input[i]
                    val nx = if (i + 1 < n) input[i + 1] else '\u0000'
                    if (c == '\\' && i + 1 < n) {
                        sb.append(unescapeChar(nx))
                        i += 2
                        continue
                    }
                    if (c == '\'' && nx == '\'') {
                        sb.append('\'')
                        i += 2
                        continue
                    }
                    if (c == '\'') {
                        i++
                        break
                    }
                    sb.append(c)
                    i++
                }
                tokens.add(Token(TokenType.STRING, sb.toString(), input.substring(start, i), start, i))
                continue
            }

            // Double-quoted string / alias
            if (ch == '"') {
                val start = i
                i++
                val sb = StringBuilder()
                while (i < n) {
                    val c = input[i]
                    val nx = if (i + 1 < n) input[i + 1] else '\u0000'
                    if (c == '\\' && i + 1 < n) {
                        sb.append(unescapeChar(nx))
                        i += 2
                        continue
                    }
                    if (c == '"' && nx == '"') {
                        sb.append('"')
                        i += 2
                        continue
                    }
                    if (c == '"') {
                        i++
                        break
                    }
                    sb.append(c)
                    i++
                }
                tokens.add(Token(TokenType.DOUBLE_QUOTED, sb.toString(), input.substring(start, i), start, i))
                continue
            }

            // Backtick-quoted identifier
            if (ch == '`') {
                val start = i
                i++
                val sb = StringBuilder()
                while (i < n) {
                    val c = input[i]
                    val nx = if (i + 1 < n) input[i + 1] else '\u0000'
                    if (c == '`' && nx == '`') {
                        sb.append('`')
                        i += 2
                        continue
                    }
                    if (c == '`') {
                        i++
                        break
                    }
                    sb.append(c)
                    i++
                }
                tokens.add(Token(TokenType.BACKTICK, sb.toString(), input.substring(start, i), start, i))
                continue
            }

            // Numbers (integer or decimal)
            if (ch.isDigit() || (ch == '.' && next.isDigit())) {
                val start = i
                var hasDot = (ch == '.')
                i++
                while (i < n) {
                    val c = input[i]
                    if (c.isDigit()) {
                        i++
                    } else if (c == '.' && !hasDot) {
                        hasDot = true
                        i++
                    } else {
                        break
                    }
                }
                val num = input.substring(start, i)
                tokens.add(Token(TokenType.NUMBER, num, num, start, i))
                continue
            }

            // Words / identifiers / keywords
            if (ch.isLetter() || ch == '_' || ch == '$') {
                val start = i
                i++
                while (i < n && (input[i].isLetterOrDigit() || input[i] == '_' || input[i] == '$')) {
                    i++
                }
                val word = input.substring(start, i)
                tokens.add(Token(TokenType.WORD, word, word, start, i))
                continue
            }

            // Client command inside token stream
            if (ch == '\\' && i + 1 < n) {
                val start = i
                i += 2
                val raw = input.substring(start, i)
                tokens.add(Token(TokenType.CLIENT_CMD, raw, raw, start, i))
                continue
            }

            // Two-character operators
            if ((ch == '<' && (next == '=' || next == '>')) ||
                (ch == '>' && next == '=') ||
                (ch == '!' && next == '=')
            ) {
                val sym = input.substring(i, i + 2)
                tokens.add(Token(TokenType.SYMBOL, sym, sym, i, i + 2))
                i += 2
                continue
            }

            // Single-character symbol
            val sym = ch.toString()
            tokens.add(Token(TokenType.SYMBOL, sym, sym, i, i + 1))
            i++
        }

        return tokens
    }

    private fun unescapeChar(ch: Char): Char = when (ch) {
        'n' -> '\n'
        'r' -> '\r'
        't' -> '\t'
        '\\' -> '\\'
        '\'' -> '\''
        '"' -> '"'
        '0' -> '\u0000'
        else -> ch
    }
}

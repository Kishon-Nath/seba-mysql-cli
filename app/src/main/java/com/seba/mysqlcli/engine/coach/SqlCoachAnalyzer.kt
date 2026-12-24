package com.seba.mysqlcli.engine.coach

import com.seba.mysqlcli.engine.lexer.SqlTokenizer
import com.seba.mysqlcli.engine.lexer.Token
import com.seba.mysqlcli.engine.lexer.TokenType
import java.util.Locale
import kotlin.math.min

/**
 * Deterministic, 100% offline Beginner SQL Coach engine.
 * NEVER mutates or blocks MySQL execution; inspects authentic error or success results only.
 */
object SqlCoachAnalyzer {

    /** Strict statement-starter verb list ONLY for Word 1 (never BY, FROM, WHERE, etc.). */
    private val STARTER_KEYWORDS = listOf(
        "SELECT", "CREATE", "USE", "SHOW", "DESCRIBE", "DESC", "INSERT", "UPDATE",
        "DELETE", "ALTER", "DROP", "TRUNCATE", "START", "BEGIN", "COMMIT", "ROLLBACK",
        "SAVEPOINT", "HELP", "EXIT", "QUIT"
    )

    private val STARTER_KEYWORD_SET = STARTER_KEYWORDS.toSet()

    private val OFFICIAL_KEYWORDS = listOf(
        "SELECT", "FROM", "WHERE", "CREATE", "DATABASE", "DATABASES", "TABLE", "TABLES",
        "INSERT", "INTO", "VALUES", "UPDATE", "SET", "DELETE", "ALTER", "ADD", "MODIFY",
        "CHANGE", "DROP", "RENAME", "DESCRIBE", "DESC", "SHOW", "USE", "DISTINCT", "ORDER",
        "BY", "BETWEEN", "LIKE", "AND", "OR", "NOT", "PRIMARY", "KEY", "NULL", "TRUNCATE",
        "COMMIT", "ROLLBACK", "SAVEPOINT"
    )

    private val OFFICIAL_KEYWORD_SET = OFFICIAL_KEYWORDS.toSet()

    private val BUILTIN_NO_FROM_FUNCTIONS = setOf(
        "VERSION", "DATABASE", "USER", "CURRENT_USER", "CURDATE", "CURRENT_DATE", "NOW", "SYSDATE"
    )

    private val DELETE_STAR_REGEX = Regex("""^\s*DELETE\s+\*\s+FROM\b""", RegexOption.IGNORE_CASE)
    private val MISSING_CREATE_REGEX = Regex("""^\s*(TABLE|DATABASE)\s+([A-Za-z0-9_]+)""", RegexOption.IGNORE_CASE)
    private val INVALID_SHOW_REGEX = Regex("""^\s*SHOW\s+([A-Za-z0-9_]+)""", RegexOption.IGNORE_CASE)

    private val INDIAN_DATE_REGEX = Regex("""'\s*(\d{1,2})[-/](\d{1,2})[-/](\d{4})\s*'""")
    private val DATE_IN_ERROR_REGEX = Regex("""Incorrect date value:\s*'([^']*)'""", RegexOption.IGNORE_CASE)
    private val UNKNOWN_COL_REGEX = Regex("""Unknown column\s*'([^']*)'""", RegexOption.IGNORE_CASE)
    private val UNKNOWN_TBL_REGEX = Regex("""Table\s*'(?:[^.]*\.)?([^']*)'\s*doesn't exist""", RegexOption.IGNORE_CASE)
    private val UNKNOWN_DB_REGEX = Regex("""Unknown database\s*'([^']*)'""", RegexOption.IGNORE_CASE)
    private val NOT_NULL_COL_REGEX = Regex("""Column\s*'([^']*)'\s*cannot be null""", RegexOption.IGNORE_CASE)

    private val COMPARISON_OPS = setOf("=", "!=", "<>", "<", ">", "<=", ">=")
    private val COMPARISON_WORDS = setOf("LIKE", "BETWEEN", "IS", "IN")

    private val APP_COMMANDS = listOf("/menu", "/help", "/dbs", "/load", "/clear", "/reset")

    fun diagnoseError(
        rawSql: String,
        errorCode: Int,
        errorMessage: String,
        activeDb: String?,
        availableDbs: List<String>,
        tablesInActiveDb: List<String>,
        tableColumnsMap: Map<String, List<String>>,
        allDbTablesMap: Map<String, List<String>> = emptyMap()
    ): CoachTip? {
        val trimmed = rawSql.trim()
        val trimmedNoSemi = trimmed.trimEnd(';').trim()
        val tokens = SqlTokenizer.tokenize(trimmedNoSemi)

        // Rule 2: Indian Date Format Mistake (DD-MM-YYYY or DD/MM/YYYY)
        if (errorCode == 1292 || INDIAN_DATE_REGEX.containsMatchIn(trimmedNoSemi)) {
            val badDate = DATE_IN_ERROR_REGEX.find(errorMessage)?.groupValues?.get(1)
                ?: INDIAN_DATE_REGEX.find(trimmedNoSemi)?.value?.trim('\'')
            if (badDate != null && Regex("""^\d{1,2}[-/]\d{1,2}[-/]\d{4}$""").matches(badDate.trim())) {
                return CoachTip(
                    category = "Date Format",
                    severity = CoachSeverity.ERROR_FIX,
                    why = "MySQL does not accept Day-Month-Year dates like '$badDate'.",
                    fix = "Always write dates in 'YYYY-MM-DD' format inside single quotes.",
                    example = "'2014-01-18'"
                )
            }
            if (errorCode == 1292) {
                return CoachTip(
                    category = "Date Format",
                    severity = CoachSeverity.ERROR_FIX,
                    why = "The date value '${badDate ?: ""}' is not a valid calendar date in MySQL format.",
                    fix = "Always write dates in 'YYYY-MM-DD' format inside single quotes.",
                    example = "'2014-01-18'"
                )
            }
        }

        // Priority syntax checks on ERROR 1064
        if (errorCode == 1064) {
            // Rule A — DELETE * FROM (checked BEFORE generic 1064 handling!)
            if (DELETE_STAR_REGEX.containsMatchIn(trimmedNoSemi)) {
                return CoachTip(
                    category = "DELETE Syntax",
                    severity = CoachSeverity.ERROR_FIX,
                    why = "In SQL, DELETE removes entire rows, so you must NOT write '*' after DELETE.",
                    fix = "Remove '*' and write: DELETE FROM <table_name> WHERE <condition>;",
                    example = "DELETE FROM student WHERE Section = 'A';"
                )
            }

            // Rule 1: Unclosed Quotes / Unmatched Parentheses
            checkUnclosedQuotesOrParens(trimmedNoSemi)?.let { return it }

            // Rule 7: App Custom Command Typo
            checkAppCommandTypo(trimmedNoSemi)?.let { return it }

            // Rule B — Missing CREATE (TABLE ... or DATABASE ...)
            MISSING_CREATE_REGEX.find(trimmedNoSemi)?.let { match ->
                val objType = match.groupValues[1].uppercase(Locale.ROOT)
                val objName = match.groupValues[2]
                val example = if (objType == "TABLE") {
                    "CREATE TABLE $objName (ID INT PRIMARY KEY, Name VARCHAR(20));"
                } else {
                    "CREATE DATABASE $objName;"
                }
                return CoachTip(
                    category = "Missing CREATE",
                    severity = CoachSeverity.ERROR_FIX,
                    why = "You forgot the 'CREATE' keyword before $objType.",
                    fix = "Start with 'CREATE $objType <name> ...'",
                    example = example
                )
            }

            // Rule C — Invalid SHOW <target>
            INVALID_SHOW_REGEX.find(trimmedNoSemi)?.let { match ->
                val target = match.groupValues[1]
                val upperTarget = target.uppercase(Locale.ROOT)
                if (upperTarget != "DATABASES" && upperTarget != "SCHEMAS" && upperTarget != "TABLES") {
                    return CoachTip(
                        category = "SHOW Syntax",
                        severity = CoachSeverity.ERROR_FIX,
                        why = "'SHOW' only lists databases ('SHOW DATABASES;') or tables ('SHOW TABLES;').",
                        fix = "To view rows inside '$target' use SELECT; to view its column structure use DESCRIBE.",
                        example = "SELECT * FROM $target;  -- or: DESCRIBE $target;"
                    )
                }
            }

            // Rule 3: ALTER TABLE MODIFY vs CHANGE Confusion
            checkAlterModifyVsChange(tokens)?.let { return it }

            // Rule 4: UPDATE Missing SET
            checkUpdateNoSet(tokens)?.let { return it }

            // Rule 5: Textbook p. 114 Missing WHERE <col> Before BETWEEN
            checkMissingWhereBeforeBetween(tokens)?.let { return it }

            // Rule 6: Missing FROM <table> in SELECT (on 1064)
            checkMissingFromInSelect(tokens, tablesInActiveDb)?.let { return it }
        }

        // Rule 12: Database & Constraint Errors (1046, 1049, 1062, 1048, 1136, 1050)
        when (errorCode) {
            1046 -> {
                return CoachTip(
                    category = "No Database Selected",
                    severity = CoachSeverity.ERROR_FIX,
                    why = "No database is active, so MySQL doesn't know which database to use.",
                    fix = "Run 'SHOW DATABASES;' then 'USE SCHOOL;' (or type '/load school').",
                    example = "USE SCHOOL;"
                )
            }
            1049 -> {
                val badDb = UNKNOWN_DB_REGEX.find(errorMessage)?.groupValues?.get(1) ?: ""
                val closest = findClosest(badDb, availableDbs, maxDist = 2)
                val dbList = if (availableDbs.isEmpty()) "none yet — create one or run '/load school'" else availableDbs.joinToString(", ")
                val fix = if (closest != null) {
                    "Did you mean '$closest'? Existing databases: $dbList."
                } else {
                    "Existing databases: $dbList."
                }
                return CoachTip(
                    category = "Unknown Database",
                    severity = CoachSeverity.ERROR_FIX,
                    why = "There is no database named '$badDb' on the server.",
                    fix = fix,
                    example = closest?.let { "USE $it;" } ?: "SHOW DATABASES;"
                )
            }
            1062 -> {
                val tbl = extractTargetTable(tokens) ?: "table_name"
                return CoachTip(
                    category = "Duplicate Key",
                    severity = CoachSeverity.ERROR_FIX,
                    why = "Duplicate PRIMARY KEY! Every row must have a unique ID.",
                    fix = "Run 'SELECT * FROM $tbl;' to check used IDs and choose a new unique value.",
                    example = "SELECT * FROM $tbl;"
                )
            }
            1048 -> {
                val col = NOT_NULL_COL_REGEX.find(errorMessage)?.groupValues?.get(1) ?: "column"
                return CoachTip(
                    category = "NOT NULL Rule",
                    severity = CoachSeverity.ERROR_FIX,
                    why = "Column '$col' is NOT NULL and cannot be left empty/NULL.",
                    fix = "Provide a valid non-NULL value for '$col' in your INSERT or UPDATE statement."
                )
            }
            1136 -> {
                val tbl = extractTargetTable(tokens)
                val cols = resolveColumnsForTable(tbl, tableColumnsMap)
                val providedCount = countInsertValuesInFirstRow(tokens)
                val expectedText = if (cols != null) {
                    "Expected ${cols.size} values in order: (${cols.joinToString(", ")})."
                } else {
                    "Check the table column count using 'DESCRIBE ${tbl ?: "table_name"};'."
                }
                val gotText = if (providedCount != null) " You provided $providedCount." else ""
                return CoachTip(
                    category = "Column Count Mismatch",
                    severity = CoachSeverity.ERROR_FIX,
                    why = "The number of VALUES does not match the number of columns in the table.$gotText",
                    fix = expectedText,
                    example = if (tbl != null) "DESCRIBE $tbl;" else null
                )
            }
            1050 -> {
                val tbl = extractTargetTable(tokens) ?: "table_name"
                return CoachTip(
                    category = "Table Already Exists",
                    severity = CoachSeverity.ERROR_FIX,
                    why = "Table '$tbl' already exists in this database.",
                    fix = "Use 'DESCRIBE $tbl;' to inspect it or 'DROP TABLE $tbl;' to recreate it.",
                    example = "DESCRIBE $tbl;"
                )
            }
        }

        // Rule F & Rule 9: Cross-Database Detection -> Fuzzy Table Name Typo (ERROR 1146)
        if (errorCode == 1146) {
            val badTable = UNKNOWN_TBL_REGEX.find(errorMessage)?.groupValues?.get(1)
                ?: extractTargetTable(tokens) ?: ""

            // Rule F: Check if table exists in ANOTHER local DB first!
            if (badTable.isNotBlank() && allDbTablesMap.isNotEmpty()) {
                val otherDbMatch = allDbTablesMap.entries.firstOrNull { (dbName, tbls) ->
                    (activeDb == null || !dbName.equals(activeDb, ignoreCase = true)) &&
                        tbls.any { it.equals(badTable, ignoreCase = true) }
                }?.key
                if (otherDbMatch != null) {
                    return CoachTip(
                        category = "Wrong Database",
                        severity = CoachSeverity.ERROR_FIX,
                        why = "Table '$badTable' does not exist in '${activeDb ?: "none"}', but it EXISTS in database '$otherDbMatch'!",
                        fix = "Switch to '$otherDbMatch' first using 'USE $otherDbMatch;' (or switch via DB Explorer '/dbs').",
                        example = "USE $otherDbMatch;"
                    )
                }
            }

            // Rule 9: Fuzzy match inside active DB
            val closest = findClosest(badTable, tablesInActiveDb, maxDist = 2)
            val availableMsg = if (tablesInActiveDb.isEmpty()) {
                "Database '${activeDb ?: ""}' has 0 tables yet. Create a table or run '/load school'."
            } else {
                "Available tables in '${activeDb ?: ""}': ${tablesInActiveDb.joinToString(", ")}."
            }
            val why = if (closest != null) {
                "Table '$badTable' does not exist. Did you mean '$closest'?"
            } else {
                "Table '$badTable' does not exist in '${activeDb ?: ""}'."
            }
            return CoachTip(
                category = "Table Typo",
                severity = CoachSeverity.ERROR_FIX,
                why = why,
                fix = availableMsg,
                example = closest?.let { "SELECT * FROM $it;" } ?: "SHOW TABLES;"
            )
        }

        // Rules 6, 8, 10 on ERROR 1054 (Unknown column)
        if (errorCode == 1054) {
            checkMissingFromInSelect(tokens, tablesInActiveDb)?.let { return it }

            val badCol = UNKNOWN_COL_REGEX.find(errorMessage)?.groupValues?.get(1) ?: ""
            val tbl = extractTargetTable(tokens)
            val cols = resolveColumnsForTable(tbl, tableColumnsMap) ?: emptyList()
            val closestCol = findClosest(badCol, cols, maxDist = 2)

            if (closestCol == null && isLikelyUnquotedLiteral(badCol, tokens)) {
                return CoachTip(
                    category = "Missing Quotes",
                    severity = CoachSeverity.ERROR_FIX,
                    why = "Text and Date values must be inside single quotes ('...'), otherwise MySQL thinks '$badCol' is a column name.",
                    fix = "Wrap '$badCol' in single quotes.",
                    example = "WHERE Section = '$badCol';"
                )
            }

            val colListText = if (cols.isNotEmpty()) {
                "Actual columns in '$tbl': ${cols.joinToString(", ")}."
            } else {
                "Run 'DESCRIBE ${tbl ?: "table_name"};' to check column names."
            }
            val why = if (closestCol != null) {
                "Unknown column '$badCol'. Did you mean '$closestCol'?"
            } else {
                "There is no column named '$badCol' in table '${tbl ?: ""}'."
            }
            return CoachTip(
                category = "Column Typo",
                severity = CoachSeverity.ERROR_FIX,
                why = why,
                fix = colListText,
                example = closestCol?.let { "SELECT $it FROM ${tbl ?: "table_name"};" }
            )
        }

        // Rule D — Strict Statement-Starter Fuzzy Matching (NEVER suggest BY for hl!)
        if (errorCode == 1064) {
            checkStrictKeywordTypo(tokens)?.let { return it }
        }

        return null
    }

    fun inspectSuccess(
        rawSql: String,
        rowCount: Int,
        affectedRows: Int,
        activeDb: String?,
        tableTotalRowCount: Int?
    ): CoachTip? {
        val trimmed = rawSql.trim().trimEnd(';').trim()
        val tokens = SqlTokenizer.tokenize(trimmed)
        if (tokens.isEmpty()) return null
        val verb = tokens[0].value.uppercase(Locale.ROOT)

        // Rule E — Dynamic Column in SEBA OR / AND Bare-Literal Exam Trap
        if (verb in setOf("SELECT", "UPDATE", "DELETE")) {
            checkBareLiteralAfterOrAnd(tokens)?.let { return it }
        }

        // Rule 15: Full-Table UPDATE / DELETE Warning (no WHERE clause)
        if ((verb == "UPDATE" || verb == "DELETE") && affectedRows > 0) {
            val hasWhere = hasTopLevelKeyword(tokens, "WHERE")
            if (!hasWhere) {
                val action = if (verb == "UPDATE") "modified" else "deleted"
                return CoachTip(
                    category = "No WHERE Clause",
                    severity = CoachSeverity.WARNING,
                    why = "Note: No WHERE clause was used, so ALL $affectedRows rows in the table were $action.",
                    fix = "Always add WHERE when you only want to change specific rows.",
                    example = if (verb == "UPDATE") {
                        "UPDATE table_name SET col = val WHERE id = 1;"
                    } else {
                        "DELETE FROM table_name WHERE id = 1;"
                    }
                )
            }
        }

        // Rule 14: Smart Empty set Coaching
        if (verb == "SELECT" && rowCount == 0 && hasTopLevelKeyword(tokens, "FROM")) {
            val tbl = extractTargetTable(tokens) ?: "table_name"
            if (tableTotalRowCount == 0) {
                return CoachTip(
                    category = "Empty Table",
                    severity = CoachSeverity.INFO,
                    why = "Table '$tbl' is currently empty (0 rows).",
                    fix = "Add data using: INSERT INTO $tbl VALUES (...);",
                    example = "INSERT INTO $tbl VALUES (...);"
                )
            }
            val likeLiteral = findLikePatternWithoutWildcards(tokens)
            if (likeLiteral != null) {
                return CoachTip(
                    category = "LIKE Wildcard Tip",
                    severity = CoachSeverity.WARNING,
                    why = "Your SQL is valid, but LIKE '$likeLiteral' without '%' or '_' only matches the exact full word.",
                    fix = "Use '%' (any characters) or '_' (exactly 1 character).",
                    example = "LIKE '${likeLiteral.take(1)}%'"
                )
            }
            if (hasTopLevelKeyword(tokens, "WHERE")) {
                return CoachTip(
                    category = "No Matching Rows",
                    severity = CoachSeverity.INFO,
                    why = "Your SQL syntax is 100% valid! 0 rows matched your WHERE condition.",
                    fix = "Run 'SELECT * FROM $tbl;' to view existing rows and double-check your filter value.",
                    example = "SELECT * FROM $tbl;"
                )
            }
        }

        return null
    }

    // -------------------------------------------------------------------------
    // Individual Rule Helpers
    // -------------------------------------------------------------------------

    private fun checkUnclosedQuotesOrParens(sql: String): CoachTip? {
        var inSingle = false
        var inDouble = false
        var parenBalance = 0
        var i = 0
        while (i < sql.length) {
            val ch = sql[i]
            val next = if (i + 1 < sql.length) sql[i + 1] else '\u0000'
            if (inSingle) {
                if (ch == '\\' && i + 1 < sql.length) {
                    i += 2
                    continue
                }
                if (ch == '\'' && next == '\'') {
                    i += 2
                    continue
                }
                if (ch == '\'') inSingle = false
            } else if (inDouble) {
                if (ch == '\\' && i + 1 < sql.length) {
                    i += 2
                    continue
                }
                if (ch == '"' && next == '"') {
                    i += 2
                    continue
                }
                if (ch == '"') inDouble = false
            } else {
                when (ch) {
                    '\'' -> inSingle = true
                    '"' -> inDouble = true
                    '(' -> parenBalance++
                    ')' -> parenBalance--
                }
            }
            i++
        }

        if (inSingle) {
            return CoachTip(
                category = "Unclosed Quote",
                severity = CoachSeverity.ERROR_FIX,
                why = "You opened a single quote (') but never closed it.",
                fix = "Add a matching closing single quote (') at the end of your text or date value.",
                example = "WHERE Name = 'Anita';"
            )
        }
        if (inDouble) {
            return CoachTip(
                category = "Unclosed Quote",
                severity = CoachSeverity.ERROR_FIX,
                why = "You opened a double quote (\") but never closed it.",
                fix = "Add a matching closing double quote (\").",
                example = "AS \"BONUS\""
            )
        }
        if (parenBalance > 0) {
            return CoachTip(
                category = "Unmatched Parenthesis",
                severity = CoachSeverity.ERROR_FIX,
                why = "You have $parenBalance unclosed opening parenthesis '('.",
                fix = "Add $parenBalance closing ')' parenthesis before the semicolon ';'.",
                example = "CREATE TABLE t (id INT, name VARCHAR(20));"
            )
        }
        if (parenBalance < 0) {
            return CoachTip(
                category = "Unmatched Parenthesis",
                severity = CoachSeverity.ERROR_FIX,
                why = "You have ${-parenBalance} extra closing parenthesis ')'.",
                fix = "Remove the extra ')' or add a matching '('.",
                example = "SELECT * FROM student WHERE (Section = 'A');"
            )
        }
        return null
    }

    private fun checkAlterModifyVsChange(tokens: List<Token>): CoachTip? {
        if (tokens.size < 4 || !tokens[0].isKeyword("ALTER") || !tokens[1].isKeyword("TABLE")) return null
        val tbl = tokens[2].value
        val actionIdx = 3
        val actionTok = tokens.getOrNull(actionIdx) ?: return null

        if (actionTok.isKeyword("MODIFY")) {
            var idx = actionIdx + 1
            if (tokens.getOrNull(idx)?.isKeyword("COLUMN") == true) idx++
            val t1 = tokens.getOrNull(idx)
            val t2 = tokens.getOrNull(idx + 1)
            val t3 = tokens.getOrNull(idx + 2)
            if (t1 != null && t2 != null && t3 != null &&
                t1.type == TokenType.WORD &&
                t2.type == TokenType.WORD &&
                !isTypeOrConstraintKeyword(t2.value) &&
                t3.type == TokenType.WORD &&
                isMysqlTypeKeyword(t3.value)
            ) {
                return CoachTip(
                    category = "MODIFY vs CHANGE",
                    severity = CoachSeverity.ERROR_FIX,
                    why = "MODIFY only changes datatype/size/position. To RENAME a column, use CHANGE.",
                    fix = "Replace MODIFY with CHANGE and keep both old and new column names.",
                    example = "ALTER TABLE $tbl CHANGE ${t1.value} ${t2.value} VARCHAR(20);"
                )
            }
        }

        if (actionTok.isKeyword("CHANGE")) {
            var idx = actionIdx + 1
            if (tokens.getOrNull(idx)?.isKeyword("COLUMN") == true) idx++
            val t1 = tokens.getOrNull(idx)
            val t2 = tokens.getOrNull(idx + 1)
            if (t1 != null && t2 != null &&
                t1.type == TokenType.WORD &&
                t2.type == TokenType.WORD &&
                isMysqlTypeKeyword(t2.value)
            ) {
                return CoachTip(
                    category = "CHANGE vs MODIFY",
                    severity = CoachSeverity.ERROR_FIX,
                    why = "CHANGE requires BOTH old and new column names: CHANGE old_name new_name TYPE.",
                    fix = "If you only want to change datatype, use MODIFY. Otherwise provide the new column name too.",
                    example = "ALTER TABLE $tbl MODIFY ${t1.value} ${t2.value};"
                )
            }
        }
        return null
    }

    private fun checkUpdateNoSet(tokens: List<Token>): CoachTip? {
        if (tokens.size >= 2 && tokens[0].isKeyword("UPDATE")) {
            val hasSet = tokens.any { it.isKeyword("SET") }
            if (!hasSet) {
                return CoachTip(
                    category = "UPDATE Missing SET",
                    severity = CoachSeverity.ERROR_FIX,
                    why = "UPDATE requires the SET keyword before assigning new values.",
                    fix = "Add SET column = value after the table name.",
                    example = "UPDATE student SET TotalMarks = 400 WHERE RollNo = 2;"
                )
            }
        }
        return null
    }

    private fun checkMissingWhereBeforeBetween(tokens: List<Token>): CoachTip? {
        if (tokens.isEmpty() || !tokens[0].isKeyword("SELECT")) return null
        val fromIdx = tokens.indexOfFirst { it.isKeyword("FROM") }
        if (fromIdx == -1 || fromIdx + 2 >= tokens.size) return null
        val hasWhere = tokens.any { it.isKeyword("WHERE") }
        val afterTable = tokens.getOrNull(fromIdx + 2)
        if (!hasWhere && afterTable != null && afterTable.isKeyword("BETWEEN")) {
            val tbl = tokens[fromIdx + 1].value
            return CoachTip(
                category = "Missing WHERE Column",
                severity = CoachSeverity.ERROR_FIX,
                why = "You missed 'WHERE ColumnName' before BETWEEN.",
                fix = "Tell MySQL which column to compare after WHERE before writing BETWEEN.",
                example = "SELECT * FROM $tbl WHERE Salary BETWEEN 50000 AND 90000;"
            )
        }
        return null
    }

    private fun checkMissingFromInSelect(tokens: List<Token>, tablesInActiveDb: List<String>): CoachTip? {
        if (tokens.isEmpty() || !tokens[0].isKeyword("SELECT")) return null
        if (hasTopLevelKeyword(tokens, "FROM")) return null

        val exprTokens = tokens.drop(1)
        if (exprTokens.isEmpty()) return null

        val firstWord = exprTokens.firstOrNull { it.type == TokenType.WORD }
        if (firstWord != null && firstWord.value.uppercase(Locale.ROOT) in BUILTIN_NO_FROM_FUNCTIONS) {
            return null
        }

        val hasIdentifierOrAgg = exprTokens.any { tok ->
            tok.type == TokenType.WORD && tok.value.uppercase(Locale.ROOT) !in setOf("TRUE", "FALSE", "NULL", "AS", "DIV", "MOD", "AND", "OR", "NOT")
        }
        if (!hasIdentifierOrAgg) return null

        val sampleTbl = tablesInActiveDb.firstOrNull() ?: "Worker"
        return CoachTip(
            category = "Missing FROM Clause",
            severity = CoachSeverity.ERROR_FIX,
            why = "You forgot 'FROM table_name' to tell MySQL which table to read.",
            fix = "Add FROM table_name after your SELECT columns/expression.",
            example = "SELECT SUM(Salary) FROM $sampleTbl;"
        )
    }

    private fun checkAppCommandTypo(sql: String): CoachTip? {
        val clean = sql.trim().trimEnd(';').trim()
        val lower = clean.lowercase(Locale.ROOT)
        val firstWord = lower.split(Regex("\\s+")).firstOrNull().orEmpty()
        val exactBare = firstWord in setOf("menu", "\\menu", "load", "reset", "clear", "dbs", "\\dbs")
        val fuzzySlash = firstWord.startsWith("/") && firstWord !in APP_COMMANDS &&
            APP_COMMANDS.any { levenshtein(firstWord, it) in 1..2 }
        if (exactBare || fuzzySlash) {
            return CoachTip(
                category = "App Command",
                severity = CoachSeverity.INFO,
                why = "Custom app commands start with '/'.",
                fix = "Type '/menu' for SEBA Study Hub, '/help' for Command Guide, '/dbs' for DB Explorer, or '/load school' for presets.",
                example = "/menu"
            )
        }
        return null
    }

    private fun isLikelyUnquotedLiteral(badToken: String, tokens: List<Token>): Boolean {
        if (badToken.isBlank()) return false
        val idx = tokens.indexOfFirst { it.type == TokenType.WORD && it.value.equals(badToken, ignoreCase = true) }
        if (idx == -1) return false
        val prev = tokens.getOrNull(idx - 1) ?: return false

        if ((prev.type == TokenType.SYMBOL && prev.value in setOf("=", "!=", "<>")) ||
            prev.isKeyword("LIKE")
        ) {
            return true
        }
        val valuesIdx = tokens.indexOfFirst { it.isKeyword("VALUES") || it.isKeyword("VALUE") }
        if (valuesIdx != -1 && idx > valuesIdx) {
            return true
        }
        return false
    }

    /**
     * Rule D: Strict Statement-Starter Fuzzy Matching.
     * - Word 1 is ONLY matched against `STARTER_KEYWORDS` (never clause words like BY/FROM/KEY).
     * - length < 3: NEVER fuzzy-match -> emits `Unknown Command`.
     * - length == 3: allow Levenshtein distance == 1 only (e.g. SHW -> SHOW).
     * - length >= 4: allow Levenshtein distance <= 2 (e.g. SELEC -> SELECT).
     */
    private fun checkStrictKeywordTypo(tokens: List<Token>): CoachTip? {
        if (tokens.isEmpty()) return null
        val verb = tokens[0]
        if (verb.type == TokenType.WORD) {
            val upper = verb.value.uppercase(Locale.ROOT)
            if (upper !in STARTER_KEYWORD_SET) {
                val maxDist = when {
                    upper.length < 3 -> 0
                    upper.length == 3 -> 1
                    else -> 2
                }
                val match = if (maxDist > 0) findClosest(upper, STARTER_KEYWORDS, maxDist = maxDist) else null
                return if (match != null) {
                    CoachTip(
                        category = "Keyword Typo",
                        severity = CoachSeverity.ERROR_FIX,
                        why = "'${verb.value}' is not a valid SQL keyword.",
                        fix = "Did you mean '$match'?",
                        example = "$match ..."
                    )
                } else {
                    CoachTip(
                        category = "Unknown Command",
                        severity = CoachSeverity.ERROR_FIX,
                        why = "'${verb.value}' is not a valid MySQL command.",
                        fix = "Start with an official SQL keyword like SELECT, CREATE, SHOW, USE, or DESCRIBE — or type '/help' to browse all commands.",
                        example = "SHOW DATABASES;"
                    )
                }
            }
        }

        // Clause-position checks ONLY when Word 1 is a valid starter keyword
        for (i in 1 until tokens.size) {
            val tok = tokens[i]
            if (tok.type != TokenType.WORD) continue
            val upper = tok.value.uppercase(Locale.ROOT)
            if (upper in OFFICIAL_KEYWORD_SET || upper.length < 3) continue
            val prev = tokens[i - 1]
            val likelyKeywordSlot = (i == 1 && verb.value.uppercase(Locale.ROOT) in setOf("CREATE", "DROP", "SHOW", "ALTER", "INSERT", "START", "RELEASE")) ||
                (prev.isSymbol("*") && verb.isKeyword("SELECT")) ||
                (prev.isKeyword("ORDER") || prev.isKeyword("GROUP") || prev.isKeyword("ALTER") || prev.isKeyword("PRIMARY")) ||
                (i >= 3 && verb.isKeyword("SELECT") && prev.type == TokenType.WORD)
            if (likelyKeywordSlot) {
                val maxDist = if (upper.length == 3) 1 else 2
                val match = findClosest(upper, OFFICIAL_KEYWORDS, maxDist = maxDist)
                if (match != null && match != upper) {
                    return CoachTip(
                        category = "Keyword Typo",
                        severity = CoachSeverity.ERROR_FIX,
                        why = "Possible misspelled SQL keyword '${tok.value}'.",
                        fix = "Did you mean '$match'?"
                    )
                }
            }
        }
        return null
    }

    /**
     * Rule E: Dynamically extracts actual `(col, op, v1)` preceding `OR/AND <bare literal>`
     * so examples never hardcode `Section` when the user queried `TotalMarks`.
     */
    private fun checkBareLiteralAfterOrAnd(tokens: List<Token>): CoachTip? {
        val whereIdx = tokens.indexOfFirst { it.isKeyword("WHERE") }
        if (whereIdx == -1) return null
        for (i in whereIdx + 1 until tokens.size - 1) {
            val op = tokens[i]
            if (op.isKeyword("OR") || op.isKeyword("AND")) {
                if (op.isKeyword("AND") && isPartOfBetween(tokens, i)) continue
                val nextTok = tokens[i + 1]
                val isBareLiteral = nextTok.type in setOf(
                    TokenType.STRING,
                    TokenType.DOUBLE_QUOTED,
                    TokenType.NUMBER
                )
                if (isBareLiteral) {
                    val after = tokens.getOrNull(i + 2)
                    val isFollowedByComparison = after != null && (
                        (after.type == TokenType.SYMBOL && after.value in COMPARISON_OPS) ||
                            (after.type == TokenType.WORD && after.value.uppercase(Locale.ROOT) in COMPARISON_WORDS) ||
                            (after.isKeyword("NOT") && tokens.getOrNull(i + 3)?.value?.uppercase(Locale.ROOT) in COMPARISON_WORDS)
                        )
                    if (!isFollowedByComparison) {
                        val logic = op.value.uppercase(Locale.ROOT)
                        val v2 = nextTok.raw
                        // Walk backwards to grab the nearest `<col> <cmpOp> <v1>` before OR/AND
                        val prevTriple = findPreviousComparisonTriple(tokens, whereIdx, i)
                        val example = if (prevTriple != null) {
                            val (col, cmpOp, v1) = prevTriple
                            "WHERE $col $cmpOp $v1 $logic $col = $v2;"
                        } else {
                            "WHERE col = val1 $logic col = $v2;"
                        }
                        return CoachTip(
                            category = "SEBA Exam Trap",
                            severity = CoachSeverity.EXAM_TRAP,
                            why = "You wrote '$logic $v2' without repeating the column name! In SQL this gives silent wrong results.",
                            fix = "Always repeat the column name on both sides: WHERE <col> = <v1> $logic <col> = <v2>;",
                            example = example
                        )
                    }
                }
            }
        }
        return null
    }

    private fun findPreviousComparisonTriple(
        tokens: List<Token>,
        whereIdx: Int,
        logicIdx: Int
    ): Triple<String, String, String>? {
        var j = logicIdx - 1
        while (j >= whereIdx + 3) {
            val valTok = tokens[j]
            val opTok = tokens[j - 1]
            val colTok = tokens[j - 2]
            val isOp = (opTok.type == TokenType.SYMBOL && opTok.value in COMPARISON_OPS) || opTok.isKeyword("LIKE")
            val isCol = colTok.type == TokenType.WORD || colTok.type == TokenType.BACKTICK
            val isVal = valTok.type in setOf(TokenType.STRING, TokenType.DOUBLE_QUOTED, TokenType.NUMBER, TokenType.WORD)
            if (isOp && isCol && isVal) {
                return Triple(colTok.value, opTok.raw, valTok.raw)
            }
            j--
        }
        return null
    }

    private fun isPartOfBetween(tokens: List<Token>, andIdx: Int): Boolean {
        var j = andIdx - 1
        var steps = 0
        while (j >= 0 && steps < 4) {
            val t = tokens[j]
            if (t.isKeyword("BETWEEN")) return true
            if (t.isKeyword("WHERE") || t.isKeyword("OR") || t.isKeyword("AND")) return false
            j--
            steps++
        }
        return false
    }

    private fun findLikePatternWithoutWildcards(tokens: List<Token>): String? {
        for (i in tokens.indices) {
            if (tokens[i].isKeyword("LIKE")) {
                val patternTok = tokens.getOrNull(i + 1) ?: continue
                if (patternTok.type == TokenType.STRING || patternTok.type == TokenType.DOUBLE_QUOTED) {
                    val pat = patternTok.value
                    if (!pat.contains('%') && !pat.contains('_')) {
                        return pat
                    }
                }
            }
        }
        return null
    }

    private fun isMysqlTypeKeyword(word: String): Boolean {
        val u = word.uppercase(Locale.ROOT)
        return u in setOf("INT", "INTEGER", "SMALLINT", "TINYINT", "MEDIUMINT", "BIGINT", "CHAR", "VARCHAR", "TEXT", "FLOAT", "DOUBLE", "DECIMAL", "NUMERIC", "DATE", "DATETIME", "TIME", "YEAR")
    }

    private fun isTypeOrConstraintKeyword(word: String): Boolean {
        val u = word.uppercase(Locale.ROOT)
        return isMysqlTypeKeyword(u) || u in setOf("NOT", "NULL", "PRIMARY", "UNIQUE", "DEFAULT", "FIRST", "AFTER")
    }

    private fun hasTopLevelKeyword(tokens: List<Token>, keyword: String): Boolean {
        var depth = 0
        for (t in tokens) {
            if (t.isSymbol("(")) depth++
            else if (t.isSymbol(")")) depth--
            else if (depth == 0 && t.isKeyword(keyword)) return true
        }
        return false
    }

    private fun extractTargetTable(tokens: List<Token>): String? {
        if (tokens.isEmpty()) return null
        val verb = tokens[0].value.uppercase(Locale.ROOT)
        return when (verb) {
            "SELECT", "DELETE" -> {
                val fromIdx = tokens.indexOfFirst { it.isKeyword("FROM") }
                if (fromIdx != -1) tokens.getOrNull(fromIdx + 1)?.value else null
            }
            "INSERT" -> {
                val intoIdx = tokens.indexOfFirst { it.isKeyword("INTO") }
                if (intoIdx != -1) tokens.getOrNull(intoIdx + 1)?.value else tokens.getOrNull(1)?.value
            }
            "UPDATE" -> tokens.getOrNull(1)?.value
            "CREATE", "ALTER", "DROP", "TRUNCATE" -> {
                val tblIdx = tokens.indexOfFirst { it.isKeyword("TABLE") }
                if (tblIdx != -1) {
                    var idx = tblIdx + 1
                    if (tokens.getOrNull(idx)?.isKeyword("IF") == true) {
                        idx++
                        if (tokens.getOrNull(idx)?.isKeyword("NOT") == true) idx++
                        if (tokens.getOrNull(idx)?.isKeyword("EXISTS") == true) idx++
                    }
                    tokens.getOrNull(idx)?.value
                } else null
            }
            "DESCRIBE", "DESC" -> tokens.getOrNull(1)?.value
            else -> null
        }
    }

    private fun resolveColumnsForTable(
        tableName: String?,
        tableColumnsMap: Map<String, List<String>>
    ): List<String>? {
        if (tableName == null) return null
        tableColumnsMap[tableName]?.let { return it }
        return tableColumnsMap.entries.firstOrNull { it.key.equals(tableName, ignoreCase = true) }?.value
    }

    private fun countInsertValuesInFirstRow(tokens: List<Token>): Int? {
        val valuesIdx = tokens.indexOfFirst { it.isKeyword("VALUES") || it.isKeyword("VALUE") }
        if (valuesIdx == -1) return null
        val openIdx = (valuesIdx + 1 until tokens.size).firstOrNull { tokens[it].isSymbol("(") } ?: return null
        var depth = 0
        var commas = 0
        var hasAnyToken = false
        for (i in openIdx + 1 until tokens.size) {
            val t = tokens[i]
            if (t.isSymbol("(")) depth++
            else if (t.isSymbol(")")) {
                if (depth == 0) return if (hasAnyToken) commas + 1 else 0
                depth--
            } else if (t.isSymbol(",") && depth == 0) {
                commas++
            } else {
                hasAnyToken = true
            }
        }
        return null
    }

    fun findClosest(target: String, candidates: List<String>, maxDist: Int = 2): String? {
        if (target.isBlank() || candidates.isEmpty()) return null
        val t = target.lowercase(Locale.ROOT)
        var best: String? = null
        var bestDist = maxDist + 1
        for (c in candidates) {
            val cl = c.lowercase(Locale.ROOT)
            if (cl == t) continue
            val d = levenshtein(t, cl)
            if (d in 1..maxDist && d < bestDist) {
                bestDist = d
                best = c
            }
        }
        return best
    }

    fun levenshtein(a: String, b: String): Int {
        if (a == b) return 0
        if (a.isEmpty()) return b.length
        if (b.isEmpty()) return a.length
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
            }
            for (j in 0..b.length) prev[j] = curr[j]
        }
        return prev[b.length]
    }
}

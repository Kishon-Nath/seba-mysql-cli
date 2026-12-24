package com.seba.mysqlcli.engine.executor

/**
 * Pure-Kotlin SQLite error mapper handling BOTH Android `android.database.sqlite.SQLiteException`
 * messages AND desktop `org.xerial:sqlite-jdbc` messages case-insensitively.
 */
object SqliteErrorMapper {

    private val NO_SUCH_TABLE_REGEX = Regex(
        """no such table:\s*['"\[]?([A-Za-z0-9_]+)""",
        RegexOption.IGNORE_CASE
    )
    private val NO_SUCH_COLUMN_REGEX = Regex(
        """no such column:\s*['"\[]?([A-Za-z0-9_.]+)""",
        RegexOption.IGNORE_CASE
    )
    private val UNIQUE_FAILED_REGEX = Regex(
        """UNIQUE constraint failed:\s*([^\n(]+)""",
        RegexOption.IGNORE_CASE
    )
    private val PK_FAILED_REGEX = Regex(
        """PRIMARY KEY constraint failed(?::\s*([^\n(]+))?""",
        RegexOption.IGNORE_CASE
    )
    private val NOT_NULL_FAILED_REGEX = Regex(
        """NOT NULL constraint failed:\s*([^\n(]+)""",
        RegexOption.IGNORE_CASE
    )

    fun map(rawMessage: String?, activeDb: String?): MysqlException {
        val msg = rawMessage?.takeIf { it.isNotBlank() } ?: "Unknown SQL error"

        NO_SUCH_TABLE_REGEX.find(msg)?.let { match ->
            val tbl = match.groupValues[1].trim()
            val dbPrefix = activeDb?.takeIf { it.isNotBlank() } ?: ""
            return MysqlErrors.tableNotFound(dbPrefix, tbl)
        }

        NO_SUCH_COLUMN_REGEX.find(msg)?.let { match ->
            val colRaw = match.groupValues[1].trim()
            val col = colRaw.substringAfterLast('.')
            return MysqlErrors.unknownColumn(col, "field list")
        }

        UNIQUE_FAILED_REGEX.find(msg)?.let { match ->
            val detail = match.groupValues[1].trim()
            return MysqlErrors.duplicateEntry(detail.ifEmpty { "value" }, "PRIMARY")
        }

        PK_FAILED_REGEX.find(msg)?.let { match ->
            val detail = match.groupValues.getOrNull(1)?.trim().orEmpty()
            return MysqlErrors.duplicateEntry(detail.ifEmpty { "value" }, "PRIMARY")
        }

        NOT_NULL_FAILED_REGEX.find(msg)?.let { match ->
            val detail = match.groupValues[1].trim()
            val col = detail.substringAfterLast('.').trim()
            return MysqlErrors.columnCannotBeNull(col.ifEmpty { "column" })
        }

        if (msg.contains("syntax error", ignoreCase = true)) {
            val near = msg.substringAfter("near", msg).substringBefore('\n').trim()
            return MysqlErrors.syntaxError(near)
        }

        return MysqlException(1064, "42000", msg, "Check your SQL syntax and try again.")
    }
}

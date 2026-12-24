package com.seba.mysqlcli.engine.metadata

import com.seba.mysqlcli.engine.driver.SqlDriver
import com.seba.mysqlcli.engine.executor.MysqlErrors
import java.time.LocalDate
import java.util.Locale

enum class MysqlBaseKind {
    INT,
    DECIMAL,
    STRING,
    DATE,
    DATETIME,
    TIME,
    YEAR
}

data class MysqlTypeSpec(
    val displayType: String,
    val sqliteType: String,
    val baseKind: MysqlBaseKind,
    val scale: Int? = null
) {
    val isNumeric: Boolean get() = baseKind == MysqlBaseKind.INT || baseKind == MysqlBaseKind.DECIMAL
}

object MysqlTypeParser {
    fun parse(rawType: String): MysqlTypeSpec {
        val cleaned = rawType.trim().replace(Regex("\\s+"), "")
        val openIdx = cleaned.indexOf('(')
        val closeIdx = cleaned.indexOf(')')
        val base = (if (openIdx >= 0) cleaned.substring(0, openIdx) else cleaned).uppercase(Locale.ROOT)
        val argsStr = if (openIdx >= 0 && closeIdx > openIdx) {
            cleaned.substring(openIdx + 1, closeIdx)
        } else null
        val args = argsStr?.split(',')?.map { it.trim() }?.filter { it.isNotEmpty() } ?: emptyList()

        return when (base) {
            "INT", "INTEGER" -> {
                val n = args.firstOrNull()?.toIntOrNull() ?: 11
                // NEVER use SQLite INTEGER PRIMARY KEY (which aliases rowid and accepts NULL)
                MysqlTypeSpec("int($n)", "INT", MysqlBaseKind.INT)
            }
            "SMALLINT" -> {
                val n = args.firstOrNull()?.toIntOrNull() ?: 6
                MysqlTypeSpec("smallint($n)", "INT", MysqlBaseKind.INT)
            }
            "TINYINT" -> {
                val n = args.firstOrNull()?.toIntOrNull() ?: 4
                MysqlTypeSpec("tinyint($n)", "INT", MysqlBaseKind.INT)
            }
            "MEDIUMINT" -> {
                val n = args.firstOrNull()?.toIntOrNull() ?: 9
                MysqlTypeSpec("mediumint($n)", "INT", MysqlBaseKind.INT)
            }
            "BIGINT" -> {
                val n = args.firstOrNull()?.toIntOrNull() ?: 20
                MysqlTypeSpec("bigint($n)", "INT", MysqlBaseKind.INT)
            }
            "CHAR" -> {
                val n = args.firstOrNull()?.toIntOrNull() ?: 1
                MysqlTypeSpec("char($n)", "TEXT COLLATE NOCASE", MysqlBaseKind.STRING)
            }
            "VARCHAR" -> {
                val n = args.firstOrNull()?.toIntOrNull()
                    ?: throw MysqlErrors.syntaxError(rawType, "VARCHAR requires a length, e.g., VARCHAR(20).")
                MysqlTypeSpec("varchar($n)", "TEXT COLLATE NOCASE", MysqlBaseKind.STRING)
            }
            "TEXT", "TINYTEXT", "MEDIUMTEXT", "LONGTEXT" -> {
                MysqlTypeSpec(base.lowercase(Locale.ROOT), "TEXT COLLATE NOCASE", MysqlBaseKind.STRING)
            }
            "FLOAT" -> {
                val (disp, scale) = if (args.size == 2) {
                    val m = args[0].toIntOrNull() ?: 10
                    val d = args[1].toIntOrNull() ?: 2
                    "float($m,$d)" to d
                } else {
                    "float" to null
                }
                MysqlTypeSpec(disp, "REAL", MysqlBaseKind.DECIMAL, scale)
            }
            "DOUBLE" -> {
                val (disp, scale) = if (args.size == 2) {
                    val m = args[0].toIntOrNull() ?: 16
                    val d = args[1].toIntOrNull() ?: 4
                    "double($m,$d)" to d
                } else {
                    "double" to null
                }
                MysqlTypeSpec(disp, "REAL", MysqlBaseKind.DECIMAL, scale)
            }
            "DECIMAL", "NUMERIC" -> {
                val m = args.getOrNull(0)?.toIntOrNull() ?: 10
                val d = args.getOrNull(1)?.toIntOrNull() ?: 0
                MysqlTypeSpec("decimal($m,$d)", "REAL", MysqlBaseKind.DECIMAL, d)
            }
            "DATE" -> MysqlTypeSpec("date", "TEXT", MysqlBaseKind.DATE)
            "DATETIME" -> MysqlTypeSpec("datetime", "TEXT", MysqlBaseKind.DATETIME)
            "TIME" -> MysqlTypeSpec("time", "TEXT", MysqlBaseKind.TIME)
            "YEAR" -> {
                val n = args.firstOrNull()?.toIntOrNull() ?: 4
                MysqlTypeSpec("year($n)", "INT", MysqlBaseKind.YEAR)
            }
            else -> throw MysqlErrors.syntaxError(
                rawType,
                "Unsupported data type '$base'. Try INT, SMALLINT, CHAR(n), VARCHAR(n), TEXT, FLOAT(m,d), DECIMAL(m,d), or DATE."
            )
        }
    }
}

object DateNormalizer {
    private val DATE_REGEX = Regex("^(\\d{4})[-/](\\d{1,2})[-/](\\d{1,2})$")

    /**
     * Validates and zero-pads MySQL DATE strings:
     * `'2014-3-15'` -> `'2014-03-15'`, `'2014-1-5'` -> `'2014-01-05'`.
     * Throws ERROR 1292 on invalid dates.
     */
    fun normalizeDate(raw: String, colName: String, rowIndex: Int = 1): String {
        val trimmed = raw.trim()
        val match = DATE_REGEX.matchEntire(trimmed)
            ?: throw MysqlErrors.invalidDateValue(raw, colName, rowIndex)
        val year = match.groupValues[1].toIntOrNull()
            ?: throw MysqlErrors.invalidDateValue(raw, colName, rowIndex)
        val month = match.groupValues[2].toIntOrNull()
            ?: throw MysqlErrors.invalidDateValue(raw, colName, rowIndex)
        val day = match.groupValues[3].toIntOrNull()
            ?: throw MysqlErrors.invalidDateValue(raw, colName, rowIndex)
        try {
            val date = LocalDate.of(year, month, day)
            return String.format(Locale.US, "%04d-%02d-%02d", date.year, date.monthValue, date.dayOfMonth)
        } catch (_: Exception) {
            throw MysqlErrors.invalidDateValue(raw, colName, rowIndex)
        }
    }
}

data class ColumnMeta(
    val tableName: String,
    val ordinalPosition: Int,
    val colName: String,
    val mysqlType: String,
    val isNullable: Boolean,
    val keyType: String = "", // "PRI", "UNI", or ""
    val defaultVal: String? = null,
    val extra: String = ""
) {
    val typeSpec: MysqlTypeSpec get() = MysqlTypeParser.parse(mysqlType)
    val isPrimaryKey: Boolean get() = keyType.equals("PRI", ignoreCase = true)
    val isUnique: Boolean get() = keyType.equals("UNI", ignoreCase = true)
}

/**
 * Manages the hidden `_mysql_meta` table inside each SQLite database to preserve exact
 * MySQL 5.6 metadata (`Field`, `Type`, `Null`, `Key`, `Default`, `Extra`) and case-insensitive
 * lookup with display-case preservation.
 */
object SchemaCatalog {
    const val META_TABLE = "_mysql_meta"
    val SYSTEM_DATABASES = listOf("information_schema", "mysql", "performance_schema", "test")

    fun isSystemDatabase(name: String): Boolean =
        SYSTEM_DATABASES.any { it.equals(name, ignoreCase = true) }

    fun ensureMetaTable(driver: SqlDriver) {
        driver.execute(
            """
            CREATE TABLE IF NOT EXISTS "$META_TABLE" (
                table_name TEXT NOT NULL COLLATE NOCASE,
                ordinal_position INTEGER NOT NULL,
                col_name TEXT NOT NULL COLLATE NOCASE,
                mysql_type TEXT NOT NULL,
                is_nullable TEXT NOT NULL,
                key_type TEXT NOT NULL,
                default_val TEXT,
                extra TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
    }

    fun listTables(driver: SqlDriver): List<String> {
        ensureMetaTable(driver)
        val res = driver.query(
            """
            SELECT DISTINCT table_name FROM "$META_TABLE"
            ORDER BY table_name COLLATE NOCASE ASC
            """.trimIndent()
        )
        return res.rows.mapNotNull { it[0]?.toString() }
    }

    fun resolveTableName(driver: SqlDriver, tableName: String): String? {
        ensureMetaTable(driver)
        val escaped = sqlLiteral(tableName)
        val res = driver.query(
            """
            SELECT table_name FROM "$META_TABLE"
            WHERE table_name = $escaped COLLATE NOCASE
            LIMIT 1
            """.trimIndent()
        )
        return res.rows.firstOrNull()?.get(0)?.toString()
    }

    fun getColumns(driver: SqlDriver, tableName: String): List<ColumnMeta> {
        ensureMetaTable(driver)
        val escaped = sqlLiteral(tableName)
        val res = driver.query(
            """
            SELECT table_name, ordinal_position, col_name, mysql_type,
                   is_nullable, key_type, default_val, extra
            FROM "$META_TABLE"
            WHERE table_name = $escaped COLLATE NOCASE
            ORDER BY ordinal_position ASC
            """.trimIndent()
        )
        return res.rows.map { row ->
            ColumnMeta(
                tableName = row[0]?.toString() ?: tableName,
                ordinalPosition = (row[1] as? Number)?.toInt() ?: 0,
                colName = row[2]?.toString() ?: "",
                mysqlType = row[3]?.toString() ?: "",
                isNullable = (row[4]?.toString() ?: "YES").equals("YES", ignoreCase = true),
                keyType = row[5]?.toString() ?: "",
                defaultVal = row[6]?.toString(),
                extra = row[7]?.toString() ?: ""
            )
        }
    }

    fun saveTableMeta(driver: SqlDriver, tableName: String, columns: List<ColumnMeta>) {
        ensureMetaTable(driver)
        deleteTableMeta(driver, tableName)
        columns.forEachIndexed { idx, col ->
            val nullStr = if (col.isNullable && !col.isPrimaryKey) "YES" else "NO"
            val defaultSql = col.defaultVal?.let { sqlLiteral(it) } ?: "NULL"
            driver.execute(
                """
                INSERT INTO "$META_TABLE"
                    (table_name, ordinal_position, col_name, mysql_type, is_nullable, key_type, default_val, extra)
                VALUES (
                    ${sqlLiteral(tableName)},
                    ${idx + 1},
                    ${sqlLiteral(col.colName)},
                    ${sqlLiteral(col.mysqlType)},
                    ${sqlLiteral(nullStr)},
                    ${sqlLiteral(col.keyType)},
                    $defaultSql,
                    ${sqlLiteral(col.extra)}
                )
                """.trimIndent()
            )
        }
    }

    fun deleteTableMeta(driver: SqlDriver, tableName: String) {
        ensureMetaTable(driver)
        driver.execute(
            """DELETE FROM "$META_TABLE" WHERE table_name = ${sqlLiteral(tableName)} COLLATE NOCASE"""
        )
    }

    fun renameTableMeta(driver: SqlDriver, oldName: String, newName: String) {
        ensureMetaTable(driver)
        driver.execute(
            """
            UPDATE "$META_TABLE"
            SET table_name = ${sqlLiteral(newName)}
            WHERE table_name = ${sqlLiteral(oldName)} COLLATE NOCASE
            """.trimIndent()
        )
    }

    fun sqlLiteral(value: String): String = "'${value.replace("'", "''")}'"

    fun quoteIdent(name: String): String = "\"${name.replace("\"", "\"\"")}\""
}

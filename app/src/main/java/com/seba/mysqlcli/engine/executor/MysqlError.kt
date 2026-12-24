package com.seba.mysqlcli.engine.executor

/**
 * Exception carrying an authentic MySQL 5.6 error code, SQLSTATE, message,
 * and optional student-friendly hint shown when Exam Hint Mode is enabled.
 */
class MysqlException(
    val code: Int,
    val sqlState: String,
    override val message: String,
    val hint: String? = null
) : RuntimeException(message) {
    fun formatMysqlError(): String = "ERROR $code ($sqlState): $message"
}

object MysqlErrors {
    fun syntaxError(near: String, hint: String? = null): MysqlException {
        val snippet = near.trim().take(48)
        return MysqlException(
            code = 1064,
            sqlState = "42000",
            message = "You have an error in your SQL syntax; check the manual that corresponds to your MySQL server version for the right syntax to use near '$snippet' at line 1",
            hint = hint ?: "Check spelling, quotes, parentheses, and make sure the statement ends with ';'."
        )
    }

    fun noDatabaseSelected() = MysqlException(
        code = 1046,
        sqlState = "3D000",
        message = "No database selected",
        hint = "Did you forget to run 'USE database_name;' first?"
    )

    fun unknownDatabase(db: String) = MysqlException(
        code = 1049,
        sqlState = "42000",
        message = "Unknown database '$db'",
        hint = "Run 'SHOW DATABASES;' to see existing databases or 'CREATE DATABASE $db;' to create it."
    )

    fun databaseExists(db: String) = MysqlException(
        code = 1007,
        sqlState = "HY000",
        message = "Can't create database '$db'; database exists",
        hint = "Use 'USE $db;' to switch to it, or 'CREATE DATABASE IF NOT EXISTS $db;'."
    )

    fun cantDropDatabase(db: String) = MysqlException(
        code = 1008,
        sqlState = "HY000",
        message = "Can't drop database '$db'; database doesn't exist",
        hint = "Check the database name with 'SHOW DATABASES;' or use 'DROP DATABASE IF EXISTS $db;'."
    )

    fun tableExists(tbl: String) = MysqlException(
        code = 1050,
        sqlState = "42S01",
        message = "Table '$tbl' already exists",
        hint = "Run 'SHOW TABLES;' to inspect tables or use 'CREATE TABLE IF NOT EXISTS $tbl (...)'."
    )

    fun tableNotFound(db: String, tbl: String) = MysqlException(
        code = 1146,
        sqlState = "42S02",
        message = "Table '$db.$tbl' doesn't exist",
        hint = "Check table spelling using 'SHOW TABLES;'."
    )

    fun unknownColumn(col: String, where: String = "field list") = MysqlException(
        code = 1054,
        sqlState = "42S22",
        message = "Unknown column '$col' in '$where'",
        hint = "Run 'DESCRIBE table_name;' to verify the exact column names."
    )

    fun duplicateColumn(col: String) = MysqlException(
        code = 1060,
        sqlState = "42S21",
        message = "Duplicate column name '$col'",
        hint = "Choose a different column name that does not already exist in the table."
    )

    fun duplicateEntry(value: String, key: String = "PRIMARY") = MysqlException(
        code = 1062,
        sqlState = "23000",
        message = "Duplicate entry '$value' for key '$key'",
        hint = "PRIMARY KEY and UNIQUE columns cannot have duplicate values."
    )

    fun columnCannotBeNull(col: String) = MysqlException(
        code = 1048,
        sqlState = "23000",
        message = "Column '$col' cannot be null",
        hint = "This column is marked NOT NULL or PRIMARY KEY; provide a non-NULL value."
    )

    fun columnCountMismatch(row: Int) = MysqlException(
        code = 1136,
        sqlState = "21S01",
        message = "Column count doesn't match value count at row $row",
        hint = "Make sure the number of VALUES matches the number of columns in the table (or column list)."
    )

    fun invalidDateValue(value: String, col: String, row: Int) = MysqlException(
        code = 1292,
        sqlState = "22007",
        message = "Incorrect date value: '$value' for column '$col' at row $row",
        hint = "Use 'YYYY-MM-DD' format (e.g., '2014-01-18' or '2014-3-15')."
    )

    fun multiplePrimaryKey() = MysqlException(
        code = 1068,
        sqlState = "42000",
        message = "Multiple primary key defined",
        hint = "A table can only have one PRIMARY KEY. Use 'ALTER TABLE tbl DROP PRIMARY KEY;' first."
    )

    fun cantDropPrimaryKey() = MysqlException(
        code = 1091,
        sqlState = "42000",
        message = "Can't DROP 'PRIMARY'; check that column/key exists",
        hint = "Run 'DESCRIBE table_name;' to check if a PRIMARY KEY is currently defined."
    )

    fun cantDropColumn(col: String) = MysqlException(
        code = 1091,
        sqlState = "42000",
        message = "Can't DROP '$col'; check that column/key exists",
        hint = "Run 'DESCRIBE table_name;' to verify the column name."
    )

    fun cantDropAllColumns() = MysqlException(
        code = 1090,
        sqlState = "42000",
        message = "You can't delete all columns with ALTER TABLE; use DROP TABLE instead",
        hint = "A table must keep at least one column."
    )

    fun accessDeniedSystemDb(db: String) = MysqlException(
        code = 1044,
        sqlState = "42000",
        message = "Access denied for user 'root'@'localhost' to database '$db'",
        hint = "System databases ($db) are protected and cannot be modified or dropped."
    )

    fun savepointNotFound(name: String) = MysqlException(
        code = 1305,
        sqlState = "42000",
        message = "SAVEPOINT $name does not exist",
        hint = "Create the savepoint first with 'SAVEPOINT $name;' inside a transaction."
    )
}

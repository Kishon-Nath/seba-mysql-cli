package com.seba.mysqlcli.engine.parser

import java.util.Locale

/**
 * MySQL 5.6 reserved keywords used to validate unquoted table/database names
 * per SEBA Class 10 textbook Section 3.3.1 (Table Naming Rules).
 */
object MysqlReservedWords {
    val RESERVED: Set<String> = setOf(
        "ADD", "ALL", "ALTER", "ANALYZE", "AND", "AS", "ASC", "BEFORE", "BETWEEN",
        "BIGINT", "BINARY", "BLOB", "BOTH", "BY", "CALL", "CASCADE", "CASE",
        "CHANGE", "CHAR", "CHARACTER", "CHECK", "COLLATE", "COLUMN", "CONDITION",
        "CONSTRAINT", "CONTINUE", "CONVERT", "CREATE", "CROSS", "DATABASE",
        "DATABASES", "DECIMAL", "DECLARE", "DEFAULT", "DELETE", "DESC", "DESCRIBE",
        "DISTINCT", "DIV", "DOUBLE", "DROP", "DUAL", "ELSE", "ELSEIF", "ENCLOSED",
        "EXISTS", "EXPLAIN", "FALSE", "FLOAT", "FOR", "FORCE", "FOREIGN", "FROM",
        "FULLTEXT", "GRANT", "GROUP", "HAVING", "IF", "IGNORE", "IN", "INDEX",
        "INNER", "INSERT", "INT", "INTEGER", "INTERVAL", "INTO", "IS", "JOIN",
        "KEY", "KEYS", "KILL", "LEADING", "LEFT", "LIKE", "LIMIT", "LINES", "LOAD",
        "LOCK", "LONG", "LONGBLOB", "LONGTEXT", "LOOP", "MATCH", "MEDIUMBLOB",
        "MEDIUMINT", "MEDIUMTEXT", "MOD", "NATURAL", "NOT", "NULL", "NUMERIC",
        "ON", "OPTIMIZE", "OPTION", "OR", "ORDER", "OUTER", "PRIMARY", "PROCEDURE",
        "PURGE", "RANGE", "READ", "REAL", "REFERENCES", "REGEXP", "RELEASE",
        "RENAME", "REPEAT", "REPLACE", "REQUIRE", "RESTRICT", "RETURN", "REVOKE",
        "RIGHT", "RLIKE", "SCHEMA", "SCHEMAS", "SELECT", "SEPARATOR", "SET",
        "SHOW", "SMALLINT", "SPATIAL", "SQL", "SSL", "TABLE", "TERMINATED",
        "THEN", "TINYBLOB", "TINYINT", "TINYTEXT", "TO", "TRAILING", "TRIGGER",
        "TRUE", "UNDO", "UNION", "UNIQUE", "UNLOCK", "UNSIGNED", "UPDATE", "USAGE",
        "USE", "USING", "VALUES", "VARBINARY", "VARCHAR", "WHEN", "WHERE", "WHILE",
        "WITH", "WRITE", "XOR", "ZEROFILL"
    )

    fun isReserved(word: String): Boolean =
        word.uppercase(Locale.ROOT) in RESERVED
}

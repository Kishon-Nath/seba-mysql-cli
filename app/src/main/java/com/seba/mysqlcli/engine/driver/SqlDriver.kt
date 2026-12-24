package com.seba.mysqlcli.engine.driver

/**
 * Result of executing a SQL query returning rows.
 */
data class RawResult(
    val columns: List<String>,
    val rows: List<List<Any?>>,
    val columnAffinities: List<ColumnAffinity> = emptyList()
)

enum class ColumnAffinity {
    NULL,
    INTEGER,
    REAL,
    TEXT,
    BLOB
}

/**
 * Pure Kotlin database driver abstraction so the entire MySQL 5.6 compatibility
 * engine runs identically on Android SQLite (production) and sqlite-jdbc (JVM unit tests).
 */
interface SqlDriver {
    /** Execute a DDL/DML statement and return affected row count where applicable. */
    fun execute(sql: String): Int

    /** Execute a query returning columns and typed cell values. */
    fun query(sql: String): RawResult

    /** Start an explicit transaction (`BEGIN`). */
    fun beginTransaction()

    /** Commit the active transaction (`COMMIT`). */
    fun commit()

    /** Roll back the active transaction (`ROLLBACK`). */
    fun rollback()

    /** Create a named savepoint (`SAVEPOINT name`). */
    fun savepoint(name: String)

    /** Roll back to a named savepoint (`ROLLBACK TO SAVEPOINT name`). */
    fun rollbackTo(name: String)

    /** Release a named savepoint (`RELEASE SAVEPOINT name`). */
    fun releaseSavepoint(name: String)

    /** Close the underlying database handle. */
    fun close()
}

/**
 * Storage abstraction managing one SQLite `.db` file per user database,
 * with case-insensitive lookup while preserving display casing.
 */
interface DatabaseStorage {
    /** Returns all user-created database display names sorted alphabetically (case-insensitive). */
    fun listUserDatabases(): List<String>

    /** Returns the preserved display name if the database exists (case-insensitive), or null. */
    fun resolveDatabaseName(name: String): String?

    /** Opens an existing database by name (case-insensitive). */
    fun openDatabase(name: String): SqlDriver

    /** Creates a new database with the given display name and returns its driver. */
    fun createDatabase(name: String): SqlDriver

    /** Permanently deletes a database file and registry entry. Returns true if deleted. */
    fun dropDatabase(name: String): Boolean

    /** Closes all open handles and removes all user databases. */
    fun resetAllDatabases()

    /** Returns an in-memory SQLite driver for constant queries like `SELECT 1 + 1;` or `SELECT VERSION();`. */
    fun openMemoryDriver(): SqlDriver
}

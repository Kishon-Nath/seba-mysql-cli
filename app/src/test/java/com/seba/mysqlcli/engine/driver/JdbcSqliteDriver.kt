package com.seba.mysqlcli.engine.driver

import java.io.File
import java.sql.Connection
import java.sql.DriverManager
import java.sql.Types

/**
 * JVM unit-test SQLite driver backed by `org.xerial:sqlite-jdbc` so all engine tests
 * run natively against real SQLite inside `./gradlew testDebugUnitTest`.
 */
class JdbcSqliteDriver(private val conn: Connection) : SqlDriver {

    constructor(dbFile: File) : this(DriverManager.getConnection("jdbc:sqlite:${dbFile.absolutePath}"))

    init {
        conn.autoCommit = true
        conn.createStatement().use { it.execute("PRAGMA foreign_keys = OFF;") }
    }

    override fun execute(sql: String): Int {
        conn.createStatement().use { stmt ->
            stmt.execute(sql)
            val count = stmt.updateCount
            return if (count >= 0) count else 0
        }
    }

    override fun query(sql: String): RawResult {
        conn.createStatement().use { stmt ->
            stmt.executeQuery(sql).use { rs ->
                val meta = rs.metaData
                val colCount = meta.columnCount
                val columns = (1..colCount).map { meta.getColumnLabel(it) }
                val rows = mutableListOf<List<Any?>>()
                val affinities = MutableList(colCount) { ColumnAffinity.NULL }

                while (rs.next()) {
                    val row = ArrayList<Any?>(colCount)
                    for (i in 1..colCount) {
                        val value = rs.getObject(i)
                        if (value == null) {
                            row.add(null)
                        } else {
                            when (value) {
                                is Int -> {
                                    if (affinities[i - 1] == ColumnAffinity.NULL) {
                                        affinities[i - 1] = ColumnAffinity.INTEGER
                                    }
                                    row.add(value.toLong())
                                }
                                is Long -> {
                                    if (affinities[i - 1] == ColumnAffinity.NULL) {
                                        affinities[i - 1] = ColumnAffinity.INTEGER
                                    }
                                    row.add(value)
                                }
                                is Double, is Float -> {
                                    affinities[i - 1] = ColumnAffinity.REAL
                                    row.add((value as Number).toDouble())
                                }
                                is String -> {
                                    affinities[i - 1] = ColumnAffinity.TEXT
                                    row.add(value)
                                }
                                is ByteArray -> {
                                    affinities[i - 1] = ColumnAffinity.BLOB
                                    row.add(value)
                                }
                                else -> {
                                    when (meta.getColumnType(i)) {
                                        Types.INTEGER -> row.add(rs.getLong(i))
                                        Types.REAL, Types.FLOAT, Types.DOUBLE -> row.add(rs.getDouble(i))
                                        else -> row.add(value.toString())
                                    }
                                }
                            }
                        }
                    }
                    rows.add(row)
                }
                return RawResult(columns = columns, rows = rows, columnAffinities = affinities)
            }
        }
    }

    override fun beginTransaction() {
        conn.createStatement().use { it.execute("BEGIN") }
    }

    override fun commit() {
        conn.createStatement().use { it.execute("COMMIT") }
    }

    override fun rollback() {
        conn.createStatement().use { it.execute("ROLLBACK") }
    }

    override fun savepoint(name: String) {
        conn.createStatement().use { it.execute("SAVEPOINT \"${name.replace("\"", "\"\"")}\"") }
    }

    override fun rollbackTo(name: String) {
        conn.createStatement().use { it.execute("ROLLBACK TO SAVEPOINT \"${name.replace("\"", "\"\"")}\"") }
    }

    override fun releaseSavepoint(name: String) {
        conn.createStatement().use { it.execute("RELEASE SAVEPOINT \"${name.replace("\"", "\"\"")}\"") }
    }

    override fun close() {
        if (!conn.isClosed) {
            conn.close()
        }
    }

    companion object {
        fun createStorage(rootDir: File): DatabaseStorage {
            return FileDatabaseStorage(
                rootDir = rootDir,
                driverFactory = { file -> JdbcSqliteDriver(file) },
                memoryDriverFactory = { JdbcSqliteDriver(DriverManager.getConnection("jdbc:sqlite::memory:")) }
            )
        }
    }
}

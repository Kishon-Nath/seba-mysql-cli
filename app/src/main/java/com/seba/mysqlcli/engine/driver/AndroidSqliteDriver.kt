package com.seba.mysqlcli.engine.driver

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import java.io.File
import java.util.Locale

/**
 * Production Android SQLite driver backed by `android.database.sqlite.SQLiteDatabase`.
 *
 * Key real-Android safeguards:
 * 1. Uses `compileStatement(sql).use { it.executeUpdateDelete() }` for INSERT/UPDATE/DELETE
 *    so SQLite computes `sqlite3_changes()` atomically on the exact same connection (never
 *    returning 0 from `execSQL` + pooled `SELECT changes()`), and always closes statements.
 * 2. Always closes `SELECT` cursors via `.use { }`.
 * 3. Uses Android's `beginTransaction()` / `setTransactionSuccessful()` / `endTransaction()`
 *    to pin the write connection safely in `SQLiteSession` so `SAVEPOINT`, `ROLLBACK TO`,
 *    and `RELEASE SAVEPOINT` execute on the exact same connection without locking errors.
 * 4. Avoids the API 26–27 `DatabaseUtils.getSqlStatementType("ROL...")` bug where
 *    `ROLLBACK TO SAVEPOINT` was misclassified as `STATEMENT_ABORT` and ended the outer
 *    transaction prematurely.
 */
class AndroidSqliteDriver(private val db: SQLiteDatabase) : SqlDriver {

    constructor(dbFile: File) : this(SQLiteDatabase.openOrCreateDatabase(dbFile, null))

    init {
        db.execSQL("PRAGMA foreign_keys = OFF;")
    }

    override fun execute(sql: String): Int {
        val leadingKeyword = extractLeadingKeyword(sql)
        return when (leadingKeyword) {
            "INSERT", "UPDATE", "DELETE" -> {
                db.compileStatement(sql).use { stmt ->
                    stmt.executeUpdateDelete()
                }
            }
            else -> {
                db.execSQL(sql)
                0
            }
        }
    }

    override fun query(sql: String): RawResult {
        return db.rawQuery(sql, null).use { c ->
            val columns = c.columnNames.toList()
            val rows = mutableListOf<List<Any?>>()
            val affinities = MutableList(columns.size) { ColumnAffinity.NULL }
            while (c.moveToNext()) {
                val row = ArrayList<Any?>(columns.size)
                for (i in columns.indices) {
                    val type = c.getType(i)
                    when (type) {
                        Cursor.FIELD_TYPE_NULL -> row.add(null)
                        Cursor.FIELD_TYPE_INTEGER -> {
                            if (affinities[i] == ColumnAffinity.NULL) {
                                affinities[i] = ColumnAffinity.INTEGER
                            }
                            row.add(c.getLong(i))
                        }
                        Cursor.FIELD_TYPE_FLOAT -> {
                            affinities[i] = ColumnAffinity.REAL
                            row.add(c.getDouble(i))
                        }
                        Cursor.FIELD_TYPE_STRING -> {
                            if (affinities[i] == ColumnAffinity.NULL ||
                                affinities[i] == ColumnAffinity.INTEGER ||
                                affinities[i] == ColumnAffinity.REAL
                            ) {
                                affinities[i] = ColumnAffinity.TEXT
                            }
                            row.add(c.getString(i))
                        }
                        Cursor.FIELD_TYPE_BLOB -> {
                            affinities[i] = ColumnAffinity.BLOB
                            row.add(c.getBlob(i))
                        }
                        else -> row.add(c.getString(i))
                    }
                }
                rows.add(row)
            }
            RawResult(columns = columns, rows = rows, columnAffinities = affinities)
        }
    }

    override fun beginTransaction() {
        if (!db.inTransaction()) {
            db.beginTransaction()
        }
    }

    override fun commit() {
        if (db.inTransaction()) {
            db.setTransactionSuccessful()
            db.endTransaction()
        }
    }

    override fun rollback() {
        if (db.inTransaction()) {
            db.endTransaction()
        }
    }

    override fun savepoint(name: String) {
        val quoted = escapeIdent(name)
        db.execSQL("SAVEPOINT \"$quoted\"")
    }

    override fun rollbackTo(name: String) {
        val quoted = escapeIdent(name)
        // On API 26–27, DatabaseUtils.getSqlStatementType() inspects only the "ROL" prefix
        // and misclassifies ROLLBACK TO as STATEMENT_ABORT, terminating the outer transaction.
        // Leading semicolon bypasses executeSpecial() on those API levels; API 28+ handles it natively.
        val sql = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            ";ROLLBACK TO SAVEPOINT \"$quoted\";"
        } else {
            "ROLLBACK TO SAVEPOINT \"$quoted\""
        }
        db.execSQL(sql)
    }

    override fun releaseSavepoint(name: String) {
        val quoted = escapeIdent(name)
        db.execSQL("RELEASE SAVEPOINT \"$quoted\"")
    }

    override fun close() {
        if (db.isOpen) {
            if (db.inTransaction()) {
                try {
                    db.endTransaction()
                } catch (_: Exception) {
                }
            }
            db.close()
        }
    }

    private fun escapeIdent(name: String): String = name.replace("\"", "\"\"")

    private fun extractLeadingKeyword(sql: String): String {
        var i = 0
        val n = sql.length
        while (i < n) {
            val ch = sql[i]
            val next = if (i + 1 < n) sql[i + 1] else '\u0000'
            when {
                ch.isWhitespace() -> i++
                ch == '-' && next == '-' -> {
                    while (i < n && sql[i] != '\n') i++
                }
                ch == '/' && next == '*' -> {
                    i += 2
                    while (i + 1 < n && !(sql[i] == '*' && sql[i + 1] == '/')) i++
                    i = if (i + 1 < n) i + 2 else n
                }
                else -> break
            }
        }
        val start = i
        while (i < n && sql[i].isLetter()) i++
        return sql.substring(start, i).uppercase(Locale.ROOT)
    }

    companion object {
        fun createStorage(context: Context): DatabaseStorage {
            val dir = File(context.filesDir, "databases")
            return FileDatabaseStorage(
                rootDir = dir,
                driverFactory = { file -> AndroidSqliteDriver(file) },
                memoryDriverFactory = { AndroidSqliteDriver(SQLiteDatabase.create(null)) }
            )
        }
    }
}

package com.seba.mysqlcli.engine.driver

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import java.io.File

/**
 * Production Android SQLite driver backed by `android.database.sqlite.SQLiteDatabase`.
 * Uses raw `BEGIN`/`COMMIT`/`ROLLBACK`/`SAVEPOINT` statements directly so savepoints
 * work identically to standard SQLite / MySQL TCL on Android API 26+.
 */
class AndroidSqliteDriver(private val db: SQLiteDatabase) : SqlDriver {

    constructor(dbFile: File) : this(SQLiteDatabase.openOrCreateDatabase(dbFile, null))

    init {
        db.execSQL("PRAGMA foreign_keys = OFF;")
    }

    override fun execute(sql: String): Int {
        db.execSQL(sql)
        return readChangesCount()
    }

    override fun query(sql: String): RawResult {
        val cursor = db.rawQuery(sql, null)
        return cursor.use { c ->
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
        db.execSQL("BEGIN")
    }

    override fun commit() {
        db.execSQL("COMMIT")
    }

    override fun rollback() {
        db.execSQL("ROLLBACK")
    }

    override fun savepoint(name: String) {
        db.execSQL("SAVEPOINT \"${name.replace("\"", "\"\"")}\"")
    }

    override fun rollbackTo(name: String) {
        db.execSQL("ROLLBACK TO SAVEPOINT \"${name.replace("\"", "\"\"")}\"")
    }

    override fun releaseSavepoint(name: String) {
        db.execSQL("RELEASE SAVEPOINT \"${name.replace("\"", "\"\"")}\"")
    }

    override fun close() {
        if (db.isOpen) {
            db.close()
        }
    }

    private fun readChangesCount(): Int {
        return try {
            db.rawQuery("SELECT changes()", null).use { c ->
                if (c.moveToFirst()) c.getInt(0) else 0
            }
        } catch (_: Exception) {
            0
        }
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

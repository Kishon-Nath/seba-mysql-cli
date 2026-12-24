package com.seba.mysqlcli.engine.driver

import java.io.File
import java.util.Locale

/**
 * Shared file-backed database storage implementation used by both Android production
 * (`context.filesDir/databases`) and JVM unit tests (`tempDir/databases`).
 *
 * Uses a tiny plain-text registry (`_mysql_db_registry.txt`) mapping lowercase keys to
 * preserved display casing so `CREATE DATABASE SCHOOL;` displays `SCHOOL` while
 * `USE school;` and `DROP DATABASE School;` resolve case-insensitively.
 */
class FileDatabaseStorage(
    private val rootDir: File,
    private val driverFactory: (File) -> SqlDriver,
    private val memoryDriverFactory: () -> SqlDriver
) : DatabaseStorage {

    private val registryFile = File(rootDir, "_mysql_db_registry.txt")
    private val registry = linkedMapOf<String, String>() // lowercase -> displayName
    private val openDrivers = linkedMapOf<String, SqlDriver>() // lowercase -> driver
    private var memoryDriver: SqlDriver? = null

    init {
        rootDir.mkdirs()
        loadRegistry()
        reconcileWithDisk()
    }

    @Synchronized
    override fun listUserDatabases(): List<String> {
        return registry.values.sortedWith(String.CASE_INSENSITIVE_ORDER)
    }

    @Synchronized
    override fun resolveDatabaseName(name: String): String? {
        return registry[name.lowercase(Locale.ROOT)]
    }

    @Synchronized
    override fun openDatabase(name: String): SqlDriver {
        val key = name.lowercase(Locale.ROOT)
        val display = registry[key]
            ?: throw IllegalStateException("Database does not exist: $name")
        openDrivers[key]?.let { return it }
        val file = dbFile(display)
        val driver = driverFactory(file)
        openDrivers[key] = driver
        return driver
    }

    @Synchronized
    override fun createDatabase(name: String): SqlDriver {
        rootDir.mkdirs()
        val key = name.lowercase(Locale.ROOT)
        val file = dbFile(key)
        val driver = driverFactory(file)
        registry[key] = name
        openDrivers[key] = driver
        saveRegistry()
        return driver
    }

    @Synchronized
    override fun dropDatabase(name: String): Boolean {
        val key = name.lowercase(Locale.ROOT)
        val existing = registry.remove(key) ?: return false
        openDrivers.remove(key)?.let {
            try {
                it.close()
            } catch (_: Exception) {
            }
        }
        val file1 = dbFile(key)
        val file2 = dbFile(existing)
        val deleted1 = deleteSqliteFiles(file1)
        val deleted2 = if (file2.absolutePath != file1.absolutePath) deleteSqliteFiles(file2) else false
        saveRegistry()
        return deleted1 || deleted2 || true
    }

    @Synchronized
    override fun resetAllDatabases() {
        openDrivers.values.forEach {
            try {
                it.close()
            } catch (_: Exception) {
            }
        }
        openDrivers.clear()
        registry.clear()
        rootDir.listFiles()?.forEach { file ->
            if (file.isFile && (file.name.endsWith(".db") ||
                    file.name.endsWith(".db-journal") ||
                    file.name.endsWith(".db-wal") ||
                    file.name.endsWith(".db-shm") ||
                    file.name == registryFile.name)
            ) {
                file.delete()
            }
        }
        saveRegistry()
    }

    @Synchronized
    override fun openMemoryDriver(): SqlDriver {
        memoryDriver?.let { return it }
        val d = memoryDriverFactory()
        memoryDriver = d
        return d
    }

    private fun dbFile(name: String): File {
        // Store filename in lowercase for predictable case-insensitive lookup across filesystems.
        val lowerFile = File(rootDir, "${name.lowercase(Locale.ROOT)}.db")
        val exactFile = File(rootDir, "$name.db")
        return if (exactFile.exists() && !lowerFile.exists()) exactFile else lowerFile
    }

    private fun deleteSqliteFiles(dbFile: File): Boolean {
        var any = false
        for (suffix in listOf("", "-journal", "-wal", "-shm")) {
            val f = File(dbFile.parentFile, dbFile.name + suffix)
            if (f.exists() && f.delete()) {
                any = true
            }
        }
        return any
    }

    private fun loadRegistry() {
        registry.clear()
        if (!registryFile.exists()) return
        registryFile.readLines(Charsets.UTF_8).forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isNotEmpty()) {
                registry[trimmed.lowercase(Locale.ROOT)] = trimmed
            }
        }
    }

    private fun reconcileWithDisk() {
        var changed = false
        // Drop registry entries whose .db file vanished.
        val missingKeys = registry.filter { (key, display) ->
            !File(rootDir, "$key.db").exists() && !File(rootDir, "$display.db").exists()
        }.keys.toList()
        missingKeys.forEach {
            registry.remove(it)
            changed = true
        }
        // Register orphan .db files found on disk.
        rootDir.listFiles()?.filter { it.isFile && it.name.endsWith(".db") }?.forEach { file ->
            val base = file.name.removeSuffix(".db")
            val key = base.lowercase(Locale.ROOT)
            if (key !in registry) {
                registry[key] = base
                changed = true
            }
        }
        if (changed) saveRegistry()
    }

    private fun saveRegistry() {
        rootDir.mkdirs()
        val content = registry.values.joinToString("\n")
        registryFile.writeText(content, Charsets.UTF_8)
    }
}

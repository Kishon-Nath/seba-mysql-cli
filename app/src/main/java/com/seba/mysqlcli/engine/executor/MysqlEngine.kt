package com.seba.mysqlcli.engine.executor

import com.seba.mysqlcli.data.explorer.ColumnSchemaSummary
import com.seba.mysqlcli.data.explorer.DbExplorerSnapshot
import com.seba.mysqlcli.data.explorer.DbSummary
import com.seba.mysqlcli.data.explorer.TableSchemaSummary
import com.seba.mysqlcli.engine.driver.DatabaseStorage
import com.seba.mysqlcli.engine.driver.RawResult
import com.seba.mysqlcli.engine.driver.SqlDriver
import com.seba.mysqlcli.engine.formatter.AsciiTableFormatter
import com.seba.mysqlcli.engine.lexer.SqlTokenizer
import com.seba.mysqlcli.engine.lexer.Token
import com.seba.mysqlcli.engine.lexer.TokenType
import com.seba.mysqlcli.engine.metadata.ColumnMeta
import com.seba.mysqlcli.engine.metadata.DateNormalizer
import com.seba.mysqlcli.engine.metadata.MysqlBaseKind
import com.seba.mysqlcli.engine.metadata.MysqlTypeParser
import com.seba.mysqlcli.engine.metadata.SchemaCatalog
import com.seba.mysqlcli.engine.parser.AlterAction
import com.seba.mysqlcli.engine.parser.ColumnPosition
import com.seba.mysqlcli.engine.parser.DdlParser
import com.seba.mysqlcli.engine.parser.DmlParser
import com.seba.mysqlcli.engine.parser.DqlRewriter
import com.seba.mysqlcli.engine.parser.ExpressionRewriter
import com.seba.mysqlcli.engine.parser.ParsedDelete
import com.seba.mysqlcli.engine.parser.ParsedInsert
import com.seba.mysqlcli.engine.parser.ParsedStatement
import com.seba.mysqlcli.engine.parser.ParsedUpdate
import java.util.Locale

data class TableSchemaInfo(
    val tableName: String,
    val columns: List<ColumnMeta>
)

data class DbSchemaSnapshot(
    val activeDatabase: String?,
    val userDatabases: List<String>,
    val tables: List<TableSchemaInfo>
)

data class CommandOutput(
    val text: String,
    val isError: Boolean = false,
    val hint: String? = null,
    val isTable: Boolean = false,
    val activeDatabase: String? = null,
    val inTransaction: Boolean = false,
    val elapsedSec: Double = 0.0,
    val errorCode: Int? = null,
    val errorMessage: String? = null,
    val rowCount: Int = 0,
    val affectedRows: Int = 0,
    val targetTable: String? = null,
    val tableBox: String? = null,
    val tableFooter: String? = null
)

/**
 * Pure Kotlin MySQL 5.6 Compatibility Engine backed by any `SqlDriver` / `DatabaseStorage`.
 * All operations execute deterministically and match SEBA Class 10 textbook output.
 */
class MysqlEngine(
    private val storage: DatabaseStorage
) {
    var activeDatabase: String? = null
        private set

    var inTransaction: Boolean = false
        private set

    private val savepoints = mutableListOf<String>()

    fun executeStatement(rawStatement: String): CommandOutput {
        val startNs = System.nanoTime()
        val trimmed = rawStatement.trim().trimEnd(';').trim()
        if (trimmed.isEmpty()) {
            return CommandOutput("", activeDatabase = activeDatabase, inTransaction = inTransaction)
        }

        return try {
            val tokens = SqlTokenizer.tokenize(trimmed)
            if (tokens.isEmpty()) {
                return CommandOutput("", activeDatabase = activeDatabase, inTransaction = inTransaction)
            }

            // 1. DDL / Database / Show / Describe / TCL
            val parsedDdl = DdlParser.parse(tokens)
            if (parsedDdl != null) {
                return handleDdlOrTcl(parsedDdl, startNs)
            }

            // 2. DML: INSERT / UPDATE / DELETE
            DmlParser.parseInsert(tokens)?.let { return handleInsert(it, startNs) }
            DmlParser.parseUpdate(tokens)?.let { return handleUpdate(it, startNs) }
            DmlParser.parseDelete(tokens)?.let { return handleDelete(it, startNs) }

            // 3. DQL: SELECT
            if (tokens[0].isKeyword("SELECT")) {
                return handleSelect(tokens, startNs)
            }

            throw MysqlErrors.syntaxError(trimmed.take(40))
        } catch (e: MysqlException) {
            CommandOutput(
                text = e.formatMysqlError(),
                isError = true,
                hint = e.hint,
                activeDatabase = activeDatabase,
                inTransaction = inTransaction,
                elapsedSec = elapsed(startNs),
                errorCode = e.code,
                errorMessage = e.message
            )
        } catch (e: Exception) {
            val mapped = mapSqliteException(e)
            CommandOutput(
                text = mapped.formatMysqlError(),
                isError = true,
                hint = mapped.hint,
                activeDatabase = activeDatabase,
                inTransaction = inTransaction,
                elapsedSec = elapsed(startNs),
                errorCode = mapped.code,
                errorMessage = mapped.message
            )
        }
    }

    /** Executes a multi-statement SQL script (used by SEBA presets). */
    fun executeScript(script: String): List<CommandOutput> {
        val split = SqlTokenizer.splitStatements(script)
        return split.statements.map { executeStatement(it) }
    }

    fun resetAllDatabases() {
        if (inTransaction) {
            try {
                activeDriverOrNull()?.rollback()
            } catch (_: Exception) {
            }
        }
        inTransaction = false
        savepoints.clear()
        activeDatabase = null
        storage.resetAllDatabases()
    }

    // -------------------------------------------------------------------------
    // DDL & TCL Handlers
    // -------------------------------------------------------------------------

    private fun handleDdlOrTcl(stmt: ParsedStatement, startNs: Long): CommandOutput {
        return when (stmt) {
            is ParsedStatement.CreateDatabase -> {
                if (SchemaCatalog.isSystemDatabase(stmt.name) || storage.resolveDatabaseName(stmt.name) != null) {
                    if (stmt.ifNotExists) {
                        val out = AsciiTableFormatter.formatQueryOk(1, elapsed(startNs), warnings = 1)
                        CommandOutput(out, activeDatabase = activeDatabase, inTransaction = inTransaction, elapsedSec = elapsed(startNs))
                    } else {
                        throw MysqlErrors.databaseExists(stmt.name)
                    }
                } else {
                    autoCommitIfNeeded()
                    val driver = storage.createDatabase(stmt.name)
                    SchemaCatalog.ensureMetaTable(driver)
                    val out = AsciiTableFormatter.formatQueryOk(1, elapsed(startNs))
                    CommandOutput(out, activeDatabase = activeDatabase, inTransaction = inTransaction, elapsedSec = elapsed(startNs))
                }
            }

            is ParsedStatement.DropDatabase -> {
                if (SchemaCatalog.isSystemDatabase(stmt.name)) {
                    throw MysqlErrors.accessDeniedSystemDb(stmt.name)
                }
                val resolved = storage.resolveDatabaseName(stmt.name)
                if (resolved == null) {
                    if (stmt.ifExists) {
                        val out = AsciiTableFormatter.formatQueryOk(0, elapsed(startNs), warnings = 1)
                        CommandOutput(out, activeDatabase = activeDatabase, inTransaction = inTransaction, elapsedSec = elapsed(startNs))
                    } else {
                        throw MysqlErrors.cantDropDatabase(stmt.name)
                    }
                } else {
                    if (activeDatabase?.equals(resolved, ignoreCase = true) == true) {
                        inTransaction = false
                        savepoints.clear()
                        activeDatabase = null
                    }
                    storage.dropDatabase(resolved)
                    val out = AsciiTableFormatter.formatQueryOk(0, elapsed(startNs))
                    CommandOutput(out, activeDatabase = activeDatabase, inTransaction = inTransaction, elapsedSec = elapsed(startNs))
                }
            }

            is ParsedStatement.UseDatabase -> {
                if (SchemaCatalog.isSystemDatabase(stmt.name)) {
                    // Protect system DBs from accidental writes, but allow switching? Better warn/error or switch.
                    throw MysqlErrors.accessDeniedSystemDb(stmt.name)
                }
                val resolved = storage.resolveDatabaseName(stmt.name)
                    ?: throw MysqlErrors.unknownDatabase(stmt.name)
                if (inTransaction && !resolved.equals(activeDatabase, ignoreCase = true)) {
                    autoCommitIfNeeded()
                }
                activeDatabase = resolved
                val driver = storage.openDatabase(resolved)
                SchemaCatalog.ensureMetaTable(driver)
                CommandOutput(
                    text = "Database changed",
                    activeDatabase = activeDatabase,
                    inTransaction = inTransaction,
                    elapsedSec = elapsed(startNs)
                )
            }

            ParsedStatement.ShowDatabases -> {
                val allDbs = (SchemaCatalog.SYSTEM_DATABASES + storage.listUserDatabases())
                    .distinctBy { it.lowercase(Locale.ROOT) }
                    .sortedWith(String.CASE_INSENSITIVE_ORDER)
                val rows = allDbs.map { listOf(it) }
                val (box, footer) = AsciiTableFormatter.formatTableAndFooter(
                    headers = listOf("Database"),
                    rows = rows,
                    numericColumns = listOf(false),
                    elapsedSec = elapsed(startNs)
                )
                val text = if (box.isEmpty()) footer else "$box\n$footer"
                CommandOutput(
                    text = text,
                    isTable = true,
                    activeDatabase = activeDatabase,
                    inTransaction = inTransaction,
                    elapsedSec = elapsed(startNs),
                    rowCount = rows.size,
                    tableBox = box.ifEmpty { null },
                    tableFooter = footer
                )
            }

            ParsedStatement.ShowTables -> {
                val db = requireActiveDatabase()
                val driver = storage.openDatabase(db)
                val tables = SchemaCatalog.listTables(driver)
                val (box, footer) = AsciiTableFormatter.formatTableAndFooter(
                    headers = listOf("Tables_in_$db"),
                    rows = tables.map { listOf(it) },
                    numericColumns = listOf(false),
                    elapsedSec = elapsed(startNs)
                )
                val text = if (box.isEmpty()) footer else "$box\n$footer"
                CommandOutput(
                    text = text,
                    isTable = true,
                    activeDatabase = activeDatabase,
                    inTransaction = inTransaction,
                    elapsedSec = elapsed(startNs),
                    rowCount = tables.size,
                    tableBox = box.ifEmpty { null },
                    tableFooter = footer
                )
            }

            is ParsedStatement.DescribeTable -> {
                val db = requireActiveDatabase()
                val driver = storage.openDatabase(db)
                val resolvedTable = SchemaCatalog.resolveTableName(driver, stmt.tableName)
                    ?: throw MysqlErrors.tableNotFound(db, stmt.tableName)
                val cols = SchemaCatalog.getColumns(driver, resolvedTable)
                val rows = cols.map { col ->
                    listOf(
                        col.colName,
                        col.typeSpec.displayType,
                        if (col.isNullable && !col.isPrimaryKey) "YES" else "NO",
                        col.keyType,
                        col.defaultVal ?: "NULL",
                        col.extra
                    )
                }
                val (box, footer) = AsciiTableFormatter.formatTableAndFooter(
                    headers = listOf("Field", "Type", "Null", "Key", "Default", "Extra"),
                    rows = rows,
                    numericColumns = listOf(false, false, false, false, false, false),
                    elapsedSec = elapsed(startNs)
                )
                val text = if (box.isEmpty()) footer else "$box\n$footer"
                CommandOutput(
                    text = text,
                    isTable = true,
                    activeDatabase = activeDatabase,
                    inTransaction = inTransaction,
                    elapsedSec = elapsed(startNs),
                    rowCount = rows.size,
                    targetTable = resolvedTable,
                    tableBox = box.ifEmpty { null },
                    tableFooter = footer
                )
            }

            is ParsedStatement.CreateTable -> {
                val db = requireActiveDatabase()
                val driver = storage.openDatabase(db)
                autoCommitIfNeeded()
                val existing = SchemaCatalog.resolveTableName(driver, stmt.tableName)
                if (existing != null) {
                    if (stmt.ifNotExists) {
                        val out = AsciiTableFormatter.formatQueryOk(0, elapsed(startNs), warnings = 1)
                        return CommandOutput(out, activeDatabase = activeDatabase, inTransaction = inTransaction, elapsedSec = elapsed(startNs))
                    }
                    throw MysqlErrors.tableExists(stmt.tableName)
                }

                // Deduplicate column check
                val seenCols = mutableSetOf<String>()
                for (c in stmt.columns) {
                    if (!seenCols.add(c.name.lowercase(Locale.ROOT))) {
                        throw MysqlErrors.duplicateColumn(c.name)
                    }
                }

                // Validate table-level PK / UNIQUE column references
                val pkSet = stmt.primaryKeyCols.map { it.lowercase(Locale.ROOT) }.toSet()
                val uniSet = stmt.uniqueCols.map { it.lowercase(Locale.ROOT) }.toSet()
                for (pk in stmt.primaryKeyCols) {
                    if (pk.lowercase(Locale.ROOT) !in seenCols) {
                        throw MysqlErrors.unknownColumn(pk, "key definition")
                    }
                }

                val metas = stmt.columns.mapIndexed { idx, col ->
                    val isPk = col.isPrimaryKey || col.name.lowercase(Locale.ROOT) in pkSet
                    val isUni = !isPk && (col.isUnique || col.name.lowercase(Locale.ROOT) in uniSet)
                    val keyType = when {
                        isPk -> "PRI"
                        isUni -> "UNI"
                        else -> ""
                    }
                    ColumnMeta(
                        tableName = stmt.tableName,
                        ordinalPosition = idx + 1,
                        colName = col.name,
                        mysqlType = MysqlTypeParser.parse(col.mysqlType).displayType,
                        isNullable = if (isPk) false else col.isNullable,
                        keyType = keyType,
                        defaultVal = col.defaultVal,
                        extra = ""
                    )
                }

                val createSql = buildCreateTableSql(stmt.tableName, metas)
                driver.beginTransaction()
                try {
                    driver.execute(createSql)
                    SchemaCatalog.saveTableMeta(driver, stmt.tableName, metas)
                    driver.commit()
                } catch (e: Exception) {
                    try { driver.rollback() } catch (_: Exception) {}
                    throw e
                }
                val out = AsciiTableFormatter.formatQueryOk(0, elapsed(startNs))
                CommandOutput(out, activeDatabase = activeDatabase, inTransaction = inTransaction, elapsedSec = elapsed(startNs))
            }

            is ParsedStatement.DropTable -> {
                val db = requireActiveDatabase()
                val driver = storage.openDatabase(db)
                autoCommitIfNeeded()
                val resolved = SchemaCatalog.resolveTableName(driver, stmt.tableName)
                if (resolved == null) {
                    if (stmt.ifExists) {
                        val out = AsciiTableFormatter.formatQueryOk(0, elapsed(startNs), warnings = 1)
                        return CommandOutput(out, activeDatabase = activeDatabase, inTransaction = inTransaction, elapsedSec = elapsed(startNs))
                    }
                    throw MysqlErrors.tableNotFound(db, stmt.tableName)
                }
                driver.beginTransaction()
                try {
                    driver.execute("DROP TABLE IF EXISTS ${SchemaCatalog.quoteIdent(resolved)}")
                    SchemaCatalog.deleteTableMeta(driver, resolved)
                    driver.commit()
                } catch (e: Exception) {
                    try { driver.rollback() } catch (_: Exception) {}
                    throw e
                }
                val out = AsciiTableFormatter.formatQueryOk(0, elapsed(startNs))
                CommandOutput(out, activeDatabase = activeDatabase, inTransaction = inTransaction, elapsedSec = elapsed(startNs))
            }

            is ParsedStatement.TruncateTable -> {
                val db = requireActiveDatabase()
                val driver = storage.openDatabase(db)
                autoCommitIfNeeded()
                val resolved = SchemaCatalog.resolveTableName(driver, stmt.tableName)
                    ?: throw MysqlErrors.tableNotFound(db, stmt.tableName)
                driver.execute("DELETE FROM ${SchemaCatalog.quoteIdent(resolved)}")
                val out = AsciiTableFormatter.formatQueryOk(0, elapsed(startNs))
                CommandOutput(out, activeDatabase = activeDatabase, inTransaction = inTransaction, elapsedSec = elapsed(startNs))
            }

            is ParsedStatement.AlterTable -> {
                handleAlterTable(stmt, startNs)
            }

            ParsedStatement.StartTransaction -> {
                val db = requireActiveDatabase()
                val driver = storage.openDatabase(db)
                if (inTransaction) {
                    driver.commit()
                    savepoints.clear()
                }
                driver.beginTransaction()
                inTransaction = true
                savepoints.clear()
                val out = AsciiTableFormatter.formatQueryOk(0, elapsed(startNs))
                CommandOutput(out, activeDatabase = activeDatabase, inTransaction = inTransaction, elapsedSec = elapsed(startNs))
            }

            ParsedStatement.Commit -> {
                val db = requireActiveDatabase()
                val driver = storage.openDatabase(db)
                if (inTransaction) {
                    driver.commit()
                    inTransaction = false
                    savepoints.clear()
                }
                val out = AsciiTableFormatter.formatQueryOk(0, elapsed(startNs))
                CommandOutput(out, activeDatabase = activeDatabase, inTransaction = inTransaction, elapsedSec = elapsed(startNs))
            }

            is ParsedStatement.Rollback -> {
                val db = requireActiveDatabase()
                val driver = storage.openDatabase(db)
                if (stmt.toSavepoint != null) {
                    val idx = savepoints.indexOfLast { it.equals(stmt.toSavepoint, ignoreCase = true) }
                    if (!inTransaction || idx == -1) {
                        throw MysqlErrors.savepointNotFound(stmt.toSavepoint)
                    }
                    val exactSp = savepoints[idx]
                    driver.rollbackTo(exactSp)
                    // Remove savepoints created strictly after target savepoint (keep target valid)
                    while (savepoints.size > idx + 1) {
                        savepoints.removeAt(savepoints.lastIndex)
                    }
                } else {
                    if (inTransaction) {
                        driver.rollback()
                        inTransaction = false
                        savepoints.clear()
                    }
                }
                val out = AsciiTableFormatter.formatQueryOk(0, elapsed(startNs))
                CommandOutput(out, activeDatabase = activeDatabase, inTransaction = inTransaction, elapsedSec = elapsed(startNs))
            }

            is ParsedStatement.Savepoint -> {
                val db = requireActiveDatabase()
                val driver = storage.openDatabase(db)
                if (!inTransaction) {
                    // MySQL allows SAVEPOINT outside transaction as a no-op; start implicit tracking only if active
                    val out = AsciiTableFormatter.formatQueryOk(0, elapsed(startNs))
                    return CommandOutput(out, activeDatabase = activeDatabase, inTransaction = inTransaction, elapsedSec = elapsed(startNs))
                }
                driver.savepoint(stmt.name)
                savepoints.add(stmt.name)
                val out = AsciiTableFormatter.formatQueryOk(0, elapsed(startNs))
                CommandOutput(out, activeDatabase = activeDatabase, inTransaction = inTransaction, elapsedSec = elapsed(startNs))
            }

            is ParsedStatement.ReleaseSavepoint -> {
                val db = requireActiveDatabase()
                val driver = storage.openDatabase(db)
                val idx = savepoints.indexOfLast { it.equals(stmt.name, ignoreCase = true) }
                if (!inTransaction || idx == -1) {
                    throw MysqlErrors.savepointNotFound(stmt.name)
                }
                val exactSp = savepoints[idx]
                driver.releaseSavepoint(exactSp)
                savepoints.removeAt(idx)
                val out = AsciiTableFormatter.formatQueryOk(0, elapsed(startNs))
                CommandOutput(out, activeDatabase = activeDatabase, inTransaction = inTransaction, elapsedSec = elapsed(startNs))
            }
        }
    }

    // -------------------------------------------------------------------------
    // Transactional Table-Rebuild Pipeline for ALL ALTER TABLE Operations
    // -------------------------------------------------------------------------

    private fun handleAlterTable(stmt: ParsedStatement.AlterTable, startNs: Long): CommandOutput {
        val db = requireActiveDatabase()
        val driver = storage.openDatabase(db)
        autoCommitIfNeeded()

        val originalTableName = SchemaCatalog.resolveTableName(driver, stmt.tableName)
            ?: throw MysqlErrors.tableNotFound(db, stmt.tableName)

        var targetTableName = originalTableName
        val originalCols = SchemaCatalog.getColumns(driver, originalTableName)

        // Track new column list + source SQL expression for each column (maps new column -> old col name or NULL/default)
        data class RebuildCol(
            val meta: ColumnMeta,
            val sourceOldCol: String? // null means brand new column -> fill with default/NULL
        )

        val working = originalCols.map { RebuildCol(it, it.colName) }.toMutableList()

        fun findColIdx(name: String): Int =
            working.indexOfFirst { it.meta.colName.equals(name, ignoreCase = true) }

        fun placeColumn(item: RebuildCol, pos: ColumnPosition) {
            when (pos) {
                ColumnPosition.End -> working.add(item)
                ColumnPosition.First -> working.add(0, item)
                is ColumnPosition.After -> {
                    val idx = findColIdx(pos.afterColumn)
                    if (idx == -1) {
                        throw MysqlErrors.unknownColumn(pos.afterColumn, targetTableName)
                    }
                    working.add(idx + 1, item)
                }
            }
        }

        var requiresRebuild = false

        for (action in stmt.actions) {
            when (action) {
                is AlterAction.AddColumn -> {
                    requiresRebuild = true
                    if (findColIdx(action.def.name) != -1) {
                        throw MysqlErrors.duplicateColumn(action.def.name)
                    }
                    if (action.def.isPrimaryKey && working.any { it.meta.isPrimaryKey }) {
                        throw MysqlErrors.multiplePrimaryKey()
                    }
                    val meta = ColumnMeta(
                        tableName = targetTableName,
                        ordinalPosition = 0,
                        colName = action.def.name,
                        mysqlType = MysqlTypeParser.parse(action.def.mysqlType).displayType,
                        isNullable = if (action.def.isPrimaryKey) false else action.def.isNullable,
                        keyType = when {
                            action.def.isPrimaryKey -> "PRI"
                            action.def.isUnique -> "UNI"
                            else -> ""
                        },
                        defaultVal = action.def.defaultVal
                    )
                    placeColumn(RebuildCol(meta, sourceOldCol = null), action.position)
                }

                is AlterAction.ModifyColumn -> {
                    requiresRebuild = true
                    val idx = findColIdx(action.def.name)
                    if (idx == -1) {
                        throw MysqlErrors.unknownColumn(action.def.name, targetTableName)
                    }
                    val existing = working.removeAt(idx)
                    // In MySQL 5.6 MODIFY:
                    // - Preserves PRI key if column is already PK (unless explicitly redefined elsewhere).
                    // - On non-PK columns, if NOT NULL is NOT re-specified, nullability resets to YES!
                    val isPk = existing.meta.isPrimaryKey || action.def.isPrimaryKey
                    val keyType = when {
                        isPk -> "PRI"
                        action.def.isUnique -> "UNI"
                        else -> existing.meta.keyType
                    }
                    val newMeta = existing.meta.copy(
                        mysqlType = MysqlTypeParser.parse(action.def.mysqlType).displayType,
                        isNullable = if (isPk) false else action.def.isNullable,
                        keyType = keyType,
                        defaultVal = action.def.defaultVal ?: existing.meta.defaultVal
                    )
                    val updated = RebuildCol(newMeta, existing.sourceOldCol)
                    if (action.position != null) {
                        placeColumn(updated, action.position)
                    } else {
                        working.add(idx, updated)
                    }
                }

                is AlterAction.ChangeColumn -> {
                    requiresRebuild = true
                    val idx = findColIdx(action.oldName)
                    if (idx == -1) {
                        throw MysqlErrors.unknownColumn(action.oldName, targetTableName)
                    }
                    if (!action.oldName.equals(action.def.name, ignoreCase = true) && findColIdx(action.def.name) != -1) {
                        throw MysqlErrors.duplicateColumn(action.def.name)
                    }
                    val existing = working.removeAt(idx)
                    val isPk = existing.meta.isPrimaryKey || action.def.isPrimaryKey
                    val keyType = when {
                        isPk -> "PRI"
                        action.def.isUnique -> "UNI"
                        else -> existing.meta.keyType
                    }
                    val newMeta = existing.meta.copy(
                        colName = action.def.name,
                        mysqlType = MysqlTypeParser.parse(action.def.mysqlType).displayType,
                        isNullable = if (isPk) false else action.def.isNullable,
                        keyType = keyType,
                        defaultVal = action.def.defaultVal ?: existing.meta.defaultVal
                    )
                    val updated = RebuildCol(newMeta, existing.sourceOldCol)
                    if (action.position != null) {
                        placeColumn(updated, action.position)
                    } else {
                        working.add(idx, updated)
                    }
                }

                is AlterAction.DropColumn -> {
                    requiresRebuild = true
                    val idx = findColIdx(action.colName)
                    if (idx == -1) {
                        throw MysqlErrors.cantDropColumn(action.colName)
                    }
                    if (working.size == 1) {
                        throw MysqlErrors.cantDropAllColumns()
                    }
                    working.removeAt(idx)
                }

                is AlterAction.RenameTable -> {
                    val existingTarget = SchemaCatalog.resolveTableName(driver, action.newName)
                    if (existingTarget != null && !existingTarget.equals(originalTableName, ignoreCase = true)) {
                        throw MysqlErrors.tableExists(action.newName)
                    }
                    targetTableName = action.newName
                }

                is AlterAction.AddPrimaryKey -> {
                    requiresRebuild = true
                    if (working.any { it.meta.isPrimaryKey }) {
                        throw MysqlErrors.multiplePrimaryKey()
                    }
                    val pkLower = action.columns.map { it.lowercase(Locale.ROOT) }.toSet()
                    for (pkCol in action.columns) {
                        if (findColIdx(pkCol) == -1) {
                            throw MysqlErrors.unknownColumn(pkCol, "key definition")
                        }
                    }
                    // Validate existing data has no NULLs or duplicates in the new PK column(s)
                    val pkColsResolved = action.columns.map { pk ->
                        val item = working[findColIdx(pk)]
                        item.sourceOldCol ?: throw MysqlErrors.columnCannotBeNull(pk)
                    }
                    validateNoNullsOrDuplicatesForPk(driver, originalTableName, pkColsResolved)

                    for (i in working.indices) {
                        if (working[i].meta.colName.lowercase(Locale.ROOT) in pkLower) {
                            working[i] = working[i].copy(
                                meta = working[i].meta.copy(keyType = "PRI", isNullable = false)
                            )
                        }
                    }
                }

                AlterAction.DropPrimaryKey -> {
                    requiresRebuild = true
                    if (working.none { it.meta.isPrimaryKey }) {
                        throw MysqlErrors.cantDropPrimaryKey()
                    }
                    for (i in working.indices) {
                        if (working[i].meta.isPrimaryKey) {
                            working[i] = working[i].copy(
                                meta = working[i].meta.copy(keyType = "")
                            )
                        }
                    }
                }
            }
        }

        val finalMetas = working.mapIndexed { idx, rc ->
            rc.meta.copy(tableName = targetTableName, ordinalPosition = idx + 1)
        }

        if (!requiresRebuild && targetTableName != originalTableName) {
            // Simple table rename (handles case-only rename safely via intermediate temp name)
            driver.beginTransaction()
            try {
                if (targetTableName.equals(originalTableName, ignoreCase = true)) {
                    val tmpName = "__rename_${System.nanoTime()}"
                    driver.execute("ALTER TABLE ${SchemaCatalog.quoteIdent(originalTableName)} RENAME TO ${SchemaCatalog.quoteIdent(tmpName)}")
                    driver.execute("ALTER TABLE ${SchemaCatalog.quoteIdent(tmpName)} RENAME TO ${SchemaCatalog.quoteIdent(targetTableName)}")
                } else {
                    driver.execute("ALTER TABLE ${SchemaCatalog.quoteIdent(originalTableName)} RENAME TO ${SchemaCatalog.quoteIdent(targetTableName)}")
                }
                SchemaCatalog.renameTableMeta(driver, originalTableName, targetTableName)
                driver.commit()
            } catch (e: Exception) {
                try { driver.rollback() } catch (_: Exception) {}
                throw e
            }
        } else {
            // Full transactional table rebuild pipeline!
            val tmpName = "__rebuild_${System.nanoTime()}"
            val createTmpSql = buildCreateTableSql(tmpName, finalMetas)
            val destColsSql = finalMetas.joinToString(", ") { SchemaCatalog.quoteIdent(it.colName) }
            val selectExprsSql = working.joinToString(", ") { rc ->
                if (rc.sourceOldCol != null) {
                    SchemaCatalog.quoteIdent(rc.sourceOldCol)
                } else {
                    rc.meta.defaultVal?.let { SchemaCatalog.sqlLiteral(it) } ?: "NULL"
                }
            }

            driver.beginTransaction()
            try {
                driver.execute(createTmpSql)
                driver.execute(
                    "INSERT INTO ${SchemaCatalog.quoteIdent(tmpName)} ($destColsSql) " +
                        "SELECT $selectExprsSql FROM ${SchemaCatalog.quoteIdent(originalTableName)}"
                )
                driver.execute("DROP TABLE ${SchemaCatalog.quoteIdent(originalTableName)}")
                driver.execute("ALTER TABLE ${SchemaCatalog.quoteIdent(tmpName)} RENAME TO ${SchemaCatalog.quoteIdent(targetTableName)}")
                SchemaCatalog.deleteTableMeta(driver, originalTableName)
                SchemaCatalog.saveTableMeta(driver, targetTableName, finalMetas)
                driver.commit()
            } catch (e: Exception) {
                try { driver.rollback() } catch (_: Exception) {}
                throw e
            }
        }

        val out = AsciiTableFormatter.formatQueryOk(0, elapsed(startNs))
        return CommandOutput(out, activeDatabase = activeDatabase, inTransaction = inTransaction, elapsedSec = elapsed(startNs))
    }

    private fun validateNoNullsOrDuplicatesForPk(
        driver: SqlDriver,
        tableName: String,
        pkCols: List<String>
    ) {
        val quotedTbl = SchemaCatalog.quoteIdent(tableName)
        for (col in pkCols) {
            val qCol = SchemaCatalog.quoteIdent(col)
            val nullRes = driver.query("SELECT COUNT(*) FROM $quotedTbl WHERE $qCol IS NULL")
            val nullCount = (nullRes.rows.firstOrNull()?.get(0) as? Number)?.toLong() ?: 0L
            if (nullCount > 0) {
                throw MysqlErrors.columnCannotBeNull(col)
            }
        }
        val groupCols = pkCols.joinToString(", ") { SchemaCatalog.quoteIdent(it) }
        val dupRes = driver.query(
            "SELECT $groupCols, COUNT(*) AS cnt FROM $quotedTbl GROUP BY $groupCols HAVING cnt > 1 LIMIT 1"
        )
        if (dupRes.rows.isNotEmpty()) {
            val dupVal = dupRes.rows[0].dropLast(1).joinToString("-") { it?.toString() ?: "NULL" }
            throw MysqlErrors.duplicateEntry(dupVal, "PRIMARY")
        }
    }

    private fun buildCreateTableSql(tableName: String, cols: List<ColumnMeta>): String {
        val defs = mutableListOf<String>()
        val pkCols = mutableListOf<String>()

        for (col in cols) {
            val spec = col.typeSpec
            val sb = StringBuilder()
            sb.append(SchemaCatalog.quoteIdent(col.colName))
            sb.append(' ').append(spec.sqliteType)
            if (!col.isNullable || col.isPrimaryKey) {
                sb.append(" NOT NULL")
            }
            if (col.isUnique && !col.isPrimaryKey) {
                sb.append(" UNIQUE")
            }
            if (col.defaultVal != null) {
                sb.append(" DEFAULT ").append(SchemaCatalog.sqlLiteral(col.defaultVal))
            }
            defs.add(sb.toString())
            if (col.isPrimaryKey) {
                pkCols.add(SchemaCatalog.quoteIdent(col.colName))
            }
        }

        if (pkCols.isNotEmpty()) {
            defs.add("PRIMARY KEY (${pkCols.joinToString(", ")})")
        }
        return "CREATE TABLE ${SchemaCatalog.quoteIdent(tableName)} (${defs.joinToString(", ")})"
    }

    // -------------------------------------------------------------------------
    // DML Handlers: INSERT / UPDATE / DELETE
    // -------------------------------------------------------------------------

    private fun handleInsert(stmt: ParsedInsert, startNs: Long): CommandOutput {
        val db = requireActiveDatabase()
        val driver = storage.openDatabase(db)
        val resolvedTable = SchemaCatalog.resolveTableName(driver, stmt.tableName)
            ?: throw MysqlErrors.tableNotFound(db, stmt.tableName)
        val tableCols = SchemaCatalog.getColumns(driver, resolvedTable)
        val colMetaMap = tableCols.associateBy { it.colName.lowercase(Locale.ROOT) }

        val targetCols = if (stmt.columns != null) {
            stmt.columns.map { name ->
                colMetaMap[name.lowercase(Locale.ROOT)]
                    ?: throw MysqlErrors.unknownColumn(name, "field list")
            }
        } else {
            tableCols
        }

        val colMap = tableCols.associate { it.colName.lowercase(Locale.ROOT) to it.colName }
        val targetNamesSql = targetCols.joinToString(", ") { SchemaCatalog.quoteIdent(it.colName) }

        // Check omitted NOT NULL / PK columns without defaults
        val providedSet = targetCols.map { it.colName.lowercase(Locale.ROOT) }.toSet()
        for (col in tableCols) {
            if (col.colName.lowercase(Locale.ROOT) !in providedSet &&
                (!col.isNullable || col.isPrimaryKey) &&
                col.defaultVal == null
            ) {
                throw MysqlErrors.columnCannotBeNull(col.colName)
            }
        }

        // Pre-validate and rewrite all rows BEFORE mutating DB so multi-row inserts are atomic
        val preparedSqls = mutableListOf<String>()
        for ((rowIdx, rawValues) in stmt.rows.withIndex()) {
            if (rawValues.size != targetCols.size) {
                throw MysqlErrors.columnCountMismatch(rowIdx + 1)
            }
            val rewrittenValues = mutableListOf<String>()
            for (cIdx in targetCols.indices) {
                val col = targetCols[cIdx]
                val valTokens = rawValues[cIdx]
                if (valTokens.size == 1 && valTokens[0].isKeyword("NULL")) {
                    if (!col.isNullable || col.isPrimaryKey) {
                        throw MysqlErrors.columnCannotBeNull(col.colName)
                    }
                    rewrittenValues.add("NULL")
                } else if (col.typeSpec.baseKind == MysqlBaseKind.DATE &&
                    valTokens.size == 1 &&
                    valTokens[0].type in setOf(TokenType.STRING, TokenType.DOUBLE_QUOTED)
                ) {
                    val normalized = DateNormalizer.normalizeDate(valTokens[0].value, col.colName, rowIdx + 1)
                    rewrittenValues.add(SchemaCatalog.sqlLiteral(normalized))
                } else {
                    val rewriter = ExpressionRewriter(activeDatabase, colMap)
                    rewrittenValues.add(rewriter.rewrite(valTokens))
                }
            }
            preparedSqls.add(
                "INSERT INTO ${SchemaCatalog.quoteIdent(resolvedTable)} ($targetNamesSql) " +
                    "VALUES (${rewrittenValues.joinToString(", ")})"
            )
        }

        val startedInternal = !inTransaction
        if (startedInternal) driver.beginTransaction()
        var inserted = 0
        try {
            for (sql in preparedSqls) {
                driver.execute(sql)
                inserted++
            }
            if (startedInternal) driver.commit()
        } catch (e: Exception) {
            if (startedInternal) {
                try { driver.rollback() } catch (_: Exception) {}
            }
            throw e
        }

        val extra = if (inserted > 1) "Records: $inserted  Duplicates: 0  Warnings: 0" else null
        val text = AsciiTableFormatter.formatQueryOk(inserted, elapsed(startNs), extraLine = extra)
        return CommandOutput(
            text = text,
            activeDatabase = activeDatabase,
            inTransaction = inTransaction,
            elapsedSec = elapsed(startNs),
            affectedRows = inserted,
            targetTable = resolvedTable
        )
    }

    private fun handleUpdate(stmt: ParsedUpdate, startNs: Long): CommandOutput {
        val db = requireActiveDatabase()
        val driver = storage.openDatabase(db)
        val resolvedTable = SchemaCatalog.resolveTableName(driver, stmt.tableName)
            ?: throw MysqlErrors.tableNotFound(db, stmt.tableName)
        val tableCols = SchemaCatalog.getColumns(driver, resolvedTable)
        val colMetaMap = tableCols.associateBy { it.colName.lowercase(Locale.ROOT) }
        val colMap = tableCols.associate { it.colName.lowercase(Locale.ROOT) to it.colName }

        val setClauses = mutableListOf<String>()
        val targetColMetas = mutableListOf<ColumnMeta>()
        val rhsSqls = mutableListOf<String>()

        for (assign in stmt.assignments) {
            val col = colMetaMap[assign.columnName.lowercase(Locale.ROOT)]
                ?: throw MysqlErrors.unknownColumn(assign.columnName, "field list")
            val rhsSql = if (assign.exprTokens.size == 1 && assign.exprTokens[0].isKeyword("NULL")) {
                if (!col.isNullable || col.isPrimaryKey) {
                    throw MysqlErrors.columnCannotBeNull(col.colName)
                }
                "NULL"
            } else if (col.typeSpec.baseKind == MysqlBaseKind.DATE &&
                assign.exprTokens.size == 1 &&
                assign.exprTokens[0].type in setOf(TokenType.STRING, TokenType.DOUBLE_QUOTED)
            ) {
                val normalized = DateNormalizer.normalizeDate(assign.exprTokens[0].value, col.colName, 1)
                SchemaCatalog.sqlLiteral(normalized)
            } else {
                ExpressionRewriter(activeDatabase, colMap).rewrite(assign.exprTokens)
            }
            targetColMetas.add(col)
            rhsSqls.add(rhsSql)
            setClauses.add("${SchemaCatalog.quoteIdent(col.colName)} = $rhsSql")
        }

        val whereSql = stmt.whereTokens?.let {
            " WHERE " + ExpressionRewriter(activeDatabase, colMap).rewrite(it)
        } ?: ""

        val qTable = SchemaCatalog.quoteIdent(resolvedTable)
        // Compute exact matched vs changed rows like MySQL 5.6
        val matchedRes = driver.query("SELECT COUNT(*) FROM $qTable$whereSql")
        val matched = (matchedRes.rows.firstOrNull()?.get(0) as? Number)?.toInt() ?: 0

        val changed = if (matched > 0) {
            val diffChecks = targetColMetas.indices.joinToString(" OR ") { i ->
                val qCol = SchemaCatalog.quoteIdent(targetColMetas[i].colName)
                "($qCol IS NOT (${rhsSqls[i]}))"
            }
            val changedWhere = if (whereSql.isEmpty()) {
                " WHERE ($diffChecks)"
            } else {
                "$whereSql AND ($diffChecks)"
            }
            val cRes = driver.query("SELECT COUNT(*) FROM $qTable$changedWhere")
            (cRes.rows.firstOrNull()?.get(0) as? Number)?.toInt() ?: matched
        } else 0

        driver.execute("UPDATE $qTable SET ${setClauses.joinToString(", ")}$whereSql")

        val extra = "Rows matched: $matched  Changed: $changed  Warnings: 0"
        val text = AsciiTableFormatter.formatQueryOk(changed, elapsed(startNs), extraLine = extra)
        return CommandOutput(
            text = text,
            activeDatabase = activeDatabase,
            inTransaction = inTransaction,
            elapsedSec = elapsed(startNs),
            affectedRows = matched,
            targetTable = resolvedTable
        )
    }

    private fun handleDelete(stmt: ParsedDelete, startNs: Long): CommandOutput {
        val db = requireActiveDatabase()
        val driver = storage.openDatabase(db)
        val resolvedTable = SchemaCatalog.resolveTableName(driver, stmt.tableName)
            ?: throw MysqlErrors.tableNotFound(db, stmt.tableName)
        val tableCols = SchemaCatalog.getColumns(driver, resolvedTable)
        val colMap = tableCols.associate { it.colName.lowercase(Locale.ROOT) to it.colName }

        val whereSql = stmt.whereTokens?.let {
            " WHERE " + ExpressionRewriter(activeDatabase, colMap).rewrite(it)
        } ?: ""

        val deleted = driver.execute("DELETE FROM ${SchemaCatalog.quoteIdent(resolvedTable)}$whereSql")
        val text = AsciiTableFormatter.formatQueryOk(deleted, elapsed(startNs))
        return CommandOutput(
            text = text,
            activeDatabase = activeDatabase,
            inTransaction = inTransaction,
            elapsedSec = elapsed(startNs),
            affectedRows = deleted,
            targetTable = resolvedTable
        )
    }

    // -------------------------------------------------------------------------
    // DQL Handler: SELECT
    // -------------------------------------------------------------------------

    private fun handleSelect(tokens: List<Token>, startNs: Long): CommandOutput {
        val db = activeDatabase
        val userDriver = if (db != null) storage.openDatabase(db) else null

        val rewritten = DqlRewriter.rewrite(
            tokens = tokens,
            activeDatabase = db,
            resolveTable = { tbl ->
                val d = userDriver ?: throw MysqlErrors.noDatabaseSelected()
                SchemaCatalog.resolveTableName(d, tbl)
            },
            getColumns = { tbl ->
                val d = userDriver ?: throw MysqlErrors.noDatabaseSelected()
                SchemaCatalog.getColumns(d, tbl)
            }
        ) ?: throw MysqlErrors.syntaxError(tokens.joinToString(" ") { it.raw })

        val driver = if (rewritten.requiresActiveDb) {
            userDriver ?: throw MysqlErrors.noDatabaseSelected()
        } else {
            userDriver ?: storage.openMemoryDriver()
        }

        val rawResult = driver.query(rewritten.sql)
        val headers = computeHeaders(rewritten.columnPlans, rawResult)
        val numericCols = computeNumericFlags(rewritten.columnPlans, rawResult)

        // Format cells accurately (4 decimals for floating-point division / AVG, integer without .0)
        val formattedRows = rawResult.rows.map { row ->
            row.mapIndexed { idx, value ->
                val plan = rewritten.columnPlans.getOrNull(idx)
                formatCellValue(value, forceFourDecimals = plan?.isDivisionOrAvg == true)
            }
        }

        val (box, footer) = AsciiTableFormatter.formatTableAndFooter(
            headers = headers,
            rows = formattedRows,
            numericColumns = numericCols,
            elapsedSec = elapsed(startNs)
        )
        val text = if (box.isEmpty()) footer else "$box\n$footer"
        return CommandOutput(
            text = text,
            isTable = true,
            activeDatabase = activeDatabase,
            inTransaction = inTransaction,
            elapsedSec = elapsed(startNs),
            rowCount = rawResult.rows.size,
            targetTable = rewritten.tableName,
            tableBox = box.ifEmpty { null },
            tableFooter = footer
        )
    }

    private fun computeHeaders(
        plans: List<com.seba.mysqlcli.engine.parser.SelectColumnPlan>,
        raw: RawResult
    ): List<String> {
        return if (plans.size == raw.columns.size) {
            plans.mapIndexed { i, plan ->
                if (plan.isWildcard && plan.header == "*") raw.columns[i] else plan.header
            }
        } else {
            raw.columns
        }
    }

    private fun computeNumericFlags(
        plans: List<com.seba.mysqlcli.engine.parser.SelectColumnPlan>,
        raw: RawResult
    ): List<Boolean> {
        return raw.columns.indices.map { i ->
            val plan = plans.getOrNull(i)
            if (plan != null && plan.isLikelyNumeric) {
                true
            } else {
                raw.rows.any { it.getOrNull(i) is Number }
            }
        }
    }

    private fun formatCellValue(value: Any?, forceFourDecimals: Boolean): String {
        if (value == null) return "NULL"
        return when (value) {
            is Long, is Int, is Short, is Byte -> {
                if (forceFourDecimals) {
                    String.format(Locale.US, "%.4f", value.toString().toDouble())
                } else {
                    value.toString()
                }
            }
            is Double -> {
                if (forceFourDecimals) {
                    String.format(Locale.US, "%.4f", value)
                } else if (value % 1.0 == 0.0 && Math.abs(value) < 1e15) {
                    value.toLong().toString()
                } else {
                    // Clean up floating point artifacts (e.g. 92.20000000000001 -> 92.2)
                    String.format(Locale.US, "%.4f", value).trimEnd('0').trimEnd('.')
                }
            }
            is Float -> {
                if (forceFourDecimals) {
                    String.format(Locale.US, "%.4f", value.toDouble())
                } else {
                    value.toString()
                }
            }
            else -> value.toString()
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private fun requireActiveDatabase(): String =
        activeDatabase ?: throw MysqlErrors.noDatabaseSelected()

    private fun activeDriverOrNull(): SqlDriver? =
        activeDatabase?.let { storage.openDatabase(it) }

    private fun autoCommitIfNeeded() {
        if (inTransaction) {
            try {
                activeDriverOrNull()?.commit()
            } catch (_: Exception) {
            }
            inTransaction = false
            savepoints.clear()
        }
    }

    private fun mapSqliteException(e: Exception): MysqlException =
        SqliteErrorMapper.map(e.message, activeDatabase)

    /** Disconnects active database & clears transaction state cleanly (used by `exit;` / `quit;` / `\q`). */
    fun disconnectSession() {
        if (inTransaction) {
            try {
                activeDriverOrNull()?.rollback()
            } catch (_: Exception) {
            }
        }
        inTransaction = false
        savepoints.clear()
        activeDatabase = null
    }

    // -------------------------------------------------------------------------
    // Read-Only Schema Inspection Helpers (for Coach, TryOnTerminal, DB Explorer)
    // -------------------------------------------------------------------------

    fun listUserDatabases(): List<String> = storage.listUserDatabases()

    fun databaseExists(name: String): Boolean = storage.resolveDatabaseName(name) != null

    fun listTablesInActiveDb(): List<String> {
        val db = activeDatabase ?: return emptyList()
        return try {
            SchemaCatalog.listTables(storage.openDatabase(db))
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getAllDbTablesMap(): Map<String, List<String>> {
        val dbs = storage.listUserDatabases()
        val result = linkedMapOf<String, List<String>>()
        for (db in dbs) {
            try {
                result[db] = SchemaCatalog.listTables(storage.openDatabase(db))
            } catch (_: Exception) {
                result[db] = emptyList()
            }
        }
        return result
    }

    fun getTableColumns(tableName: String): List<ColumnMeta> {
        val db = activeDatabase ?: return emptyList()
        return try {
            val driver = storage.openDatabase(db)
            val resolved = SchemaCatalog.resolveTableName(driver, tableName) ?: return emptyList()
            SchemaCatalog.getColumns(driver, resolved)
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun getTableColumnsMap(): Map<String, List<String>> {
        val db = activeDatabase ?: return emptyMap()
        return try {
            val driver = storage.openDatabase(db)
            SchemaCatalog.listTables(driver).associateWith { tbl ->
                SchemaCatalog.getColumns(driver, tbl).map { it.colName }
            }
        } catch (_: Exception) {
            emptyMap()
        }
    }

    fun getTableRowCount(tableName: String): Int? {
        val db = activeDatabase ?: return null
        return try {
            val driver = storage.openDatabase(db)
            val resolved = SchemaCatalog.resolveTableName(driver, tableName) ?: return null
            val res = driver.query("SELECT COUNT(*) FROM ${SchemaCatalog.quoteIdent(resolved)}")
            (res.rows.firstOrNull()?.get(0) as? Number)?.toInt()
        } catch (_: Exception) {
            null
        }
    }

    fun getSchemaSnapshot(): DbSchemaSnapshot {
        val dbs = storage.listUserDatabases()
        val active = activeDatabase
        val tables = if (active != null && storage.resolveDatabaseName(active) != null) {
            val driver = storage.openDatabase(active)
            SchemaCatalog.listTables(driver).map { tbl ->
                TableSchemaInfo(
                    tableName = tbl,
                    columns = SchemaCatalog.getColumns(driver, tbl)
                )
            }
        } else {
            emptyList()
        }
        return DbSchemaSnapshot(
            activeDatabase = active,
            userDatabases = dbs,
            tables = tables
        )
    }

    fun buildDbExplorerSnapshot(): DbExplorerSnapshot {
        val active = activeDatabase
        val userDbs = storage.listUserDatabases()
        val tablesByDb = linkedMapOf<String, List<TableSchemaSummary>>()
        val userSummaries = mutableListOf<DbSummary>()

        for (dbName in userDbs) {
            val tableSummaries = try {
                val driver = storage.openDatabase(dbName)
                SchemaCatalog.listTables(driver).map { tblName ->
                    val cols = SchemaCatalog.getColumns(driver, tblName).map { c ->
                        ColumnSchemaSummary(
                            name = c.colName,
                            mysqlType = c.typeSpec.displayType,
                            isPrimaryKey = c.isPrimaryKey,
                            isNotNull = !c.isNullable || c.isPrimaryKey,
                            defaultVal = c.defaultVal
                        )
                    }
                    val count = try {
                        val res = driver.query("SELECT COUNT(*) FROM ${SchemaCatalog.quoteIdent(tblName)}")
                        (res.rows.firstOrNull()?.get(0) as? Number)?.toInt() ?: 0
                    } catch (_: Exception) {
                        0
                    }
                    TableSchemaSummary(
                        databaseName = dbName,
                        tableName = tblName,
                        rowCount = count,
                        columns = cols
                    )
                }
            } catch (_: Exception) {
                emptyList()
            }
            tablesByDb[dbName] = tableSummaries
            userSummaries.add(
                DbSummary(
                    name = dbName,
                    isSystem = false,
                    isActive = active != null && active.equals(dbName, ignoreCase = true),
                    tableCount = tableSummaries.size
                )
            )
        }

        val systemSummaries = SchemaCatalog.SYSTEM_DATABASES.map { sysDb ->
            DbSummary(
                name = sysDb,
                isSystem = true,
                isActive = false,
                tableCount = 0
            )
        }

        return DbExplorerSnapshot(
            activeDatabase = active,
            databases = userSummaries + systemSummaries,
            tablesByDb = tablesByDb
        )
    }

    private fun elapsed(startNs: Long): Double = (System.nanoTime() - startNs) / 1_000_000_000.0
}

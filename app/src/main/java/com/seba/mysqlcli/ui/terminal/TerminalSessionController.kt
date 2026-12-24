package com.seba.mysqlcli.ui.terminal

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import com.seba.mysqlcli.data.explorer.DbExplorerSnapshot
import com.seba.mysqlcli.data.presets.SebaPreset
import com.seba.mysqlcli.data.presets.SebaPresets
import com.seba.mysqlcli.data.study.TryActionType
import com.seba.mysqlcli.data.study.TryTerminalAction
import com.seba.mysqlcli.engine.coach.CoachSeverity
import com.seba.mysqlcli.engine.coach.CoachTip
import com.seba.mysqlcli.engine.coach.SqlCoachAnalyzer
import com.seba.mysqlcli.engine.executor.CommandOutput
import com.seba.mysqlcli.engine.executor.MysqlEngine
import com.seba.mysqlcli.engine.lexer.SqlTokenizer
import com.seba.mysqlcli.ui.theme.TerminalThemeId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import java.util.concurrent.atomic.AtomicLong

sealed interface AppScreen {
    data object Terminal : AppScreen
    data object HelpGuide : AppScreen
    data object StudyMenuHome : AppScreen
    data object TextbookExercises : AppScreen
    data object ImportantTopics : AppScreen
    data object HslcImportant : AppScreen
    data object DbExplorer : AppScreen
}

enum class EntryKind {
    BANNER,
    COMMAND,
    OUTPUT,
    TABLE,
    ERROR,
    INFO,
    COACH_TIP
}

data class TerminalEntry(
    val id: Long,
    val kind: EntryKind,
    val text: String,
    val prompt: String? = null,
    val hint: String? = null,
    val coachTip: CoachTip? = null,
    val tableFooter: String? = null
)

data class TerminalUiState(
    val entries: List<TerminalEntry> = emptyList(),
    val inputFieldValue: TextFieldValue = TextFieldValue(""),
    val pendingBuffer: String = "",
    val isSessionEnded: Boolean = false,
    val activeDatabase: String? = null,
    val inTransaction: Boolean = false,
    val fontSizeSp: Float = 13f,
    val themeId: TerminalThemeId = TerminalThemeId.CLASSIC_WHITE,
    val coachModeEnabled: Boolean = true,
    val navStack: List<AppScreen> = listOf(AppScreen.Terminal),
    val showResetConfirmDialog: Boolean = false,
    // 2-Tab DB Explorer (/dbs) state preserved across rotation
    val dbExplorerTab: Int = 0,
    val dbExplorerFilter: String? = null,
    val dbExplorerSnapshot: DbExplorerSnapshot = DbExplorerSnapshot(null, emptyList(), emptyMap()),
    // Persistent search, tab, and expand states across rotation
    val helpSearchQuery: String = "",
    val helpSelectedTab: Int = 0,
    val expandedHelpIds: Set<String> = emptySet(),
    val tbSearchQuery: String = "",
    val tbSelectedTab: Int = 0,
    val expandedStudyIds: Set<String> = emptySet(),
    val topicsSearchQuery: String = "",
    val hslcSearchQuery: String = "",
    val hslcSelectedTab: Int = 0,
    val isBusy: Boolean = false
) {
    val currentScreen: AppScreen
        get() = navStack.lastOrNull() ?: AppScreen.Terminal

    val currentPrompt: String
        get() = if (pendingBuffer.isEmpty()) "mysql> " else "    -> "
}

/**
 * Pure Kotlin state machine powering `TerminalViewModel` so all V2-C input rules,
 * slash commands, `SqlCoachAnalyzer` integration, `/dbs` DB Explorer actions,
 * SQL echoing, and `exit;` lifecycle can be tested end-to-end on JVM.
 */
class TerminalSessionController(
    val engine: MysqlEngine,
    private val initialFontSize: Float = 13f,
    private val initialThemeId: TerminalThemeId = TerminalThemeId.CLASSIC_WHITE,
    private val initialCoachEnabled: Boolean = true,
    initialHistory: List<String> = emptyList(),
    private val onPersistHistory: (List<String>) -> Unit = {},
    private val onPersistFontSize: (Float) -> Unit = {},
    private val onPersistTheme: (TerminalThemeId) -> Unit = {},
    private val onPersistCoachMode: (Boolean) -> Unit = {}
) {
    private val nextId = AtomicLong(1L)
    private val commandHistory = initialHistory.takeLast(MAX_HISTORY).toMutableList()
    private var historyCursor: Int = commandHistory.size

    private val _uiState = MutableStateFlow(
        TerminalUiState(
            fontSizeSp = initialFontSize.coerceIn(MIN_FONT_SP, MAX_FONT_SP),
            themeId = initialThemeId,
            coachModeEnabled = initialCoachEnabled
        )
    )
    val uiState: StateFlow<TerminalUiState> = _uiState.asStateFlow()

    init {
        appendEntry(EntryKind.BANNER, WELCOME_BANNER)
    }

    // -------------------------------------------------------------------------
    // Navigation & Dialog State
    // -------------------------------------------------------------------------

    fun navigateTo(screen: AppScreen) {
        _uiState.update { state ->
            if (state.navStack.lastOrNull() == screen) state
            else state.copy(navStack = state.navStack + screen)
        }
    }

    fun navigateBack() {
        _uiState.update { state ->
            if (state.navStack.size <= 1) state
            else state.copy(navStack = state.navStack.dropLast(1))
        }
    }

    fun exitToTerminal() {
        _uiState.update { it.copy(navStack = listOf(AppScreen.Terminal)) }
    }

    fun setShowResetConfirmDialog(show: Boolean) {
        _uiState.update { it.copy(showResetConfirmDialog = show) }
    }

    fun updateDbExplorerTab(tab: Int) = _uiState.update { it.copy(dbExplorerTab = tab) }
    fun updateDbExplorerFilter(db: String?) = _uiState.update { it.copy(dbExplorerFilter = db) }

    fun openDbExplorerNow(initialTab: Int? = null, dbFilter: String? = null) {
        refreshDbExplorerSnapshot()
        _uiState.update { state ->
            val nextStack = if (state.navStack.lastOrNull() == AppScreen.DbExplorer) {
                state.navStack
            } else {
                state.navStack + AppScreen.DbExplorer
            }
            state.copy(
                navStack = nextStack,
                dbExplorerTab = initialTab ?: state.dbExplorerTab,
                dbExplorerFilter = if (initialTab == 1) dbFilter else state.dbExplorerFilter
            )
        }
    }

    fun refreshDbExplorerSnapshot() {
        val snap = engine.buildDbExplorerSnapshot()
        _uiState.update { state ->
            val validFilter = if (state.dbExplorerFilter != null &&
                snap.databases.any { !it.isSystem && it.name.equals(state.dbExplorerFilter, ignoreCase = true) }
            ) {
                state.dbExplorerFilter
            } else null
            state.copy(
                activeDatabase = snap.activeDatabase,
                dbExplorerSnapshot = snap,
                dbExplorerFilter = validFilter
            )
        }
    }

    // -------------------------------------------------------------------------
    // Persistent UI Filter / Expansion State
    // -------------------------------------------------------------------------

    fun updateHelpSearch(q: String) = _uiState.update { it.copy(helpSearchQuery = q) }
    fun updateHelpTab(tab: Int) = _uiState.update { it.copy(helpSelectedTab = tab) }
    fun toggleHelpExpanded(id: String) = _uiState.update { state ->
        val next = if (id in state.expandedHelpIds) state.expandedHelpIds - id else state.expandedHelpIds + id
        state.copy(expandedHelpIds = next)
    }

    fun updateTbSearch(q: String) = _uiState.update { it.copy(tbSearchQuery = q) }
    fun updateTbTab(tab: Int) = _uiState.update { it.copy(tbSelectedTab = tab) }
    fun updateTopicsSearch(q: String) = _uiState.update { it.copy(topicsSearchQuery = q) }
    fun updateHslcSearch(q: String) = _uiState.update { it.copy(hslcSearchQuery = q) }
    fun updateHslcTab(tab: Int) = _uiState.update { it.copy(hslcSelectedTab = tab) }
    fun toggleStudyExpanded(id: String) = _uiState.update { state ->
        val next = if (id in state.expandedStudyIds) state.expandedStudyIds - id else state.expandedStudyIds + id
        state.copy(expandedStudyIds = next)
    }

    // -------------------------------------------------------------------------
    // Input Editing & History
    // -------------------------------------------------------------------------

    fun onInputChange(newValue: TextFieldValue) {
        _uiState.update { it.copy(inputFieldValue = newValue) }
    }

    fun onInsertSymbol(symbol: String) {
        if (symbol == "\\c") {
            cancelPendingBuffer()
            return
        }
        _uiState.update { state ->
            val current = state.inputFieldValue
            val start = current.selection.min.coerceIn(0, current.text.length)
            val end = current.selection.max.coerceIn(0, current.text.length)
            val updated = current.text.replaceRange(start, end, symbol)
            val newCursor = start + symbol.length
            state.copy(inputFieldValue = TextFieldValue(updated, TextRange(newCursor), composition = null))
        }
    }

    fun onHistoryUp() {
        if (commandHistory.isEmpty()) return
        historyCursor = (historyCursor - 1).coerceAtLeast(0)
        val cmd = commandHistory[historyCursor]
        _uiState.update {
            it.copy(inputFieldValue = TextFieldValue(cmd, TextRange(cmd.length), composition = null))
        }
    }

    fun onHistoryDown() {
        if (commandHistory.isEmpty()) return
        if (historyCursor < commandHistory.size - 1) {
            historyCursor++
            val cmd = commandHistory[historyCursor]
            _uiState.update {
                it.copy(inputFieldValue = TextFieldValue(cmd, TextRange(cmd.length), composition = null))
            }
        } else {
            historyCursor = commandHistory.size
            _uiState.update {
                it.copy(inputFieldValue = TextFieldValue("", TextRange.Zero, composition = null))
            }
        }
    }

    fun cancelPendingBuffer() {
        val state = _uiState.value
        val promptShown = state.currentPrompt
        val typed = state.inputFieldValue.text
        appendEntry(EntryKind.COMMAND, if (typed.isEmpty()) "\\c" else "$typed\\c", prompt = promptShown)
        _uiState.update {
            it.copy(
                pendingBuffer = "",
                inputFieldValue = TextFieldValue("", TextRange.Zero, composition = null)
            )
        }
        appendEntry(EntryKind.INFO, "[Cleared current statement]")
    }

    fun startNewSession() {
        _uiState.update {
            it.copy(
                isSessionEnded = false,
                pendingBuffer = "",
                activeDatabase = engine.activeDatabase,
                inputFieldValue = TextFieldValue("", TextRange.Zero, composition = null)
            )
        }
        appendEntry(EntryKind.BANNER, WELCOME_BANNER)
    }

    // -------------------------------------------------------------------------
    // Core Submit State Machine (Priorities 1–6)
    // -------------------------------------------------------------------------

    sealed class SubmitPlan {
        data object Done : SubmitPlan()
        data object OpenDbExplorer : SubmitPlan()
        data class LoadPreset(val preset: SebaPreset) : SubmitPlan()
        data class ExecuteStatements(val statements: List<String>) : SubmitPlan()
    }

    fun prepareSubmitLine(forceRunWithSemicolon: Boolean = false): SubmitPlan {
        val stateBefore = _uiState.value
        val rawLine = stateBefore.inputFieldValue.text

        // IMMEDIATELY clear live inputFieldValue so typed text can NEVER get stuck
        _uiState.update {
            it.copy(inputFieldValue = TextFieldValue("", TextRange.Zero, composition = null))
        }

        val trimmed = rawLine.trim()
        val slashCmd = trimmed.removeSuffix(";").trim().lowercase(Locale.ROOT)

        // Priority 1: Slash Commands (work EVEN IF pendingBuffer is non-empty, WITHOUT destroying pendingBuffer!)
        if (slashCmd == "/menu") {
            navigateTo(AppScreen.StudyMenuHome)
            return SubmitPlan.Done
        }
        if (slashCmd == "/help") {
            navigateTo(AppScreen.HelpGuide)
            return SubmitPlan.Done
        }
        if (slashCmd == "/dbs") {
            return SubmitPlan.OpenDbExplorer
        }
        if (slashCmd == "/clear") {
            clearLogKeepingBuffer()
            return SubmitPlan.Done
        }
        if (slashCmd == "/reset") {
            setShowResetConfirmDialog(true)
            return SubmitPlan.Done
        }
        if (slashCmd.startsWith("/load") || slashCmd.startsWith("\\load")) {
            val isSlash = slashCmd.startsWith("/load")
            val rawArg = trimmed.removeSuffix(";").trim().drop(5).trim()
            val validBoundary = rawArg.isEmpty() || trimmed.removeSuffix(";").trim().getOrNull(5)?.isWhitespace() == true
            if (validBoundary) {
                appendEntry(EntryKind.COMMAND, rawLine, prompt = stateBefore.currentPrompt)
                recordHistory(trimmed)
                if (rawArg.isEmpty()) {
                    val ids = SebaPresets.ALL_PRESETS.joinToString(", ") { it.id }
                    appendEntry(
                        EntryKind.INFO,
                        "Available presets: $ids\nUsage: ${if (isSlash) "/load" else "\\load"} school"
                    )
                    return SubmitPlan.Done
                }
                val preset = SebaPresets.findById(rawArg)
                if (preset == null) {
                    val ids = SebaPresets.ALL_PRESETS.joinToString(", ") { it.id }
                    appendEntry(EntryKind.ERROR, "Unknown preset '$rawArg'. Available: $ids")
                    return SubmitPlan.Done
                }
                return SubmitPlan.LoadPreset(preset)
            }
        }
        if (trimmed.startsWith("/")) {
            appendEntry(EntryKind.COMMAND, rawLine, prompt = stateBefore.currentPrompt)
            appendEntry(
                EntryKind.COACH_TIP,
                "",
                coachTip = CoachTip(
                    category = "App Command",
                    severity = CoachSeverity.INFO,
                    why = "Unknown app command '$trimmed'.",
                    fix = "Available: /menu, /help, /dbs, /load <preset>, /clear, /reset. Type '/help' -> App Shortcuts tab to see all."
                )
            )
            return SubmitPlan.Done
        }

        // Priority 2: Session Ended Recovery
        if (stateBefore.isSessionEnded && trimmed.isNotEmpty()) {
            appendEntry(EntryKind.BANNER, WELCOME_BANNER)
            _uiState.update { it.copy(isSessionEnded = false) }
        }

        val currentState = _uiState.value

        // Priority 3: Empty Line
        if (trimmed.isEmpty()) {
            if (currentState.pendingBuffer.isEmpty()) {
                return SubmitPlan.Done
            }
            if (forceRunWithSemicolon) {
                val sqlToRun = "${currentState.pendingBuffer.trimEnd()};"
                val split = SqlTokenizer.splitStatements(sqlToRun)
                if (split.statements.isNotEmpty()) {
                    _uiState.update { it.copy(pendingBuffer = split.remainingBuffer) }
                    split.statements.forEach { stmt -> recordHistory(if (stmt.endsWith(";")) stmt else "$stmt;") }
                    return SubmitPlan.ExecuteStatements(split.statements)
                }
                _uiState.update { it.copy(pendingBuffer = "") }
                return SubmitPlan.Done
            } else {
                appendEntry(
                    EntryKind.COACH_TIP,
                    "",
                    coachTip = CoachTip(
                        category = "Waiting for ';'",
                        severity = CoachSeverity.INFO,
                        why = "Your command is not complete yet.",
                        fix = "Tap RUN to execute now, type ';' + Enter, or tap \\c to cancel."
                    )
                )
                return SubmitPlan.Done
            }
        }

        // Priority 4: \c Cancel
        if (trimmed.endsWith("\\c", ignoreCase = true)) {
            appendEntry(EntryKind.COMMAND, rawLine, prompt = currentState.currentPrompt)
            _uiState.update { it.copy(pendingBuffer = "") }
            appendEntry(EntryKind.INFO, "[Cleared current statement]")
            return SubmitPlan.Done
        }

        // Priority 5: Official Standalone Client Commands (when pendingBuffer is empty)
        if (currentState.pendingBuffer.isEmpty()) {
            val lowerExact = trimmed.lowercase(Locale.ROOT)
            if (lowerExact in setOf("exit", "exit;", "quit", "quit;", "\\q", "\\q;")) {
                appendEntry(EntryKind.COMMAND, rawLine, prompt = "mysql> ")
                recordHistory(trimmed)
                engine.disconnectSession()
                appendEntry(EntryKind.OUTPUT, "Bye")
                _uiState.update {
                    it.copy(
                        isSessionEnded = true,
                        activeDatabase = null,
                        inTransaction = false,
                        pendingBuffer = ""
                    )
                }
                return SubmitPlan.Done
            }
            if (lowerExact in setOf("help;", "\\h", "\\h;", "\\?", "\\?;")) {
                appendEntry(EntryKind.COMMAND, rawLine, prompt = "mysql> ")
                recordHistory(trimmed)
                appendEntry(EntryKind.OUTPUT, HELP_TEXT_OFFICIAL)
                return SubmitPlan.Done
            }
            if (lowerExact == "help") {
                appendEntry(EntryKind.COMMAND, rawLine, prompt = "mysql> ")
                recordHistory(trimmed)
                appendEntry(EntryKind.OUTPUT, HELP_TEXT_OFFICIAL)
                appendEntry(
                    EntryKind.COACH_TIP,
                    "",
                    coachTip = CoachTip(
                        category = "Tip",
                        severity = CoachSeverity.INFO,
                        why = "In real MySQL, type 'help;' (with semicolon) or '\\h'.",
                        fix = "To open the visual Command Guide in this app, type '/help'."
                    )
                )
                return SubmitPlan.Done
            }
        }

        // Priority 6: SQL Execution & Multi-Line Buffering
        val normalizedRawLine = rawLine.replace("\r\n", "\n").replace('\r', '\n')
        val promptShown = currentState.currentPrompt
        val echoedLines = normalizedRawLine.split('\n')
        echoedLines.forEachIndexed { idx, line ->
            appendEntry(EntryKind.COMMAND, line, prompt = if (idx == 0) promptShown else "    -> ")
        }

        var combined = if (currentState.pendingBuffer.isEmpty()) {
            normalizedRawLine
        } else {
            "${currentState.pendingBuffer}\n$normalizedRawLine"
        }

        val trimmedCombined = combined.trimEnd()
        if (forceRunWithSemicolon &&
            !trimmedCombined.endsWith(";") &&
            !trimmedCombined.endsWith("\\g") &&
            !trimmedCombined.endsWith("\\G")
        ) {
            combined = "$trimmedCombined;"
        }

        val split = SqlTokenizer.splitStatements(combined)

        if (split.cancelled) {
            _uiState.update { it.copy(pendingBuffer = "") }
            appendEntry(EntryKind.INFO, "[Cleared current statement]")
            return SubmitPlan.Done
        }

        if (split.statements.isNotEmpty()) {
            split.statements.forEach { stmt ->
                recordHistory(if (stmt.endsWith(";")) stmt else "$stmt;")
            }
            _uiState.update { it.copy(pendingBuffer = split.remainingBuffer) }
            return SubmitPlan.ExecuteStatements(split.statements)
        } else {
            _uiState.update { it.copy(pendingBuffer = split.remainingBuffer) }
            return SubmitPlan.Done
        }
    }

    /**
     * Unified helper for EVERY UI shortcut action (`USE`, `DESCRIBE`, `SELECT *`,
     * `DROP DATABASE`, `DROP TABLE`, `ALTER TABLE ... DROP`).
     * Always echoes `mysql> <sql>` into the terminal log and records in ↑/↓ history!
     */
    fun executeAndEchoOfficialSql(
        sql: String,
        alsoRecordHistory: Boolean = true
    ): CommandOutput {
        val cleanSql = sql.trim().let { if (it.endsWith(";")) it else "$it;" }
        if (_uiState.value.isSessionEnded) {
            appendEntry(EntryKind.BANNER, WELCOME_BANNER)
            _uiState.update { it.copy(isSessionEnded = false) }
        }
        appendEntry(EntryKind.COMMAND, cleanSql, prompt = "mysql> ")
        if (alsoRecordHistory) {
            recordHistory(cleanSql)
        }
        val out = engine.executeStatement(cleanSql)
        appendCommandOutput(cleanSql, out)
        return out
    }

    /** Executes statements synchronously against `engine` and updates entries + Coach tips. */
    fun executeStatementsNow(statements: List<String>) {
        for (stmt in statements) {
            val out = engine.executeStatement(stmt)
            appendCommandOutput(stmt, out)
        }
    }

    private fun appendCommandOutput(stmt: String, out: CommandOutput) {
        val coachEnabled = _uiState.value.coachModeEnabled
        if (out.text.isNotEmpty()) {
            if (out.isTable && out.tableBox != null) {
                appendEntry(
                    kind = EntryKind.TABLE,
                    text = out.tableBox,
                    tableFooter = out.tableFooter
                )
            } else {
                val kind = when {
                    out.isError -> EntryKind.ERROR
                    out.isTable -> EntryKind.TABLE
                    else -> EntryKind.OUTPUT
                }
                appendEntry(kind, out.text, hint = if (out.isError && !coachEnabled) out.hint else null)
            }
        }
        _uiState.update {
            it.copy(
                activeDatabase = out.activeDatabase,
                inTransaction = out.inTransaction
            )
        }
        if (coachEnabled) {
            val tip = if (out.isError && out.errorCode != null) {
                SqlCoachAnalyzer.diagnoseError(
                    rawSql = stmt,
                    errorCode = out.errorCode,
                    errorMessage = out.errorMessage ?: out.text,
                    activeDb = engine.activeDatabase,
                    availableDbs = engine.listUserDatabases(),
                    tablesInActiveDb = engine.listTablesInActiveDb(),
                    tableColumnsMap = engine.getTableColumnsMap(),
                    allDbTablesMap = engine.getAllDbTablesMap()
                )
            } else if (!out.isError) {
                val totalRows = out.targetTable?.let { engine.getTableRowCount(it) }
                SqlCoachAnalyzer.inspectSuccess(
                    rawSql = stmt,
                    rowCount = out.rowCount,
                    affectedRows = out.affectedRows,
                    activeDb = engine.activeDatabase,
                    tableTotalRowCount = totalRows
                )
            } else null

            if (tip != null) {
                appendEntry(EntryKind.COACH_TIP, "", coachTip = tip)
            }
        }
    }

    /** Clean reset & re-seed of a preset database + echoed `USE` / `DESCRIBE <table>;`. */
    fun loadPresetNow(preset: SebaPreset) {
        engine.executeScript(preset.script)
        _uiState.update {
            it.copy(
                activeDatabase = engine.activeDatabase,
                inTransaction = engine.inTransaction,
                isSessionEnded = false
            )
        }
        appendEntry(
            EntryKind.INFO,
            "Loaded SEBA preset: ${preset.title} (${preset.subtitle})"
        )
        executeAndEchoOfficialSql("USE ${preset.databaseName};", alsoRecordHistory = false)
        executeAndEchoOfficialSql("DESCRIBE ${preset.tableName};", alsoRecordHistory = true)
        refreshDbExplorerSnapshot()
    }

    // -------------------------------------------------------------------------
    // DB Explorer (/dbs) Actions (ALL echo exact official SQL!)
    // -------------------------------------------------------------------------

    fun explorerPrepareNewDatabase() {
        val prefill = "CREATE DATABASE "
        _uiState.update {
            it.copy(
                navStack = listOf(AppScreen.Terminal),
                pendingBuffer = "",
                inputFieldValue = TextFieldValue(prefill, TextRange(prefill.length), composition = null)
            )
        }
    }

    fun explorerUseDatabaseNow(dbName: String) {
        executeAndEchoOfficialSql("USE $dbName;")
        exitToTerminal()
    }

    fun explorerDropDatabaseNow(dbName: String) {
        val wasActive = engine.activeDatabase?.equals(dbName, ignoreCase = true) == true
        executeAndEchoOfficialSql("DROP DATABASE $dbName;")
        if (wasActive) {
            _uiState.update {
                it.copy(
                    activeDatabase = null,
                    inTransaction = false,
                    pendingBuffer = ""
                )
            }
        }
        refreshDbExplorerSnapshot()
    }

    fun explorerDescribeTableNow(dbName: String, tableName: String) {
        if (engine.activeDatabase?.equals(dbName, ignoreCase = true) != true) {
            executeAndEchoOfficialSql("USE $dbName;")
        }
        executeAndEchoOfficialSql("DESCRIBE $tableName;")
        exitToTerminal()
    }

    fun explorerSelectAllNow(dbName: String, tableName: String) {
        if (engine.activeDatabase?.equals(dbName, ignoreCase = true) != true) {
            executeAndEchoOfficialSql("USE $dbName;")
        }
        executeAndEchoOfficialSql("SELECT * FROM $tableName;")
        exitToTerminal()
    }

    fun explorerDropTableNow(dbName: String, tableName: String) {
        if (engine.activeDatabase?.equals(dbName, ignoreCase = true) != true) {
            executeAndEchoOfficialSql("USE $dbName;")
        }
        executeAndEchoOfficialSql("DROP TABLE $tableName;")
        refreshDbExplorerSnapshot()
    }

    fun explorerDropColumnNow(dbName: String, tableName: String, columnName: String): CommandOutput {
        if (engine.activeDatabase?.equals(dbName, ignoreCase = true) != true) {
            executeAndEchoOfficialSql("USE $dbName;")
        }
        val out = executeAndEchoOfficialSql("ALTER TABLE $tableName DROP $columnName;")
        refreshDbExplorerSnapshot()
        return out
    }

    /**
     * Exact deterministic `launchTryOnTerminal` supporting all 4 `TryActionType` modes.
     */
    fun launchTryOnTerminalNow(action: TryTerminalAction) {
        when (action.actionType) {
            TryActionType.RUN_ON_PRESET -> {
                val preset = action.presetKey?.let { SebaPresets.findById(it) }
                    ?: action.targetDb?.let { SebaPresets.findByDatabase(it) }
                if (preset != null) {
                    val dbPresent = engine.databaseExists(preset.databaseName)
                    if (dbPresent) {
                        engine.executeStatement("USE ${preset.databaseName};")
                    }
                    val targetTbl = action.targetTable ?: preset.tableName
                    val expectedCols = SebaPresets.expectedColumnsFor(preset.id).map { it.lowercase(Locale.ROOT) }
                    val actualCols = engine.getTableColumns(targetTbl).map { it.colName.lowercase(Locale.ROOT) }
                    val rowCount = engine.getTableRowCount(targetTbl) ?: -1
                    val missingCols = expectedCols.isNotEmpty() && !expectedCols.all { it in actualCols }

                    if (!dbPresent || actualCols.isEmpty() || rowCount <= 0 || missingCols) {
                        engine.executeScript(preset.script)
                    } else {
                        engine.executeStatement("USE ${preset.databaseName};")
                    }
                    appendEntry(
                        EntryKind.INFO,
                        "[App] Loaded ${preset.databaseName}.$targetTbl — query pre-filled below. Tap RUN or edit."
                    )
                } else if (!action.targetDb.isNullOrBlank()) {
                    if (engine.databaseExists(action.targetDb)) {
                        engine.executeStatement("USE ${action.targetDb};")
                    }
                }
            }

            TryActionType.CLEAN_TABLE_CREATE -> {
                val dbName = action.targetDb ?: "SCHOOL"
                engine.executeStatement("CREATE DATABASE IF NOT EXISTS $dbName;")
                engine.executeStatement("USE $dbName;")
                if (!action.targetTable.isNullOrBlank()) {
                    engine.executeStatement("DROP TABLE IF EXISTS ${action.targetTable};")
                }
                appendEntry(
                    EntryKind.INFO,
                    "[App] Database '$dbName' ready for CREATE TABLE — tap RUN or edit."
                )
            }

            TryActionType.CLEAN_EMPTY_INSERT -> {
                val preset = action.presetKey?.let { SebaPresets.findById(it) }
                    ?: action.targetDb?.let { SebaPresets.findByDatabase(it) }
                val dbName = action.targetDb ?: preset?.databaseName ?: "SCHOOL"
                val tblName = action.targetTable ?: preset?.tableName ?: "student"
                if (preset != null) {
                    engine.executeScript(SebaPresets.schemaOnlyScript(preset))
                } else {
                    engine.executeStatement("CREATE DATABASE IF NOT EXISTS $dbName;")
                    engine.executeStatement("USE $dbName;")
                    engine.executeStatement("DELETE FROM $tblName;")
                }
                appendEntry(
                    EntryKind.INFO,
                    "[App] Empty table '$dbName.$tblName' ready for INSERT — tap RUN or edit."
                )
            }

            TryActionType.PREFILL_ONLY -> {
                // Leave current DB state untouched and pre-fill prompt.
            }
        }

        val sql = action.sql
        _uiState.update {
            it.copy(
                activeDatabase = engine.activeDatabase,
                inTransaction = engine.inTransaction,
                isSessionEnded = false,
                pendingBuffer = "",
                navStack = listOf(AppScreen.Terminal),
                inputFieldValue = TextFieldValue(sql, TextRange(sql.length), composition = null)
            )
        }
    }

    /** Convenience synchronous submit used by JVM tests. */
    fun submitLineSync(forceRunWithSemicolon: Boolean = false) {
        when (val plan = prepareSubmitLine(forceRunWithSemicolon)) {
            SubmitPlan.Done -> {}
            SubmitPlan.OpenDbExplorer -> openDbExplorerNow()
            is SubmitPlan.LoadPreset -> loadPresetNow(plan.preset)
            is SubmitPlan.ExecuteStatements -> executeStatementsNow(plan.statements)
        }
    }

    fun clearScreen() {
        _uiState.update {
            it.copy(
                entries = listOf(TerminalEntry(nextId.getAndIncrement(), EntryKind.BANNER, WELCOME_BANNER)),
                pendingBuffer = ""
            )
        }
    }

    private fun clearLogKeepingBuffer() {
        _uiState.update {
            it.copy(
                entries = listOf(TerminalEntry(nextId.getAndIncrement(), EntryKind.BANNER, WELCOME_BANNER))
            )
        }
    }

    fun resetAllDatabasesNow() {
        engine.resetAllDatabases()
        appendEntry(EntryKind.INFO, "All user databases deleted. Session reset.")
        _uiState.update {
            it.copy(
                activeDatabase = null,
                inTransaction = false,
                pendingBuffer = "",
                isSessionEnded = false,
                showResetConfirmDialog = false,
                dbExplorerFilter = null,
                dbExplorerSnapshot = engine.buildDbExplorerSnapshot()
            )
        }
    }

    fun setFontSize(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(MIN_FONT_SP, MAX_FONT_SP)
        onPersistFontSize(clamped)
        _uiState.update { it.copy(fontSizeSp = clamped) }
    }

    fun stepFontSize(delta: Float) = setFontSize(_uiState.value.fontSizeSp + delta)

    fun setTheme(themeId: TerminalThemeId) {
        onPersistTheme(themeId)
        _uiState.update { it.copy(themeId = themeId) }
    }

    fun setCoachMode(enabled: Boolean) {
        onPersistCoachMode(enabled)
        _uiState.update { it.copy(coachModeEnabled = enabled) }
    }

    private fun recordHistory(cmd: String) {
        val clean = cmd.trim()
        if (clean.isEmpty()) return
        if (commandHistory.lastOrNull() != clean) {
            commandHistory.add(clean)
            if (commandHistory.size > MAX_HISTORY) {
                commandHistory.removeAt(0)
            }
            onPersistHistory(commandHistory.toList())
        }
        historyCursor = commandHistory.size
    }

    private fun appendEntry(
        kind: EntryKind,
        text: String,
        prompt: String? = null,
        hint: String? = null,
        coachTip: CoachTip? = null,
        tableFooter: String? = null
    ) {
        val entry = TerminalEntry(nextId.getAndIncrement(), kind, text, prompt, hint, coachTip, tableFooter)
        _uiState.update { state ->
            val updated = state.entries + entry
            state.copy(entries = if (updated.size > 400) updated.takeLast(400) else updated)
        }
    }

    companion object {
        const val MIN_FONT_SP = 10f
        const val MAX_FONT_SP = 22f
        private const val MAX_HISTORY = 100

        val WELCOME_BANNER = """
            Welcome to the MySQL monitor.  Commands end with ; or \g.
            Your MySQL connection id is 1
            Server version: 5.6.51-log MySQL Community Server (GPL)
            Created by KAISHON

            Type '/menu' for Study Hub, '/help' for Commands, '/dbs' for DB Explorer, or 'help;' for CLI.
        """.trimIndent()

        val HELP_TEXT_OFFICIAL = """
            List of all MySQL commands:
            Note that all text commands must be first on line and end with ';'
            ?         (\?) Synonym for `help'.
            clear     (\c) Clear the current input statement.
            exit      (\q) Exit mysql. Same as quit.
            go        (\g) Send command to mysql server.
            help      (\h) Display this help.
            quit      (\q) Quit mysql.

            Tip: Type '/help' for Command Guide, '/menu' for Study Hub, or '/dbs' for DB Explorer.
        """.trimIndent()
    }
}

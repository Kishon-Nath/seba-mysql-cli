package com.seba.mysqlcli.ui.terminal

import android.app.Application
import android.content.Context
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.seba.mysqlcli.data.presets.ExamDrill
import com.seba.mysqlcli.data.presets.SebaPreset
import com.seba.mysqlcli.data.presets.SebaPresets
import com.seba.mysqlcli.engine.driver.AndroidSqliteDriver
import com.seba.mysqlcli.engine.executor.MysqlEngine
import com.seba.mysqlcli.engine.lexer.SqlTokenizer
import com.seba.mysqlcli.ui.theme.TerminalThemeId
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

enum class EntryKind {
    BANNER,
    COMMAND,
    OUTPUT,
    TABLE,
    ERROR,
    INFO
}

data class TerminalEntry(
    val id: Long,
    val kind: EntryKind,
    val text: String,
    val prompt: String? = null,
    val hint: String? = null
)

data class TerminalUiState(
    val entries: List<TerminalEntry> = emptyList(),
    val inputValue: TextFieldValue = TextFieldValue(""),
    val multiLineBuffer: String = "",
    val activeDatabase: String? = null,
    val inTransaction: Boolean = false,
    val fontSizeSp: Float = 13f,
    val themeId: TerminalThemeId = TerminalThemeId.CLASSIC_WHITE,
    val examHintsEnabled: Boolean = true,
    val activeDrill: ExamDrill? = null,
    val showDrillSolution: Boolean = false,
    val isBusy: Boolean = false
) {
    val currentPrompt: String
        get() = if (multiLineBuffer.isEmpty()) "mysql> " else "   -> "
}

class TerminalViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("mysql_cli_prefs", Context.MODE_PRIVATE)
    // Single-threaded dispatcher guarantees SQLite transactions & savepoints always share one thread.
    private val dbDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val engine = MysqlEngine(AndroidSqliteDriver.createStorage(application))
    private val nextId = AtomicLong(1L)

    private val commandHistory = mutableListOf<String>()
    private var historyCursor: Int = -1

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<TerminalUiState> = _uiState.asStateFlow()

    init {
        loadHistory()
        appendEntry(EntryKind.BANNER, WELCOME_BANNER)
    }

    override fun onCleared() {
        super.onCleared()
        dbDispatcher.close()
    }

    private fun loadInitialState(): TerminalUiState {
        val savedFont = prefs.getFloat(KEY_FONT_SIZE, 13f).coerceIn(11f, 18f)
        val savedThemeName = prefs.getString(KEY_THEME, TerminalThemeId.CLASSIC_WHITE.name)
        val savedTheme = TerminalThemeId.entries.firstOrNull { it.name == savedThemeName }
            ?: TerminalThemeId.CLASSIC_WHITE
        val savedHints = prefs.getBoolean(KEY_HINTS, true)
        return TerminalUiState(
            fontSizeSp = savedFont,
            themeId = savedTheme,
            examHintsEnabled = savedHints
        )
    }

    private fun loadHistory() {
        val raw = prefs.getString(KEY_HISTORY, "") ?: ""
        if (raw.isNotEmpty()) {
            commandHistory.addAll(raw.split(HISTORY_SEP).filter { it.isNotBlank() }.takeLast(MAX_HISTORY))
        }
        historyCursor = commandHistory.size
    }

    private fun persistHistory() {
        val tail = commandHistory.takeLast(MAX_HISTORY).joinToString(HISTORY_SEP)
        prefs.edit().putString(KEY_HISTORY, tail).apply()
    }

    fun onInputChange(newValue: TextFieldValue) {
        _uiState.update { it.copy(inputValue = newValue) }
    }

    /**
     * Inserts a symbol token at the exact current cursor position (replacing active selection if any).
     */
    fun onInsertSymbol(symbol: String) {
        if (symbol == "\\c") {
            cancelBuffer()
            return
        }
        _uiState.update { state ->
            val current = state.inputValue
            val start = current.selection.min.coerceIn(0, current.text.length)
            val end = current.selection.max.coerceIn(0, current.text.length)
            val updated = current.text.replaceRange(start, end, symbol)
            val newCursor = start + symbol.length
            state.copy(inputValue = TextFieldValue(updated, TextRange(newCursor)))
        }
    }

    fun onHistoryUp() {
        if (commandHistory.isEmpty()) return
        if (historyCursor > 0) {
            historyCursor--
        } else {
            historyCursor = 0
        }
        val cmd = commandHistory[historyCursor]
        _uiState.update {
            it.copy(inputValue = TextFieldValue(cmd, TextRange(cmd.length)))
        }
    }

    fun onHistoryDown() {
        if (commandHistory.isEmpty()) return
        if (historyCursor < commandHistory.size - 1) {
            historyCursor++
            val cmd = commandHistory[historyCursor]
            _uiState.update {
                it.copy(inputValue = TextFieldValue(cmd, TextRange(cmd.length)))
            }
        } else {
            historyCursor = commandHistory.size
            _uiState.update {
                it.copy(inputValue = TextFieldValue("", TextRange(0)))
            }
        }
    }

    fun onRunButton() {
        val state = _uiState.value
        val raw = state.inputValue.text
        val combined = if (state.multiLineBuffer.isEmpty()) raw else "${state.multiLineBuffer}\n$raw"
        if (combined.isBlank()) return

        val trimmed = raw.trim()
        val lower = trimmed.lowercase()
        val isClientCmd = lower in setOf("\\c", "\\h", "\\?", "help", "\\q", "quit", "exit", "clear") ||
            lower.startsWith("\\load")
        val needsSemicolon = !isClientCmd &&
            !trimmed.endsWith(";") &&
            !trimmed.endsWith("\\g") &&
            !trimmed.endsWith("\\G") &&
            !trimmed.endsWith("\\c")

        val toSubmit = if (needsSemicolon) "$raw;" else raw
        submitLine(toSubmit)
    }

    fun onSubmit() {
        submitLine(_uiState.value.inputValue.text)
    }

    private fun submitLine(rawLine: String) {
        val currentState = _uiState.value
        val promptShown = currentState.currentPrompt

        // Echo entered line to terminal output
        appendEntry(EntryKind.COMMAND, rawLine, prompt = promptShown)
        _uiState.update { it.copy(inputValue = TextFieldValue("")) }

        val combined = if (currentState.multiLineBuffer.isEmpty()) {
            rawLine
        } else {
            "${currentState.multiLineBuffer}\n$rawLine"
        }

        if (combined.isBlank()) return

        val split = SqlTokenizer.splitStatements(combined)

        if (split.cancelled) {
            recordHistory(rawLine.trim())
            _uiState.update { it.copy(multiLineBuffer = "") }
            appendEntry(EntryKind.INFO, "Query aborted.")
            return
        }

        if (split.clearRequested) {
            onClearScreen()
            return
        }

        if (split.helpRequested) {
            recordHistory(rawLine.trim())
            _uiState.update { it.copy(multiLineBuffer = "") }
            appendEntry(EntryKind.OUTPUT, HELP_TEXT)
            return
        }

        if (split.quitRequested) {
            recordHistory(rawLine.trim())
            _uiState.update { it.copy(multiLineBuffer = "") }
            appendEntry(EntryKind.INFO, "Bye (Type SQL commands anytime to continue practicing.)")
            return
        }

        if (split.loadPreset != null) {
            recordHistory(rawLine.trim())
            _uiState.update { it.copy(multiLineBuffer = "") }
            val presetId = split.loadPreset
            if (presetId.isEmpty()) {
                val ids = SebaPresets.ALL_PRESETS.joinToString(", ") { it.id }
                appendEntry(EntryKind.INFO, "Available presets: $ids\nUsage: \\load school")
            } else {
                val preset = SebaPresets.findById(presetId)
                if (preset == null) {
                    val ids = SebaPresets.ALL_PRESETS.joinToString(", ") { it.id }
                    appendEntry(EntryKind.ERROR, "Unknown preset '$presetId'. Available: $ids")
                } else {
                    onLoadPreset(preset)
                }
            }
            return
        }

        // Handle statements ready to execute
        if (split.statements.isNotEmpty()) {
            split.statements.forEach { stmt ->
                recordHistory(if (stmt.endsWith(";")) stmt else "$stmt;")
            }
            _uiState.update { it.copy(multiLineBuffer = split.remainingBuffer, isBusy = true) }
            viewModelScope.launch {
                val outputs = withContext(dbDispatcher) {
                    split.statements.map { stmt -> engine.executeStatement(stmt) }
                }
                for (out in outputs) {
                    if (out.text.isNotEmpty()) {
                        val kind = when {
                            out.isError -> EntryKind.ERROR
                            out.isTable -> EntryKind.TABLE
                            else -> EntryKind.OUTPUT
                        }
                        appendEntry(kind, out.text, hint = if (out.isError) out.hint else null)
                    }
                    _uiState.update {
                        it.copy(
                            activeDatabase = out.activeDatabase,
                            inTransaction = out.inTransaction
                        )
                    }
                }
                _uiState.update { it.copy(isBusy = false) }
            }
        } else {
            // Unterminated statement: stay in multi-line continuation buffer (`   -> `)
            _uiState.update { it.copy(multiLineBuffer = split.remainingBuffer) }
        }
    }

    private fun cancelBuffer() {
        val state = _uiState.value
        if (state.multiLineBuffer.isNotEmpty() || state.inputValue.text.isNotEmpty()) {
            appendEntry(EntryKind.COMMAND, "${state.inputValue.text}\\c", prompt = state.currentPrompt)
            _uiState.update { it.copy(multiLineBuffer = "", inputValue = TextFieldValue("")) }
        } else {
            appendEntry(EntryKind.COMMAND, "\\c", prompt = state.currentPrompt)
        }
    }

    private fun recordHistory(cmd: String) {
        val clean = cmd.trim()
        if (clean.isEmpty()) return
        if (commandHistory.lastOrNull() != clean) {
            commandHistory.add(clean)
            if (commandHistory.size > MAX_HISTORY) {
                commandHistory.removeAt(0)
            }
            persistHistory()
        }
        historyCursor = commandHistory.size
    }

    fun onClearScreen() {
        _uiState.update {
            it.copy(
                entries = listOf(TerminalEntry(nextId.getAndIncrement(), EntryKind.BANNER, WELCOME_BANNER)),
                multiLineBuffer = ""
            )
        }
    }

    fun onLoadPreset(preset: SebaPreset) {
        _uiState.update { it.copy(isBusy = true, multiLineBuffer = "") }
        viewModelScope.launch {
            val result = withContext(dbDispatcher) {
                engine.executeScript(preset.script)
                val desc = engine.executeStatement("DESCRIBE ${preset.tableName};")
                Triple(engine.activeDatabase, engine.inTransaction, desc)
            }
            val (dbName, inTx, descOut) = result
            appendEntry(
                EntryKind.INFO,
                "Loaded SEBA preset: ${preset.title} (${preset.subtitle})\nDatabase changed to $dbName"
            )
            appendEntry(EntryKind.COMMAND, "DESCRIBE ${preset.tableName};", prompt = "mysql> ")
            appendEntry(
                if (descOut.isError) EntryKind.ERROR else EntryKind.TABLE,
                descOut.text,
                hint = if (descOut.isError) descOut.hint else null
            )
            _uiState.update {
                it.copy(activeDatabase = dbName, inTransaction = inTx, isBusy = false)
            }
        }
    }

    fun onSelectDrill(drill: ExamDrill) {
        val preset = SebaPresets.findById(drill.presetId)
        _uiState.update { it.copy(activeDrill = drill, showDrillSolution = false) }
        if (preset != null) {
            onLoadPreset(preset)
        }
    }

    fun onToggleDrillSolution() {
        _uiState.update { it.copy(showDrillSolution = !it.showDrillSolution) }
    }

    fun onInsertDrillSolution() {
        val sol = _uiState.value.activeDrill?.solutionSql ?: return
        _uiState.update {
            it.copy(inputValue = TextFieldValue(sol, TextRange(sol.length)))
        }
    }

    fun onDismissDrill() {
        _uiState.update { it.copy(activeDrill = null, showDrillSolution = false) }
    }

    fun onSetFontSize(sizeSp: Float) {
        val clamped = sizeSp.coerceIn(11f, 18f)
        prefs.edit().putFloat(KEY_FONT_SIZE, clamped).apply()
        _uiState.update { it.copy(fontSizeSp = clamped) }
    }

    fun onStepFontSize(delta: Float) {
        onSetFontSize(_uiState.value.fontSizeSp + delta)
    }

    fun onSetTheme(themeId: TerminalThemeId) {
        prefs.edit().putString(KEY_THEME, themeId.name).apply()
        _uiState.update { it.copy(themeId = themeId) }
    }

    fun onSetExamHints(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HINTS, enabled).apply()
        _uiState.update { it.copy(examHintsEnabled = enabled) }
    }

    fun onResetAllDatabases() {
        _uiState.update { it.copy(isBusy = true, multiLineBuffer = "") }
        viewModelScope.launch {
            withContext(dbDispatcher) {
                engine.resetAllDatabases()
            }
            appendEntry(EntryKind.INFO, "All user databases deleted. Session reset.")
            _uiState.update {
                it.copy(
                    activeDatabase = null,
                    inTransaction = false,
                    isBusy = false
                )
            }
        }
    }

    private fun appendEntry(kind: EntryKind, text: String, prompt: String? = null, hint: String? = null) {
        val entry = TerminalEntry(nextId.getAndIncrement(), kind, text, prompt, hint)
        _uiState.update { state ->
            val updated = state.entries + entry
            state.copy(entries = if (updated.size > 400) updated.takeLast(400) else updated)
        }
    }

    companion object {
        private const val KEY_FONT_SIZE = "font_size_sp"
        private const val KEY_THEME = "theme_id"
        private const val KEY_HINTS = "exam_hints"
        private const val KEY_HISTORY = "cmd_history"
        private const val HISTORY_SEP = "\u001E"
        private const val MAX_HISTORY = 100

        private val WELCOME_BANNER = """
            Welcome to the MySQL monitor.  Commands end with ; or \g.
            Your MySQL connection id is 1
            Server version: 5.6.51-log MySQL Community Server (GPL)

            Type 'help;' or '\h' for help. Type '\c' to clear the current input statement.
            Type '\load school' or open ☰ menu for SEBA Class 10 datasets.
        """.trimIndent()

        private val HELP_TEXT = """
            List of all MySQL commands:
            Note that all text commands must be first on line and end with ';'
            ?         (\?) Synonym for `help'.
            clear     (\c) Clear the current input statement.
            clear;         Clear terminal screen output.
            exit      (\q) Exit mysql (returns to prompt in practice mode).
            go        (\g) Send command to mysql server.
            help      (\h) Display this help.
            \load <name>   Load SEBA dataset (school, customer, worker,
                           coach, garments, product, activity).
        """.trimIndent()
    }
}

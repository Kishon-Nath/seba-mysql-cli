package com.seba.mysqlcli.ui.terminal

import android.app.Application
import android.content.Context
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.seba.mysqlcli.data.presets.SebaPreset
import com.seba.mysqlcli.data.study.TryTerminalAction
import com.seba.mysqlcli.engine.driver.AndroidSqliteDriver
import com.seba.mysqlcli.engine.executor.MysqlEngine
import com.seba.mysqlcli.ui.theme.TerminalThemeId
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

class TerminalViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences("mysql_cli_prefs", Context.MODE_PRIVATE)
    // Single-threaded dispatcher guarantees SQLite transactions & savepoints always share one thread.
    private val dbDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private val engine = MysqlEngine(AndroidSqliteDriver.createStorage(application))

    val controller: TerminalSessionController = TerminalSessionController(
        engine = engine,
        initialFontSize = prefs.getFloat(KEY_FONT_SIZE, 13f).coerceIn(
            TerminalSessionController.MIN_FONT_SP,
            TerminalSessionController.MAX_FONT_SP
        ),
        initialThemeId = prefs.getString(KEY_THEME, TerminalThemeId.CLASSIC_WHITE.name)
            ?.let { name -> TerminalThemeId.entries.firstOrNull { it.name == name } }
            ?: TerminalThemeId.CLASSIC_WHITE,
        initialCoachEnabled = prefs.getBoolean(KEY_COACH_MODE, true),
        initialHistory = (prefs.getString(KEY_HISTORY, "") ?: "")
            .split(HISTORY_SEP)
            .filter { it.isNotBlank() },
        onPersistHistory = { list ->
            prefs.edit().putString(KEY_HISTORY, list.joinToString(HISTORY_SEP)).apply()
        },
        onPersistFontSize = { size ->
            prefs.edit().putFloat(KEY_FONT_SIZE, size).apply()
        },
        onPersistTheme = { theme ->
            prefs.edit().putString(KEY_THEME, theme.name).apply()
        },
        onPersistCoachMode = { enabled ->
            prefs.edit().putBoolean(KEY_COACH_MODE, enabled).apply()
        }
    )

    val uiState: StateFlow<TerminalUiState> = controller.uiState

    override fun onCleared() {
        super.onCleared()
        dbDispatcher.close()
    }

    // Navigation
    fun navigateTo(screen: AppScreen) = controller.navigateTo(screen)
    fun navigateBack() = controller.navigateBack()
    fun exitToTerminal() = controller.exitToTerminal()

    // Search / Tab / Expand State (survives rotation)
    fun updateHelpSearch(q: String) = controller.updateHelpSearch(q)
    fun updateHelpTab(tab: Int) = controller.updateHelpTab(tab)
    fun toggleHelpExpanded(id: String) = controller.toggleHelpExpanded(id)
    fun updateTbSearch(q: String) = controller.updateTbSearch(q)
    fun updateTbTab(tab: Int) = controller.updateTbTab(tab)
    fun updateTopicsSearch(q: String) = controller.updateTopicsSearch(q)
    fun updateHslcSearch(q: String) = controller.updateHslcSearch(q)
    fun updateHslcTab(tab: Int) = controller.updateHslcTab(tab)
    fun toggleStudyExpanded(id: String) = controller.toggleStudyExpanded(id)

    // Input & Accessory Bar
    fun onInputChange(newValue: TextFieldValue) = controller.onInputChange(newValue)
    fun onInsertSymbol(symbol: String) = controller.onInsertSymbol(symbol)
    fun onHistoryUp() = controller.onHistoryUp()
    fun onHistoryDown() = controller.onHistoryDown()
    fun onCancelBuffer() = controller.cancelPendingBuffer()
    fun startNewSession() = controller.startNewSession()

    fun onSubmitLine(forceRunWithSemicolon: Boolean = false) {
        when (val plan = controller.prepareSubmitLine(forceRunWithSemicolon)) {
            TerminalSessionController.SubmitPlan.Done -> {}
            TerminalSessionController.SubmitPlan.OpenDbExplorer -> openDbExplorer()
            is TerminalSessionController.SubmitPlan.LoadPreset -> {
                viewModelScope.launch {
                    withContext(dbDispatcher) {
                        controller.loadPresetNow(plan.preset)
                    }
                }
            }
            is TerminalSessionController.SubmitPlan.ExecuteStatements -> {
                viewModelScope.launch {
                    withContext(dbDispatcher) {
                        controller.executeStatementsNow(plan.statements)
                    }
                }
            }
        }
    }

    fun onClearScreen() = controller.clearScreen()

    fun onLoadPreset(preset: SebaPreset) {
        viewModelScope.launch {
            withContext(dbDispatcher) {
                controller.loadPresetNow(preset)
            }
        }
    }

    fun launchTryOnTerminal(action: TryTerminalAction) {
        viewModelScope.launch {
            withContext(dbDispatcher) {
                controller.launchTryOnTerminalNow(action)
            }
        }
    }

    // 2-Tab DB Explorer (/dbs)
    fun openDbExplorer(initialTab: Int? = null, dbFilter: String? = null) {
        viewModelScope.launch {
            withContext(dbDispatcher) {
                controller.openDbExplorerNow(initialTab = initialTab, dbFilter = dbFilter)
            }
        }
    }

    fun updateDbExplorerTab(tab: Int) = controller.updateDbExplorerTab(tab)
    fun updateDbExplorerFilter(db: String?) = controller.updateDbExplorerFilter(db)
    fun explorerPrepareNewDatabase() = controller.explorerPrepareNewDatabase()

    fun explorerUseDatabase(dbName: String) {
        viewModelScope.launch {
            withContext(dbDispatcher) {
                controller.explorerUseDatabaseNow(dbName)
            }
        }
    }

    fun explorerDropDatabase(dbName: String) {
        viewModelScope.launch {
            withContext(dbDispatcher) {
                controller.explorerDropDatabaseNow(dbName)
            }
        }
    }

    fun explorerDescribeTable(dbName: String, tableName: String) {
        viewModelScope.launch {
            withContext(dbDispatcher) {
                controller.explorerDescribeTableNow(dbName, tableName)
            }
        }
    }

    fun explorerSelectAll(dbName: String, tableName: String) {
        viewModelScope.launch {
            withContext(dbDispatcher) {
                controller.explorerSelectAllNow(dbName, tableName)
            }
        }
    }

    fun explorerDropTable(dbName: String, tableName: String) {
        viewModelScope.launch {
            withContext(dbDispatcher) {
                controller.explorerDropTableNow(dbName, tableName)
            }
        }
    }

    fun explorerDropColumn(dbName: String, tableName: String, columnName: String) {
        viewModelScope.launch {
            withContext(dbDispatcher) {
                controller.explorerDropColumnNow(dbName, tableName, columnName)
            }
        }
    }

    // Settings & Reset Dialog
    fun setFontSize(sizeSp: Float) = controller.setFontSize(sizeSp)
    fun stepFontSize(delta: Float) = controller.stepFontSize(delta)
    fun setTheme(themeId: TerminalThemeId) = controller.setTheme(themeId)
    fun setCoachMode(enabled: Boolean) = controller.setCoachMode(enabled)
    fun openResetDialog() = controller.setShowResetConfirmDialog(true)
    fun dismissResetDialog() = controller.setShowResetConfirmDialog(false)

    fun confirmResetAllDatabases() {
        viewModelScope.launch {
            withContext(dbDispatcher) {
                controller.resetAllDatabasesNow()
            }
        }
    }

    companion object {
        private const val KEY_FONT_SIZE = "font_size_sp"
        private const val KEY_THEME = "theme_id"
        private const val KEY_COACH_MODE = "coach_mode_enabled"
        private const val KEY_HISTORY = "cmd_history"
        private const val HISTORY_SEP = "\u001E"
    }
}

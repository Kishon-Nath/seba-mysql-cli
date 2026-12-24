package com.seba.mysqlcli

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.seba.mysqlcli.ui.explorer.DbExplorerScreen
import com.seba.mysqlcli.ui.help.HelpGuideScreen
import com.seba.mysqlcli.ui.menu.HslcImportantScreen
import com.seba.mysqlcli.ui.menu.ImportantTopicsScreen
import com.seba.mysqlcli.ui.menu.StudyMenuHomeScreen
import com.seba.mysqlcli.ui.menu.TextbookExercisesScreen
import com.seba.mysqlcli.ui.terminal.AppScreen
import com.seba.mysqlcli.ui.terminal.TerminalScreen
import com.seba.mysqlcli.ui.terminal.TerminalViewModel
import com.seba.mysqlcli.ui.theme.MySqlCliTheme

class MainActivity : ComponentActivity() {

    // Retained across configuration changes (portrait <-> landscape rotation).
    private val vm: TerminalViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#0A0A0A")),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK)
        )
        setContent {
            val state by vm.uiState.collectAsState()

            BackHandler(enabled = state.currentScreen !is AppScreen.Terminal) {
                vm.navigateBack()
            }

            MySqlCliTheme(themeId = state.themeId) {
                when (state.currentScreen) {
                    AppScreen.Terminal -> TerminalScreen(viewModel = vm)
                    AppScreen.HelpGuide -> HelpGuideScreen(
                        searchQuery = state.helpSearchQuery,
                        selectedTab = state.helpSelectedTab,
                        expandedIds = state.expandedHelpIds,
                        onSearchChange = vm::updateHelpSearch,
                        onSelectTab = vm::updateHelpTab,
                        onToggleExpand = vm::toggleHelpExpanded,
                        onTryOnTerminal = vm::launchTryOnTerminal,
                        onBack = vm::navigateBack,
                        onExitToTerminal = vm::exitToTerminal
                    )
                    AppScreen.StudyMenuHome -> StudyMenuHomeScreen(
                        onOpenSection = vm::navigateTo,
                        onBack = vm::navigateBack,
                        onExitToTerminal = vm::exitToTerminal
                    )
                    AppScreen.TextbookExercises -> TextbookExercisesScreen(
                        searchQuery = state.tbSearchQuery,
                        selectedTab = state.tbSelectedTab,
                        expandedIds = state.expandedStudyIds,
                        onSearchChange = vm::updateTbSearch,
                        onSelectTab = vm::updateTbTab,
                        onToggleExpand = vm::toggleStudyExpanded,
                        onTryOnTerminal = vm::launchTryOnTerminal,
                        onBack = vm::navigateBack,
                        onExitToTerminal = vm::exitToTerminal
                    )
                    AppScreen.ImportantTopics -> ImportantTopicsScreen(
                        searchQuery = state.topicsSearchQuery,
                        expandedIds = state.expandedStudyIds,
                        onSearchChange = vm::updateTopicsSearch,
                        onToggleExpand = vm::toggleStudyExpanded,
                        onTryOnTerminal = vm::launchTryOnTerminal,
                        onBack = vm::navigateBack,
                        onExitToTerminal = vm::exitToTerminal
                    )
                    AppScreen.HslcImportant -> HslcImportantScreen(
                        searchQuery = state.hslcSearchQuery,
                        selectedTab = state.hslcSelectedTab,
                        expandedIds = state.expandedStudyIds,
                        onSearchChange = vm::updateHslcSearch,
                        onSelectTab = vm::updateHslcTab,
                        onToggleExpand = vm::toggleStudyExpanded,
                        onTryOnTerminal = vm::launchTryOnTerminal,
                        onBack = vm::navigateBack,
                        onExitToTerminal = vm::exitToTerminal
                    )
                    AppScreen.DbExplorer -> DbExplorerScreen(
                        snapshot = state.dbExplorerSnapshot,
                        selectedTab = state.dbExplorerTab,
                        selectedDbFilter = state.dbExplorerFilter,
                        onSelectTab = vm::updateDbExplorerTab,
                        onSelectDbFilter = vm::updateDbExplorerFilter,
                        onNewDatabase = vm::explorerPrepareNewDatabase,
                        onUseDatabase = vm::explorerUseDatabase,
                        onDropDatabase = vm::explorerDropDatabase,
                        onDescribeTable = vm::explorerDescribeTable,
                        onSelectAllTable = vm::explorerSelectAll,
                        onDropTable = vm::explorerDropTable,
                        onDropColumn = vm::explorerDropColumn,
                        onBack = vm::navigateBack,
                        onExitToTerminal = vm::exitToTerminal
                    )
                }
            }
        }
    }
}

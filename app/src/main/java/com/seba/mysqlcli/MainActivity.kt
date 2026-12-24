package com.seba.mysqlcli

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.seba.mysqlcli.ui.terminal.TerminalScreen
import com.seba.mysqlcli.ui.terminal.TerminalViewModel
import com.seba.mysqlcli.ui.theme.MySqlCliTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.parseColor("#0A0A0A")),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.BLACK)
        )
        setContent {
            val vm: TerminalViewModel = viewModel()
            val state by vm.uiState.collectAsState()
            MySqlCliTheme(themeId = state.themeId) {
                TerminalScreen(viewModel = vm)
            }
        }
    }
}

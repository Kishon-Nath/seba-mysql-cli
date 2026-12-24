package com.seba.mysqlcli.ui.drawer

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seba.mysqlcli.data.presets.ExamDrill
import com.seba.mysqlcli.data.presets.SebaPreset
import com.seba.mysqlcli.data.presets.SebaPresets
import com.seba.mysqlcli.ui.terminal.TerminalUiState
import com.seba.mysqlcli.ui.theme.LocalTerminalColors
import com.seba.mysqlcli.ui.theme.TerminalFontFamily
import com.seba.mysqlcli.ui.theme.TerminalThemeId

private enum class DrawerTab(val label: String) {
    PRESETS("Presets"),
    DRILLS("Drills"),
    SYNTAX("Syntax"),
    SETTINGS("Settings")
}

@Composable
fun TerminalDrawerContent(
    state: TerminalUiState,
    onSelectPreset: (SebaPreset) -> Unit,
    onSelectDrill: (ExamDrill) -> Unit,
    onSetTheme: (TerminalThemeId) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetExamHints: (Boolean) -> Unit,
    onResetAll: () -> Unit
) {
    val colors = LocalTerminalColors.current
    var selectedTab by remember { mutableStateOf(DrawerTab.PRESETS) }
    var showResetConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .width(310.dp)
            .fillMaxHeight()
            .background(Color(0xFF0E0E0E))
            .statusBarsPadding()
    ) {
        // Drawer title
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = "MySQL CLI Practice",
                color = colors.foreground,
                fontFamily = TerminalFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "SEBA Class 10 • Ch. 3 Offline Lab",
                color = colors.dimText,
                fontFamily = TerminalFontFamily,
                fontSize = 11.sp
            )
        }

        // Compact tab strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            DrawerTab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .background(
                            color = if (isSelected) colors.keyBg else Color.Transparent,
                            shape = RoundedCornerShape(4.dp)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isSelected) colors.foreground else colors.divider,
                            shape = RoundedCornerShape(4.dp)
                        )
                        .clickable { selectedTab = tab }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        color = if (isSelected) colors.foreground else colors.dimText,
                        fontFamily = TerminalFontFamily,
                        fontSize = 10.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(color = colors.divider)

        when (selectedTab) {
            DrawerTab.PRESETS -> {
                LazyColumn(modifier = Modifier.weight(1f).padding(12.dp)) {
                    item {
                        Text(
                            text = "Tap any dataset to seed & DESCRIBE it:",
                            color = colors.dimText,
                            fontFamily = TerminalFontFamily,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    items(SebaPresets.ALL_PRESETS, key = { it.id }) { preset ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .background(colors.keyBg, RoundedCornerShape(6.dp))
                                .border(1.dp, colors.keyBorder, RoundedCornerShape(6.dp))
                                .clickable { onSelectPreset(preset) }
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = preset.title,
                                    color = colors.foreground,
                                    fontFamily = TerminalFontFamily,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "\\load ${preset.id}",
                                    color = colors.dimText,
                                    fontFamily = TerminalFontFamily,
                                    fontSize = 10.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = preset.subtitle,
                                color = colors.hintText,
                                fontFamily = TerminalFontFamily,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            DrawerTab.DRILLS -> {
                LazyColumn(modifier = Modifier.weight(1f).padding(12.dp)) {
                    item {
                        Text(
                            text = "Tap a drill to load its DB and practice live:",
                            color = colors.dimText,
                            fontFamily = TerminalFontFamily,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                    }
                    items(SebaPresets.EXAM_DRILLS, key = { it.id }) { drill ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 8.dp)
                                .background(colors.keyBg, RoundedCornerShape(6.dp))
                                .border(1.dp, colors.keyBorder, RoundedCornerShape(6.dp))
                                .clickable { onSelectDrill(drill) }
                                .padding(10.dp)
                        ) {
                            Text(
                                text = drill.source,
                                color = colors.accent,
                                fontFamily = TerminalFontFamily,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = drill.prompt,
                                color = colors.foreground,
                                fontFamily = TerminalFontFamily,
                                fontSize = 11.sp,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }

            DrawerTab.SYNTAX -> {
                LazyColumn(modifier = Modifier.weight(1f).padding(12.dp)) {
                    items(SebaPresets.SYNTAX_CARD, key = { it.title }) { section ->
                        Column(modifier = Modifier.padding(bottom = 12.dp)) {
                            Text(
                                text = section.title.uppercase(),
                                color = colors.accent,
                                fontFamily = TerminalFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                            section.items.forEach { (syntax, desc) ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 3.dp)
                                ) {
                                    Text(
                                        text = syntax,
                                        color = colors.foreground,
                                        fontFamily = TerminalFontFamily,
                                        fontSize = 10.sp
                                    )
                                    Text(
                                        text = "  -- $desc",
                                        color = colors.dimText,
                                        fontFamily = TerminalFontFamily,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            DrawerTab.SETTINGS -> {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Theme selector
                    Column {
                        Text(
                            text = "Terminal Theme",
                            color = colors.foreground,
                            fontFamily = TerminalFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        TerminalThemeId.entries.forEach { themeId ->
                            val selected = state.themeId == themeId
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 3.dp)
                                    .background(if (selected) colors.keyBg else Color.Transparent, RoundedCornerShape(4.dp))
                                    .border(1.dp, if (selected) colors.foreground else colors.divider, RoundedCornerShape(4.dp))
                                    .clickable { onSetTheme(themeId) }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = themeId.displayName,
                                    color = when (themeId) {
                                        TerminalThemeId.CLASSIC_WHITE -> Color(0xFFF0F0F0)
                                        TerminalThemeId.RETRO_GREEN -> Color(0xFF00FF66)
                                        TerminalThemeId.AMBER -> Color(0xFFFFB000)
                                    },
                                    fontFamily = TerminalFontFamily,
                                    fontSize = 12.sp
                                )
                                if (selected) {
                                    Text(
                                        text = "[ACTIVE]",
                                        color = colors.dimText,
                                        fontFamily = TerminalFontFamily,
                                        fontSize = 10.sp
                                    )
                                }
                            }
                        }
                    }

                    // Font size slider
                    Column {
                        Text(
                            text = "Font Size: ${state.fontSizeSp.toInt()}sp",
                            color = colors.foreground,
                            fontFamily = TerminalFontFamily,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = state.fontSizeSp,
                            onValueChange = onSetFontSize,
                            valueRange = 11f..18f,
                            steps = 6
                        )
                    }

                    // Exam hint mode switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Exam Hint Mode",
                                color = colors.foreground,
                                fontFamily = TerminalFontFamily,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Show 1-line hint below SQL errors",
                                color = colors.dimText,
                                fontFamily = TerminalFontFamily,
                                fontSize = 10.sp
                            )
                        }
                        Switch(
                            checked = state.examHintsEnabled,
                            onCheckedChange = onSetExamHints
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Reset All Databases
                    Button(
                        onClick = { showResetConfirm = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF3B1212),
                            contentColor = Color(0xFFFF8888)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Reset All Databases",
                            fontFamily = TerminalFontFamily,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = Color(0xFF141414),
            title = {
                Text(
                    "Reset All Databases?",
                    color = colors.foreground,
                    fontFamily = TerminalFontFamily,
                    fontSize = 15.sp
                )
            },
            text = {
                Text(
                    "This permanently deletes all user-created databases and tables on this device.",
                    color = colors.dimText,
                    fontFamily = TerminalFontFamily,
                    fontSize = 12.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showResetConfirm = false
                    onResetAll()
                }) {
                    Text("Reset", color = Color(0xFFFF6B6B), fontFamily = TerminalFontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text("Cancel", color = colors.foreground, fontFamily = TerminalFontFamily)
                }
            }
        )
    }
}

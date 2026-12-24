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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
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
import com.seba.mysqlcli.data.presets.SebaPreset
import com.seba.mysqlcli.data.presets.SebaPresets
import com.seba.mysqlcli.ui.components.StatusPill
import com.seba.mysqlcli.ui.components.V2Colors
import com.seba.mysqlcli.ui.terminal.TerminalUiState
import com.seba.mysqlcli.ui.theme.LocalTerminalColors
import com.seba.mysqlcli.ui.theme.TerminalMonoFont
import com.seba.mysqlcli.ui.theme.TerminalThemeId

private enum class DrawerTab(val label: String) {
    PRESETS("Presets"),
    SETTINGS("Settings")
}

@Composable
fun TerminalDrawerContent(
    state: TerminalUiState,
    onOpenStudyMenu: () -> Unit,
    onOpenHelpGuide: () -> Unit,
    onOpenDbExplorer: () -> Unit,
    onSelectPreset: (SebaPreset) -> Unit,
    onSetTheme: (TerminalThemeId) -> Unit,
    onSetFontSize: (Float) -> Unit,
    onSetCoachMode: (Boolean) -> Unit,
    onRequestResetAll: () -> Unit
) {
    val colors = LocalTerminalColors.current
    var selectedTab by remember { mutableStateOf(DrawerTab.PRESETS) }

    Column(
        modifier = Modifier
            .width(310.dp)
            .fillMaxHeight()
            .background(V2Colors.Surface)
            .statusBarsPadding()
    ) {
        // Drawer title
        Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
            Text(
                text = "MySQL CLI Practice",
                color = colors.foreground,
                fontFamily = TerminalMonoFont,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "SEBA Class 10 • Ch. 3 Lab • Created by KAISHON",
                color = colors.dimText,
                fontFamily = TerminalMonoFont,
                fontSize = 11.sp
            )
        }

        // Top Launch Cards (/menu, /help, /dbs)
        Column(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DrawerLaunchCard(
                badge = "/menu",
                badgeBg = V2Colors.YearsBg,
                badgeText = V2Colors.YearsText,
                title = "SEBA Ch. 3 Study Hub",
                subtitle = "Textbook Exercises, Topics & HSLC Papers",
                onClick = onOpenStudyMenu
            )
            DrawerLaunchCard(
                badge = "/help",
                badgeBg = V2Colors.SafeBg,
                badgeText = V2Colors.SafeText,
                title = "Visual Command Guide",
                subtitle = "Official MySQL vs. App Custom Commands",
                onClick = onOpenHelpGuide
            )
            DrawerLaunchCard(
                badge = "/dbs",
                badgeBg = V2Colors.AppOnlyBg,
                badgeText = V2Colors.AppOnlyText,
                title = "DB Explorer",
                subtitle = "Browse Databases, Tables, Keys & Drop Actions",
                onClick = onOpenDbExplorer
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // 2 Tabs Only: Presets & Settings
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = tab.label,
                        color = if (isSelected) colors.foreground else colors.dimText,
                        fontFamily = TerminalMonoFont,
                        fontSize = 11.sp,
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
                            text = "Tap any dataset to cleanly reset, seed & DESCRIBE:",
                            color = colors.dimText,
                            fontFamily = TerminalMonoFont,
                            fontSize = 10.5.sp,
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
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = preset.title,
                                    color = colors.foreground,
                                    fontFamily = TerminalMonoFont,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "/load ${preset.id}",
                                    color = V2Colors.AppOnlyText,
                                    fontFamily = TerminalMonoFont,
                                    fontSize = 10.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = preset.subtitle,
                                color = colors.hintText,
                                fontFamily = TerminalMonoFont,
                                fontSize = 11.sp
                            )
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
                            fontFamily = TerminalMonoFont,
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
                                    fontFamily = TerminalMonoFont,
                                    fontSize = 12.sp
                                )
                                if (selected) {
                                    Text(
                                        text = "[ACTIVE]",
                                        color = colors.dimText,
                                        fontFamily = TerminalMonoFont,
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
                            fontFamily = TerminalMonoFont,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Slider(
                            value = state.fontSizeSp,
                            onValueChange = onSetFontSize,
                            valueRange = 10f..22f,
                            steps = 11
                        )
                    }

                    // Beginner SQL Coach toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Beginner SQL Coach",
                                color = colors.foreground,
                                fontFamily = TerminalMonoFont,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Smart error tips & exam-trap alerts",
                                color = colors.dimText,
                                fontFamily = TerminalMonoFont,
                                fontSize = 10.sp
                            )
                        }
                        Switch(
                            checked = state.coachModeEnabled,
                            onCheckedChange = onSetCoachMode
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Reset All Databases
                    Button(
                        onClick = onRequestResetAll,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF3B1212),
                            contentColor = Color(0xFFFF8888)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Reset All Databases",
                            fontFamily = TerminalMonoFont,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerLaunchCard(
    badge: String,
    badgeBg: Color,
    badgeText: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(V2Colors.Card, RoundedCornerShape(7.dp))
            .border(1.dp, V2Colors.CardBorder, RoundedCornerShape(7.dp))
            .clickable(onClick = onClick)
            .padding(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                color = Color.White,
                fontFamily = TerminalMonoFont,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
            StatusPill(text = badge, bgColor = badgeBg, textColor = badgeText)
        }
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = subtitle,
            color = V2Colors.TextSecondary,
            fontFamily = TerminalMonoFont,
            fontSize = 10.5.sp,
            lineHeight = 14.sp
        )
    }
}

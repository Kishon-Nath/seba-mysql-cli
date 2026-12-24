package com.seba.mysqlcli.ui.help

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seba.mysqlcli.data.help.CommandHelpData
import com.seba.mysqlcli.data.study.CommandHelpItem
import com.seba.mysqlcli.data.study.TryTerminalAction
import com.seba.mysqlcli.ui.components.CalloutNote
import com.seba.mysqlcli.ui.components.OverlayTopBar
import com.seba.mysqlcli.ui.components.SearchBarDark
import com.seba.mysqlcli.ui.components.StatusPill
import com.seba.mysqlcli.ui.components.TryOnTerminalButton
import com.seba.mysqlcli.ui.components.V2Colors
import com.seba.mysqlcli.ui.components.WrappedSqlCodeBox
import com.seba.mysqlcli.ui.theme.TerminalMonoFont
import com.seba.mysqlcli.ui.theme.terminalTextStyle

@Composable
fun HelpGuideScreen(
    searchQuery: String,
    selectedTab: Int,
    expandedIds: Set<String>,
    onSearchChange: (String) -> Unit,
    onSelectTab: (Int) -> Unit,
    onToggleExpand: (String) -> Unit,
    onTryOnTerminal: (TryTerminalAction) -> Unit,
    onBack: () -> Unit,
    onExitToTerminal: () -> Unit
) {
    val officialFiltered = remember(searchQuery) {
        filterCommands(CommandHelpData.OFFICIAL_COMMANDS, searchQuery)
    }
    val appFiltered = remember(searchQuery) {
        filterCommands(CommandHelpData.APP_SHORTCUTS, searchQuery)
    }
    val activeList = if (selectedTab == 0) officialFiltered else appFiltered

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(V2Colors.Canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        OverlayTopBar(
            title = "Command Guide",
            onBack = onBack,
            onExitToTerminal = onExitToTerminal
        )

        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            SearchBarDark(
                query = searchQuery,
                placeholder = "Search command, category, or syntax...",
                onQueryChange = onSearchChange
            )

            Spacer(modifier = Modifier.height(10.dp))

            // 2 Clear Tabs (horizontally scrollable fallback so labels never clip on narrow screens)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HelpTabChip(
                    label = "Official MySQL (${officialFiltered.size})",
                    selected = selectedTab == 0,
                    accentColor = V2Colors.SafeText,
                    bgColor = V2Colors.SafeBg,
                    onClick = { onSelectTab(0) }
                )
                HelpTabChip(
                    label = "App Shortcuts (${appFiltered.size})",
                    selected = selectedTab == 1,
                    accentColor = V2Colors.AppOnlyText,
                    bgColor = V2Colors.AppOnlyBg,
                    onClick = { onSelectTab(1) }
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (selectedTab == 0) {
                StatusPill(
                    text = "✓ Safe for SEBA HSLC Exam",
                    bgColor = V2Colors.SafeBg,
                    textColor = V2Colors.SafeText,
                    borderColor = V2Colors.SafeBorder.copy(alpha = 0.5f)
                )
            } else {
                StatusPill(
                    text = "★ Practice Only — Do NOT write in exam",
                    bgColor = V2Colors.AppOnlyBg,
                    textColor = V2Colors.AppOnlyText,
                    borderColor = V2Colors.AppOnlyText.copy(alpha = 0.45f)
                )
            }
        }

        HorizontalDivider(color = V2Colors.TopBarBorder)

        if (activeList.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "No commands match \"$searchQuery\".",
                    color = V2Colors.TextDim,
                    fontFamily = TerminalMonoFont,
                    fontSize = 12.sp
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(activeList, key = { it.id }) { item ->
                    CommandHelpCard(
                        item = item,
                        expanded = item.id in expandedIds,
                        onToggle = { onToggleExpand(item.id) },
                        onTryOnTerminal = onTryOnTerminal
                    )
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

private fun filterCommands(items: List<CommandHelpItem>, query: String): List<CommandHelpItem> {
    val q = query.trim().lowercase()
    if (q.isEmpty()) return items
    return items.filter {
        it.commandTitle.lowercase().contains(q) ||
            it.shortLabel.lowercase().contains(q) ||
            it.category.lowercase().contains(q) ||
            it.definition.lowercase().contains(q) ||
            it.syntax.lowercase().contains(q)
    }
}

@Composable
private fun HelpTabChip(
    label: String,
    selected: Boolean,
    accentColor: Color,
    bgColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                color = if (selected) bgColor else V2Colors.Card,
                shape = RoundedCornerShape(6.dp)
            )
            .border(
                width = 1.dp,
                color = if (selected) accentColor else V2Colors.CardBorder,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) accentColor else V2Colors.TextSecondary,
            fontFamily = TerminalMonoFont,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun CommandHelpCard(
    item: CommandHelpItem,
    expanded: Boolean,
    onToggle: () -> Unit,
    onTryOnTerminal: (TryTerminalAction) -> Unit
) {
    val catBg = if (item.isOfficialMysql) Color(0xFF1A2230) else V2Colors.AppOnlyBg
    val catText = if (item.isOfficialMysql) V2Colors.YearsText else V2Colors.AppOnlyText

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                color = if (expanded) V2Colors.ExpandedBg else V2Colors.Card,
                shape = RoundedCornerShape(8.dp)
            )
            .border(
                width = 1.dp,
                color = if (expanded) V2Colors.ExpandedBorder else V2Colors.CardBorder,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onToggle)
            .padding(12.dp)
    ) {
        // Collapsed Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(text = item.category, bgColor = catBg, textColor = catText)
                    if (!item.isOfficialMysql) {
                        StatusPill(text = "APP ONLY", bgColor = V2Colors.AppOnlyBg, textColor = V2Colors.AppOnlyText)
                    }
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = item.commandTitle,
                    style = terminalTextStyle(Color.White, 12.5f, FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.shortLabel,
                    color = V2Colors.TextSecondary,
                    fontFamily = TerminalMonoFont,
                    fontSize = 11.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (expanded) "▴" else "▾",
                color = V2Colors.TextSecondary,
                fontFamily = TerminalMonoFont,
                fontSize = 14.sp
            )
        }

        // Expanded Details
        if (expanded) {
            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = V2Colors.ExpandedBorder.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "What it does:",
                color = V2Colors.TextSecondary,
                fontFamily = TerminalMonoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.definition,
                color = V2Colors.TextPrimary,
                fontFamily = TerminalMonoFont,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Real-Life Analogy:",
                color = V2Colors.InfoAccent,
                fontFamily = TerminalMonoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = item.analogy,
                color = V2Colors.TextPrimary,
                fontFamily = TerminalMonoFont,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(8.dp))
            WrappedSqlCodeBox(sql = item.syntax, label = "Syntax:")

            Spacer(modifier = Modifier.height(8.dp))
            WrappedSqlCodeBox(sql = item.example, label = "Example:")

            if (!item.examTrapNote.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                CalloutNote(
                    title = "[Exam Trap]",
                    body = item.examTrapNote,
                    bgColor = V2Colors.TrapBg,
                    accentColor = V2Colors.TrapText
                )
            }

            if (item.tryAction != null) {
                Spacer(modifier = Modifier.height(10.dp))
                TryOnTerminalButton(onClick = { onTryOnTerminal(item.tryAction) })
            }
        }
    }
}

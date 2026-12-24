package com.seba.mysqlcli.ui.menu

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
import com.seba.mysqlcli.data.study.CodingProblemGroup
import com.seba.mysqlcli.data.study.CodingSubQuestion
import com.seba.mysqlcli.data.study.FillBlankItem
import com.seba.mysqlcli.data.study.HslcQuestionsData
import com.seba.mysqlcli.data.study.ImportantTopicItem
import com.seba.mysqlcli.data.study.ImportantTopicsData
import com.seba.mysqlcli.data.study.McqItem
import com.seba.mysqlcli.data.study.QaItem
import com.seba.mysqlcli.data.study.TextbookExerciseData
import com.seba.mysqlcli.data.study.TryTerminalAction
import com.seba.mysqlcli.ui.components.CalloutNote
import com.seba.mysqlcli.ui.components.CodeBlockScrollable
import com.seba.mysqlcli.ui.components.OverlayTopBar
import com.seba.mysqlcli.ui.components.SearchBarDark
import com.seba.mysqlcli.ui.components.StatusPill
import com.seba.mysqlcli.ui.components.TryOnTerminalButton
import com.seba.mysqlcli.ui.components.V2Colors
import com.seba.mysqlcli.ui.components.WrappedSqlCodeBox
import com.seba.mysqlcli.ui.terminal.AppScreen
import com.seba.mysqlcli.ui.theme.TerminalMonoFont

// -----------------------------------------------------------------------------
// StudyMenuHome
// -----------------------------------------------------------------------------

@Composable
fun StudyMenuHomeScreen(
    onOpenSection: (AppScreen) -> Unit,
    onBack: () -> Unit,
    onExitToTerminal: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(V2Colors.Canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        OverlayTopBar(
            title = "SEBA Ch. 3 Study Hub",
            onBack = onBack,
            onExitToTerminal = onExitToTerminal
        )

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Text(
                    text = "Class 10 Computer Science • Chapter 3 (MySQL)",
                    color = V2Colors.TextSecondary,
                    fontFamily = TerminalMonoFont,
                    fontSize = 11.sp
                )
            }
            item {
                HubNavCard(
                    badge = "EXERCISES",
                    badgeBg = Color(0xFF1A2230),
                    badgeText = V2Colors.YearsText,
                    title = "Textbook Exercises (Ch. 3)",
                    subtitle = "Sections I, II, III & IV (MCQs, Blanks, Q&A, Practicals)",
                    onClick = { onOpenSection(AppScreen.TextbookExercises) }
                )
            }
            item {
                HubNavCard(
                    badge = "CONCEPTS",
                    badgeBg = V2Colors.SafeBg,
                    badgeText = V2Colors.SafeText,
                    title = "Important Topics",
                    subtitle = "Complete Chapter 3 Concepts & Missed-in-Video Notes",
                    onClick = { onOpenSection(AppScreen.ImportantTopics) }
                )
            }
            item {
                HubNavCard(
                    badge = "BOARD '23–'26",
                    badgeBg = V2Colors.TrapBg,
                    badgeText = V2Colors.TrapText,
                    title = "HSLC Repeated & Important",
                    subtitle = "SEBA Board 2023–2026 MCQs, Q&A & MySQL Coding",
                    onClick = { onOpenSection(AppScreen.HslcImportant) }
                )
            }
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tip: Every answer starts hidden behind a 'Reveal Answer' dropdown so you can test yourself before peeking.",
                    color = V2Colors.TextDim,
                    fontFamily = TerminalMonoFont,
                    fontSize = 10.5.sp,
                    lineHeight = 15.sp
                )
            }
        }
    }
}

@Composable
private fun HubNavCard(
    badge: String,
    badgeBg: Color,
    badgeText: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(V2Colors.Card, RoundedCornerShape(10.dp))
            .border(1.dp, V2Colors.CardBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            StatusPill(text = badge, bgColor = badgeBg, textColor = badgeText)
            Spacer(modifier = Modifier.height(7.dp))
            Text(
                text = title,
                color = Color.White,
                fontFamily = TerminalMonoFont,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = subtitle,
                color = V2Colors.TextSecondary,
                fontFamily = TerminalMonoFont,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = "→",
            color = V2Colors.TextSecondary,
            fontFamily = TerminalMonoFont,
            fontSize = 16.sp
        )
    }
}

// -----------------------------------------------------------------------------
// TextbookExercises Screen (4 scrollable tabs)
// -----------------------------------------------------------------------------

@Composable
fun TextbookExercisesScreen(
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
    val tabs = listOf("I. MCQs", "II. Blanks", "III. Q & A", "IV. Practicals")
    val q = searchQuery.trim().lowercase()

    val mcqs = remember(q) {
        TextbookExerciseData.mcqs.filter {
            q.isEmpty() || it.question.lowercase().contains(q) ||
                it.correctAnswer.lowercase().contains(q) ||
                it.label.lowercase().contains(q) ||
                it.explanation.lowercase().contains(q) ||
                (it.yearsAndMarks?.lowercase()?.contains(q) == true)
        }
    }
    val blanks = remember(q) {
        TextbookExerciseData.fillBlanks.filter {
            q.isEmpty() || it.question.lowercase().contains(q) ||
                it.answer.lowercase().contains(q) ||
                it.label.lowercase().contains(q) ||
                it.explanation.lowercase().contains(q) ||
                (it.yearsAndMarks?.lowercase()?.contains(q) == true)
        }
    }
    val qas = remember(q) {
        TextbookExerciseData.qaItems.filter {
            q.isEmpty() || it.question.lowercase().contains(q) ||
                it.answerPoints.any { p -> p.lowercase().contains(q) } ||
                it.label.lowercase().contains(q) ||
                (it.exampleSql?.lowercase()?.contains(q) == true) ||
                (it.yearsAndMarks?.lowercase()?.contains(q) == true)
        }
    }
    val groups = remember(q) {
        TextbookExerciseData.practicalGroups.filter { g ->
            q.isEmpty() || g.title.lowercase().contains(q) ||
                g.subtitle.lowercase().contains(q) ||
                (g.yearsAndMarks?.lowercase()?.contains(q) == true) ||
                g.subQuestions.any {
                    it.label.lowercase().contains(q) ||
                        it.prompt.lowercase().contains(q) ||
                        it.sqlSolution.lowercase().contains(q) ||
                        it.explanation.lowercase().contains(q)
                }
        }
    }

    val isCurrentEmpty = when (selectedTab) {
        0 -> mcqs.isEmpty()
        1 -> blanks.isEmpty()
        2 -> qas.isEmpty()
        else -> groups.isEmpty()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(V2Colors.Canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        OverlayTopBar(
            title = "Textbook Exercises",
            onBack = onBack,
            onExitToTerminal = onExitToTerminal
        )

        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            SearchBarDark(
                query = searchQuery,
                placeholder = "Search exercise questions or SQL...",
                onQueryChange = onSearchChange
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                tabs.forEachIndexed { idx, title ->
                    StudyTabChip(
                        label = title,
                        selected = selectedTab == idx,
                        onClick = { onSelectTab(idx) }
                    )
                }
            }
        }
        HorizontalDivider(color = V2Colors.TopBarBorder)

        if (isCurrentEmpty) {
            EmptySearchState()
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    0 -> items(mcqs, key = { it.id }) { item ->
                        McqRevealCard(item, item.id in expandedIds, { onToggleExpand(item.id) })
                    }
                    1 -> items(blanks, key = { it.id }) { item ->
                        FillBlankRevealCard(item, item.id in expandedIds, { onToggleExpand(item.id) })
                    }
                    2 -> items(qas, key = { it.id }) { item ->
                        QaRevealCard(item, item.id in expandedIds, { onToggleExpand(item.id) }, onTryOnTerminal)
                    }
                    3 -> items(groups, key = { it.id }) { group ->
                        CodingGroupCard(group, expandedIds, onToggleExpand, onTryOnTerminal)
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// ImportantTopics Screen
// -----------------------------------------------------------------------------

@Composable
fun ImportantTopicsScreen(
    searchQuery: String,
    expandedIds: Set<String>,
    onSearchChange: (String) -> Unit,
    onToggleExpand: (String) -> Unit,
    onTryOnTerminal: (TryTerminalAction) -> Unit,
    onBack: () -> Unit,
    onExitToTerminal: () -> Unit
) {
    val q = searchQuery.trim().lowercase()
    val filtered = remember(q) {
        ImportantTopicsData.topics.filter {
            q.isEmpty() || it.title.lowercase().contains(q) ||
                it.tag.lowercase().contains(q) ||
                it.summary.lowercase().contains(q) ||
                it.sectionRef.lowercase().contains(q) ||
                it.keyPoints.any { p -> p.lowercase().contains(q) } ||
                (it.exampleSql?.lowercase()?.contains(q) == true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(V2Colors.Canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        OverlayTopBar(
            title = "Important Topics",
            onBack = onBack,
            onExitToTerminal = onExitToTerminal
        )
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            SearchBarDark(
                query = searchQuery,
                placeholder = "Search concepts, tags, or sections...",
                onQueryChange = onSearchChange
            )
        }
        HorizontalDivider(color = V2Colors.TopBarBorder)

        if (filtered.isEmpty()) {
            EmptySearchState()
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.id }) { topic ->
                    ImportantTopicCard(
                        topic = topic,
                        expanded = topic.id in expandedIds,
                        onToggle = { onToggleExpand(topic.id) },
                        onTryOnTerminal = onTryOnTerminal
                    )
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// HslcImportant Screen (3 tabs: MCQs, Q & A, MySQL Coding)
// -----------------------------------------------------------------------------

@Composable
fun HslcImportantScreen(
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
    val tabs = listOf("MCQs", "Q & A", "MySQL Coding")
    val q = searchQuery.trim().lowercase()

    val mcqs = remember(q) {
        HslcQuestionsData.mcqs.filter {
            q.isEmpty() || it.question.lowercase().contains(q) ||
                it.label.lowercase().contains(q) ||
                it.correctAnswer.lowercase().contains(q) ||
                it.explanation.lowercase().contains(q) ||
                (it.yearsAndMarks?.lowercase()?.contains(q) == true)
        }
    }
    val qas = remember(q) {
        HslcQuestionsData.qaItems.filter {
            q.isEmpty() || it.question.lowercase().contains(q) ||
                it.label.lowercase().contains(q) ||
                it.answerPoints.any { p -> p.lowercase().contains(q) } ||
                (it.exampleSql?.lowercase()?.contains(q) == true) ||
                (it.yearsAndMarks?.lowercase()?.contains(q) == true)
        }
    }
    val groups = remember(q) {
        HslcQuestionsData.codingGroups.filter { g ->
            q.isEmpty() || g.title.lowercase().contains(q) ||
                g.subtitle.lowercase().contains(q) ||
                (g.yearsAndMarks?.lowercase()?.contains(q) == true) ||
                g.subQuestions.any {
                    it.label.lowercase().contains(q) ||
                        it.prompt.lowercase().contains(q) ||
                        it.sqlSolution.lowercase().contains(q) ||
                        it.explanation.lowercase().contains(q)
                }
        }
    }

    val isCurrentEmpty = when (selectedTab) {
        0 -> mcqs.isEmpty()
        1 -> qas.isEmpty()
        else -> groups.isEmpty()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(V2Colors.Canvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        OverlayTopBar(
            title = "HSLC Repeated & Important",
            onBack = onBack,
            onExitToTerminal = onExitToTerminal
        )
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            SearchBarDark(
                query = searchQuery,
                placeholder = "Search year (HSLC '26), question, or SQL...",
                onQueryChange = onSearchChange
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { idx, title ->
                    StudyTabChip(
                        label = title,
                        selected = selectedTab == idx,
                        onClick = { onSelectTab(idx) }
                    )
                }
            }
        }
        HorizontalDivider(color = V2Colors.TopBarBorder)

        if (isCurrentEmpty) {
            EmptySearchState()
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                when (selectedTab) {
                    0 -> items(mcqs, key = { it.id }) { item ->
                        McqRevealCard(item, item.id in expandedIds, { onToggleExpand(item.id) })
                    }
                    1 -> items(qas, key = { it.id }) { item ->
                        QaRevealCard(item, item.id in expandedIds, { onToggleExpand(item.id) }, onTryOnTerminal)
                    }
                    2 -> items(groups, key = { it.id }) { group ->
                        CodingGroupCard(group, expandedIds, onToggleExpand, onTryOnTerminal)
                    }
                }
                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun EmptySearchState() {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "No matching items found",
            color = V2Colors.TextDim,
            fontFamily = TerminalMonoFont,
            fontSize = 12.sp
        )
    }
}

// -----------------------------------------------------------------------------
// Reusable Reveal-Answer Dropdown Cards
// -----------------------------------------------------------------------------

@Composable
private fun StudyTabChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .background(
                color = if (selected) V2Colors.ExpandedBg else V2Colors.Card,
                shape = RoundedCornerShape(6.dp)
            )
            .border(
                width = 1.dp,
                color = if (selected) Color.White else V2Colors.CardBorder,
                shape = RoundedCornerShape(6.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else V2Colors.TextSecondary,
            fontFamily = TerminalMonoFont,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun RevealToggleButton(expanded: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .background(Color(0xFF1A1A1A), RoundedCornerShape(5.dp))
            .border(1.dp, V2Colors.CardBorder, RoundedCornerShape(5.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (expanded) "Hide Answer ▴" else "Reveal Answer ▾",
            color = if (expanded) V2Colors.TextSecondary else V2Colors.InfoAccent,
            fontFamily = TerminalMonoFont,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun CardMetaPills(
    label: String,
    yearsAndMarks: String?,
    hasTrap: Boolean,
    hasTypoFix: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        StatusPill(text = label, bgColor = Color(0xFF222222), textColor = Color.White)
        if (!yearsAndMarks.isNullOrBlank()) {
            StatusPill(text = yearsAndMarks, bgColor = V2Colors.YearsBg, textColor = V2Colors.YearsText)
        }
        if (hasTrap) {
            StatusPill(text = "Exam Trap", bgColor = V2Colors.TrapBg, textColor = V2Colors.TrapText)
        }
        if (hasTypoFix) {
            StatusPill(text = "Book Typo Fixed", bgColor = V2Colors.TypoFixBg, textColor = V2Colors.TypoFixText)
        }
    }
}

@Composable
private fun McqRevealCard(item: McqItem, expanded: Boolean, onToggle: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(V2Colors.Card, RoundedCornerShape(8.dp))
            .border(1.dp, V2Colors.CardBorder, RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        CardMetaPills(item.label, item.yearsAndMarks, item.examTrapNote != null, item.bookTypoFixNote != null)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.question,
            color = V2Colors.TextPrimary,
            fontFamily = TerminalMonoFont,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        item.options.forEach { opt ->
            Text(
                text = "  $opt",
                color = V2Colors.TextSecondary,
                fontFamily = TerminalMonoFont,
                fontSize = 11.5.sp,
                modifier = Modifier.padding(vertical = 1.dp)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        RevealToggleButton(expanded = expanded, onToggle = onToggle)

        if (expanded) {
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(V2Colors.ExpandedBg, RoundedCornerShape(6.dp))
                    .border(1.dp, V2Colors.ExpandedBorder, RoundedCornerShape(6.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Answer: ${item.correctAnswer}",
                    color = V2Colors.SafeText,
                    fontFamily = TerminalMonoFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = item.explanation,
                    color = V2Colors.TextPrimary,
                    fontFamily = TerminalMonoFont,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
                if (!item.examTrapNote.isNullOrBlank()) {
                    CalloutNote("[Exam Trap]", item.examTrapNote, V2Colors.TrapBg, V2Colors.TrapText)
                }
                if (!item.bookTypoFixNote.isNullOrBlank()) {
                    CalloutNote("[Book Typo Fixed]", item.bookTypoFixNote, V2Colors.TypoFixBg, V2Colors.TypoFixText)
                }
            }
        }
    }
}

@Composable
private fun FillBlankRevealCard(item: FillBlankItem, expanded: Boolean, onToggle: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(V2Colors.Card, RoundedCornerShape(8.dp))
            .border(1.dp, V2Colors.CardBorder, RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        CardMetaPills(item.label, item.yearsAndMarks, item.examTrapNote != null, item.bookTypoFixNote != null)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.question,
            color = V2Colors.TextPrimary,
            fontFamily = TerminalMonoFont,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        RevealToggleButton(expanded = expanded, onToggle = onToggle)

        if (expanded) {
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(V2Colors.ExpandedBg, RoundedCornerShape(6.dp))
                    .border(1.dp, V2Colors.ExpandedBorder, RoundedCornerShape(6.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Answer: ${item.answer}",
                    color = V2Colors.SafeText,
                    fontFamily = TerminalMonoFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = item.explanation,
                    color = V2Colors.TextPrimary,
                    fontFamily = TerminalMonoFont,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
                if (!item.examTrapNote.isNullOrBlank()) {
                    CalloutNote("[Exam Trap]", item.examTrapNote, V2Colors.TrapBg, V2Colors.TrapText)
                }
                if (!item.bookTypoFixNote.isNullOrBlank()) {
                    CalloutNote("[Book Typo Fixed]", item.bookTypoFixNote, V2Colors.TypoFixBg, V2Colors.TypoFixText)
                }
            }
        }
    }
}

@Composable
private fun QaRevealCard(
    item: QaItem,
    expanded: Boolean,
    onToggle: () -> Unit,
    onTryOnTerminal: (TryTerminalAction) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(V2Colors.Card, RoundedCornerShape(8.dp))
            .border(1.dp, V2Colors.CardBorder, RoundedCornerShape(8.dp))
            .padding(12.dp)
    ) {
        CardMetaPills(item.label, item.yearsAndMarks, item.examTrapNote != null, item.bookTypoFixNote != null)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = item.question,
            color = V2Colors.TextPrimary,
            fontFamily = TerminalMonoFont,
            fontSize = 12.sp,
            lineHeight = 16.sp
        )
        Spacer(modifier = Modifier.height(8.dp))
        RevealToggleButton(expanded = expanded, onToggle = onToggle)

        if (expanded) {
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(V2Colors.ExpandedBg, RoundedCornerShape(6.dp))
                    .border(1.dp, V2Colors.ExpandedBorder, RoundedCornerShape(6.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item.answerPoints.forEach { pt ->
                    Text(
                        text = "• $pt",
                        color = V2Colors.TextPrimary,
                        fontFamily = TerminalMonoFont,
                        fontSize = 11.sp,
                        lineHeight = 15.5.sp
                    )
                }
                if (!item.exampleSql.isNullOrBlank()) {
                    WrappedSqlCodeBox(sql = item.exampleSql, label = "Example SQL:")
                }
                if (!item.examTrapNote.isNullOrBlank()) {
                    CalloutNote("[Exam Trap]", item.examTrapNote, V2Colors.TrapBg, V2Colors.TrapText)
                }
                if (!item.bookTypoFixNote.isNullOrBlank()) {
                    CalloutNote("[Book Typo Fixed]", item.bookTypoFixNote, V2Colors.TypoFixBg, V2Colors.TypoFixText)
                }
                if (item.tryAction != null) {
                    TryOnTerminalButton(onClick = { onTryOnTerminal(item.tryAction) })
                }
            }
        }
    }
}

@Composable
private fun CodingGroupCard(
    group: CodingProblemGroup,
    expandedIds: Set<String>,
    onToggleExpand: (String) -> Unit,
    onTryOnTerminal: (TryTerminalAction) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(V2Colors.Card, RoundedCornerShape(10.dp))
            .border(1.dp, V2Colors.CardBorder, RoundedCornerShape(10.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        if (!group.yearsAndMarks.isNullOrBlank()) {
            StatusPill(text = group.yearsAndMarks, bgColor = V2Colors.YearsBg, textColor = V2Colors.YearsText)
        }
        Column {
            Text(
                text = group.title,
                color = Color.White,
                fontFamily = TerminalMonoFont,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = group.subtitle,
                color = V2Colors.TextSecondary,
                fontFamily = TerminalMonoFont,
                fontSize = 11.sp
            )
        }
        CodeBlockScrollable(code = group.tablePreview, label = "Table Reference:")

        group.subQuestions.forEach { sub ->
            CodingSubQuestionCard(
                sub = sub,
                expanded = sub.id in expandedIds,
                onToggle = { onToggleExpand(sub.id) },
                onTryOnTerminal = onTryOnTerminal
            )
        }
    }
}

@Composable
private fun CodingSubQuestionCard(
    sub: CodingSubQuestion,
    expanded: Boolean,
    onToggle: () -> Unit,
    onTryOnTerminal: (TryTerminalAction) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(V2Colors.Surface, RoundedCornerShape(7.dp))
            .border(1.dp, V2Colors.TopBarBorder, RoundedCornerShape(7.dp))
            .padding(10.dp)
    ) {
        CardMetaPills(sub.label, null, sub.examTrapNote != null, sub.bookTypoFixNote != null)
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = sub.prompt,
            color = V2Colors.TextPrimary,
            fontFamily = TerminalMonoFont,
            fontSize = 11.5.sp,
            lineHeight = 15.5.sp
        )
        Spacer(modifier = Modifier.height(7.dp))
        RevealToggleButton(expanded = expanded, onToggle = onToggle)

        if (expanded) {
            Spacer(modifier = Modifier.height(8.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(V2Colors.ExpandedBg, RoundedCornerShape(6.dp))
                    .border(1.dp, V2Colors.ExpandedBorder, RoundedCornerShape(6.dp))
                    .padding(9.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                WrappedSqlCodeBox(sql = sub.sqlSolution, label = "SQL Solution:")
                Text(
                    text = sub.explanation,
                    color = V2Colors.TextSecondary,
                    fontFamily = TerminalMonoFont,
                    fontSize = 11.sp,
                    lineHeight = 15.sp
                )
                CodeBlockScrollable(code = sub.expectedAsciiOutput, label = "Expected Output:")
                if (!sub.examTrapNote.isNullOrBlank()) {
                    CalloutNote("[Exam Trap]", sub.examTrapNote, V2Colors.TrapBg, V2Colors.TrapText)
                }
                if (!sub.bookTypoFixNote.isNullOrBlank()) {
                    CalloutNote("[Book Typo Fixed]", sub.bookTypoFixNote, V2Colors.TypoFixBg, V2Colors.TypoFixText)
                }
                TryOnTerminalButton(onClick = { onTryOnTerminal(sub.tryAction) })
            }
        }
    }
}

@Composable
private fun ImportantTopicCard(
    topic: ImportantTopicItem,
    expanded: Boolean,
    onToggle: () -> Unit,
    onTryOnTerminal: (TryTerminalAction) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (expanded) V2Colors.ExpandedBg else V2Colors.Card, RoundedCornerShape(8.dp))
            .border(1.dp, if (expanded) V2Colors.ExpandedBorder else V2Colors.CardBorder, RoundedCornerShape(8.dp))
            .clickable(onClick = onToggle)
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = topic.sectionRef,
                        color = V2Colors.TextSecondary,
                        fontFamily = TerminalMonoFont,
                        fontSize = 10.sp
                    )
                    StatusPill(text = topic.tag, bgColor = V2Colors.YearsBg, textColor = V2Colors.YearsText)
                }
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = topic.title,
                    color = Color.White,
                    fontFamily = TerminalMonoFont,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = if (expanded) "▴" else "▾",
                color = V2Colors.TextSecondary,
                fontFamily = TerminalMonoFont,
                fontSize = 14.sp
            )
        }

        if (expanded) {
            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = V2Colors.ExpandedBorder.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = topic.summary,
                color = V2Colors.TextPrimary,
                fontFamily = TerminalMonoFont,
                fontSize = 11.5.sp,
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            topic.keyPoints.forEach { pt ->
                Text(
                    text = "• $pt",
                    color = V2Colors.TextSecondary,
                    fontFamily = TerminalMonoFont,
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(vertical = 1.dp)
                )
            }
            if (!topic.syntaxBlock.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                WrappedSqlCodeBox(sql = topic.syntaxBlock, label = "Syntax:")
            }
            if (!topic.exampleSql.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                WrappedSqlCodeBox(sql = topic.exampleSql, label = "Example:")
            }
            if (!topic.examTrapNote.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                CalloutNote("[Exam Trap]", topic.examTrapNote, V2Colors.TrapBg, V2Colors.TrapText)
            }
            if (topic.tryAction != null) {
                Spacer(modifier = Modifier.height(10.dp))
                TryOnTerminalButton(onClick = { onTryOnTerminal(topic.tryAction) })
            }
        }
    }
}

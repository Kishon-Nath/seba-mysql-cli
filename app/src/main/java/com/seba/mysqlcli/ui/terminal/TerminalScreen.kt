package com.seba.mysqlcli.ui.terminal

import android.widget.Toast
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seba.mysqlcli.ui.drawer.TerminalDrawerContent
import com.seba.mysqlcli.ui.theme.LocalTerminalColors
import com.seba.mysqlcli.ui.theme.TerminalFontFamily
import kotlinx.coroutines.launch

@Composable
fun TerminalScreen(viewModel: TerminalViewModel) {
    val state by viewModel.uiState.collectAsState()
    val colors = LocalTerminalColors.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }

    // Auto-scroll smoothly whenever a new terminal entry appears
    LaunchedEffect(state.entries.size) {
        if (state.entries.isNotEmpty()) {
            listState.animateScrollToItem(state.entries.lastIndex)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.7f),
        drawerContent = {
            TerminalDrawerContent(
                state = state,
                onSelectPreset = { preset ->
                    viewModel.onLoadPreset(preset)
                    scope.launch { drawerState.close() }
                },
                onSelectDrill = { drill ->
                    viewModel.onSelectDrill(drill)
                    scope.launch { drawerState.close() }
                },
                onSetTheme = viewModel::onSetTheme,
                onSetFontSize = viewModel::onSetFontSize,
                onSetExamHints = viewModel::onSetExamHints,
                onResetAll = {
                    viewModel.onResetAllDatabases()
                    scope.launch { drawerState.close() }
                }
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            // Ultra-minimal dark header strip (40.dp)
            TerminalHeaderBar(
                activeDb = state.activeDatabase,
                inTransaction = state.inTransaction,
                onDecreaseFont = { viewModel.onStepFontSize(-1f) },
                onIncreaseFont = { viewModel.onStepFontSize(+1f) },
                onClear = { viewModel.onClearScreen() },
                onOpenDrawer = { scope.launch { drawerState.open() } }
            )

            // Optional collapsible 1-line SEBA Exam Drill banner
            state.activeDrill?.let { drill ->
                ExamDrillBanner(
                    source = drill.source,
                    prompt = drill.prompt,
                    solutionSql = drill.solutionSql,
                    showSolution = state.showDrillSolution,
                    onToggleSolution = viewModel::onToggleDrillSolution,
                    onInsertSolution = {
                        viewModel.onInsertDrillSolution()
                        focusRequester.requestFocus()
                    },
                    onDismiss = viewModel::onDismissDrill
                )
            }

            // Vertically scrolling terminal output history (NEVER wrap LazyColumn in horizontalScroll)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = null,
                        indication = null
                    ) { focusRequester.requestFocus() }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                items(items = state.entries, key = { it.id }) { entry ->
                    AsciiOutputBlock(
                        entry = entry,
                        fontSizeSp = state.fontSizeSp,
                        showHints = state.examHintsEnabled
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = colors.divider)

            // Interactive Prompt Row pinned right above the SQL Accessory Bar
            PromptInputRow(
                prompt = state.currentPrompt,
                value = state.inputValue,
                fontSizeSp = state.fontSizeSp,
                focusRequester = focusRequester,
                onValueChange = viewModel::onInputChange,
                onSubmit = {
                    viewModel.onSubmit()
                    focusRequester.requestFocus()
                }
            )

            // Mobile SQL Accessory Bar docked directly above the IME keyboard
            SqlAccessoryBar(
                onHistoryUp = {
                    viewModel.onHistoryUp()
                    focusRequester.requestFocus()
                },
                onHistoryDown = {
                    viewModel.onHistoryDown()
                    focusRequester.requestFocus()
                },
                onInsertSymbol = { sym ->
                    viewModel.onInsertSymbol(sym)
                    focusRequester.requestFocus()
                },
                onRun = {
                    viewModel.onRunButton()
                    focusRequester.requestFocus()
                }
            )
        }
    }
}

@Composable
private fun TerminalHeaderBar(
    activeDb: String?,
    inTransaction: Boolean,
    onDecreaseFont: () -> Unit,
    onIncreaseFont: () -> Unit,
    onClear: () -> Unit,
    onOpenDrawer: () -> Unit
) {
    val colors = LocalTerminalColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .background(colors.headerBg)
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "MySQL 5.6 CLI",
            color = colors.foreground,
            fontFamily = TerminalFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "[${activeDb ?: "none"}]",
            color = if (activeDb != null) colors.promptColor else colors.dimText,
            fontFamily = TerminalFontFamily,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        if (inTransaction) {
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "TX",
                color = colors.errorText,
                fontFamily = TerminalFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .border(1.dp, colors.errorText, RoundedCornerShape(3.dp))
                    .padding(horizontal = 3.dp, vertical = 1.dp)
            )
        }
        Spacer(modifier = Modifier.weight(1f))

        // Tiny Font A- / A+ toggle
        Box(
            modifier = Modifier
                .clickable(onClick = onDecreaseFont)
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Text(
                text = "A-",
                color = colors.foreground,
                fontFamily = TerminalFontFamily,
                fontSize = 12.sp
            )
        }
        Box(
            modifier = Modifier
                .clickable(onClick = onIncreaseFont)
                .padding(horizontal = 6.dp, vertical = 4.dp)
        ) {
            Text(
                text = "A+",
                color = colors.foreground,
                fontFamily = TerminalFontFamily,
                fontSize = 12.sp
            )
        }
        Spacer(modifier = Modifier.width(2.dp))
        Icon(
            imageVector = Icons.Default.Delete,
            contentDescription = "Clear terminal",
            tint = colors.dimText,
            modifier = Modifier
                .size(28.dp)
                .clickable(onClick = onClear)
                .padding(5.dp)
        )
        Icon(
            imageVector = Icons.Default.Menu,
            contentDescription = "Open menu",
            tint = colors.foreground,
            modifier = Modifier
                .size(30.dp)
                .clickable(onClick = onOpenDrawer)
                .padding(4.dp)
        )
    }
    HorizontalDivider(thickness = 1.dp, color = colors.divider)
}

@Composable
private fun ExamDrillBanner(
    source: String,
    prompt: String,
    solutionSql: String,
    showSolution: Boolean,
    onToggleSolution: () -> Unit,
    onInsertSolution: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalTerminalColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.keyBg)
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "[$source] $prompt",
                color = colors.foreground,
                fontFamily = TerminalFontFamily,
                fontSize = 11.sp,
                lineHeight = 14.sp,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = if (showSolution) "Hide" else "Sol",
                color = colors.accent,
                fontFamily = TerminalFontFamily,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .border(1.dp, colors.keyBorder, RoundedCornerShape(3.dp))
                    .clickable(onClick = onToggleSolution)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Dismiss drill",
                tint = colors.dimText,
                modifier = Modifier
                    .size(20.dp)
                    .clickable(onClick = onDismiss)
            )
        }
        if (showSolution) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = solutionSql,
                    color = colors.promptColor,
                    fontFamily = TerminalFontFamily,
                    fontSize = 11.sp,
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Paste",
                    color = colors.foreground,
                    fontFamily = TerminalFontFamily,
                    fontSize = 10.sp,
                    modifier = Modifier
                        .border(1.dp, colors.keyBorder, RoundedCornerShape(3.dp))
                        .clickable(onClick = onInsertSolution)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
    HorizontalDivider(thickness = 1.dp, color = colors.divider)
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AsciiOutputBlock(
    entry: TerminalEntry,
    fontSizeSp: Float,
    showHints: Boolean
) {
    val colors = LocalTerminalColors.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val copyAction = {
        val textToCopy = if (entry.prompt != null) "${entry.prompt}${entry.text}" else entry.text
        clipboard.setText(AnnotatedString(textToCopy))
        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
    }

    val textColor = when (entry.kind) {
        EntryKind.BANNER -> colors.dimText
        EntryKind.COMMAND -> colors.promptColor
        EntryKind.TABLE -> colors.foreground
        EntryKind.OUTPUT -> colors.foreground
        EntryKind.ERROR -> colors.errorText
        EntryKind.INFO -> colors.dimText
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {},
                onLongClick = copyAction
            )
            .padding(vertical = if (entry.kind == EntryKind.COMMAND) 2.dp else 1.dp)
    ) {
        when (entry.kind) {
            EntryKind.TABLE -> {
                // ONLY ASCII table blocks get horizontalScroll with softWrap = false!
                Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    Text(
                        text = entry.text,
                        color = textColor,
                        fontFamily = TerminalFontFamily,
                        fontSize = fontSizeSp.sp,
                        lineHeight = (fontSizeSp * 1.25f).sp,
                        softWrap = false
                    )
                }
            }
            EntryKind.COMMAND -> {
                Text(
                    text = "${entry.prompt ?: "mysql> "}${entry.text}",
                    color = textColor,
                    fontFamily = TerminalFontFamily,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.3f).sp,
                    softWrap = true
                )
            }
            EntryKind.ERROR -> {
                Text(
                    text = entry.text,
                    color = textColor,
                    fontFamily = TerminalFontFamily,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.3f).sp,
                    softWrap = true
                )
                if (showHints && !entry.hint.isNullOrBlank()) {
                    Text(
                        text = "[Hint] ${entry.hint}",
                        color = colors.hintText,
                        fontFamily = TerminalFontFamily,
                        fontSize = (fontSizeSp - 1f).coerceAtLeast(10f).sp,
                        lineHeight = (fontSizeSp * 1.25f).sp,
                        modifier = Modifier.padding(top = 1.dp, bottom = 3.dp)
                    )
                }
            }
            else -> {
                Text(
                    text = entry.text,
                    color = textColor,
                    fontFamily = TerminalFontFamily,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.3f).sp,
                    softWrap = true
                )
            }
        }
    }
}

@Composable
private fun PromptInputRow(
    prompt: String,
    value: androidx.compose.ui.text.input.TextFieldValue,
    fontSizeSp: Float,
    focusRequester: FocusRequester,
    onValueChange: (androidx.compose.ui.text.input.TextFieldValue) -> Unit,
    onSubmit: () -> Unit
) {
    val colors = LocalTerminalColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = prompt,
            color = colors.promptColor,
            fontFamily = TerminalFontFamily,
            fontSize = fontSizeSp.sp,
            fontWeight = FontWeight.Bold
        )
        Box(modifier = Modifier.weight(1f)) {
            if (value.text.isEmpty()) {
                Text(
                    text = "_",
                    color = colors.dimText,
                    fontFamily = TerminalFontFamily,
                    fontSize = fontSizeSp.sp
                )
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                textStyle = TextStyle(
                    color = colors.foreground,
                    fontFamily = TerminalFontFamily,
                    fontSize = fontSizeSp.sp,
                    lineHeight = (fontSizeSp * 1.3f).sp
                ),
                cursorBrush = SolidColor(colors.promptColor),
                keyboardOptions = KeyboardOptions(
                    autoCorrectEnabled = false,
                    capitalization = KeyboardCapitalization.None,
                    keyboardType = KeyboardType.Ascii,
                    imeAction = ImeAction.Send
                ),
                keyboardActions = KeyboardActions(
                    onSend = { onSubmit() }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester)
            )
        }
    }
}

@Composable
fun SqlAccessoryBar(
    onHistoryUp: () -> Unit,
    onHistoryDown: () -> Unit,
    onInsertSymbol: (String) -> Unit,
    onRun: () -> Unit
) {
    val colors = LocalTerminalColors.current
    val symbols = listOf(";", "'", "*", "(", ")", ",", "=", "_", "%", "!=", "<=", ">=", "\\c")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.headerBg)
            .border(width = 0.5.dp, color = colors.divider)
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AccessoryKey(label = "↑", onClick = onHistoryUp)
        AccessoryKey(label = "↓", onClick = onHistoryDown)
        symbols.forEach { sym ->
            AccessoryKey(label = sym, onClick = { onInsertSymbol(sym) })
        }
        AccessoryKey(label = "RUN", isAccent = true, onClick = onRun)
    }
}

@Composable
private fun AccessoryKey(
    label: String,
    isAccent: Boolean = false,
    onClick: () -> Unit
) {
    val colors = LocalTerminalColors.current
    Box(
        modifier = Modifier
            .background(
                color = if (isAccent) colors.foreground else colors.keyBg,
                shape = RoundedCornerShape(4.dp)
            )
            .border(
                width = 1.dp,
                color = if (isAccent) colors.foreground else colors.keyBorder,
                shape = RoundedCornerShape(4.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (isAccent) colors.background else colors.foreground,
            fontFamily = TerminalFontFamily,
            fontSize = 12.sp,
            fontWeight = if (isAccent) FontWeight.Bold else FontWeight.Medium
        )
    }
}

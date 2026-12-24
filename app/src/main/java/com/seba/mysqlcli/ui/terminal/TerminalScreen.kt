package com.seba.mysqlcli.ui.terminal

import android.content.res.Configuration
import android.view.inputmethod.EditorInfo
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
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seba.mysqlcli.engine.coach.CoachSeverity
import com.seba.mysqlcli.engine.coach.CoachTip
import com.seba.mysqlcli.engine.executor.DbSchemaSnapshot
import com.seba.mysqlcli.ui.components.StatusPill
import com.seba.mysqlcli.ui.components.V2Colors
import com.seba.mysqlcli.ui.drawer.TerminalDrawerContent
import com.seba.mysqlcli.ui.theme.LocalTerminalColors
import com.seba.mysqlcli.ui.theme.TerminalFontFamily
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun TerminalScreen(viewModel: TerminalViewModel) {
    val state by viewModel.uiState.collectAsState()
    val colors = LocalTerminalColors.current
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val focusRequester = remember { FocusRequester() }

    val isLandscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isImeVisible = WindowInsets.isImeVisible
    val headerHeight: Dp = if (isLandscape && isImeVisible) 32.dp else 40.dp
    val accessoryHeight: Dp = if (isLandscape && isImeVisible) 34.dp else 40.dp

    // Auto-scroll smoothly whenever a new terminal entry appears
    LaunchedEffect(state.entries.size) {
        if (state.entries.isNotEmpty()) {
            listState.animateScrollToItem(state.entries.lastIndex)
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        scrimColor = Color.Black.copy(alpha = 0.7f),
        drawerContent = {
            TerminalDrawerContent(
                state = state,
                onOpenStudyMenu = {
                    scope.launch { drawerState.close() }
                    viewModel.navigateTo(AppScreen.StudyMenuHome)
                },
                onOpenHelpGuide = {
                    scope.launch { drawerState.close() }
                    viewModel.navigateTo(AppScreen.HelpGuide)
                },
                onSelectPreset = { preset ->
                    viewModel.onLoadPreset(preset)
                    scope.launch { drawerState.close() }
                },
                onSetTheme = viewModel::setTheme,
                onSetFontSize = viewModel::setFontSize,
                onSetCoachMode = viewModel::setCoachMode,
                onRequestResetAll = {
                    scope.launch { drawerState.close() }
                    viewModel.openResetDialog()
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
            TerminalHeaderBar(
                height = headerHeight,
                activeDb = state.activeDatabase,
                inTransaction = state.inTransaction,
                onTapDbBadge = { viewModel.openSchemaSheet() },
                onDecreaseFont = { viewModel.stepFontSize(-1f) },
                onIncreaseFont = { viewModel.stepFontSize(+1f) },
                onClear = { viewModel.onClearScreen() },
                onOpenDrawer = { scope.launch { drawerState.open() } }
            )

            // Vertically scrolling terminal history (ONLY ASCII table blocks scroll horizontally)
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clickable(interactionSource = null, indication = null) {
                        focusRequester.requestFocus()
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                items(items = state.entries, key = { it.id }) { entry ->
                    AsciiOutputBlock(
                        entry = entry,
                        fontSizeSp = state.fontSizeSp,
                        coachModeEnabled = state.coachModeEnabled
                    )
                }
            }

            // Live Multi-Line Status Strip (shown while pendingBuffer is non-empty)
            if (state.pendingBuffer.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(V2Colors.AmberBg)
                        .border(width = 0.5.dp, color = V2Colors.AmberAccent.copy(alpha = 0.45f))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Waiting for ';' to run  •  Tap RUN or ';' + Enter  •  Tap \\c to cancel",
                        color = V2Colors.AmberText,
                        fontFamily = TerminalFontFamily,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = colors.divider)

            // Interactive Prompt Row with IME_FLAG_NO_EXTRACT_UI
            PromptInputRow(
                prompt = state.currentPrompt,
                value = state.inputFieldValue,
                fontSizeSp = state.fontSizeSp,
                focusRequester = focusRequester,
                onValueChange = viewModel::onInputChange,
                onSubmit = {
                    viewModel.onSubmitLine(forceRunWithSemicolon = false)
                    focusRequester.requestFocus()
                }
            )

            // Two-Zone Mobile SQL Accessory Bar (Left scrollable, Right FIXED \c and RUN)
            SqlAccessoryBar(
                height = accessoryHeight,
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
                onCancel = {
                    viewModel.onCancelBuffer()
                    focusRequester.requestFocus()
                },
                onRun = {
                    viewModel.onSubmitLine(forceRunWithSemicolon = true)
                    focusRequester.requestFocus()
                }
            )
        }
    }

    // Live Schema Quick-Peek ModalBottomSheet
    if (state.showSchemaSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewModel.closeSchemaSheet() },
            sheetState = sheetState,
            containerColor = Color(0xFF0D0D0D),
            contentColor = V2Colors.TextPrimary
        ) {
            SchemaQuickPeekContent(
                snapshot = state.schemaSnapshot,
                onUseDb = { viewModel.quickUseDatabase(it) },
                onDescribeTable = { viewModel.quickDescribeTable(it) },
                onOpenPresets = {
                    viewModel.closeSchemaSheet()
                    viewModel.navigateTo(AppScreen.StudyMenuHome)
                },
                onClose = { viewModel.closeSchemaSheet() }
            )
        }
    }

    // Global Reset All Databases Confirmation Dialog (shared by /reset & Drawer)
    if (state.showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissResetDialog() },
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
                TextButton(onClick = { viewModel.confirmResetAllDatabases() }) {
                    Text("Reset", color = Color(0xFFFF6B6B), fontFamily = TerminalFontFamily)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissResetDialog() }) {
                    Text("Cancel", color = colors.foreground, fontFamily = TerminalFontFamily)
                }
            }
        )
    }
}

@Composable
private fun TerminalHeaderBar(
    height: Dp,
    activeDb: String?,
    inTransaction: Boolean,
    onTapDbBadge: () -> Unit,
    onDecreaseFont: () -> Unit,
    onIncreaseFont: () -> Unit,
    onClear: () -> Unit,
    onOpenDrawer: () -> Unit
) {
    val colors = LocalTerminalColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(colors.headerBg)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "MySQL 5.6",
            color = colors.foreground,
            fontFamily = TerminalFontFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(6.dp))
        // Tappable [DB_NAME] ▾ pill opening Schema Quick-Peek sheet
        Row(
            modifier = Modifier
                .background(Color(0xFF181818), RoundedCornerShape(4.dp))
                .border(1.dp, Color(0xFF333333), RoundedCornerShape(4.dp))
                .clickable(onClick = onTapDbBadge)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "[${activeDb ?: "none"}] ▾",
                color = if (activeDb != null) colors.promptColor else colors.dimText,
                fontFamily = TerminalFontFamily,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (inTransaction) {
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "TX",
                color = colors.errorText,
                fontFamily = TerminalFontFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .border(1.dp, colors.errorText, RoundedCornerShape(3.dp))
                    .padding(horizontal = 3.dp, vertical = 1.dp)
            )
        }
        Spacer(modifier = Modifier.weight(1f))

        Box(
            modifier = Modifier
                .clickable(onClick = onDecreaseFont)
                .padding(horizontal = 6.dp, vertical = 3.dp)
        ) {
            Text("A-", color = colors.foreground, fontFamily = TerminalFontFamily, fontSize = 11.5.sp)
        }
        Box(
            modifier = Modifier
                .clickable(onClick = onIncreaseFont)
                .padding(horizontal = 6.dp, vertical = 3.dp)
        ) {
            Text("A+", color = colors.foreground, fontFamily = TerminalFontFamily, fontSize = 11.5.sp)
        }
        Spacer(modifier = Modifier.width(2.dp))
        Icon(
            imageVector = Icons.Default.Delete,
            contentDescription = "Clear terminal",
            tint = colors.dimText,
            modifier = Modifier
                .size(26.dp)
                .clickable(onClick = onClear)
                .padding(4.dp)
        )
        Icon(
            imageVector = Icons.Default.Menu,
            contentDescription = "Open menu",
            tint = colors.foreground,
            modifier = Modifier
                .size(28.dp)
                .clickable(onClick = onOpenDrawer)
                .padding(4.dp)
        )
    }
    HorizontalDivider(thickness = 1.dp, color = colors.divider)
}

@Composable
private fun SchemaQuickPeekContent(
    snapshot: DbSchemaSnapshot,
    onUseDb: (String) -> Unit,
    onDescribeTable: (String) -> Unit,
    onOpenPresets: () -> Unit,
    onClose: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = if (snapshot.activeDatabase != null) {
                "Schema: ${snapshot.activeDatabase}"
            } else {
                "No Active Database"
            },
            color = Color.White,
            fontFamily = TerminalFontFamily,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )

        if (snapshot.activeDatabase == null) {
            if (snapshot.userDatabases.isEmpty()) {
                Text(
                    text = "No user databases created yet. Load a SEBA preset using '/load school' or open Study Hub.",
                    color = V2Colors.TextSecondary,
                    fontFamily = TerminalFontFamily,
                    fontSize = 11.5.sp
                )
            } else {
                Text(
                    text = "Tap a database to run USE <db>;",
                    color = V2Colors.TextSecondary,
                    fontFamily = TerminalFontFamily,
                    fontSize = 11.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    snapshot.userDatabases.forEach { db ->
                        Box(
                            modifier = Modifier
                                .background(V2Colors.Card, RoundedCornerShape(6.dp))
                                .border(1.dp, V2Colors.CardBorder, RoundedCornerShape(6.dp))
                                .clickable { onUseDb(db) }
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = "USE $db;",
                                color = V2Colors.SafeText,
                                fontFamily = TerminalFontFamily,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .background(V2Colors.YearsBg, RoundedCornerShape(6.dp))
                        .border(1.dp, V2Colors.ExpandedBorder, RoundedCornerShape(6.dp))
                        .clickable(onClick = onOpenPresets)
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = "Open Study Hub (/menu)",
                        color = V2Colors.YearsText,
                        fontFamily = TerminalFontFamily,
                        fontSize = 11.sp
                    )
                }
            }
        } else {
            if (snapshot.tables.isEmpty()) {
                Text(
                    text = "This database has 0 tables yet. Run CREATE TABLE or '/load <preset>'.",
                    color = V2Colors.TextSecondary,
                    fontFamily = TerminalFontFamily,
                    fontSize = 11.5.sp
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxWidth().height(260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(snapshot.tables, key = { it.tableName }) { tbl ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(V2Colors.Card, RoundedCornerShape(8.dp))
                                .border(1.dp, V2Colors.CardBorder, RoundedCornerShape(8.dp))
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tbl.tableName,
                                    color = Color.White,
                                    fontFamily = TerminalFontFamily,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Box(
                                    modifier = Modifier
                                        .background(V2Colors.SafeBg, RoundedCornerShape(4.dp))
                                        .border(1.dp, V2Colors.SafeBorder, RoundedCornerShape(4.dp))
                                        .clickable { onDescribeTable(tbl.tableName) }
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "DESCRIBE",
                                        color = V2Colors.SafeText,
                                        fontFamily = TerminalFontFamily,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            tbl.columns.forEach { col ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Text(
                                        text = "• ${col.colName} (${col.typeSpec.displayType})",
                                        color = V2Colors.TextPrimary,
                                        fontFamily = TerminalFontFamily,
                                        fontSize = 11.sp
                                    )
                                    if (col.isPrimaryKey) {
                                        StatusPill("PRI", V2Colors.AmberBg, V2Colors.AmberText, V2Colors.AmberAccent.copy(alpha = 0.6f))
                                    }
                                    if (!col.isNullable && !col.isPrimaryKey) {
                                        StatusPill("NN", Color(0xFF0A2430), V2Colors.InfoAccent)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.End)
                .clickable(onClick = onClose)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text("Close", color = V2Colors.TextSecondary, fontFamily = TerminalFontFamily, fontSize = 11.5.sp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AsciiOutputBlock(
    entry: TerminalEntry,
    fontSizeSp: Float,
    coachModeEnabled: Boolean
) {
    val colors = LocalTerminalColors.current
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    val copyAction = {
        val textToCopy = when {
            entry.coachTip != null -> "[Coach • ${entry.coachTip.category}] ${entry.coachTip.why} ${entry.coachTip.fix}"
            entry.prompt != null -> "${entry.prompt}${entry.text}"
            else -> entry.text
        }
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
        EntryKind.COACH_TIP -> V2Colors.AmberText
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = {}, onLongClick = copyAction)
            .padding(vertical = if (entry.kind == EntryKind.COMMAND) 2.dp else 1.dp)
    ) {
        when (entry.kind) {
            EntryKind.TABLE -> {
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
            EntryKind.COACH_TIP -> {
                entry.coachTip?.let { tip ->
                    CoachTipCard(tip = tip, fontSizeSp = fontSizeSp)
                }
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
                if (!coachModeEnabled && !entry.hint.isNullOrBlank()) {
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
private fun CoachTipCard(tip: CoachTip, fontSizeSp: Float) {
    val accent = when (tip.severity) {
        CoachSeverity.ERROR_FIX, CoachSeverity.WARNING -> V2Colors.AmberAccent
        CoachSeverity.EXAM_TRAP -> V2Colors.TrapText
        CoachSeverity.INFO -> V2Colors.InfoAccent
    }
    val tipSize = (fontSizeSp - 1f).coerceAtLeast(10f).sp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .height(IntrinsicSize.Min)
            .background(V2Colors.AmberBg, RoundedCornerShape(4.dp))
            .border(0.5.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
    ) {
        // 3.dp left accent bar
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .background(accent)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "[Coach • ${tip.category}]",
                color = accent,
                fontFamily = TerminalFontFamily,
                fontSize = tipSize,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Why: ${tip.why}",
                color = V2Colors.TextPrimary,
                fontFamily = TerminalFontFamily,
                fontSize = tipSize,
                lineHeight = (tipSize.value * 1.3f).sp
            )
            Text(
                text = "Fix: ${tip.fix}",
                color = V2Colors.TextPrimary,
                fontFamily = TerminalFontFamily,
                fontSize = tipSize,
                lineHeight = (tipSize.value * 1.3f).sp
            )
            if (!tip.example.isNullOrBlank()) {
                Text(
                    text = "Example: ${tip.example}",
                    color = V2Colors.SafeText,
                    fontFamily = TerminalFontFamily,
                    fontSize = tipSize,
                    lineHeight = (tipSize.value * 1.3f).sp
                )
            }
        }
    }
}

@OptIn(ExperimentalComposeUiApi::class)
@Composable
private fun PromptInputRow(
    prompt: String,
    value: TextFieldValue,
    fontSizeSp: Float,
    focusRequester: FocusRequester,
    onValueChange: (TextFieldValue) -> Unit,
    onSubmit: () -> Unit
) {
    val colors = LocalTerminalColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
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
            // Compose UI >= 1.7.0 (compose-bom:2024.12.01 -> ui 1.7.6):
            // InterceptPlatformTextInput forces IME_FLAG_NO_EXTRACT_UI so landscape
            // soft keyboards NEVER take over the screen with a white fullscreen editor.
            InterceptPlatformTextInput(
                interceptor = { request, nextHandler ->
                    val modifiedRequest = PlatformTextInputMethodRequest { outAttributes ->
                        val ic = request.createInputConnection(outAttributes)
                        outAttributes.imeOptions = outAttributes.imeOptions or EditorInfo.IME_FLAG_NO_EXTRACT_UI
                        ic
                    }
                    nextHandler.startInputMethod(modifiedRequest)
                }
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = colors.foreground,
                        fontFamily = TerminalFontFamily,
                        fontSize = fontSizeSp.sp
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
}

@Composable
fun SqlAccessoryBar(
    height: Dp = 40.dp,
    onHistoryUp: () -> Unit,
    onHistoryDown: () -> Unit,
    onInsertSymbol: (String) -> Unit,
    onCancel: () -> Unit,
    onRun: () -> Unit
) {
    val colors = LocalTerminalColors.current
    val symbols = listOf(";", "'", "*", "(", ")", ",", "=", "_", "%", "!=", "<=", ">=", "/")

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .background(colors.headerBg)
            .border(width = 0.5.dp, color = colors.divider)
            .padding(horizontal = 4.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left zone: horizontally scrollable symbols & history arrows
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState())
                .padding(end = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AccessoryKey(label = "↑", onClick = onHistoryUp)
            AccessoryKey(label = "↓", onClick = onHistoryDown)
            symbols.forEach { sym ->
                AccessoryKey(label = sym, onClick = { onInsertSymbol(sym) })
            }
        }

        // Vertical divider separating pinned controls
        Box(
            modifier = Modifier
                .width(1.dp)
                .fillMaxHeight()
                .padding(vertical = 3.dp)
                .background(Color(0xFF333333))
        )

        Spacer(modifier = Modifier.width(5.dp))

        // Right zone: FIXED / PINNED \c (amber) and RUN (green pill) — NEVER scroll off-screen
        Row(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .background(Color(0xFF1A1408), RoundedCornerShape(4.dp))
                    .border(1.dp, Color(0xFF5A4312), RoundedCornerShape(4.dp))
                    .clickable(onClick = onCancel)
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "\\c",
                    color = V2Colors.AmberText,
                    fontFamily = TerminalFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Box(
                modifier = Modifier
                    .background(V2Colors.SafeBg, RoundedCornerShape(4.dp))
                    .border(1.dp, V2Colors.SafeBorder, RoundedCornerShape(4.dp))
                    .clickable(onClick = onRun)
                    .padding(horizontal = 11.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "RUN",
                    color = V2Colors.SafeText,
                    fontFamily = TerminalFontFamily,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun AccessoryKey(
    label: String,
    onClick: () -> Unit
) {
    val colors = LocalTerminalColors.current
    Box(
        modifier = Modifier
            .background(color = colors.keyBg, shape = RoundedCornerShape(4.dp))
            .border(width = 1.dp, color = colors.keyBorder, shape = RoundedCornerShape(4.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 9.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = colors.foreground,
            fontFamily = TerminalFontFamily,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

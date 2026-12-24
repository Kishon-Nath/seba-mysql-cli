package com.seba.mysqlcli.ui.terminal

import android.content.res.Configuration
import android.text.InputType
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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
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
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.text.AnnotatedString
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
import com.seba.mysqlcli.ui.components.V2Colors
import com.seba.mysqlcli.ui.drawer.TerminalDrawerContent
import com.seba.mysqlcli.ui.theme.LocalTerminalColors
import com.seba.mysqlcli.ui.theme.TERMINAL_FONT_FEATURES
import com.seba.mysqlcli.ui.theme.TerminalMonoFont
import com.seba.mysqlcli.ui.theme.terminalTextStyle
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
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
                onOpenDbExplorer = {
                    scope.launch { drawerState.close() }
                    viewModel.openDbExplorer()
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
                onOpenDbExplorer = { viewModel.openDbExplorer() },
                onDecreaseFont = { viewModel.stepFontSize(-1f) },
                onIncreaseFont = { viewModel.stepFontSize(+1f) },
                onClear = { viewModel.onClearScreen() },
                onOpenDrawer = { scope.launch { drawerState.open() } }
            )

            // Vertically scrolling terminal history (ONLY ASCII table grids scroll horizontally)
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

            // Inline Session-Ended Bar after exit; / quit; / \q
            if (state.isSessionEnded) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(V2Colors.Card)
                        .border(width = 1.dp, color = Color(0xFF333333))
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MySQL session ended (Bye).",
                        style = terminalTextStyle(V2Colors.TextSecondary, 11f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .background(V2Colors.SafeBg, RoundedCornerShape(5.dp))
                            .border(1.dp, V2Colors.SafeBorder, RoundedCornerShape(5.dp))
                            .clickable {
                                viewModel.startNewSession()
                                focusRequester.requestFocus()
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Start New Session",
                            style = terminalTextStyle(V2Colors.SafeText, 11f, FontWeight.Bold)
                        )
                    }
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
                        style = terminalTextStyle(V2Colors.AmberText, 10f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(thickness = 1.dp, color = colors.divider)

            // Interactive Auto-Wrapping Multi-Line Prompt Row with IME_ACTION_SEND + IME_FLAG_NO_EXTRACT_UI
            PromptInputRow(
                prompt = state.currentPrompt,
                value = state.inputFieldValue,
                fontSizeSp = state.fontSizeSp,
                isLandscapeWithIme = isLandscape && isImeVisible,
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

    // Global Reset All Databases Confirmation Dialog (shared by /reset & Drawer)
    if (state.showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissResetDialog() },
            containerColor = V2Colors.Card,
            title = {
                Text(
                    "Reset All Databases?",
                    style = terminalTextStyle(colors.foreground, 15f, FontWeight.Bold)
                )
            },
            text = {
                Text(
                    "This permanently deletes all user-created databases and tables on this device.",
                    style = terminalTextStyle(colors.dimText, 12f)
                )
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmResetAllDatabases() }) {
                    Text(
                        "Reset",
                        style = terminalTextStyle(Color(0xFFFF6B6B), 12f, FontWeight.Bold)
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissResetDialog() }) {
                    Text(
                        "Cancel",
                        style = terminalTextStyle(colors.foreground, 12f)
                    )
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
    onOpenDbExplorer: () -> Unit,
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
            style = terminalTextStyle(colors.foreground, 11.5f, FontWeight.Bold)
        )
        Spacer(modifier = Modifier.width(6.dp))
        // Tappable [DB_NAME] ▾ pill opening full-screen 2-tab DB Explorer (/dbs)
        Row(
            modifier = Modifier
                .background(Color(0xFF181818), RoundedCornerShape(4.dp))
                .border(1.dp, Color(0xFF333333), RoundedCornerShape(4.dp))
                .clickable(onClick = onOpenDbExplorer)
                .padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "[${activeDb ?: "none"}] ▾",
                style = terminalTextStyle(
                    color = if (activeDb != null) colors.promptColor else colors.dimText,
                    fontSizeSp = 10.5f
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (inTransaction) {
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "TX",
                style = terminalTextStyle(colors.errorText, 9.5f, FontWeight.Bold),
                modifier = Modifier
                    .border(1.dp, colors.errorText, RoundedCornerShape(3.dp))
                    .padding(horizontal = 3.dp, vertical = 1.dp)
            )
        }
        Spacer(modifier = Modifier.weight(1f))

        // Compact [DB] button right next to A- / A+
        Box(
            modifier = Modifier
                .background(Color(0xFF161E29), RoundedCornerShape(4.dp))
                .border(1.dp, V2Colors.ExpandedBorder, RoundedCornerShape(4.dp))
                .clickable(onClick = onOpenDbExplorer)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Text(
                text = "DB",
                style = terminalTextStyle(V2Colors.YearsText, 10.5f, FontWeight.Bold)
            )
        }
        Spacer(modifier = Modifier.width(4.dp))

        Box(
            modifier = Modifier
                .clickable(onClick = onDecreaseFont)
                .padding(horizontal = 5.dp, vertical = 3.dp)
        ) {
            Text(
                "A-",
                style = terminalTextStyle(colors.foreground, 11.5f)
            )
        }
        Box(
            modifier = Modifier
                .clickable(onClick = onIncreaseFont)
                .padding(horizontal = 5.dp, vertical = 3.dp)
        ) {
            Text(
                "A+",
                style = terminalTextStyle(colors.foreground, 11.5f)
            )
        }
        Spacer(modifier = Modifier.width(1.dp))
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
            entry.tableFooter != null -> "${entry.text}\n${entry.tableFooter}"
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
                // ONLY the ASCII box scrolls horizontally — summary footer is anchored outside!
                Box(modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    Text(
                        text = entry.text,
                        style = terminalTextStyle(
                            color = textColor,
                            fontSizeSp = fontSizeSp,
                            lineHeightMultiplier = 1.32f
                        ),
                        softWrap = false
                    )
                }
                if (!entry.tableFooter.isNullOrBlank()) {
                    Text(
                        text = entry.tableFooter,
                        style = terminalTextStyle(
                            color = textColor,
                            fontSizeSp = fontSizeSp,
                            lineHeightMultiplier = 1.32f
                        ),
                        softWrap = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 1.dp, bottom = 3.dp)
                    )
                }
            }
            EntryKind.COMMAND -> {
                Text(
                    text = "${entry.prompt ?: "mysql> "}${entry.text}",
                    style = terminalTextStyle(
                        color = textColor,
                        fontSizeSp = fontSizeSp,
                        lineHeightMultiplier = 1.32f
                    ),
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
                    style = terminalTextStyle(
                        color = textColor,
                        fontSizeSp = fontSizeSp,
                        lineHeightMultiplier = 1.32f
                    ),
                    softWrap = true
                )
                if (!coachModeEnabled && !entry.hint.isNullOrBlank()) {
                    Text(
                        text = "[Hint] ${entry.hint}",
                        style = terminalTextStyle(
                            color = colors.hintText,
                            fontSizeSp = (fontSizeSp - 1f).coerceAtLeast(10f),
                            lineHeightMultiplier = 1.32f
                        ),
                        modifier = Modifier.padding(top = 1.dp, bottom = 3.dp)
                    )
                }
            }
            else -> {
                Text(
                    text = entry.text,
                    style = terminalTextStyle(
                        color = textColor,
                        fontSizeSp = fontSizeSp,
                        lineHeightMultiplier = 1.32f
                    ),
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
    val tipSizeSp = (fontSizeSp - 1f).coerceAtLeast(10f)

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
                style = terminalTextStyle(accent, tipSizeSp, FontWeight.Bold)
            )
            Text(
                text = "Why: ${tip.why}",
                style = terminalTextStyle(V2Colors.TextPrimary, tipSizeSp)
            )
            Text(
                text = "Fix: ${tip.fix}",
                style = terminalTextStyle(V2Colors.TextPrimary, tipSizeSp)
            )
            if (!tip.example.isNullOrBlank()) {
                Text(
                    text = "Example: ${tip.example}",
                    style = terminalTextStyle(V2Colors.SafeText, tipSizeSp)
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
    isLandscapeWithIme: Boolean,
    focusRequester: FocusRequester,
    onValueChange: (TextFieldValue) -> Unit,
    onSubmit: () -> Unit
) {
    val colors = LocalTerminalColors.current
    val inputScrollState = rememberScrollState()
    val maxVisibleInputLines = if (isLandscapeWithIme) 2 else 6
    val minInputHeight = (fontSizeSp * 1.32f + 4f).dp
    val maxInputHeight = (fontSizeSp * 1.32f * maxVisibleInputLines + 10f).dp

    // Reset scroll back to top when command clears after submit
    LaunchedEffect(value.text.isEmpty()) {
        if (value.text.isEmpty()) {
            inputScrollState.scrollTo(0)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = prompt,
            style = terminalTextStyle(colors.promptColor, fontSizeSp, FontWeight.Bold)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = minInputHeight, max = maxInputHeight)
                .verticalScroll(inputScrollState)
        ) {
            if (value.text.isEmpty()) {
                Text(
                    text = "_",
                    style = terminalTextStyle(colors.dimText, fontSizeSp)
                )
            }
            // Compose UI >= 1.7.0 (compose-bom:2024.12.01 -> ui 1.7.6):
            // InterceptPlatformTextInput forces multi-line wrapping + no-suggestions +
            // strips IME_FLAG_NO_ENTER_ACTION so Gboard shows Send (not raw newline) AND
            // preserves IME_FLAG_NO_EXTRACT_UI so landscape keyboards never take over fullscreen.
            InterceptPlatformTextInput(
                interceptor = { request, nextHandler ->
                    val modifiedRequest = PlatformTextInputMethodRequest { outAttributes ->
                        val ic = request.createInputConnection(outAttributes)
                        outAttributes.inputType = outAttributes.inputType or
                            InputType.TYPE_TEXT_FLAG_MULTI_LINE or
                            InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                        val baseIme = outAttributes.imeOptions and
                            EditorInfo.IME_FLAG_NO_ENTER_ACTION.inv() and
                            EditorInfo.IME_MASK_ACTION.inv()
                        outAttributes.imeOptions = baseIme or
                            EditorInfo.IME_ACTION_SEND or
                            EditorInfo.IME_FLAG_NO_EXTRACT_UI
                        ic
                    }
                    nextHandler.startInputMethod(modifiedRequest)
                }
            ) {
                BasicTextField(
                    value = value,
                    onValueChange = { newValue ->
                        val decision = TerminalInputEnterHandler.processValueChange(value, newValue)
                        if (decision.shouldSubmit) {
                            onSubmit()
                        } else {
                            onValueChange(decision.updatedValue)
                        }
                    },
                    singleLine = false,
                    maxLines = Int.MAX_VALUE,
                    textStyle = terminalTextStyle(colors.foreground, fontSizeSp),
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
                        .onPreviewKeyEvent { event ->
                            if (event.type == KeyEventType.KeyDown &&
                                (event.key == Key.Enter || event.key == Key.NumPadEnter) &&
                                !event.isShiftPressed
                            ) {
                                onSubmit()
                                true
                            } else {
                                false
                            }
                        }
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
                    style = terminalTextStyle(V2Colors.AmberText, 11.5f, FontWeight.Bold)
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
                    style = terminalTextStyle(V2Colors.SafeText, 11.5f, FontWeight.Bold)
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
            style = terminalTextStyle(colors.foreground, 11.5f, FontWeight.Medium)
        )
    }
}

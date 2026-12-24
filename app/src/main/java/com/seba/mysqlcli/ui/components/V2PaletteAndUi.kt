package com.seba.mysqlcli.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.seba.mysqlcli.ui.theme.TERMINAL_FONT_FEATURES
import com.seba.mysqlcli.ui.theme.TerminalMonoFont
import com.seba.mysqlcli.ui.theme.terminalTextStyle

object V2Colors {
    val Canvas = Color(0xFF000000)
    val TopBar = Color(0xFF0A0A0A)
    val TopBarBorder = Color(0xFF242424)
    val Surface = Color(0xFF0E0E0E)
    val Card = Color(0xFF141414)
    val CardBorder = Color(0xFF262626)
    val ExpandedBg = Color(0xFF0B1116)
    val ExpandedBorder = Color(0xFF1E3A52)
    val CodeBg = Color(0xFF070A0D)
    val CodeBorder = Color(0xFF1F2937)
    val TextPrimary = Color(0xFFF0F0F0)
    val TextSecondary = Color(0xFFA3A3A3)
    val TextDim = Color(0xFF737373)

    // Pills
    val TrapBg = Color(0xFF3B1219)
    val TrapText = Color(0xFFFB7185)
    val TypoFixBg = Color(0xFF0C2D23)
    val TypoFixText = Color(0xFF34D399)
    val SafeBg = Color(0xFF0D2818)
    val SafeBorder = Color(0xFF22C55E)
    val SafeText = Color(0xFF4ADE80)
    val AppOnlyBg = Color(0xFF2E1065)
    val AppOnlyText = Color(0xFFC084FC)
    val AmberBg = Color(0xFF171308)
    val AmberAccent = Color(0xFFF59E0B)
    val AmberText = Color(0xFFFBBF24)
    val InfoAccent = Color(0xFF38BDF8)
    val YearsBg = Color(0xFF1A2230)
    val YearsText = Color(0xFF93C5FD)
}

@Composable
fun OverlayTopBar(
    title: String,
    onBack: () -> Unit,
    onExitToTerminal: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().background(V2Colors.TopBar)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = V2Colors.TextPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                color = Color.White,
                fontFamily = TerminalMonoFont,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                modifier = Modifier
                    .background(Color(0xFF1A1A1A), RoundedCornerShape(6.dp))
                    .border(1.dp, Color(0xFF333333), RoundedCornerShape(6.dp))
                    .clickable(onClick = onExitToTerminal)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Exit to Terminal",
                    tint = V2Colors.TextPrimary,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Terminal",
                    color = V2Colors.TextPrimary,
                    fontFamily = TerminalMonoFont,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        HorizontalDivider(thickness = 1.dp, color = V2Colors.TopBarBorder)
    }
}

@Composable
fun SearchBarDark(
    query: String,
    placeholder: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(V2Colors.Card, RoundedCornerShape(8.dp))
            .border(1.dp, V2Colors.CardBorder, RoundedCornerShape(8.dp))
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = Icons.Default.Search,
            contentDescription = "Search",
            tint = V2Colors.TextDim,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(
                    text = placeholder,
                    color = V2Colors.TextDim,
                    fontFamily = TerminalMonoFont,
                    fontSize = 12.sp
                )
            }
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    color = V2Colors.TextPrimary,
                    fontFamily = TerminalMonoFont,
                    fontSize = 12.sp
                ),
                cursorBrush = SolidColor(Color.White),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (query.isNotEmpty()) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Clear search",
                tint = V2Colors.TextSecondary,
                modifier = Modifier
                    .size(16.dp)
                    .clickable { onQueryChange("") }
            )
        }
    }
}

@Composable
fun StatusPill(
    text: String,
    bgColor: Color,
    textColor: Color,
    borderColor: Color? = null
) {
    Box(
        modifier = Modifier
            .background(bgColor, RoundedCornerShape(4.dp))
            .then(
                if (borderColor != null) Modifier.border(1.dp, borderColor, RoundedCornerShape(4.dp))
                else Modifier
            )
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            color = textColor,
            fontFamily = TerminalMonoFont,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

@Composable
fun CodeBlockScrollable(
    code: String,
    label: String? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (label != null) {
            Text(
                text = label,
                color = V2Colors.TextSecondary,
                fontFamily = TerminalMonoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(V2Colors.CodeBg, RoundedCornerShape(6.dp))
                .border(1.dp, V2Colors.CodeBorder, RoundedCornerShape(6.dp))
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = code,
                style = terminalTextStyle(
                    color = V2Colors.TextPrimary,
                    fontSizeSp = 11.5f,
                    lineHeightMultiplier = 1.32f
                ),
                softWrap = false
            )
        }
    }
}

@Composable
fun WrappedSqlCodeBox(
    sql: String,
    label: String? = null,
    textColor: Color = V2Colors.TextPrimary
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        if (label != null) {
            Text(
                text = label,
                color = V2Colors.TextSecondary,
                fontFamily = TerminalMonoFont,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(V2Colors.CodeBg, RoundedCornerShape(6.dp))
                .border(1.dp, V2Colors.CodeBorder, RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp, vertical = 8.dp)
        ) {
            Text(
                text = sql,
                style = terminalTextStyle(
                    color = textColor,
                    fontSizeSp = 11.5f,
                    lineHeightMultiplier = 1.32f
                ),
                softWrap = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun CalloutNote(
    title: String,
    body: String,
    bgColor: Color,
    accentColor: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(bgColor, RoundedCornerShape(5.dp))
            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(5.dp))
            .padding(horizontal = 9.dp, vertical = 7.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Column {
            Text(
                text = title,
                color = accentColor,
                fontFamily = TerminalMonoFont,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = body,
                color = V2Colors.TextPrimary,
                fontFamily = TerminalMonoFont,
                fontSize = 11.sp,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
fun TryOnTerminalButton(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .background(V2Colors.SafeBg, RoundedCornerShape(6.dp))
            .border(1.dp, V2Colors.SafeBorder, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "Try on Terminal",
            color = V2Colors.SafeText,
            fontFamily = TerminalMonoFont,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
            imageVector = Icons.Default.PlayArrow,
            contentDescription = "Try on Terminal",
            tint = V2Colors.SafeText,
            modifier = Modifier.size(14.dp)
        )
    }
}

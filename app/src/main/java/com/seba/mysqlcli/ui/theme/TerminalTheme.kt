package com.seba.mysqlcli.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.seba.mysqlcli.R

enum class TerminalThemeId(val displayName: String) {
    CLASSIC_WHITE("Classic White"),
    RETRO_GREEN("Retro Green"),
    AMBER("Amber")
}

data class TerminalColors(
    val id: TerminalThemeId,
    val background: Color,
    val headerBg: Color,
    val keyBg: Color,
    val keyBorder: Color,
    val foreground: Color,
    val promptColor: Color,
    val dimText: Color,
    val errorText: Color,
    val hintText: Color,
    val divider: Color,
    val accent: Color
)

object TerminalPalettes {
    val ClassicWhite = TerminalColors(
        id = TerminalThemeId.CLASSIC_WHITE,
        background = Color(0xFF000000),
        headerBg = Color(0xFF0A0A0A),
        keyBg = Color(0xFF161616),
        keyBorder = Color(0xFF333333),
        foreground = Color(0xFFF0F0F0),
        promptColor = Color(0xFFFFFFFF),
        dimText = Color(0xFF9E9E9E),
        errorText = Color(0xFFFF6B6B),
        hintText = Color(0xFF8C8C8C),
        divider = Color(0xFF222222),
        accent = Color(0xFFDCDCDC)
    )

    val RetroGreen = TerminalColors(
        id = TerminalThemeId.RETRO_GREEN,
        background = Color(0xFF000000),
        headerBg = Color(0xFF050A06),
        keyBg = Color(0xFF0D1610),
        keyBorder = Color(0xFF1F3D28),
        foreground = Color(0xFF00FF66),
        promptColor = Color(0xFF66FF99),
        dimText = Color(0xFF1E8E4A),
        errorText = Color(0xFFFF6B6B),
        hintText = Color(0xFF3BA865),
        divider = Color(0xFF132619),
        accent = Color(0xFF00FF66)
    )

    val Amber = TerminalColors(
        id = TerminalThemeId.AMBER,
        background = Color(0xFF000000),
        headerBg = Color(0xFF0A0803),
        keyBg = Color(0xFF161209),
        keyBorder = Color(0xFF3D3014),
        foreground = Color(0xFFFFB000),
        promptColor = Color(0xFFFFCC4D),
        dimText = Color(0xFF9E7419),
        errorText = Color(0xFFFF6B6B),
        hintText = Color(0xFFB38222),
        divider = Color(0xFF261D0B),
        accent = Color(0xFFFFB000)
    )

    fun forId(id: TerminalThemeId): TerminalColors = when (id) {
        TerminalThemeId.CLASSIC_WHITE -> ClassicWhite
        TerminalThemeId.RETRO_GREEN -> RetroGreen
        TerminalThemeId.AMBER -> Amber
    }
}

val LocalTerminalColors = staticCompositionLocalOf { TerminalPalettes.ClassicWhite }

/**
 * Bundled strictly fixed-width TrueType font (DejaVu Sans Mono Regular + Bold).
 * Prevents Android OEM skins (ColorOS, MIUI, OneUI, FunTouchOS) from overriding
 * FontFamily.Monospace with a proportional system font.
 */
val TerminalMonoFont: FontFamily = FontFamily(
    Font(R.font.terminal_mono, FontWeight.Normal),
    Font(R.font.terminal_mono_bold, FontWeight.Bold)
)

/** Alias keeping existing call sites pointing to the bundled fixed-width TTF font. */
val TerminalFontFamily: FontFamily = TerminalMonoFont

/** Disables ligatures (--, ->, !=) and locks tabular equal-width digits 0-9. */
const val TERMINAL_FONT_FEATURES: String = "liga 0, calt 0, dlig 0, tnum 1"

fun terminalTextStyle(
    color: Color,
    fontSizeSp: Float,
    fontWeight: FontWeight = FontWeight.Normal,
    lineHeightMultiplier: Float = 1.32f
): TextStyle = TextStyle(
    color = color,
    fontFamily = TerminalMonoFont,
    fontWeight = fontWeight,
    fontSize = fontSizeSp.sp,
    letterSpacing = 0.sp,
    fontFeatureSettings = TERMINAL_FONT_FEATURES,
    lineHeight = (fontSizeSp * lineHeightMultiplier).sp
)

@Composable
fun MySqlCliTheme(
    themeId: TerminalThemeId = TerminalThemeId.CLASSIC_WHITE,
    content: @Composable () -> Unit
) {
    val palette = TerminalPalettes.forId(themeId)
    val m3Colors = darkColorScheme(
        primary = palette.accent,
        onPrimary = Color.Black,
        surface = Color(0xFF111111),
        onSurface = palette.foreground,
        surfaceVariant = Color(0xFF1A1A1A),
        onSurfaceVariant = palette.dimText,
        background = Color.Black,
        onBackground = palette.foreground,
        outline = palette.keyBorder
    )
    CompositionLocalProvider(LocalTerminalColors provides palette) {
        MaterialTheme(
            colorScheme = m3Colors,
            content = content
        )
    }
}

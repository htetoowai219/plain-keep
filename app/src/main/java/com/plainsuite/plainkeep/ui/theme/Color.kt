package com.plainsuite.plainkeep.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

@Immutable
data class PlainColors(
    val background: Color,
    val onBackground: Color,
    val navSurface: Color,
    val surface: Color,
    val onSurface: Color,
    val border: Color,
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val onSecondary: Color,
    val warning: Color,
    val onWarning: Color,
    val mutedText: Color,
    val actionSolid: Color,
    val onActionSolid: Color,
    val isDark: Boolean
)

val DarkPlainColors = PlainColors(
    background = Color(0xFF1C1E1D),
    onBackground = Color(0xFFF2F4F3),
    navSurface = Color(0xFF161817),
    surface = Color(0xFF242725),
    onSurface = Color(0xFFF2F4F3),
    border = Color(0xFF323634),
    primary = Color(0xFF84B59F),
    onPrimary = Color(0xFF1C1E1D),
    secondary = Color(0xFF7A8B99),
    onSecondary = Color(0xFF1C1E1D),
    warning = Color(0xFFE5A93C),
    onWarning = Color(0xFF1C1E1D),
    mutedText = Color(0xFF949C98),
    actionSolid = Color(0xFFF2F4F3),
    onActionSolid = Color(0xFF1C1E1D),
    isDark = true
)

val LightPlainColors = PlainColors(
    background = Color(0xFFF6F4EF),
    onBackground = Color(0xFF1C1E1D),
    navSurface = Color(0xFFEFECE4),
    surface = Color(0xFFFDFCFA),
    onSurface = Color(0xFF1C1E1D),
    border = Color(0xFFE2DDD3),
    primary = Color(0xFF4A7C64),
    onPrimary = Color(0xFFFDFCFA),
    secondary = Color(0xFF5B6B7C),
    onSecondary = Color(0xFFFDFCFA),
    warning = Color(0xFFD97706),
    onWarning = Color(0xFF2A2A2A),
    mutedText = Color(0xFF626763),
    actionSolid = Color(0xFF1C1E1D),
    onActionSolid = Color(0xFFFDFCFA),
    isDark = false
)

val LocalPlainColors = staticCompositionLocalOf { DarkPlainColors }

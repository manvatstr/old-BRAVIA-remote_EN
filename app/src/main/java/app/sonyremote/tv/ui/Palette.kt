package app.sonyremote.tv.ui

import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * App colour palette. Two instances (light / dark) are provided via [LocalRemotePalette],
 * chosen from the system dark-mode setting in MainActivity.
 */
data class RemotePalette(
    val background: Color,
    val surface: Color,
    val brand: Color,
    val accent: Color,
    val powerRed: Color,
    val ring: Color,
    val line: Color,
    val ink: Color,
    val muted: Color,
    val good: Color,
    val warning: Color,
    val bad: Color,
    val okKey: Color,
)

val LightRemotePalette = RemotePalette(
    background = Color(0xFFF0F0F0),
    surface = Color(0xFFFFFFFF),
    brand = Color(0xFFD93C2F),
    accent = Color(0xFF1A56DB),
    powerRed = Color(0xFFC0332A),
    ring = Color(0xFFE2E2E2),
    line = Color(0xFFCFCFCF),
    ink = Color(0xFF212121),
    muted = Color(0xFF5F6368),
    good = Color(0xFF1B7F3B),
    warning = Color(0xFF8A5A00),
    bad = Color(0xFFB3261E),
    okKey = Color(0xFF2B2F38),
)

val DarkRemotePalette = RemotePalette(
    background = Color(0xFF121212),
    surface = Color(0xFF1E1E1E),
    brand = Color(0xFFD93C2F),
    accent = Color(0xFF5B8DEF),
    powerRed = Color(0xFFC0332A),
    ring = Color(0xFF2A2A2A),
    line = Color(0xFF3A3A3A),
    ink = Color(0xFFECECEC),
    muted = Color(0xFF9AA0A6),
    good = Color(0xFF5CC97A),
    warning = Color(0xFFE0A33E),
    bad = Color(0xFFF2B8B5),
    okKey = Color(0xFF3A3F4B),
)

val LocalRemotePalette = staticCompositionLocalOf { LightRemotePalette }

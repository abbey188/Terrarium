package com.tobirama.terrarium.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Design tokens from docs/DESIGN-SPEC.md. Day and night are the two app themes. */
@Immutable
data class TerrariumColors(
    val isNight: Boolean,
    val bg: Color,
    val card: Color,
    val border: Color,
    val text: Color,
    val text2: Color,
    val muted: Color,
    val accent: Color,
    val accentDark: Color,
    val gain: Color,
    val loss: Color,
    val nav: Color,
    val glow: Color,
    val navActiveBg: Color,
    val navActiveText: Color,
    val selectedBg: Color,
)

val DayColors = TerrariumColors(
    isNight = false,
    bg = Color(0xFFF6F3FF),
    card = Color(0xFFFFFFFF),
    border = Color(0xFFE3DCFA),
    text = Color(0xFF1D1738),
    text2 = Color(0xFF4A4375),
    muted = Color(0xFF6B6590),
    accent = Color(0xFF5B4BDB),
    accentDark = Color(0xFF3F32A8),
    gain = Color(0xFF187A3C),
    loss = Color(0xFFC42B31),
    nav = Color(0xC7FFFFFF),
    glow = Color(0x245B4BDB),
    navActiveBg = Color(0x295B4BDB),
    navActiveText = Color(0xFF4337B8),
    selectedBg = Color(0x1A5B4BDB),
)

val NightColors = TerrariumColors(
    isNight = true,
    bg = Color(0xFF0E0B1A),
    card = Color(0xFF1B1633),
    border = Color(0xFF2A2450),
    text = Color(0xFFEDE9FF),
    text2 = Color(0xFFB7B0DD),
    muted = Color(0xFF9A93B8),
    accent = Color(0xFF6C5CE7),
    accentDark = Color(0xFF4A3BB8),
    gain = Color(0xFF5FCB71),
    loss = Color(0xFFF2555A),
    nav = Color(0xC71B1633),
    glow = Color(0x526C5CE7),
    navActiveBg = Color(0x4D6C5CE7),
    navActiveText = Color(0xFFCFC8FF),
    selectedBg = Color(0x386C5CE7),
)

/** Fixed brand colours shared by both themes. */
object Brand {
    val Creature = Color(0xFF7F77DD)
    val Core = Color(0xFFEF9F27)
    val Water = Color(0xFF4CC2FF)
    val Gold = Color(0xFFF5C84B)
    val Warn = Color(0xFFF2A93B)
    val WarnDark = Color(0xFFB97B1E)
    val Ink = Color(0xFF1D1738)
}

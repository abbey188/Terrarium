package com.tobirama.terrarium.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import java.time.LocalTime

val LocalTerrariumColors = staticCompositionLocalOf { DayColors }

object Terrarium {
    val colors: TerrariumColors
        @Composable @ReadOnlyComposable get() = LocalTerrariumColors.current
}

/** Day runs 06:00 to 18:00 on the phone clock, same rule as the design boards. */
fun isNightNow(now: LocalTime = LocalTime.now()): Boolean = now.hour < 6 || now.hour >= 18

/** Settings > Theme. System follows the phone's clock (the dome's sky does too); Day and Night pin it. */
enum class ThemeMode(val label: String) {
    SYSTEM("System"), DAY("Day"), NIGHT("Night");

    fun night(now: LocalTime = LocalTime.now()): Boolean = when (this) {
        SYSTEM -> isNightNow(now)
        DAY -> false
        NIGHT -> true
    }
}

/**
 * The app theme follows the time of day (not the system dark mode), because the sky in the
 * dome does. Demo controls can flip it.
 */
@Composable
fun TerrariumTheme(
    night: Boolean = isNightNow(),
    content: @Composable () -> Unit,
) {
    val c = if (night) NightColors else DayColors
    val scheme = if (night) {
        darkColorScheme(
            primary = c.accent, onPrimary = androidx.compose.ui.graphics.Color.White,
            background = c.bg, onBackground = c.text, surface = c.card, onSurface = c.text,
            surfaceVariant = c.card, onSurfaceVariant = c.text2, outline = c.border,
            surfaceContainerLow = c.card, surfaceContainer = c.card, surfaceContainerHigh = c.card,
        )
    } else {
        lightColorScheme(
            primary = c.accent, onPrimary = androidx.compose.ui.graphics.Color.White,
            background = c.bg, onBackground = c.text, surface = c.card, onSurface = c.text,
            surfaceVariant = c.card, onSurfaceVariant = c.text2, outline = c.border,
            surfaceContainerLow = c.card, surfaceContainer = c.card, surfaceContainerHigh = c.card,
        )
    }
    CompositionLocalProvider(LocalTerrariumColors provides c) {
        MaterialTheme(colorScheme = scheme, typography = Typography) {
            // Pixelify Sans draws its "fi" ligature as a pixel glyph that reads like "A"
            // ("first" became "Arst"); every Text inherits this, so ligatures are off app-wide.
            androidx.compose.material3.ProvideTextStyle(
                androidx.compose.material3.LocalTextStyle.current.copy(fontFeatureSettings = "liga 0, clig 0"),
                content,
            )
        }
    }
}

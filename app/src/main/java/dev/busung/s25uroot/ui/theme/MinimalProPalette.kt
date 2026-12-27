package dev.busung.s25uroot.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Neutral graphite surfaces for the Minimal Pro visual system.
 *
 * Accent colours come from the user's selected palette; this object owns only the surfaces and
 * readable foregrounds so cards, dialogs, sheets and navigation share one quiet visual language.
 */
internal object MinimalProPalette {
    fun apply(base: ColorScheme, dark: Boolean): ColorScheme = if (dark) {
        base.copy(
            background = Color(0xFF0B0F12),
            onBackground = Color(0xFFE7EDF0),
            surface = Color(0xFF11171C),
            onSurface = Color(0xFFE7EDF0),
            surfaceVariant = Color(0xFF1B242B),
            onSurfaceVariant = Color(0xFFADB9C0),
            surfaceTint = base.primary,
            inverseSurface = Color(0xFFE7EDF0),
            inverseOnSurface = Color(0xFF20282D),
            outline = Color(0xFF46535B),
            outlineVariant = Color(0xFF303B43),
            scrim = Color(0x99000000),
            surfaceBright = Color(0xFF29343C),
            surfaceDim = Color(0xFF0B0F12),
            surfaceContainer = Color(0xFF151C22),
            surfaceContainerHigh = Color(0xFF1B242B),
            surfaceContainerHighest = Color(0xFF222D35),
            surfaceContainerLow = Color(0xFF11171C),
            surfaceContainerLowest = Color(0xFF080C0F),
        )
    } else {
        base.copy(
            background = Color(0xFFF4F6F7),
            onBackground = Color(0xFF172126),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF172126),
            surfaceVariant = Color(0xFFE8EDEF),
            onSurfaceVariant = Color(0xFF526168),
            surfaceTint = base.primary,
            inverseSurface = Color(0xFF29343A),
            inverseOnSurface = Color(0xFFECF1F3),
            outline = Color(0xFF78878E),
            outlineVariant = Color(0xFFD1DADD),
            scrim = Color(0x66000000),
            surfaceBright = Color(0xFFFFFFFF),
            surfaceDim = Color(0xFFDCE2E5),
            surfaceContainer = Color(0xFFF0F3F4),
            surfaceContainerHigh = Color(0xFFE9EEF0),
            surfaceContainerHighest = Color(0xFFE1E8EA),
            surfaceContainerLow = Color(0xFFF6F8F9),
            surfaceContainerLowest = Color(0xFFFFFFFF),
        )
    }
}

package dev.busung.s25uroot.ui.theme

import android.app.Activity
import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.materialkolor.PaletteStyle
import com.materialkolor.dynamiccolor.ColorSpec
import com.materialkolor.rememberDynamicColorScheme
import dev.busung.s25uroot.AccentColor
import dev.busung.s25uroot.AppThemeMode
import dev.busung.s25uroot.HelperTint
import dev.busung.s25uroot.VerdictTint

private val AppTypography = Typography(
    displaySmall = TextStyle(fontSize = 36.sp, lineHeight = 42.sp, fontWeight = FontWeight.Light),
    headlineLarge = TextStyle(fontSize = 29.sp, lineHeight = 35.sp, fontWeight = FontWeight.Normal),
    headlineSmall = TextStyle(fontSize = 23.sp, lineHeight = 29.sp, fontWeight = FontWeight.Normal),
    titleLarge = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.Medium),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 22.sp, fontWeight = FontWeight.Medium),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium),
    bodyLarge = TextStyle(fontSize = 15.sp, lineHeight = 23.sp, fontWeight = FontWeight.Normal),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 17.sp, fontWeight = FontWeight.Normal),
    labelLarge = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Medium),
    labelMedium = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium),
)

private fun accentSeed(context: Context, accentColor: AccentColor): Color = when (accentColor) {
    AccentColor.Dynamic -> Color(context.getColor(android.R.color.system_accent1_500))
    AccentColor.Blue -> Color(0xFF527DAF)
    AccentColor.Violet -> Color(0xFF8273B8)
    AccentColor.Green -> Color(0xFF5D8D70)
    AccentColor.Orange -> Color(0xFFB77C4E)
}

@Composable
fun RootMyGalaxyTheme(
    accentColor: AccentColor,
    themeMode: AppThemeMode,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val systemDarkTheme = isSystemInDarkTheme()
    val darkTheme = when (themeMode) {
        AppThemeMode.System -> systemDarkTheme
        AppThemeMode.Light -> false
        AppThemeMode.Dark -> true
    }

    // Minimal Pro keeps the surfaces neutral; the selected accent only colours meaningful controls,
    // selection states and status indicators. This avoids a different tinted card on every screen.
    val generatedColors = rememberDynamicColorScheme(
        seedColor = accentSeed(context, accentColor),
        isDark = darkTheme,
        style = PaletteStyle.TonalSpot,
        specVersion = ColorSpec.SpecVersion.SPEC_2025,
    )
    val colors = MinimalProPalette.apply(generatedColors, darkTheme)

    SideEffect {
        val window = (context as Activity).window
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = !darkTheme
            isAppearanceLightNavigationBars = !darkTheme
        }
        VerdictTint.update(colors)
        HelperTint.update(colors, darkTheme)
    }

    MaterialExpressiveTheme(
        colorScheme = colors,
        typography = AppTypography,
        motionScheme = MotionScheme.standard(),
        content = content,
    )
}

/**
 * High-contrast switch colours for the graphite Minimal Pro surfaces.
 *
 * The thumb stays light in both states; the track changes clearly, so the control remains
 * discoverable on near-black cards and its state does not depend on a subtle colour shift.
 */
@Composable
internal fun appSwitchColors(): androidx.compose.material3.SwitchColors =
    androidx.compose.material3.SwitchDefaults.colors(
        checkedThumbColor = Color(0xFFE7EDF0),
        checkedTrackColor = androidx.compose.material3.MaterialTheme.colorScheme.primary,
        uncheckedThumbColor = Color(0xFFD5DDE1),
        uncheckedTrackColor = Color(0xFF59666D),
        disabledCheckedThumbColor = Color(0xFFADB9C0),
        disabledCheckedTrackColor = androidx.compose.material3.MaterialTheme.colorScheme.primary.copy(alpha = 0.38f),
        disabledUncheckedThumbColor = Color(0xFF8B969C),
        disabledUncheckedTrackColor = Color(0xFF303B43),
    )

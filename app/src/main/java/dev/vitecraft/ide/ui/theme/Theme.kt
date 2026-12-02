package dev.vitecraft.ide.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import dev.vitecraft.ide.data.ThemePreset

val ElectricCyan = Color(0xFF00E5FF)
val NeonViolet = Color(0xFF8B5CF6)
val VsDarkBg = Color(0xFF0D1117)
val VsDarkSurface = Color(0xFF161B22)
val VsDarkSurfaceVariant = Color(0xFF21262D)
val TextPrimary = Color(0xFFE6EDF3)
val TextMuted = Color(0xFF8B949E)

private val VsCodeDarkColors = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF001F26),
    secondary = NeonViolet,
    onSecondary = Color.White,
    background = VsDarkBg,
    onBackground = TextPrimary,
    surface = VsDarkSurface,
    onSurface = TextPrimary,
    surfaceVariant = VsDarkSurfaceVariant,
    onSurfaceVariant = TextMuted,
    error = Color(0xFFFF6B81)
)

private val AmoledColors = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color.Black,
    secondary = NeonViolet,
    onSecondary = Color.White,
    background = Color(0xFF000000),
    onBackground = TextPrimary,
    surface = Color(0xFF0A0A0D),
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF16161D),
    onSurfaceVariant = TextMuted,
    error = Color(0xFFFF6B81)
)

private val MidnightVioletColors = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = Color(0xFF061622),
    secondary = Color(0xFFA78BFA),
    onSecondary = Color(0xFF130B29),
    background = Color(0xFF0F0C1F),
    onBackground = TextPrimary,
    surface = Color(0xFF181330),
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFF241E45),
    onSurfaceVariant = Color(0xFFA39DC4),
    error = Color(0xFFFF6B81)
)

@Composable
fun ViteCraftTheme(
    preset: ThemePreset = ThemePreset.VSCODE_DARK,
    content: @Composable () -> Unit
) {
    val scheme = when (preset) {
        ThemePreset.VSCODE_DARK -> VsCodeDarkColors
        ThemePreset.AMOLED_BLACK -> AmoledColors
        ThemePreset.MIDNIGHT_VIOLET -> MidnightVioletColors
    }
    MaterialTheme(
        colorScheme = scheme,
        content = content
    )
}

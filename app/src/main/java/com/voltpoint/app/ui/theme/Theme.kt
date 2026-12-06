package com.voltpoint.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

fun rgb(value: Int): Color = Color(0xFF000000 or value.toLong())

@Immutable
data class VoltPointExtraColors(
    val textSecondary: Color = rgb(Palette.TextSecondary),
    val accent: Color = rgb(Palette.Accent),
    val border: Color = rgb(Palette.Border),
    val warning: Color = rgb(Palette.Warning),
    val warningText: Color = rgb(Palette.WarningText),
    val warningContainer: Color = rgb(Palette.WarningContainer),
    val errorAccent: Color = rgb(Palette.Error),
)

val LocalExtraColors = staticCompositionLocalOf { VoltPointExtraColors() }

private val LightColors = lightColorScheme(
    primary = rgb(Palette.AccentDark),
    onPrimary = rgb(Palette.White),
    primaryContainer = rgb(Palette.AccentContainer),
    onPrimaryContainer = rgb(Palette.OnAccentContainer),
    secondary = rgb(Palette.Accent),
    onSecondary = rgb(Palette.White),
    secondaryContainer = rgb(Palette.AccentContainer),
    onSecondaryContainer = rgb(Palette.OnAccentContainer),
    background = rgb(Palette.Background),
    onBackground = rgb(Palette.Text),
    surface = rgb(Palette.Surface),
    onSurface = rgb(Palette.Text),
    surfaceVariant = rgb(Palette.SurfaceMuted),
    onSurfaceVariant = rgb(Palette.TextSecondary),
    surfaceContainerLowest = rgb(Palette.Surface),
    surfaceContainerLow = rgb(Palette.Surface),
    surfaceContainer = rgb(Palette.Surface),
    surfaceContainerHigh = rgb(Palette.Surface),
    surfaceContainerHighest = rgb(Palette.SurfaceMuted),
    outline = rgb(Palette.Outline),
    outlineVariant = rgb(Palette.Border),
    error = rgb(Palette.ErrorText),
    onError = rgb(Palette.White),
    errorContainer = rgb(Palette.ErrorContainer),
    onErrorContainer = rgb(Palette.ErrorText),
)

private val VoltPointShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(8.dp),
    large = RoundedCornerShape(8.dp),
    extraLarge = RoundedCornerShape(12.dp),
)

@Composable
fun VoltPointTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        typography = Typography(),
        shapes = VoltPointShapes,
    ) {
        androidx.compose.runtime.CompositionLocalProvider(LocalExtraColors provides VoltPointExtraColors()) {
            content()
        }
    }
}

object VoltPointColors {
    val extra: VoltPointExtraColors
        @Composable get() = LocalExtraColors.current
}

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val RasedDarkColorScheme = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = EmeraldOnContainer,
    secondary = AmberSecondary,
    onSecondary = AmberOnSecondary,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = AmberOnContainer,
    tertiary = SignalBlueTertiary,
    onTertiary = SignalBlueOnTertiary,
    tertiaryContainer = SignalBlueContainer,
    onTertiaryContainer = SignalBlueOnContainer,
    error = CoralError,
    onError = CoralOnError,
    errorContainer = CoralContainer,
    onErrorContainer = CoralOnContainer,
    background = ObsidianBg,
    onBackground = DarkTextPrimary,
    surface = ObsidianBg,
    onSurface = DarkTextPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = DarkTextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurfaceLow,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    surfaceContainerHighest = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
)

private val RasedLightColorScheme = lightColorScheme(
    primary = DeepPinePrimary,
    onPrimary = DeepPineOnPrimary,
    primaryContainer = DeepPineContainer,
    onPrimaryContainer = DeepPineOnContainer,
    secondary = DeepAmberSecondary,
    onSecondary = DeepAmberOnSecondary,
    secondaryContainer = DeepAmberContainer,
    onSecondaryContainer = DeepAmberOnContainer,
    tertiary = DeepBlueTertiary,
    onTertiary = DeepBlueOnTertiary,
    tertiaryContainer = DeepBlueContainer,
    onTertiaryContainer = DeepBlueOnContainer,
    error = DeepCoralError,
    onError = DeepCoralOnError,
    errorContainer = DeepCoralContainer,
    onErrorContainer = DeepCoralOnContainer,
    background = IvoryBg,
    onBackground = LightTextPrimary,
    surface = IvoryBg,
    onSurface = LightTextPrimary,
    surfaceVariant = IvorySurfaceHigh,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = IvorySurfaceLow,
    surfaceContainerLow = IvorySurfaceLow,
    surfaceContainer = IvorySurface,
    surfaceContainerHigh = IvorySurfaceHigh,
    surfaceContainerHighest = IvorySurfaceHighest,
    outline = IvoryOutline,
    outlineVariant = IvoryOutlineVariant,
)

val RasedShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun RasedTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) RasedDarkColorScheme else RasedLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = RasedTypography,
        shapes = RasedShapes,
        content = content,
    )
}

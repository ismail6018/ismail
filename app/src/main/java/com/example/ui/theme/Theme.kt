package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = EmeraldOnPrimaryContainer,
    secondary = TakaGoldSecondary,
    onSecondary = TakaGoldOnSecondary,
    secondaryContainer = TakaGoldContainer,
    onSecondaryContainer = TakaGoldOnContainer,
    tertiary = ExpenseCoralTertiary,
    onTertiary = ExpenseCoralOnTertiary,
    tertiaryContainer = ExpenseCoralContainer,
    onTertiaryContainer = ExpenseCoralOnContainer,
    background = IvoryBackground,
    onBackground = InkOnBackground,
    surface = WarmSurface,
    onSurface = InkOnBackground,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = InkMuted,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = ExpenseCoralTertiary,
    onError = ExpenseCoralOnTertiary,
    errorContainer = ExpenseCoralContainer,
    onErrorContainer = ExpenseCoralOnContainer
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = DarkEmeraldOnPrimary,
    primaryContainer = DarkEmeraldContainer,
    onPrimaryContainer = DarkEmeraldOnContainer,
    secondary = DarkGoldSecondary,
    onSecondary = DarkGoldOnSecondary,
    secondaryContainer = DarkGoldContainer,
    onSecondaryContainer = DarkGoldOnContainer,
    tertiary = DarkCoralTertiary,
    onTertiary = DarkCoralOnTertiary,
    tertiaryContainer = DarkCoralContainer,
    onTertiaryContainer = DarkCoralOnContainer,
    background = DarkForestBackground,
    onBackground = DarkInkOnSurface,
    surface = DarkForestSurface,
    onSurface = DarkInkOnSurface,
    surfaceVariant = DarkForestSurfaceVariant,
    onSurfaceVariant = DarkInkMuted,
    outline = DarkOutline,
    outlineVariant = DarkForestSurfaceVariant,
    error = DarkCoralTertiary,
    onError = DarkCoralOnTertiary,
    errorContainer = DarkCoralContainer,
    onErrorContainer = DarkCoralOnContainer
)

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KhuchraHishabTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = AppShapes,
        content = content
    )
}

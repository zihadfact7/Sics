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
    onPrimary = OnEmeraldPrimary,
    primaryContainer = EmeraldPrimaryContainer,
    onPrimaryContainer = OnEmeraldPrimaryContainer,
    secondary = GoldSecondary,
    onSecondary = OnGoldSecondary,
    secondaryContainer = GoldSecondaryContainer,
    onSecondaryContainer = OnGoldSecondaryContainer,
    tertiary = JadeTertiary,
    onTertiary = OnJadeTertiary,
    tertiaryContainer = JadeTertiaryContainer,
    onTertiaryContainer = OnJadeTertiaryContainer,
    error = ExpenseCrimson,
    errorContainer = ExpenseContainer,
    onErrorContainer = OnExpenseContainer,
    background = IvoryBackground,
    onBackground = OnIvoryBackground,
    surface = IvorySurface,
    onSurface = OnIvoryBackground,
    surfaceVariant = SurfaceContainerLow,
    onSurfaceVariant = OnSurfaceVariantText,
    surfaceContainerLowest = SurfaceCardWhite,
    surfaceContainerLow = SurfaceContainerLow,
    surfaceContainer = SurfaceCardWhite,
    surfaceContainerHigh = SurfaceContainerHigh,
    outline = OutlineDefault,
    outlineVariant = OutlineSubtle
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkEmeraldPrimary,
    onPrimary = OnDarkEmeraldPrimary,
    primaryContainer = DarkEmeraldPrimaryContainer,
    onPrimaryContainer = OnDarkEmeraldPrimaryContainer,
    secondary = DarkGoldSecondary,
    onSecondary = OnDarkGoldSecondary,
    secondaryContainer = DarkGoldSecondaryContainer,
    onSecondaryContainer = OnDarkGoldSecondaryContainer,
    tertiary = DarkEmeraldPrimary,
    onTertiary = OnDarkEmeraldPrimary,
    background = DarkBackground,
    onBackground = OnDarkBackground,
    surface = DarkBackground,
    onSurface = OnDarkBackground,
    surfaceVariant = DarkSurfaceContainerHigh,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkSurfaceCard,
    surfaceContainerLow = DarkSurfaceCard,
    surfaceContainer = DarkSurfaceCard,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    outline = DarkOutlineSubtle,
    outlineVariant = DarkOutlineSubtle
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SomitiKhataTheme(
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

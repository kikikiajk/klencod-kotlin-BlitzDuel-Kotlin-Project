package com.blitzduel.game.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val BlitzDarkColorScheme = darkColorScheme(
    primary = PlayerOneCyan,
    onPrimary = ArenaBackground,
    secondary = PlayerTwoCoral,
    onSecondary = TextPrimary,
    tertiary = GoldStar,
    onTertiary = ArenaBackground,
    background = ArenaBackground,
    onBackground = TextPrimary,
    surface = ArenaSurface,
    onSurface = TextPrimary,
    surfaceVariant = ArenaSurfaceElevated,
    onSurfaceVariant = TextSecondary,
    outline = ArenaStroke,
    error = DangerRed
)

@Composable
fun BlitzDuelTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BlitzDarkColorScheme,
        typography = BlitzTypography,
        content = content
    )
}

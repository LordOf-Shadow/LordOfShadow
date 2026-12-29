package com.lordofshadow.feature.gameplay.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp

private val DarkFantasyColorScheme = darkColorScheme(
    primary = GameColors.AntiqueGold,
    onPrimary = GameColors.DeepBlack,
    secondary = GameColors.ArcaneViolet,
    onSecondary = Color.White,
    background = GameColors.Obsidian,
    onBackground = GameColors.Ivory,
    surface = GameColors.Charcoal,
    onSurface = GameColors.Ivory,
    surfaceVariant = GameColors.SurfaceDark,
    onSurfaceVariant = GameColors.Muted,
    error = GameColors.Crimson
)

private val DarkFantasyShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(GameDimensions.CardRadius)
)

@Composable
fun GameTheme(
    isArabic: Boolean,
    bodyFont: FontFamily = FontFamily.SansSerif,
    displayFont: FontFamily = FontFamily.Serif,
    arabicDisplayFont: FontFamily = bodyFont,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkFantasyColorScheme,
        typography = buildGameTypography(
            isArabic = isArabic,
            bodyFont = bodyFont,
            displayFont = displayFont,
            arabicDisplayFont = arabicDisplayFont
        ),
        shapes = DarkFantasyShapes,
        content = content
    )
}

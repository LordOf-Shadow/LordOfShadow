package com.lordofshadow.feature.gameplay

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object ShadowColors {
    val Obsidian = Color(0xFF17151B)
    val SurfaceDark = Color(0xFF211E28)
    val SurfaceRaised = Color(0xFF2B2635)
    val Gold = Color(0xFFC8A66B)
    val GoldBright = Color(0xFFE3C68B)
    val Violet = Color(0xFF9F6CFF)
    val Crimson = Color(0xFFD64545)
    val Ivory = Color(0xFFF2ECE1)
    val Muted = Color(0xFFB1A8BA)
}

private val ShadowDarkScheme = darkColorScheme(
    primary = ShadowColors.Gold,
    onPrimary = ShadowColors.Obsidian,
    secondary = ShadowColors.Violet,
    onSecondary = Color.White,
    background = Color(0xFF0E0C12),
    onBackground = ShadowColors.Ivory,
    surface = ShadowColors.Obsidian,
    onSurface = ShadowColors.Ivory,
    surfaceVariant = ShadowColors.SurfaceDark,
    onSurfaceVariant = ShadowColors.Muted,
    error = ShadowColors.Crimson
)

private val ShadowShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp)
)

@Composable
fun LordOfShadowTheme(
    isArabic: Boolean = true,
    bodyFont: FontFamily = FontFamily.SansSerif,
    displayFont: FontFamily = FontFamily.Serif,
    content: @Composable () -> Unit
) {
    val titleFamily = if (isArabic) bodyFont else displayFont
    val typography = Typography(
        displaySmall = TextStyle(
            fontFamily = titleFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isArabic) 36.sp else 32.sp,
            letterSpacing = if (isArabic) 0.sp else 2.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = titleFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            letterSpacing = if (isArabic) 0.sp else 1.sp
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 15.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 19.sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            letterSpacing = if (isArabic) 0.sp else 0.7.sp
        )
    )

    MaterialTheme(
        colorScheme = ShadowDarkScheme,
        typography = typography,
        shapes = ShadowShapes,
        content = content
    )
}

package com.lordofshadow.feature.gameplay.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

fun buildGameTypography(
    isArabic: Boolean,
    bodyFont: FontFamily,
    displayFont: FontFamily,
    arabicDisplayFont: FontFamily = displayFont
): Typography {
    val heroFamily = if (isArabic) arabicDisplayFont else displayFont
    return Typography(
        displayLarge = TextStyle(
            fontFamily = heroFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isArabic) 54.sp else 40.sp,
            lineHeight = if (isArabic) 62.sp else 46.sp,
            letterSpacing = if (isArabic) 0.sp else 3.5.sp
        ),
        displaySmall = TextStyle(
            fontFamily = heroFamily,
            fontWeight = FontWeight.Bold,
            fontSize = if (isArabic) 36.sp else 30.sp,
            lineHeight = if (isArabic) 44.sp else 36.sp,
            letterSpacing = if (isArabic) 0.sp else 2.sp
        ),
        headlineSmall = TextStyle(
            fontFamily = heroFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = if (isArabic) 24.sp else 22.sp,
            letterSpacing = if (isArabic) 0.sp else 1.2.sp
        ),
        titleMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.SemiBold,
            fontSize = 16.sp,
            letterSpacing = if (isArabic) 0.sp else 0.4.sp
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 13.5.sp,
            lineHeight = 20.sp
        ),
        labelMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Medium,
            fontSize = 11.5.sp,
            letterSpacing = if (isArabic) 0.sp else 0.9.sp
        )
    )
}

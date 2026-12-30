package com.lordofshadow.feature.gameplay.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lordofshadow.feature.gameplay.R
import com.lordofshadow.feature.gameplay.config.DeveloperConfig
import com.lordofshadow.feature.gameplay.ui.theme.GameColors

@Composable
fun EditionCrestBadge(
    editionLabel: String,
    emblemContent: @Composable () -> Unit,
    glowPulse: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GameColors.MagicalPurple.copy(alpha = 0.25f + glowPulse * 0.16f),
                            GameColors.RoyalGold.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = Offset(size.width / 2f, size.height / 2f),
                        radius = size.minDimension * 0.65f
                    )
                )
            }
            emblemContent()
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = editionLabel,
            color = GameColors.BrightGold,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

/**
 * Right-side royal title crest matching the attached reference image:
 * - Gilded gothic wing crown + glowing faceted purple crystal
 * - Metallic gold "LORD OF SHADOW" & "سيد الظلال"
 * - Ornate purple-crystal divider
 * - Elegant Arabic/localized quotation
 */
@Composable
fun GameTitleIdentity(
    title: String,
    subtitleEn: String,
    quote: String,
    isArabic: Boolean,
    gemPulse: Float,
    logoContent: (@Composable (Modifier) -> Unit)? = null,
    showCrest: Boolean = true,
    modifier: Modifier = Modifier
) {
    val textDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    Column(
        modifier = modifier.widthIn(max = 315.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showCrest && logoContent != null) {
            Box(
                modifier = Modifier
                    .width(236.dp)
                    .height(178.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                GameColors.MagicalPurple.copy(alpha = 0.28f + gemPulse * 0.22f),
                                GameColors.ShadowViolet.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            center = Offset(size.width / 2f, size.height * 0.56f),
                            radius = size.maxDimension * 0.52f
                        )
                    )
                }
                logoContent(Modifier.width(228.dp).height(176.dp))
            }
        } else {
            if (showCrest) {
            // Fallback winged royal crown with central purple crystal
            Box(
                modifier = Modifier
                    .width(196.dp)
                    .height(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val w = size.width
                    val h = size.height
                    val cx = w / 2f
                    val cy = h * 0.56f
                    val leftWing = Path().apply {
                        moveTo(cx - 18f, cy)
                        quadraticTo(cx - 56f, cy - 2f, 12f, h * 0.14f)
                        lineTo(28f, h * 0.68f)
                        quadraticTo(cx - 46f, cy + 16f, cx - 18f, cy + 8f)
                        close()
                    }
                    val rightWing = Path().apply {
                        moveTo(cx + 18f, cy)
                        quadraticTo(cx + 56f, cy - 2f, w - 12f, h * 0.14f)
                        lineTo(w - 28f, h * 0.68f)
                        quadraticTo(cx + 46f, cy + 16f, cx + 18f, cy + 8f)
                        close()
                    }
                    val wingBrush = Brush.verticalGradient(listOf(GameColors.RoyalGold, GameColors.GoldDeep, GameColors.DarkPurple))
                    drawPath(leftWing, brush = wingBrush)
                    drawPath(rightWing, brush = wingBrush)
                    drawPath(leftWing, color = GameColors.BrightGold.copy(alpha = 0.65f), style = Stroke(width = 1.4f))
                    drawPath(rightWing, color = GameColors.BrightGold.copy(alpha = 0.65f), style = Stroke(width = 1.4f))
                }
                Icon(
                    painter = painterResource(id = R.drawable.ic_crystal_emblem),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(34.dp)
                )
            }
            }
            Text(
                text = subtitleEn,
                textAlign = TextAlign.Center,
                maxLines = 1,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = 26.sp,
                    letterSpacing = 1.8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFFFF6D6),
                            GameColors.BrightGold,
                            GameColors.RoyalGold,
                            GameColors.GoldDeep
                        )
                    ),
                    shadow = Shadow(
                        color = GameColors.ShadowViolet.copy(alpha = 0.72f),
                        offset = Offset(0f, 3f),
                        blurRadius = 16f
                    )
                )
            )
        }

        // Localized / Arabic subtitle right beneath ("سيد الظلال")
        if (title != subtitleEn) {
            CompositionLocalProvider(LocalLayoutDirection provides textDir) {
                Text(
                    text = title,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontSize = 31.sp,
                        fontWeight = FontWeight.Bold,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFFFF6D6),
                                GameColors.BrightGold,
                                GameColors.RoyalGold
                            )
                        ),
                        shadow = Shadow(
                            color = Color(0xE6050408),
                            offset = Offset(0f, 4f),
                            blurRadius = 14f
                        )
                    )
                )
            }
        }

        Spacer(Modifier.height(4.dp))
        GoldDivider(
            withVioletGem = true,
            gemPulse = gemPulse,
            height = 16.dp,
            modifier = Modifier.widthIn(max = 240.dp)
        )
        Spacer(Modifier.height(6.dp))

        CompositionLocalProvider(LocalLayoutDirection provides textDir) {
            Text(
                text = quote,
                textAlign = TextAlign.Center,
                color = GameColors.TextWhite.copy(alpha = 0.90f),
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Medium,
                    shadow = Shadow(
                        color = Color(0xF0050408),
                        offset = Offset(0f, 2f),
                        blurRadius = 10f
                    )
                )
            )
        }
    }
}

/**
 * Compact decorative developer badge ("DEVELOPED BY / ALSTATH DEVE") with purple crystal emblem.
 */
@Composable
fun DeveloperCreditBadge(
    glowPulse: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        color = GameColors.DarkPurple.copy(alpha = 0.84f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, GameColors.RoyalGold.copy(alpha = 0.72f + glowPulse * 0.22f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_crystal_emblem),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(22.dp)
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = DeveloperConfig.DEVELOPED_BY_LABEL,
                    color = GameColors.RoyalGold.copy(alpha = 0.85f),
                    fontSize = 7.5.sp,
                    letterSpacing = 1.4.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    text = DeveloperConfig.STUDIO_NAME,
                    color = GameColors.BrightGold,
                    fontSize = 10.5.sp,
                    letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1
                )
            }
        }
    }
}

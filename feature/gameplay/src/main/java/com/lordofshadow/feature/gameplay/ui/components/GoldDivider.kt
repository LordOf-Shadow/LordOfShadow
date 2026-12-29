package com.lordofshadow.feature.gameplay.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lordofshadow.feature.gameplay.ui.theme.GameColors

@Composable
fun GoldDivider(
    modifier: Modifier = Modifier,
    withVioletGem: Boolean = true,
    height: Dp = 18.dp,
    gemPulse: Float = 0.7f
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
    ) {
        val midY = size.height / 2f
        val midX = size.width / 2f
        val halfGap = if (withVioletGem) 24f else 6f

        // Left tapering gold hairline
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, GameColors.AntiqueGold, GameColors.GoldBright),
                startX = 0f,
                endX = (midX - halfGap).coerceAtLeast(1f)
            ),
            start = Offset(0f, midY),
            end = Offset((midX - halfGap).coerceAtLeast(0f), midY),
            strokeWidth = 2f
        )
        // Right tapering gold hairline
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(GameColors.GoldBright, GameColors.AntiqueGold, Color.Transparent),
                startX = (midX + halfGap).coerceAtMost(size.width - 1f),
                endX = size.width
            ),
            start = Offset((midX + halfGap).coerceAtMost(size.width), midY),
            end = Offset(size.width, midY),
            strokeWidth = 2f
        )

        if (withVioletGem) {
            // Subtle purple flourish wings flanking the gem
            val wingPathLeft = Path().apply {
                moveTo(midX - 10f, midY)
                quadraticTo(midX - 28f, midY - 12f, midX - 42f, midY + 1f)
                quadraticTo(midX - 28f, midY + 8f, midX - 10f, midY)
                close()
            }
            val wingPathRight = Path().apply {
                moveTo(midX + 10f, midY)
                quadraticTo(midX + 28f, midY - 12f, midX + 42f, midY + 1f)
                quadraticTo(midX + 28f, midY + 8f, midX + 10f, midY)
                close()
            }
            drawPath(wingPathLeft, color = GameColors.DeepPurple.copy(alpha = 0.55f + gemPulse * 0.25f))
            drawPath(wingPathRight, color = GameColors.DeepPurple.copy(alpha = 0.55f + gemPulse * 0.25f))
            drawPath(wingPathLeft, color = GameColors.VioletBright.copy(alpha = 0.45f), style = Stroke(width = 1.2f))
            drawPath(wingPathRight, color = GameColors.VioletBright.copy(alpha = 0.45f), style = Stroke(width = 1.2f))

            // Arcane halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        GameColors.ArcaneViolet.copy(alpha = 0.48f * gemPulse),
                        Color.Transparent
                    ),
                    center = Offset(midX, midY),
                    radius = 28f
                ),
                radius = 28f,
                center = Offset(midX, midY)
            )
        }

        // Center diamond jewel
        val r = if (withVioletGem) 8.5f else 5f
        val gem = Path().apply {
            moveTo(midX, midY - r)
            lineTo(midX + r, midY)
            lineTo(midX, midY + r)
            lineTo(midX - r, midY)
            close()
        }
        drawPath(gem, color = if (withVioletGem) GameColors.ArcaneViolet else GameColors.GoldBright)
        drawPath(gem, color = GameColors.RoyalGoldLight, style = Stroke(width = 1.5f))
        if (withVioletGem) {
            drawCircle(color = GameColors.Ivory.copy(alpha = 0.85f), radius = 2.4f, center = Offset(midX, midY))
        }
    }
}

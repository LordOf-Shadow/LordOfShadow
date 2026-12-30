package com.lordofshadow.feature.gameplay.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lordofshadow.feature.gameplay.R
import com.lordofshadow.feature.gameplay.ui.mainmenu.MenuMotion
import com.lordofshadow.feature.gameplay.ui.theme.GameColors
import com.lordofshadow.feature.gameplay.ui.theme.GameDimensions

enum class FantasyButtonStyle {
    PRIMARY_HERO,
    SECONDARY_OBSIDIAN
}

@Composable
fun FantasyButton(
    text: String,
    @DrawableRes iconRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: FantasyButtonStyle = FantasyButtonStyle.SECONDARY_OBSIDIAN,
    glowPulse: Float = 0.65f,
    energySweep: Float = 0.5f,
    showArrow: Boolean = true,
    enabled: Boolean = true,
    height: Dp = if (style == FantasyButtonStyle.PRIMARY_HERO) {
        GameDimensions.MenuPrimaryButtonHeight
    } else {
        GameDimensions.MenuSecondaryButtonHeight
    },
    testTag: String = ""
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.96f else 1f,
        animationSpec = tween(durationMillis = MenuMotion.BUTTON_PRESS_MS, easing = MenuMotion.EaseGentle),
        label = "fantasy_btn_scale"
    )
    val isPrimary = style == FantasyButtonStyle.PRIMARY_HERO

    Box(
        modifier = modifier
            .widthIn(min = 210.dp)
            .height(height)
            .scale(scale)
            .alpha(if (enabled) 1f else 0.45f)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val tipX = 16f
            val cornerR = h * 0.42f

            // Ornate gothic pointed banner frame matching the reference image
            val outer = Path().apply {
                moveTo(0f, h / 2f)
                quadraticTo(tipX * 0.65f, h * 0.22f, tipX + cornerR * 0.40f, 3f)
                lineTo(w - tipX - cornerR * 0.40f, 3f)
                quadraticTo(w - tipX * 0.65f, h * 0.22f, w, h / 2f)
                quadraticTo(w - tipX * 0.65f, h * 0.78f, w - tipX - cornerR * 0.40f, h - 3f)
                lineTo(tipX + cornerR * 0.40f, h - 3f)
                quadraticTo(tipX * 0.65f, h * 0.78f, 0f, h / 2f)
                close()
            }

            if (isPrimary) {
                // Radiant violet + gold energy aura behind the Start Game hero button
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GameColors.MagicalPurple.copy(alpha = 0.34f + glowPulse * 0.20f),
                            GameColors.ShadowViolet.copy(alpha = 0.14f),
                            Color.Transparent
                        ),
                        center = Offset(w / 2f, h / 2f),
                        radius = w * 0.62f
                    ),
                    topLeft = Offset(-w * 0.12f, -h * 0.35f),
                    size = Size(w * 1.24f, h * 1.70f)
                )

                // Dark royal purple velvet glass interior
                drawPath(
                    path = outer,
                    brush = Brush.verticalGradient(
                        colors = if (pressed) {
                            listOf(GameColors.ShadowViolet.copy(alpha = 0.85f), GameColors.DarkPurple)
                        } else {
                            listOf(Color(0xE8321456), Color(0xEC160D25), Color(0xF025103F))
                        }
                    )
                )

                // Traveling purple/gold frame energy sweep
                val sweepX = w * energySweep
                drawPath(
                    path = outer,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            GameColors.RoyalGold,
                            GameColors.MagicalPurple,
                            GameColors.BrightGold,
                            GameColors.MagicalPurple,
                            GameColors.RoyalGold
                        ),
                        startX = (sweepX - w * 0.45f),
                        endX = (sweepX + w * 0.45f)
                    ),
                    style = Stroke(width = 3.1f)
                )

                // Inner fine gold accent border
                drawPath(
                    path = outer,
                    color = GameColors.BrightGold.copy(alpha = 0.55f + glowPulse * 0.25f),
                    style = Stroke(width = 1.2f)
                )

                // Crown jewel tips on left & right points
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(GameColors.TextWhite, GameColors.MagicalPurple, Color.Transparent),
                        center = Offset(5f, h / 2f),
                        radius = 12f
                    ),
                    radius = 12f,
                    center = Offset(5f, h / 2f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(GameColors.TextWhite, GameColors.MagicalPurple, Color.Transparent),
                        center = Offset(w - 5f, h / 2f),
                        radius = 12f
                    ),
                    radius = 12f,
                    center = Offset(w - 5f, h / 2f)
                )
            } else {
                // Dark translucent obsidian glass fill
                drawPath(
                    path = outer,
                    brush = Brush.verticalGradient(
                        colors = if (pressed) {
                            listOf(GameColors.ShadowViolet.copy(alpha = 0.52f), GameColors.DarkPurple.copy(alpha = 0.94f))
                        } else {
                            listOf(Color(0xD6181224), Color(0xE20B0813))
                        }
                    )
                )

                // Ornate gold border with violet glow highlight when pressed
                drawPath(
                    path = outer,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            GameColors.RoyalGold.copy(alpha = if (pressed) 1f else 0.78f),
                            if (pressed) GameColors.MagicalPurple else GameColors.BrightGold.copy(alpha = 0.72f),
                            GameColors.RoyalGold.copy(alpha = if (pressed) 1f else 0.78f)
                        )
                    ),
                    style = Stroke(width = if (pressed) 2.6f else 1.9f)
                )

                // Side gold diamond rivets
                drawCircle(color = GameColors.BrightGold, radius = 3.0f, center = Offset(8f, h / 2f))
                drawCircle(color = GameColors.BrightGold, radius = 3.0f, center = Offset(w - 8f, h / 2f))

                // Crisp top inner metallic bevel highlight
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(Color.Transparent, GameColors.BrightGold.copy(alpha = 0.40f), Color.Transparent)
                    ),
                    start = Offset(tipX + cornerR * 0.55f, 5.5f),
                    end = Offset(w - tipX - cornerR * 0.55f, 5.5f),
                    strokeWidth = 1.2f
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // Leading unique icon
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = if (isPrimary) GameColors.BrightGold else GameColors.RoyalGold,
                modifier = Modifier.size(if (isPrimary) 24.dp else 20.dp)
            )
            Spacer(Modifier.width(10.dp))
            // Label centered cleanly with strong legibility
            Text(
                text = text,
                color = if (isPrimary) GameColors.BrightGold else GameColors.TextWhite,
                fontSize = if (isPrimary) 16.5.sp else 14.5.sp,
                fontWeight = if (isPrimary) FontWeight.ExtraBold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (showArrow) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_chevron),
                    contentDescription = null,
                    tint = if (isPrimary) GameColors.BrightGold else GameColors.RoyalGold.copy(alpha = 0.85f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

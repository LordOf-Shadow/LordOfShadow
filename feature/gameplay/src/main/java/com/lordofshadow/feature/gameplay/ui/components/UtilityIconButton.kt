package com.lordofshadow.feature.gameplay.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.lordofshadow.feature.gameplay.ui.mainmenu.MenuMotion
import com.lordofshadow.feature.gameplay.ui.theme.GameColors
import com.lordofshadow.feature.gameplay.ui.theme.GameDimensions

@Composable
fun UtilityIconButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = true,
    showBadge: Boolean = false,
    tint: Color = if (active) GameColors.BrightGold else GameColors.Muted,
    borderColor: Color = if (active) GameColors.RoyalGold.copy(alpha = 0.80f) else GameColors.Muted.copy(alpha = 0.42f),
    testTag: String = ""
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = MenuMotion.BUTTON_PRESS_MS, easing = MenuMotion.EaseGentle),
        label = "utility_icon_scale"
    )

    Box(modifier = modifier) {
        Surface(
            shape = CircleShape,
            color = Color(0xCC0D0916),
            border = BorderStroke(1.6.dp, if (pressed) GameColors.BrightGold else borderColor),
            modifier = Modifier
                .size(GameDimensions.UtilityButtonSize)
                .scale(scale)
                .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.background(
                    if (pressed) {
                        Brush.radialGradient(listOf(GameColors.ShadowViolet.copy(alpha = 0.55f), Color.Transparent))
                    } else {
                        Brush.radialGradient(listOf(GameColors.DarkPurple.copy(alpha = 0.45f), Color.Transparent))
                    }
                )
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = contentDescription,
                    tint = tint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Subtle red notification indicator shown strictly when there is an unread notification
        if (showBadge) {
            Surface(
                color = GameColors.Crimson,
                shape = CircleShape,
                border = BorderStroke(1.2.dp, GameColors.DeepBlack),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-3).dp, y = 3.dp)
                    .size(11.dp)
            ) {}
        }
    }
}

@Composable
fun SocialBrandButton(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    brandBrush: Brush,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.92f else 1f,
        animationSpec = tween(durationMillis = MenuMotion.BUTTON_PRESS_MS, easing = MenuMotion.EaseGentle),
        label = "social_icon_scale"
    )

    // Outer 48dp minimum touch target with golden fantasy ring framing the colorful brand badge
    Box(
        modifier = modifier
            .size(GameDimensions.SocialButtonSize)
            .scale(scale)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = CircleShape,
            color = GameColors.DeepBlack.copy(alpha = 0.85f),
            border = BorderStroke(1.5.dp, if (pressed) GameColors.BrightGold else GameColors.RoyalGold.copy(alpha = 0.82f)),
            modifier = Modifier.size(40.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .background(brandBrush, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = contentDescription,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

package com.lordofshadow.feature.gameplay.ui.hud

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lordofshadow.core.graphics.ShadowMiniMap
import com.lordofshadow.core.graphics.gl.RenderTelemetry
import com.lordofshadow.core.input.MoveInput
import com.lordofshadow.core.input.TouchInputMapper
import com.lordofshadow.feature.gameplay.R
import com.lordofshadow.feature.gameplay.UiStrings
import com.lordofshadow.feature.gameplay.ui.theme.GameColors
import com.lordofshadow.game.gameplay.WorldState
import kotlin.math.roundToInt
import kotlin.math.sqrt

/**
 * AAA Dark-Fantasy Third-Person Gameplay HUD matching the target screenshot:
 * - Top-Left: circular Adam portrait, Lv badge, HP & MP bars, main quest tracker
 * - Top-Right: currency pills, settings gear, circular compass mini-map
 * - Bottom-Left: ornate gold virtual joystick + Block / Dodge / Stealth buttons
 * - Bottom-Right: Potion + Shadow Strike + Shadow Dash + large primary Attack sword button
 */
@Composable
fun GameplayHud(
    strings: UiStrings,
    isArabic: Boolean,
    world: WorldState,
    cameraYawRadians: Float,
    telemetry: RenderTelemetry,
    portraitContent: @Composable () -> Unit,
    onMoveInput: (MoveInput) -> Unit,
    onInteract: () -> Unit,
    onDistract: () -> Unit,
    onParry: () -> Unit,
    onStrike: () -> Unit,
    onDash: () -> Unit,
    onShadowStrike: () -> Unit,
    onShadowSense: () -> Unit,
    onUsePotion: () -> Unit,
    onToggleStealth: () -> Unit,
    onJump: () -> Unit = {},
    onPause: () -> Unit,
    hudButtonScale: Float = 1f,
    hudButtonOpacity: Float = 1f,
    joystickSize: Float = 1f,
    joystickSensitivity: Float = 1f,
    vibrationEnabled: Boolean = true,
    subtitlesEnabled: Boolean = true,
    showAttackBtn: Boolean = true,
    showDodgeBtn: Boolean = true,
    showBlockBtn: Boolean = true,
    showShadowBtn: Boolean = true,
    showInteractBtn: Boolean = true,
    showJumpBtn: Boolean = true
) {
    val haptics = LocalHapticFeedback.current
    val safeScale = hudButtonScale.coerceIn(0.75f, 1.3f)
    val safeOpacity = hudButtonOpacity.coerceIn(0.35f, 1f)
    val triggerHaptic: (HapticFeedbackType) -> Unit = { type ->
        if (vibrationEnabled) {
            haptics.performHapticFeedback(type)
        }
    }
    val activeBoss = world.guards.firstOrNull { it.isBoss && it.alive && world.bossEncounterActive }
    val layoutDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    // Fixed physical LTR coordinate frame for ergonomic thumb clusters
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            // Subtle screen feedback tints (hit damage / parry flash / shadow cloak)
            if (world.player.hitFlashTimer > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color.Transparent, Color(0x66D92434))
                            )
                        )
                )
            }
            if (world.player.parrySuccessFlash > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(GameColors.RoyalGoldLight.copy(alpha = (world.player.parrySuccessFlash / 0.45f) * 0.16f))
                )
            }

            // ── TOP-LEFT: Adam Portrait + Level + HP/MP Bars + Quest Panel ──
            Column(
                modifier = Modifier.align(Alignment.TopStart),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Ornate circular portrait frame
                    Box(
                        modifier = Modifier
                            .size(66.dp)
                            .clip(CircleShape)
                            .background(GameColors.Obsidian)
                            .border(2.5.dp, GameColors.AntiqueGold, CircleShape)
                            .padding(2.dp)
                            .clip(CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        portraitContent()
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = if (isArabic) "آدم" else "Adam",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = GameColors.Ivory
                            )
                            Surface(
                                color = GameColors.Obsidian.copy(alpha = 0.78f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, GameColors.AntiqueGold.copy(alpha = 0.65f))
                            ) {
                                Text(
                                    text = "Lv. ${world.player.level}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = GameColors.RoyalGoldLight,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        // Crimson Health Bar
                        StatBar(
                            ratio = (world.player.health / world.player.maxHealth).coerceIn(0f, 1f),
                            label = "${world.player.health.toInt()} / ${world.player.maxHealth.toInt()}",
                            fillStart = Color(0xFFB81E2B),
                            fillEnd = Color(0xFFE8424F),
                            iconRes = R.drawable.ic_health,
                            width = 172.dp,
                            height = 20.dp
                        )
                        // Royal Blue / Violet Mana Bar
                        StatBar(
                            ratio = (world.player.energy / world.player.maxEnergy).coerceIn(0f, 1f),
                            label = "${world.player.energy.toInt()} / ${world.player.maxEnergy.toInt()}",
                            fillStart = Color(0xFF2855C9),
                            fillEnd = Color(0xFF7B57FF),
                            iconRes = R.drawable.ic_mana,
                            width = 158.dp,
                            height = 18.dp
                        )
                    }
                }

                // Main Quest Card (honors subtitlesEnabled toggle)
                if (subtitlesEnabled) {
                    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                        Surface(
                            color = GameColors.Obsidian.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, GameColors.AntiqueGold.copy(alpha = 0.45f)),
                            modifier = Modifier.widthIn(min = 210.dp, max = 265.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .border(1.5.dp, GameColors.AntiqueGold, CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("!", color = GameColors.RoyalGoldLight, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                Column {
                                    Text(
                                        text = if (isArabic) "المهمة الرئيسية" else "Main Quest",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = GameColors.RoyalGoldLight
                                    )
                                    Text(
                                        text = world.objectiveText,
                                        fontSize = 10.5.sp,
                                        color = GameColors.Ivory.copy(alpha = 0.92f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ── TOP-CENTER: Boss Health Bar (or subtle performance readout) ──
            Column(
                modifier = Modifier.align(Alignment.TopCenter),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (activeBoss != null) {
                    Surface(
                        color = GameColors.Obsidian.copy(alpha = 0.88f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, GameColors.Crimson.copy(alpha = 0.78f)),
                        modifier = Modifier.width(290.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(activeBoss.name, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = GameColors.RoyalGoldLight)
                                Text("${activeBoss.health.toInt()}/${activeBoss.maxHealth.toInt()}", fontSize = 10.5.sp, color = GameColors.Silver)
                            }
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF2B1218))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth((activeBoss.health / activeBoss.maxHealth).coerceIn(0f, 1f))
                                        .background(Brush.horizontalGradient(listOf(Color(0xFFB31A26), Color(0xFFFF4A57))))
                                )
                            }
                        }
                    }
                } else if (telemetry.fps > 1f) {
                    Surface(
                        color = GameColors.Obsidian.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = "${telemetry.fps.roundToInt()} FPS • ${telemetry.frameTimeMs.roundToInt()}ms • GLB:${telemetry.loadedGlbCount}",
                            fontSize = 9.5.sp,
                            color = GameColors.Silver.copy(alpha = 0.82f),
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = world.checkpointFlashTimer > 0f, enter = fadeIn(), exit = fadeOut()) {
                    Surface(
                        color = GameColors.ArcaneViolet.copy(alpha = 0.30f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, GameColors.VioletBright)
                    ) {
                        Text(
                            text = strings.checkpointSaved,
                            fontSize = 11.sp,
                            color = GameColors.Ivory,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // ── TOP-RIGHT: Currency Pills + Settings Gear + Circular Compass Mini-Map ──
            Column(
                modifier = Modifier.align(Alignment.TopEnd),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    CurrencyPill(amount = world.player.gold.toString(), dotColor = GameColors.RoyalGoldLight)
                    CurrencyPill(amount = world.player.shadowShards.toString(), dotColor = GameColors.VioletBright)
                    Surface(
                        shape = CircleShape,
                        color = GameColors.Obsidian.copy(alpha = 0.82f),
                        border = BorderStroke(1.5.dp, GameColors.AntiqueGold.copy(alpha = 0.72f)),
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable {
                                triggerHaptic(HapticFeedbackType.TextHandleMove)
                                onPause()
                            }
                            .testTag("pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_settings),
                                contentDescription = strings.paused,
                                tint = GameColors.RoyalGoldLight,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
                ShadowMiniMap(world = world, cameraYawRadians = cameraYawRadians)
            }

            // ── BOTTOM-CENTER: Dialogue Subtitle Bar ──
            AnimatedVisibility(
                visible = world.dialogue != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 10.dp)
            ) {
                world.dialogue?.let { cue ->
                    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                        Surface(
                            color = GameColors.Obsidian.copy(alpha = 0.86f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GameColors.AntiqueGold.copy(alpha = 0.45f)),
                            modifier = Modifier.widthIn(max = 360.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(cue.speaker, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = GameColors.RoyalGoldLight)
                                Text(cue.text, fontSize = 11.5.sp, color = GameColors.Ivory, textAlign = TextAlign.Center, maxLines = 2)
                            }
                        }
                    }
                }
            }

            // ── BOTTOM-LEFT: Ornate Gold Joystick + Block / Dodge / Stealth ──
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 4.dp, bottom = 2.dp)
                    .graphicsLayer {
                        alpha = safeOpacity
                        scaleX = safeScale
                        scaleY = safeScale
                        transformOrigin = TransformOrigin(0f, 1f)
                    },
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OrnateVirtualJoystick(
                    onInputChanged = onMoveInput,
                    sizeScale = joystickSize,
                    sensitivity = joystickSensitivity,
                    modifier = Modifier.testTag("virtual_joystick")
                )

                Row(
                    modifier = Modifier.padding(bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    if (showBlockBtn) {
                        HudCircleButton(
                            iconRes = R.drawable.ic_block,
                            label = strings.parry,
                            active = world.player.parryCooldown <= 0f,
                            cooldownRatio = (world.player.parryCooldown / 0.65f).coerceIn(0f, 1f),
                            ringColor = GameColors.AntiqueGold,
                            size = 50.dp,
                            testTag = "parry_button",
                            onClick = {
                                triggerHaptic(HapticFeedbackType.TextHandleMove)
                                onParry()
                            }
                        )
                    }
                    if (showDodgeBtn) {
                        HudCircleButton(
                            iconRes = R.drawable.ic_dodge,
                            label = strings.dodge,
                            active = world.player.dashCooldown <= 0f,
                            cooldownRatio = (world.player.dashCooldown / 1.05f).coerceIn(0f, 1f),
                            ringColor = GameColors.AntiqueGold,
                            size = 50.dp,
                            testTag = "dodge_button",
                            onClick = {
                                triggerHaptic(HapticFeedbackType.TextHandleMove)
                                onDash()
                            }
                        )
                    }
                    HudCircleButton(
                        iconRes = R.drawable.ic_stealth,
                        label = if (world.player.isCrouching) strings.hidden else strings.stealth,
                        active = true,
                        highlighted = world.player.isCrouching,
                        ringColor = if (world.player.isCrouching) GameColors.VioletBright else GameColors.AntiqueGold,
                        size = 50.dp,
                        testTag = "stealth_button",
                        onClick = {
                            triggerHaptic(HapticFeedbackType.TextHandleMove)
                            onToggleStealth()
                        }
                    )
                }
            }

            // ── BOTTOM-RIGHT: Interact Prompt + Potion + Shadow Skills + Primary Attack ──
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 4.dp, bottom = 2.dp)
                    .graphicsLayer {
                        alpha = safeOpacity
                        scaleX = safeScale
                        scaleY = safeScale
                        transformOrigin = TransformOrigin(1f, 1f)
                    },
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (showInteractBtn) {
                    AnimatedVisibility(visible = world.interactPrompt != null, enter = fadeIn(), exit = fadeOut()) {
                        world.interactPrompt?.let { prompt ->
                            val lblLower = prompt.label.lowercase()
                            val shrineResId = when {
                                "root" in lblLower || "الجذور" in prompt.label ->
                                    androidx.compose.ui.platform.LocalContext.current.resources.getIdentifier("img_shrine_root", "drawable", androidx.compose.ui.platform.LocalContext.current.packageName)
                                "mist" in lblLower || "الضباب" in prompt.label ->
                                    androidx.compose.ui.platform.LocalContext.current.resources.getIdentifier("img_shrine_mist", "drawable", androidx.compose.ui.platform.LocalContext.current.packageName)
                                "moon" in lblLower || "القمر" in prompt.label ->
                                    androidx.compose.ui.platform.LocalContext.current.resources.getIdentifier("img_shrine_moon", "drawable", androidx.compose.ui.platform.LocalContext.current.packageName)
                                else -> 0
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (shrineResId != 0) {
                                    androidx.compose.foundation.Image(
                                        painter = painterResource(id = shrineResId),
                                        contentDescription = prompt.label,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, GameColors.AntiqueGold.copy(alpha = 0.8f), RoundedCornerShape(10.dp))
                                    )
                                }
                                Button(
                                    onClick = {
                                        triggerHaptic(HapticFeedbackType.LongPress)
                                        onInteract()
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GameColors.AntiqueGold,
                                        contentColor = GameColors.Obsidian
                                    ),
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("interact_button")
                                ) {
                                    Text(prompt.label, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                // Upper tactical arc: Jump + Shadow Sense + Shadow Dash + Potion
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showJumpBtn) {
                        HudCircleButton(
                            iconRes = R.drawable.ic_set_jump,
                            label = if (isArabic) "قفز" else "Jump",
                            active = world.player.jumpCooldown <= 0f,
                            cooldownRatio = (world.player.jumpCooldown / 0.58f).coerceIn(0f, 1f),
                            ringColor = GameColors.AntiqueGold,
                            size = 48.dp,
                            testTag = "jump_button",
                            onClick = {
                                triggerHaptic(HapticFeedbackType.TextHandleMove)
                                onJump()
                            }
                        )
                    }
                    HudCircleButton(
                        iconRes = R.drawable.ic_compass,
                        label = if (isArabic) "كشف" else "Sense",
                        active = world.player.shadowSenseCooldown <= 0f,
                        cooldownRatio = (world.player.shadowSenseCooldown / 7.5f).coerceIn(0f, 1f),
                        ringColor = GameColors.VioletBright,
                        size = 48.dp,
                        testTag = "sense_button",
                        onClick = {
                            triggerHaptic(HapticFeedbackType.TextHandleMove)
                            onShadowSense()
                        }
                    )
                    HudCircleButton(
                        iconRes = R.drawable.ic_shadow_dash,
                        label = strings.dash,
                        active = world.player.dashCooldown <= 0f,
                        cooldownRatio = (world.player.dashCooldown / 1.05f).coerceIn(0f, 1f),
                        ringColor = GameColors.VioletBright,
                        glowFill = Color(0x554F1C8A),
                        size = 54.dp,
                        testTag = "dash_button",
                        onClick = {
                            triggerHaptic(HapticFeedbackType.TextHandleMove)
                            onDash()
                        }
                    )
                    // Ruby Potion with count badge
                    Box(contentAlignment = Alignment.BottomEnd) {
                        HudCircleButton(
                            iconRes = R.drawable.ic_potion,
                            label = null,
                            active = world.player.potions > 0 && world.player.potionCooldown <= 0f,
                            ringColor = GameColors.AntiqueGold,
                            glowFill = Color(0x448C1422),
                            size = 54.dp,
                            testTag = "potion_button",
                            onClick = {
                                triggerHaptic(HapticFeedbackType.TextHandleMove)
                                onUsePotion()
                            }
                        )
                        Surface(
                            color = GameColors.Obsidian,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, GameColors.AntiqueGold),
                            modifier = Modifier.offset(x = (-2).dp, y = (-2).dp)
                        ) {
                            Text(
                                text = "${world.player.potions}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = GameColors.Ivory,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                // Bottom main action pair: Shadow Strike + Large Ornate Attack Sword
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showShadowBtn) {
                        HudCircleButton(
                            iconRes = R.drawable.ic_shadow_strike,
                            label = null,
                            active = world.player.shadowStrikeCooldown <= 0f && world.player.energy >= 30f,
                            cooldownRatio = (world.player.shadowStrikeCooldown / 4.2f).coerceIn(0f, 1f),
                            ringColor = GameColors.VioletBright,
                            glowFill = Color(0x665B1BA6),
                            size = 62.dp,
                            testTag = "shadow_strike_button",
                            onClick = {
                                triggerHaptic(HapticFeedbackType.LongPress)
                                onShadowStrike()
                            }
                        )
                    }
                    // Primary Ornate Gold-Rimmed Attack Button
                    if (showAttackBtn) Box(
                        modifier = Modifier
                            .size(82.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color(0xFF4B1E78), Color(0xFF1A1026))
                                )
                            )
                            .border(3.dp, GameColors.AntiqueGold, CircleShape)
                            .clickable {
                                triggerHaptic(HapticFeedbackType.LongPress)
                                onStrike()
                            }
                            .testTag("strike_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(70.dp)
                                .border(1.dp, GameColors.VioletBright.copy(alpha = 0.65f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                painter = painterResource(id = R.drawable.ic_attack),
                                contentDescription = strings.strike,
                                tint = Color.Unspecified,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatBar(
    ratio: Float,
    label: String,
    fillStart: Color,
    fillEnd: Color,
    @DrawableRes iconRes: Int,
    width: Dp,
    height: Dp
) {
    Box(
        modifier = Modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(4.dp))
            .background(Color(0xDD110E16))
            .border(1.dp, GameColors.AntiqueGold.copy(alpha = 0.72f), RoundedCornerShape(4.dp)),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(ratio.coerceIn(0f, 1f))
                .align(Alignment.CenterStart)
                .background(Brush.horizontalGradient(listOf(fillStart, fillEnd)))
        )
        Text(
            text = label,
            fontSize = 10.sp,
            lineHeight = 11.sp,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            style = androidx.compose.ui.text.TextStyle(
                platformStyle = androidx.compose.ui.text.PlatformTextStyle(includeFontPadding = false)
            )
        )
    }
}

@Composable
private fun CurrencyPill(amount: String, dotColor: Color) {
    Surface(
        color = GameColors.Obsidian.copy(alpha = 0.80f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, GameColors.AntiqueGold.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = amount,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = GameColors.Ivory
            )
        }
    }
}

@Composable
private fun HudCircleButton(
    @DrawableRes iconRes: Int,
    label: String?,
    active: Boolean,
    highlighted: Boolean = false,
    cooldownRatio: Float = 0f,
    ringColor: Color = GameColors.AntiqueGold,
    glowFill: Color = GameColors.Obsidian.copy(alpha = 0.82f),
    size: Dp = 50.dp,
    testTag: String,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape)
                .background(if (highlighted) GameColors.ArcaneViolet.copy(alpha = 0.42f) else glowFill)
                .border(
                    width = if (highlighted) 2.5.dp else 1.8.dp,
                    color = if (active) ringColor else GameColors.Muted.copy(alpha = 0.35f),
                    shape = CircleShape
                )
                .clickable(onClick = onClick)
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = label,
                tint = Color.Unspecified,
                modifier = Modifier.size(size * 0.54f)
            )
            if (cooldownRatio > 0.01f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = Color(0xAA08060D),
                        startAngle = -90f,
                        sweepAngle = cooldownRatio * 360f,
                        useCenter = true
                    )
                    drawArc(
                        color = ringColor.copy(alpha = 0.9f),
                        startAngle = -90f,
                        sweepAngle = (1f - cooldownRatio) * 360f,
                        useCenter = false,
                        style = Stroke(width = 3f, cap = StrokeCap.Round)
                    )
                }
            }
        }
        if (label != null) {
            Spacer(Modifier.height(2.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = if (active) GameColors.Ivory else GameColors.Muted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OrnateVirtualJoystick(
    onInputChanged: (MoveInput) -> Unit,
    sizeScale: Float = 1f,
    sensitivity: Float = 1f,
    modifier: Modifier = Modifier
) {
    val safeSizeScale = sizeScale.coerceIn(0.75f, 1.35f)
    val safeSensitivity = sensitivity.coerceIn(0.5f, 1.8f)
    val maxRadius = 64f * safeSizeScale
    var knobX by remember { mutableFloatStateOf(0f) }
    var knobY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .size((124f * safeSizeScale).dp)
            .clip(CircleShape)
            .background(Color(0x990D0A14))
            .pointerInput(safeSizeScale, safeSensitivity) {
                detectDragGestures(
                    onDragEnd = {
                        knobX = 0f; knobY = 0f
                        onInputChanged(MoveInput.Zero)
                    },
                    onDragCancel = {
                        knobX = 0f; knobY = 0f
                        onInputChanged(MoveInput.Zero)
                    },
                    onDrag = { _, dragAmount ->
                        val nx = knobX + dragAmount.x * safeSensitivity
                        val ny = knobY + dragAmount.y * safeSensitivity
                        val dist = sqrt(nx * nx + ny * ny)
                        if (dist > maxRadius) {
                            val s = maxRadius / dist
                            knobX = nx * s
                            knobY = ny * s
                        } else {
                            knobX = nx
                            knobY = ny
                        }
                        onInputChanged(TouchInputMapper.normalizeStick(knobX, knobY, maxRadius))
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = Offset(size.width * 0.5f, size.height * 0.5f)
            val r = size.minDimension * 0.46f
            drawCircle(color = GameColors.AntiqueGold.copy(alpha = 0.85f), radius = r, center = c, style = Stroke(width = 3.2f))
            drawCircle(color = GameColors.AntiqueGold.copy(alpha = 0.28f), radius = r * 0.78f, center = c, style = Stroke(width = 1.5f))
            // Cardinal golden arrows (N, S, E, W)
            val tri = 7f
            val dist = r * 0.84f
            val dirs = listOf(Offset(0f, -1f), Offset(0f, 1f), Offset(-1f, 0f), Offset(1f, 0f))
            for (d in dirs) {
                val tip = Offset(c.x + d.x * (dist + tri), c.y + d.y * (dist + tri))
                val p1 = Offset(c.x + d.x * dist - d.y * tri * 0.75f, c.y + d.y * dist + d.x * tri * 0.75f)
                val p2 = Offset(c.x + d.x * dist + d.y * tri * 0.75f, c.y + d.y * dist - d.x * tri * 0.75f)
                val path = Path().apply { moveTo(tip.x, tip.y); lineTo(p1.x, p1.y); lineTo(p2.x, p2.y); close() }
                drawPath(path, color = GameColors.RoyalGoldLight)
            }
        }
        Box(
            modifier = Modifier
                .offset { IntOffset(knobX.roundToInt(), knobY.roundToInt()) }
                .size(48.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFFC59B52), Color(0xFF6B4F23))
                    )
                )
                .border(2.dp, GameColors.RoyalGoldLight.copy(alpha = 0.85f), CircleShape)
        )
    }
}

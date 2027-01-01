package com.lordofshadow.feature.gameplay.ui.pause

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lordofshadow.core.common.GameLanguage
import com.lordofshadow.feature.gameplay.R
import com.lordofshadow.feature.gameplay.UiStrings
import com.lordofshadow.feature.gameplay.ui.theme.GameColors
import com.lordofshadow.game.gameplay.GameRegion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class PauseButtonVariant {
    PRIMARY_GOLD,
    SECONDARY_VIOLET,
    DANGER_CRIMSON
}

@Composable
fun PauseMenuOverlay(
    strings: UiStrings,
    region: GameRegion,
    language: GameLanguage = GameLanguage.AR,
    reducedMotion: Boolean = false,
    onResume: () -> Unit,
    onOpenCodex: () -> Unit,
    onOpenShop: (() -> Unit)? = null,
    onOpenHudEditor: (() -> Unit)? = null,
    onOpenSettings: () -> Unit,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit
) {
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }

    val cardScale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.92f,
        animationSpec = if (reducedMotion) tween(120) else spring(dampingRatio = 0.78f, stiffness = 360f),
        label = "pause_card_scale"
    )
    val cardAlpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = if (reducedMotion) 120 else 240, easing = FastOutSlowInEasing),
        label = "pause_card_alpha"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "pause_ambient")
    val wispPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pause_wisp_phase"
    )
    val gemPulse by infiniteTransition.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pause_gem_pulse"
    )

    val activeWisp = if (reducedMotion) 0.4f else wispPhase
    val activePulse = if (reducedMotion) 0.88f else gemPulse
    val regionLabel = region.title(language)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        GameColors.PauseScrimCenter.copy(alpha = 0.56f),
                        GameColors.PauseScrimEdge.copy(alpha = 0.72f)
                    ),
                    radius = 1200f
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .widthIn(max = 312.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                        alpha = cardAlpha
                    },
                contentAlignment = Alignment.Center
            ) {
                // Full-frame carved gothic canvas: wisps, obsidian stone, bevel frame, finials & gems
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawVioletShadowWisps(activeWisp, activePulse)
                    drawGothicStonePanel(activePulse)
                }

                // Inner content column aligned inside the gothic bevel borders
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Region plaque label sitting inside the top gothic arch crest
                    Text(
                        text = regionLabel,
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 11.5.sp,
                            letterSpacing = 0.5.sp,
                            shadow = androidx.compose.ui.graphics.Shadow(
                                color = GameColors.PauseTitleShadow,
                                offset = Offset(0f, 2f),
                                blurRadius = 6f
                            ),
                            textDirection = TextDirection.ContentOrRtl
                        ),
                        color = GameColors.Ivory.copy(alpha = 0.90f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .offset(y = (-2).dp)
                            .testTag("pause_region_label")
                    )

                    Spacer(Modifier.height(6.dp))

                    // Compact luminous "إيقاف مؤقت" title
                    Text(
                        text = strings.paused,
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp,
                            lineHeight = 26.sp,
                            letterSpacing = 0.4.sp,
                            shadow = androidx.compose.ui.graphics.Shadow(
                                color = GameColors.PauseTitleShadow,
                                offset = Offset(0f, 3f),
                                blurRadius = 10f
                            ),
                            textDirection = TextDirection.ContentOrRtl
                        ),
                        color = GameColors.Ivory,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("pause_title")
                    )

                    Spacer(Modifier.height(4.dp))

                    // Glowing violet diamond divider
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .height(12.dp)
                    ) {
                        drawGlowingVioletDivider(activePulse)
                    }

                    Spacer(Modifier.height(8.dp))

                    // Compact ornate pointed gothic ribbon buttons (48dp min touch height)
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        PauseRibbonButton(
                            label = strings.resume,
                            iconRes = R.drawable.ic_pause_play,
                            variant = PauseButtonVariant.PRIMARY_GOLD,
                            pulse = activePulse,
                            testTag = "resume_button",
                            onClick = onResume
                        )
                        PauseRibbonButton(
                            label = strings.codex,
                            iconRes = R.drawable.ic_set_settings,
                            variant = PauseButtonVariant.SECONDARY_VIOLET,
                            pulse = activePulse,
                            testTag = "pause_codex_button",
                            onClick = onOpenCodex
                        )
                        if (onOpenShop != null) {
                            PauseRibbonButton(
                                label = if (language == GameLanguage.AR) "متجر الأسلحة" else "Weapon Shop",
                                iconRes = R.drawable.ic_ws_shop,
                                variant = PauseButtonVariant.SECONDARY_VIOLET,
                                pulse = activePulse,
                                testTag = "pause_shop_button",
                                onClick = onOpenShop
                            )
                        }
                        if (onOpenHudEditor != null) {
                            PauseRibbonButton(
                                label = if (language == GameLanguage.AR) "تخصيص الأزرار" else "Customize HUD",
                                iconRes = R.drawable.ic_set_joystick,
                                variant = PauseButtonVariant.SECONDARY_VIOLET,
                                pulse = activePulse,
                                testTag = "pause_hud_editor_button",
                                onClick = onOpenHudEditor
                            )
                        }
                        PauseRibbonButton(
                            label = strings.settings,
                            iconRes = R.drawable.ic_set_gamepad,
                            variant = PauseButtonVariant.SECONDARY_VIOLET,
                            pulse = activePulse,
                            testTag = "pause_settings_button",
                            onClick = onOpenSettings
                        )
                        PauseRibbonButton(
                            label = strings.restartRegion,
                            iconRes = R.drawable.ic_pause_restart,
                            variant = PauseButtonVariant.SECONDARY_VIOLET,
                            pulse = activePulse,
                            testTag = "pause_restart_button",
                            onClick = onRestart
                        )
                        PauseRibbonButton(
                            label = strings.mainMenu,
                            iconRes = R.drawable.ic_pause_exit_door,
                            variant = PauseButtonVariant.DANGER_CRIMSON,
                            pulse = activePulse,
                            testTag = "pause_main_menu_button",
                            onClick = onMainMenu
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PauseRibbonButton(
    label: String,
    @DrawableRes iconRes: Int,
    variant: PauseButtonVariant,
    pulse: Float,
    testTag: String,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.968f else 1f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "pause_btn_press"
    )

    val isPrimary = variant == PauseButtonVariant.PRIMARY_GOLD
    val isDanger = variant == PauseButtonVariant.DANGER_CRIMSON
    val outerHorizontalBleed: Dp = if (isPrimary) 16.dp else 8.dp
    val tipSize = if (isPrimary) 20.dp else 14.dp

    val rippleColor = when (variant) {
        PauseButtonVariant.PRIMARY_GOLD -> GameColors.PauseGoldHighlight
        PauseButtonVariant.SECONDARY_VIOLET -> GameColors.MagicalPurple
        PauseButtonVariant.DANGER_CRIMSON -> GameColors.PauseCrimsonRimTop
    }

    val iconTint = when (variant) {
        PauseButtonVariant.PRIMARY_GOLD -> GameColors.PauseIconCream
        PauseButtonVariant.SECONDARY_VIOLET -> GameColors.PauseIconCream
        PauseButtonVariant.DANGER_CRIMSON -> GameColors.PauseIconCrimson
    }

    val ribbonShape = remember(tipSize) {
        androidx.compose.foundation.shape.GenericShape { size, _ ->
            val tip = (size.height * 0.42f).coerceAtMost(size.width * 0.08f)
            val bevel = size.height * 0.14f
            moveTo(tip, 0f)
            lineTo(size.width - tip, 0f)
            lineTo(size.width, size.height * 0.5f)
            lineTo(size.width - tip, size.height)
            lineTo(tip, size.height)
            lineTo(0f, size.height * 0.5f)
            close()
            // bevel kept referenced cleanly for visual tuning
            if (bevel < 0f) close()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (isPrimary) 0.dp else 4.dp)
            .height(48.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            },
        contentAlignment = Alignment.Center
    ) {
        // Metallic beveled ribbon plate + optional primary golden aura & spear finials
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 0.dp)
        ) {
            drawRibbonPlate(variant, pulse, pressed, outerHorizontalBleed.toPx())
        }

        // Clickable target clipped to the pointed ribbon shape
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isPrimary) 8.dp else 5.dp, vertical = 1.dp)
                .clip(ribbonShape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = rippleColor),
                    onClick = onClick
                )
                .testTag(testTag),
            contentAlignment = Alignment.Center
        ) {
            // Match reference screenshot: icon sits cleanly on the visual left while label stays centered
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = iconRes),
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .offset(x = if (isPrimary) 4.dp else 6.dp)
                            .size(if (isPrimary) 20.dp else 18.dp)
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = if (isPrimary) FontWeight.Bold else FontWeight.SemiBold,
                            fontSize = if (isPrimary) 15.sp else 14.sp,
                            letterSpacing = 0.2.sp,
                            shadow = androidx.compose.ui.graphics.Shadow(
                                color = if (isDanger) GameColors.PauseCrimsonBottom else GameColors.PauseTitleShadow,
                                offset = Offset(0f, 2f),
                                blurRadius = 6f
                            ),
                            textDirection = TextDirection.ContentOrRtl
                        ),
                        color = GameColors.Ivory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 34.dp, end = 6.dp)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawVioletShadowWisps(phase: Float, pulse: Float) {
    val w = size.width
    val h = size.height
    val inset = 22.dp.toPx()

    // Soft ambient outer purple halo behind the frame flanks
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(GameColors.PauseWispSoft.copy(alpha = 0.42f * pulse), Color.Transparent),
            center = Offset(inset, h * 0.55f),
            radius = h * 0.46f
        ),
        radius = h * 0.46f,
        center = Offset(inset, h * 0.55f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(GameColors.PauseWispSoft.copy(alpha = 0.42f * pulse), Color.Transparent),
            center = Offset(w - inset, h * 0.55f),
            radius = h * 0.46f
        ),
        radius = h * 0.46f,
        center = Offset(w - inset, h * 0.55f)
    )

    // Rising wispy shadow flame curls along left and right gothic edges
    for (side in listOf(-1f, 1f)) {
        val baseX = if (side < 0f) inset + 2.dp.toPx() else w - inset - 2.dp.toPx()
        for (i in 0 until 4) {
            val offsetP = phase + i * 1.45f
            val yStart = h * (0.28f + i * 0.17f)
            val sway = sin(offsetP) * 9.dp.toPx() * side
            val reach = (18.dp.toPx() + (i % 2) * 8.dp.toPx()) * (0.85f + 0.15f * cos(offsetP))
            val path = Path().apply {
                moveTo(baseX, yStart + 38.dp.toPx())
                cubicTo(
                    baseX + side * (reach * 0.9f) + sway,
                    yStart + 18.dp.toPx(),
                    baseX + side * (reach * 0.45f) - sway * 0.6f,
                    yStart - 12.dp.toPx(),
                    baseX + side * (reach * 0.7f) + sway * 0.35f,
                    yStart - 34.dp.toPx()
                )
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        GameColors.PauseWispBright.copy(alpha = 0.58f * pulse),
                        GameColors.PauseWispSoft.copy(alpha = 0.22f)
                    ),
                    startY = yStart - 36.dp.toPx(),
                    endY = yStart + 38.dp.toPx()
                ),
                style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
            )
            // Tiny rising arcane ember mote
            val moteY = yStart - ((offsetP * 14f) % 44f).dp.toPx() * 0.5f
            val moteX = baseX + side * (reach * 0.68f) + sin(offsetP * 1.6f) * 5.dp.toPx()
            drawCircle(
                color = GameColors.PauseGemCore.copy(alpha = (0.35f + 0.4f * pulse) * (0.5f + 0.5f * sin(offsetP))),
                radius = 1.9.dp.toPx(),
                center = Offset(moteX, moteY)
            )
        }
    }
}

private fun DrawScope.drawGothicStonePanel(pulse: Float) {
    val w = size.width
    val h = size.height
    val padX = 22.dp.toPx()
    val padTop = 26.dp.toPx()
    val padBot = 28.dp.toPx()
    val cut = 18.dp.toPx()
    val midX = w * 0.5f

    // Main obsidian plaque body with chamfered gothic corners & arched peak header
    val bodyPath = Path().apply {
        moveTo(midX - 86.dp.toPx(), padTop)
        lineTo(midX - 58.dp.toPx(), padTop - 20.dp.toPx())
        lineTo(midX, padTop - 30.dp.toPx())
        lineTo(midX + 58.dp.toPx(), padTop - 20.dp.toPx())
        lineTo(midX + 86.dp.toPx(), padTop)
        lineTo(w - padX - cut, padTop)
        lineTo(w - padX, padTop + cut)
        lineTo(w - padX, h * 0.40f)
        lineTo(w - padX + 5.dp.toPx(), h * 0.43f)
        lineTo(w - padX, h * 0.46f)
        lineTo(w - padX, h - padBot - cut)
        lineTo(w - padX - cut, h - padBot)
        lineTo(midX + 52.dp.toPx(), h - padBot)
        lineTo(midX, h - padBot + 18.dp.toPx())
        lineTo(midX - 52.dp.toPx(), h - padBot)
        lineTo(padX + cut, h - padBot)
        lineTo(padX, h - padBot - cut)
        lineTo(padX, h * 0.46f)
        lineTo(padX - 5.dp.toPx(), h * 0.43f)
        lineTo(padX, h * 0.40f)
        lineTo(padX, padTop + cut)
        lineTo(padX + cut, padTop)
        close()
    }

    // Drop shadow behind plaque
    drawPath(
        path = bodyPath,
        color = Color.Black.copy(alpha = 0.65f),
        style = Stroke(width = 14.dp.toPx(), join = StrokeJoin.Miter)
    )

    // Obsidian stone gradient fill
    drawPath(
        path = bodyPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                GameColors.PauseStoneTop,
                GameColors.PauseStoneMid,
                GameColors.PauseStoneBottom,
                GameColors.PauseStoneMid
            ),
            startY = padTop - 20.dp.toPx(),
            endY = h - padBot + 14.dp.toPx()
        )
    )

    // Subtle carved stone veining texture lines
    val veinPaths = listOf(
        Pair(Offset(padX + 26.dp.toPx(), padTop + 56.dp.toPx()), Offset(padX + 74.dp.toPx(), padTop + 122.dp.toPx())),
        Pair(Offset(w - padX - 24.dp.toPx(), padTop + 90.dp.toPx()), Offset(w - padX - 66.dp.toPx(), padTop + 178.dp.toPx())),
        Pair(Offset(padX + 18.dp.toPx(), h - padBot - 78.dp.toPx()), Offset(padX + 70.dp.toPx(), h - padBot - 22.dp.toPx())),
        Pair(Offset(w - padX - 20.dp.toPx(), h - padBot - 110.dp.toPx()), Offset(w - padX - 58.dp.toPx(), h - padBot - 40.dp.toPx()))
    )
    veinPaths.forEach { (a, b) ->
        val p = Path().apply {
            moveTo(a.x, a.y)
            quadraticTo((a.x + b.x) * 0.5f + 8.dp.toPx(), (a.y + b.y) * 0.5f - 6.dp.toPx(), b.x, b.y)
        }
        drawPath(
            path = p,
            color = GameColors.PauseStoneVein,
            style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
        )
    }

    // Subtle violet ambient inner glow at top and bottom behind the gems
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(GameColors.PauseGemBright.copy(alpha = 0.22f * pulse), Color.Transparent),
            center = Offset(midX, padTop + 16.dp.toPx()),
            radius = 96.dp.toPx()
        ),
        radius = 96.dp.toPx(),
        center = Offset(midX, padTop + 16.dp.toPx())
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(GameColors.PauseGemBright.copy(alpha = 0.18f * pulse), Color.Transparent),
            center = Offset(midX, h - padBot - 12.dp.toPx()),
            radius = 78.dp.toPx()
        ),
        radius = 78.dp.toPx(),
        center = Offset(midX, h - padBot - 12.dp.toPx())
    )

    // Outer sculpted antique bronze/silver bevel border
    drawPath(
        path = bodyPath,
        brush = Brush.linearGradient(
            colors = listOf(
                GameColors.PauseFrameLight,
                GameColors.PauseFrameMid,
                GameColors.PauseFrameDark,
                GameColors.PauseFrameLight,
                GameColors.PauseFrameDark
            ),
            start = Offset(padX, padTop),
            end = Offset(w - padX, h - padBot)
        ),
        style = Stroke(width = 4.2.dp.toPx(), join = StrokeJoin.Miter)
    )

    // Dark recessed groove inside border
    drawPath(
        path = bodyPath,
        color = Color.Black.copy(alpha = 0.68f),
        style = Stroke(width = 1.6.dp.toPx(), join = StrokeJoin.Miter)
    )

    // Crisp hairline inner metallic frame
    val insetLine = 7.dp.toPx()
    drawRoundRect(
        color = GameColors.PauseFrameInnerLine.copy(alpha = 0.55f),
        topLeft = Offset(padX + insetLine, padTop + insetLine + 14.dp.toPx()),
        size = Size(
            width = (w - 2 * (padX + insetLine)).coerceAtLeast(1f),
            height = (h - padTop - padBot - 2 * insetLine - 18.dp.toPx()).coerceAtLeast(1f)
        ),
        cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
        style = Stroke(width = 1.1.dp.toPx())
    )

    // Four spiked Gothic corner finials with micro violet rivets
    drawCornerFinial(Offset(padX + 2.dp.toPx(), padTop + 2.dp.toPx()), dirX = -1f, dirY = -1f)
    drawCornerFinial(Offset(w - padX - 2.dp.toPx(), padTop + 2.dp.toPx()), dirX = 1f, dirY = -1f)
    drawCornerFinial(Offset(padX + 2.dp.toPx(), h - padBot - 2.dp.toPx()), dirX = -1f, dirY = 1f)
    drawCornerFinial(Offset(w - padX - 2.dp.toPx(), h - padBot - 2.dp.toPx()), dirX = 1f, dirY = 1f)

    // Winged side horns framing the bottom amethyst crest
    drawCrestWings(Offset(midX, h - padBot + 4.dp.toPx()), up = false)

    // Subtle carved metallic separator line below the region header banner
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                GameColors.PauseFrameMid.copy(alpha = 0.65f),
                GameColors.PauseFrameLight.copy(alpha = 0.72f),
                GameColors.PauseFrameMid.copy(alpha = 0.65f),
                Color.Transparent
            )
        ),
        start = Offset(padX + 26.dp.toPx(), padTop + 20.dp.toPx()),
        end = Offset(w - padX - 26.dp.toPx(), padTop + 20.dp.toPx()),
        strokeWidth = 1.1.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Top & bottom faceted glowing royal-violet amethyst crystals
    drawAmethystCrystal(Offset(midX, padTop - 26.dp.toPx()), radius = 12.dp.toPx(), pulse = pulse)
    drawAmethystCrystal(Offset(midX, h - padBot + 8.dp.toPx()), radius = 11.dp.toPx(), pulse = pulse)
}

private fun DrawScope.drawCornerFinial(origin: Offset, dirX: Float, dirY: Float) {
    val tip = Offset(origin.x + dirX * 14.dp.toPx(), origin.y + dirY * 14.dp.toPx())
    val wingA = Offset(origin.x + dirX * 12.dp.toPx(), origin.y - dirY * 3.dp.toPx())
    val wingB = Offset(origin.x - dirX * 3.dp.toPx(), origin.y + dirY * 12.dp.toPx())
    val path = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(wingA.x, wingA.y)
        lineTo(origin.x - dirX * 2.dp.toPx(), origin.y - dirY * 2.dp.toPx())
        lineTo(wingB.x, wingB.y)
        close()
    }
    drawPath(
        path = path,
        brush = Brush.linearGradient(
            colors = listOf(GameColors.PauseFrameLight, GameColors.PauseFrameDark),
            start = tip,
            end = origin
        )
    )
    drawPath(
        path = path,
        color = GameColors.PauseFrameLight.copy(alpha = 0.8f),
        style = Stroke(width = 1.dp.toPx())
    )
    // Tiny corner amethyst rivet
    drawCircle(
        color = GameColors.PauseGemBright,
        radius = 2.6.dp.toPx(),
        center = Offset(origin.x + dirX * 4.dp.toPx(), origin.y + dirY * 4.dp.toPx())
    )
    drawCircle(
        color = GameColors.PauseGemCore,
        radius = 1.1.dp.toPx(),
        center = Offset(origin.x + dirX * 3.4.dp.toPx(), origin.y + dirY * 3.4.dp.toPx())
    )
}

private fun DrawScope.drawCrestWings(center: Offset, up: Boolean) {
    val vy = if (up) -1f else 1f
    for (sx in listOf(-1f, 1f)) {
        val wing = Path().apply {
            moveTo(center.x + sx * 12.dp.toPx(), center.y)
            quadraticTo(
                center.x + sx * 32.dp.toPx(),
                center.y - vy * 10.dp.toPx(),
                center.x + sx * 52.dp.toPx(),
                center.y + vy * 2.dp.toPx()
            )
            quadraticTo(
                center.x + sx * 28.dp.toPx(),
                center.y + vy * 6.dp.toPx(),
                center.x + sx * 10.dp.toPx(),
                center.y + vy * 8.dp.toPx()
            )
            close()
        }
        drawPath(
            path = wing,
            brush = Brush.linearGradient(
                colors = listOf(GameColors.PauseFrameLight, GameColors.PauseFrameMid, GameColors.PauseFrameDark),
                start = Offset(center.x, center.y - vy * 6.dp.toPx()),
                end = Offset(center.x + sx * 52.dp.toPx(), center.y + vy * 8.dp.toPx())
            )
        )
        drawPath(
            path = wing,
            color = GameColors.PauseFrameLight.copy(alpha = 0.7f),
            style = Stroke(width = 0.9.dp.toPx())
        )
    }
}

private fun DrawScope.drawAmethystCrystal(center: Offset, radius: Float, pulse: Float) {
    // Soft glowing bloom
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                GameColors.PauseGemBright.copy(alpha = 0.65f * pulse),
                GameColors.PauseGemDeep.copy(alpha = 0.25f * pulse),
                Color.Transparent
            ),
            center = center,
            radius = radius * 2.5f
        ),
        radius = radius * 2.5f,
        center = center
    )

    // Metallic bezel socket
    val bezel = Path().apply {
        moveTo(center.x, center.y - radius * 1.25f)
        lineTo(center.x + radius * 1.05f, center.y)
        lineTo(center.x, center.y + radius * 1.25f)
        lineTo(center.x - radius * 1.05f, center.y)
        close()
    }
    drawPath(
        path = bezel,
        brush = Brush.verticalGradient(
            colors = listOf(GameColors.PauseFrameLight, GameColors.PauseFrameDark),
            startY = center.y - radius * 1.25f,
            endY = center.y + radius * 1.25f
        )
    )

    // Main diamond gem
    val gem = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius * 0.80f, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius * 0.80f, center.y)
        close()
    }
    drawPath(
        path = gem,
        brush = Brush.verticalGradient(
            colors = listOf(GameColors.PauseGemCore, GameColors.PauseGemBright, GameColors.PauseGemDeep),
            startY = center.y - radius,
            endY = center.y + radius
        )
    )
    // Bright top specular facet
    val facet = Path().apply {
        moveTo(center.x, center.y - radius * 0.78f)
        lineTo(center.x + radius * 0.42f, center.y - radius * 0.08f)
        lineTo(center.x, center.y + radius * 0.14f)
        lineTo(center.x - radius * 0.42f, center.y - radius * 0.08f)
        close()
    }
    drawPath(path = facet, color = Color.White.copy(alpha = 0.55f * pulse))
}

private fun DrawScope.drawGlowingVioletDivider(pulse: Float) {
    val midX = size.width * 0.5f
    val midY = size.height * 0.5f

    // Horizontal tapered glow line
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                GameColors.PauseDividerGlow.copy(alpha = 0.7f * pulse),
                GameColors.PauseGemCore.copy(alpha = 0.95f * pulse),
                GameColors.PauseDividerGlow.copy(alpha = 0.7f * pulse),
                Color.Transparent
            )
        ),
        start = Offset(0f, midY),
        end = Offset(size.width, midY),
        strokeWidth = 2.dp.toPx(),
        cap = StrokeCap.Round
    )
    // Outer soft halo
    drawLine(
        brush = Brush.horizontalGradient(
            colors = listOf(
                Color.Transparent,
                GameColors.PauseWispBright.copy(alpha = 0.35f * pulse),
                Color.Transparent
            )
        ),
        start = Offset(size.width * 0.1f, midY),
        end = Offset(size.width * 0.9f, midY),
        strokeWidth = 6.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Center diamond crest
    val r = 6.dp.toPx()
    val d = Path().apply {
        moveTo(midX, midY - r)
        lineTo(midX + r * 1.35f, midY)
        lineTo(midX, midY + r)
        lineTo(midX - r * 1.35f, midY)
        close()
    }
    drawPath(
        path = d,
        brush = Brush.verticalGradient(
            colors = listOf(GameColors.PauseGemCore, GameColors.PauseGemBright, GameColors.PauseGemDeep)
        )
    )
    drawPath(
        path = d,
        color = GameColors.PauseFrameLight.copy(alpha = 0.8f),
        style = Stroke(width = 1.dp.toPx())
    )
}

private fun DrawScope.drawRibbonPlate(
    variant: PauseButtonVariant,
    pulse: Float,
    pressed: Boolean,
    tipReachPx: Float
) {
    val isPrimary = variant == PauseButtonVariant.PRIMARY_GOLD
    val h = size.height
    val w = size.width
    val insetX = if (isPrimary) 10.dp.toPx() else 6.dp.toPx()
    val left = insetX
    val right = w - insetX
    val tip = (h * 0.40f).coerceAtMost(20.dp.toPx())

    val platePath = Path().apply {
        moveTo(left + tip, 2.dp.toPx())
        lineTo(right - tip, 2.dp.toPx())
        lineTo(right, h * 0.5f)
        lineTo(right - tip, h - 2.dp.toPx())
        lineTo(left + tip, h - 2.dp.toPx())
        lineTo(left, h * 0.5f)
        close()
    }

    // Primary golden aura halo & outward spear finials
    if (isPrimary) {
        drawRoundRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    GameColors.PauseGoldAura.copy(alpha = (if (pressed) 0.72f else 0.50f) * pulse),
                    Color.Transparent
                ),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = w * 0.54f
            ),
            topLeft = Offset(-6.dp.toPx(), -10.dp.toPx()),
            size = Size(w + 12.dp.toPx(), h + 20.dp.toPx()),
            cornerRadius = CornerRadius(h * 0.6f, h * 0.6f)
        )
        // Left & right golden spear wing arrows extending outside the plate
        for (dir in listOf(-1f, 1f)) {
            val baseX = if (dir < 0f) left + 3.dp.toPx() else right - 3.dp.toPx()
            val spear = Path().apply {
                moveTo(baseX + dir * (tipReachPx * 0.92f), h * 0.5f)
                lineTo(baseX, h * 0.5f - 8.dp.toPx())
                lineTo(baseX - dir * 3.dp.toPx(), h * 0.5f)
                lineTo(baseX, h * 0.5f + 8.dp.toPx())
                close()
            }
            drawPath(
                path = spear,
                brush = Brush.linearGradient(
                    colors = listOf(GameColors.PauseGoldHighlight, GameColors.PauseGoldBright, GameColors.PauseGoldCore),
                    start = Offset(baseX + dir * tipReachPx, h * 0.5f - 6.dp.toPx()),
                    end = Offset(baseX, h * 0.5f + 6.dp.toPx())
                )
            )
            drawPath(
                path = spear,
                color = GameColors.PauseGoldHighlight.copy(alpha = 0.85f),
                style = Stroke(width = 1.dp.toPx())
            )
        }
    }

    // Button body fill
    val fillColors = when (variant) {
        PauseButtonVariant.PRIMARY_GOLD -> listOf(
            GameColors.PauseGoldDeep,
            GameColors.PauseGoldCore,
            GameColors.PauseGoldBright,
            GameColors.PauseGoldCore,
            GameColors.PauseGoldDeep
        )
        PauseButtonVariant.SECONDARY_VIOLET -> listOf(
            GameColors.PauseVioletPlateTop,
            GameColors.PauseVioletPlateMid,
            GameColors.PauseVioletPlateBottom
        )
        PauseButtonVariant.DANGER_CRIMSON -> listOf(
            GameColors.PauseCrimsonTop,
            GameColors.PauseCrimsonMid,
            GameColors.PauseCrimsonBottom
        )
    }

    val fillBrush = if (isPrimary) {
        Brush.horizontalGradient(fillColors)
    } else {
        Brush.verticalGradient(fillColors)
    }
    drawPath(path = platePath, brush = fillBrush)

    // Subtle top specular highlight band for metallic sheen
    val sheenPath = Path().apply {
        moveTo(left + tip + 4.dp.toPx(), 4.dp.toPx())
        lineTo(right - tip - 4.dp.toPx(), 4.dp.toPx())
        lineTo(right - tip * 0.45f, h * 0.42f)
        lineTo(left + tip * 0.45f, h * 0.42f)
        close()
    }
    drawPath(
        path = sheenPath,
        brush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = if (isPrimary) 0.24f else 0.11f),
                Color.Transparent
            ),
            startY = 4.dp.toPx(),
            endY = h * 0.42f
        )
    )

    // Outer metallic double bevel rim
    val rimColors = when (variant) {
        PauseButtonVariant.PRIMARY_GOLD -> listOf(
            GameColors.PauseGoldHighlight,
            GameColors.PauseGoldRim,
            GameColors.PauseGoldBright,
            GameColors.PauseGoldRim,
            GameColors.PauseGoldHighlight
        )
        PauseButtonVariant.SECONDARY_VIOLET -> listOf(
            GameColors.PauseVioletRimTop,
            GameColors.PauseVioletRimBottom,
            GameColors.PauseVioletRimTop
        )
        PauseButtonVariant.DANGER_CRIMSON -> listOf(
            GameColors.PauseCrimsonRimTop,
            GameColors.PauseCrimsonRimBottom,
            GameColors.PauseCrimsonRimTop
        )
    }
    drawPath(
        path = platePath,
        brush = Brush.verticalGradient(rimColors),
        style = Stroke(width = if (isPrimary) 2.8.dp.toPx() else 2.0.dp.toPx(), join = StrokeJoin.Miter)
    )

    // Inner recessed hairline groove
    val innerPath = Path().apply {
        val dy = 4.dp.toPx()
        val dx = 5.dp.toPx()
        moveTo(left + tip + dx * 0.6f, dy)
        lineTo(right - tip - dx * 0.6f, dy)
        lineTo(right - dx, h * 0.5f)
        lineTo(right - tip - dx * 0.6f, h - dy)
        lineTo(left + tip + dx * 0.6f, h - dy)
        lineTo(left + dx, h * 0.5f)
        close()
    }
    drawPath(
        path = innerPath,
        color = when (variant) {
            PauseButtonVariant.PRIMARY_GOLD -> GameColors.PauseGoldHighlight.copy(alpha = 0.72f)
            PauseButtonVariant.SECONDARY_VIOLET -> GameColors.PauseFrameInnerLine.copy(alpha = 0.35f)
            PauseButtonVariant.DANGER_CRIMSON -> GameColors.PauseCrimsonRimTop.copy(alpha = 0.45f)
        },
        style = Stroke(width = 0.9.dp.toPx(), pathEffect = PathEffect.cornerPathEffect(1.dp.toPx()))
    )

    // Tiny corner diamond studs inside the left & right ribbon tips on secondary/danger buttons
    if (!isPrimary) {
        for (x in listOf(left + 6.dp.toPx(), right - 6.dp.toPx())) {
            drawCircle(
                color = if (variant == PauseButtonVariant.DANGER_CRIMSON) GameColors.PauseCrimsonRimTop else GameColors.PauseVioletRimTop,
                radius = 1.8.dp.toPx(),
                center = Offset(x, h * 0.5f)
            )
        }
    }
}

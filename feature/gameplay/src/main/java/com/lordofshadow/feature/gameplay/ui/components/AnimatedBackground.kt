package com.lordofshadow.feature.gameplay.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import com.lordofshadow.feature.gameplay.ui.theme.GameColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class AtmosphericParticle(
    val baseX: Float,
    val phase: Float,
    val speed: Float,
    val radius: Float,
    val isViolet: Boolean,
    val isSwordAura: Boolean = false
)

private data class DistantBat(
    val startX: Float,
    val baseY: Float,
    val speed: Float,
    val scale: Float,
    val flapFreq: Float,
    val phase: Float
)

/**
 * Multi-layer animated gothic fantasy backdrop honoring Reduced Motion & Visual Effects settings:
 * - Subtle interactive parallax drag response
 * - Slow cloud drift (right -> left) & breathing moonlight volumetric beams
 * - Pulsing purple castle windows & traveling arcane energy filaments
 * - Lower drifting mist banks & wet cobblestone reflection shimmer
 * - Distant flapping bats silhouetted across the moonlit sky
 * - Flickering left/right burning braziers & floating violet/gold embers
 * - Subtle pulsing sword rune glow & arcane motes around Adam in the foreground
 */
@Composable
fun AnimatedBackground(
    backgroundContent: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier,
    effectsEnabled: Boolean = true,
    reducedMotion: Boolean = false
) {
    val animate = effectsEnabled && !reducedMotion
    val infinite = if (animate) rememberInfiniteTransition(label = "menu_cinema_bg") else null

    val slowPhase by if (infinite != null) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 26000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "slow_phase"
        )
    } else remember { mutableFloatStateOf(0.8f) }

    val cloudClock by if (infinite != null) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 48000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "cloud_clock"
        )
    } else remember { mutableFloatStateOf(0.25f) }

    val particleClock by if (infinite != null) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 10500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "particle_clock"
        )
    } else remember { mutableFloatStateOf(0.4f) }

    var parallaxX by remember { mutableFloatStateOf(0f) }
    var parallaxY by remember { mutableFloatStateOf(0f) }

    val particles = remember {
        List(38) { idx ->
            val swordAura = idx >= 30
            val baseX = if (swordAura) {
                0.48f + (idx - 30) * 0.012f
            } else {
                ((idx * 37 + 11) % 98) / 100f
            }
            AtmosphericParticle(
                baseX = baseX,
                phase = (idx * 0.21f) % 1f,
                speed = if (swordAura) 0.55f + (idx % 3) * 0.14f else 0.50f + (idx % 5) * 0.16f,
                radius = if (swordAura) 1.8f + (idx % 3) * 0.7f else 1.4f + (idx % 4) * 1.05f,
                isViolet = swordAura || idx % 3 != 0,
                isSwordAura = swordAura
            )
        }
    }

    val bats = remember {
        listOf(
            DistantBat(0.18f, 0.17f, 0.055f, 1.0f, 13f, 0.0f),
            DistantBat(0.28f, 0.12f, 0.048f, 0.78f, 15f, 1.2f),
            DistantBat(0.64f, 0.15f, 0.042f, 0.68f, 14f, 2.4f),
            DistantBat(0.81f, 0.21f, 0.060f, 0.85f, 12f, 3.6f)
        )
    }

    val breatheScale = if (animate) 1.05f + sin(slowPhase.toDouble()).toFloat() * 0.016f else 1.03f
    val autoDriftX = if (animate) sin((slowPhase * 0.5f).toDouble()).toFloat() * 14f else 0f
    val moonPulse = 0.5f + 0.5f * sin((slowPhase * 2f).toDouble()).toFloat()
    val castlePulse = 0.5f + 0.5f * sin((slowPhase * 3.5f).toDouble()).toFloat()
    val swordPulse = 0.5f + 0.5f * sin((slowPhase * 5f).toDouble()).toFloat()
    val torchFlicker = 0.5f + 0.5f * (sin((slowPhase * 17f).toDouble()) * 0.6 + cos((slowPhase * 29f).toDouble()) * 0.4).toFloat()

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(GameColors.DeepBlack)
            .pointerInput(reducedMotion) {
                if (!reducedMotion) {
                    detectDragGestures(
                        onDragEnd = {
                            parallaxX = 0f
                            parallaxY = 0f
                        },
                        onDragCancel = {
                            parallaxX = 0f
                            parallaxY = 0f
                        }
                    ) { _, drag ->
                        parallaxX = (parallaxX + drag.x * 0.08f).coerceIn(-18f, 18f)
                        parallaxY = (parallaxY + drag.y * 0.06f).coerceIn(-10f, 10f)
                    }
                }
            }
    ) {
        // Layer 1: Key-art scene (castle, moon, burning braziers, Adam facing castle) with gentle parallax
        backgroundContent(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = breatheScale
                    scaleY = breatheScale
                    translationX = autoDriftX + parallaxX
                    translationY = parallaxY
                }
        )

        if (effectsEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                // Layer 2: Drifting storm cloud bands moving slowly right -> left
                for (band in 0..2) {
                    val shift = ((cloudClock * (1f + band * 0.35f) + band * 0.33f) % 1f)
                    val cx = w * (1.25f - shift * 1.55f)
                    val cy = h * (0.14f + band * 0.09f)
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                GameColors.DarkPurple.copy(alpha = 0.22f - band * 0.04f),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = w * 0.32f
                        ),
                        topLeft = Offset(cx - w * 0.32f, cy - h * 0.14f),
                        size = Size(w * 0.64f, h * 0.28f)
                    )
                }

                // Layer 3: Pulsing moonlight halo & subtle volumetric light shafts
                val moonCenter = Offset(w * 0.625f + parallaxX * 0.3f, h * 0.19f + parallaxY * 0.2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFCDB8FF).copy(alpha = 0.12f + moonPulse * 0.08f),
                            GameColors.ShadowViolet.copy(alpha = 0.07f),
                            Color.Transparent
                        ),
                        center = moonCenter,
                        radius = w * 0.24f
                    ),
                    radius = w * 0.24f,
                    center = moonCenter
                )

                // Volumetric diagonal shaft from moon toward Adam & bridge
                val beam = Path().apply {
                    moveTo(moonCenter.x - w * 0.03f, moonCenter.y + h * 0.06f)
                    lineTo(moonCenter.x + w * 0.06f, moonCenter.y + h * 0.06f)
                    lineTo(w * 0.50f, h * 0.92f)
                    lineTo(w * 0.34f, h * 0.92f)
                    close()
                }
                drawPath(
                    path = beam,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFFDFD2FF).copy(alpha = 0.045f + moonPulse * 0.025f),
                            Color.Transparent
                        )
                    )
                )

                // Layer 4: Castle purple cathedral windows & traveling arcane spire energy
                val castleCenter = Offset(w * 0.525f + parallaxX * 0.5f, h * 0.35f + parallaxY * 0.35f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GameColors.MagicalPurple.copy(alpha = 0.16f + castlePulse * 0.11f),
                            GameColors.ShadowViolet.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = castleCenter,
                        radius = w * 0.16f
                    ),
                    radius = w * 0.16f,
                    center = castleCenter
                )

                // Traveling energy line along central gothic arch
                val arcProgress = (particleClock * 1.4f) % 1f
                val arcY = h * (0.48f - arcProgress * 0.26f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GameColors.VioletBright.copy(alpha = 0.34f * sin(arcProgress * PI).toFloat()),
                            Color.Transparent
                        ),
                        center = Offset(castleCenter.x, arcY),
                        radius = 22f
                    ),
                    radius = 22f,
                    center = Offset(castleCenter.x, arcY)
                )

                // Layer 5: Distant silhouetted flying bats across the sky
                bats.forEach { bat ->
                    val bx = w * (((bat.startX - cloudClock * bat.speed * 10f) % 1.2f + 1.2f) % 1.2f - 0.1f)
                    val by = h * (bat.baseY + sin((slowPhase * 2f + bat.phase).toDouble()).toFloat() * 0.022f)
                    val flap = sin((slowPhase * bat.flapFreq + bat.phase).toDouble()).toFloat() * 7f * bat.scale
                    val span = 15f * bat.scale
                    val batPath = Path().apply {
                        moveTo(bx - span, by - flap)
                        quadraticTo(bx - span * 0.45f, by - 6f * bat.scale, bx, by)
                        quadraticTo(bx + span * 0.45f, by - 6f * bat.scale, bx + span, by - flap)
                        quadraticTo(bx + span * 0.45f, by + 2f * bat.scale, bx, by + 3.5f * bat.scale)
                        quadraticTo(bx - span * 0.45f, by + 2f * bat.scale, bx - span, by - flap)
                        close()
                    }
                    drawPath(batPath, color = GameColors.DeepBlack.copy(alpha = 0.78f))
                }

                // Layer 6: Lower drifting mist / fog bands
                for (m in 0..1) {
                    val mx = w * (0.15f + m * 0.6f + sin((slowPhase * 0.6f + m * 2f).toDouble()).toFloat() * 0.08f)
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                GameColors.ShadowViolet.copy(alpha = 0.11f + castlePulse * 0.04f),
                                Color.Transparent
                            ),
                            center = Offset(mx, h * 0.80f),
                            radius = w * 0.36f
                        ),
                        topLeft = Offset(mx - w * 0.36f, h * 0.64f),
                        size = Size(w * 0.72f, h * 0.32f)
                    )
                }

                // Layer 7: Subtle wet cobblestone reflection shimmer on the lower bridge floor
                val floorY = h * 0.84f
                for (s in 0..3) {
                    val sx = w * (0.43f + s * 0.055f)
                    val shimmerAlpha = (0.04f + 0.045f * sin((slowPhase * 4f + s * 1.4f).toDouble()).toFloat()).coerceIn(0f, 0.12f)
                    drawLine(
                        color = GameColors.MagicalPurple.copy(alpha = shimmerAlpha),
                        start = Offset(sx, floorY + s * 10f),
                        end = Offset(sx + w * 0.04f, floorY + s * 10f),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                }

                // Layer 8: Flickering warm left & right brazier flames
                val fireAlpha = 0.12f + torchFlicker * 0.11f
                listOf(Offset(w * 0.095f, h * 0.72f), Offset(w * 0.895f, h * 0.72f)).forEach { center ->
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                GameColors.BrazierAmber.copy(alpha = fireAlpha),
                                GameColors.DarkCrimson.copy(alpha = fireAlpha * 0.45f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = w * 0.14f
                        ),
                        radius = w * 0.14f,
                        center = center
                    )
                }

                // Layer 9: Subtle sword arcane rune pulse near Adam's greatsword on his back
                val swordMid = Offset(w * 0.525f + parallaxX * 0.85f, h * 0.60f + parallaxY * 0.7f)
                drawLine(
                    color = GameColors.MagicalPurple.copy(alpha = 0.16f + swordPulse * 0.24f),
                    start = Offset(swordMid.x - w * 0.022f, swordMid.y + h * 0.10f),
                    end = Offset(swordMid.x + w * 0.020f, swordMid.y - h * 0.11f),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            GameColors.VioletBright.copy(alpha = 0.10f + swordPulse * 0.12f),
                            Color.Transparent
                        ),
                        center = swordMid,
                        radius = w * 0.065f
                    ),
                    radius = w * 0.065f,
                    center = swordMid
                )

                // Layer 10: Floating arcane violet & warm golden embers + sword motes
                particles.forEach { p ->
                    val progress = (particleClock * p.speed + p.phase) % 1f
                    val y = if (p.isSwordAura) {
                        h * (0.76f - progress * 0.34f)
                    } else {
                        h * (1.02f - progress * 0.94f)
                    }
                    val sway = sin((progress * 2f * PI + p.phase * 12f)).toFloat() * (if (p.isSwordAura) 10f else 18f)
                    val x = w * p.baseX + sway + parallaxX * (if (p.isSwordAura) 0.9f else 0.45f)
                    val alpha = (sin(progress * PI).toFloat() * (if (p.isViolet) 0.60f else 0.76f)).coerceIn(0f, 1f)
                    drawCircle(
                        color = if (p.isViolet) GameColors.VioletBright.copy(alpha = alpha) else GameColors.BrazierAmber.copy(alpha = alpha),
                        radius = p.radius,
                        center = Offset(x, y)
                    )
                }
            }
        }

        // Crisp side & bottom atmospheric readability vignettes keeping center Adam crystal-clear
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.horizontalGradient(
                    0.00f to Color(0xCC090711),
                    0.26f to Color(0x660B0816),
                    0.44f to Color.Transparent,
                    0.60f to Color.Transparent,
                    0.78f to Color(0x660B0816),
                    1.00f to Color(0xCC090711)
                )
            )
            drawRect(
                brush = Brush.verticalGradient(
                    0.00f to Color(0x52090711),
                    0.18f to Color.Transparent,
                    0.76f to Color.Transparent,
                    1.00f to Color(0xAA090711)
                )
            )
        }
    }
}

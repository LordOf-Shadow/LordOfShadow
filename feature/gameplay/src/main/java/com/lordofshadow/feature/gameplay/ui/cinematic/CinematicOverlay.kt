package com.lordofshadow.feature.gameplay.ui.cinematic

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lordofshadow.core.common.GameLanguage
import com.lordofshadow.feature.gameplay.R
import com.lordofshadow.feature.gameplay.ui.theme.GameColors
import com.lordofshadow.game.gameplay.CinematicLine
import com.lordofshadow.game.gameplay.CinematicMood
import com.lordofshadow.game.gameplay.DialogueSide
import com.lordofshadow.game.gameplay.EscapeBeat
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Full-screen dark-fantasy cinematic dialogue overlay.
 * Renders transparent character portrait cutouts directly on the scene without boxy frames,
 * typewriter subtitle animation, Continue button, and Skip button (only when canSkip == true).
 */
@Composable
fun CinematicDialogueOverlay(
    lines: List<CinematicLine>,
    language: GameLanguage,
    canSkip: Boolean,
    isMandatoryUnskippable: Boolean = false,
    cutoutPortraitContent: @Composable (speakerId: String, modifier: Modifier) -> Unit,
    onFinished: () -> Unit,
    onSkip: () -> Unit
) {
    if (lines.isEmpty()) {
        LaunchedEffect(Unit) { onFinished() }
        return
    }
    val effectiveCanSkip = canSkip && !isMandatoryUnskippable

    val isAr = language == GameLanguage.AR
    var lineIndex by remember(lines) { mutableIntStateOf(0) }
    val currentLine = lines[lineIndex.coerceIn(0, lines.lastIndex)]
    val fullText = currentLine.text(language)
    var revealedChars by remember(lineIndex, fullText) { mutableIntStateOf(0) }

    LaunchedEffect(lineIndex, fullText) {
        revealedChars = 0
        while (revealedChars < fullText.length) {
            delay(18L)
            revealedChars = (revealedChars + 2).coerceAtMost(fullText.length)
        }
    }

    val advanceAction = {
        if (revealedChars < fullText.length) {
            revealedChars = fullText.length
        } else if (lineIndex < lines.lastIndex) {
            lineIndex += 1
        } else {
            onFinished()
        }
    }

    val accentColor = when (currentLine.mood) {
        CinematicMood.DARK_CONFRONTATION -> GameColors.Crimson
        CinematicMood.SUSPENSE_ESCAPE -> GameColors.BrazierAmber
        CinematicMood.FAMILY_EMOTION -> GameColors.MagicalPurple
        CinematicMood.MYSTERY -> GameColors.VioletBright
        CinematicMood.BOSS_OMEN -> GameColors.RoyalGold
        CinematicMood.EPIC_FINALE -> GameColors.BrightGold
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0x98040208),
                        Color(0x28090612),
                        Color(0xD8050308)
                    )
                )
            )
            .clickable(
                enabled = !isMandatoryUnskippable,
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = advanceAction
            )
    ) {
        val isWide = maxWidth >= 600.dp
        val portraitWidth = if (isWide) 92.dp else 74.dp
        val portraitHeight = if (isWide) 108.dp else 88.dp

        // Subtle atmospheric letterbox top bar
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(if (isWide) 24.dp else 30.dp)
                .background(Color.Black.copy(alpha = 0.72f))
        )

        // Top controls row (scene indicator + optional Skip)
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                lines.forEachIndexed { idx, _ ->
                    Box(
                        modifier = Modifier
                            .size(width = if (idx == lineIndex) 20.dp else 6.dp, height = 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (idx <= lineIndex) accentColor else GameColors.Muted.copy(alpha = 0.35f)
                            )
                    )
                }
            }

            if (effectiveCanSkip) {
                OutlinedButton(
                    onClick = onSkip,
                    border = BorderStroke(1.dp, GameColors.RoyalGold.copy(alpha = 0.75f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("cinematic_skip_button")
                ) {
                    Text(
                        text = if (isAr) "تخطي" else "Skip",
                        color = GameColors.BrightGold,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.5.sp
                    )
                }
            }
        }

        // Sleek, compact bottom dialogue bar with integrated framed character portrait
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = if (isWide) 28.dp else 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                color = Color(0xE80A0712),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.70f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Compact framed bust portrait — never blocks or crowds the 3D scene
                    AnimatedContent(
                        targetState = currentLine,
                        transitionSpec = {
                            (fadeIn(tween(240)) + scaleIn(tween(260), initialScale = 0.90f)) togetherWith
                                fadeOut(tween(180))
                        },
                        label = "compact_portrait_anim"
                    ) { line ->
                        if (line.speaker.hasCutoutPortrait) {
                            Box(
                                modifier = Modifier
                                    .size(width = portraitWidth, height = portraitHeight)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(
                                                accentColor.copy(alpha = 0.24f),
                                                Color(0xF00B0814)
                                            )
                                        )
                                    )
                                    .border(1.2.dp, accentColor.copy(alpha = 0.72f), RoundedCornerShape(10.dp))
                                    .padding(top = 4.dp, start = 2.dp, end = 2.dp),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                cutoutPortraitContent(
                                    line.speaker.id,
                                    Modifier.fillMaxSize()
                                )
                            }
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(width = 44.dp, height = portraitHeight)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(accentColor.copy(alpha = 0.14f))
                                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_crystal_emblem),
                                    contentDescription = null,
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                        }
                    }

                    // Speaker header + compact subtitle + action button
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(accentColor)
                                )
                                Text(
                                    text = currentLine.speaker.displayName(language),
                                    fontSize = 13.5.sp,
                                    color = accentColor,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            val emo = currentLine.emotion(language)
                            if (emo.isNotBlank()) {
                                Surface(
                                    color = accentColor.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(99.dp),
                                    border = BorderStroke(0.7.dp, accentColor.copy(alpha = 0.42f))
                                ) {
                                    Text(
                                        text = emo,
                                        color = GameColors.Ivory.copy(alpha = 0.90f),
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = fullText.take(revealedChars),
                            fontSize = if (isWide) 14.5.sp else 13.sp,
                            lineHeight = if (isWide) 21.sp else 19.sp,
                            color = GameColors.TextWhite,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End
                        ) {
                            Button(
                                onClick = advanceAction,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = GameColors.RoyalGold,
                                    contentColor = GameColors.DeepBlack
                                ),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("cinematic_continue_button")
                            ) {
                                val label = when {
                                    revealedChars < fullText.length -> if (isAr) "إظهار" else "Reveal"
                                    lineIndex < lines.lastIndex -> if (isAr) "متابعة" else "Continue"
                                    isMandatoryUnskippable -> if (isAr) "متابعة" else "Continue"
                                    else -> if (isAr) "ابدأ القتال" else "Proceed"
                                }
                                Text(text = label, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * 15-beat automatic prison escape cinematic overlay.
 * Includes the dedicated medieval Prison Key close-up showcase modal during Beat 9.
 */
@Composable
fun AutoEscapeOverlay(
    beatIndex: Int,
    showKeyCloseUp: Boolean,
    language: GameLanguage,
    canSkip: Boolean,
    onSkip: () -> Unit
) {
    val isAr = language == GameLanguage.AR
    val beats = EscapeBeat.entries
    val safeIdx = beatIndex.coerceIn(0, beats.lastIndex)
    val activeBeat = beats[safeIdx]

    Box(modifier = Modifier.fillMaxSize()) {
        // Subtle cinematic vignette & top/bottom letterbox framing the live 3D prison renderer
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(44.dp)
                .background(Color.Black.copy(alpha = 0.85f))
        )
        Row(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isAr) "الهروب من السجن الملكي" else "THE PRISON ESCAPE",
                style = MaterialTheme.typography.labelLarge,
                color = GameColors.BrightGold,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            if (canSkip) {
                OutlinedButton(
                    onClick = onSkip,
                    border = BorderStroke(1.dp, GameColors.RoyalGold.copy(alpha = 0.72f)),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("escape_skip_button")
                ) {
                    Text(
                        text = if (isAr) "تخطي" else "Skip",
                        color = GameColors.BrightGold,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Dedicated medieval Prison Key Close-Up Showcase (Beat 9)
        AnimatedVisibility(
            visible = showKeyCloseUp,
            enter = fadeIn(tween(320)) + scaleIn(tween(360), initialScale = 0.82f),
            exit = fadeOut(tween(260)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val inf = rememberInfiniteTransition(label = "key_shimmer")
            val rotation by inf.animateFloat(
                initialValue = -10f,
                targetValue = 10f,
                animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "key_rot"
            )
            val pulse by inf.animateFloat(
                initialValue = 0f,
                targetValue = (2 * PI).toFloat(),
                animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
                label = "key_halo"
            )

            Surface(
                color = GameColors.Obsidian.copy(alpha = 0.94f),
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.8.dp, GameColors.RoyalGold.copy(alpha = 0.85f)),
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .padding(horizontal = 24.dp)
                    .testTag("prison_key_closeup")
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier.size(132.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val haloAlpha = 0.25f + 0.14f * sin(pulse)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        GameColors.BrightGold.copy(alpha = haloAlpha),
                                        GameColors.MagicalPurple.copy(alpha = 0.12f),
                                        Color.Transparent
                                    )
                                ),
                                radius = size.minDimension * 0.52f
                            )
                            val orbitX = size.width * 0.5f + cos(pulse) * size.width * 0.34f
                            val orbitY = size.height * 0.5f + sin(pulse) * size.height * 0.34f
                            drawCircle(GameColors.BrightGold.copy(alpha = 0.8f), 3.dp.toPx(), Offset(orbitX, orbitY))
                        }
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ws_prison_key),
                            contentDescription = if (isAr) "مفتاح السجن الملكي" else "Medieval Prison Key",
                            tint = Color.Unspecified,
                            modifier = Modifier
                                .size(104.dp)
                                .graphicsLayer { rotationZ = rotation }
                        )
                    }
                    Text(
                        text = if (isAr) "تم العثور على مفتاح السجن" else "PRISON KEY ACQUIRED",
                        style = MaterialTheme.typography.titleLarge,
                        color = GameColors.BrightGold,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isAr) {
                            "حديد أسود عتيق يحمل ختم الكسوف الملكي — يفتح بوابة الزنزانة الشرقية."
                        } else {
                            "Ornate forged iron etched with the Royal Eclipse Seal — unlocks the dungeon gate."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = GameColors.Silver,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        // Bottom caption bar + 15-beat progress tracker
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color(0xE8040207), Color.Black)
                    )
                )
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = activeBeat.caption(language),
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                color = GameColors.TextWhite,
                textAlign = TextAlign.Center,
                modifier = Modifier.widthIn(max = 720.dp)
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                beats.forEachIndexed { idx, _ ->
                    Box(
                        modifier = Modifier
                            .size(width = if (idx == safeIdx) 18.dp else 6.dp, height = 5.dp)
                            .clip(CircleShape)
                            .background(
                                if (idx <= safeIdx) GameColors.RoyalGold else GameColors.Muted.copy(alpha = 0.30f)
                            )
                    )
                }
            }
        }
    }
}

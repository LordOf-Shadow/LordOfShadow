package com.lordofshadow.game

import com.cinematiclife.feature.gameplay.R as GameplayR
import com.cinematiclife.core.engine.FrameClock
import com.cinematiclife.core.input.TouchInputMapper

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lordofshadow.game.gameplay.GameEvent
import com.lordofshadow.game.gameplay.GuardState
import com.lordofshadow.game.gameplay.MissionStage
import com.lordofshadow.game.gameplay.PrisonEscapeSession
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.hypot

@Composable
fun ThirdPersonGameScreen(
    chapterId: Int,
    settings: GameSettings,
    audio: GameAudio,
    initialSaveState: String?,
    onBack: () -> Unit,
    onNextChapter: () -> Unit,
    onCheckpoint: (String) -> Unit
) {
    if (chapterId != 1) {
        ChapterPreviewScreen(chapterId, settings.languageTag, onBack)
        return
    }

    val session = remember(chapterId, initialSaveState) { PrisonEscapeSession(initialSaveState) }
    var snapshot by remember(chapterId, initialSaveState) { mutableStateOf(session.snapshot()) }
    var moveX by remember { mutableFloatStateOf(0f) }
    var moveZ by remember { mutableFloatStateOf(0f) }
    var cameraYaw by remember { mutableFloatStateOf(0f) }
    var cinematic by remember(chapterId) { mutableStateOf(true) }
    var dialogueVisible by remember(chapterId) { mutableStateOf(true) }
    val openingShot = remember(chapterId) { CinematicDirector.shotFor(chapterId) }
    val language = settings.languageTag

    val frameClock = remember(session) { FrameClock() }
    LaunchedEffect(session, settings.targetFps) {
        var lastEvent = snapshot.event
        val frameDelayMs = (1000L / settings.targetFps.coerceIn(30, 120)).coerceAtLeast(8L)
        while (isActive) {
            delay(frameDelayMs)
            val deltaSeconds = frameClock.deltaSeconds(System.nanoTime())
            val worldMovement = TouchInputMapper.rotateByCamera(
                TouchInputMapper.normalize(moveX, moveZ), cameraYaw
            )
            session.update(worldMovement.x, worldMovement.z, deltaSeconds)
            snapshot = session.snapshot()
            if (snapshot.event != GameEvent.NONE && snapshot.event != lastEvent) {
                when (snapshot.event) {
                    GameEvent.FOOTSTEP -> audio.playStep()
                    GameEvent.SCRAP_THROW -> { audio.playHit(); audio.setMusicMood(GameMusicMood.STEALTH) }
                    GameEvent.KEY_STOLEN -> audio.playUi()
                    GameEvent.GATE_OPENED -> { audio.playHit(); audio.setMusicMood(GameMusicMood.ESCAPE) }
                    GameEvent.GUARD_ALERT -> { audio.playHit(); audio.setMusicMood(GameMusicMood.COMBAT) }
                    GameEvent.PLAYER_HIT, GameEvent.GUARD_HIT -> audio.playHit()
                    GameEvent.CLOAK_REVEAL -> { audio.playMagic(); audio.setMusicMood(GameMusicMood.CLOAK_REVEAL) }
                    GameEvent.ABILITY_CAST -> audio.playMagic()
                    GameEvent.NONE -> Unit
                }
            }
            lastEvent = snapshot.event
        }
    }

    LaunchedEffect(chapterId) {
        delay(openingShot.durationMs.coerceAtMost(5200L))
        cinematic = false
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        ThirdPersonWorld(
            playerX = snapshot.player.x,
            playerZ = snapshot.player.z,
            guardX = snapshot.guard.x,
            guardZ = snapshot.guard.z,
            guardVisible = snapshot.guardState != GuardState.KNOCKED_OUT && snapshot.area.name == "PRISON",
            gateOpen = snapshot.gateOpen,
            hasShadowCloak = snapshot.hasShadowCloak,
            isSanctum = snapshot.area.name == "SHADOW_SANCTUM",
            cameraYawDegrees = cameraYaw,
            onSceneReady = {},
            cinematicShot = openingShot,
            cinematic = cinematic,
            quality = settings.quality,
            targetFps = settings.targetFps,
            modifier = Modifier.fillMaxSize()
        )
        WeatherOverlay(
            if (snapshot.area.name == "PRISON") WeatherType.FOG else WeatherType.ASH,
            Modifier.fillMaxSize()
        )

        // Camera drag is separate from the left movement stick and right-side action cluster.
        Box(
            Modifier.align(Alignment.TopEnd).fillMaxWidth(0.52f).fillMaxHeight(0.67f)
                .pointerInput(Unit) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        cameraYaw = (cameraYaw + drag.x * 0.20f).coerceIn(-70f, 70f)
                    }
                }
        )

        Column(
            Modifier.align(Alignment.TopStart).padding(start = 18.dp, top = 12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                if (snapshot.area.name == "PRISON") stringResource(GameplayR.string.mission_prison) else stringResource(GameplayR.string.mission_sanctum),
                color = Color(0xFFE4C78F), fontWeight = FontWeight.Bold, fontSize = 15.sp
            )
            Text(stringResource(GameplayR.string.hero_subtitle), color = Color.White.copy(alpha = 0.75f), fontSize = 9.sp)
            StatBar(stringResource(GameplayR.string.health), snapshot.health.toInt(), Color(0xFF9E3B42))
            StatBar(stringResource(GameplayR.string.shadow_energy), snapshot.shadowEnergy.toInt(), Color(0xFF6D65B7))
        }

        Column(
            Modifier.align(Alignment.TopCenter).padding(top = 12.dp).widthIn(max = 430.dp)
                .background(Color(0xC912151D), RoundedCornerShape(10.dp)).padding(horizontal = 14.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(snapshot.objectiveFor(language), color = Color(0xFFE4C78F), fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Text(snapshot.messageFor(language), color = Color.White, fontSize = 10.sp, lineHeight = 14.sp)
        }

        Row(Modifier.align(Alignment.TopEnd).padding(12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SmallHudButton(stringResource(GameplayR.string.save)) { onCheckpoint(session.exportState()) }
            SmallHudButton(stringResource(GameplayR.string.menu)) { onCheckpoint(session.exportState()); onBack() }
        }

        if (snapshot.guardState != GuardState.KNOCKED_OUT && snapshot.area.name == "PRISON") {
            Column(Modifier.align(Alignment.TopEnd).padding(top = 58.dp, end = 16.dp)) {
                Text(stringResource(GameplayR.string.guard_awareness), color = Color.White, fontSize = 9.sp)
                AwarenessBar(snapshot.awareness)
                Text(
                    when (snapshot.guardState) {
                        GuardState.PATROL -> stringResource(GameplayR.string.guard_patrol)
                        GuardState.INVESTIGATE -> stringResource(GameplayR.string.guard_investigate)
                        GuardState.SEARCH -> stringResource(GameplayR.string.guard_search)
                        GuardState.ALERT -> stringResource(GameplayR.string.guard_alert)
                        GuardState.KNOCKED_OUT -> stringResource(GameplayR.string.guard_unconscious)
                    },
                    color = if (snapshot.guardState == GuardState.ALERT) Color(0xFFFF7777) else Color.LightGray,
                    fontSize = 9.sp
                )
            }
        }

        Column(
            Modifier.align(Alignment.BottomStart).padding(start = 20.dp, bottom = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            VirtualJoystick(onVector = { x, y -> moveX = x; moveZ = y })
            SmallHudButton(if (snapshot.sneaking) stringResource(GameplayR.string.stand) else stringResource(GameplayR.string.sneak)) { session.toggleSneak(); snapshot = session.snapshot() }
        }

        Row(
            Modifier.align(Alignment.BottomEnd).padding(17.dp),
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            if (snapshot.stage == MissionStage.DISTRACT_GUARD) {
                AbilityButton(stringResource(GameplayR.string.distract)) { session.throwScrap(); snapshot = session.snapshot(); playMissionEvent(snapshot.event, audio) }
            }
            AbilityButton(stringResource(GameplayR.string.interact)) { session.interact(); snapshot = session.snapshot(); playMissionEvent(snapshot.event, audio) }
            AbilityButton(stringResource(GameplayR.string.attack)) { session.attack(); snapshot = session.snapshot(); playMissionEvent(snapshot.event, audio); audio.playSwing() }
            if (snapshot.hasShadowCloak) {
                AbilityButton(stringResource(GameplayR.string.shadow_dash)) {
                    val yaw = Math.toRadians(cameraYaw.toDouble())
                    session.useShadowDash(-kotlin.math.sin(yaw).toFloat(), -kotlin.math.cos(yaw).toFloat())
                    snapshot = session.snapshot()
                    playMissionEvent(snapshot.event, audio)
                }
            }
        }

        AnimatedVisibility(
            visible = dialogueVisible && cinematic,
            modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(0.56f)
        ) {
            Column(
                Modifier.padding(bottom = 88.dp).background(Color(0xE512151D), RoundedCornerShape(10.dp)).padding(14.dp)
            ) {
                Text(stringResource(GameplayR.string.adam), color = Color(0xFFD8B57A), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(
                    stringResource(GameplayR.string.dialogue_adam) + "\n\n" + stringResource(GameplayR.string.dialogue_jailer),
                    color = Color.White, fontSize = 11.sp, lineHeight = 16.sp
                )
                TextButton(onClick = { dialogueVisible = false; cinematic = false }) { Text(stringResource(GameplayR.string.dialogue_continue)) }
            }
        }

        if (settings.cinematicBars && cinematic) {
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.fillMaxWidth().height(20.dp).background(Color.Black.copy(alpha = 0.84f)))
                Box(Modifier.fillMaxWidth().height(20.dp).background(Color.Black.copy(alpha = 0.84f)))
            }
        }

        if (snapshot.stage == MissionStage.COMPLETE) {
            Column(
                Modifier.align(Alignment.Center).widthIn(max = 420.dp)
                    .background(Color(0xED10131B), RoundedCornerShape(14.dp)).padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(stringResource(GameplayR.string.cloak_acquired), color = Color(0xFFE4C78F), fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                Text(stringResource(GameplayR.string.slice_completed), color = Color.White, fontSize = 12.sp)
                Spacer(Modifier.height(12.dp))
                GoldActionButton(stringResource(GameplayR.string.continue_to_city), onNextChapter)
                TextButton(onClick = { onCheckpoint(session.exportState()); onBack() }) { Text(stringResource(GameplayR.string.return_menu)) }
            }
        }
    }
}

private fun playMissionEvent(event: GameEvent, audio: GameAudio) {
    when (event) {
        GameEvent.SCRAP_THROW, GameEvent.GATE_OPENED, GameEvent.GUARD_HIT, GameEvent.PLAYER_HIT -> audio.playHit()
        GameEvent.CLOAK_REVEAL, GameEvent.ABILITY_CAST -> audio.playMagic()
        GameEvent.KEY_STOLEN -> audio.playUi()
        else -> Unit
    }
}

@Composable
private fun ChapterPreviewScreen(chapterId: Int, language: String, onBack: () -> Unit) {
    val chapter = StoryCampaign.chapters.firstOrNull { it.id == chapterId }
    Column(
        Modifier.fillMaxSize().background(Color(0xFF0B0D13)).padding(28.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(stringResource(GameplayR.string.under_development), color = Color(0xFFE4C78F), fontSize = 24.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(8.dp))
        Text(chapter?.title?.get(language) ?: chapter?.title?.get("en") ?: "Chapter $chapterId", color = Color.White, fontSize = 20.sp)
        Text(chapter?.synopsis?.get(language) ?: chapter?.synopsis?.get("en") ?: stringResource(GameplayR.string.chapter_not_ready), color = Color.LightGray, fontSize = 13.sp)
        Spacer(Modifier.height(16.dp))
        TextButton(onClick = onBack) { Text(stringResource(GameplayR.string.back)) }
    }
}

@Composable
private fun VirtualJoystick(onVector: (Float, Float) -> Unit) {
    var handle by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier.size(116.dp).clip(CircleShape).background(Color(0x663B414D))
            .pointerInput(Unit) {
                val radius = size.width * 0.34f
                detectDragGestures(
                    onDragStart = { start ->
                        val center = Offset(size.width / 2f, size.height / 2f)
                        handle = start - center
                        val length = hypot(handle.x, handle.y).coerceAtLeast(1f)
                        val scale = minOf(1f, radius / length)
                        handle *= scale
                        onVector(handle.x / radius, -handle.y / radius)
                    },
                    onDragEnd = { handle = Offset.Zero; onVector(0f, 0f) },
                    onDragCancel = { handle = Offset.Zero; onVector(0f, 0f) }
                ) { change, drag ->
                    change.consume()
                    val candidate = handle + drag
                    val length = hypot(candidate.x, candidate.y).coerceAtLeast(1f)
                    val scale = minOf(1f, radius / length)
                    handle = candidate * scale
                    onVector((handle.x / radius).coerceIn(-1f, 1f), (-handle.y / radius).coerceIn(-1f, 1f))
                }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Color.White.copy(alpha = 0.16f), radius = size.minDimension * 0.43f, center = center)
            drawCircle(Color(0xFFC8A66B).copy(alpha = 0.78f), radius = size.minDimension * 0.19f, center = center + handle)
        }
    }
}

@Composable
private fun AwarenessBar(value: Float) {
    Box(Modifier.width(105.dp).height(6.dp).background(Color.DarkGray, CircleShape)) {
        Box(Modifier.fillMaxWidth((value / 100f).coerceIn(0f, 1f)).fillMaxHeight().background(Color(0xFFD45A4C), CircleShape))
    }
}

@Composable
private fun StatBar(label: String, value: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(label, color = Color.White, fontSize = 8.sp)
        Box(Modifier.width(100.dp).height(6.dp).background(Color.DarkGray, CircleShape)) {
            Box(Modifier.fillMaxWidth((value / 100f).coerceIn(0f, 1f)).fillMaxHeight().background(color, CircleShape))
        }
        Text("$value", color = Color.White, fontSize = 8.sp)
    }
}

@Composable
private fun SmallHudButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xAA171B24)),
        shape = RoundedCornerShape(8.dp)
    ) { Text(label, fontSize = 10.sp, color = Color.White) }
}

@Composable
private fun AbilityButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        modifier = Modifier.sizeIn(minWidth = 58.dp, minHeight = 54.dp),
        contentPadding = PaddingValues(8.dp),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xCC9B7544))
    ) { Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color.White) }
}

@Composable
private fun GoldActionButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA9834E), contentColor = Color(0xFF15110A)),
        shape = RoundedCornerShape(8.dp)
    ) { Text(label, fontWeight = FontWeight.Bold) }
}

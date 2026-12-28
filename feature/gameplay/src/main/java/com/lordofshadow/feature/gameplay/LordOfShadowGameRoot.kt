package com.lordofshadow.feature.gameplay

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DirectionsRun
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lordofshadow.core.common.GameLanguage
import com.lordofshadow.core.common.GraphicsQuality
import com.lordofshadow.core.engine.FrameClock
import com.lordofshadow.core.graphics.ShadowMiniMap
import com.lordofshadow.core.graphics.ShadowWorldCanvas
import com.lordofshadow.core.input.MoveInput
import com.lordofshadow.core.input.TouchInputMapper
import com.lordofshadow.data.content.ContentRepository
import com.lordofshadow.game.gameplay.AudioCue
import com.lordofshadow.game.gameplay.CheckpointData
import com.lordofshadow.game.gameplay.GameRegion
import com.lordofshadow.game.gameplay.GameScreenMode
import com.lordofshadow.game.gameplay.GameSettings
import com.lordofshadow.game.gameplay.GameSimulation
import com.lordofshadow.game.gameplay.WorldBlueprint
import com.lordofshadow.game.gameplay.WorldState
import kotlin.math.roundToInt

@Composable
fun LordOfShadowGameRoot(
    hasSavedCheckpoint: Boolean,
    savedCheckpoint: CheckpointData,
    settings: GameSettings,
    bodyFont: FontFamily = FontFamily.SansSerif,
    displayFont: FontFamily = FontFamily.Serif,
    onUpdateSettings: (GameSettings) -> Unit,
    onSaveCheckpoint: (CheckpointData) -> Unit,
    onResetCheckpoint: () -> Unit,
    onAudioCue: (AudioCue) -> Unit,
    emblemContent: @Composable () -> Unit
) {
    val strings = remember(settings.language) { localizedStrings(settings.language) }
    val isArabic = settings.language == GameLanguage.AR
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    var world by remember {
        mutableStateOf(
            WorldBlueprint.buildPrison(null, settings.language).copy(screenMode = GameScreenMode.MENU)
        )
    }
    var moveInput by remember { mutableStateOf(MoveInput.Zero) }
    var cameraYawOffset by remember { mutableFloatStateOf(0f) }
    var showSettings by remember { mutableStateOf(false) }
    var showCodex by remember { mutableStateOf(false) }

    val frameClock = remember { FrameClock() }

    BackHandler(enabled = showSettings || showCodex || world.screenMode == GameScreenMode.PLAYING || world.screenMode == GameScreenMode.PAUSED) {
        when {
            showSettings -> showSettings = false
            showCodex -> showCodex = false
            world.screenMode == GameScreenMode.PLAYING -> {
                moveInput = MoveInput.Zero
                world = world.copy(screenMode = GameScreenMode.PAUSED)
            }
            world.screenMode == GameScreenMode.PAUSED -> world = world.copy(screenMode = GameScreenMode.PLAYING)
        }
    }

    LaunchedEffect(world.screenMode) {
        if (world.screenMode == GameScreenMode.MENU) {
            onAudioCue(AudioCue.MENU_MUSIC)
            onAudioCue(AudioCue.AMBIENT_PRISON_DRONE)
        } else if (world.screenMode == GameScreenMode.PLAYING) {
            frameClock.reset()
            onAudioCue(world.activeMusicCue)
            onAudioCue(world.activeAmbientCue)
            while (true) {
                withFrameNanos { now ->
                    val dt = frameClock.tick(now)
                    val mapped = TouchInputMapper.toWorldSpace(moveInput, 0f)
                    val result = GameSimulation.step(world, mapped.x, mapped.y, dt, settings.language)
                    world = result.state
                    result.events.forEach(onAudioCue)
                    result.checkpointToSave?.let(onSaveCheckpoint)
                }
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        LordOfShadowTheme(isArabic = isArabic, bodyFont = bodyFont, displayFont = displayFont) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                ShadowWorldCanvas(
                    world = world,
                    cameraYawOffset = cameraYawOffset,
                    quality = settings.quality,
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(world.screenMode) {
                            if (world.screenMode == GameScreenMode.PLAYING) {
                                detectDragGestures { _, drag ->
                                    cameraYawOffset = (cameraYawOffset + drag.x * 0.008f).coerceIn(-0.85f, 0.85f)
                                }
                            }
                        }
                )

                when (world.screenMode) {
                    GameScreenMode.MENU -> TitleMenuOverlay(
                        strings = strings,
                        hasSavedCheckpoint = hasSavedCheckpoint,
                        emblemContent = emblemContent,
                        onNewGame = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            onResetCheckpoint()
                            world = WorldBlueprint.buildPrison(null, settings.language)
                        },
                        onContinue = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            world = if (savedCheckpoint.region == GameRegion.CRYPT) {
                                WorldBlueprint.buildCrypt(savedCheckpoint, settings.language)
                            } else {
                                WorldBlueprint.buildPrison(savedCheckpoint, settings.language)
                            }
                        },
                        onOpenCodex = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            showCodex = true
                        },
                        onOpenSettings = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            showSettings = true
                        }
                    )

                    GameScreenMode.PLAYING -> ActiveGameplayHud(
                        strings = strings,
                        world = world,
                        onMoveInput = { moveInput = it },
                        onInteract = {
                            val res = GameSimulation.triggerInteract(world, settings.language)
                            world = res.state
                            res.events.forEach(onAudioCue)
                            res.checkpointToSave?.let(onSaveCheckpoint)
                        },
                        onDistract = {
                            val res = GameSimulation.triggerDistract(world, settings.language)
                            world = res.state
                            res.events.forEach(onAudioCue)
                        },
                        onParry = {
                            val res = GameSimulation.triggerParry(world)
                            world = res.state
                            res.events.forEach(onAudioCue)
                        },
                        onStrike = {
                            val res = GameSimulation.triggerStrike(world, settings.language)
                            world = res.state
                            res.events.forEach(onAudioCue)
                            res.checkpointToSave?.let(onSaveCheckpoint)
                        },
                        onDash = {
                            val res = GameSimulation.triggerDash(world, settings.language)
                            world = res.state
                            res.events.forEach(onAudioCue)
                        },
                        onToggleStealth = {
                            val res = GameSimulation.toggleStealth(world)
                            world = res.state
                            res.events.forEach(onAudioCue)
                        },
                        onPause = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            moveInput = MoveInput.Zero
                            world = world.copy(screenMode = GameScreenMode.PAUSED)
                        }
                    )

                    GameScreenMode.PAUSED -> PauseOverlay(
                        strings = strings,
                        region = world.region,
                        onResume = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            world = world.copy(screenMode = GameScreenMode.PLAYING)
                        },
                        onOpenCodex = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            showCodex = true
                        },
                        onOpenSettings = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            showSettings = true
                        },
                        onRestart = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            world = if (world.region == GameRegion.CRYPT) {
                                WorldBlueprint.buildCrypt(null, settings.language)
                            } else {
                                WorldBlueprint.buildPrison(null, settings.language)
                            }
                        },
                        onMainMenu = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            world = world.copy(screenMode = GameScreenMode.MENU)
                        }
                    )

                    GameScreenMode.CAUGHT -> OutcomeOverlay(
                        title = strings.caughtTitle,
                        body = strings.caughtBody,
                        accent = ShadowColors.Crimson,
                        primaryLabel = strings.retryCheckpoint,
                        onPrimary = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            world = if (savedCheckpoint.region == GameRegion.CRYPT) {
                                WorldBlueprint.buildCrypt(savedCheckpoint, settings.language)
                            } else {
                                WorldBlueprint.buildPrison(
                                    if (savedCheckpoint.hasSavedProgress) savedCheckpoint else null,
                                    settings.language
                                )
                            }
                        },
                        secondaryLabel = strings.mainMenu,
                        onSecondary = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            world = world.copy(screenMode = GameScreenMode.MENU)
                        }
                    )

                    GameScreenMode.VICTORY -> OutcomeOverlay(
                        title = strings.victoryTitle,
                        body = strings.victoryBody,
                        accent = ShadowColors.Violet,
                        primaryLabel = strings.exploreCrypt,
                        onPrimary = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            world = world.copy(screenMode = GameScreenMode.PLAYING)
                        },
                        secondaryLabel = strings.codex,
                        onSecondary = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            showCodex = true
                        }
                    )
                }

                if (showSettings) {
                    SettingsDialog(
                        strings = strings,
                        settings = settings,
                        onUpdateSettings = { updated ->
                            onUpdateSettings(updated)
                            if (updated.language != settings.language) {
                                world = world.copy(
                                    objectiveText = if (world.region == GameRegion.CRYPT) {
                                        WorldBlueprint.cryptObjective(
                                            world.seals.count { it.activated },
                                            world.seals.size,
                                            world.player.hasCloak,
                                            updated.language
                                        )
                                    } else {
                                        WorldBlueprint.prisonObjective(
                                            world.player.hasKey,
                                            world.gateOpened,
                                            world.bossDefeated,
                                            updated.language
                                        )
                                    }
                                )
                            }
                        },
                        onDismiss = { showSettings = false }
                    )
                }

                if (showCodex) {
                    CampaignCodexDialog(
                        strings = strings,
                        isArabic = isArabic,
                        onPreviewAudio = { music, ambient ->
                            onAudioCue(music)
                            onAudioCue(ambient)
                        },
                        onDismiss = {
                            showCodex = false
                            if (world.screenMode == GameScreenMode.MENU) {
                                onAudioCue(AudioCue.MENU_MUSIC)
                                onAudioCue(AudioCue.AMBIENT_PRISON_DRONE)
                            } else {
                                onAudioCue(world.activeMusicCue)
                                onAudioCue(world.activeAmbientCue)
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun TitleMenuOverlay(
    strings: UiStrings,
    hasSavedCheckpoint: Boolean,
    emblemContent: @Composable () -> Unit,
    onNewGame: () -> Unit,
    onContinue: () -> Unit,
    onOpenCodex: () -> Unit,
    onOpenSettings: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(Color(0xEE0D0B12), Color(0xA60E0C14), Color(0xDD0D0B12))
                )
            )
            .padding(horizontal = 36.dp, vertical = 20.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1.2f),
                verticalArrangement = Arrangement.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(58.dp)) { emblemContent() }
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = strings.eyebrow,
                        style = MaterialTheme.typography.labelMedium,
                        color = ShadowColors.Gold
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = strings.title,
                    style = MaterialTheme.typography.displaySmall,
                    color = ShadowColors.Ivory
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = strings.tagline,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ShadowColors.Muted,
                    modifier = Modifier.widthIn(max = 430.dp)
                )
            }

            Spacer(Modifier.width(20.dp))

            Column(
                modifier = Modifier.width(240.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (hasSavedCheckpoint) {
                    Button(
                        onClick = onContinue,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ShadowColors.Gold,
                            contentColor = ShadowColors.Obsidian
                        ),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("continue_button")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(strings.continueGame, fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = onNewGame,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasSavedCheckpoint) ShadowColors.SurfaceRaised else ShadowColors.Gold,
                        contentColor = if (hasSavedCheckpoint) ShadowColors.Ivory else ShadowColors.Obsidian
                    ),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("new_game_button")
                ) {
                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.newGame, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenCodex,
                    border = BorderStroke(1.dp, ShadowColors.Gold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("campaign_button")
                ) {
                    Icon(Icons.Default.Book, contentDescription = null, modifier = Modifier.size(18.dp), tint = ShadowColors.Gold)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.codex, color = ShadowColors.Ivory)
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    border = BorderStroke(1.dp, ShadowColors.Muted.copy(alpha = 0.42f)),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("settings_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp), tint = ShadowColors.Muted)
                    Spacer(Modifier.width(8.dp))
                    Text(strings.settings, color = ShadowColors.Ivory)
                }
            }
        }
    }
}

@Composable
private fun ActiveGameplayHud(
    strings: UiStrings,
    world: WorldState,
    onMoveInput: (MoveInput) -> Unit,
    onInteract: () -> Unit,
    onDistract: () -> Unit,
    onParry: () -> Unit,
    onStrike: () -> Unit,
    onDash: () -> Unit,
    onToggleStealth: () -> Unit,
    onPause: () -> Unit
) {
    val activeBoss = world.guards.firstOrNull { it.isBoss && it.alive && world.bossEncounterActive }

    Box(modifier = Modifier.fillMaxSize().padding(14.dp)) {
        // Top start: Status + Mini-Map
        Column(
            modifier = Modifier.align(Alignment.TopStart),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(
                color = ShadowColors.Obsidian.copy(alpha = 0.84f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ShadowColors.Gold.copy(alpha = 0.28f))
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp).width(184.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (world.region == GameRegion.CRYPT) strings.regionCrypt else strings.regionPrison,
                            style = MaterialTheme.typography.labelMedium,
                            color = ShadowColors.Gold
                        )
                        if (world.player.hasKey && world.region == GameRegion.PRISON) {
                            Icon(Icons.Default.Key, contentDescription = null, tint = ShadowColors.GoldBright, modifier = Modifier.size(15.dp))
                        }
                        if (world.region == GameRegion.CRYPT) {
                            Text(
                                text = "${strings.sealsLabel} ${world.seals.count { it.activated }}/3",
                                style = MaterialTheme.typography.labelMedium,
                                color = ShadowColors.Violet
                            )
                        }
                    }
                    Spacer(Modifier.height(5.dp))
                    LinearProgressIndicator(
                        progress = { (world.player.health / world.player.maxHealth).coerceIn(0f, 1f) },
                        color = ShadowColors.Crimson,
                        trackColor = Color(0xFF332127),
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                    )
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { (world.player.energy / world.player.maxEnergy).coerceIn(0f, 1f) },
                        color = ShadowColors.Violet,
                        trackColor = Color(0xFF231D33),
                        modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
                    )
                }
            }
            ShadowMiniMap(world = world)
        }

        // Top center: Boss Health Bar OR Objective Pill
        Column(
            modifier = Modifier.align(Alignment.TopCenter),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (activeBoss != null) {
                Surface(
                    color = ShadowColors.Obsidian.copy(alpha = 0.90f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ShadowColors.Crimson.copy(alpha = 0.65f)),
                    modifier = Modifier.width(300.dp)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(activeBoss.name, style = MaterialTheme.typography.labelMedium, color = ShadowColors.GoldBright, fontWeight = FontWeight.Bold)
                            Text("${activeBoss.health.toInt()}/${activeBoss.maxHealth.toInt()}", style = MaterialTheme.typography.labelMedium, color = ShadowColors.Muted)
                        }
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (activeBoss.health / activeBoss.maxHealth).coerceIn(0f, 1f) },
                            color = ShadowColors.Crimson,
                            trackColor = Color(0xFF2B171D),
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape)
                        )
                    }
                }
            } else {
                Surface(
                    color = ShadowColors.Obsidian.copy(alpha = 0.80f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, ShadowColors.Gold.copy(alpha = 0.28f)),
                    modifier = Modifier.widthIn(max = 350.dp)
                ) {
                    Text(
                        text = world.objectiveText,
                        style = MaterialTheme.typography.labelMedium,
                        color = ShadowColors.Ivory,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }

        // Top end: Checkpoint Toast + Pause
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(visible = world.checkpointFlashTimer > 0f, enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    color = ShadowColors.Violet.copy(alpha = 0.28f),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, ShadowColors.Violet)
                ) {
                    Text(
                        text = strings.checkpointSaved,
                        style = MaterialTheme.typography.labelMedium,
                        color = ShadowColors.Ivory,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
            Surface(
                color = ShadowColors.Obsidian.copy(alpha = 0.84f),
                shape = CircleShape,
                border = BorderStroke(1.dp, ShadowColors.Gold.copy(alpha = 0.35f))
            ) {
                IconButton(onClick = onPause, modifier = Modifier.testTag("pause_button")) {
                    Icon(Icons.Default.Pause, contentDescription = strings.paused, tint = ShadowColors.Gold)
                }
            }
        }

        // Bottom center: Dialogue cue
        AnimatedVisibility(
            visible = world.dialogue != null,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp)
        ) {
            world.dialogue?.let { cue ->
                Surface(
                    color = ShadowColors.Obsidian.copy(alpha = 0.90f),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, ShadowColors.Gold.copy(alpha = 0.35f)),
                    modifier = Modifier.widthIn(max = 390.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(cue.speaker, style = MaterialTheme.typography.labelMedium, color = ShadowColors.Gold)
                        Text(cue.text, style = MaterialTheme.typography.bodyMedium, color = ShadowColors.Ivory, textAlign = TextAlign.Center, maxLines = 2)
                    }
                }
            }
        }

        // Physical bottom-left movement stick (forced LTR delta mapping so stick always moves naturally)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            VirtualJoystick(
                onInputChanged = onMoveInput,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 8.dp, bottom = 4.dp)
                    .testTag("virtual_joystick")
            )
        }

        // Bottom end: Rich Combat Action Cluster
        Column(
            modifier = Modifier.align(Alignment.BottomEnd),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(visible = world.interactPrompt != null, enter = fadeIn(), exit = fadeOut()) {
                world.interactPrompt?.let { prompt ->
                    Button(
                        onClick = onInteract,
                        colors = ButtonDefaults.buttonColors(containerColor = ShadowColors.Gold, contentColor = ShadowColors.Obsidian),
                        modifier = Modifier.height(48.dp).testTag("interact_button")
                    ) {
                        Icon(Icons.Default.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(prompt.label, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                ActionCircleButton(
                    icon = Icons.Default.VisibilityOff,
                    label = if (world.player.isCrouching) strings.hidden else strings.stealth,
                    active = world.player.isCrouching,
                    accent = ShadowColors.Gold,
                    testTag = "stealth_button",
                    onClick = onToggleStealth
                )
                ActionCircleButton(
                    icon = Icons.Default.Bolt,
                    label = "${strings.distract} (${world.distractCharges})",
                    active = world.distractCooldown <= 0f && world.distractCharges > 0,
                    accent = ShadowColors.GoldBright,
                    testTag = "distract_button",
                    onClick = onDistract
                )
                ActionCircleButton(
                    icon = Icons.Default.Security,
                    label = strings.parry,
                    active = world.player.parryCooldown <= 0f,
                    accent = ShadowColors.GoldBright,
                    testTag = "parry_button",
                    onClick = onParry
                )
                ActionCircleButton(
                    icon = Icons.Default.DirectionsRun,
                    label = if (world.player.dashUnlocked) strings.dash else strings.dodge,
                    active = world.player.dashCooldown <= 0f,
                    accent = if (world.player.dashUnlocked) ShadowColors.Violet else ShadowColors.Ivory,
                    testTag = "dash_button",
                    onClick = onDash
                )
                ActionCircleButton(
                    icon = Icons.Default.Shield,
                    label = strings.strike,
                    active = world.player.attackCooldown <= 0f,
                    accent = ShadowColors.Crimson,
                    testTag = "strike_button",
                    onClick = onStrike
                )
            }
        }
    }
}

@Composable
private fun VirtualJoystick(
    onInputChanged: (MoveInput) -> Unit,
    modifier: Modifier = Modifier
) {
    val maxRadius = 62f
    var knobX by remember { mutableFloatStateOf(0f) }
    var knobY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .size(116.dp)
            .clip(CircleShape)
            .background(ShadowColors.Obsidian.copy(alpha = 0.54f))
            .pointerInput(Unit) {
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
                        val nx = knobX + dragAmount.x
                        val ny = knobY + dragAmount.y
                        val dist = kotlin.math.sqrt(nx * nx + ny * ny)
                        if (dist > maxRadius) {
                            val scale = maxRadius / dist
                            knobX = nx * scale
                            knobY = ny * scale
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
        Surface(
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(1.5.dp, ShadowColors.Gold.copy(alpha = 0.35f)),
            modifier = Modifier.size(106.dp)
        ) {}
        Surface(
            shape = CircleShape,
            color = ShadowColors.Gold.copy(alpha = 0.65f),
            border = BorderStroke(1.5.dp, ShadowColors.Ivory.copy(alpha = 0.6f)),
            modifier = Modifier.offset { IntOffset(knobX.roundToInt(), knobY.roundToInt()) }.size(44.dp)
        ) {}
    }
}

@Composable
private fun ActionCircleButton(
    icon: ImageVector,
    label: String,
    active: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(
            shape = CircleShape,
            color = ShadowColors.Obsidian.copy(alpha = if (active) 0.90f else 0.55f),
            border = BorderStroke(1.5.dp, if (active) accent else ShadowColors.Muted.copy(alpha = 0.3f)),
            modifier = Modifier
                .size(50.dp)
                .clip(CircleShape)
                .clickable(onClick = onClick)
                .testTag(testTag)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = label, tint = if (active) accent else ShadowColors.Muted, modifier = Modifier.size(22.dp))
            }
        }
        Spacer(Modifier.height(2.dp))
        Text(text = label, fontSize = 10.sp, color = if (active) ShadowColors.Ivory else ShadowColors.Muted, maxLines = 1)
    }
}

@Composable
private fun PauseOverlay(
    strings: UiStrings,
    region: GameRegion,
    onResume: () -> Unit,
    onOpenCodex: () -> Unit,
    onOpenSettings: () -> Unit,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xBB09070D)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ShadowColors.Obsidian,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, ShadowColors.Gold.copy(alpha = 0.4f)),
            modifier = Modifier.width(300.dp)
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (region == GameRegion.CRYPT) strings.regionCrypt else strings.regionPrison,
                    style = MaterialTheme.typography.labelMedium,
                    color = ShadowColors.Gold
                )
                Text(strings.paused, style = MaterialTheme.typography.headlineSmall, color = ShadowColors.Ivory)
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(containerColor = ShadowColors.Gold, contentColor = ShadowColors.Obsidian),
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resume_button")
                ) { Text(strings.resume, fontWeight = FontWeight.Bold) }
                OutlinedButton(onClick = onOpenCodex, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text(strings.codex, color = ShadowColors.Ivory)
                }
                OutlinedButton(onClick = onOpenSettings, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text(strings.settings, color = ShadowColors.Ivory)
                }
                OutlinedButton(onClick = onRestart, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = ShadowColors.Muted)
                    Spacer(Modifier.width(6.dp))
                    Text(strings.restartRegion, color = ShadowColors.Ivory)
                }
                OutlinedButton(onClick = onMainMenu, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    Text(strings.mainMenu, color = ShadowColors.Muted)
                }
            }
        }
    }
}

@Composable
private fun OutcomeOverlay(
    title: String,
    body: String,
    accent: Color,
    primaryLabel: String,
    onPrimary: () -> Unit,
    secondaryLabel: String,
    onSecondary: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xCC09070D)),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ShadowColors.Obsidian,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.5.dp, accent.copy(alpha = 0.65f)),
            modifier = Modifier.widthIn(max = 430.dp).padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(title, style = MaterialTheme.typography.headlineSmall, color = accent, textAlign = TextAlign.Center)
                Spacer(Modifier.height(10.dp))
                Text(body, style = MaterialTheme.typography.bodyMedium, color = ShadowColors.Ivory, textAlign = TextAlign.Center)
                Spacer(Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onPrimary,
                        colors = ButtonDefaults.buttonColors(containerColor = ShadowColors.Gold, contentColor = ShadowColors.Obsidian),
                        modifier = Modifier.height(48.dp)
                    ) { Text(primaryLabel, fontWeight = FontWeight.Bold) }
                    OutlinedButton(onClick = onSecondary, modifier = Modifier.height(48.dp)) {
                        Text(secondaryLabel, color = ShadowColors.Ivory)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsDialog(
    strings: UiStrings,
    settings: GameSettings,
    onUpdateSettings: (GameSettings) -> Unit,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xAA000000)).clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ShadowColors.Obsidian,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, ShadowColors.Gold.copy(alpha = 0.45f)),
            modifier = Modifier.widthIn(max = 440.dp).clickable(enabled = false) {}.padding(12.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.settings, style = MaterialTheme.typography.headlineSmall, color = ShadowColors.Ivory)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = ShadowColors.Muted)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(if (settings.musicEnabled) Icons.Default.VolumeUp else Icons.Default.VolumeOff, contentDescription = null, tint = ShadowColors.Gold)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.musicLabel, color = ShadowColors.Ivory, fontSize = 13.sp)
                    }
                    Switch(checked = settings.musicEnabled, onCheckedChange = { onUpdateSettings(settings.copy(musicEnabled = it)) })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WaterDrop, contentDescription = null, tint = ShadowColors.Violet)
                        Spacer(Modifier.width(8.dp))
                        Text(strings.ambienceLabel, color = ShadowColors.Ivory, fontSize = 13.sp)
                    }
                    Switch(checked = settings.ambienceEnabled, onCheckedChange = { onUpdateSettings(settings.copy(ambienceEnabled = it)) })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(strings.sfxLabel, color = ShadowColors.Ivory, fontSize = 13.sp)
                    Switch(checked = settings.sfxEnabled, onCheckedChange = { onUpdateSettings(settings.copy(sfxEnabled = it)) })
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(strings.qualityLabel, style = MaterialTheme.typography.labelMedium, color = ShadowColors.Gold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        GraphicsQuality.entries.forEach { q ->
                            val selected = settings.quality == q
                            OutlinedButton(
                                onClick = { onUpdateSettings(settings.copy(quality = q)) },
                                border = BorderStroke(1.dp, if (selected) ShadowColors.Gold else ShadowColors.Muted.copy(alpha = 0.3f)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(q.label, fontSize = 11.sp, color = if (selected) ShadowColors.Gold else ShadowColors.Muted)
                            }
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(strings.languageLabel, style = MaterialTheme.typography.labelMedium, color = ShadowColors.Gold)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GameLanguage.entries.take(3).forEach { lang ->
                            val selected = settings.language == lang
                            OutlinedButton(
                                onClick = { onUpdateSettings(settings.copy(language = lang)) },
                                border = BorderStroke(1.dp, if (selected) ShadowColors.Violet else ShadowColors.Muted.copy(alpha = 0.3f)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text(lang.label, fontSize = 11.sp, color = if (selected) ShadowColors.Ivory else ShadowColors.Muted) }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        GameLanguage.entries.drop(3).forEach { lang ->
                            val selected = settings.language == lang
                            OutlinedButton(
                                onClick = { onUpdateSettings(settings.copy(language = lang)) },
                                border = BorderStroke(1.dp, if (selected) ShadowColors.Violet else ShadowColors.Muted.copy(alpha = 0.3f)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) { Text(lang.label, fontSize = 11.sp, color = if (selected) ShadowColors.Ivory else ShadowColors.Muted) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CampaignCodexDialog(
    strings: UiStrings,
    isArabic: Boolean,
    onPreviewAudio: (AudioCue, AudioCue) -> Unit,
    onDismiss: () -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf(strings.chaptersTab, strings.charactersTab, strings.abilitiesTab)

    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xCC060509)).padding(16.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = ShadowColors.Obsidian,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, ShadowColors.Gold.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxHeight(0.92f).widthIn(max = 650.dp).fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.codexTitle, style = MaterialTheme.typography.headlineSmall, color = ShadowColors.Gold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = null, tint = ShadowColors.Muted)
                    }
                }
                TabRow(selectedTabIndex = tabIndex, containerColor = Color.Transparent, contentColor = ShadowColors.Gold) {
                    tabs.forEachIndexed { idx, title ->
                        Tab(selected = tabIndex == idx, onClick = { tabIndex = idx }, text = { Text(title, fontSize = 12.sp) })
                    }
                }
                Spacer(Modifier.height(10.dp))
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
                    when (tabIndex) {
                        0 -> items(ContentRepository.chapters) { ch ->
                            Surface(
                                color = ShadowColors.SurfaceDark,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, if (ch.playable) ShadowColors.Gold.copy(alpha = 0.55f) else Color.Transparent)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${ch.number}. ${if (isArabic) ch.titleAr else ch.titleEn}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ShadowColors.Ivory
                                        )
                                        Text(
                                            "${if (isArabic) ch.locationAr else ch.locationEn} • ${if (isArabic) ch.conflictAr else ch.conflictEn}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ShadowColors.Muted
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = { onPreviewAudio(ch.musicCue, ch.ambientCue) },
                                        border = BorderStroke(1.dp, ShadowColors.Violet.copy(alpha = 0.6f)),
                                        modifier = Modifier.height(48.dp)
                                    ) {
                                        Icon(Icons.Default.MusicNote, contentDescription = strings.playPreview, tint = ShadowColors.Violet, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            if (ch.playable) strings.playableBadge else strings.playPreview,
                                            fontSize = 11.sp,
                                            color = if (ch.playable) ShadowColors.Gold else ShadowColors.Ivory
                                        )
                                    }
                                }
                            }
                        }
                        1 -> items(ContentRepository.characters) { c ->
                            Surface(color = ShadowColors.SurfaceDark, shape = RoundedCornerShape(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "${if (isArabic) c.nameAr else c.nameEn} — ${if (isArabic) c.roleAr else c.roleEn}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = ShadowColors.Ivory
                                        )
                                        Text(
                                            if (isArabic) c.powerAr else c.powerEn,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = ShadowColors.Muted
                                        )
                                    }
                                    Text(
                                        if (c.playableInSlice) strings.inSliceBadge else strings.plannedBadge,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (c.playableInSlice) ShadowColors.Gold else ShadowColors.Violet
                                    )
                                }
                            }
                        }
                        else -> items(ContentRepository.abilities) { ab ->
                            Surface(color = ShadowColors.SurfaceDark, shape = RoundedCornerShape(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(if (isArabic) ab.nameAr else ab.nameEn, style = MaterialTheme.typography.titleMedium, color = ShadowColors.Ivory)
                                        Text(if (isArabic) ab.summaryAr else ab.summaryEn, style = MaterialTheme.typography.bodyMedium, color = ShadowColors.Muted)
                                    }
                                    Text(
                                        if (ab.unlockedInSlice) strings.inSliceBadge else strings.plannedBadge,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (ab.unlockedInSlice) ShadowColors.Violet else ShadowColors.Muted
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

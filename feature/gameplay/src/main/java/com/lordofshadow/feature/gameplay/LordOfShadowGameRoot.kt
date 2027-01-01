package com.lordofshadow.feature.gameplay

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.lordofshadow.core.common.GameLanguage
import com.lordofshadow.core.engine.FrameClock
import com.lordofshadow.core.graphics.gl.RenderTelemetry
import com.lordofshadow.core.graphics.gl.ShadowWorld3DView
import com.lordofshadow.core.input.MoveInput
import com.lordofshadow.feature.gameplay.config.DeveloperConfig
import com.lordofshadow.feature.gameplay.config.SocialPlatform
import com.lordofshadow.feature.gameplay.ui.about.AboutScreen
import com.lordofshadow.feature.gameplay.ui.cinematic.AutoEscapeOverlay
import com.lordofshadow.feature.gameplay.ui.cinematic.CinematicDialogueOverlay
import com.lordofshadow.feature.gameplay.ui.dialogs.CharacterGalleryDialog
import com.lordofshadow.feature.gameplay.ui.hud.GameplayHud
import com.lordofshadow.feature.gameplay.ui.hud.HudLayoutEditorOverlay
import com.lordofshadow.feature.gameplay.ui.mainmenu.AchievementsDialog
import com.lordofshadow.feature.gameplay.ui.mainmenu.GothicCampaignDialog
import com.lordofshadow.feature.gameplay.ui.mainmenu.GothicConfirmDialog
import com.lordofshadow.feature.gameplay.ui.mainmenu.GothicSettingsDialog
import com.lordofshadow.feature.gameplay.ui.mainmenu.LegalDocumentDialog
import com.lordofshadow.feature.gameplay.ui.mainmenu.MainMenuScreen
import com.lordofshadow.feature.gameplay.ui.mainmenu.MenuDialog
import com.lordofshadow.feature.gameplay.ui.mainmenu.NotificationsDialog
import com.lordofshadow.feature.gameplay.ui.mainmenu.RewardsDialog
import com.lordofshadow.feature.gameplay.ui.mainmenu.SettingsTab
import com.lordofshadow.feature.gameplay.ui.mainmenu.SocialUnconfiguredDialog
import com.lordofshadow.feature.gameplay.ui.pause.PauseMenuOverlay
import com.lordofshadow.feature.gameplay.ui.shop.WeaponShopDialog
import com.lordofshadow.feature.gameplay.ui.theme.GameTheme
import com.lordofshadow.game.gameplay.AudioCue
import com.lordofshadow.game.gameplay.CheckpointData
import com.lordofshadow.game.gameplay.CinematicLine
import com.lordofshadow.game.gameplay.CinematicScripts
import com.lordofshadow.game.gameplay.GameRegion
import com.lordofshadow.game.gameplay.GameScreenMode
import com.lordofshadow.game.gameplay.GameSettings
import com.lordofshadow.game.gameplay.GameSimulation
import com.lordofshadow.game.gameplay.WorldBlueprint

@Composable
fun LordOfShadowGameRoot(
    hasSavedCheckpoint: Boolean,
    savedCheckpoint: CheckpointData,
    settings: GameSettings,
    bodyFont: FontFamily = FontFamily.SansSerif,
    displayFont: FontFamily = FontFamily.Serif,
    arabicDisplayFont: FontFamily = bodyFont,
    onUpdateSettings: (GameSettings) -> Unit,
    onSaveCheckpoint: (CheckpointData) -> Unit,
    onResetCheckpoint: () -> Unit,
    onAudioCue: (AudioCue) -> Unit,
    onDialogueDuckingChanged: (Boolean) -> Unit = {},
    onPlayVoiceLine: (String?, (() -> Unit)?) -> Boolean = { _, _ -> false },
    onStopVoiceLine: () -> Unit = {},
    onFireProximityChanged: (Float) -> Unit = {},
    onFountainProximityChanged: (Float) -> Unit = {},
    onEnemyFootstepsProximityChanged: (Float) -> Unit = {},
    onWindNightAmbienceChanged: (Float, Float) -> Unit = { _, _ -> },
    backgroundContent: @Composable (Modifier) -> Unit = { Box(it.background(ShadowColors.Obsidian)) },
    emblemContent: @Composable () -> Unit,
    logoContent: (@Composable (Modifier) -> Unit)? = null,
    portraitContent: @Composable () -> Unit = emblemContent,
    characterPortraitContent: @Composable (String) -> Unit = { portraitContent() },
    cutoutPortraitContent: @Composable (speakerId: String, modifier: Modifier) -> Unit = { _, _ -> },
    onExitApp: () -> Unit = {}
) {
    val context = LocalContext.current
    val strings = remember(settings.language) { localizedStrings(settings.language) }
    val isArabic = settings.language == GameLanguage.AR
    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    val todayEpochDay = remember { System.currentTimeMillis() / 86_400_000L }

    var world by remember {
        mutableStateOf(
            WorldBlueprint.buildPrison(null, settings.language).copy(screenMode = GameScreenMode.MENU)
        )
    }
    var moveInput by remember { mutableStateOf(MoveInput.Zero) }
    var cameraYawOffset by remember { mutableFloatStateOf(0f) }
    var cameraPitchOffset by remember { mutableFloatStateOf(0.14f) }
    var telemetry by remember { mutableStateOf(RenderTelemetry()) }
    var activeDialog by remember { mutableStateOf(MenuDialog.NONE) }
    var settingsInitialTab by remember { mutableIntStateOf(SettingsTab.GENERAL) }
    var showAboutScreen by remember { mutableStateOf(false) }
    var showHudEditor by remember { mutableStateOf(false) }
    var unconfiguredSocial by remember { mutableStateOf(SocialPlatform.INSTAGRAM) }
    var activeChapterIntroLines by remember { mutableStateOf<List<CinematicLine>>(emptyList()) }
    var activeDialogueUnskippable by remember { mutableStateOf(false) }
    var shownIntroRegions by remember { mutableStateOf<Set<GameRegion>>(emptySet()) }
    var shownBossIntros by remember { mutableStateOf<Set<String>>(emptySet()) }
    var shownBossDeaths by remember { mutableStateOf<Set<String>>(emptySet()) }
    var openingWatchedSession by remember { mutableStateOf(savedCheckpoint.openingCinematicWatched) }

    LaunchedEffect(savedCheckpoint.openingCinematicWatched) {
        if (savedCheckpoint.openingCinematicWatched) openingWatchedSession = true
    }

    LaunchedEffect(world.screenMode, activeChapterIntroLines.isNotEmpty()) {
        val duck = world.screenMode == GameScreenMode.OPENING_CINEMATIC ||
            world.screenMode == GameScreenMode.AUTO_ESCAPE ||
            activeChapterIntroLines.isNotEmpty()
        onDialogueDuckingChanged(duck)
    }

    // Distance-attenuated crackling fire loop from the nearest burning torch/brazier
    val pxBucket = (world.player.x / 18f).toInt()
    val pyBucket = (world.player.y / 18f).toInt()
    LaunchedEffect(world.screenMode, world.region, pxBucket, pyBucket) {
        val fireIntensity = if (world.screenMode == GameScreenMode.PLAYING ||
            world.screenMode == GameScreenMode.AUTO_ESCAPE ||
            world.screenMode == GameScreenMode.OPENING_CINEMATIC
        ) {
            var nearestDist = Float.MAX_VALUE
            for (t in world.torches) {
                val dx = world.player.x - t.x
                val dy = world.player.y - t.y
                val d = kotlin.math.sqrt(dx * dx + dy * dy)
                if (d < nearestDist) nearestDist = d
            }
            if (nearestDist == Float.MAX_VALUE) 0f else {
                val norm = (1f - (nearestDist / 440f)).coerceIn(0f, 1f)
                norm * norm
            }
        } else 0f
        onFireProximityChanged(fireIntensity)

        val fountainIntensity = if (world.screenMode == GameScreenMode.PLAYING || world.screenMode == GameScreenMode.AUTO_ESCAPE) {
            var nearestF = Float.MAX_VALUE
            for (prop in world.biomeProps) {
                if (prop.kind == com.lordofshadow.game.gameplay.BiomePropKind.FOUNTAIN) {
                    val dx = world.player.x - prop.x
                    val dy = world.player.y - prop.y
                    val d = kotlin.math.sqrt(dx * dx + dy * dy)
                    if (d < nearestF) nearestF = d
                }
            }
            if (nearestF == Float.MAX_VALUE) 0f else {
                val n = (1f - (nearestF / 360f)).coerceIn(0f, 1f)
                n * n
            }
        } else 0f
        onFountainProximityChanged(fountainIntensity)

        // Enemy footsteps: active ONLY while a living enemy near Adam is moving (patrolling/chasing/investigating)
        val enemyStepIntensity = if (world.screenMode == GameScreenMode.PLAYING) {
            var nearestMoving = Float.MAX_VALUE
            for (g in world.guards) {
                if (!g.alive) continue
                val moving = g.alertState == com.lordofshadow.game.ai.AlertState.PATROL ||
                    g.alertState == com.lordofshadow.game.ai.AlertState.CHASING ||
                    g.alertState == com.lordofshadow.game.ai.AlertState.INVESTIGATING
                if (!moving) continue
                val dx = world.player.x - g.x
                val dy = world.player.y - g.y
                val d = kotlin.math.sqrt(dx * dx + dy * dy)
                if (d < nearestMoving) nearestMoving = d
            }
            if (nearestMoving == Float.MAX_VALUE) 0f else {
                val n = (1f - (nearestMoving / 340f)).coerceIn(0f, 1f)
                n * n
            }
        } else 0f
        onEnemyFootstepsProximityChanged(enemyStepIntensity)

        // Subtle wind & night ambience after escaping prison or in outdoor/palace zones
        val isPostEscapeOutdoor = world.region != GameRegion.CRYPT && world.region != GameRegion.DROWNED_MINES &&
            (world.region != GameRegion.PRISON || world.gateOpened || world.player.x > 650f)
        val activeEnv = world.screenMode == GameScreenMode.PLAYING && isPostEscapeOutdoor
        onWindNightAmbienceChanged(
            if (activeEnv) 0.55f else 0f,
            if (activeEnv) 0.52f else 0f
        )
    }

    // Strategic occasional Owl hoot in nighttime outdoor/courtyard scenes (NEVER looping continuously!)
    LaunchedEffect(world.screenMode, world.region) {
        if (world.screenMode == GameScreenMode.PLAYING &&
            world.region in setOf(GameRegion.PRISON, GameRegion.SHROUDED_FOREST, GameRegion.ROYAL_SIEGE, GameRegion.CITY_OF_ASH)
        ) {
            while (true) {
                kotlinx.coroutines.delay(18_500L)
                if (world.screenMode == GameScreenMode.PLAYING && (world.region != GameRegion.PRISON || world.player.x > 620f)) {
                    onAudioCue(AudioCue.SFX_OWL_HOOT)
                }
            }
        }
    }

    // Strategic Wolf howl tension cue upon entering Royal Throne (Father Confrontation) or Shrouded Forest
    LaunchedEffect(world.region, world.screenMode) {
        if (world.screenMode == GameScreenMode.PLAYING &&
            (world.region == GameRegion.ROYAL_THRONE || world.region == GameRegion.SHROUDED_FOREST)
        ) {
            kotlinx.coroutines.delay(1400L)
            onAudioCue(AudioCue.SFX_WOLF_HOWL)
        }
    }

    val startNewGameWithIntro: () -> Unit = {
        onAudioCue(AudioCue.STOP_MUSIC)
        onResetCheckpoint()
        shownIntroRegions = emptySet()
        shownBossIntros = emptySet()
        shownBossDeaths = emptySet()
        activeChapterIntroLines = emptyList()
        activeDialogueUnskippable = false
        world = WorldBlueprint.buildPrison(
            savedCheckpoint.copy(
                region = GameRegion.PRISON,
                playerX = 165f,
                playerY = 675f,
                hasKey = false,
                gateOpened = false,
                bossDefeated = false,
                evidenceRead = false,
                metalFragmentCollected = false,
                openingCinematicWatched = openingWatchedSession,
                hasSavedProgress = false
            ),
            settings.language
        ).copy(
            screenMode = GameScreenMode.OPENING_CINEMATIC,
            openingCinematicWatched = openingWatchedSession
        )
    }

    val completeAutoEscapeAndPlay: () -> Unit = {
        openingWatchedSession = true
        val handedOff = WorldBlueprint.buildPrison(null, settings.language).copy(
            screenMode = GameScreenMode.PLAYING,
            player = world.player.copy(
                x = 280f,
                y = 435f,
                facingAngle = 0f,
                hasKey = true,
                metalFragmentCollected = true,
                swordDrawnTimer = 5.5f,
                swordDrawProgress = 1f
            ),
            collectedItemIds = world.collectedItemIds + "prison_key",
            completedMissionIds = world.completedMissionIds + "ch1_m1_escape",
            openingCinematicWatched = true,
            objectiveText = WorldBlueprint.prisonObjective(true, false, false, settings.language, true)
        )
        world = handedOff
        onSaveCheckpoint(GameSimulation.snapshot(handedOff))
        onAudioCue(AudioCue.SFX_DOOR_IRON_OPEN)
        onAudioCue(AudioCue.ESCAPE_MUSIC)
    }

    val openSocial: (SocialPlatform) -> Unit = { platform ->
        onAudioCue(AudioCue.SFX_UI_SELECT)
        val url = DeveloperConfig.configuredUrlOrNull(platform)
        if (url != null) {
            runCatching {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }.onFailure {
                unconfiguredSocial = platform
                activeDialog = MenuDialog.SOCIAL_UNCONFIGURED
            }
        } else {
            unconfiguredSocial = platform
            activeDialog = MenuDialog.SOCIAL_UNCONFIGURED
        }
    }

    val frameClock = remember { FrameClock() }

    BackHandler(enabled = true) {
        when {
            world.screenMode == GameScreenMode.OPENING_CINEMATIC || world.screenMode == GameScreenMode.AUTO_ESCAPE -> Unit
            activeDialogueUnskippable && activeChapterIntroLines.isNotEmpty() -> Unit
            world.player.deathCinematicTriggered -> Unit
            showHudEditor -> showHudEditor = false
            activeDialog != MenuDialog.NONE -> activeDialog = MenuDialog.NONE
            showAboutScreen -> {
                showAboutScreen = false
                activeDialog = MenuDialog.SETTINGS
            }
            world.screenMode == GameScreenMode.PLAYING -> {
                moveInput = MoveInput.Zero
                world = world.copy(screenMode = GameScreenMode.PAUSED)
            }
            world.screenMode == GameScreenMode.PAUSED -> world = world.copy(screenMode = GameScreenMode.PLAYING)
            world.screenMode == GameScreenMode.MENU -> activeDialog = MenuDialog.EXIT_CONFIRM
            else -> world = world.copy(screenMode = GameScreenMode.MENU)
        }
    }

    LaunchedEffect(world.screenMode) {
        when (world.screenMode) {
            GameScreenMode.MENU -> {
                onAudioCue(AudioCue.MENU_MUSIC)
                onAudioCue(AudioCue.AMBIENT_PRISON_DRONE)
            }
            GameScreenMode.OPENING_CINEMATIC -> {
                onAudioCue(AudioCue.DARIUS_MUSIC)
                onAudioCue(AudioCue.AMBIENT_PRISON_DRONE)
            }
            GameScreenMode.AUTO_ESCAPE -> {
                frameClock.reset()
                onAudioCue(AudioCue.ROYAL_ARMY_MUSIC)
                onAudioCue(AudioCue.AMBIENT_PRISON_DRONE)
                while (true) {
                    withFrameNanos { now ->
                        val dt = frameClock.tick(now)
                        val res = GameSimulation.stepAutoEscape(world, dt, settings.language)
                        world = res.state
                        res.events.forEach(onAudioCue)
                        res.checkpointToSave?.let {
                            openingWatchedSession = true
                            onSaveCheckpoint(it)
                        }
                    }
                }
            }
            GameScreenMode.PLAYING -> {
                frameClock.reset()
                onAudioCue(world.activeMusicCue)
                onAudioCue(world.activeAmbientCue)
                while (true) {
                    withFrameNanos { now ->
                        if (activeChapterIntroLines.isEmpty()) {
                            val dt = frameClock.tick(now)
                            val forward = -moveInput.y
                            val right = moveInput.x
                            val cosYaw = kotlin.math.cos(cameraYawOffset)
                            val sinYaw = kotlin.math.sin(cameraYawOffset)
                            val worldMoveX = forward * cosYaw - right * sinYaw
                            val worldMoveY = forward * sinYaw + right * cosYaw
                            val result = GameSimulation.step(world, worldMoveX, worldMoveY, dt, settings.language)
                            world = result.state
                            result.events.forEach(onAudioCue)
                            result.checkpointToSave?.let { if (settings.autoSaveEnabled) onSaveCheckpoint(it) }
                        } else {
                            frameClock.reset()
                        }
                    }
                }
            }
            GameScreenMode.VICTORY -> {
                onAudioCue(AudioCue.ENDING_MUSIC)
            }
            else -> Unit
        }
    }

    LaunchedEffect(world.region, world.screenMode) {
        if (world.screenMode == GameScreenMode.PLAYING && world.region !in shownIntroRegions) {
            val lines = CinematicScripts.chapterIntro(world.region)
            if (lines.isNotEmpty()) {
                shownIntroRegions = shownIntroRegions + world.region
                activeChapterIntroLines = lines
            }
        }
    }

    LaunchedEffect(world.bossEncounterActive, world.region, world.screenMode) {
        if (world.screenMode == GameScreenMode.PLAYING && world.bossEncounterActive && activeChapterIntroLines.isEmpty()) {
            val boss = world.guards.firstOrNull { it.isBoss && it.alive }
            if (boss != null && boss.id !in shownBossIntros) {
                val lines = CinematicScripts.bossEncounterIntro(boss.archetype)
                if (lines.isNotEmpty()) {
                    shownBossIntros = shownBossIntros + boss.id
                    activeDialogueUnskippable = false
                    activeChapterIntroLines = lines
                }
            }
        }
    }

    val pendingDeathBoss = world.guards.firstOrNull {
        it.isBoss && !it.alive && it.deathTimer > 0f && it.id !in shownBossDeaths
    }
    val pendingDeathBossId = pendingDeathBoss?.id
    val pendingDeathBossArchetype = pendingDeathBoss?.archetype
    LaunchedEffect(pendingDeathBossId, world.screenMode, activeChapterIntroLines.isEmpty()) {
        if (world.screenMode == GameScreenMode.PLAYING &&
            activeChapterIntroLines.isEmpty() &&
            pendingDeathBossId != null &&
            pendingDeathBossArchetype != null
        ) {
            val deathLines = CinematicScripts.bossDeathCinematic(pendingDeathBossArchetype)
            if (deathLines.isNotEmpty()) {
                kotlinx.coroutines.delay(900L)
                if (pendingDeathBossId !in shownBossDeaths) {
                    shownBossDeaths = shownBossDeaths + pendingDeathBossId
                    activeDialogueUnskippable = true
                    activeChapterIntroLines = deathLines
                }
            } else {
                shownBossDeaths = shownBossDeaths + pendingDeathBossId
            }
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        GameTheme(
            isArabic = isArabic,
            bodyFont = bodyFont,
            displayFont = displayFont,
            arabicDisplayFont = arabicDisplayFont
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            ) {
                if (world.screenMode != GameScreenMode.MENU) {
                    ShadowWorld3DView(
                        world = world,
                        cameraYawRadians = cameraYawOffset,
                        cameraPitchRadians = cameraPitchOffset,
                        quality = settings.quality,
                        renderScale = settings.renderScale,
                        effectsEnabled = settings.effectsEnabled,
                        shadowQuality = settings.shadowQuality,
                        textureQuality = settings.textureQuality,
                        viewDistance = settings.viewDistance,
                        frameRateLimit = settings.frameRateLimit,
                        onTelemetry = { telemetry = it },
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(world.screenMode, settings.cameraSensitivity, settings.touchSensitivity) {
                                if (world.screenMode == GameScreenMode.PLAYING) {
                                    detectDragGestures { _, drag ->
                                        val sens = 0.0065f * settings.cameraSensitivity * settings.touchSensitivity
                                        cameraYawOffset += drag.x * sens
                                        cameraPitchOffset = (cameraPitchOffset + drag.y * sens * 0.65f).coerceIn(-0.18f, 0.58f)
                                    }
                                }
                            }
                    )
                }

                when (world.screenMode) {
                    GameScreenMode.MENU -> MainMenuScreen(
                        strings = strings,
                        isArabic = isArabic,
                        hasSavedCheckpoint = hasSavedCheckpoint,
                        hasUnreadNotifications = !settings.notificationsRead,
                        effectsEnabled = settings.effectsEnabled,
                        reducedMotion = settings.reducedMotion,
                        backgroundContent = backgroundContent,
                        logoContent = logoContent,
                        onStartGame = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            onAudioCue(AudioCue.STOP_MUSIC)
                            if (hasSavedCheckpoint) {
                                activeDialog = MenuDialog.NEW_GAME_CONFIRM
                            } else {
                                startNewGameWithIntro()
                            }
                        },
                        onContinue = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            onAudioCue(AudioCue.STOP_MUSIC)
                            world = if (hasSavedCheckpoint) {
                                WorldBlueprint.buildRegion(savedCheckpoint.region, savedCheckpoint, settings.language)
                            } else {
                                WorldBlueprint.buildPrison(null, settings.language)
                            }
                        },
                        onOpenStory = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            activeDialog = MenuDialog.CAMPAIGN_CODEX
                        },
                        onOpenSettings = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            settingsInitialTab = SettingsTab.GENERAL
                            activeDialog = MenuDialog.SETTINGS
                        },
                        onOpenControls = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            settingsInitialTab = SettingsTab.CONTROLS
                            activeDialog = MenuDialog.SETTINGS
                        },
                        onOpenStore = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            activeDialog = MenuDialog.STORE
                        },
                        onOpenRewards = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            activeDialog = MenuDialog.REWARDS
                        },
                        onOpenAchievements = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            activeDialog = MenuDialog.ACHIEVEMENTS
                        },
                        onOpenNotifications = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            if (!settings.notificationsRead) {
                                onUpdateSettings(settings.copy(notificationsRead = true))
                            }
                            activeDialog = MenuDialog.NOTIFICATIONS
                        },
                        onOpenPrivacy = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            activeDialog = MenuDialog.PRIVACY_POLICY
                        },
                        onOpenTerms = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            activeDialog = MenuDialog.TERMS_OF_SERVICE
                        },
                        onOpenLanguage = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            settingsInitialTab = SettingsTab.LANGUAGE
                            activeDialog = MenuDialog.SETTINGS
                        }
                    )

                    GameScreenMode.OPENING_CINEMATIC -> CinematicDialogueOverlay(
                        lines = CinematicScripts.openingDariusConfrontation,
                        language = settings.language,
                        canSkip = false,
                        isMandatoryUnskippable = true,
                        cutoutPortraitContent = cutoutPortraitContent,
                        onPlayVoiceLine = onPlayVoiceLine,
                        onStopVoiceLine = onStopVoiceLine,
                        onFinished = {
                            onAudioCue(AudioCue.SFX_LOCK_UNLOCK)
                            world = world.copy(
                                screenMode = GameScreenMode.AUTO_ESCAPE,
                                autoEscapeBeatIndex = 0,
                                autoEscapeBeatTimer = 0f,
                                pendingKeyCloseUp = false
                            )
                        },
                        onSkip = {}
                    )

                    GameScreenMode.AUTO_ESCAPE -> AutoEscapeOverlay(
                        beatIndex = world.autoEscapeBeatIndex,
                        showKeyCloseUp = world.pendingKeyCloseUp,
                        language = settings.language,
                        canSkip = false,
                        onSkip = completeAutoEscapeAndPlay
                    )

                    GameScreenMode.PLAYING -> if (activeChapterIntroLines.isEmpty() && !world.player.deathCinematicTriggered) GameplayHud(
                        strings = strings,
                        isArabic = isArabic,
                        world = world,
                        cameraYawRadians = cameraYawOffset,
                        telemetry = telemetry,
                        hudButtonScale = settings.hudButtonScale,
                        hudButtonOpacity = settings.hudButtonOpacity,
                        joystickSize = settings.joystickSize,
                        joystickSensitivity = settings.joystickSensitivity,
                        vibrationEnabled = settings.vibrationEnabled,
                        subtitlesEnabled = settings.subtitlesEnabled,
                        showAttackBtn = settings.showAttackBtn,
                        showDodgeBtn = settings.showDodgeBtn,
                        showBlockBtn = settings.showBlockBtn,
                        showShadowBtn = settings.showShadowBtn,
                        showInteractBtn = settings.showInteractBtn,
                        showJumpBtn = settings.showJumpBtn,
                        hudLayoutOffsets = settings.hudLayoutOffsets,
                        hudControlOverrides = settings.hudControlOverrides,
                        portraitContent = portraitContent,
                        onMoveInput = { moveInput = it },
                        onInteract = {
                            val res = GameSimulation.triggerInteract(world, settings.language)
                            world = res.state
                            res.events.forEach(onAudioCue)
                            res.checkpointToSave?.let { if (settings.autoSaveEnabled) onSaveCheckpoint(it) }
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
                            res.checkpointToSave?.let { if (settings.autoSaveEnabled) onSaveCheckpoint(it) }
                        },
                        onDash = {
                            val res = GameSimulation.triggerDash(world, settings.language)
                            world = res.state
                            res.events.forEach(onAudioCue)
                        },
                        onShadowStrike = {
                            val res = GameSimulation.triggerShadowStrike(world, settings.language)
                            world = res.state
                            res.events.forEach(onAudioCue)
                            res.checkpointToSave?.let { if (settings.autoSaveEnabled) onSaveCheckpoint(it) }
                        },
                        onShadowSense = {
                            val res = GameSimulation.triggerShadowDetection(world)
                            world = res.state
                            res.events.forEach(onAudioCue)
                        },
                        onUsePotion = {
                            val res = GameSimulation.usePotion(world, settings.language)
                            world = res.state
                            res.events.forEach(onAudioCue)
                        },
                        onToggleStealth = {
                            val res = GameSimulation.toggleStealth(world)
                            world = res.state
                            res.events.forEach(onAudioCue)
                        },
                        onJump = {
                            val res = GameSimulation.triggerJump(world)
                            world = res.state
                            res.events.forEach(onAudioCue)
                        },
                        onPause = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            moveInput = MoveInput.Zero
                            world = world.copy(screenMode = GameScreenMode.PAUSED)
                        }
                    )

                    GameScreenMode.PAUSED -> PauseMenuOverlay(
                        strings = strings,
                        region = world.region,
                        language = settings.language,
                        reducedMotion = settings.reducedMotion,
                        onResume = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            world = world.copy(screenMode = GameScreenMode.PLAYING)
                        },
                        onOpenCodex = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            activeDialog = MenuDialog.CAMPAIGN_CODEX
                        },
                        onOpenShop = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            activeDialog = MenuDialog.STORE
                        },
                        onOpenHudEditor = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            showHudEditor = true
                        },
                        onOpenSettings = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            settingsInitialTab = SettingsTab.GENERAL
                            activeDialog = MenuDialog.SETTINGS
                        },
                        onRestart = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            world = WorldBlueprint.buildRegion(world.region, null, settings.language)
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
                            onAudioCue(AudioCue.STOP_MUSIC)
                            world = WorldBlueprint.buildRegion(
                                savedCheckpoint.region,
                                if (savedCheckpoint.hasSavedProgress) savedCheckpoint else null,
                                settings.language
                            )
                        },
                        secondaryLabel = strings.mainMenu,
                        onSecondary = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            onAudioCue(AudioCue.STOP_MUSIC)
                            world = world.copy(screenMode = GameScreenMode.MENU)
                        }
                    )

                    GameScreenMode.VICTORY -> {
                        val finaleComplete = world.region == GameRegion.OATH_OF_FLAME || world.player.shadowCoreAbsorbed
                        if (finaleComplete) {
                            LaunchedEffect(Unit) {
                                onAudioCue(AudioCue.ENDING_MUSIC)
                            }
                            CinematicEndCreditsOverlay(
                                isArabic = isArabic,
                                onReturnToMenu = {
                                    onAudioCue(AudioCue.SFX_UI_SELECT)
                                    val completedCp = GameSimulation.snapshot(world).copy(gameCompleted = true)
                                    onSaveCheckpoint(completedCp)
                                    world = world.copy(screenMode = GameScreenMode.MENU, gameCompleted = true)
                                    onAudioCue(AudioCue.MENU_MUSIC)
                                },
                                onContinueExploring = {
                                    onAudioCue(AudioCue.SFX_UI_SELECT)
                                    val completedCp = GameSimulation.snapshot(world).copy(gameCompleted = true)
                                    onSaveCheckpoint(completedCp)
                                    world = world.copy(gameCompleted = true)
                                    activeDialog = MenuDialog.CAMPAIGN_CODEX
                                }
                            )
                        } else {
                            OutcomeOverlay(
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
                                    activeDialog = MenuDialog.CAMPAIGN_CODEX
                                }
                            )
                        }
                    }
                }

                // Chapter-intro & mandatory unskippable boss death cinematic overlay
                if (activeChapterIntroLines.isNotEmpty()) {
                    CinematicDialogueOverlay(
                        lines = activeChapterIntroLines,
                        language = settings.language,
                        canSkip = !activeDialogueUnskippable,
                        isMandatoryUnskippable = activeDialogueUnskippable,
                        cutoutPortraitContent = cutoutPortraitContent,
                        onPlayVoiceLine = onPlayVoiceLine,
                        onStopVoiceLine = onStopVoiceLine,
                        onFinished = {
                            val wasDeathScene = activeDialogueUnskippable
                            activeChapterIntroLines = emptyList()
                            activeDialogueUnskippable = false
                            if (wasDeathScene && settings.autoSaveEnabled) {
                                onSaveCheckpoint(GameSimulation.snapshot(world))
                            }
                        },
                        onSkip = {
                            if (!activeDialogueUnskippable) {
                                activeChapterIntroLines = emptyList()
                            }
                        }
                    )
                }

                AnimatedVisibility(
                    visible = showAboutScreen,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    AboutScreen(
                        strings = strings,
                        language = settings.language,
                        hasUnreadNotifications = !settings.notificationsRead,
                        effectsEnabled = settings.effectsEnabled,
                        reducedMotion = settings.reducedMotion,
                        backgroundContent = backgroundContent,
                        logoContent = logoContent,
                        onOpenSocial = openSocial,
                        onOpenRewards = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            activeDialog = MenuDialog.REWARDS
                        },
                        onOpenAchievements = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            activeDialog = MenuDialog.ACHIEVEMENTS
                        },
                        onOpenSettings = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            showAboutScreen = false
                            activeDialog = MenuDialog.SETTINGS
                        },
                        onOpenNotifications = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            if (!settings.notificationsRead) {
                                onUpdateSettings(settings.copy(notificationsRead = true))
                            }
                            activeDialog = MenuDialog.NOTIFICATIONS
                        },
                        onBackToSettings = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            showAboutScreen = false
                            activeDialog = MenuDialog.SETTINGS
                        }
                    )
                }

                when (activeDialog) {
                    MenuDialog.NONE -> Unit

                    MenuDialog.NEW_GAME_CONFIRM -> GothicConfirmDialog(
                        title = strings.confirmNewGameTitle,
                        body = strings.confirmNewGameBody,
                        confirmLabel = strings.confirm,
                        cancelLabel = strings.cancel,
                        isDestructive = false,
                        reducedMotion = settings.reducedMotion,
                        onConfirm = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            activeDialog = MenuDialog.NONE
                            startNewGameWithIntro()
                        },
                        onDismiss = { activeDialog = MenuDialog.NONE }
                    )

                    MenuDialog.SETTINGS -> GothicSettingsDialog(
                        strings = strings,
                        settings = settings,
                        isArabic = isArabic,
                        initialTab = settingsInitialTab,
                        previewBackground = backgroundContent,
                        onPreviewCue = onAudioCue,
                        onOpenSocial = openSocial,
                        onTabChanged = { settingsInitialTab = it },
                        onOpenAbout = {
                            activeDialog = MenuDialog.NONE
                            showAboutScreen = true
                        },
                        onOpenHudEditor = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            activeDialog = MenuDialog.NONE
                            showHudEditor = true
                        },
                        onUpdateSettings = { updated ->
                            onUpdateSettings(updated)
                            if (updated.language != settings.language) {
                                world = world.copy(
                                    objectiveText = WorldBlueprint.regionObjective(
                                        region = world.region,
                                        hasKey = world.player.hasKey,
                                        gateOpened = world.gateOpened,
                                        bossDefeated = world.bossDefeated,
                                        sealsDone = world.seals.count { it.activated },
                                        sealsTotal = world.seals.size,
                                        hasCloak = world.player.hasCloak,
                                        metalFragmentCollected = world.player.metalFragmentCollected,
                                        language = updated.language
                                    )
                                )
                            }
                        },
                        onDismiss = { activeDialog = MenuDialog.NONE }
                    )

                    MenuDialog.CAMPAIGN_CODEX -> GothicCampaignDialog(
                        strings = strings,
                        isArabic = isArabic,
                        savedCheckpoint = savedCheckpoint,
                        reducedMotion = settings.reducedMotion,
                        onLoadCheckpoint = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            activeDialog = MenuDialog.NONE
                            world = WorldBlueprint.buildRegion(savedCheckpoint.region, savedCheckpoint, settings.language)
                        },
                        onPlayRegion = { targetRegion ->
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            activeDialog = MenuDialog.NONE
                            moveInput = MoveInput.Zero
                            cameraYawOffset = 0f
                            val baseFresh = WorldBlueprint.buildRegion(targetRegion, null, settings.language)
                            val carryPlayer = baseFresh.player.copy(
                                level = savedCheckpoint.level.coerceAtLeast(1),
                                gold = savedCheckpoint.gold.coerceAtLeast(0),
                                shadowShards = savedCheckpoint.shadowShards.coerceAtLeast(0),
                                potions = savedCheckpoint.potions.coerceIn(0, 5),
                                energyPotions = savedCheckpoint.energyPotions.coerceIn(0, 5),
                                equippedWeaponId = savedCheckpoint.equippedWeaponId,
                                purchasedWeaponIds = savedCheckpoint.purchasedWeaponIds,
                                weaponUpgrades = savedCheckpoint.weaponUpgrades,
                                equippedShieldId = savedCheckpoint.equippedShieldId,
                                equippedArmorId = savedCheckpoint.equippedArmorId,
                                purchasedEquipmentIds = savedCheckpoint.purchasedEquipmentIds
                            )
                            val nextWorld = baseFresh.copy(
                                player = carryPlayer,
                                unlockedStages = savedCheckpoint.unlockedStages + targetRegion.name,
                                collectedCoinIds = savedCheckpoint.collectedCoinIds,
                                claimedRewardIds = savedCheckpoint.claimedRewardIds,
                                collectibleCoins = baseFresh.collectibleCoins.map { c ->
                                    if (c.id in savedCheckpoint.collectedCoinIds) c.copy(collected = true) else c
                                },
                                puzzlePlates = baseFresh.puzzlePlates.map { p ->
                                    if ("reward_${p.id}" in savedCheckpoint.claimedRewardIds) p.copy(activated = true) else p
                                },
                                gameCompleted = savedCheckpoint.gameCompleted
                            )
                            world = nextWorld
                            onAudioCue(nextWorld.activeMusicCue)
                            onAudioCue(nextWorld.activeAmbientCue)
                        },
                        onPreviewAudio = { music, ambient ->
                            onAudioCue(music)
                            onAudioCue(ambient)
                        },
                        onOpenCharacterGallery = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            activeDialog = MenuDialog.CHARACTER_GALLERY
                        },
                        onDismiss = {
                            activeDialog = MenuDialog.NONE
                            if (world.screenMode == GameScreenMode.MENU) {
                                onAudioCue(AudioCue.MENU_MUSIC)
                                onAudioCue(AudioCue.AMBIENT_PRISON_DRONE)
                            } else {
                                onAudioCue(world.activeMusicCue)
                                onAudioCue(world.activeAmbientCue)
                            }
                        }
                    )

                    MenuDialog.CHARACTER_GALLERY -> CharacterGalleryDialog(
                        isArabic = isArabic,
                        closeContentDescription = strings.cancel,
                        characterPortrait = characterPortraitContent,
                        onDismiss = { activeDialog = MenuDialog.NONE }
                    )

                    MenuDialog.REWARDS -> RewardsDialog(
                        strings = strings,
                        isArabic = isArabic,
                        alreadyClaimedToday = settings.dailyRewardClaimedEpochDay == todayEpochDay,
                        reducedMotion = settings.reducedMotion,
                        onClaim = {
                            onAudioCue(AudioCue.SFX_SHADOW_MAGIC)
                            onUpdateSettings(settings.copy(dailyRewardClaimedEpochDay = todayEpochDay))
                            onSaveCheckpoint(
                                savedCheckpoint.copy(
                                    gold = savedCheckpoint.gold + 60,
                                    shadowShards = savedCheckpoint.shadowShards + 10,
                                    potions = (savedCheckpoint.potions + 1).coerceAtMost(5)
                                )
                            )
                        },
                        onDismiss = { activeDialog = MenuDialog.NONE }
                    )

                    MenuDialog.ACHIEVEMENTS -> AchievementsDialog(
                        strings = strings,
                        isArabic = isArabic,
                        checkpoint = savedCheckpoint,
                        reducedMotion = settings.reducedMotion,
                        onDismiss = { activeDialog = MenuDialog.NONE }
                    )

                    MenuDialog.NOTIFICATIONS -> NotificationsDialog(
                        strings = strings,
                        isArabic = isArabic,
                        reducedMotion = settings.reducedMotion,
                        onDismiss = { activeDialog = MenuDialog.NONE }
                    )

                    MenuDialog.STORE -> {
                        val liveCp = if (world.screenMode == GameScreenMode.PLAYING || world.screenMode == GameScreenMode.PAUSED) {
                            GameSimulation.snapshot(world)
                        } else {
                            savedCheckpoint
                        }
                        val applyShopCheckpoint: (CheckpointData) -> Unit = { updated ->
                            onSaveCheckpoint(updated)
                            if (world.screenMode == GameScreenMode.PLAYING || world.screenMode == GameScreenMode.PAUSED) {
                                    world = world.copy(
                                    player = world.player.copy(
                                        gold = updated.gold,
                                        shadowShards = updated.shadowShards,
                                        potions = updated.potions,
                                        energyPotions = updated.energyPotions,
                                        equippedWeaponId = updated.equippedWeaponId,
                                        purchasedWeaponIds = updated.purchasedWeaponIds,
                                        weaponUpgrades = updated.weaponUpgrades,
                                        equippedShieldId = updated.equippedShieldId,
                                        equippedArmorId = updated.equippedArmorId,
                                        purchasedEquipmentIds = updated.purchasedEquipmentIds
                                    )
                                )
                            }
                        }
                        WeaponShopDialog(
                            isArabic = isArabic,
                            checkpoint = liveCp,
                            closeContentDescription = strings.cancel,
                            backdropContent = backgroundContent,
                            onPurchaseWeapon = { weaponId ->
                                GameSimulation.purchaseWeapon(liveCp, weaponId)?.let { updated ->
                                    onAudioCue(AudioCue.SFX_SHADOW_MAGIC)
                                    applyShopCheckpoint(updated)
                                }
                            },
                            onEquipWeapon = { weaponId ->
                                GameSimulation.equipWeapon(liveCp, weaponId)?.let { updated ->
                                    onAudioCue(AudioCue.SFX_UI_SELECT)
                                    applyShopCheckpoint(updated)
                                }
                            },
                            onUpgradeWeapon = { weaponId ->
                                GameSimulation.upgradeWeapon(liveCp, weaponId)?.let { updated ->
                                    onAudioCue(AudioCue.SFX_PARRY_CLANG)
                                    applyShopCheckpoint(updated)
                                }
                            },
                            onPurchaseEquipment = { eqId ->
                                GameSimulation.purchaseEquipment(liveCp, eqId)?.let { updated ->
                                    onAudioCue(AudioCue.SFX_SHADOW_MAGIC)
                                    applyShopCheckpoint(updated)
                                }
                            },
                            onEquipEquipment = { eqId ->
                                GameSimulation.equipEquipment(liveCp, eqId)?.let { updated ->
                                    onAudioCue(AudioCue.SFX_UI_SELECT)
                                    applyShopCheckpoint(updated)
                                }
                            },
                            onBuyHealthPotion = {
                                if (liveCp.gold >= 50 && liveCp.potions < 5) {
                                    onAudioCue(AudioCue.SFX_UI_SELECT)
                                    applyShopCheckpoint(liveCp.copy(gold = liveCp.gold - 50, potions = liveCp.potions + 1))
                                }
                            },
                            onBuyEnergyPotion = {
                                if (liveCp.gold >= 45 && liveCp.energyPotions < 5) {
                                    onAudioCue(AudioCue.SFX_SHADOW_MAGIC)
                                    applyShopCheckpoint(liveCp.copy(gold = liveCp.gold - 45, energyPotions = liveCp.energyPotions + 1))
                                }
                            },
                            onBuyShards = {
                                if (liveCp.gold >= 80) {
                                    onAudioCue(AudioCue.SFX_SHADOW_MAGIC)
                                    applyShopCheckpoint(liveCp.copy(gold = liveCp.gold - 80, shadowShards = liveCp.shadowShards + 10))
                                }
                            },
                            onDismiss = { activeDialog = MenuDialog.NONE }
                        )
                    }

                    MenuDialog.PRIVACY_POLICY -> LegalDocumentDialog(
                        title = strings.privacyPolicyLabel,
                        body = if (isArabic) {
                            "يحفظ تطبيق سيد الظلال (Lord of Shadow) تقدم اللعب وإعدادات الصوت واللغة والرسوم محلياً على جهازك فقط عبر DataStore.\n\nلا يجمع التطبيق بيانات شخصية، ولا يرسل ملفاتك إلى خوادم خارجية، ولا يتضمن متتبعات إعلانية."
                        } else {
                            "Lord of Shadow stores your game progress, audio, graphics, controls, and language settings strictly on your device using Android DataStore.\n\nThe app does not collect personal information, upload analytics, or include third-party advertising trackers."
                        },
                        closeLabel = strings.cancel,
                        reducedMotion = settings.reducedMotion,
                        onDismiss = { activeDialog = MenuDialog.NONE }
                    )

                    MenuDialog.TERMS_OF_SERVICE -> LegalDocumentDialog(
                        title = strings.termsLabel,
                        body = if (isArabic) {
                            "جميع عناصر واجهة المستخدم والأيقونات والشخصيات والملفات الصوتية المضمنة مخصصة لتجربة سيد الظلال.\n\nتُستخدم العملات داخل المتجر المحلي للعب فقط ولا تمثل أموالاً حقيقية."
                        } else {
                            "All bundled UI art, vector icons, 3D character assets, and audio stems are provided for gameplay within Lord of Shadow.\n\nIn-game store currencies represent local gameplay progression only and hold no real-world monetary value."
                        },
                        closeLabel = strings.cancel,
                        reducedMotion = settings.reducedMotion,
                        onDismiss = { activeDialog = MenuDialog.NONE }
                    )

                    MenuDialog.SOCIAL_UNCONFIGURED -> SocialUnconfiguredDialog(
                        platform = unconfiguredSocial,
                        isArabic = isArabic,
                        closeLabel = strings.cancel,
                        reducedMotion = settings.reducedMotion,
                        onDismiss = { activeDialog = MenuDialog.NONE }
                    )

                    MenuDialog.EXIT_CONFIRM -> GothicConfirmDialog(
                        title = strings.exitTitle,
                        body = strings.exitBody,
                        confirmLabel = strings.exit,
                        cancelLabel = strings.cancel,
                        isDestructive = true,
                        reducedMotion = settings.reducedMotion,
                        onConfirm = {
                            activeDialog = MenuDialog.NONE
                            onExitApp()
                        },
                        onDismiss = { activeDialog = MenuDialog.NONE }
                    )
                }

                AnimatedVisibility(
                    visible = showHudEditor,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                    HudLayoutEditorOverlay(
                        settings = settings,
                        isArabic = isArabic,
                        onSave = { updated ->
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            onUpdateSettings(updated)
                            showHudEditor = false
                        },
                        onCancel = {
                            onAudioCue(AudioCue.SFX_UI_SELECT)
                            showHudEditor = false
                        }
                    )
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
private fun CinematicEndCreditsOverlay(
    isArabic: Boolean,
    onReturnToMenu: () -> Unit,
    onContinueExploring: () -> Unit
) {
    var finished by remember { mutableStateOf(false) }
    val scrollProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        scrollProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = 28_000,
                easing = LinearEasing
            )
        )
        finished = true
    }

    val voiceCast = remember {
        listOf(
            ("Adam" to "آدم") to "Fahad – Saudi Professional & Warm",
            ("Shadow Echo" to "صدى الظلال") to "Mansour – Saudi, Natural & Expressive",
            ("Prison Guard" to "حارس السجن") to "Faisal Ali – Sharp and Confident",
            ("Royal Heir Brother" to "الشقيق الوريث") to "Sami – Saudi Narrator",
            ("Lilith" to "ليليث") to "Lina – Saudi",
            ("Darius" to "داريوس") to "Fahad Al-Rashidi",
            ("Serafina" to "سيرافينا") to "Hala – Adult Female, Native Arabic"
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF040208), Color(0xFF10071C), Color(0xFF050209))
                )
            )
            .testTag("ending_credits_overlay")
    ) {
        if (!finished) {
            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                val screenH = maxHeight
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(horizontal = 24.dp)
                        .offset(y = screenH * (1f - scrollProgress.value * 2.55f)),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    Text(
                        text = if (isArabic) "سيد الظلال" else "LORD OF SHADOW",
                        style = MaterialTheme.typography.displaySmall,
                        color = ShadowColors.Gold,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isArabic) "«استيقظ الوريث... الآن تبدأ الحرب الحقيقية.»" else "\"The heir has awakened. The true war begins now.\"",
                        style = MaterialTheme.typography.titleMedium,
                        color = ShadowColors.Ivory.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(24.dp))

                    CreditsHeading(if (isArabic) "طاقم الأداء الصوتي" else "VOICE CAST")
                    voiceCast.forEach { (role, actor) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (isArabic) role.second else role.first,
                                style = MaterialTheme.typography.labelLarge,
                                color = ShadowColors.Gold,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = actor,
                                style = MaterialTheme.typography.bodyMedium,
                                color = ShadowColors.Ivory,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Spacer(Modifier.height(28.dp))
                    CreditsHeading(if (isArabic) "الإنتاج والتطوير" else "PRODUCTION")
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CreditsRow(
                            label = if (isArabic) "التطوير" else "Developer",
                            value = "ALSTATH DEVE"
                        )
                        CreditsRow(
                            label = if (isArabic) "المنتج ومصمم اللعبة والرسوميات" else "Producer, Game Designer & Graphics",
                            value = "MOHAMMED ALBAQER"
                        )
                    }

                    Spacer(Modifier.height(36.dp))
                    Text(
                        text = if (isArabic) "شكراً لك على اللعب" else "THANK YOU FOR PLAYING",
                        style = MaterialTheme.typography.headlineSmall,
                        color = ShadowColors.Gold,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isArabic) "يتبع..." else "TO BE CONTINUED...",
                        style = MaterialTheme.typography.titleMedium,
                        color = ShadowColors.Violet,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                }
            }

            OutlinedButton(
                onClick = { finished = true },
                border = BorderStroke(1.dp, ShadowColors.Gold.copy(alpha = 0.65f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .height(48.dp)
                    .testTag("credits_skip_button")
            ) {
                Text(if (isArabic) "تخطي" else "Skip", color = ShadowColors.Gold, fontWeight = FontWeight.SemiBold)
            }
        } else {
            OutcomeOverlay(
                title = "LORD OF SHADOW\nGAME COMPLETED",
                body = if (isArabic) {
                    "Developer: ALSTATH DEVE\nProducer, Game Designer & Graphics: MOHAMMED ALBAQER\n\nشكراً لإنهاء رحلة سيد الظلال. يمكنك العودة إلى القائمة الرئيسية أو متابعة استكشاف المراحل المفتوحة."
                } else {
                    "Developer: ALSTATH DEVE\nProducer, Game Designer & Graphics: MOHAMMED ALBAQER\n\nReturn to the Main Menu or continue exploring unlocked stages."
                },
                accent = ShadowColors.Gold,
                primaryLabel = if (isArabic) "القائمة الرئيسية" else "Main Menu",
                onPrimary = onReturnToMenu,
                secondaryLabel = if (isArabic) "متابعة الاستكشاف" else "Continue Exploring",
                onSecondary = onContinueExploring
            )
        }
    }
}

@Composable
private fun CreditsHeading(text: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleLarge,
            color = ShadowColors.Violet,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Box(
            modifier = Modifier
                .width(120.dp)
                .height(1.5.dp)
                .background(ShadowColors.Gold.copy(alpha = 0.65f))
        )
    }
}

@Composable
private fun CreditsRow(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = ShadowColors.Gold,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = ShadowColors.Ivory,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

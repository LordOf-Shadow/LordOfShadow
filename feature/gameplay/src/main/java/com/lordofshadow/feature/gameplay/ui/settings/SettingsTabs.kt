package com.lordofshadow.feature.gameplay.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lordofshadow.core.common.GameLanguage
import com.lordofshadow.core.common.GraphicsQuality
import com.lordofshadow.feature.gameplay.R
import com.lordofshadow.feature.gameplay.config.DeveloperConfig
import com.lordofshadow.feature.gameplay.config.SocialPlatform
import com.lordofshadow.feature.gameplay.ui.components.GoldDivider
import com.lordofshadow.feature.gameplay.ui.mainmenu.SocialMediaBar
import com.lordofshadow.feature.gameplay.ui.theme.GameColors
import com.lordofshadow.game.gameplay.AudioCue
import com.lordofshadow.game.gameplay.GameSettings
import kotlin.math.roundToInt

@Composable
fun GeneralSettingsTab(
    settings: GameSettings,
    copy: SettingsCopy,
    onUpdate: (GameSettings) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsCard {
            SettingsSectionHeader(R.drawable.ic_set_settings, copy.tabGeneral)
            SettingsToggleRow(R.drawable.ic_set_save, copy.autoSave, copy.autoSaveDesc, settings.autoSaveEnabled) {
                onUpdate(settings.copy(autoSaveEnabled = it))
            }
            SettingsToggleRow(R.drawable.ic_set_notification, copy.notifications, copy.notificationsDesc, settings.notificationsEnabled) {
                onUpdate(settings.copy(notificationsEnabled = it))
            }
            SettingsToggleRow(R.drawable.ic_set_attack, copy.combatAssist, copy.combatAssistDesc, settings.combatAssistEnabled) {
                onUpdate(settings.copy(combatAssistEnabled = it))
            }
            SettingsToggleRow(R.drawable.ic_set_vibration, copy.vibration, copy.vibrationDesc, settings.vibrationEnabled) {
                onUpdate(settings.copy(vibrationEnabled = it))
            }
            SettingsToggleRow(R.drawable.ic_set_subtitles, copy.subtitles, copy.subtitlesDesc, settings.subtitlesEnabled) {
                onUpdate(settings.copy(subtitlesEnabled = it))
            }
            SettingsToggleRow(R.drawable.ic_set_camera, copy.cameraFollow, copy.cameraFollowDesc, settings.autoCameraFollow) {
                onUpdate(settings.copy(autoCameraFollow = it))
            }
            SettingsToggleRow(R.drawable.ic_set_effects, copy.reducedMotion, copy.reducedMotionDesc, settings.reducedMotion) {
                onUpdate(settings.copy(reducedMotion = it))
            }
        }
        SettingsCard {
            SettingsSliderRow(
                iconRes = R.drawable.ic_set_resolution,
                label = copy.uiScale,
                description = copy.uiScaleDesc,
                value = settings.uiScale,
                valueRange = 0.85f..1.25f,
                valueText = "${(settings.uiScale * 100f).roundToInt()}%",
                onValueChange = { onUpdate(settings.copy(uiScale = it)) }
            )
            SettingsSliderRow(
                iconRes = R.drawable.ic_set_camera,
                label = copy.cameraSens,
                description = copy.cameraSensDesc,
                value = settings.cameraSensitivity,
                valueRange = 0.4f..2.0f,
                valueText = "${(settings.cameraSensitivity * 100f).roundToInt()}%",
                onValueChange = { onUpdate(settings.copy(cameraSensitivity = it)) }
            )
        }
    }
}

@Composable
fun GraphicsSettingsTab(
    settings: GameSettings,
    copy: SettingsCopy,
    previewBackground: (@Composable (Modifier) -> Unit)? = null,
    onUpdate: (GameSettings) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsCard {
            SettingsGraphicsPreviewPanel(settings = settings, title = copy.previewTitle, previewBackground = previewBackground)
        }
        SettingsCard {
            SettingsSectionHeader(R.drawable.ic_set_monitor, copy.gfxQuality)
            SettingsSegmentedRow(
                label = copy.gfxQuality,
                iconRes = R.drawable.ic_set_monitor,
                options = listOf(
                    GraphicsQuality.LOW to copy.qLow,
                    GraphicsQuality.MEDIUM to copy.qMed,
                    GraphicsQuality.HIGH to copy.qHigh,
                    GraphicsQuality.ULTRA to copy.qUltra
                ),
                selected = settings.quality,
                onSelect = { q ->
                    val autoScale = when (q) {
                        GraphicsQuality.LOW -> 0.75f
                        GraphicsQuality.MEDIUM -> 0.85f
                        GraphicsQuality.HIGH -> 1.0f
                        GraphicsQuality.ULTRA -> 1.0f
                    }
                    onUpdate(settings.copy(quality = q, renderScale = autoScale))
                }
            )
            SettingsSliderRow(
                iconRes = R.drawable.ic_set_resolution,
                label = copy.resolutionScale,
                value = settings.renderScale,
                valueRange = 0.60f..1.0f,
                valueText = "${(settings.renderScale * 100f).roundToInt()}%",
                onValueChange = { onUpdate(settings.copy(renderScale = it)) }
            )
            SettingsSegmentedRow(
                label = copy.shadowQuality,
                iconRes = R.drawable.ic_set_shadow,
                options = listOf(0 to copy.off, 1 to copy.qLow, 2 to copy.qHigh, 3 to copy.qUltra),
                selected = settings.shadowQuality,
                onSelect = { onUpdate(settings.copy(shadowQuality = it)) }
            )
            SettingsSegmentedRow(
                label = copy.textureQuality,
                iconRes = R.drawable.ic_set_texture,
                options = listOf(0 to copy.qLow, 1 to copy.qMed, 2 to copy.qHigh),
                selected = settings.textureQuality,
                onSelect = { onUpdate(settings.copy(textureQuality = it)) }
            )
            SettingsSegmentedRow(
                label = copy.fpsLimit,
                iconRes = R.drawable.ic_set_fps,
                options = listOf(30 to "30", 45 to "45", 60 to "60", 90 to "90"),
                selected = settings.frameRateLimit,
                onSelect = { onUpdate(settings.copy(frameRateLimit = it)) }
            )
            SettingsSliderRow(
                iconRes = R.drawable.ic_set_camera,
                label = copy.viewDistance,
                value = settings.viewDistance,
                valueRange = 0.65f..1.35f,
                valueText = "${(settings.viewDistance * 100f).roundToInt()}%",
                onValueChange = { onUpdate(settings.copy(viewDistance = it)) }
            )
            SettingsToggleRow(R.drawable.ic_set_effects, copy.visualEffects, null, settings.effectsEnabled) {
                onUpdate(settings.copy(effectsEnabled = it))
            }
            SettingsToggleRow(R.drawable.ic_set_resolution, copy.antiAliasing, copy.antiAliasingNote, settings.antiAliasingEnabled) {
                onUpdate(settings.copy(antiAliasingEnabled = it))
            }
            // Honest capability disclosure: OpenGL ES 2.0 renderer does not implement SSAO
            SettingsToggleRow(
                iconRes = R.drawable.ic_set_shadow,
                label = copy.ambientOcclusion,
                description = copy.unavailableGles2,
                checked = false,
                enabled = false,
                badge = "GLES 2.0",
                onCheckedChange = {}
            )
        }
    }
}

@Composable
fun AudioSettingsTab(
    settings: GameSettings,
    copy: SettingsCopy,
    onPreviewCue: (AudioCue) -> Unit,
    onUpdate: (GameSettings) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsCard(borderColor = if (settings.muteAll) GameColors.SettingsDanger.copy(alpha = 0.6f) else GameColors.SettingsGold.copy(alpha = 0.35f)) {
            SettingsToggleRow(
                iconRes = R.drawable.ic_set_mute,
                label = copy.muteAll,
                checked = settings.muteAll,
                onCheckedChange = { onUpdate(settings.copy(muteAll = it)) }
            )
            SettingsSliderRow(
                iconRes = R.drawable.ic_set_volume,
                label = copy.masterVol,
                value = settings.masterVolume,
                valueText = "${(settings.masterVolume * 100f).roundToInt()}%",
                enabled = !settings.muteAll,
                onValueChange = { onUpdate(settings.copy(masterVolume = it)) }
            )
        }
        SettingsAudioChannelRow(
            R.drawable.ic_set_music, copy.bgMusic, settings.musicEnabled, settings.muteAll,
            settings.musicVolume, copy.preview,
            onToggle = { onUpdate(settings.copy(musicEnabled = it)) },
            onVolumeChange = { onUpdate(settings.copy(musicVolume = it)) },
            onPreview = { onPreviewCue(AudioCue.MENU_MUSIC) }
        )
        SettingsAudioChannelRow(
            R.drawable.ic_set_music, copy.adaptiveMusic, settings.adaptiveMusicEnabled, settings.muteAll,
            settings.adaptiveMusicVolume, copy.preview,
            onToggle = { onUpdate(settings.copy(adaptiveMusicEnabled = it)) },
            onVolumeChange = { onUpdate(settings.copy(adaptiveMusicVolume = it)) },
            onPreview = { onPreviewCue(AudioCue.COMBAT_MUSIC) }
        )
        SettingsAudioChannelRow(
            R.drawable.ic_set_attack, copy.combatSounds, settings.combatSfxEnabled, settings.muteAll,
            settings.combatSfxVolume, copy.preview,
            onToggle = { onUpdate(settings.copy(combatSfxEnabled = it)) },
            onVolumeChange = { onUpdate(settings.copy(combatSfxVolume = it)) },
            onPreview = { onPreviewCue(AudioCue.SFX_SHADOW_MAGIC) }
        )
        SettingsAudioChannelRow(
            R.drawable.ic_set_sword_audio, copy.swordSounds, settings.swordSfxEnabled, settings.muteAll,
            settings.swordSfxVolume, copy.preview,
            onToggle = { onUpdate(settings.copy(swordSfxEnabled = it)) },
            onVolumeChange = { onUpdate(settings.copy(swordSfxVolume = it)) },
            onPreview = { onPreviewCue(AudioCue.SFX_SWORD_HIT) }
        )
        SettingsAudioChannelRow(
            R.drawable.ic_set_warning, copy.enemySounds, settings.enemySfxEnabled, settings.muteAll,
            settings.enemySfxVolume, copy.preview,
            onToggle = { onUpdate(settings.copy(enemySfxEnabled = it)) },
            onVolumeChange = { onUpdate(settings.copy(enemySfxVolume = it)) },
            onPreview = { onPreviewCue(AudioCue.SFX_FOOTSTEP_STONE) }
        )
        SettingsAudioChannelRow(
            R.drawable.ic_set_dialogue, copy.dialogue, settings.dialogueEnabled, settings.muteAll,
            settings.dialogueVolume, note = copy.reservedChannelNote,
            onToggle = { onUpdate(settings.copy(dialogueEnabled = it)) },
            onVolumeChange = { onUpdate(settings.copy(dialogueVolume = it)) }
        )
        SettingsAudioChannelRow(
            R.drawable.ic_set_environment, copy.environmentWeather, settings.ambienceEnabled, settings.muteAll,
            settings.ambienceVolume, copy.preview,
            onToggle = { onUpdate(settings.copy(ambienceEnabled = it)) },
            onVolumeChange = { onUpdate(settings.copy(ambienceVolume = it)) },
            onPreview = { onPreviewCue(AudioCue.AMBIENT_RAIN_STORM) }
        )
        SettingsAudioChannelRow(
            R.drawable.ic_set_volume, copy.uiSounds, settings.uiSfxEnabled, settings.muteAll,
            settings.uiSfxVolume, copy.preview,
            onToggle = { onUpdate(settings.copy(uiSfxEnabled = it)) },
            onVolumeChange = { onUpdate(settings.copy(uiSfxVolume = it)) },
            onPreview = { onPreviewCue(AudioCue.SFX_UI_SELECT) }
        )
    }
}

@Composable
fun ControlsSettingsTab(
    settings: GameSettings,
    copy: SettingsCopy,
    onOpenHudEditor: (() -> Unit)? = null,
    onUpdate: (GameSettings) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsCard {
            ControlLayoutEditor(
                settings = settings,
                copy = copy,
                onOffsetsChanged = { onUpdate(settings.copy(hudLayoutOffsets = it)) }
            )
            if (onOpenHudEditor != null) {
                OutlinedButton(
                    onClick = onOpenHudEditor,
                    border = BorderStroke(1.2.dp, GameColors.VioletBright.copy(alpha = 0.78f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("open_fullscreen_hud_editor_button")
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_set_gamepad),
                        contentDescription = null,
                        tint = GameColors.VioletBright,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (settings.language == GameLanguage.AR) "تخصيص الأزرار بملء الشاشة" else "Full-Screen Live HUD Editor",
                        color = GameColors.Ivory,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            OutlinedButton(
                onClick = {
                    onUpdate(
                        settings.copy(
                            hudLayoutOffsets = "",
                            hudControlOverrides = "",
                            hudButtonScale = 1f,
                            hudButtonOpacity = 0.92f,
                            joystickSize = 1f,
                            joystickSensitivity = 1f
                        )
                    )
                },
                border = BorderStroke(1.dp, GameColors.SettingsGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(painter = painterResource(id = R.drawable.ic_set_reset), contentDescription = null, tint = GameColors.SettingsGoldBright, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(8.dp))
                Text(copy.resetPositions, color = GameColors.SettingsGoldBright, fontWeight = FontWeight.SemiBold)
            }
        }
        SettingsCard {
            SettingsSliderRow(R.drawable.ic_set_gamepad, copy.buttonSize, settings.hudButtonScale, 0.75f..1.30f, "${(settings.hudButtonScale * 100f).roundToInt()}%") {
                onUpdate(settings.copy(hudButtonScale = it))
            }
            SettingsSliderRow(R.drawable.ic_set_effects, copy.buttonOpacity, settings.hudButtonOpacity, 0.35f..1.0f, "${(settings.hudButtonOpacity * 100f).roundToInt()}%") {
                onUpdate(settings.copy(hudButtonOpacity = it))
            }
            SettingsSliderRow(R.drawable.ic_set_joystick, copy.joystickSize, settings.joystickSize, 0.75f..1.35f, "${(settings.joystickSize * 100f).roundToInt()}%") {
                onUpdate(settings.copy(joystickSize = it))
            }
            SettingsSliderRow(R.drawable.ic_set_joystick, copy.joystickSens, settings.joystickSensitivity, 0.5f..1.8f, "${(settings.joystickSensitivity * 100f).roundToInt()}%") {
                onUpdate(settings.copy(joystickSensitivity = it))
            }
            SettingsSliderRow(R.drawable.ic_set_camera, copy.cameraSens, settings.cameraSensitivity, 0.4f..2.0f, "${(settings.cameraSensitivity * 100f).roundToInt()}%") {
                onUpdate(settings.copy(cameraSensitivity = it))
            }
        }
        SettingsCard {
            SettingsSectionHeader(R.drawable.ic_set_gamepad, copy.visibleButtons)
            SettingsToggleRow(R.drawable.ic_set_attack, copy.btnAttack, null, settings.showAttackBtn) { onUpdate(settings.copy(showAttackBtn = it)) }
            SettingsToggleRow(R.drawable.ic_set_sword_audio, copy.btnHeavy, null, settings.showHeavyAttackBtn) { onUpdate(settings.copy(showHeavyAttackBtn = it)) }
            SettingsToggleRow(R.drawable.ic_set_dodge, copy.btnDodge, null, settings.showDodgeBtn) { onUpdate(settings.copy(showDodgeBtn = it)) }
            SettingsToggleRow(R.drawable.ic_set_block, copy.btnBlock, null, settings.showBlockBtn) { onUpdate(settings.copy(showBlockBtn = it)) }
            SettingsToggleRow(R.drawable.ic_set_jump, copy.btnJump, null, settings.showJumpBtn) { onUpdate(settings.copy(showJumpBtn = it)) }
            SettingsToggleRow(R.drawable.ic_set_sprint, copy.btnSprint, null, settings.showSprintBtn) { onUpdate(settings.copy(showSprintBtn = it)) }
            SettingsToggleRow(R.drawable.ic_set_effects, copy.btnShadow, null, settings.showShadowBtn) { onUpdate(settings.copy(showShadowBtn = it)) }
            SettingsToggleRow(R.drawable.ic_set_interaction, copy.btnInteract, null, settings.showInteractBtn) { onUpdate(settings.copy(showInteractBtn = it)) }
        }
    }
}

@Composable
fun GameplaySettingsTab(
    settings: GameSettings,
    copy: SettingsCopy,
    onUpdate: (GameSettings) -> Unit
) {
    SettingsCard {
        SettingsSectionHeader(R.drawable.ic_set_attack, copy.tabGameplay)
        SettingsToggleRow(R.drawable.ic_set_camera, copy.cameraFollow, copy.cameraFollowDesc, settings.autoCameraFollow) {
            onUpdate(settings.copy(autoCameraFollow = it))
        }
        SettingsSliderRow(
            iconRes = R.drawable.ic_set_camera,
            label = copy.cameraSens,
            description = copy.cameraSensDesc,
            value = settings.cameraSensitivity,
            valueRange = 0.4f..2.0f,
            valueText = "${(settings.cameraSensitivity * 100f).roundToInt()}%",
            onValueChange = { onUpdate(settings.copy(cameraSensitivity = it)) }
        )
        SettingsToggleRow(R.drawable.ic_set_attack, copy.targetLock, copy.targetLockDesc, settings.targetLockEnabled) {
            onUpdate(settings.copy(targetLockEnabled = it))
        }
        SettingsToggleRow(R.drawable.ic_set_block, copy.combatAssist, copy.combatAssistDesc, settings.combatAssistEnabled) {
            onUpdate(settings.copy(combatAssistEnabled = it))
        }
        SettingsToggleRow(R.drawable.ic_set_warning, copy.damageIndicators, copy.damageIndicatorsDesc, settings.damageIndicatorsEnabled) {
            onUpdate(settings.copy(damageIndicatorsEnabled = it))
        }
        SettingsToggleRow(R.drawable.ic_set_info, copy.tutorialHints, copy.tutorialHintsDesc, settings.tutorialHintsEnabled) {
            onUpdate(settings.copy(tutorialHintsEnabled = it))
        }
        SettingsToggleRow(R.drawable.ic_set_subtitles, copy.subtitles, copy.subtitlesDesc, settings.subtitlesEnabled) {
            onUpdate(settings.copy(subtitlesEnabled = it))
        }
        SettingsToggleRow(R.drawable.ic_set_interaction, copy.autoInteract, copy.autoInteractDesc, settings.autoInteractEnabled) {
            onUpdate(settings.copy(autoInteractEnabled = it))
        }
    }
}

@Composable
fun LanguageSettingsTab(
    settings: GameSettings,
    copy: SettingsCopy,
    onUpdate: (GameSettings) -> Unit
) {
    SettingsCard {
        SettingsSectionHeader(R.drawable.ic_set_globe, copy.languageHeading)
        Text(text = copy.languageHint, fontSize = 11.5.sp, color = GameColors.SettingsTextSecondary)
        Spacer(Modifier.height(4.dp))
        GameLanguage.settingsLocales.chunked(2).forEach { pair ->
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { lang ->
                    val selected = settings.language == lang
                    Surface(
                        color = if (selected) GameColors.SettingsPurple.copy(alpha = 0.28f) else GameColors.SettingsSecondaryBg,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(
                            if (selected) 1.8.dp else 1.dp,
                            if (selected) GameColors.SettingsGoldBright else GameColors.SettingsGold.copy(alpha = 0.24f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(58.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onUpdate(settings.copy(language = lang)) }
                            .testTag("lang_option_${lang.code}")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                LanguageFlagBadge(lang)
                                Text(
                                    text = lang.label,
                                    fontSize = 13.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) GameColors.SettingsGoldBright else GameColors.SettingsText
                                )
                            }
                            if (selected) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_set_check),
                                    contentDescription = null,
                                    tint = GameColors.SettingsSuccess,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AboutSettingsTab(
    gameTitle: String,
    copy: SettingsCopy,
    onOpenSocial: (SocialPlatform) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SettingsCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_crystal_emblem),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(40.dp)
                )
                Text(
                    text = "LORD OF SHADOW",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = GameColors.SettingsGoldBright
                )
                Text(text = gameTitle, fontSize = 13.sp, color = GameColors.SettingsText)
                Text(
                    text = "${copy.versionLabel}: ${DeveloperConfig.APP_VERSION}",
                    fontSize = 12.sp,
                    color = GameColors.SettingsGold
                )
                GoldDivider(withVioletGem = true, height = 14.dp)
                Text(
                    text = "${copy.developerLabel}: ${DeveloperConfig.STUDIO_NAME}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = GameColors.SettingsPurpleLight
                )
                Text(
                    text = copy.copyrightText,
                    fontSize = 11.sp,
                    color = GameColors.SettingsTextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        }
        SettingsCard {
            SettingsSectionHeader(R.drawable.ic_set_credits, copy.creditsHeading)
            Text(text = copy.creditsBody, fontSize = 11.5.sp, color = GameColors.SettingsText)
        }
        SettingsCard {
            SettingsSectionHeader(R.drawable.ic_set_info, copy.licensesHeading)
            Text(text = copy.licensesBody, fontSize = 11.sp, color = GameColors.SettingsTextSecondary)
        }
        SettingsCard {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = copy.followDeveloper,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = GameColors.SettingsGoldBright
                )
                // Icons only — zero usernames, IDs, or phone numbers
                SocialMediaBar(onOpenPlatform = onOpenSocial)
            }
        }
    }
}

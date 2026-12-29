package com.lordofshadow.feature.gameplay.ui.mainmenu

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lordofshadow.core.common.GameLanguage
import com.lordofshadow.core.common.GraphicsQuality
import com.lordofshadow.data.content.ContentRepository
import com.lordofshadow.feature.gameplay.R
import com.lordofshadow.feature.gameplay.UiStrings
import com.lordofshadow.feature.gameplay.config.DeveloperConfig
import com.lordofshadow.feature.gameplay.ui.components.GoldDivider
import com.lordofshadow.feature.gameplay.ui.components.UtilityIconButton
import com.lordofshadow.feature.gameplay.ui.theme.GameColors
import com.lordofshadow.feature.gameplay.ui.theme.GameDimensions
import com.lordofshadow.game.gameplay.AudioCue
import com.lordofshadow.game.gameplay.CheckpointData
import com.lordofshadow.game.gameplay.GameRegion
import com.lordofshadow.game.gameplay.GameSettings
import kotlin.math.roundToInt

/**
 * Animated gothic modal container: dims background, fades in, and gently scales 0.96 -> 1.0.
 * Transitions become instant when [reducedMotion] is enabled.
 */
@Composable
fun GothicDialogFrame(
    title: String,
    closeContentDescription: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    maxWidthDp: Int = 520,
    fillHeightFraction: Float? = null,
    reducedMotion: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    var visible by remember { mutableStateOf(reducedMotion) }
    LaunchedEffect(Unit) { visible = true }

    val animMs = if (reducedMotion) 0 else MenuMotion.DIALOG_ENTER_MS
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = animMs, easing = MenuMotion.EaseCinematic),
        label = "dialog_alpha"
    )
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.96f,
        animationSpec = tween(durationMillis = animMs, easing = MenuMotion.EaseCinematic),
        label = "dialog_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GameColors.DeepBlack.copy(alpha = 0.80f * alpha))
            .clickable(onClick = onDismiss)
            .padding(14.dp),
        contentAlignment = Alignment.Center
    ) {
        val heightMod = if (fillHeightFraction != null) Modifier.fillMaxHeight(fillHeightFraction) else Modifier
        Surface(
            color = GameColors.Obsidian.copy(alpha = 0.96f),
            shape = RoundedCornerShape(GameDimensions.CardRadius),
            border = BorderStroke(1.5.dp, GameColors.RoyalGold.copy(alpha = 0.70f)),
            modifier = modifier
                .then(heightMod)
                .widthIn(max = maxWidthDp.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    this.alpha = alpha
                    scaleX = scale
                    scaleY = scale
                }
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = GameColors.BrightGold
                    )
                    UtilityIconButton(
                        iconRes = R.drawable.ic_close,
                        contentDescription = closeContentDescription,
                        onClick = onDismiss,
                        tint = GameColors.Silver,
                        borderColor = GameColors.RoyalGold.copy(alpha = 0.45f),
                        testTag = "dialog_close_button"
                    )
                }
                GoldDivider(withVioletGem = true, height = 14.dp)
                Spacer(Modifier.height(6.dp))
                content()
            }
        }
    }
}

@Composable
fun GothicConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    cancelLabel: String,
    isDestructive: Boolean = false,
    reducedMotion: Boolean = false,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    GothicDialogFrame(
        title = title,
        closeContentDescription = cancelLabel,
        reducedMotion = reducedMotion,
        onDismiss = onDismiss,
        maxWidthDp = 420
    ) {
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium,
            color = GameColors.Silver,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = onDismiss,
                border = BorderStroke(1.dp, GameColors.Muted.copy(alpha = 0.55f)),
                modifier = Modifier.weight(1f).height(48.dp)
            ) { Text(cancelLabel, color = GameColors.TextWhite) }
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isDestructive) GameColors.Crimson else GameColors.RoyalGold,
                    contentColor = if (isDestructive) Color.White else GameColors.DeepBlack
                ),
                modifier = Modifier.weight(1f).height(48.dp).testTag("dialog_confirm_button")
            ) {
                Icon(painter = painterResource(id = R.drawable.ic_confirm), contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(confirmLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * Six-category premium Settings screen:
 * Audio • Graphics • Controls • Language (single centralized selector) • Accessibility • Credits & Rights.
 */
@Composable
fun GothicSettingsDialog(
    strings: UiStrings,
    settings: GameSettings,
    isArabic: Boolean,
    initialTab: Int = SettingsTab.AUDIO,
    onUpdateSettings: (GameSettings) -> Unit,
    onDismiss: () -> Unit
) {
    var tabIndex by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 5)) }
    val tabs = listOf(
        strings.audioTab,
        strings.graphicsTab,
        strings.controlsTab,
        strings.languageLabel.substringBefore(" "),
        strings.accessibilityTab,
        strings.creditsTab
    )

    GothicDialogFrame(
        title = strings.settings,
        closeContentDescription = strings.cancel,
        reducedMotion = settings.reducedMotion,
        onDismiss = onDismiss,
        maxWidthDp = 660,
        fillHeightFraction = 0.90f
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            tabs.forEachIndexed { idx, label ->
                val selected = tabIndex == idx
                Surface(
                    color = if (selected) GameColors.ShadowViolet.copy(alpha = 0.42f) else GameColors.SurfaceDark,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        if (selected) 1.6.dp else 1.dp,
                        if (selected) GameColors.BrightGold else GameColors.RoyalGold.copy(alpha = 0.25f)
                    ),
                    modifier = Modifier
                        .height(48.dp)
                        .clickable { tabIndex = idx }
                        .testTag("settings_tab_$idx")
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) GameColors.BrightGold else GameColors.Muted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (tabIndex) {
                SettingsTab.AUDIO -> {
                    item {
                        SliderCard(
                            iconRes = R.drawable.ic_audio_on,
                            label = strings.masterVolumeLabel,
                            value = settings.masterVolume,
                            onValueChange = { onUpdateSettings(settings.copy(masterVolume = it)) }
                        )
                    }
                    item {
                        AudioToggleSliderCard(
                            label = strings.musicLabel,
                            enabled = settings.musicEnabled,
                            volume = settings.musicVolume,
                            onToggle = { onUpdateSettings(settings.copy(musicEnabled = it)) },
                            onVolumeChange = { onUpdateSettings(settings.copy(musicVolume = it)) }
                        )
                    }
                    item {
                        AudioToggleSliderCard(
                            label = strings.sfxLabel,
                            enabled = settings.sfxEnabled,
                            volume = settings.sfxVolume,
                            onToggle = { onUpdateSettings(settings.copy(sfxEnabled = it)) },
                            onVolumeChange = { onUpdateSettings(settings.copy(sfxVolume = it)) }
                        )
                    }
                    item {
                        AudioToggleSliderCard(
                            label = strings.ambienceLabel,
                            enabled = settings.ambienceEnabled,
                            volume = settings.ambienceVolume,
                            onToggle = { onUpdateSettings(settings.copy(ambienceEnabled = it)) },
                            onVolumeChange = { onUpdateSettings(settings.copy(ambienceVolume = it)) }
                        )
                    }
                    item {
                        AudioToggleSliderCard(
                            label = "${strings.dialogueVolumeLabel} (${if (isArabic) "مستقبلاً" else "Reserved"})",
                            enabled = settings.dialogueEnabled,
                            volume = settings.dialogueVolume,
                            onToggle = { onUpdateSettings(settings.copy(dialogueEnabled = it)) },
                            onVolumeChange = { onUpdateSettings(settings.copy(dialogueVolume = it)) }
                        )
                    }
                }
                SettingsTab.GRAPHICS -> {
                    item {
                        Text(strings.qualityLabel, style = MaterialTheme.typography.titleMedium, color = GameColors.RoyalGold)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            GraphicsQuality.entries.forEach { q ->
                                val selected = settings.quality == q
                                OutlinedButton(
                                    onClick = { onUpdateSettings(settings.copy(quality = q)) },
                                    border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) GameColors.BrightGold else GameColors.Muted.copy(alpha = 0.35f)),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Text(q.label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, color = if (selected) GameColors.BrightGold else GameColors.Muted)
                                }
                            }
                        }
                    }
                    item {
                        SliderCard(
                            iconRes = R.drawable.ic_display,
                            label = strings.renderScaleLabel,
                            value = settings.renderScale,
                            range = 0.70f..1.0f,
                            onValueChange = { onUpdateSettings(settings.copy(renderScale = it)) }
                        )
                    }
                    item {
                        ToggleCard(
                            iconRes = R.drawable.ic_graphics,
                            label = strings.effectsLabel,
                            subtitle = if (isArabic) "الضباب والجزيئات والإضاءة السحرية" else "Particles, fog layers, and arcane glow",
                            checked = settings.effectsEnabled,
                            onCheckedChange = { onUpdateSettings(settings.copy(effectsEnabled = it)) }
                        )
                    }
                    item {
                        Surface(
                            color = GameColors.SurfaceDark,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GameColors.RoyalGold.copy(alpha = 0.30f))
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.fpsLimitLabel, color = GameColors.TextWhite, fontWeight = FontWeight.Medium)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(30, 60).forEach { fps ->
                                        val selected = settings.frameRateLimit == fps
                                        OutlinedButton(
                                            onClick = { onUpdateSettings(settings.copy(frameRateLimit = fps)) },
                                            border = BorderStroke(1.5.dp, if (selected) GameColors.BrightGold else GameColors.Muted.copy(alpha = 0.35f)),
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("$fps FPS", color = if (selected) GameColors.BrightGold else GameColors.Muted)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                SettingsTab.CONTROLS -> {
                    item {
                        SliderCard(
                            iconRes = R.drawable.ic_controls,
                            label = strings.buttonSizeLabel,
                            value = settings.hudButtonScale,
                            range = 0.85f..1.25f,
                            onValueChange = { onUpdateSettings(settings.copy(hudButtonScale = it)) }
                        )
                    }
                    item {
                        SliderCard(
                            iconRes = R.drawable.ic_display,
                            label = strings.buttonOpacityLabel,
                            value = settings.hudButtonOpacity,
                            range = 0.45f..1.0f,
                            onValueChange = { onUpdateSettings(settings.copy(hudButtonOpacity = it)) }
                        )
                    }
                    item {
                        SliderCard(
                            iconRes = R.drawable.ic_compass,
                            label = strings.touchSensitivityLabel,
                            value = settings.touchSensitivity,
                            range = 0.5f..1.8f,
                            onValueChange = { onUpdateSettings(settings.copy(touchSensitivity = it)) }
                        )
                    }
                    item {
                        SliderCard(
                            iconRes = R.drawable.ic_map,
                            label = if (isArabic) "حساسية الكاميرا" else "Camera Sensitivity",
                            value = settings.cameraSensitivity,
                            range = 0.4f..2.0f,
                            onValueChange = { onUpdateSettings(settings.copy(cameraSensitivity = it)) }
                        )
                    }
                    item {
                        ToggleCard(
                            iconRes = R.drawable.ic_weapon,
                            label = strings.vibrationLabel,
                            subtitle = if (isArabic) "اهتزاز لمسي عند الضرب والصدّ" else "Haptic feedback on combat actions",
                            checked = settings.vibrationEnabled,
                            onCheckedChange = { onUpdateSettings(settings.copy(vibrationEnabled = it)) }
                        )
                    }
                    item {
                        OutlinedButton(
                            onClick = {
                                onUpdateSettings(
                                    settings.copy(
                                        hudButtonScale = 1.0f,
                                        hudButtonOpacity = 0.92f,
                                        touchSensitivity = 1.0f,
                                        cameraSensitivity = 1.0f,
                                        vibrationEnabled = true
                                    )
                                )
                            },
                            border = BorderStroke(1.2.dp, GameColors.RoyalGold.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Text(strings.resetLayoutLabel, color = GameColors.BrightGold, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                SettingsTab.LANGUAGE -> {
                    item {
                        Text(
                            text = if (isArabic) "اللغة المركزية للتطبيق (6 لغات)" else "Centralized App Language (6 Locales)",
                            color = GameColors.Muted,
                            fontSize = 12.sp
                        )
                        Spacer(Modifier.height(8.dp))
                        GameLanguage.entries.chunked(3).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowItems.forEach { lang ->
                                    val selected = settings.language == lang
                                    OutlinedButton(
                                        onClick = { onUpdateSettings(settings.copy(language = lang)) },
                                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) GameColors.MagicalPurple else GameColors.RoyalGold.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .background(
                                                if (selected) GameColors.ShadowViolet.copy(alpha = 0.25f) else Color.Transparent,
                                                RoundedCornerShape(10.dp)
                                            )
                                    ) {
                                        Text(
                                            lang.label,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (selected) GameColors.BrightGold else GameColors.Silver
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                SettingsTab.ACCESSIBILITY -> {
                    item {
                        ToggleCard(
                            iconRes = R.drawable.ic_accessibility,
                            label = strings.reducedMotionLabel,
                            subtitle = if (isArabic) "إيقاف حركات الخلفية وتبسيط انتقالات النوافذ" else "Pause background animations and simplify UI transitions",
                            checked = settings.reducedMotion,
                            onCheckedChange = { onUpdateSettings(settings.copy(reducedMotion = it)) }
                        )
                    }
                }
                else -> {
                    item {
                        Surface(
                            color = GameColors.SurfaceDark,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, GameColors.RoyalGold.copy(alpha = 0.40f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = R.drawable.ic_crystal_emblem),
                                    contentDescription = null,
                                    tint = Color.Unspecified,
                                    modifier = Modifier.size(34.dp)
                                )
                                Text("${DeveloperConfig.DEVELOPED_BY_LABEL} ${DeveloperConfig.STUDIO_NAME}", color = GameColors.BrightGold, fontWeight = FontWeight.Bold)
                                Text(strings.title, style = MaterialTheme.typography.headlineSmall, color = GameColors.TextWhite)
                                GoldDivider(withVioletGem = true, height = 14.dp)
                                Text(
                                    text = if (isArabic) {
                                        "20 ملفاً صوتياً مدمجاً (موسيقى تفاعلية، طقس، مؤثرات)\n6 لغات كاملة مع دعم العربية RTL\n4 شخصيات ثلاثية الأبعاد (glTF 2.0) ومعرض تفاعلي\nالإصدار ${DeveloperConfig.APP_VERSION}"
                                    } else {
                                        "20 bundled WAV audio cues (adaptive music, weather, SFX)\n6 full locales with native Arabic RTL\n4 rigged 3D characters (glTF 2.0) + live Gallery\nVersion ${DeveloperConfig.APP_VERSION}"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = GameColors.Silver,
                                    textAlign = TextAlign.Center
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
private fun SliderCard(
    iconRes: Int,
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float> = 0f..1f,
    onValueChange: (Float) -> Unit
) {
    Surface(
        color = GameColors.SurfaceDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, GameColors.RoyalGold.copy(alpha = 0.30f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(painter = painterResource(id = iconRes), contentDescription = null, tint = GameColors.BrightGold, modifier = Modifier.size(18.dp))
                    Text(label, style = MaterialTheme.typography.titleMedium, color = GameColors.TextWhite)
                }
                Text("${(value * 100f).roundToInt()}%", color = GameColors.RoyalGold, fontSize = 12.sp)
            }
            Slider(
                value = value.coerceIn(range.start, range.endInclusive),
                onValueChange = onValueChange,
                valueRange = range,
                colors = SliderDefaults.colors(
                    thumbColor = GameColors.BrightGold,
                    activeTrackColor = GameColors.RoyalGold,
                    inactiveTrackColor = GameColors.SurfaceRaised
                )
            )
        }
    }
}

@Composable
private fun ToggleCard(
    iconRes: Int,
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        color = GameColors.SurfaceDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, GameColors.RoyalGold.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(painter = painterResource(id = iconRes), contentDescription = null, tint = GameColors.BrightGold, modifier = Modifier.size(20.dp))
                Column {
                    Text(label, style = MaterialTheme.typography.titleMedium, color = GameColors.TextWhite)
                    Text(subtitle, color = GameColors.Muted, fontSize = 11.sp)
                }
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(checkedThumbColor = GameColors.DeepBlack, checkedTrackColor = GameColors.RoyalGold)
            )
        }
    }
}

@Composable
private fun AudioToggleSliderCard(
    label: String,
    enabled: Boolean,
    volume: Float,
    onToggle: (Boolean) -> Unit,
    onVolumeChange: (Float) -> Unit
) {
    Surface(
        color = GameColors.SurfaceDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, GameColors.RoyalGold.copy(alpha = if (enabled) 0.32f else 0.14f))
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(
                        painter = painterResource(id = if (enabled) R.drawable.ic_audio_on else R.drawable.ic_audio_off),
                        contentDescription = null,
                        tint = if (enabled) GameColors.BrightGold else GameColors.Muted,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(label, style = MaterialTheme.typography.titleMedium, color = GameColors.TextWhite)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${(volume * 100f).roundToInt()}%", color = GameColors.RoyalGold, fontSize = 12.sp)
                    Switch(
                        checked = enabled,
                        onCheckedChange = onToggle,
                        colors = SwitchDefaults.colors(checkedThumbColor = GameColors.DeepBlack, checkedTrackColor = GameColors.RoyalGold)
                    )
                }
            }
            Slider(
                value = volume.coerceIn(0f, 1f),
                onValueChange = onVolumeChange,
                enabled = enabled,
                colors = SliderDefaults.colors(
                    thumbColor = GameColors.BrightGold,
                    activeTrackColor = GameColors.RoyalGold,
                    inactiveTrackColor = GameColors.SurfaceRaised
                )
            )
        }
    }
}

@Composable
fun GothicCampaignDialog(
    strings: UiStrings,
    isArabic: Boolean,
    savedCheckpoint: CheckpointData,
    reducedMotion: Boolean = false,
    onLoadCheckpoint: () -> Unit,
    onPreviewAudio: (AudioCue, AudioCue) -> Unit,
    onOpenCharacterGallery: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf(strings.chaptersTab, strings.saveSlotLabel, strings.charactersTab, strings.abilitiesTab)

    GothicDialogFrame(
        title = strings.storyMissionsBtn,
        closeContentDescription = strings.cancel,
        reducedMotion = reducedMotion,
        onDismiss = onDismiss,
        maxWidthDp = 660,
        fillHeightFraction = 0.90f
    ) {
        SecondaryTabRow(selectedTabIndex = tabIndex, containerColor = Color.Transparent, contentColor = GameColors.BrightGold) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = tabIndex == idx,
                    onClick = { tabIndex = idx },
                    text = { Text(title, fontSize = 11.5.sp, maxLines = 1, color = if (tabIndex == idx) GameColors.BrightGold else GameColors.Muted) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            when (tabIndex) {
                0 -> items(ContentRepository.chapters) { ch ->
                    Surface(
                        color = GameColors.SurfaceDark,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, if (ch.playable) GameColors.RoyalGold.copy(alpha = 0.62f) else GameColors.Muted.copy(alpha = 0.16f))
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(painter = painterResource(id = R.drawable.ic_quest), contentDescription = null, tint = if (ch.playable) GameColors.BrightGold else GameColors.Muted, modifier = Modifier.size(20.dp))
                                Column {
                                    Text("${ch.number}. ${if (isArabic) ch.titleAr else ch.titleEn}", style = MaterialTheme.typography.titleMedium, color = GameColors.TextWhite)
                                    Text("${if (isArabic) ch.locationAr else ch.locationEn} • ${if (isArabic) ch.conflictAr else ch.conflictEn}", style = MaterialTheme.typography.bodyMedium, color = GameColors.Muted)
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { onPreviewAudio(ch.musicCue, ch.ambientCue) },
                                border = BorderStroke(1.dp, GameColors.MagicalPurple.copy(alpha = 0.65f)),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(painter = painterResource(id = R.drawable.ic_audio_on), contentDescription = strings.playPreview, tint = GameColors.VioletBright, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (ch.playable) strings.playableBadge else strings.playPreview, fontSize = 11.sp, color = if (ch.playable) GameColors.BrightGold else GameColors.TextWhite)
                            }
                        }
                    }
                }
                1 -> item {
                    Surface(
                        color = GameColors.SurfaceDark,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, GameColors.RoyalGold.copy(alpha = if (savedCheckpoint.hasSavedProgress) 0.65f else 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().padding(16.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(painter = painterResource(id = R.drawable.ic_save), contentDescription = null, tint = if (savedCheckpoint.hasSavedProgress) GameColors.BrightGold else GameColors.Muted, modifier = Modifier.size(26.dp))
                                Column {
                                    Text(
                                        text = if (savedCheckpoint.hasSavedProgress) (if (savedCheckpoint.region == GameRegion.CRYPT) strings.regionCrypt else strings.regionPrison) else (if (isArabic) "لا توجد نقطة حفظ بعد" else "No saved checkpoint yet"),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = GameColors.TextWhite
                                    )
                                    Text(
                                        text = if (savedCheckpoint.hasSavedProgress) "${strings.sealsLabel}: ${savedCheckpoint.activatedSealIds.size}/3" else (if (isArabic) "ابدأ لعبة جديدة لحفظ تقدمك تلقائياً." else "Start a new game to save progress automatically."),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = GameColors.Muted
                                    )
                                }
                            }
                            if (savedCheckpoint.hasSavedProgress) {
                                Button(
                                    onClick = onLoadCheckpoint,
                                    colors = ButtonDefaults.buttonColors(containerColor = GameColors.RoyalGold, contentColor = GameColors.DeepBlack),
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(painter = painterResource(id = R.drawable.ic_load), contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.loadGame, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                2 -> {
                    item {
                        Button(
                            onClick = onOpenCharacterGallery,
                            colors = ButtonDefaults.buttonColors(containerColor = GameColors.RoyalGold, contentColor = GameColors.DeepBlack),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("open_3d_gallery_button")
                        ) {
                            Icon(painter = painterResource(id = R.drawable.ic_character), contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(if (isArabic) "معرض الشخصيات ثلاثية الأبعاد (3D)" else "Open 3D Character Gallery", fontWeight = FontWeight.Bold)
                        }
                    }
                    items(ContentRepository.characters) { c ->
                        Surface(color = GameColors.SurfaceDark, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, GameColors.RoyalGold.copy(alpha = 0.22f))) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(painter = painterResource(id = R.drawable.ic_character), contentDescription = null, tint = GameColors.BrightGold, modifier = Modifier.size(20.dp))
                                    Column {
                                        Text("${if (isArabic) c.nameAr else c.nameEn} — ${if (isArabic) c.roleAr else c.roleEn}", style = MaterialTheme.typography.titleMedium, color = GameColors.TextWhite)
                                        Text(if (isArabic) c.powerAr else c.powerEn, style = MaterialTheme.typography.bodyMedium, color = GameColors.Muted)
                                    }
                                }
                                Text(if (c.playableInSlice) strings.inSliceBadge else strings.plannedBadge, style = MaterialTheme.typography.labelMedium, color = if (c.playableInSlice) GameColors.BrightGold else GameColors.VioletBright)
                            }
                        }
                    }
                }
                else -> items(ContentRepository.abilities) { ab ->
                    Surface(color = GameColors.SurfaceDark, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, GameColors.MagicalPurple.copy(alpha = 0.28f))) {
                        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(if (isArabic) ab.nameAr else ab.nameEn, style = MaterialTheme.typography.titleMedium, color = GameColors.BrightGold)
                                Text(if (isArabic) ab.summaryAr else ab.summaryEn, style = MaterialTheme.typography.bodyMedium, color = GameColors.Silver)
                            }
                            Text(if (ab.unlockedInSlice) strings.inSliceBadge else strings.plannedBadge, style = MaterialTheme.typography.labelMedium, color = if (ab.unlockedInSlice) GameColors.BrightGold else GameColors.VioletBright)
                        }
                    }
                }
            }
        }
    }
}

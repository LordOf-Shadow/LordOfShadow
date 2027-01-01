package com.lordofshadow.feature.gameplay.ui.mainmenu

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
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
import com.lordofshadow.data.content.ContentRepository
import com.lordofshadow.feature.gameplay.R
import com.lordofshadow.feature.gameplay.UiStrings
import com.lordofshadow.feature.gameplay.config.SocialPlatform
import com.lordofshadow.feature.gameplay.ui.components.GoldDivider
import com.lordofshadow.feature.gameplay.ui.components.UtilityIconButton
import com.lordofshadow.feature.gameplay.ui.settings.SettingsWindow
import com.lordofshadow.feature.gameplay.ui.theme.GameColors
import com.lordofshadow.feature.gameplay.ui.theme.GameDimensions
import com.lordofshadow.core.common.GameLanguage
import com.lordofshadow.game.gameplay.AudioCue
import com.lordofshadow.game.gameplay.CheckpointData
import com.lordofshadow.game.gameplay.GameRegion
import com.lordofshadow.game.gameplay.GameSettings
import com.lordofshadow.game.gameplay.MissionCatalog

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
 * Unified 7-tab AAA Settings window delegating to [SettingsWindow].
 */
@Composable
fun GothicSettingsDialog(
    strings: UiStrings,
    settings: GameSettings,
    isArabic: Boolean,
    initialTab: Int = SettingsTab.GENERAL,
    previewBackground: (@Composable (Modifier) -> Unit)? = null,
    onPreviewCue: (AudioCue) -> Unit = {},
    onOpenSocial: (SocialPlatform) -> Unit = {},
    onOpenAbout: () -> Unit = {},
    onOpenHudEditor: (() -> Unit)? = null,
    onTabChanged: (Int) -> Unit = {},
    onUpdateSettings: (GameSettings) -> Unit,
    onDismiss: () -> Unit
) {
    SettingsWindow(
        settings = settings,
        gameTitle = strings.title,
        closeContentDescription = strings.cancel,
        initialTab = initialTab,
        previewBackground = previewBackground,
        onPreviewCue = onPreviewCue,
        onOpenSocial = onOpenSocial,
        onOpenAbout = onOpenAbout,
        onOpenHudEditor = onOpenHudEditor,
        onTabChanged = onTabChanged,
        onUpdateSettings = onUpdateSettings,
        onDismiss = onDismiss
    )
}

@Composable
fun GothicCampaignDialog(
    strings: UiStrings,
    isArabic: Boolean,
    savedCheckpoint: CheckpointData,
    reducedMotion: Boolean = false,
    onLoadCheckpoint: () -> Unit,
    onPlayRegion: (GameRegion) -> Unit = {},
    onPreviewAudio: (AudioCue, AudioCue) -> Unit,
    onOpenCharacterGallery: () -> Unit = {},
    onDismiss: () -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    val tabs = listOf(strings.chaptersTab, strings.saveSlotLabel, strings.charactersTab, strings.abilitiesTab)
    val lang = if (isArabic) GameLanguage.AR else GameLanguage.EN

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
                0 -> {
                    items(ContentRepository.chapters) { ch ->
                        val targetRegion = ch.region
                        val isUnlocked = targetRegion != null && MissionCatalog.isChapterUnlocked(targetRegion, savedCheckpoint.unlockedStages)
                        val chapterMissions = targetRegion?.let { MissionCatalog.missionsFor(it) }.orEmpty()
                        val doneMissions = chapterMissions.count { it.id in savedCheckpoint.completedMissionIds }
                        Surface(
                            color = GameColors.SurfaceDark,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (ch.playable) GameColors.RoyalGold.copy(alpha = if (isUnlocked) 0.72f else 0.28f) else GameColors.Muted.copy(alpha = 0.16f))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            painter = painterResource(id = if (isUnlocked || !ch.playable) R.drawable.ic_quest else R.drawable.ic_ws_locked),
                                            contentDescription = null,
                                            tint = if (isUnlocked) GameColors.BrightGold else GameColors.Muted,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("${ch.number}. ${if (isArabic) ch.titleAr else ch.titleEn}", style = MaterialTheme.typography.titleMedium, color = if (isUnlocked) GameColors.TextWhite else GameColors.Muted)
                                            Text("${if (isArabic) ch.locationAr else ch.locationEn} • ${if (isArabic) ch.conflictAr else ch.conflictEn}", style = MaterialTheme.typography.bodyMedium, color = GameColors.Muted)
                                            if (chapterMissions.isNotEmpty()) {
                                                Text(
                                                    text = if (isArabic) "المهام: $doneMissions / ${chapterMissions.size}" else "Missions: $doneMissions / ${chapterMissions.size}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (doneMissions == chapterMissions.size) GameColors.EmeraldSuccess else GameColors.VioletBright
                                                )
                                            }
                                            if (!isUnlocked && targetRegion != null && ch.playable) {
                                                val prereq = MissionCatalog.prerequisiteChapter(targetRegion)
                                                val lockText = if (prereq != null) {
                                                    if (isArabic) "مقفل • أكمل ${prereq.title(lang)} أولاً" else "Locked • Complete ${prereq.title(lang)} first"
                                                } else {
                                                    if (isArabic) "مقفل" else "Locked"
                                                }
                                                Text(
                                                    text = lockText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = GameColors.Crimson
                                                )
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                        if (targetRegion != null && ch.playable) {
                                            Button(
                                                onClick = { if (isUnlocked) onPlayRegion(targetRegion) },
                                                enabled = isUnlocked,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = GameColors.RoyalGold,
                                                    contentColor = GameColors.DeepBlack,
                                                    disabledContainerColor = GameColors.SurfaceRaised.copy(alpha = 0.7f),
                                                    disabledContentColor = GameColors.Muted
                                                ),
                                                modifier = Modifier.height(48.dp).testTag("play_stage_${targetRegion.id}")
                                            ) {
                                                Text(
                                                    text = if (isUnlocked) {
                                                        if (isArabic) "العب" else "Play"
                                                    } else {
                                                        if (isArabic) "مقفل" else "Locked"
                                                    },
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { onPreviewAudio(ch.musicCue, ch.ambientCue) },
                                            border = BorderStroke(1.dp, GameColors.MagicalPurple.copy(alpha = 0.65f)),
                                            modifier = Modifier.height(48.dp).testTag("preview_chapter_${ch.number}")
                                        ) {
                                            Icon(painter = painterResource(id = R.drawable.ic_audio_on), contentDescription = strings.playPreview, tint = GameColors.VioletBright, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        val cryptUnlocked = MissionCatalog.isChapterUnlocked(GameRegion.CRYPT, savedCheckpoint.unlockedStages)
                        val cryptPrereq = MissionCatalog.prerequisiteChapter(GameRegion.CRYPT)
                        Surface(
                            color = GameColors.SurfaceDark,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GameColors.MagicalPurple.copy(alpha = if (cryptUnlocked) 0.65f else 0.25f))
                        ) {
                            Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        painter = painterResource(id = if (cryptUnlocked) R.drawable.ic_quest else R.drawable.ic_ws_locked),
                                        contentDescription = null,
                                        tint = if (cryptUnlocked) GameColors.VioletBright else GameColors.Muted,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column {
                                        Text(GameRegion.CRYPT.title(lang), style = MaterialTheme.typography.titleMedium, color = if (cryptUnlocked) GameColors.VioletBright else GameColors.Muted)
                                        Text(GameRegion.CRYPT.subtitle(lang), style = MaterialTheme.typography.bodyMedium, color = GameColors.Muted)
                                        if (!cryptUnlocked && cryptPrereq != null) {
                                            Text(
                                                text = if (isArabic) "مقفل • أكمل ${cryptPrereq.title(lang)} أولاً" else "Locked • Complete ${cryptPrereq.title(lang)} first",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GameColors.Crimson
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = { if (cryptUnlocked) onPlayRegion(GameRegion.CRYPT) },
                                    enabled = cryptUnlocked,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = GameColors.MagicalPurple,
                                        contentColor = Color.White,
                                        disabledContainerColor = GameColors.SurfaceRaised.copy(alpha = 0.7f),
                                        disabledContentColor = GameColors.Muted
                                    ),
                                    modifier = Modifier.height(48.dp).testTag("play_stage_shadow_sanctum")
                                ) {
                                    Text(
                                        text = if (cryptUnlocked) (if (isArabic) "العب" else "Play") else (if (isArabic) "مقفل" else "Locked"),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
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
                                        text = if (savedCheckpoint.hasSavedProgress) savedCheckpoint.region.title(lang) else (if (isArabic) "لا توجد نقطة حفظ بعد" else "No saved checkpoint yet"),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = GameColors.TextWhite
                                    )
                                    Text(
                                        text = if (savedCheckpoint.hasSavedProgress) {
                                            if (isArabic) "المراحل المفتوحة: ${savedCheckpoint.unlockedStages.size}/${GameRegion.entries.size} • ${strings.sealsLabel}: ${savedCheckpoint.activatedSealIds.size}/3"
                                            else "Stages unlocked: ${savedCheckpoint.unlockedStages.size}/${GameRegion.entries.size} • ${strings.sealsLabel}: ${savedCheckpoint.activatedSealIds.size}/3"
                                        } else (if (isArabic) "ابدأ لعبة جديدة لحفظ تقدمك تلقائياً." else "Start a new game to save progress automatically."),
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

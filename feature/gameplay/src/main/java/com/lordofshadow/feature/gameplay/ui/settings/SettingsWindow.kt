package com.lordofshadow.feature.gameplay.ui.settings

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lordofshadow.feature.gameplay.R
import com.lordofshadow.feature.gameplay.config.SocialPlatform
import com.lordofshadow.feature.gameplay.ui.components.GoldDivider
import com.lordofshadow.feature.gameplay.ui.components.UtilityIconButton
import com.lordofshadow.feature.gameplay.ui.mainmenu.MenuMotion
import com.lordofshadow.feature.gameplay.ui.mainmenu.SettingsTab
import com.lordofshadow.feature.gameplay.ui.theme.GameColors
import com.lordofshadow.game.gameplay.AudioCue
import com.lordofshadow.game.gameplay.GameSettings
import kotlinx.coroutines.delay

private data class SettingsNavItem(
    val index: Int,
    @DrawableRes val iconRes: Int,
    val label: String
)

@Composable
fun SettingsWindow(
    settings: GameSettings,
    gameTitle: String,
    closeContentDescription: String,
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
    val copy = remember(settings.language) { settingsCopy(settings.language) }
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 5)) }
    var visible by remember { mutableStateOf(settings.reducedMotion) }
    var showSavedToast by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { visible = true }
    LaunchedEffect(showSavedToast) {
        if (showSavedToast) {
            delay(1800)
            showSavedToast = false
        }
    }

    val animMs = if (settings.reducedMotion) 0 else MenuMotion.DIALOG_ENTER_MS
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(durationMillis = animMs, easing = MenuMotion.EaseCinematic),
        label = "settings_alpha"
    )
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.96f,
        animationSpec = tween(durationMillis = animMs, easing = MenuMotion.EaseCinematic),
        label = "settings_scale"
    )

    val navItems = remember(copy) {
        listOf(
            SettingsNavItem(SettingsTab.GENERAL, R.drawable.ic_set_settings, copy.tabGeneral),
            SettingsNavItem(SettingsTab.GRAPHICS, R.drawable.ic_set_monitor, copy.tabGraphics),
            SettingsNavItem(SettingsTab.AUDIO, R.drawable.ic_set_volume, copy.tabAudio),
            SettingsNavItem(SettingsTab.CONTROLS, R.drawable.ic_set_gamepad, copy.tabControls),
            SettingsNavItem(SettingsTab.GAMEPLAY, R.drawable.ic_set_attack, copy.tabGameplay),
            SettingsNavItem(SettingsTab.LANGUAGE, R.drawable.ic_set_globe, copy.tabLanguage)
        )
    }
    val aboutNavItem = remember(copy) {
        SettingsNavItem(SettingsTab.ABOUT, R.drawable.ic_set_info, copy.tabAbout)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(GameColors.SettingsBg.copy(alpha = 0.86f * alpha))
            .clickable { onDismiss() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = GameColors.SettingsBg.copy(alpha = 0.97f),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(
                1.5.dp,
                Brush.linearGradient(
                    listOf(
                        GameColors.SettingsGold.copy(alpha = 0.85f),
                        GameColors.SettingsPurpleLight.copy(alpha = 0.55f),
                        GameColors.SettingsGold.copy(alpha = 0.85f)
                    )
                )
            ),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 960.dp)
                .graphicsLayer {
                    this.alpha = alpha
                    scaleX = scale
                    scaleY = scale
                }
                .clickable(enabled = false) {}
                .testTag("settings_window")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                GameColors.SettingsSecondaryBg,
                                GameColors.SettingsBg,
                                Color(0xFF100A1D)
                            )
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_crystal_emblem),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(30.dp)
                        )
                        Column {
                            Text(
                                text = copy.windowTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = GameColors.SettingsGoldBright
                            )
                            Text(
                                text = "LORD OF SHADOW",
                                fontSize = 10.sp,
                                letterSpacing = 1.6.sp,
                                color = GameColors.SettingsTextSecondary
                            )
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedVisibility(visible = showSavedToast, enter = fadeIn(), exit = fadeOut()) {
                            Surface(
                                color = GameColors.SettingsSuccess.copy(alpha = 0.22f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, GameColors.SettingsSuccess)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = R.drawable.ic_set_check),
                                        contentDescription = null,
                                        tint = GameColors.SettingsSuccess,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(copy.savedToast, fontSize = 11.sp, color = GameColors.SettingsSuccess, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        UtilityIconButton(
                            iconRes = R.drawable.ic_set_close,
                            contentDescription = closeContentDescription,
                            onClick = onDismiss,
                            tint = GameColors.SettingsGoldBright,
                            borderColor = GameColors.SettingsGold.copy(alpha = 0.55f),
                            testTag = "dialog_close_button"
                        )
                    }
                }

                GoldDivider(withVioletGem = true, height = 12.dp)

                BoxWithConstraints(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(vertical = 6.dp)
                ) {
                    val useSidebar = maxWidth >= 600.dp

                    val tabContent: @Composable (Modifier) -> Unit = { mod ->
                        Crossfade(
                            targetState = selectedTab,
                            animationSpec = tween(if (settings.reducedMotion) 0 else 180),
                            modifier = mod,
                            label = "settings_tab_fade"
                        ) { tab ->
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                when (tab) {
                                    SettingsTab.GENERAL -> GeneralSettingsTab(settings, copy, onUpdateSettings)
                                    SettingsTab.GRAPHICS -> GraphicsSettingsTab(settings, copy, previewBackground, onUpdateSettings)
                                    SettingsTab.AUDIO -> AudioSettingsTab(settings, copy, onPreviewCue, onUpdateSettings)
                                    SettingsTab.CONTROLS -> ControlsSettingsTab(settings, copy, onOpenHudEditor, onUpdateSettings)
                                    SettingsTab.GAMEPLAY -> GameplaySettingsTab(settings, copy, onUpdateSettings)
                                    else -> LanguageSettingsTab(settings, copy, onUpdateSettings)
                                }
                            }
                        }
                    }

                    if (useSidebar) {
                        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(
                                modifier = Modifier
                                    .width(166.dp)
                                    .fillMaxHeight()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                navItems.forEach { item ->
                                    SidebarNavButton(
                                        item = item,
                                        selected = selectedTab == item.index,
                                        onClick = {
                                            selectedTab = item.index
                                            onTabChanged(item.index)
                                            onPreviewCue(AudioCue.SFX_UI_SELECT)
                                        }
                                    )
                                }
                                GoldDivider(
                                    withVioletGem = false,
                                    height = 10.dp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                                SidebarAboutButton(
                                    item = aboutNavItem,
                                    onClick = {
                                        onPreviewCue(AudioCue.SFX_UI_SELECT)
                                        onTabChanged(selectedTab)
                                        onOpenAbout()
                                    }
                                )
                            }
                            tabContent(Modifier.weight(1f).fillMaxHeight())
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                navItems.forEach { item ->
                                    CompactTopTabChip(
                                        item = item,
                                        selected = selectedTab == item.index,
                                        onClick = {
                                            selectedTab = item.index
                                            onTabChanged(item.index)
                                            onPreviewCue(AudioCue.SFX_UI_SELECT)
                                        }
                                    )
                                }
                                CompactTopTabChip(
                                    item = aboutNavItem,
                                    selected = false,
                                    onClick = {
                                        onPreviewCue(AudioCue.SFX_UI_SELECT)
                                        onTabChanged(selectedTab)
                                        onOpenAbout()
                                    }
                                )
                            }
                            tabContent(Modifier.weight(1f).fillMaxWidth())
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            onUpdateSettings(GameSettings.defaults(keepLanguage = settings.language))
                            onPreviewCue(AudioCue.SFX_UI_SELECT)
                            showSavedToast = true
                        },
                        border = BorderStroke(1.dp, GameColors.SettingsGold.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("settings_reset_button")
                    ) {
                        Icon(painter = painterResource(id = R.drawable.ic_set_reset), contentDescription = null, tint = GameColors.SettingsGoldBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(copy.resetDefaults, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = GameColors.SettingsText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Button(
                        onClick = {
                            onUpdateSettings(settings)
                            onPreviewCue(AudioCue.SFX_UI_SELECT)
                            showSavedToast = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GameColors.SettingsPurple, contentColor = GameColors.SettingsText),
                        border = BorderStroke(1.2.dp, GameColors.SettingsGoldBright.copy(alpha = 0.85f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.2f).height(48.dp).testTag("settings_save_button")
                    ) {
                        Icon(painter = painterResource(id = R.drawable.ic_set_save), contentDescription = null, tint = GameColors.SettingsGoldBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(copy.saveSettings, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = GameColors.SettingsText, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarNavButton(item: SettingsNavItem, selected: Boolean, onClick: () -> Unit) {
    Surface(
        color = if (selected) GameColors.SettingsPurple.copy(alpha = 0.36f) else GameColors.SettingsCardBg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            if (selected) 1.6.dp else 1.dp,
            if (selected) GameColors.SettingsGoldBright else GameColors.SettingsGold.copy(alpha = 0.22f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("settings_tab_${item.index}")
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                painter = painterResource(id = item.iconRes),
                contentDescription = null,
                tint = if (selected) GameColors.SettingsGoldBright else GameColors.SettingsTextSecondary,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = item.label,
                fontSize = 12.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) GameColors.SettingsGoldBright else GameColors.SettingsText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SidebarAboutButton(item: SettingsNavItem, onClick: () -> Unit) {
    Surface(
        color = GameColors.SettingsCardBg,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, GameColors.SettingsGold.copy(alpha = 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag("settings_open_about_button")
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    painter = painterResource(id = item.iconRes),
                    contentDescription = null,
                    tint = GameColors.SettingsGoldBright,
                    modifier = Modifier.size(19.dp)
                )
                Text(
                    text = item.label,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = GameColors.SettingsGoldBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
            Icon(
                painter = painterResource(id = R.drawable.ic_arrow_chevron),
                contentDescription = null,
                tint = GameColors.SettingsGold.copy(alpha = 0.8f),
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer {
                        if (isRtl) rotationZ = 180f
                    }
            )
        }
    }
}

@Composable
private fun CompactTopTabChip(item: SettingsNavItem, selected: Boolean, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) GameColors.SettingsPurple.copy(alpha = 0.34f) else GameColors.SettingsCardBg)
            .border(
                if (selected) 1.4.dp else 1.dp,
                if (selected) GameColors.SettingsGoldBright else GameColors.SettingsGold.copy(alpha = 0.22f),
                RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag("settings_tab_${item.index}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Icon(
                painter = painterResource(id = item.iconRes),
                contentDescription = null,
                tint = if (selected) GameColors.SettingsGoldBright else GameColors.SettingsTextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = item.label,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) GameColors.SettingsGoldBright else GameColors.SettingsText,
                maxLines = 1
            )
        }
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(if (selected) 36.dp else 0.dp)
                .height(2.dp)
                .background(GameColors.SettingsGoldBright)
        )
    }
}

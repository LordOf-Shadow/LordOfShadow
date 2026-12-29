package com.lordofshadow.feature.gameplay.ui.mainmenu

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lordofshadow.feature.gameplay.UiStrings
import com.lordofshadow.feature.gameplay.config.DeveloperConfig
import com.lordofshadow.feature.gameplay.config.SocialPlatform
import com.lordofshadow.feature.gameplay.ui.components.AnimatedBackground
import com.lordofshadow.feature.gameplay.ui.components.DeveloperCreditBadge
import com.lordofshadow.feature.gameplay.ui.components.GameTitleIdentity
import com.lordofshadow.feature.gameplay.ui.components.TapToContinueHint
import com.lordofshadow.feature.gameplay.ui.theme.GameColors
import com.lordofshadow.feature.gameplay.ui.theme.GameDimensions

@Composable
fun MainMenuScreen(
    strings: UiStrings,
    isArabic: Boolean,
    hasSavedCheckpoint: Boolean,
    hasUnreadNotifications: Boolean,
    effectsEnabled: Boolean,
    reducedMotion: Boolean,
    backgroundContent: @Composable (Modifier) -> Unit,
    onStartGame: () -> Unit,
    onContinue: () -> Unit,
    onOpenStory: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenControls: () -> Unit,
    onOpenStore: () -> Unit,
    onOpenRewards: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenLanguage: () -> Unit,
    onOpenSocial: (SocialPlatform) -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse = rememberMenuPulseState(reducedMotion = reducedMotion)
    var revealed by remember { mutableStateOf(reducedMotion) }

    LaunchedEffect(Unit) {
        revealed = true
    }

    val enterMs = if (reducedMotion) 0 else 420

    // Fixed widescreen LTR frame so the composition strictly preserves the reference:
    // LEFT: 5 ornate buttons + bottom Privacy / Terms / Language
    // CENTER: Adam facing the glowing purple gothic castle + full moon
    // RIGHT: 4 circular utility icons + winged crystal title + quote + social icons + ALSTATH DEVE + version
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(modifier = modifier.fillMaxSize()) {
            AnimatedBackground(
                backgroundContent = backgroundContent,
                effectsEnabled = effectsEnabled,
                reducedMotion = reducedMotion
            )

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(
                        horizontal = GameDimensions.ScreenHorizontalPadding,
                        vertical = GameDimensions.ScreenVerticalPadding
                    )
            ) {
                // Top-right 4 circular utility icons (Rewards, Achievements, Settings, Notifications)
                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn(tween(enterMs)) + slideInVertically(tween(enterMs, easing = MenuMotion.EaseCinematic)) { -24 },
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    MainMenuUtilityBar(
                        rewardsLabel = strings.rewardsLabel,
                        achievementsLabel = strings.achievementsLabel,
                        settingsLabel = strings.settings,
                        notificationsLabel = strings.notificationsLabel,
                        hasUnreadNotifications = hasUnreadNotifications,
                        onOpenRewards = onOpenRewards,
                        onOpenAchievements = onOpenAchievements,
                        onOpenSettings = onOpenSettings,
                        onOpenNotifications = onOpenNotifications
                    )
                }

                // Left 5-button navigation stack (+ subtle continue link when checkpoint exists)
                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn(tween(enterMs, delayMillis = if (reducedMotion) 0 else 60)) +
                        slideInHorizontally(tween(enterMs, delayMillis = if (reducedMotion) 0 else 60, easing = MenuMotion.EaseCinematic)) { -40 },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(bottom = 26.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        MainMenuActionStack(
                            startGameLabel = strings.startGameBtn,
                            storyLabel = strings.storyMissionsBtn,
                            settingsLabel = strings.settings,
                            controlsLabel = strings.controlsBtn,
                            storeLabel = strings.storeBtn,
                            isArabic = isArabic,
                            glowPulse = pulse.glowPulse,
                            energySweep = pulse.energySweep,
                            onStartGame = onStartGame,
                            onStory = onOpenStory,
                            onSettings = onOpenSettings,
                            onControls = onOpenControls,
                            onStore = onOpenStore
                        )
                        if (hasSavedCheckpoint) {
                            Spacer(Modifier.height(4.dp))
                            CompositionLocalProvider(
                                LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
                            ) {
                                TapToContinueHint(
                                    label = strings.continueGame,
                                    pulseAlpha = pulse.hintPulse,
                                    onClick = onContinue
                                )
                            }
                        }
                    }
                }

                // Right-side royal crystal title + Arabic quote
                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn(tween(enterMs, delayMillis = if (reducedMotion) 0 else 100)) +
                        slideInHorizontally(tween(enterMs, delayMillis = if (reducedMotion) 0 else 100, easing = MenuMotion.EaseCinematic)) { 40 },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(bottom = 34.dp, end = 4.dp)
                ) {
                    GameTitleIdentity(
                        title = strings.title,
                        subtitleEn = "LORD OF SHADOW",
                        quote = strings.quoteText,
                        isArabic = isArabic,
                        gemPulse = pulse.glowPulse
                    )
                }

                // Bottom-left compact utility row (Privacy, Terms, single Language selector)
                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn(tween(enterMs, delayMillis = if (reducedMotion) 0 else 160)),
                    modifier = Modifier.align(Alignment.BottomStart)
                ) {
                    CompositionLocalProvider(
                        LocalLayoutDirection provides if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
                    ) {
                        MainMenuBottomUtilityRow(
                            privacyLabel = strings.privacyPolicyLabel,
                            termsLabel = strings.termsLabel,
                            languageLabel = strings.languageLabel.substringBefore(" "),
                            onOpenPrivacy = onOpenPrivacy,
                            onOpenTerms = onOpenTerms,
                            onOpenLanguage = onOpenLanguage
                        )
                    }
                }

                // Bottom-right official social media icons + DEVELOPED BY ALSTATH DEVE + subtle version
                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn(tween(enterMs, delayMillis = if (reducedMotion) 0 else 160)),
                    modifier = Modifier.align(Alignment.BottomEnd)
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SocialMediaBar(onOpenPlatform = onOpenSocial)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Version ${DeveloperConfig.APP_VERSION}",
                                color = GameColors.TextWhite.copy(alpha = 0.65f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                            DeveloperCreditBadge(glowPulse = pulse.glowPulse)
                        }
                    }
                }
            }
        }
    }
}

package com.lordofshadow.feature.gameplay.ui.mainmenu

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lordofshadow.feature.gameplay.R
import com.lordofshadow.feature.gameplay.config.SocialPlatform
import com.lordofshadow.feature.gameplay.ui.components.FantasyButton
import com.lordofshadow.feature.gameplay.ui.components.FantasyButtonStyle
import com.lordofshadow.feature.gameplay.ui.components.SocialBrandButton
import com.lordofshadow.feature.gameplay.ui.components.UtilityIconButton
import com.lordofshadow.feature.gameplay.ui.theme.GameColors
import com.lordofshadow.feature.gameplay.ui.theme.GameDimensions

/** Top-right four circular fantasy utility buttons: Rewards, Achievements, Settings, Notifications. */
@Composable
fun MainMenuUtilityBar(
    rewardsLabel: String,
    achievementsLabel: String,
    settingsLabel: String,
    notificationsLabel: String,
    hasUnreadNotifications: Boolean,
    onOpenRewards: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        UtilityIconButton(
            iconRes = R.drawable.ic_gift,
            contentDescription = rewardsLabel,
            onClick = onOpenRewards,
            testTag = "rewards_button"
        )
        UtilityIconButton(
            iconRes = R.drawable.ic_trophy,
            contentDescription = achievementsLabel,
            onClick = onOpenAchievements,
            testTag = "achievements_button"
        )
        UtilityIconButton(
            iconRes = R.drawable.ic_settings,
            contentDescription = settingsLabel,
            onClick = onOpenSettings,
            testTag = "top_settings_button"
        )
        UtilityIconButton(
            iconRes = R.drawable.ic_bell,
            contentDescription = notificationsLabel,
            showBadge = hasUnreadNotifications,
            onClick = onOpenNotifications,
            testTag = "notifications_button"
        )
    }
}

/** Left navigation stack with the 5 premium dark fantasy buttons. */
@Composable
fun MainMenuActionStack(
    startGameLabel: String,
    storyLabel: String,
    settingsLabel: String,
    controlsLabel: String,
    storeLabel: String,
    isArabic: Boolean,
    glowPulse: Float,
    energySweep: Float,
    onStartGame: () -> Unit,
    onStory: () -> Unit,
    onSettings: () -> Unit,
    onControls: () -> Unit,
    onStore: () -> Unit,
    modifier: Modifier = Modifier
) {
    val textDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    CompositionLocalProvider(LocalLayoutDirection provides textDir) {
        Column(
            modifier = modifier.width(GameDimensions.MenuButtonWidth),
            verticalArrangement = Arrangement.spacedBy(GameDimensions.MenuButtonSpacing),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            FantasyButton(
                text = startGameLabel,
                iconRes = R.drawable.ic_new_game,
                style = FantasyButtonStyle.PRIMARY_HERO,
                glowPulse = glowPulse,
                energySweep = energySweep,
                onClick = onStartGame,
                modifier = Modifier.width(GameDimensions.MenuButtonWidth),
                testTag = "new_game_button"
            )
            FantasyButton(
                text = storyLabel,
                iconRes = R.drawable.ic_campaign,
                style = FantasyButtonStyle.SECONDARY_OBSIDIAN,
                onClick = onStory,
                modifier = Modifier.width(GameDimensions.MenuButtonWidth),
                testTag = "campaign_button"
            )
            FantasyButton(
                text = settingsLabel,
                iconRes = R.drawable.ic_settings,
                style = FantasyButtonStyle.SECONDARY_OBSIDIAN,
                onClick = onSettings,
                modifier = Modifier.width(GameDimensions.MenuButtonWidth),
                testTag = "settings_button"
            )
            FantasyButton(
                text = controlsLabel,
                iconRes = R.drawable.ic_controls,
                style = FantasyButtonStyle.SECONDARY_OBSIDIAN,
                onClick = onControls,
                modifier = Modifier.width(GameDimensions.MenuButtonWidth),
                testTag = "controls_button"
            )
            FantasyButton(
                text = storeLabel,
                iconRes = R.drawable.ic_store,
                style = FantasyButtonStyle.SECONDARY_OBSIDIAN,
                onClick = onStore,
                modifier = Modifier.width(GameDimensions.MenuButtonWidth),
                testTag = "store_button"
            )
        }
    }
}

/** Bottom-left compact utility links: Privacy Policy, Terms of Service, and the single Language button. */
@Composable
fun MainMenuBottomUtilityRow(
    privacyLabel: String,
    termsLabel: String,
    languageLabel: String,
    onOpenPrivacy: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenLanguage: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BottomMiniAction(
            iconRes = R.drawable.ic_privacy,
            label = privacyLabel,
            testTag = "privacy_button",
            onClick = onOpenPrivacy
        )
        BottomMiniAction(
            iconRes = R.drawable.ic_terms,
            label = termsLabel,
            testTag = "terms_button",
            onClick = onOpenTerms
        )
        BottomMiniAction(
            iconRes = R.drawable.ic_language,
            label = languageLabel,
            testTag = "language_button",
            onClick = onOpenLanguage
        )
    }
}

@Composable
private fun BottomMiniAction(
    iconRes: Int,
    label: String,
    testTag: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = Modifier
            .heightIn(min = 48.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 2.dp)
            .testTag(testTag)
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = label,
            tint = GameColors.BrightGold,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            color = GameColors.TextWhite.copy(alpha = 0.88f),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

/** Bottom-right official social media icons (no usernames, IDs, or phone numbers). */
@Composable
fun SocialMediaBar(
    onOpenPlatform: (SocialPlatform) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SocialBrandButton(
            iconRes = R.drawable.ic_social_instagram,
            contentDescription = SocialPlatform.INSTAGRAM.label,
            brandBrush = Brush.linearGradient(
                listOf(GameColors.BrandInstagramStart, GameColors.BrandInstagramMid, GameColors.BrandInstagramEnd)
            ),
            testTag = "social_instagram",
            onClick = { onOpenPlatform(SocialPlatform.INSTAGRAM) }
        )
        SocialBrandButton(
            iconRes = R.drawable.ic_social_youtube,
            contentDescription = SocialPlatform.YOUTUBE.label,
            brandBrush = SolidColor(GameColors.BrandYouTube),
            testTag = "social_youtube",
            onClick = { onOpenPlatform(SocialPlatform.YOUTUBE) }
        )
        SocialBrandButton(
            iconRes = R.drawable.ic_social_telegram,
            contentDescription = SocialPlatform.TELEGRAM.label,
            brandBrush = SolidColor(GameColors.BrandTelegram),
            testTag = "social_telegram",
            onClick = { onOpenPlatform(SocialPlatform.TELEGRAM) }
        )
        SocialBrandButton(
            iconRes = R.drawable.ic_social_whatsapp,
            contentDescription = SocialPlatform.WHATSAPP.label,
            brandBrush = SolidColor(GameColors.BrandWhatsApp),
            testTag = "social_whatsapp",
            onClick = { onOpenPlatform(SocialPlatform.WHATSAPP) }
        )
    }
}

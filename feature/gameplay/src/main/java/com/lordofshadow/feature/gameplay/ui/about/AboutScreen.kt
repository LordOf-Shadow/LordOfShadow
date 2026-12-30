package com.lordofshadow.feature.gameplay.ui.about

import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lordofshadow.core.common.GameLanguage
import com.lordofshadow.feature.gameplay.R
import com.lordofshadow.feature.gameplay.UiStrings
import com.lordofshadow.feature.gameplay.config.DeveloperConfig
import com.lordofshadow.feature.gameplay.config.SocialPlatform
import com.lordofshadow.feature.gameplay.ui.components.AnimatedBackground
import com.lordofshadow.feature.gameplay.ui.components.GoldDivider
import com.lordofshadow.feature.gameplay.ui.components.SocialBrandButton
import com.lordofshadow.feature.gameplay.ui.mainmenu.MainMenuUtilityBar
import com.lordofshadow.feature.gameplay.ui.mainmenu.MenuMotion
import com.lordofshadow.feature.gameplay.ui.mainmenu.rememberMenuPulseState
import com.lordofshadow.feature.gameplay.ui.settings.settingsCopy
import com.lordofshadow.feature.gameplay.ui.theme.GameColors
import com.lordofshadow.feature.gameplay.ui.theme.GameDimensions

/**
 * Standalone full-screen dark fantasy About screen (`حول اللعبة`) matching the widescreen
 * castle/hero visual identity of Lord of Shadow.
 */
@Composable
fun AboutScreen(
    strings: UiStrings,
    language: GameLanguage,
    hasUnreadNotifications: Boolean,
    effectsEnabled: Boolean,
    reducedMotion: Boolean,
    backgroundContent: @Composable (Modifier) -> Unit,
    logoContent: (@Composable (Modifier) -> Unit)? = null,
    onOpenSocial: (SocialPlatform) -> Unit,
    onOpenRewards: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenNotifications: () -> Unit,
    onBackToSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isArabic = language == GameLanguage.AR
    val copy = remember(language) { settingsCopy(language) }
    val appVersion = remember(context) { readAppVersionName(context) }
    val pulse = rememberMenuPulseState(reducedMotion = reducedMotion)
    var revealed by remember { mutableStateOf(reducedMotion) }

    LaunchedEffect(Unit) { revealed = true }
    BackHandler(enabled = true) { onBackToSettings() }

    val enterMs = if (reducedMotion) 0 else 380
    val contentDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    // Fixed LTR outer frame preserves the exact reference composition:
    // LEFT: hero in front of gothic castle & moon + bottom-left Back to Settings button
    // TOP-CENTER: ornate hexagonal header plaque ("حول اللعبة")
    // TOP-RIGHT: 4 circular gold utility buttons
    // RIGHT: Winged crystal logo, welcome & description, Developer + Version cards, Connect With Us + 4 social buttons, copyright footer
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(GameColors.DeepBlack)
                .testTag("about_screen")
        ) {
            AnimatedBackground(
                backgroundContent = backgroundContent,
                effectsEnabled = effectsEnabled,
                reducedMotion = reducedMotion
            )

            // Right-side atmospheric dark veil for crisp readability while keeping the hero & castle luminous
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color.Transparent,
                            0.38f to GameColors.DeepBlack.copy(alpha = 0.24f),
                            0.58f to GameColors.DeepBlack.copy(alpha = 0.68f),
                            1.0f to GameColors.DeepBlack.copy(alpha = 0.86f)
                        )
                    )
            )
            // Subtle top & bottom vignette framing header plaque and footer copyright
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to GameColors.DeepBlack.copy(alpha = 0.56f),
                            0.20f to Color.Transparent,
                            0.82f to Color.Transparent,
                            1.0f to GameColors.DeepBlack.copy(alpha = 0.68f)
                        )
                    )
            )

            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(
                        horizontal = GameDimensions.ScreenHorizontalPadding,
                        vertical = 10.dp
                    )
            ) {
                val isWideLandscape = maxWidth >= 600.dp

                // Top-center ornate pointed header plaque
                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn(tween(enterMs)) + slideInVertically(tween(enterMs, easing = MenuMotion.EaseCinematic)) { -20 },
                    modifier = Modifier.align(Alignment.TopCenter)
                ) {
                    AboutHeaderPlaque(
                        title = copy.tabAbout,
                        gemPulse = pulse.glowPulse,
                        isArabic = isArabic
                    )
                }

                // Top-right 4 circular utility icons (same bar as Main Menu)
                if (isWideLandscape) {
                    AnimatedVisibility(
                        visible = revealed,
                        enter = fadeIn(tween(enterMs)) + slideInVertically(tween(enterMs, easing = MenuMotion.EaseCinematic)) { -20 },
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
                }

                // Right-side main About column (full-width centered if narrow)
                val panelAlignment = if (isWideLandscape) Alignment.CenterEnd else Alignment.Center
                val panelWidthFraction = if (isWideLandscape) 0.54f else 0.96f

                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn(tween(enterMs, delayMillis = if (reducedMotion) 0 else 70)) +
                        slideInHorizontally(tween(enterMs, delayMillis = if (reducedMotion) 0 else 70, easing = MenuMotion.EaseCinematic)) { 36 },
                    modifier = Modifier
                        .align(panelAlignment)
                        .fillMaxWidth(panelWidthFraction)
                        .fillMaxHeight()
                        .padding(
                            top = if (isWideLandscape) 52.dp else 62.dp,
                            bottom = if (isWideLandscape) 4.dp else 64.dp,
                            end = if (isWideLandscape) 4.dp else 0.dp
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.widthIn(max = 460.dp)
                        ) {
                            if (logoContent != null) {
                                logoContent(Modifier.width(196.dp).height(132.dp))
                            } else {
                                AboutWingedLogo(gemPulse = pulse.glowPulse)
                            }

                            GoldDivider(
                                withVioletGem = true,
                                gemPulse = pulse.glowPulse,
                                height = 14.dp,
                                modifier = Modifier.fillMaxWidth(0.92f)
                            )

                            CompositionLocalProvider(LocalLayoutDirection provides contentDir) {
                                Text(
                                    text = copy.aboutWelcome,
                                    textAlign = TextAlign.Center,
                                    color = GameColors.BrightGold,
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold,
                                        shadow = Shadow(
                                            color = GameColors.ShadowViolet.copy(alpha = 0.72f),
                                            offset = Offset(0f, 2f),
                                            blurRadius = 12f
                                        )
                                    )
                                )
                            }

                            CompositionLocalProvider(LocalLayoutDirection provides contentDir) {
                                Text(
                                    text = copy.aboutDescription,
                                    textAlign = TextAlign.Center,
                                    color = GameColors.TextWhite.copy(alpha = 0.94f),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontSize = 12.5.sp,
                                        lineHeight = 19.sp,
                                        fontWeight = FontWeight.Medium,
                                        shadow = Shadow(
                                            color = GameColors.DeepBlack.copy(alpha = 0.92f),
                                            offset = Offset(0f, 2f),
                                            blurRadius = 8f
                                        )
                                    ),
                                    modifier = Modifier.padding(horizontal = 6.dp)
                                )
                            }

                            Spacer(Modifier.height(2.dp))

                            // Developer & Version side-by-side gold-bordered obsidian cards
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AboutInfoCard(
                                    iconRes = R.drawable.ic_character,
                                    label = copy.aboutDeveloperShortLabel,
                                    value = DeveloperConfig.STUDIO_NAME,
                                    isArabic = isArabic,
                                    modifier = Modifier.weight(1f),
                                    testTag = "about_developer_card"
                                )
                                AboutInfoCard(
                                    iconRes = R.drawable.ic_set_gamepad,
                                    label = copy.versionLabel,
                                    value = "Version $appVersion",
                                    isArabic = isArabic,
                                    modifier = Modifier.weight(1f),
                                    testTag = "about_version_card"
                                )
                            }

                            Spacer(Modifier.height(2.dp))

                            // Connect With Us banner + 4 uniform circular social buttons
                            AboutSectionBanner(
                                label = copy.connectWithUsLabel,
                                isArabic = isArabic
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 2.dp)
                            ) {
                                AboutSocialCircle(
                                    iconRes = R.drawable.ic_social_instagram,
                                    contentDescription = SocialPlatform.INSTAGRAM.label,
                                    brandBrush = Brush.linearGradient(
                                        listOf(
                                            GameColors.BrandInstagramStart,
                                            GameColors.BrandInstagramMid,
                                            GameColors.BrandInstagramEnd
                                        )
                                    ),
                                    testTag = "about_social_instagram",
                                    onClick = { onOpenSocial(SocialPlatform.INSTAGRAM) }
                                )
                                AboutSocialCircle(
                                    iconRes = R.drawable.ic_social_youtube,
                                    contentDescription = SocialPlatform.YOUTUBE.label,
                                    brandBrush = SolidColor(GameColors.BrandYouTube),
                                    testTag = "about_social_youtube",
                                    onClick = { onOpenSocial(SocialPlatform.YOUTUBE) }
                                )
                                AboutSocialCircle(
                                    iconRes = R.drawable.ic_social_telegram,
                                    contentDescription = SocialPlatform.TELEGRAM.label,
                                    brandBrush = SolidColor(GameColors.BrandTelegram),
                                    testTag = "about_social_telegram",
                                    onClick = { onOpenSocial(SocialPlatform.TELEGRAM) }
                                )
                                AboutSocialCircle(
                                    iconRes = R.drawable.ic_social_whatsapp,
                                    contentDescription = SocialPlatform.WHATSAPP.label,
                                    brandBrush = SolidColor(GameColors.BrandWhatsApp),
                                    testTag = "about_social_whatsapp",
                                    onClick = { onOpenSocial(SocialPlatform.WHATSAPP) }
                                )
                            }
                        }

                        // Subtle copyright footer with flanking gold lines
                        AboutCopyrightFooter(
                            text = copy.copyrightShortText,
                            isArabic = isArabic,
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 460.dp)
                                .padding(top = 4.dp)
                        )
                    }
                }

                // Bottom-left ornate Back to Settings pill button
                AnimatedVisibility(
                    visible = revealed,
                    enter = fadeIn(tween(enterMs, delayMillis = if (reducedMotion) 0 else 120)),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(bottom = 6.dp, start = 4.dp)
                ) {
                    AboutBackButton(
                        label = copy.backToSettingsLabel,
                        isArabic = isArabic,
                        glowPulse = pulse.glowPulse,
                        onClick = onBackToSettings
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutHeaderPlaque(
    title: String,
    gemPulse: Float,
    isArabic: Boolean
) {
    val textDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    Box(
        modifier = Modifier
            .height(44.dp)
            .widthIn(min = 240.dp, max = 320.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val tip = h * 0.42f
            val path = Path().apply {
                moveTo(tip, 2f)
                lineTo(w - tip, 2f)
                lineTo(w - 2f, h / 2f)
                lineTo(w - tip, h - 2f)
                lineTo(tip, h - 2f)
                lineTo(2f, h / 2f)
                close()
            }
            drawPath(
                path = path,
                brush = Brush.verticalGradient(
                    listOf(
                        GameColors.DarkPurple.copy(alpha = 0.94f),
                        GameColors.DeepBlack.copy(alpha = 0.96f)
                    )
                )
            )
            // Outer violet glow stroke
            drawPath(
                path = path,
                color = GameColors.MagicalPurple.copy(alpha = 0.48f + gemPulse * 0.24f),
                style = Stroke(width = 4.5f)
            )
            // Crisp antique-gold inner rim
            drawPath(
                path = path,
                brush = Brush.horizontalGradient(
                    listOf(GameColors.RoyalGold, GameColors.BrightGold, GameColors.RoyalGold)
                ),
                style = Stroke(width = 1.6f)
            )

            // Left & right faceted amethyst diamonds
            val gemR = h * 0.16f
            val gemOffsets = listOf(tip + gemR * 1.15f, w - tip - gemR * 1.15f)
            gemOffsets.forEach { gx ->
                val gy = h / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(GameColors.PauseGemBright.copy(alpha = 0.55f), Color.Transparent),
                        center = Offset(gx, gy),
                        radius = gemR * 2.4f
                    ),
                    radius = gemR * 2.4f,
                    center = Offset(gx, gy)
                )
                val diamond = Path().apply {
                    moveTo(gx, gy - gemR)
                    lineTo(gx + gemR, gy)
                    lineTo(gx, gy + gemR)
                    lineTo(gx - gemR, gy)
                    close()
                }
                drawPath(
                    path = diamond,
                    brush = Brush.linearGradient(
                        listOf(GameColors.PauseGemCore, GameColors.PauseGemBright, GameColors.PauseGemDeep)
                    )
                )
                drawPath(
                    path = diamond,
                    color = GameColors.BrightGold.copy(alpha = 0.65f),
                    style = Stroke(width = 1f)
                )
            }
        }
        CompositionLocalProvider(LocalLayoutDirection provides textDir) {
            Text(
                text = title,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    brush = Brush.verticalGradient(
                        listOf(GameColors.BrightGold, GameColors.RoyalGold)
                    ),
                    shadow = Shadow(
                        color = GameColors.DeepBlack,
                        offset = Offset(0f, 2f),
                        blurRadius = 6f
                    )
                ),
                modifier = Modifier.padding(horizontal = 42.dp)
            )
        }
    }
}

@Composable
private fun AboutWingedLogo(gemPulse: Float) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .width(188.dp)
                .height(34.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val cx = w / 2f
                val cy = h * 0.56f
                val leftWing = Path().apply {
                    moveTo(cx - 18f, cy)
                    quadraticTo(cx - 56f, cy - 2f, 10f, h * 0.14f)
                    lineTo(26f, h * 0.72f)
                    quadraticTo(cx - 46f, cy + 12f, cx - 18f, cy + 6f)
                    close()
                }
                val rightWing = Path().apply {
                    moveTo(cx + 18f, cy)
                    quadraticTo(cx + 56f, cy - 2f, w - 10f, h * 0.14f)
                    lineTo(w - 26f, h * 0.72f)
                    quadraticTo(cx + 46f, cy + 12f, cx + 18f, cy + 6f)
                    close()
                }
                val wingBrush = Brush.verticalGradient(listOf(GameColors.BrightGold, GameColors.RoyalGold, GameColors.GoldDeep))
                drawPath(leftWing, brush = wingBrush)
                drawPath(rightWing, brush = wingBrush)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(GameColors.MagicalPurple.copy(alpha = 0.45f + gemPulse * 0.25f), Color.Transparent),
                        center = Offset(cx, cy - 2f),
                        radius = 30f
                    ),
                    radius = 30f,
                    center = Offset(cx, cy - 2f)
                )
            }
            Icon(
                painter = painterResource(id = R.drawable.ic_crystal_emblem),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(30.dp)
            )
        }
        Text(
            text = "LORD OF",
            maxLines = 1,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 20.sp,
                lineHeight = 20.sp,
                letterSpacing = 2.6.sp,
                fontWeight = FontWeight.ExtraBold,
                brush = Brush.verticalGradient(listOf(GameColors.BrightGold, GameColors.RoyalGold, GameColors.GoldDeep)),
                shadow = Shadow(GameColors.DeepBlack, Offset(0f, 3f), 10f)
            )
        )
        Text(
            text = "SHADOW",
            maxLines = 1,
            style = MaterialTheme.typography.headlineLarge.copy(
                fontSize = 32.sp,
                lineHeight = 32.sp,
                letterSpacing = 2.4.sp,
                fontWeight = FontWeight.ExtraBold,
                brush = Brush.verticalGradient(listOf(GameColors.BrightGold, GameColors.RoyalGold, GameColors.GoldDeep)),
                shadow = Shadow(GameColors.ShadowViolet.copy(alpha = 0.75f), Offset(0f, 3f), 14f)
            )
        )
    }
}

@Composable
private fun AboutInfoCard(
    @DrawableRes iconRes: Int,
    label: String,
    value: String,
    isArabic: Boolean,
    modifier: Modifier = Modifier,
    testTag: String = ""
) {
    val textDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    Surface(
        color = GameColors.DarkPurple.copy(alpha = 0.80f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.2.dp, GameColors.RoyalGold.copy(alpha = 0.82f)),
        modifier = modifier
            .height(54.dp)
            .then(if (testTag.isNotEmpty()) Modifier.testTag(testTag) else Modifier)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides textDir) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = label,
                    tint = GameColors.BrightGold,
                    modifier = Modifier.size(24.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = label,
                        color = GameColors.TextWhite.copy(alpha = 0.90f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = value,
                        color = GameColors.BrightGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun AboutSectionBanner(
    label: String,
    isArabic: Boolean
) {
    val textDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    Box(
        modifier = Modifier
            .height(26.dp)
            .fillMaxWidth(0.92f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val midY = h / 2f
            val plaqueHalf = (w * 0.25f).coerceIn(66f, 110f)
            // Side fading gold hairlines
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, GameColors.RoyalGold.copy(alpha = 0.72f)),
                    startX = 0f,
                    endX = (w / 2f - plaqueHalf).coerceAtLeast(1f)
                ),
                start = Offset(0f, midY),
                end = Offset(w / 2f - plaqueHalf, midY),
                strokeWidth = 1.6f
            )
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(GameColors.RoyalGold.copy(alpha = 0.72f), Color.Transparent),
                    startX = (w / 2f + plaqueHalf).coerceAtMost(w - 1f),
                    endX = w
                ),
                start = Offset(w / 2f + plaqueHalf, midY),
                end = Offset(w, midY),
                strokeWidth = 1.6f
            )
            val tip = h * 0.42f
            val x1 = w / 2f - plaqueHalf
            val x2 = w / 2f + plaqueHalf
            val banner = Path().apply {
                moveTo(x1 + tip, 1f)
                lineTo(x2 - tip, 1f)
                lineTo(x2, midY)
                lineTo(x2 - tip, h - 1f)
                lineTo(x1 + tip, h - 1f)
                lineTo(x1, midY)
                close()
            }
            drawPath(banner, color = GameColors.DarkPurple.copy(alpha = 0.90f))
            drawPath(banner, color = GameColors.MagicalPurple.copy(alpha = 0.45f), style = Stroke(2.2f))
            drawPath(banner, color = GameColors.RoyalGold.copy(alpha = 0.85f), style = Stroke(1.1f))
        }
        CompositionLocalProvider(LocalLayoutDirection provides textDir) {
            Text(
                text = label,
                color = GameColors.TextWhite,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AboutSocialCircle(
    @DrawableRes iconRes: Int,
    contentDescription: String,
    brandBrush: Brush,
    testTag: String,
    onClick: () -> Unit
) {
    SocialBrandButton(
        iconRes = iconRes,
        contentDescription = contentDescription,
        brandBrush = brandBrush,
        onClick = onClick,
        testTag = testTag
    )
}

@Composable
private fun AboutCopyrightFooter(
    text: String,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val textDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Transparent, GameColors.RoyalGold.copy(alpha = 0.72f))
                    )
                )
        )
        CompositionLocalProvider(LocalLayoutDirection provides textDir) {
            Text(
                text = text,
                color = GameColors.BrightGold.copy(alpha = 0.92f),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(GameColors.RoyalGold.copy(alpha = 0.72f), Color.Transparent)
                    )
                )
        )
    }
}

@Composable
private fun AboutBackButton(
    label: String,
    isArabic: Boolean,
    glowPulse: Float,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale = if (pressed) 0.95f else 1f
    val textDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    Surface(
        shape = RoundedCornerShape(50),
        color = GameColors.DeepBlack.copy(alpha = 0.90f),
        border = BorderStroke(
            width = 1.6.dp,
            brush = Brush.horizontalGradient(
                listOf(
                    GameColors.MagicalPurple.copy(alpha = 0.78f + glowPulse * 0.22f),
                    GameColors.BrightGold,
                    GameColors.RoyalGold.copy(alpha = 0.85f)
                )
            )
        ),
        modifier = Modifier
            .height(48.dp)
            .widthIn(min = 190.dp)
            .scale(scale)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("about_back_to_settings_button")
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            GameColors.ShadowViolet.copy(alpha = if (pressed) 0.45f else 0.22f),
                            GameColors.DarkPurple.copy(alpha = 0.65f),
                            GameColors.DeepBlack.copy(alpha = 0.72f)
                        )
                    )
                )
                .padding(horizontal = 18.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_chevron),
                    contentDescription = label,
                    tint = GameColors.BrightGold,
                    modifier = Modifier
                        .size(20.dp)
                        .graphicsLayer { rotationZ = 180f }
                )
                CompositionLocalProvider(LocalLayoutDirection provides textDir) {
                    Text(
                        text = label,
                        color = GameColors.BrightGold,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

private fun readAppVersionName(context: android.content.Context): String {
    return runCatching {
        val pm = context.packageManager
        val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
        } else {
            @Suppress("DEPRECATION")
            pm.getPackageInfo(context.packageName, 0)
        }
        pkgInfo.versionName?.takeIf { it.isNotBlank() } ?: DeveloperConfig.APP_VERSION
    }.getOrDefault(DeveloperConfig.APP_VERSION)
}

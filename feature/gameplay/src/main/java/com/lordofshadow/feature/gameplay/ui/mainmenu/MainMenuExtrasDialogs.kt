package com.lordofshadow.feature.gameplay.ui.mainmenu

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lordofshadow.feature.gameplay.R
import com.lordofshadow.feature.gameplay.UiStrings
import com.lordofshadow.feature.gameplay.config.DeveloperConfig
import com.lordofshadow.feature.gameplay.config.SocialPlatform
import com.lordofshadow.feature.gameplay.ui.theme.GameColors
import com.lordofshadow.game.gameplay.CheckpointData

@Composable
fun RewardsDialog(
    strings: UiStrings,
    isArabic: Boolean,
    alreadyClaimedToday: Boolean,
    reducedMotion: Boolean,
    onClaim: () -> Unit,
    onDismiss: () -> Unit
) {
    GothicDialogFrame(
        title = strings.rewardsLabel,
        closeContentDescription = strings.cancel,
        reducedMotion = reducedMotion,
        onDismiss = onDismiss,
        maxWidthDp = 460
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_gift),
                contentDescription = null,
                tint = GameColors.BrightGold,
                modifier = Modifier.size(44.dp)
            )
            Text(
                text = if (isArabic) "هبة الكسوف اليومية" else "Daily Eclipse Tribute",
                style = MaterialTheme.typography.titleLarge,
                color = GameColors.BrightGold
            )
            Text(
                text = if (isArabic) "+60 ذهباً • +10 شظايا ظل • +1 جرعة شفاء" else "+60 Gold • +10 Shadow Shards • +1 Healing Potion",
                style = MaterialTheme.typography.bodyMedium,
                color = GameColors.TextWhite,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onClaim,
                enabled = !alreadyClaimedToday,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GameColors.RoyalGold,
                    contentColor = GameColors.DeepBlack,
                    disabledContainerColor = GameColors.SurfaceRaised,
                    disabledContentColor = GameColors.Muted
                ),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("claim_reward_button")
            ) {
                Text(
                    text = if (alreadyClaimedToday) {
                        if (isArabic) "تم استلام مكافأة اليوم" else "Already Claimed Today"
                    } else {
                        if (isArabic) "استلام المكافأة" else "Claim Reward"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private data class AchievementItem(
    val titleAr: String,
    val titleEn: String,
    val detailAr: String,
    val detailEn: String,
    val unlocked: Boolean
)

@Composable
fun AchievementsDialog(
    strings: UiStrings,
    isArabic: Boolean,
    checkpoint: CheckpointData,
    reducedMotion: Boolean,
    onDismiss: () -> Unit
) {
    val itemsList = listOf(
        AchievementItem(
            "مفتاح السجن الأسود", "Key of the Black Prison",
            "اعثر على مفتاح الزنزانة وافتح البوابة", "Obtain the cell key and unlock the gate",
            checkpoint.hasKey || checkpoint.gateOpened
        ),
        AchievementItem(
            "سر الملك داريوس", "Darius's Secret",
            "اقرأ المرسوم الملكي المخفي", "Read the hidden royal decree",
            checkpoint.evidenceRead
        ),
        AchievementItem(
            "قاهر سجّان السلاسل", "Slayer of the Warden",
            "اهزم زعيم الفصل الأول", "Defeat the Chapter 1 boss",
            checkpoint.bossDefeated
        ),
        AchievementItem(
            "حارس الأختام الثلاثة", "Keeper of Three Seals",
            "فعّل جميع أختام القبو الصامت", "Activate all 3 seals in the Quiet Crypt",
            checkpoint.activatedSealIds.size >= 3
        ),
        AchievementItem(
            "وريث عباءة الظل", "Heir of the Shadow Cloak",
            "استعد عباءة الظل الأسطورية", "Claim the ancient Shadow Cloak",
            checkpoint.hasCloak
        )
    )
    GothicDialogFrame(
        title = strings.achievementsLabel,
        closeContentDescription = strings.cancel,
        reducedMotion = reducedMotion,
        onDismiss = onDismiss,
        maxWidthDp = 540,
        fillHeightFraction = 0.82f
    ) {
        val unlockedCount = itemsList.count { it.unlocked }
        Text(
            text = if (isArabic) "المكتمل: $unlockedCount / ${itemsList.size}" else "Unlocked: $unlockedCount / ${itemsList.size}",
            color = GameColors.BrightGold,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Spacer(Modifier.height(6.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(itemsList) { item ->
                Surface(
                    color = if (item.unlocked) GameColors.DarkPurple.copy(alpha = 0.92f) else GameColors.SurfaceDark,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp,
                        if (item.unlocked) GameColors.BrightGold.copy(alpha = 0.72f) else GameColors.Muted.copy(alpha = 0.25f)
                    )
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_trophy),
                            contentDescription = null,
                            tint = if (item.unlocked) GameColors.BrightGold else GameColors.Muted,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isArabic) item.titleAr else item.titleEn,
                                color = if (item.unlocked) GameColors.BrightGold else GameColors.TextWhite,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                            Text(
                                text = if (isArabic) item.detailAr else item.detailEn,
                                color = GameColors.Muted,
                                fontSize = 11.5.sp
                            )
                        }
                        Text(
                            text = if (item.unlocked) (if (isArabic) "مكتمل" else "DONE") else (if (isArabic) "مغلق" else "LOCKED"),
                            color = if (item.unlocked) GameColors.EmeraldSuccess else GameColors.Muted,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun NotificationsDialog(
    strings: UiStrings,
    isArabic: Boolean,
    reducedMotion: Boolean,
    onDismiss: () -> Unit
) {
    val notes = listOf(
        Pair(
            if (isArabic) "تحديث الواجهة الملكية ${DeveloperConfig.APP_VERSION}" else "Royal Menu Redesign ${DeveloperConfig.APP_VERSION}",
            if (isArabic) "قائمة رئيسية سينمائية متحركة، معرض شخصيات ثلاثي الأبعاد، وإعدادات من 6 أقسام." else "Animated gothic menu, live 3D Character Gallery, and 6-category Settings suite."
        ),
        Pair(
            if (isArabic) "الفصل الأول: السجن الأسود" else "Chapter 1: The Black Prison",
            if (isArabic) "اهرب من الزنزانة، واجه سجّان السلاسل، وادخل القبو الصامت لاستعادة عباءة الظل." else "Escape the cell, challenge the Warden of Chains, and enter the Quiet Crypt."
        )
    )
    GothicDialogFrame(
        title = strings.notificationsLabel,
        closeContentDescription = strings.cancel,
        reducedMotion = reducedMotion,
        onDismiss = onDismiss,
        maxWidthDp = 500
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            notes.forEach { (title, body) ->
                Surface(
                    color = GameColors.SurfaceDark,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, GameColors.MagicalPurple.copy(alpha = 0.42f))
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(title, color = GameColors.BrightGold, fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        Text(body, color = GameColors.Silver, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun StoreDialog(
    strings: UiStrings,
    isArabic: Boolean,
    checkpoint: CheckpointData,
    reducedMotion: Boolean,
    onBuyPotion: () -> Unit,
    onBuyShards: () -> Unit,
    onDismiss: () -> Unit
) {
    GothicDialogFrame(
        title = strings.storeBtn,
        closeContentDescription = strings.cancel,
        reducedMotion = reducedMotion,
        onDismiss = onDismiss,
        maxWidthDp = 520
    ) {
        Text(
            text = if (isArabic) {
                "الذهب: ${checkpoint.gold}  •  شظايا الظل: ${checkpoint.shadowShards}  •  الجرعات: ${checkpoint.potions}/5"
            } else {
                "Gold: ${checkpoint.gold}  •  Shadow Shards: ${checkpoint.shadowShards}  •  Potions: ${checkpoint.potions}/5"
            },
            color = GameColors.BrightGold,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            StoreItemRow(
                iconRes = R.drawable.ic_potion,
                title = if (isArabic) "جرعة شفاء قرمزية (+1)" else "Crimson Healing Potion (+1)",
                costText = if (isArabic) "50 ذهباً" else "50 Gold",
                enabled = checkpoint.gold >= 50 && checkpoint.potions < 5,
                actionLabel = if (isArabic) "شراء" else "Buy",
                onClick = onBuyPotion
            )
            StoreItemRow(
                iconRes = R.drawable.ic_crystal_emblem,
                title = if (isArabic) "حزمة شظايا الظل (+10)" else "Shadow Shards Pack (+10)",
                costText = if (isArabic) "80 ذهباً" else "80 Gold",
                enabled = checkpoint.gold >= 80,
                actionLabel = if (isArabic) "شراء" else "Buy",
                onClick = onBuyShards
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (isArabic) "متجر محلي يستخدم ذهب اللعب فقط — لا توجد مشتريات حقيقية." else "In-game currency only — no real-money transactions.",
            color = GameColors.Muted,
            fontSize = 11.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun StoreItemRow(
    iconRes: Int,
    title: String,
    costText: String,
    enabled: Boolean,
    actionLabel: String,
    onClick: () -> Unit
) {
    Surface(
        color = GameColors.SurfaceDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, GameColors.RoyalGold.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    painter = painterResource(id = iconRes),
                    contentDescription = null,
                    tint = if (iconRes == R.drawable.ic_crystal_emblem) androidx.compose.ui.graphics.Color.Unspecified else GameColors.BrightGold,
                    modifier = Modifier.size(26.dp)
                )
                Column {
                    Text(title, color = GameColors.TextWhite, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(costText, color = GameColors.RoyalGold, fontSize = 11.5.sp)
                }
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onClick,
                enabled = enabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GameColors.RoyalGold,
                    contentColor = GameColors.DeepBlack,
                    disabledContainerColor = GameColors.SurfaceRaised,
                    disabledContentColor = GameColors.Muted
                ),
                modifier = Modifier.height(48.dp)
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun LegalDocumentDialog(
    title: String,
    body: String,
    closeLabel: String,
    reducedMotion: Boolean,
    onDismiss: () -> Unit
) {
    GothicDialogFrame(
        title = title,
        closeContentDescription = closeLabel,
        reducedMotion = reducedMotion,
        onDismiss = onDismiss,
        maxWidthDp = 540,
        fillHeightFraction = 0.78f
    ) {
        LazyColumn {
            item {
                Text(
                    text = body,
                    color = GameColors.Silver,
                    style = MaterialTheme.typography.bodyMedium,
                    lineHeight = 22.sp
                )
            }
        }
    }
}

@Composable
fun SocialUnconfiguredDialog(
    platform: SocialPlatform,
    isArabic: Boolean,
    closeLabel: String,
    reducedMotion: Boolean,
    onDismiss: () -> Unit
) {
    GothicDialogFrame(
        title = platform.label,
        closeContentDescription = closeLabel,
        reducedMotion = reducedMotion,
        onDismiss = onDismiss,
        maxWidthDp = 420
    ) {
        Text(
            text = if (isArabic) {
                "لم يتم تعيين الرابط الرسمي لحساب ${platform.label} بعد. أضف الرابط في ملف SocialLinksConfig.kt لتفعيله."
            } else {
                "The official ${platform.label} link has not been configured yet. Add the verified HTTPS URL in SocialLinksConfig.kt to enable it."
            },
            color = GameColors.Silver,
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

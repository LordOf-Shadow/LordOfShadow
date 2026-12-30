package com.lordofshadow.feature.gameplay.ui.shop

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lordofshadow.core.common.GameLanguage
import com.lordofshadow.feature.gameplay.R
import com.lordofshadow.feature.gameplay.ui.components.GoldDivider
import com.lordofshadow.feature.gameplay.ui.components.UtilityIconButton
import com.lordofshadow.feature.gameplay.ui.theme.GameColors
import com.lordofshadow.game.gameplay.CheckpointData
import com.lordofshadow.game.gameplay.ItemRarity
import com.lordofshadow.game.gameplay.WeaponCategory
import com.lordofshadow.game.gameplay.WeaponCatalog
import com.lordofshadow.game.gameplay.WeaponDef
import com.lordofshadow.game.gameplay.WeaponVisualStyle
import kotlinx.coroutines.delay

private enum class ShopTab {
    SWORDS, GREATSWORDS, DAGGERS, SHADOW, LEGENDARY, SPECIAL, SUPPLIES;

    fun label(isAr: Boolean): String = when (this) {
        SWORDS -> if (isAr) "السيوف" else "Swords"
        GREATSWORDS -> if (isAr) "العظيمة" else "Greatswords"
        DAGGERS -> if (isAr) "الخناجر" else "Daggers"
        SHADOW -> if (isAr) "الظل" else "Shadow"
        LEGENDARY -> if (isAr) "الأسطورية" else "Legendary"
        SPECIAL -> if (isAr) "الخاصة" else "Special"
        SUPPLIES -> if (isAr) "المؤونة والحقيبة" else "Supplies & Items"
    }

    fun weaponCategory(): WeaponCategory? = when (this) {
        SWORDS -> WeaponCategory.SWORDS
        GREATSWORDS -> WeaponCategory.GREATSWORDS
        DAGGERS -> WeaponCategory.DAGGERS
        SHADOW -> WeaponCategory.SHADOW_WEAPONS
        LEGENDARY -> WeaponCategory.LEGENDARY_WEAPONS
        SPECIAL -> WeaponCategory.SPECIAL_WEAPONS
        SUPPLIES -> null
    }
}

/**
 * Redesigned AAA Dark-Fantasy Weapon Marketplace & Inventory dialog.
 * Supports 6 weapon categories (18 weapons), dual currency (Gold + Shadow Shards),
 * progression locks, Equip/Unequip, Upgrades (+1..+5), Supplies, and Quest Inventory Items.
 */
@Composable
fun WeaponShopDialog(
    isArabic: Boolean,
    checkpoint: CheckpointData,
    closeContentDescription: String,
    onPurchaseWeapon: (String) -> Unit,
    onEquipWeapon: (String) -> Unit,
    onUpgradeWeapon: (String) -> Unit,
    onBuyHealthPotion: () -> Unit,
    onBuyEnergyPotion: () -> Unit,
    onBuyShards: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = if (isArabic) GameLanguage.AR else GameLanguage.EN
    var activeTab by remember { mutableStateOf(ShopTab.SWORDS) }
    var selectedWeaponId by remember { mutableStateOf(checkpoint.equippedWeaponId) }
    var purchasePulse by remember { mutableStateOf(false) }

    LaunchedEffect(purchasePulse) {
        if (purchasePulse) {
            delay(500L)
            purchasePulse = false
        }
    }

    val filteredWeapons = remember(activeTab) {
        val cat = activeTab.weaponCategory()
        if (cat != null) WeaponCatalog.weapons.filter { it.category == cat } else emptyList()
    }
    LaunchedEffect(activeTab) {
        if (filteredWeapons.isNotEmpty() && filteredWeapons.none { it.id == selectedWeaponId }) {
            selectedWeaponId = filteredWeapons.first().id
        }
    }
    val selectedWeapon = WeaponCatalog.byId(selectedWeaponId)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDD05030A))
            .clickable(onClick = onDismiss)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = GameColors.Obsidian,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.5.dp, GameColors.RoyalGold.copy(alpha = 0.72f)),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.94f)
                .widthIn(max = 920.dp)
                .clickable(enabled = false) {}
                .testTag("weapon_shop_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xFF140D20), GameColors.Obsidian, Color(0xFF0A0711))
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                // ── Top Bar: Title + Dual Currency + Level + Close ──
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ws_shop),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(30.dp)
                        )
                        Column {
                            Text(
                                text = if (isArabic) "متجر الأسلحة الملكي" else "Royal Weapon Shop",
                                style = MaterialTheme.typography.titleLarge,
                                color = GameColors.BrightGold,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isArabic) "المستوى ${checkpoint.level} • الترسانة: ${checkpoint.purchasedWeaponIds.size}/${WeaponCatalog.weapons.size}"
                                else "Lv ${checkpoint.level} • Arsenal: ${checkpoint.purchasedWeaponIds.size}/${WeaponCatalog.weapons.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = GameColors.Muted
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CurrencyPill(R.drawable.ic_ws_gold, checkpoint.gold.toString(), GameColors.BrightGold)
                        CurrencyPill(R.drawable.ic_ws_shard, checkpoint.shadowShards.toString(), GameColors.VioletBright)
                        UtilityIconButton(
                            iconRes = R.drawable.ic_close,
                            contentDescription = closeContentDescription,
                            onClick = onDismiss,
                            tint = GameColors.Silver,
                            borderColor = GameColors.RoyalGold.copy(alpha = 0.50f),
                            testTag = "weapon_shop_close"
                        )
                    }
                }

                Spacer(Modifier.height(6.dp))
                GoldDivider(withVioletGem = true, height = 10.dp)
                Spacer(Modifier.height(8.dp))

                // ── Category Filter Chips (all >= 48.dp touch target) ──
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ShopTab.entries.forEach { tab ->
                        val selected = tab == activeTab
                        val bg by animateColorAsState(
                            if (selected) GameColors.RoyalGold.copy(alpha = 0.22f) else GameColors.SurfaceDark,
                            tween(180), label = "tab_bg"
                        )
                        val border = if (selected) GameColors.BrightGold else GameColors.Muted.copy(alpha = 0.28f)
                        Surface(
                            color = bg,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(if (selected) 1.4.dp else 0.9.dp, border),
                            modifier = Modifier
                                .height(48.dp)
                                .clickable { activeTab = tab }
                                .testTag("shop_tab_${tab.name.lowercase()}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    painter = painterResource(id = tabIconRes(tab)),
                                    contentDescription = null,
                                    tint = if (selected) GameColors.BrightGold else GameColors.Silver,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = tab.label(isArabic),
                                    color = if (selected) GameColors.BrightGold else GameColors.TextWhite,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 13.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                // ── Body Content ──
                if (activeTab == ShopTab.SUPPLIES) {
                    SuppliesAndInventoryPane(
                        isArabic = isArabic,
                        checkpoint = checkpoint,
                        onBuyHealthPotion = {
                            purchasePulse = true
                            onBuyHealthPotion()
                        },
                        onBuyEnergyPotion = {
                            purchasePulse = true
                            onBuyEnergyPotion()
                        },
                        onBuyShards = {
                            purchasePulse = true
                            onBuyShards()
                        },
                        modifier = Modifier.weight(1f)
                    )
                } else {
                    BoxWithConstraints(modifier = Modifier.weight(1f)) {
                        val isWide = maxWidth >= 600.dp
                        if (isWide) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                LazyColumn(
                                    modifier = Modifier.weight(0.46f).fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    items(filteredWeapons, key = { it.id }) { weapon ->
                                        WeaponRowCard(
                                            weapon = weapon,
                                            isArabic = isArabic,
                                            isSelected = weapon.id == selectedWeapon.id,
                                            checkpoint = checkpoint,
                                            onSelect = { selectedWeaponId = weapon.id }
                                        )
                                    }
                                }
                                WeaponPreviewPanel(
                                    weapon = selectedWeapon,
                                    lang = lang,
                                    isArabic = isArabic,
                                    checkpoint = checkpoint,
                                    purchasePulse = purchasePulse,
                                    onPurchase = {
                                        purchasePulse = true
                                        onPurchaseWeapon(selectedWeapon.id)
                                    },
                                    onEquip = { onEquipWeapon(selectedWeapon.id) },
                                    onUpgrade = {
                                        purchasePulse = true
                                        onUpgradeWeapon(selectedWeapon.id)
                                    },
                                    modifier = Modifier.weight(0.54f).fillMaxHeight()
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState()),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                WeaponPreviewPanel(
                                    weapon = selectedWeapon,
                                    lang = lang,
                                    isArabic = isArabic,
                                    checkpoint = checkpoint,
                                    purchasePulse = purchasePulse,
                                    onPurchase = {
                                        purchasePulse = true
                                        onPurchaseWeapon(selectedWeapon.id)
                                    },
                                    onEquip = { onEquipWeapon(selectedWeapon.id) },
                                    onUpgrade = {
                                        purchasePulse = true
                                        onUpgradeWeapon(selectedWeapon.id)
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                )
                                filteredWeapons.forEach { weapon ->
                                    WeaponRowCard(
                                        weapon = weapon,
                                        isArabic = isArabic,
                                        isSelected = weapon.id == selectedWeapon.id,
                                        checkpoint = checkpoint,
                                        onSelect = { selectedWeaponId = weapon.id }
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

@Composable
private fun WeaponRowCard(
    weapon: WeaponDef,
    isArabic: Boolean,
    isSelected: Boolean,
    checkpoint: CheckpointData,
    onSelect: () -> Unit
) {
    val lang = if (isArabic) GameLanguage.AR else GameLanguage.EN
    val owned = weapon.id in checkpoint.purchasedWeaponIds
    val equipped = weapon.id == checkpoint.equippedWeaponId
    val unlocked = WeaponCatalog.isUnlocked(weapon, checkpoint.level, checkpoint.defeatedBossIds, checkpoint.shadowCoreAbsorbed)
    val upgradeLvl = checkpoint.weaponUpgrades[weapon.id] ?: 0
    val rarityColor = rarityColor(weapon.rarity)

    Surface(
        color = if (isSelected) GameColors.SurfaceRaised else GameColors.SurfaceDark,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(
            width = if (isSelected) 1.5.dp else 0.9.dp,
            color = if (isSelected) rarityColor else rarityColor.copy(alpha = 0.28f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onSelect)
            .testTag("weapon_card_${weapon.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(weapon.glowHex).copy(alpha = 0.16f))
                    .border(1.dp, Color(weapon.glowHex).copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = weaponIconRes(weapon.visualStyle)),
                    contentDescription = weapon.name(lang),
                    tint = Color(weapon.bladeHex),
                    modifier = Modifier.size(34.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = weapon.name(lang) + if (upgradeLvl > 0) " +$upgradeLvl" else "",
                        style = MaterialTheme.typography.titleSmall,
                        color = GameColors.TextWhite,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
                Text(
                    text = "${if (isArabic) weapon.rarity.labelAr else weapon.rarity.labelEn} • DMG ${WeaponCatalog.statsFor(weapon, upgradeLvl).damage.toInt()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = rarityColor
                )
            }
            // Status badge
            when {
                equipped -> StatusIconBadge(R.drawable.ic_ws_equipped, if (isArabic) "مُجهّز" else "EQP", GameColors.BrightGold)
                owned -> StatusIconBadge(R.drawable.ic_ws_purchased, if (isArabic) "مملوك" else "OWN", GameColors.EmeraldSuccess)
                !unlocked -> StatusIconBadge(R.drawable.ic_ws_locked, "Lv${weapon.requiredLevel}", GameColors.Muted)
                else -> Column(horizontalAlignment = Alignment.End) {
                    Text("${weapon.goldCost}G", fontSize = 11.sp, color = GameColors.BrightGold, fontWeight = FontWeight.Bold)
                    if (weapon.shardCost > 0) {
                        Text("${weapon.shardCost}S", fontSize = 10.sp, color = GameColors.VioletBright)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeaponPreviewPanel(
    weapon: WeaponDef,
    lang: GameLanguage,
    isArabic: Boolean,
    checkpoint: CheckpointData,
    purchasePulse: Boolean,
    onPurchase: () -> Unit,
    onEquip: () -> Unit,
    onUpgrade: () -> Unit,
    modifier: Modifier = Modifier
) {
    val owned = weapon.id in checkpoint.purchasedWeaponIds
    val equipped = weapon.id == checkpoint.equippedWeaponId
    val unlocked = WeaponCatalog.isUnlocked(weapon, checkpoint.level, checkpoint.defeatedBossIds, checkpoint.shadowCoreAbsorbed)
    val upgradeLvl = checkpoint.weaponUpgrades[weapon.id] ?: 0
    val stats = WeaponCatalog.statsFor(weapon, upgradeLvl)
    val upgradeCost = WeaponCatalog.upgradeCost(weapon, upgradeLvl)
    val canAffordBuy = checkpoint.gold >= weapon.goldCost && checkpoint.shadowShards >= weapon.shardCost
    val canAffordUpgrade = upgradeCost != null && checkpoint.gold >= upgradeCost.gold && checkpoint.shadowShards >= upgradeCost.shards
    val rarityCol = rarityColor(weapon.rarity)
    val glowScale by animateFloatAsState(
        targetValue = if (purchasePulse) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 320f),
        label = "buy_pulse"
    )

    Surface(
        color = Color(0xFF120C1C),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.3.dp, rarityCol.copy(alpha = 0.58f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Large glowing preview stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(124.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(weapon.glowHex).copy(alpha = 0.34f), Color(0xFF0A0612))
                        )
                    )
                    .border(1.dp, rarityCol.copy(alpha = 0.35f), RoundedCornerShape(14.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = weaponIconRes(weapon.visualStyle)),
                    contentDescription = weapon.name(lang),
                    tint = Color(weapon.bladeHex),
                    modifier = Modifier
                        .size(84.dp)
                        .graphicsLayer {
                            scaleX = glowScale
                            scaleY = glowScale
                        }
                )
                Surface(
                    color = rarityCol.copy(alpha = 0.20f),
                    shape = RoundedCornerShape(99.dp),
                    border = BorderStroke(0.8.dp, rarityCol.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Text(
                        text = if (isArabic) weapon.rarity.labelAr else weapon.rarity.labelEn,
                        color = rarityCol,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = weapon.name(lang) + if (upgradeLvl > 0) "  +$upgradeLvl" else "",
                    style = MaterialTheme.typography.titleLarge,
                    color = GameColors.BrightGold,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = weapon.description(lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = GameColors.Silver
                )
            }

            // Special ability badge
            Surface(
                color = GameColors.MagicalPurple.copy(alpha = 0.14f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.8.dp, GameColors.MagicalPurple.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "✦ ${weapon.special(lang)}",
                    color = GameColors.VioletBright,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }

            // Stat Bars
            StatBarRow(R.drawable.ic_ws_damage, if (isArabic) "الضرر" else "Damage", "${stats.damage.toInt()}", (stats.damage / 160f).coerceIn(0f, 1f), GameColors.Crimson)
            StatBarRow(R.drawable.ic_ws_speed, if (isArabic) "سرعة الهجوم" else "Attack Speed", String.format("%.2fx", stats.attackSpeed), (stats.attackSpeed / 1.7f).coerceIn(0f, 1f), GameColors.BrightGold)
            StatBarRow(
                R.drawable.ic_ws_crit,
                if (isArabic) "الضربة الحرجة" else "Critical",
                "${(stats.critChance * 100).toInt()}% • ${String.format("%.2fx", stats.critMultiplier)}",
                stats.critChance.coerceIn(0f, 1f),
                GameColors.VioletBright
            )

            // Progression lock hint if locked
            if (!owned && !unlocked) {
                val bossReq = weapon.requiredBossLabel(lang)
                val reqText = buildString {
                    if (checkpoint.level < weapon.requiredLevel) {
                        append(if (isArabic) "يتطلب المستوى ${weapon.requiredLevel}" else "Requires Lv ${weapon.requiredLevel}")
                    }
                    if (bossReq != null) {
                        if (isNotEmpty()) append(" • ")
                        append(bossReq)
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(painterResource(id = R.drawable.ic_ws_locked), contentDescription = null, tint = GameColors.Crimson, modifier = Modifier.size(16.dp))
                    Text(reqText, color = GameColors.Crimson, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(2.dp))

            // Primary Action Controls (all 48.dp height)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    !owned -> {
                        Button(
                            onClick = onPurchase,
                            enabled = unlocked && canAffordBuy,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GameColors.RoyalGold,
                                contentColor = GameColors.DeepBlack,
                                disabledContainerColor = GameColors.SurfaceRaised,
                                disabledContentColor = GameColors.Muted
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("shop_buy_weapon_${weapon.id}")
                        ) {
                            Text(
                                text = if (isArabic) "شراء  ${weapon.goldCost} ذهب • ${weapon.shardCost} شظية"
                                else "Buy  ${weapon.goldCost}G • ${weapon.shardCost}S",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }
                    }
                    else -> {
                        Button(
                            onClick = onEquip,
                            enabled = !equipped,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (equipped) GameColors.EmeraldSuccess.copy(alpha = 0.25f) else GameColors.RoyalGold,
                                contentColor = if (equipped) GameColors.EmeraldSuccess else GameColors.DeepBlack,
                                disabledContainerColor = GameColors.EmeraldSuccess.copy(alpha = 0.22f),
                                disabledContentColor = GameColors.EmeraldSuccess
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("shop_equip_weapon_${weapon.id}")
                        ) {
                            Text(
                                text = if (equipped) (if (isArabic) "مُجهّز حالياً" else "Equipped")
                                else (if (isArabic) "تجهيز" else "Equip"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }

                        if (upgradeCost != null) {
                            OutlinedButton(
                                onClick = onUpgrade,
                                enabled = canAffordUpgrade,
                                border = BorderStroke(1.2.dp, if (canAffordUpgrade) GameColors.BrightGold else GameColors.Muted.copy(alpha = 0.35f)),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("shop_upgrade_weapon_${weapon.id}")
                            ) {
                                Icon(painterResource(id = R.drawable.ic_ws_upgrade), contentDescription = null, tint = if (canAffordUpgrade) GameColors.BrightGold else GameColors.Muted, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isArabic) "ترقية +${upgradeLvl + 1} (${upgradeCost.gold}G)" else "+${upgradeLvl + 1} (${upgradeCost.gold}G)",
                                    color = if (canAffordUpgrade) GameColors.BrightGold else GameColors.Muted,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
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
private fun SuppliesAndInventoryPane(
    isArabic: Boolean,
    checkpoint: CheckpointData,
    onBuyHealthPotion: () -> Unit,
    onBuyEnergyPotion: () -> Unit,
    onBuyShards: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = if (isArabic) GameLanguage.AR else GameLanguage.EN
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text(
                text = if (isArabic) "المؤونة والجرعات" else "CONSUMABLES & SHARDS",
                style = MaterialTheme.typography.labelLarge,
                color = GameColors.BrightGold,
                fontWeight = FontWeight.Bold
            )
        }
        item {
            SupplyRow(
                iconRes = R.drawable.ic_potion,
                title = if (isArabic) "جرعة شفاء قرمزية (${checkpoint.potions}/5)" else "Crimson Health Potion (${checkpoint.potions}/5)",
                subtitle = if (isArabic) "تستعيد 45 نقطة حياة أثناء المعركة" else "Restores 45 HP during combat",
                costLabel = if (isArabic) "50 ذهب" else "50G",
                enabled = checkpoint.gold >= 50 && checkpoint.potions < 5,
                onClick = onBuyHealthPotion,
                testTag = "buy_health_potion"
            )
        }
        item {
            SupplyRow(
                iconRes = R.drawable.ic_ws_energy_potion,
                title = if (isArabic) "قارورة طاقة الظل (${checkpoint.energyPotions}/5)" else "Shadow Energy Flask (${checkpoint.energyPotions}/5)",
                subtitle = if (isArabic) "تستعيد 60 من طاقة الظل للاندفاع والضربة السحرية" else "Restores 60 Shadow Energy for dashes & Shadow Strike",
                costLabel = if (isArabic) "45 ذهب" else "45G",
                enabled = checkpoint.gold >= 45 && checkpoint.energyPotions < 5,
                onClick = onBuyEnergyPotion,
                testTag = "buy_energy_potion"
            )
        }
        item {
            SupplyRow(
                iconRes = R.drawable.ic_ws_shard,
                title = if (isArabic) "حزمة شظايا الظل (+10)" else "Shadow Shards Pack (+10)",
                subtitle = if (isArabic) "تُستخدم لشراء وترقية أسلحة الظل والأسطورية" else "Used to forge and upgrade Shadow & Legendary weapons",
                costLabel = if (isArabic) "80 ذهب" else "80G",
                enabled = checkpoint.gold >= 80,
                onClick = onBuyShards,
                testTag = "buy_shadow_shards"
            )
        }
        item {
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (isArabic) "الحقيبة والمفاتيح والآثار" else "INVENTORY, KEYS & RELICS",
                style = MaterialTheme.typography.labelLarge,
                color = GameColors.VioletBright,
                fontWeight = FontWeight.Bold
            )
        }
        items(WeaponCatalog.inventoryItems, key = { it.id }) { item ->
            val owned = when (item.id) {
                "prison_key" -> checkpoint.hasKey || "prison_key" in checkpoint.collectedItemIds
                "royal_decree" -> checkpoint.evidenceRead || "royal_decree" in checkpoint.collectedItemIds
                "health_potion" -> checkpoint.potions > 0
                "energy_potion" -> checkpoint.energyPotions > 0
                "shadow_cloak" -> checkpoint.hasCloak || "shadow_cloak" in checkpoint.collectedItemIds
                "shadow_core_relic" -> checkpoint.shadowCoreAbsorbed || "shadow_core_relic" in checkpoint.collectedItemIds
                else -> item.id in checkpoint.collectedItemIds
            }
            Surface(
                color = GameColors.SurfaceDark,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (owned) rarityColor(item.rarity).copy(alpha = 0.55f) else GameColors.Muted.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        painter = painterResource(id = inventoryIconRes(item.iconKey)),
                        contentDescription = null,
                        tint = if (owned) Color.Unspecified else GameColors.Muted.copy(alpha = 0.45f),
                        modifier = Modifier.size(30.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) item.nameAr else item.nameEn,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (owned) GameColors.TextWhite else GameColors.Muted,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isArabic) item.descAr else item.descEn,
                            style = MaterialTheme.typography.bodySmall,
                            color = GameColors.Muted
                        )
                    }
                    Text(
                        text = if (owned) (if (isArabic) "موجود" else "OWNED") else (if (isArabic) "مفقود" else "LOCKED"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (owned) GameColors.EmeraldSuccess else GameColors.Muted
                    )
                }
            }
        }
    }
}

@Composable
private fun SupplyRow(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    costLabel: String,
    enabled: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        color = GameColors.SurfaceDark,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, GameColors.RoyalGold.copy(alpha = if (enabled) 0.42f else 0.16f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(painterResource(id = iconRes), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(30.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = GameColors.TextWhite, fontWeight = FontWeight.Bold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = GameColors.Muted)
            }
            Button(
                onClick = onClick,
                enabled = enabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GameColors.RoyalGold,
                    contentColor = GameColors.DeepBlack,
                    disabledContainerColor = GameColors.SurfaceRaised,
                    disabledContentColor = GameColors.Muted
                ),
                modifier = Modifier.height(48.dp).testTag(testTag)
            ) {
                Text(costLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun StatBarRow(
    @DrawableRes iconRes: Int,
    label: String,
    valueText: String,
    fraction: Float,
    color: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(painterResource(id = iconRes), contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                Text(label, fontSize = 12.sp, color = GameColors.Silver)
            }
            Text(valueText, fontSize = 12.sp, color = GameColors.TextWhite, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { fraction },
            color = color,
            trackColor = GameColors.SurfaceRaised,
            modifier = Modifier.fillMaxWidth().height(5.dp).clip(CircleShape)
        )
    }
}

@Composable
private fun CurrencyPill(@DrawableRes iconRes: Int, value: String, textColor: Color) {
    Surface(
        color = GameColors.SurfaceDark,
        shape = RoundedCornerShape(99.dp),
        border = BorderStroke(1.dp, textColor.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(painterResource(id = iconRes), contentDescription = null, tint = Color.Unspecified, modifier = Modifier.size(16.dp))
            Text(value, color = textColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@Composable
private fun StatusIconBadge(@DrawableRes iconRes: Int, label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(painterResource(id = iconRes), contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Text(label, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

private fun rarityColor(rarity: ItemRarity): Color = when (rarity) {
    ItemRarity.COMMON -> GameColors.Silver
    ItemRarity.RARE -> Color(0xFF60A5FA)
    ItemRarity.EPIC -> GameColors.MagicalPurple
    ItemRarity.LEGENDARY -> GameColors.BrightGold
    ItemRarity.MYTHIC -> Color(0xFFFF7A45)
}

@DrawableRes
private fun tabIconRes(tab: ShopTab): Int = when (tab) {
    ShopTab.SWORDS -> R.drawable.ic_ws_sword
    ShopTab.GREATSWORDS -> R.drawable.ic_ws_greatsword
    ShopTab.DAGGERS -> R.drawable.ic_ws_dagger
    ShopTab.SHADOW -> R.drawable.ic_ws_shadow_weapon
    ShopTab.LEGENDARY -> R.drawable.ic_ws_legendary
    ShopTab.SPECIAL -> R.drawable.ic_ws_special
    ShopTab.SUPPLIES -> R.drawable.ic_ws_energy_potion
}

@DrawableRes
private fun weaponIconRes(style: WeaponVisualStyle): Int = when (style) {
    WeaponVisualStyle.SHORT_BLADE, WeaponVisualStyle.LONG_SWORD -> R.drawable.ic_ws_sword
    WeaponVisualStyle.GREATSWORD -> R.drawable.ic_ws_greatsword
    WeaponVisualStyle.TWIN_DAGGER -> R.drawable.ic_ws_dagger
    WeaponVisualStyle.SHADOW_BLADE -> R.drawable.ic_ws_shadow_weapon
    WeaponVisualStyle.WARHAMMER -> R.drawable.ic_ws_special
    WeaponVisualStyle.ECLIPSE_RELIC -> R.drawable.ic_ws_legendary
}

@DrawableRes
private fun inventoryIconRes(key: String): Int = when (key) {
    "key" -> R.drawable.ic_ws_prison_key
    "scroll" -> R.drawable.ic_quest
    "potion" -> R.drawable.ic_potion
    "energy_potion" -> R.drawable.ic_ws_energy_potion
    "cloak" -> R.drawable.ic_ws_shadow_weapon
    "shard" -> R.drawable.ic_ws_shard
    else -> R.drawable.ic_ws_legendary
}

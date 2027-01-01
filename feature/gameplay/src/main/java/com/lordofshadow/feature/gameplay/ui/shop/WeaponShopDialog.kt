package com.lordofshadow.feature.gameplay.ui.shop

import androidx.annotation.DrawableRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lordofshadow.core.common.GameLanguage
import com.lordofshadow.feature.gameplay.R
import com.lordofshadow.feature.gameplay.ui.theme.GameColors
import com.lordofshadow.game.gameplay.CheckpointData
import com.lordofshadow.game.gameplay.EquipmentCatalog
import com.lordofshadow.game.gameplay.EquipmentCategory
import com.lordofshadow.game.gameplay.EquipmentDef
import com.lordofshadow.game.gameplay.ItemRarity
import com.lordofshadow.game.gameplay.WeaponCatalog
import com.lordofshadow.game.gameplay.WeaponCategory
import com.lordofshadow.game.gameplay.WeaponDef
import com.lordofshadow.game.gameplay.WeaponVisualStyle
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class ShopTab(@DrawableRes val iconRes: Int) {
    SWORDS(R.drawable.ic_ws_sword),
    GREATSWORDS(R.drawable.ic_ws_greatsword),
    DAGGERS(R.drawable.ic_ws_dagger),
    AXES(R.drawable.ic_ws_special),
    SHIELDS(R.drawable.ic_block),
    ARMOR(R.drawable.ic_ws_equipped),
    SHADOW(R.drawable.ic_ws_shadow_weapon),
    LEGENDARY(R.drawable.ic_ws_legendary),
    SPECIAL(R.drawable.ic_ws_special),
    SUPPLIES(R.drawable.ic_potion);

    fun label(isAr: Boolean): String = when (this) {
        SWORDS -> if (isAr) "السيوف" else "Swords"
        GREATSWORDS -> if (isAr) "العظيمة" else "Greatswords"
        DAGGERS -> if (isAr) "الخناجر" else "Daggers"
        AXES -> if (isAr) "الفؤوس" else "Axes"
        SHIELDS -> if (isAr) "الدروع" else "Shields"
        ARMOR -> if (isAr) "العتاد" else "Armor"
        SHADOW -> if (isAr) "الظل" else "Shadow"
        LEGENDARY -> if (isAr) "الأسطورية" else "Legendary"
        SPECIAL -> if (isAr) "الخاصة" else "Special"
        SUPPLIES -> if (isAr) "المؤونة والحقيبة" else "Supplies"
    }

    fun weaponCategory(): WeaponCategory? = when (this) {
        SWORDS -> WeaponCategory.SWORDS
        GREATSWORDS -> WeaponCategory.GREATSWORDS
        DAGGERS -> WeaponCategory.DAGGERS
        SHADOW -> WeaponCategory.SHADOW_WEAPONS
        LEGENDARY -> WeaponCategory.LEGENDARY_WEAPONS
        SPECIAL -> WeaponCategory.SPECIAL_WEAPONS
        else -> null
    }

    fun equipmentCategory(): EquipmentCategory? = when (this) {
        AXES -> EquipmentCategory.AXES
        SHIELDS -> EquipmentCategory.SHIELDS
        ARMOR -> EquipmentCategory.ARMOR
        else -> null
    }
}

private sealed class ShowcaseSelection {
    data class Weapon(val def: WeaponDef) : ShowcaseSelection()
    data class Equipment(val def: EquipmentDef) : ShowcaseSelection()
}

/**
 * Royal Weapon Shop redesigned to match the dark-fantasy RTL showcase layout:
 * - Castle backdrop header with gold crown crest & crossed swords emblem
 * - Dual currency pills (Gold & Shadow Shards) + circular gold-rimmed close button
 * - Glowing gold active category tab strip covering Weapons, Axes, Shields, Armor, and Supplies
 * - Rarity-bordered horizontal beveled item cards with distinct procedural dark-fantasy artwork
 * - Interactive left-side showcase pedestal with 360° drag rotation, zoom controls, and prev/next arrows
 */
@Composable
fun WeaponShopDialog(
    isArabic: Boolean,
    checkpoint: CheckpointData,
    closeContentDescription: String,
    backdropContent: @Composable (Modifier) -> Unit = { Box(it.background(GameColors.DeepBlack)) },
    onPurchaseWeapon: (String) -> Unit,
    onEquipWeapon: (String) -> Unit,
    onUpgradeWeapon: (String) -> Unit,
    onPurchaseEquipment: (String) -> Unit = {},
    onEquipEquipment: (String) -> Unit = {},
    onBuyHealthPotion: () -> Unit,
    onBuyEnergyPotion: () -> Unit,
    onBuyShards: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = if (isArabic) GameLanguage.AR else GameLanguage.EN
    var activeTab by remember { mutableStateOf(ShopTab.SWORDS) }
    var selectedWeaponId by remember { mutableStateOf(checkpoint.equippedWeaponId) }
    var selectedEquipmentId by remember { mutableStateOf(EquipmentCatalog.items.first().id) }
    var purchasePulse by remember { mutableStateOf(false) }

    LaunchedEffect(purchasePulse) {
        if (purchasePulse) {
            delay(500L)
            purchasePulse = false
        }
    }

    val filteredWeapons = remember(activeTab) {
        activeTab.weaponCategory()?.let { cat ->
            WeaponCatalog.weapons.filter { it.category == cat }
        }.orEmpty()
    }
    val filteredEquipment = remember(activeTab) {
        activeTab.equipmentCategory()?.let { cat ->
            EquipmentCatalog.byCategory(cat)
        }.orEmpty()
    }

    LaunchedEffect(activeTab) {
        if (filteredWeapons.isNotEmpty() && filteredWeapons.none { it.id == selectedWeaponId }) {
            selectedWeaponId = filteredWeapons.first().id
        }
        if (filteredEquipment.isNotEmpty() && filteredEquipment.none { it.id == selectedEquipmentId }) {
            selectedEquipmentId = filteredEquipment.first().id
        }
    }

    val totalArsenal = WeaponCatalog.weapons.size + EquipmentCatalog.items.size
    val ownedArsenal = checkpoint.purchasedWeaponIds.size + checkpoint.purchasedEquipmentIds.size

    val currentSelection: ShowcaseSelection? = when {
        filteredWeapons.isNotEmpty() -> ShowcaseSelection.Weapon(
            filteredWeapons.firstOrNull { it.id == selectedWeaponId } ?: filteredWeapons.first()
        )
        filteredEquipment.isNotEmpty() -> ShowcaseSelection.Equipment(
            filteredEquipment.firstOrNull { it.id == selectedEquipmentId } ?: filteredEquipment.first()
        )
        else -> null
    }

    val stepSelection: (Int) -> Unit = { delta ->
        if (filteredWeapons.isNotEmpty()) {
            val idx = filteredWeapons.indexOfFirst { it.id == selectedWeaponId }.coerceAtLeast(0)
            val next = (idx + delta + filteredWeapons.size) % filteredWeapons.size
            selectedWeaponId = filteredWeapons[next].id
        } else if (filteredEquipment.isNotEmpty()) {
            val idx = filteredEquipment.indexOfFirst { it.id == selectedEquipmentId }.coerceAtLeast(0)
            val next = (idx + delta + filteredEquipment.size) % filteredEquipment.size
            selectedEquipmentId = filteredEquipment[next].id
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xE8040208))
            .clickable(onClick = onDismiss)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color(0xFF0A0614),
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, GameColors.RoyalGold.copy(alpha = 0.78f)),
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.96f)
                .widthIn(max = 1040.dp)
                .clickable(enabled = false) {}
                .testTag("weapon_shop_dialog")
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                // Dark castle backdrop tinted across top header
                backdropContent(
                    Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .align(Alignment.TopCenter)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color(0x88160A2A),
                                0.18f to Color(0xDD0B0616),
                                1.0f to Color(0xFF06040C)
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    // ── TOP BANNER HEADER ──
                    RoyalShopHeader(
                        isArabic = isArabic,
                        level = checkpoint.level,
                        ownedCount = ownedArsenal,
                        totalCount = totalArsenal,
                        gold = checkpoint.gold,
                        shards = checkpoint.shadowShards,
                        closeContentDescription = closeContentDescription,
                        onDismiss = onDismiss
                    )

                    Spacer(Modifier.height(6.dp))
                    OrnatePurpleDivider()
                    Spacer(Modifier.height(6.dp))

                    // ── CATEGORY TAB STRIP ──
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ShopTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            val borderColor by animateColorAsState(
                                targetValue = if (selected) Color(0xFFFFD659) else Color(0xFF5E477D).copy(alpha = 0.72f),
                                label = "tab_border"
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) Color(0xFF3E2610) else Color(0xCC120B20),
                                border = BorderStroke(if (selected) 2.dp else 1.dp, borderColor),
                                modifier = Modifier
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { activeTab = tab }
                                    .testTag("shop_tab_${tab.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .background(
                                            if (selected) {
                                                Brush.verticalGradient(
                                                    listOf(Color(0xFF7A4B0C), Color(0xFF331D06))
                                                )
                                            } else {
                                                Brush.verticalGradient(
                                                    listOf(Color(0xFF211335), Color(0xFF10081B))
                                                )
                                            }
                                        )
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        painter = painterResource(id = tab.iconRes),
                                        contentDescription = null,
                                        tint = if (selected) Color(0xFFFFE58A) else GameColors.Silver,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tab.label(isArabic),
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color(0xFFFFECAA) else GameColors.TextWhite,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(8.dp))

                    // ── MAIN CONTENT AREA ──
                    if (activeTab == ShopTab.SUPPLIES) {
                        SuppliesAndBagContent(
                            isArabic = isArabic,
                            checkpoint = checkpoint,
                            onBuyHealthPotion = onBuyHealthPotion,
                            onBuyEnergyPotion = onBuyEnergyPotion,
                            onBuyShards = onBuyShards,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        BoxWithConstraints(modifier = Modifier.weight(1f)) {
                            val isWide = maxWidth >= 600.dp
                            if (isWide) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Item list column (start side in RTL = right side)
                                    ShopItemList(
                                        isArabic = isArabic,
                                        lang = lang,
                                        checkpoint = checkpoint,
                                        weapons = filteredWeapons,
                                        equipment = filteredEquipment,
                                        selectedWeaponId = selectedWeaponId,
                                        selectedEquipmentId = selectedEquipmentId,
                                        onSelectWeapon = { selectedWeaponId = it },
                                        onSelectEquipment = { selectedEquipmentId = it },
                                        onQuickWeaponAction = { def, isOwned, isEquipped, isUnlocked ->
                                            selectedWeaponId = def.id
                                            when {
                                                isOwned && !isEquipped -> onEquipWeapon(def.id)
                                                !isOwned && isUnlocked -> {
                                                    purchasePulse = true
                                                    onPurchaseWeapon(def.id)
                                                }
                                            }
                                        },
                                        onQuickEquipmentAction = { def, isOwned, isEquipped, levelOk ->
                                            selectedEquipmentId = def.id
                                            when {
                                                isOwned && !isEquipped && def.category != EquipmentCategory.AXES -> onEquipEquipment(def.id)
                                                !isOwned && levelOk -> {
                                                    purchasePulse = true
                                                    onPurchaseEquipment(def.id)
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .weight(1.18f)
                                            .fillMaxHeight()
                                    )
                                    // Large interactive showcase pedestal (end side in RTL = left side)
                                    if (currentSelection != null) {
                                        ShowcasePedestal(
                                            selection = currentSelection,
                                            isArabic = isArabic,
                                            lang = lang,
                                            checkpoint = checkpoint,
                                            purchasePulse = purchasePulse,
                                            onPrev = { stepSelection(-1) },
                                            onNext = { stepSelection(1) },
                                            onPurchaseWeapon = {
                                                purchasePulse = true
                                                onPurchaseWeapon(it)
                                            },
                                            onEquipWeapon = onEquipWeapon,
                                            onUpgradeWeapon = onUpgradeWeapon,
                                            onPurchaseEquipment = {
                                                purchasePulse = true
                                                onPurchaseEquipment(it)
                                            },
                                            onEquipEquipment = onEquipEquipment,
                                            modifier = Modifier
                                                .weight(0.92f)
                                                .fillMaxHeight()
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (currentSelection != null) {
                                        ShowcasePedestal(
                                            selection = currentSelection,
                                            isArabic = isArabic,
                                            lang = lang,
                                            checkpoint = checkpoint,
                                            purchasePulse = purchasePulse,
                                            onPrev = { stepSelection(-1) },
                                            onNext = { stepSelection(1) },
                                            onPurchaseWeapon = {
                                                purchasePulse = true
                                                onPurchaseWeapon(it)
                                            },
                                            onEquipWeapon = onEquipWeapon,
                                            onUpgradeWeapon = onUpgradeWeapon,
                                            onPurchaseEquipment = {
                                                purchasePulse = true
                                                onPurchaseEquipment(it)
                                            },
                                            onEquipEquipment = onEquipEquipment,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(270.dp)
                                        )
                                    }
                                    ShopItemList(
                                        isArabic = isArabic,
                                        lang = lang,
                                        checkpoint = checkpoint,
                                        weapons = filteredWeapons,
                                        equipment = filteredEquipment,
                                        selectedWeaponId = selectedWeaponId,
                                        selectedEquipmentId = selectedEquipmentId,
                                        onSelectWeapon = { selectedWeaponId = it },
                                        onSelectEquipment = { selectedEquipmentId = it },
                                        onQuickWeaponAction = { def, isOwned, isEquipped, isUnlocked ->
                                            selectedWeaponId = def.id
                                            when {
                                                isOwned && !isEquipped -> onEquipWeapon(def.id)
                                                !isOwned && isUnlocked -> {
                                                    purchasePulse = true
                                                    onPurchaseWeapon(def.id)
                                                }
                                            }
                                        },
                                        onQuickEquipmentAction = { def, isOwned, isEquipped, levelOk ->
                                            selectedEquipmentId = def.id
                                            when {
                                                isOwned && !isEquipped && def.category != EquipmentCategory.AXES -> onEquipEquipment(def.id)
                                                !isOwned && levelOk -> {
                                                    purchasePulse = true
                                                    onPurchaseEquipment(def.id)
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    RoyalShopFooter(isArabic = isArabic)
                }
            }
        }
    }
}

@Composable
private fun RoyalShopHeader(
    isArabic: Boolean,
    level: Int,
    ownedCount: Int,
    totalCount: Int,
    gold: Int,
    shards: Int,
    closeContentDescription: String,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Title Crest Plaque with Crown & Crossed Swords
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            // Golden crown vector above plaque
            Canvas(modifier = Modifier.size(width = 34.dp, height = 14.dp)) {
                val p = Path().apply {
                    moveTo(2f, size.height)
                    lineTo(0f, size.height * 0.35f)
                    lineTo(size.width * 0.28f, size.height * 0.65f)
                    lineTo(size.width * 0.50f, 0f)
                    lineTo(size.width * 0.72f, size.height * 0.65f)
                    lineTo(size.width, size.height * 0.35f)
                    lineTo(size.width - 2f, size.height)
                    close()
                }
                drawPath(
                    p,
                    brush = Brush.verticalGradient(listOf(Color(0xFFFFF0A6), Color(0xFFD9951C)))
                )
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xDD1A0C2D),
                border = BorderStroke(1.3.dp, GameColors.RoyalGold.copy(alpha = 0.85f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_ws_sword),
                        contentDescription = null,
                        tint = Color(0xFFFFDE7A),
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = if (isArabic) "متجر الأسلحة الملكي" else "Royal Weapon Shop",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFEBA8),
                            maxLines = 1
                        )
                        Text(
                            text = if (isArabic) {
                                "المستوى $level • الترسانة: $ownedCount/$totalCount"
                            } else {
                                "Lv. $level • Arsenal: $ownedCount/$totalCount"
                            },
                            fontSize = 10.5.sp,
                            color = GameColors.Silver,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Right/End cluster: Gold pill, Shard pill, circular Close button
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ShopCurrencyPill(
                iconRes = R.drawable.ic_ws_gold,
                amount = gold.toString(),
                accent = Color(0xFFF5B742),
                bgTop = Color(0xFF281B0B),
                bgBottom = Color(0xFF140D05)
            )
            ShopCurrencyPill(
                iconRes = R.drawable.ic_ws_shard,
                amount = shards.toString(),
                accent = Color(0xFFD084FF),
                bgTop = Color(0xFF26123B),
                bgBottom = Color(0xFF120820)
            )
            Surface(
                shape = CircleShape,
                color = Color(0xDD1A1128),
                border = BorderStroke(1.6.dp, GameColors.RoyalGold.copy(alpha = 0.88f)),
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onDismiss)
                    .testTag("shop_close_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "✕",
                        color = GameColors.TextWhite,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ShopCurrencyPill(
    @DrawableRes iconRes: Int,
    amount: String,
    accent: Color,
    bgTop: Color,
    bgBottom: Color
) {
    Surface(
        shape = RoundedCornerShape(99.dp),
        border = BorderStroke(1.3.dp, accent.copy(alpha = 0.82f)),
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = amount,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = GameColors.TextWhite
            )
        }
    }
}

@Composable
private fun OrnatePurpleDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.2.dp)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Transparent,
                            Color(0xFF9E4BFF),
                            Color(0xFFE0B4FF),
                            Color(0xFF9E4BFF),
                            Color.Transparent
                        )
                    )
                )
        )
        Box(
            modifier = Modifier
                .size(7.dp)
                .graphicsLayer { rotationZ = 45f }
                .background(Color(0xFFE4B9FF))
                .border(0.8.dp, Color(0xFF6B21A8))
        )
    }
}

@Composable
private fun ShopItemList(
    isArabic: Boolean,
    lang: GameLanguage,
    checkpoint: CheckpointData,
    weapons: List<WeaponDef>,
    equipment: List<EquipmentDef>,
    selectedWeaponId: String,
    selectedEquipmentId: String,
    onSelectWeapon: (String) -> Unit,
    onSelectEquipment: (String) -> Unit,
    onQuickWeaponAction: (WeaponDef, Boolean, Boolean, Boolean) -> Unit,
    onQuickEquipmentAction: (EquipmentDef, Boolean, Boolean, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyColumn(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(bottom = 8.dp)
    ) {
        if (weapons.isNotEmpty()) {
            items(weapons, key = { it.id }) { weapon ->
                val isOwned = weapon.id in checkpoint.purchasedWeaponIds
                val isEquipped = checkpoint.equippedWeaponId == weapon.id
                val isUnlocked = WeaponCatalog.isUnlocked(
                    weapon, checkpoint.level, checkpoint.defeatedBossIds, checkpoint.shadowCoreAbsorbed
                )
                val upLvl = checkpoint.weaponUpgrades[weapon.id] ?: 0
                val stats = WeaponCatalog.statsFor(weapon, upLvl)
                val rarityColor = Color(weapon.rarity.primaryHex)
                val isSelected = weapon.id == selectedWeaponId
                val btnLabel = when {
                    isEquipped -> if (isArabic) "مُجهّز" else "Equipped"
                    isOwned -> if (isArabic) "تجهيز" else "Equip"
                    !isUnlocked -> if (isArabic) "مقفل" else "Locked"
                    else -> if (isArabic) "شراء" else "Buy"
                }
                HorizontalShopCard(
                    title = weapon.name(lang) + if (upLvl > 0) " +$upLvl" else "",
                    subtitle = "${if (isArabic) weapon.rarity.labelAr else weapon.rarity.labelEn} • DMG ${stats.damage.toInt()}",
                    priceGold = weapon.goldCost,
                    priceShards = weapon.shardCost,
                    showPrice = !isOwned,
                    rarityColor = rarityColor,
                    isSelected = isSelected,
                    buttonLabel = btnLabel,
                    buttonEnabled = isOwned || (isUnlocked && checkpoint.gold >= weapon.goldCost && checkpoint.shadowShards >= weapon.shardCost),
                    isEquipped = isEquipped,
                    onClickCard = { onSelectWeapon(weapon.id) },
                    onClickAction = { onQuickWeaponAction(weapon, isOwned, isEquipped, isUnlocked) },
                    testTag = "weapon_card_${weapon.id}",
                    preview = {
                        FantasyItemArtwork(
                            weapon = weapon,
                            equipment = null,
                            modifier = Modifier.size(64.dp)
                        )
                    }
                )
            }
        } else {
            items(equipment, key = { it.id }) { eq ->
                val isOwned = EquipmentCatalog.isOwned(eq.id, checkpoint.purchasedEquipmentIds)
                val isEquipped = when (eq.category) {
                    EquipmentCategory.SHIELDS -> checkpoint.equippedShieldId == eq.id
                    EquipmentCategory.ARMOR -> checkpoint.equippedArmorId == eq.id
                    EquipmentCategory.AXES -> false
                }
                val levelOk = checkpoint.level >= eq.requiredLevel
                val rarityColor = Color(eq.rarity.primaryHex)
                val statStr = if (eq.category == EquipmentCategory.AXES) {
                    "DMG +${eq.damageBonus.toInt()}"
                } else {
                    "DEF ${eq.defenseBonus.toInt()}"
                }
                val btnLabel = when {
                    isEquipped -> if (isArabic) "مُجهّز" else "Equipped"
                    isOwned && eq.category == EquipmentCategory.AXES -> if (isArabic) "مملوك" else "Owned"
                    isOwned -> if (isArabic) "تجهيز" else "Equip"
                    !levelOk -> if (isArabic) "مستوى ${eq.requiredLevel}" else "Lv. ${eq.requiredLevel}"
                    else -> if (isArabic) "شراء" else "Buy"
                }
                HorizontalShopCard(
                    title = eq.name(lang),
                    subtitle = "${if (isArabic) eq.rarity.labelAr else eq.rarity.labelEn} • $statStr",
                    priceGold = eq.goldCost,
                    priceShards = eq.shardCost,
                    showPrice = !isOwned,
                    rarityColor = rarityColor,
                    isSelected = eq.id == selectedEquipmentId,
                    buttonLabel = btnLabel,
                    buttonEnabled = when {
                        isOwned -> !isEquipped && eq.category != EquipmentCategory.AXES
                        else -> levelOk && checkpoint.gold >= eq.goldCost && checkpoint.shadowShards >= eq.shardCost
                    },
                    isEquipped = isEquipped,
                    onClickCard = { onSelectEquipment(eq.id) },
                    onClickAction = { onQuickEquipmentAction(eq, isOwned, isEquipped, levelOk) },
                    testTag = "equip_card_${eq.id}",
                    preview = {
                        FantasyItemArtwork(
                            weapon = null,
                            equipment = eq,
                            modifier = Modifier.size(64.dp)
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun HorizontalShopCard(
    title: String,
    subtitle: String,
    priceGold: Int,
    priceShards: Int,
    showPrice: Boolean,
    rarityColor: Color,
    isSelected: Boolean,
    buttonLabel: String,
    buttonEnabled: Boolean,
    isEquipped: Boolean,
    onClickCard: () -> Unit,
    onClickAction: () -> Unit,
    testTag: String,
    preview: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = if (isSelected) 2.dp else 1.2.dp,
            color = if (isSelected) rarityColor else rarityColor.copy(alpha = 0.68f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClickCard)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            rarityColor.copy(alpha = if (isSelected) 0.28f else 0.16f),
                            Color(0xEE140C22),
                            Color(0xEE0E0819)
                        )
                    )
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Item illustration thumbnail box
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(rarityColor.copy(alpha = 0.34f), Color(0xFF0A0614))
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                preview()
            }

            // Name & Rarity/Stat info
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = GameColors.TextWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = rarityColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Price stack + Glossy action button
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (showPrice) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "${priceGold}G",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFFFD873)
                        )
                        Icon(
                            painter = painterResource(id = R.drawable.ic_ws_gold),
                            contentDescription = null,
                            tint = Color.Unspecified,
                            modifier = Modifier.size(13.dp)
                        )
                        if (priceShards > 0) {
                            Spacer(Modifier.width(2.dp))
                            Text(
                                text = "$priceShards",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFD084FF)
                            )
                            Icon(
                                painter = painterResource(id = R.drawable.ic_ws_shard),
                                contentDescription = null,
                                tint = Color.Unspecified,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
                }
                Button(
                    onClick = onClickAction,
                    enabled = buttonEnabled && !isEquipped,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isEquipped) GameColors.EmeraldSuccess else rarityColor.copy(alpha = 0.88f),
                        contentColor = Color(0xFF0A0614),
                        disabledContainerColor = if (isEquipped) GameColors.EmeraldSuccess.copy(alpha = 0.82f) else Color(0xFF281D38),
                        disabledContentColor = if (isEquipped) Color(0xFF0A0614) else GameColors.Muted
                    ),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = buttonLabel,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ShowcasePedestal(
    selection: ShowcaseSelection,
    isArabic: Boolean,
    lang: GameLanguage,
    checkpoint: CheckpointData,
    purchasePulse: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onPurchaseWeapon: (String) -> Unit,
    onEquipWeapon: (String) -> Unit,
    onUpgradeWeapon: (String) -> Unit,
    onPurchaseEquipment: (String) -> Unit,
    onEquipEquipment: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val rarity = when (selection) {
        is ShowcaseSelection.Weapon -> selection.def.rarity
        is ShowcaseSelection.Equipment -> selection.def.rarity
    }
    val rarityColor = Color(rarity.primaryHex)
    val accentColor = Color(rarity.accentHex)

    var rotY by remember(selection) { mutableFloatStateOf(0f) }
    var rotX by remember(selection) { mutableFloatStateOf(0f) }
    var zoom by remember(selection) { mutableFloatStateOf(1f) }

    val inf = rememberInfiniteTransition(label = "pedestal_pulse")
    val auraAlpha by inf.animateFloat(
        initialValue = 0.34f,
        targetValue = 0.58f,
        animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing), RepeatMode.Reverse),
        label = "aura"
    )
    val pulseScale by animateFloatAsState(
        targetValue = if (purchasePulse) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.5f),
        label = "purchase_pulse"
    )

    val name = when (selection) {
        is ShowcaseSelection.Weapon -> selection.def.name(lang)
        is ShowcaseSelection.Equipment -> selection.def.name(lang)
    }
    val desc = when (selection) {
        is ShowcaseSelection.Weapon -> selection.def.description(lang)
        is ShowcaseSelection.Equipment -> selection.def.description(lang)
    }
    val special = when (selection) {
        is ShowcaseSelection.Weapon -> selection.def.special(lang)
        is ShowcaseSelection.Equipment -> selection.def.special(lang)
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.Transparent,
        border = BorderStroke(1.5.dp, rarityColor.copy(alpha = 0.78f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF140B24),
                            Color(0xFF1B0C30),
                            Color(0xFF0A0614)
                        )
                    )
                )
                .padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar: Rarity crown badge + zoom controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = accentColor.copy(alpha = 0.25f),
                    border = BorderStroke(1.dp, rarityColor.copy(alpha = 0.85f))
                ) {
                    Text(
                        text = "♛ ${if (isArabic) rarity.labelAr else rarity.labelEn}",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFFFF4D6),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xAA1D1330),
                        border = BorderStroke(1.dp, GameColors.RoyalGold.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .size(36.dp)
                            .clickable { zoom = (zoom - 0.15f).coerceAtLeast(0.75f) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("−", color = GameColors.BrightGold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color(0xAA1D1330),
                        border = BorderStroke(1.dp, GameColors.RoyalGold.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .size(36.dp)
                            .clickable { zoom = (zoom + 0.15f).coerceAtMost(1.45f) }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("+", color = GameColors.BrightGold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Center 360° Interactive Pedestal Showcase with < / > arrows
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .pointerInput(selection) {
                        detectDragGestures { _, drag ->
                            rotY = (rotY + drag.x * 0.7f) % 360f
                            rotX = (rotX - drag.y * 0.3f).coerceIn(-35f, 35f)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                // Magic glowing circular pedestal floor rings
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.76f
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(rarityColor.copy(alpha = auraAlpha), accentColor.copy(alpha = 0.12f), Color.Transparent),
                            center = Offset(cx, cy),
                            radius = size.minDimension * 0.48f
                        ),
                        topLeft = Offset(cx - size.width * 0.36f, cy - size.height * 0.16f),
                        size = Size(size.width * 0.72f, size.height * 0.32f)
                    )
                    drawOval(
                        color = rarityColor.copy(alpha = 0.65f),
                        topLeft = Offset(cx - size.width * 0.28f, cy - size.height * 0.10f),
                        size = Size(size.width * 0.56f, size.height * 0.20f),
                        style = Stroke(width = 2.dp.toPx())
                    )
                    drawOval(
                        color = GameColors.BrightGold.copy(alpha = 0.45f),
                        topLeft = Offset(cx - size.width * 0.20f, cy - size.height * 0.06f),
                        size = Size(size.width * 0.40f, size.height * 0.12f),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }

                // Rotatable & zoomable item artwork
                Box(
                    modifier = Modifier
                        .size(156.dp)
                        .graphicsLayer {
                            rotationY = rotY
                            rotationX = rotX
                            scaleX = zoom * pulseScale
                            scaleY = zoom * pulseScale
                            cameraDistance = 12f * density
                        },
                    contentAlignment = Alignment.Center
                ) {
                    when (selection) {
                        is ShowcaseSelection.Weapon -> FantasyItemArtwork(
                            weapon = selection.def,
                            equipment = null,
                            modifier = Modifier.fillMaxSize()
                        )
                        is ShowcaseSelection.Equipment -> FantasyItemArtwork(
                            weapon = null,
                            equipment = selection.def,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }

                // Prev / Next Gold Arrows
                Text(
                    text = "‹",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = GameColors.BrightGold,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .clickable(onClick = onPrev)
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                )
                Text(
                    text = "›",
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    color = GameColors.BrightGold,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .clickable(onClick = onNext)
                        .padding(horizontal = 8.dp, vertical = 12.dp)
                )
            }

            // Title, Description & Stat bars
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = name,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = GameColors.TextWhite,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = desc,
                    fontSize = 10.5.sp,
                    color = GameColors.Silver,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = special,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = rarityColor,
                    maxLines = 1
                )

                when (selection) {
                    is ShowcaseSelection.Weapon -> {
                        val upLvl = checkpoint.weaponUpgrades[selection.def.id] ?: 0
                        val stats = WeaponCatalog.statsFor(selection.def, upLvl)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniStatBar("DMG", "${stats.damage.toInt()}", (stats.damage / 130f).coerceIn(0f, 1f), Color(0xFFFFA844), Modifier.weight(1f))
                            MiniStatBar("SPD", "${(stats.attackSpeed * 100).toInt()}%", (stats.attackSpeed / 1.7f).coerceIn(0f, 1f), Color(0xFF60A5FA), Modifier.weight(1f))
                            MiniStatBar("CRIT", "${(stats.critChance * 100).toInt()}%", (stats.critChance / 0.55f).coerceIn(0f, 1f), Color(0xFFD084FF), Modifier.weight(1f))
                        }
                    }
                    is ShowcaseSelection.Equipment -> {
                        val eq = selection.def
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (eq.category == EquipmentCategory.AXES) {
                                MiniStatBar("DMG", "+${eq.damageBonus.toInt()}", (eq.damageBonus / 70f).coerceIn(0f, 1f), Color(0xFFFFA844), Modifier.weight(1f))
                                MiniStatBar("SPD", "${(eq.speedFactor * 100).toInt()}%", (eq.speedFactor / 1.2f).coerceIn(0f, 1f), Color(0xFF60A5FA), Modifier.weight(1f))
                            } else {
                                MiniStatBar("DEF", "${eq.defenseBonus.toInt()}", (eq.defenseBonus / 75f).coerceIn(0f, 1f), Color(0xFF60A5FA), Modifier.weight(1f))
                                MiniStatBar("HP", "+${eq.hpBonus.toInt()}", (eq.hpBonus / 100f).coerceIn(0f, 1f), Color(0xFF34D399), Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Primary Glossy Gold Showcase Action Button
            when (selection) {
                is ShowcaseSelection.Weapon -> {
                    val w = selection.def
                    val isOwned = w.id in checkpoint.purchasedWeaponIds
                    val isEquipped = checkpoint.equippedWeaponId == w.id
                    val isUnlocked = WeaponCatalog.isUnlocked(w, checkpoint.level, checkpoint.defeatedBossIds, checkpoint.shadowCoreAbsorbed)
                    val upLvl = checkpoint.weaponUpgrades[w.id] ?: 0
                    val upCost = WeaponCatalog.upgradeCost(w, upLvl)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                when {
                                    isOwned && !isEquipped -> onEquipWeapon(w.id)
                                    !isOwned && isUnlocked -> onPurchaseWeapon(w.id)
                                }
                            },
                            enabled = (!isOwned && isUnlocked && checkpoint.gold >= w.goldCost && checkpoint.shadowShards >= w.shardCost) || (isOwned && !isEquipped),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFC78620),
                                contentColor = Color(0xFF140C02),
                                disabledContainerColor = Color(0xFF281D38),
                                disabledContentColor = GameColors.Muted
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("showcase_primary_action")
                        ) {
                            val label = when {
                                isEquipped -> if (isArabic) "✓ مُجهّز حالياً" else "✓ Equipped"
                                isOwned -> if (isArabic) "تجهيز" else "Equip"
                                !isUnlocked -> w.requiredBossLabel(lang) ?: (if (isArabic) "مقفل • مستوى ${w.requiredLevel}" else "Locked • Lv. ${w.requiredLevel}")
                                else -> if (isArabic) "شراء • ${w.goldCost}G" else "Buy • ${w.goldCost}G"
                            }
                            Text(label, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1)
                        }
                        if (isOwned && upCost != null) {
                            OutlinedButton(
                                onClick = { onUpgradeWeapon(w.id) },
                                enabled = checkpoint.gold >= upCost.gold && checkpoint.shadowShards >= upCost.shards,
                                border = BorderStroke(1.2.dp, GameColors.BrightGold),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("showcase_upgrade_action")
                            ) {
                                Text(
                                    text = if (isArabic) "ترقية +${upLvl + 1}" else "+${upLvl + 1}",
                                    color = GameColors.BrightGold,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }
                }
                is ShowcaseSelection.Equipment -> {
                    val eq = selection.def
                    val isOwned = EquipmentCatalog.isOwned(eq.id, checkpoint.purchasedEquipmentIds)
                    val isEquipped = when (eq.category) {
                        EquipmentCategory.SHIELDS -> checkpoint.equippedShieldId == eq.id
                        EquipmentCategory.ARMOR -> checkpoint.equippedArmorId == eq.id
                        EquipmentCategory.AXES -> false
                    }
                    val levelOk = checkpoint.level >= eq.requiredLevel
                    Button(
                        onClick = {
                            when {
                                isOwned && !isEquipped && eq.category != EquipmentCategory.AXES -> onEquipEquipment(eq.id)
                                !isOwned && levelOk -> onPurchaseEquipment(eq.id)
                            }
                        },
                        enabled = (!isOwned && levelOk && checkpoint.gold >= eq.goldCost && checkpoint.shadowShards >= eq.shardCost) ||
                            (isOwned && !isEquipped && eq.category != EquipmentCategory.AXES),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFC78620),
                            contentColor = Color(0xFF140C02),
                            disabledContainerColor = Color(0xFF281D38),
                            disabledContentColor = GameColors.Muted
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("showcase_primary_action")
                    ) {
                        val label = when {
                            isEquipped -> if (isArabic) "✓ مُجهّز حالياً" else "✓ Equipped"
                            isOwned && eq.category == EquipmentCategory.AXES -> if (isArabic) "مملوك" else "Owned"
                            isOwned -> if (isArabic) "تجهيز" else "Equip"
                            !levelOk -> if (isArabic) "يتطلب مستوى ${eq.requiredLevel}" else "Requires Lv. ${eq.requiredLevel}"
                            else -> if (isArabic) "شراء • ${eq.goldCost}G" else "Buy • ${eq.goldCost}G"
                        }
                        Text(label, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniStatBar(label: String, value: String, progress: Float, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, fontSize = 9.5.sp, color = GameColors.Muted, fontWeight = FontWeight.SemiBold)
            Text(value, fontSize = 9.5.sp, color = color, fontWeight = FontWeight.Bold)
        }
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = Color(0xFF261C38),
            modifier = Modifier
                .fillMaxWidth()
                .height(4.dp)
                .clip(CircleShape)
        )
    }
}

@Composable
private fun RoyalShopFooter(isArabic: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = 0.8.dp,
                brush = Brush.horizontalGradient(listOf(GameColors.RoyalGold.copy(alpha = 0.3f), GameColors.MagicalPurple.copy(alpha = 0.6f), GameColors.RoyalGold.copy(alpha = 0.3f))),
                shape = RoundedCornerShape(8.dp)
            )
            .background(Color(0xAA110920), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (isArabic) "ℹ اختر سلاحك وعتادك وابدأ المعركة" else "ℹ Choose your weapon & armor to begin battle",
            fontSize = 11.sp,
            color = GameColors.Silver
        )
        Text(
            text = if (isArabic) "اسحب المجسم للتدوير 360°" else "Drag showcase to rotate 360°",
            fontSize = 10.5.sp,
            color = GameColors.BrightGold,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SuppliesAndBagContent(
    isArabic: Boolean,
    checkpoint: CheckpointData,
    onBuyHealthPotion: () -> Unit,
    onBuyEnergyPotion: () -> Unit,
    onBuyShards: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = if (isArabic) GameLanguage.AR else GameLanguage.EN
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        SupplyPurchaseRow(
            iconRes = R.drawable.ic_potion,
            title = if (isArabic) "جرعة الشفاء القرمزية (${checkpoint.potions}/5)" else "Crimson Health Potion (${checkpoint.potions}/5)",
            desc = if (isArabic) "تستعيد 45 نقطة حياة أثناء المعركة." else "Restores 45 HP during combat.",
            price = "50G",
            enabled = checkpoint.gold >= 50 && checkpoint.potions < 5,
            buttonLabel = if (isArabic) "شراء" else "Buy",
            onClick = onBuyHealthPotion
        )
        SupplyPurchaseRow(
            iconRes = R.drawable.ic_ws_energy_potion,
            title = if (isArabic) "قارورة طاقة الظل (${checkpoint.energyPotions}/5)" else "Shadow Energy Flask (${checkpoint.energyPotions}/5)",
            desc = if (isArabic) "تستعيد 60 طاقة ظل للاندفاع والضربات." else "Restores 60 Shadow Energy.",
            price = "45G",
            enabled = checkpoint.gold >= 45 && checkpoint.energyPotions < 5,
            buttonLabel = if (isArabic) "شراء" else "Buy",
            onClick = onBuyEnergyPotion
        )
        SupplyPurchaseRow(
            iconRes = R.drawable.ic_ws_shard,
            title = if (isArabic) "حزمة شظايا الظل (+10)" else "Shadow Shards Pack (+10)",
            desc = if (isArabic) "شظايا نادرة لترقية الأسلحة وشراء العتاد." else "Rare shards for upgrades and gear.",
            price = "80G",
            enabled = checkpoint.gold >= 80,
            buttonLabel = if (isArabic) "شراء" else "Buy",
            onClick = onBuyShards
        )

        Spacer(Modifier.height(4.dp))
        Text(
            text = if (isArabic) "حقيبة الآثار والمفاتيح" else "Relics & Quest Bag",
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = GameColors.BrightGold
        )
        WeaponCatalog.inventoryItems.forEach { item ->
            val rarityColor = Color(item.rarity.primaryHex)
            val owned = item.id in checkpoint.collectedItemIds ||
                (item.id == "prison_key" && checkpoint.hasKey) ||
                (item.id == "shadow_cloak" && checkpoint.hasCloak) ||
                (item.id == "health_potion" && checkpoint.potions > 0) ||
                (item.id == "energy_potion" && checkpoint.energyPotions > 0)
            Surface(
                color = Color(0xCC160D25),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, rarityColor.copy(alpha = if (owned) 0.72f else 0.25f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        painter = painterResource(
                            id = when (item.iconKey) {
                                "key" -> R.drawable.ic_ws_prison_key
                                "potion" -> R.drawable.ic_potion
                                "energy_potion" -> R.drawable.ic_ws_energy_potion
                                "shard" -> R.drawable.ic_ws_shard
                                "legendary" -> R.drawable.ic_ws_legendary
                                else -> R.drawable.ic_ws_special
                            }
                        ),
                        contentDescription = null,
                        tint = if (owned) Color.Unspecified else GameColors.Muted,
                        modifier = Modifier.size(34.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) item.nameAr else item.nameEn,
                            color = if (owned) GameColors.TextWhite else GameColors.Muted,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                        Text(
                            text = if (isArabic) item.descAr else item.descEn,
                            color = GameColors.Silver,
                            fontSize = 11.sp,
                            maxLines = 2
                        )
                    }
                    Text(
                        text = if (owned) (if (lang == GameLanguage.AR) "مملوك" else "Owned") else (if (lang == GameLanguage.AR) "غير مكتشف" else "Locked"),
                        color = if (owned) rarityColor else GameColors.Muted,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun SupplyPurchaseRow(
    @DrawableRes iconRes: Int,
    title: String,
    desc: String,
    price: String,
    enabled: Boolean,
    buttonLabel: String,
    onClick: () -> Unit
) {
    Surface(
        color = Color(0xEE180E2A),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, GameColors.RoyalGold.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(38.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, color = GameColors.TextWhite, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(desc, color = GameColors.Silver, fontSize = 11.sp)
            }
            Text(price, color = Color(0xFFFFD873), fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Button(
                onClick = onClick,
                enabled = enabled,
                colors = ButtonDefaults.buttonColors(
                    containerColor = GameColors.RoyalGold,
                    contentColor = GameColors.DeepBlack
                ),
                modifier = Modifier.height(48.dp)
            ) {
                Text(buttonLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
    }
}

/**
 * Distinct procedural dark-fantasy item illustrations for every Sword, Greatsword, Dagger, Axe, Shield, and Armor.
 */
@Composable
private fun FantasyItemArtwork(
    weapon: WeaponDef?,
    equipment: EquipmentDef?,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w * 0.5f
        val cy = h * 0.5f

        when {
            weapon != null -> drawWeaponArtwork(
                style = weapon.visualStyle,
                blade = Color(weapon.bladeHex),
                glow = Color(weapon.glowHex),
                cx = cx, cy = cy, s = minOf(w, h)
            )
            equipment != null -> when (equipment.category) {
                EquipmentCategory.AXES -> drawAxeArtwork(
                    primary = Color(equipment.primaryHex),
                    glow = Color(equipment.glowHex),
                    variant = equipment.emblemIndex,
                    cx = cx, cy = cy, s = minOf(w, h)
                )
                EquipmentCategory.SHIELDS -> drawShieldArtwork(
                    primary = Color(equipment.primaryHex),
                    glow = Color(equipment.glowHex),
                    variant = equipment.emblemIndex,
                    cx = cx, cy = cy, s = minOf(w, h)
                )
                EquipmentCategory.ARMOR -> drawArmorArtwork(
                    primary = Color(equipment.primaryHex),
                    glow = Color(equipment.glowHex),
                    variant = equipment.emblemIndex,
                    cx = cx, cy = cy, s = minOf(w, h)
                )
            }
        }
    }
}

private fun DrawScope.drawWeaponArtwork(
    style: WeaponVisualStyle,
    blade: Color,
    glow: Color,
    cx: Float,
    cy: Float,
    s: Float
) {
    drawCircle(
        brush = Brush.radialGradient(listOf(glow.copy(alpha = 0.45f), Color.Transparent), Offset(cx, cy), s * 0.5f),
        radius = s * 0.5f,
        center = Offset(cx, cy)
    )
    rotate(degrees = 42f, pivot = Offset(cx, cy)) {
        val halfW = when (style) {
            WeaponVisualStyle.GREATSWORD -> s * 0.085f
            WeaponVisualStyle.TWIN_DAGGER -> s * 0.042f
            WeaponVisualStyle.WARHAMMER -> s * 0.03f
            else -> s * 0.058f
        }
        val topY = cy - s * 0.42f
        val hiltY = cy + s * 0.14f

        if (style == WeaponVisualStyle.WARHAMMER) {
            drawRoundRect(
                color = blade,
                topLeft = Offset(cx - s * 0.22f, topY + s * 0.06f),
                size = Size(s * 0.44f, s * 0.18f),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = glow,
                topLeft = Offset(cx - s * 0.22f, topY + s * 0.06f),
                size = Size(s * 0.44f, s * 0.18f),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = 3f)
            )
        } else {
            // Sharp tapered blade
            val bladePath = Path().apply {
                moveTo(cx, topY)
                lineTo(cx + halfW, topY + s * 0.16f)
                lineTo(cx + halfW * 1.15f, hiltY)
                lineTo(cx - halfW * 1.15f, hiltY)
                lineTo(cx - halfW, topY + s * 0.16f)
                close()
            }
            drawPath(
                bladePath,
                brush = Brush.horizontalGradient(listOf(blade.copy(alpha = 0.85f), Color.White.copy(alpha = 0.85f), blade))
            )
            drawPath(bladePath, color = glow, style = Stroke(width = 2.6f))
            // Glowing fuller rune line
            drawLine(glow, Offset(cx, topY + s * 0.12f), Offset(cx, hiltY - s * 0.05f), strokeWidth = 3f, cap = StrokeCap.Round)
        }

        // Handle & ornate gold crossguard
        drawLine(Color(0xFF3E2B1A), Offset(cx, hiltY), Offset(cx, cy + s * 0.36f), strokeWidth = s * 0.055f, cap = StrokeCap.Round)
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(Color(0xFFB47818), Color(0xFFFFE590), Color(0xFFB47818))),
            topLeft = Offset(cx - s * 0.17f, hiltY - s * 0.03f),
            size = Size(s * 0.34f, s * 0.06f),
            cornerRadius = CornerRadius(6f, 6f)
        )
        drawCircle(glow, radius = s * 0.038f, center = Offset(cx, hiltY))
        drawCircle(Color(0xFFFFDC76), radius = s * 0.05f, center = Offset(cx, cy + s * 0.38f))

        if (style == WeaponVisualStyle.TWIN_DAGGER) {
            drawLine(glow.copy(alpha = 0.7f), Offset(cx + s * 0.16f, topY + s * 0.18f), Offset(cx + s * 0.16f, cy + s * 0.25f), strokeWidth = 4f)
        }
    }
}

private fun DrawScope.drawAxeArtwork(
    primary: Color,
    glow: Color,
    variant: Int,
    cx: Float,
    cy: Float,
    s: Float
) {
    drawCircle(
        brush = Brush.radialGradient(listOf(glow.copy(alpha = 0.42f), Color.Transparent), Offset(cx, cy), s * 0.48f),
        radius = s * 0.48f,
        center = Offset(cx, cy)
    )
    rotate(degrees = 26f, pivot = Offset(cx, cy)) {
        // Long iron-bound haft
        drawLine(Color(0xFF4A2F1D), Offset(cx, cy - s * 0.36f), Offset(cx, cy + s * 0.40f), strokeWidth = s * 0.06f, cap = StrokeCap.Round)
        val doubleBlade = variant >= 1
        val rightBlade = Path().apply {
            moveTo(cx + 2f, cy - s * 0.22f)
            cubicTo(cx + s * 0.28f, cy - s * 0.34f, cx + s * 0.34f, cy - s * 0.04f, cx + 2f, cy - s * 0.02f)
            close()
        }
        drawPath(rightBlade, brush = Brush.horizontalGradient(listOf(primary, Color.White.copy(alpha = 0.75f))))
        drawPath(rightBlade, color = glow, style = Stroke(width = 2.6f))
        if (doubleBlade) {
            val leftBlade = Path().apply {
                moveTo(cx - 2f, cy - s * 0.22f)
                cubicTo(cx - s * 0.28f, cy - s * 0.34f, cx - s * 0.34f, cy - s * 0.04f, cx - 2f, cy - s * 0.02f)
                close()
            }
            drawPath(leftBlade, brush = Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.75f), primary)))
            drawPath(leftBlade, color = glow, style = Stroke(width = 2.6f))
        }
        drawCircle(Color(0xFFFFD873), radius = s * 0.045f, center = Offset(cx, cy - s * 0.14f))
    }
}

private fun DrawScope.drawShieldArtwork(
    primary: Color,
    glow: Color,
    variant: Int,
    cx: Float,
    cy: Float,
    s: Float
) {
    drawCircle(
        brush = Brush.radialGradient(listOf(glow.copy(alpha = 0.40f), Color.Transparent), Offset(cx, cy), s * 0.48f),
        radius = s * 0.48f,
        center = Offset(cx, cy)
    )
    val shieldPath = Path().apply {
        moveTo(cx, cy - s * 0.38f)
        lineTo(cx + s * 0.30f, cy - s * 0.24f)
        cubicTo(cx + s * 0.32f, cy + s * 0.08f, cx + s * 0.16f, cy + s * 0.30f, cx, cy + s * 0.40f)
        cubicTo(cx - s * 0.16f, cy + s * 0.30f, cx - s * 0.32f, cy + s * 0.08f, cx - s * 0.30f, cy - s * 0.24f)
        close()
    }
    drawPath(shieldPath, brush = Brush.verticalGradient(listOf(primary, Color(0xFF140D1E))))
    drawPath(shieldPath, color = if (variant >= 3) Color(0xFFFFD873) else glow, style = Stroke(width = 4.5f))
    // Center emblem crest
    drawCircle(glow.copy(alpha = 0.35f), radius = s * 0.14f, center = Offset(cx, cy - s * 0.02f))
    val angleStep = (2.0 * PI / (4 + (variant % 4))).toFloat()
    val starPath = Path().apply {
        for (i in 0 until (4 + (variant % 4))) {
            val r = s * 0.11f
            val a = i * angleStep - PI.toFloat() / 2f
            val px = cx + cos(a) * r
            val py = cy - s * 0.02f + sin(a) * r
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    drawPath(starPath, color = Color(0xFFFFE590))
}

private fun DrawScope.drawArmorArtwork(
    primary: Color,
    glow: Color,
    variant: Int,
    cx: Float,
    cy: Float,
    s: Float
) {
    drawCircle(
        brush = Brush.radialGradient(listOf(glow.copy(alpha = 0.40f), Color.Transparent), Offset(cx, cy), s * 0.48f),
        radius = s * 0.48f,
        center = Offset(cx, cy)
    )
    // Pauldrons
    drawOval(primary, topLeft = Offset(cx - s * 0.36f, cy - s * 0.24f), size = Size(s * 0.24f, s * 0.20f))
    drawOval(primary, topLeft = Offset(cx + s * 0.12f, cy - s * 0.24f), size = Size(s * 0.24f, s * 0.20f))
    // Chestplate silhouette
    val chest = Path().apply {
        moveTo(cx - s * 0.16f, cy - s * 0.28f)
        lineTo(cx + s * 0.16f, cy - s * 0.28f)
        lineTo(cx + s * 0.24f, cy - s * 0.06f)
        lineTo(cx + s * 0.16f, cy + s * 0.30f)
        lineTo(cx, cy + s * 0.38f)
        lineTo(cx - s * 0.16f, cy + s * 0.30f)
        lineTo(cx - s * 0.24f, cy - s * 0.06f)
        close()
    }
    drawPath(chest, brush = Brush.verticalGradient(listOf(primary, Color(0xFF10081B))))
    drawPath(chest, color = if (variant >= 5) Color(0xFFFFD873) else glow, style = Stroke(width = 3.6f))
    // Glowing chest core rune
    drawCircle(glow, radius = s * 0.06f, center = Offset(cx, cy - s * 0.04f))
    drawLine(Color(0xFFFFE590), Offset(cx, cy + s * 0.05f), Offset(cx, cy + s * 0.26f), strokeWidth = 3f)
}

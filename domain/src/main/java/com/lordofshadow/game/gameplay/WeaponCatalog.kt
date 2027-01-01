package com.lordofshadow.game.gameplay

import com.lordofshadow.core.common.GameLanguage

enum class WeaponCategory(val labelEn: String, val labelAr: String) {
    SWORDS("Swords", "السيوف"),
    GREATSWORDS("Greatswords", "السيوف العظيمة"),
    DAGGERS("Daggers", "الخناجر"),
    SHADOW_WEAPONS("Shadow Weapons", "أسلحة الظل"),
    LEGENDARY_WEAPONS("Legendary", "الأسطورية"),
    SPECIAL_WEAPONS("Special", "الخاصة")
}

enum class ItemRarity(
    val labelEn: String,
    val labelAr: String,
    val primaryHex: Long,
    val accentHex: Long
) {
    COMMON("Common", "عادي", 0xFF9CA3AF, 0xFF6B7280),
    UNCOMMON("Uncommon", "غير شائع", 0xFF34D399, 0xFF059669),
    RARE("Rare", "نادر", 0xFF60A5FA, 0xFF2563EB),
    EPIC("Epic", "ملحمي", 0xFFA855F7, 0xFF7C3AED),
    LEGENDARY("Legendary", "أسطوري", 0xFFF4D58A, 0xFFD97706),
    MYTHIC("Mythic", "خرافي", 0xFFE879F9, 0xFF9333EA),
    ROYAL("Royal", "ملكي", 0xFFEF4444, 0xFFF4D58A)
}

enum class WeaponVisualStyle {
    SHORT_BLADE,
    LONG_SWORD,
    GREATSWORD,
    TWIN_DAGGER,
    SHADOW_BLADE,
    WARHAMMER,
    ECLIPSE_RELIC
}

data class WeaponDef(
    val id: String,
    val category: WeaponCategory,
    val rarity: ItemRarity,
    val nameEn: String,
    val nameAr: String,
    val descEn: String,
    val descAr: String,
    val specialEn: String,
    val specialAr: String,
    val baseDamage: Float,
    val attackSpeed: Float,
    val critChance: Float,
    val critMultiplier: Float,
    val goldCost: Int,
    val shardCost: Int,
    val requiredLevel: Int,
    val requiredBossId: String? = null,
    val requiredBossLabelEn: String? = null,
    val requiredBossLabelAr: String? = null,
    val visualStyle: WeaponVisualStyle,
    val bladeHex: Long,
    val glowHex: Long
) {
    fun name(language: GameLanguage): String = if (language == GameLanguage.AR) nameAr else nameEn
    fun description(language: GameLanguage): String = if (language == GameLanguage.AR) descAr else descEn
    fun special(language: GameLanguage): String = if (language == GameLanguage.AR) specialAr else specialEn
    fun requiredBossLabel(language: GameLanguage): String? =
        if (language == GameLanguage.AR) requiredBossLabelAr else requiredBossLabelEn
}

data class ComputedWeaponStats(
    val damage: Float,
    val attackSpeed: Float,
    val critChance: Float,
    val critMultiplier: Float,
    val upgradeLevel: Int
)

data class UpgradeCost(val gold: Int, val shards: Int)

data class InventoryItemDef(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val descEn: String,
    val descAr: String,
    val rarity: ItemRarity,
    val iconKey: String,
    val isQuestItem: Boolean = false
)

object WeaponCatalog {
    const val STARTER_WEAPON_ID = "prisoner_blade"
    const val MAX_UPGRADE_LEVEL = 5

    val weapons: List<WeaponDef> = listOf(
        // Swords
        WeaponDef(
            id = "prisoner_blade",
            category = WeaponCategory.SWORDS,
            rarity = ItemRarity.COMMON,
            nameEn = "Prisoner's Iron Blade",
            nameAr = "نصل السجين الحديدي",
            descEn = "A scarred short sword taken from a fallen dungeon guard.",
            descAr = "سيف قصير مثلوم أُخذ من حارس السجن الساقط.",
            specialEn = "Balanced prison steel",
            specialAr = "فولاذ متوازن للهروب",
            baseDamage = 28f, attackSpeed = 1.00f, critChance = 0.08f, critMultiplier = 1.50f,
            goldCost = 0, shardCost = 0, requiredLevel = 1,
            visualStyle = WeaponVisualStyle.SHORT_BLADE, bladeHex = 0xFF9EA6B2, glowHex = 0xFF4B5563
        ),
        WeaponDef(
            id = "blacksteel_longsword",
            category = WeaponCategory.SWORDS,
            rarity = ItemRarity.RARE,
            nameEn = "Blacksteel Longsword",
            nameAr = "سيف الفولاذ الأسود",
            descEn = "Forged for royal night patrols defending the lower battlements.",
            descAr = "سيف مصنوع لدوريات الليل الملكية في الحصون السفلى.",
            specialEn = "+15% parry counter damage",
            specialAr = "+15% ضرر بعد الصد المثالي",
            baseDamage = 36f, attackSpeed = 1.08f, critChance = 0.12f, critMultiplier = 1.60f,
            goldCost = 140, shardCost = 10, requiredLevel = 1,
            visualStyle = WeaponVisualStyle.LONG_SWORD, bladeHex = 0xFFB5BDC9, glowHex = 0xFF6B7280
        ),
        WeaponDef(
            id = "citadel_silver_edge",
            category = WeaponCategory.SWORDS,
            rarity = ItemRarity.EPIC,
            nameEn = "Citadel Silver Edge",
            nameAr = "حافة القلعة الفضية",
            descEn = "An etched knightly blade honed to slice through shadow beasts.",
            descAr = "نصل فارس منقوش بالفضة يشق دروع وحوش الظل.",
            specialEn = "Bonus armor penetration",
            specialAr = "اختراق إضافي للدروع",
            baseDamage = 44f, attackSpeed = 1.14f, critChance = 0.16f, critMultiplier = 1.72f,
            goldCost = 260, shardCost = 25, requiredLevel = 2,
            visualStyle = WeaponVisualStyle.LONG_SWORD, bladeHex = 0xFFE5EAF0, glowHex = 0xFF93C5FD
        ),

        // Greatswords
        WeaponDef(
            id = "warden_cleaver",
            category = WeaponCategory.GREATSWORDS,
            rarity = ItemRarity.RARE,
            nameEn = "Warden's Iron Cleaver",
            nameAr = "ساطور قائد السجن",
            descEn = "Heavy execution blade carried by the black dungeon wardens.",
            descAr = "نصل إعدام ثقيل يحمله قادة السجن الأسود.",
            specialEn = "High stagger & heavy cleave",
            specialAr = "صدمة عالية وضربة كاسحة",
            baseDamage = 50f, attackSpeed = 0.84f, critChance = 0.10f, critMultiplier = 1.85f,
            goldCost = 210, shardCost = 18, requiredLevel = 1,
            visualStyle = WeaponVisualStyle.GREATSWORD, bladeHex = 0xFF8C929C, glowHex = 0xFFB45309
        ),
        WeaponDef(
            id = "obsidian_bastard",
            category = WeaponCategory.GREATSWORDS,
            rarity = ItemRarity.EPIC,
            nameEn = "Obsidian Greatsword",
            nameAr = "السيف العظيم الأوبسيدي",
            descEn = "Dark volcanic stone bound inside gothic silver ribs.",
            descAr = "حجر بركاني داكن محاط بإطار فضي قوطي.",
            specialEn = "Massive combo finisher",
            specialAr = "ضرر هائل في الضربة الثالثة",
            baseDamage = 62f, attackSpeed = 0.88f, critChance = 0.14f, critMultiplier = 1.95f,
            goldCost = 340, shardCost = 38, requiredLevel = 3,
            visualStyle = WeaponVisualStyle.GREATSWORD, bladeHex = 0xFF474157, glowHex = 0xFF9D6BFF
        ),
        WeaponDef(
            id = "kael_frost_claymore",
            category = WeaponCategory.GREATSWORDS,
            rarity = ItemRarity.LEGENDARY,
            nameEn = "Kael's Frostbrand",
            nameAr = "نصل كايل المتجمد",
            descEn = "The royal heir's glacial claymore tempered in winter storms.",
            descAr = "سيف الوريث الملكي كايل المصقول بعواصف الشتاء.",
            specialEn = "Chills & slows enemies",
            specialAr = "يجمد ويبطئ الأعداء",
            baseDamage = 74f, attackSpeed = 0.94f, critChance = 0.19f, critMultiplier = 2.05f,
            goldCost = 460, shardCost = 55, requiredLevel = 3,
            requiredBossId = "boss_kael", requiredBossLabelEn = "Defeat Kael (Ch 3)", requiredBossLabelAr = "اهزم كايل (الفصل 3)",
            visualStyle = WeaponVisualStyle.GREATSWORD, bladeHex = 0xFFCBE7FF, glowHex = 0xFF38BDF8
        ),

        // Daggers
        WeaponDef(
            id = "iron_shivs",
            category = WeaponCategory.DAGGERS,
            rarity = ItemRarity.COMMON,
            nameEn = "Twin Cell Daggers",
            nameAr = "خنجرا الزنزانة المزدوجان",
            descEn = "Light forged blades suited for swift ambush strikes.",
            descAr = "خنجران خفيفان مثاليان لضربات المباغتة السريعة.",
            specialEn = "Rapid stealth backstab",
            specialAr = "طعنة تسلل خاطفة",
            baseDamage = 24f, attackSpeed = 1.32f, critChance = 0.22f, critMultiplier = 1.80f,
            goldCost = 110, shardCost = 8, requiredLevel = 1,
            visualStyle = WeaponVisualStyle.TWIN_DAGGER, bladeHex = 0xFFAAB2BC, glowHex = 0xFF64748B
        ),
        WeaponDef(
            id = "royal_assassin_fangs",
            category = WeaponCategory.DAGGERS,
            rarity = ItemRarity.RARE,
            nameEn = "Royal Assassin Fangs",
            nameAr = "أنياب القاتل الملكي",
            descEn = "Curved blades dipped in twilight oil for silent eliminations.",
            descAr = "شفرات منحنية مطلية بزيت الغسق للاغتيال الصامت.",
            specialEn = "+30% crit from crouch",
            specialAr = "+30% ضرر حرج أثناء التسلل",
            baseDamage = 31f, attackSpeed = 1.40f, critChance = 0.28f, critMultiplier = 2.00f,
            goldCost = 230, shardCost = 22, requiredLevel = 2,
            visualStyle = WeaponVisualStyle.TWIN_DAGGER, bladeHex = 0xFF6B7280, glowHex = 0xFFEF4444
        ),
        WeaponDef(
            id = "seraphina_phantom_edges",
            category = WeaponCategory.DAGGERS,
            rarity = ItemRarity.LEGENDARY,
            nameEn = "Seraphina's Phantom Twin",
            nameAr = "طيفا سيرافينا المزدوجان",
            descEn = "Weightless spectral blades that strike like vanishing wind.",
            descAr = "نصلان طيفيان عديمي الوزن يضربان كالريح المختفية.",
            specialEn = "Grants brief speed surge on crit",
            specialAr = "اندفاع سرعة عند الضربة الحرجة",
            baseDamage = 40f, attackSpeed = 1.48f, critChance = 0.34f, critMultiplier = 2.20f,
            goldCost = 440, shardCost = 58, requiredLevel = 4,
            requiredBossId = "boss_seraphina", requiredBossLabelEn = "Defeat Seraphina (Ch 5)", requiredBossLabelAr = "اهزم سيرافينا (الفصل 5)",
            visualStyle = WeaponVisualStyle.TWIN_DAGGER, bladeHex = 0xFFD8B4FE, glowHex = 0xFFC084FC
        ),

        // Shadow Weapons
        WeaponDef(
            id = "umbral_reaver",
            category = WeaponCategory.SHADOW_WEAPONS,
            rarity = ItemRarity.RARE,
            nameEn = "Umbral Reaver",
            nameAr = "حاصد الظلام",
            descEn = "Infused with violet shards excavated from the lower crypts.",
            descAr = "مشبع بشظايا بنفسجية من أعماق المعبد القديم.",
            specialEn = "+3 shadow energy per hit",
            specialAr = "+3 طاقة ظل مع كل ضربة",
            baseDamage = 42f, attackSpeed = 1.12f, critChance = 0.16f, critMultiplier = 1.75f,
            goldCost = 190, shardCost = 30, requiredLevel = 2,
            visualStyle = WeaponVisualStyle.SHADOW_BLADE, bladeHex = 0xFF3E2961, glowHex = 0xFFA855F7
        ),
        WeaponDef(
            id = "void_whisper_blade",
            category = WeaponCategory.SHADOW_WEAPONS,
            rarity = ItemRarity.EPIC,
            nameEn = "Void Whisper Blade",
            nameAr = "نصل همس الفراغ",
            descEn = "Its edge hums with the pulse of the imprisoned Shadow Core.",
            descAr = "يهتز نصله بنبض نواة الظل المحبوسة.",
            specialEn = "Shadow Strike +20% damage",
            specialAr = "+20% ضرر ضربة الظل",
            baseDamage = 54f, attackSpeed = 1.18f, critChance = 0.21f, critMultiplier = 1.92f,
            goldCost = 320, shardCost = 48, requiredLevel = 3,
            visualStyle = WeaponVisualStyle.SHADOW_BLADE, bladeHex = 0xFF281940, glowHex = 0xFF9333EA
        ),
        WeaponDef(
            id = "lilith_eclipse_edge",
            category = WeaponCategory.SHADOW_WEAPONS,
            rarity = ItemRarity.LEGENDARY,
            nameEn = "Lilith's Dark Conduit",
            nameAr = "نصل ليليث المظلم",
            descEn = "Channeling mirror sorcery that doubles shadow slash echoes.",
            descAr = "نصل سحري يعكس صدى الضربات ويقوي نسخة الظل.",
            specialEn = "Empowers Shadow Clone echo",
            specialAr = "يضاعف قوة نسخة الظل",
            baseDamage = 64f, attackSpeed = 1.22f, critChance = 0.25f, critMultiplier = 2.10f,
            goldCost = 490, shardCost = 65, requiredLevel = 4,
            requiredBossId = "boss_lilith", requiredBossLabelEn = "Defeat Lilith (Ch 4)", requiredBossLabelAr = "اهزم ليليث (الفصل 4)",
            visualStyle = WeaponVisualStyle.SHADOW_BLADE, bladeHex = 0xFF4C1D95, glowHex = 0xFFE879F9
        ),

        // Legendary Weapons
        WeaponDef(
            id = "dragonfang_greatsword",
            category = WeaponCategory.LEGENDARY_WEAPONS,
            rarity = ItemRarity.LEGENDARY,
            nameEn = "Dragonfang Slayer",
            nameAr = "قاتل التنانين",
            descEn = "Quenched in eclipse flame harvested from the Shadow Dragon.",
            descAr = "نصل مصقول بنار الكسوف المستخلصة من تنين الظلال.",
            specialEn = "Ignites targets with dark flame",
            specialAr = "يشعل الأعداء بنار الظل",
            baseDamage = 78f, attackSpeed = 1.00f, critChance = 0.24f, critMultiplier = 2.25f,
            goldCost = 620, shardCost = 85, requiredLevel = 5,
            requiredBossId = "boss_shadow_dragon", requiredBossLabelEn = "Slay Shadow Dragon (Ch 7)", requiredBossLabelAr = "اهزم تنين الظلال (الفصل 7)",
            visualStyle = WeaponVisualStyle.ECLIPSE_RELIC, bladeHex = 0xFF2B1C1E, glowHex = 0xFFFF6B35
        ),
        WeaponDef(
            id = "darius_eclipse_crownblade",
            category = WeaponCategory.LEGENDARY_WEAPONS,
            rarity = ItemRarity.MYTHIC,
            nameEn = "Eclipse Throne Blade",
            nameAr = "سيف عرش الكسوف",
            descEn = "The royal blade forged for King Darius himself.",
            descAr = "السيف الملكي الذي صُنع خصيصاً للملك داريوس.",
            specialEn = "Royal cleave & lifesteal pulse",
            specialAr = "ضربة ملكية واستعادة حياة",
            baseDamage = 90f, attackSpeed = 1.06f, critChance = 0.28f, critMultiplier = 2.35f,
            goldCost = 800, shardCost = 110, requiredLevel = 6,
            requiredBossId = "boss_darius", requiredBossLabelEn = "Defeat Darius (Ch 8)", requiredBossLabelAr = "اهزم داريوس (الفصل 8)",
            visualStyle = WeaponVisualStyle.ECLIPSE_RELIC, bladeHex = 0xFFE6B64B, glowHex = 0xFF9D6BFF
        ),
        WeaponDef(
            id = "lord_of_shadow_sovereign",
            category = WeaponCategory.LEGENDARY_WEAPONS,
            rarity = ItemRarity.MYTHIC,
            nameEn = "Sovereign of Shadow",
            nameAr = "سيف سيد الظلال الأبدي",
            descEn = "Awakened only by the true heir bonded with the Shadow Core.",
            descAr = "لا يستيقظ إلا بيد الوريث الحقيقي المرتبط بنواة الظل.",
            specialEn = "Unleashes Shadow Explosion",
            specialAr = "يطلق انفجار الظل المدمر",
            baseDamage = 108f, attackSpeed = 1.18f, critChance = 0.36f, critMultiplier = 2.50f,
            goldCost = 999, shardCost = 150, requiredLevel = 7,
            requiredBossId = "shadow_core_absorbed", requiredBossLabelEn = "Absorb Shadow Core (Ch 9)", requiredBossLabelAr = "امتص نواة الظل (الفصل 9)",
            visualStyle = WeaponVisualStyle.ECLIPSE_RELIC, bladeHex = 0xFF1F1033, glowHex = 0xFFF5D06F
        ),

        // Special Weapons
        WeaponDef(
            id = "citadel_warhammer",
            category = WeaponCategory.SPECIAL_WEAPONS,
            rarity = ItemRarity.EPIC,
            nameEn = "Warhammer of Chains",
            nameAr = "مطرقة السلاسل الحربية",
            descEn = "Colossal iron hammer built to shatter armored royal knights.",
            descAr = "مطرقة حديدية ضخمة تحطم دروع الفرسان الملكيين.",
            specialEn = "Crushes enemy guard posture",
            specialAr = "تكسر صد الأعداء بسهولة",
            baseDamage = 68f, attackSpeed = 0.78f, critChance = 0.14f, critMultiplier = 2.15f,
            goldCost = 360, shardCost = 40, requiredLevel = 3,
            visualStyle = WeaponVisualStyle.WARHAMMER, bladeHex = 0xFF5A5D66, glowHex = 0xFFF59E0B
        ),
        WeaponDef(
            id = "ancient_temple_halberd",
            category = WeaponCategory.SPECIAL_WEAPONS,
            rarity = ItemRarity.EPIC,
            nameEn = "Temple Relic Blade",
            nameAr = "نصل المعبد القديم",
            descEn = "Sealed beneath the bloodline altar to test the eclipse heir.",
            descAr = "سلاح مختوم أسفل مذبح السلالة لاختبار وريث الكسوف.",
            specialEn = "Extended strike reach +20%",
            specialAr = "مدى ضربة أطول +20%",
            baseDamage = 60f, attackSpeed = 1.02f, critChance = 0.20f, critMultiplier = 1.90f,
            goldCost = 410, shardCost = 50, requiredLevel = 4,
            requiredBossId = "boss_ancient_shadow_guardian", requiredBossLabelEn = "Defeat Temple Guardian (Ch 6)", requiredBossLabelAr = "اهزم حارس المعبد (الفصل 6)",
            visualStyle = WeaponVisualStyle.SHADOW_BLADE, bladeHex = 0xFFC9A44C, glowHex = 0xFF22D3EE
        ),
        WeaponDef(
            id = "crimson_oath_katana",
            category = WeaponCategory.SPECIAL_WEAPONS,
            rarity = ItemRarity.LEGENDARY,
            nameEn = "Crimson Oath Blade",
            nameAr = "نصل العهد القرمزي",
            descEn = "Swift curved steel stained by the siege of the Blood Gate.",
            descAr = "فولاذ منحني سريع مخضب بحصار بوابة الدم.",
            specialEn = "Bleed crit chains on combos",
            specialAr = "سلسلة ضربات حرجة متتابعة",
            baseDamage = 70f, attackSpeed = 1.28f, critChance = 0.30f, critMultiplier = 2.18f,
            goldCost = 520, shardCost = 70, requiredLevel = 5,
            requiredBossId = "boss_royal_general", requiredBossLabelEn = "Defeat Royal General (Ch 7)", requiredBossLabelAr = "اهزم القائد العام (الفصل 7)",
            visualStyle = WeaponVisualStyle.LONG_SWORD, bladeHex = 0xFFDC2626, glowHex = 0xFFFCA5A5
        )
    )

    val inventoryItems: List<InventoryItemDef> = listOf(
        InventoryItemDef(
            id = "prison_key", nameEn = "Medieval Prison Key", nameAr = "مفتاح السجن الملكي",
            descEn = "Dark forged steel key taken from the cell guard. Unlocks the dungeon bars.",
            descAr = "مفتاح حديدي أثري داكن أُخذ من حارس الزنزانة. يفتح بوابات السجن.",
            rarity = ItemRarity.RARE, iconKey = "key", isQuestItem = true
        ),
        InventoryItemDef(
            id = "royal_decree", nameEn = "Sealed Royal Decree", nameAr = "المرسوم الملكي المختوم",
            descEn = "Signed by King Darius before the Blood Gate disaster.",
            descAr = "وقّعه الملك داريوس قبل كارثة بوابة الدم بيوم كامل.",
            rarity = ItemRarity.EPIC, iconKey = "scroll", isQuestItem = true
        ),
        InventoryItemDef(
            id = "health_potion", nameEn = "Crimson Health Potion", nameAr = "جرعة الشفاء القرمزية",
            descEn = "Restores 45 HP during dark encounters.",
            descAr = "تستعيد 45 نقطة حياة أثناء المعارك.",
            rarity = ItemRarity.COMMON, iconKey = "potion"
        ),
        InventoryItemDef(
            id = "energy_potion", nameEn = "Shadow Energy Flask", nameAr = "قارورة طاقة الظل",
            descEn = "Replenishes 60 Shadow Energy for dashing and Shadow Strike.",
            descAr = "تستعيد 60 من طاقة الظل للاندفاع والضربات السحرية.",
            rarity = ItemRarity.RARE, iconKey = "energy_potion"
        ),
        InventoryItemDef(
            id = "shadow_cloak", nameEn = "Eclipse Shadow Cloak", nameAr = "عباءة ظل الكسوف",
            descEn = "Conceals Adam inside dim corridors and weakens enemy detection.",
            descAr = "تُخفي آدم في الظلال وتقلل كشف الحراس له.",
            rarity = ItemRarity.LEGENDARY, iconKey = "cloak", isQuestItem = true
        ),
        InventoryItemDef(
            id = "dragon_scale", nameEn = "Shadow Dragon Scale", nameAr = "حرشفة تنين الظلال",
            descEn = "Trophy scale radiant with ancient eclipse heat.",
            descAr = "حرشفة أسطورية تشع بحرارة الكسوف القديمة.",
            rarity = ItemRarity.MYTHIC, iconKey = "shard", isQuestItem = true
        ),
        InventoryItemDef(
            id = "shadow_core_relic", nameEn = "Fragment of Shadow Core", nameAr = "شظية نواة الظل",
            descEn = "Bound artifact pulsing in harmony with Adam's bloodline.",
            descAr = "أثر مرتبط بنبض سلالة آدم الملكية.",
            rarity = ItemRarity.MYTHIC, iconKey = "legendary", isQuestItem = true
        )
    )

    fun byId(id: String): WeaponDef = weapons.firstOrNull { it.id == id } ?: weapons.first()

    fun isUnlocked(weapon: WeaponDef, playerLevel: Int, defeatedBossIds: Set<String>, shadowCoreAbsorbed: Boolean): Boolean {
        val bossOk = when (val req = weapon.requiredBossId) {
            null -> true
            "shadow_core_absorbed" -> shadowCoreAbsorbed
            else -> req in defeatedBossIds
        }
        return bossOk && playerLevel >= weapon.requiredLevel
    }

    fun statsFor(weapon: WeaponDef, upgradeLevel: Int): ComputedWeaponStats {
        val lvl = upgradeLevel.coerceIn(0, MAX_UPGRADE_LEVEL)
        return ComputedWeaponStats(
            damage = weapon.baseDamage * (1f + lvl * 0.14f),
            attackSpeed = weapon.attackSpeed * (1f + lvl * 0.04f),
            critChance = (weapon.critChance + lvl * 0.025f).coerceAtMost(0.65f),
            critMultiplier = weapon.critMultiplier + lvl * 0.08f,
            upgradeLevel = lvl
        )
    }

    fun upgradeCost(weapon: WeaponDef, currentLevel: Int): UpgradeCost? {
        if (currentLevel >= MAX_UPGRADE_LEVEL) return null
        val mult = currentLevel + 1
        return UpgradeCost(
            gold = (70 + weapon.goldCost / 4) * mult,
            shards = (8 + weapon.shardCost / 5) * mult
        )
    }
}

enum class EquipmentCategory(val labelEn: String, val labelAr: String) {
    AXES("Axes", "الفؤوس"),
    SHIELDS("Shields", "الدروع"),
    ARMOR("Armor", "العتاد")
}

data class EquipmentDef(
    val id: String,
    val category: EquipmentCategory,
    val rarity: ItemRarity,
    val nameEn: String,
    val nameAr: String,
    val descEn: String,
    val descAr: String,
    val specialEn: String,
    val specialAr: String,
    val damageBonus: Float = 0f,
    val defenseBonus: Float = 0f,
    val hpBonus: Float = 0f,
    val speedFactor: Float = 1.0f,
    val goldCost: Int,
    val shardCost: Int,
    val requiredLevel: Int = 1,
    val primaryHex: Long,
    val glowHex: Long,
    val emblemIndex: Int = 0
) {
    fun name(language: GameLanguage): String = if (language == GameLanguage.AR) nameAr else nameEn
    fun description(language: GameLanguage): String = if (language == GameLanguage.AR) descAr else descEn
    fun special(language: GameLanguage): String = if (language == GameLanguage.AR) specialAr else specialEn
}

object EquipmentCatalog {
    const val STARTER_SHIELD_ID = "wood_buckler"
    const val STARTER_ARMOR_ID = "prisoner_garb"

    val items: List<EquipmentDef> = listOf(
        // 6 Battle Axes
        EquipmentDef("axe_iron_hatchet", EquipmentCategory.AXES, ItemRarity.COMMON, "Iron Hatchet", "فأس الحديد", "Heavy dungeon iron axe forged for breaking shields.", "فأس حديدية ثقيلة لتحطيم الدروع.", "+8 DMG vs Armored", "+8 ضرر ضد المدرعين", damageBonus = 14f, speedFactor = 0.92f, goldCost = 130, shardCost = 8, primaryHex = 0xFF94A3B8, glowHex = 0xFF64748B, emblemIndex = 0),
        EquipmentDef("axe_blood_cleaver", EquipmentCategory.AXES, ItemRarity.UNCOMMON, "Blood Cleaver", "ساطور الدم", "Notched twin-edge cleaver used by gate guards.", "فأس مزدوجة الحافة يستخدمها حراس البوابة.", "Cleaving arc", "ضربة كاسحة", damageBonus = 22f, speedFactor = 0.88f, goldCost = 195, shardCost = 14, requiredLevel = 2, primaryHex = 0xFF9CA3AF, glowHex = 0xFF10B981, emblemIndex = 1),
        EquipmentDef("axe_frost_reaver", EquipmentCategory.AXES, ItemRarity.RARE, "Frost Reaver", "حاصد الصقيع", "Tempered on the northern battlements of Frost Bridge.", "فأس مصقولة في برد جسر الصقيع.", "Chills struck foes", "تبطئ الأعداء", damageBonus = 30f, speedFactor = 0.90f, goldCost = 280, shardCost = 24, requiredLevel = 2, primaryHex = 0xFFCBD5E1, glowHex = 0xFF3B82F6, emblemIndex = 2),
        EquipmentDef("axe_shadow_executioner", EquipmentCategory.AXES, ItemRarity.EPIC, "Shadow Executioner", "فأس جلاد الظل", "Obsidian crescent pulsing with dark eclipse runes.", "هلال من الأوبسيديان ينبض برونز الكسوف.", "Heavy stagger burst", "صدمة عنيفة", damageBonus = 40f, speedFactor = 0.86f, goldCost = 390, shardCost = 36, requiredLevel = 3, primaryHex = 0xFF4C1D95, glowHex = 0xFFA855F7, emblemIndex = 3),
        EquipmentDef("axe_dragonbone", EquipmentCategory.AXES, ItemRarity.LEGENDARY, "Dragonbone Greataxe", "فأس عظم التنين", "Carved from an ancient scorched wyrm jaw.", "منحوتة من عظم تنين قديم.", "Ignites heavy strikes", "حرق بالضربات الثقيلة", damageBonus = 52f, speedFactor = 0.84f, goldCost = 540, shardCost = 58, requiredLevel = 4, primaryHex = 0xFF451A03, glowHex = 0xFFF59E0B, emblemIndex = 4),
        EquipmentDef("axe_royal_sovereign", EquipmentCategory.AXES, ItemRarity.ROYAL, "Royal Eclipse Axe", "فأس الكسوف الملكي", "Gilded royal halberd-axe borne by the high throne.", "فأس العرش الملكي المزينة بالذهب والدم.", "Royal armor shatter", "تحطيم الدروع الملكي", damageBonus = 62f, speedFactor = 0.92f, goldCost = 680, shardCost = 75, requiredLevel = 5, primaryHex = 0xFFB91C1C, glowHex = 0xFFF4D58A, emblemIndex = 5),

        // 8 Shields
        EquipmentDef(STARTER_SHIELD_ID, EquipmentCategory.SHIELDS, ItemRarity.COMMON, "Wooden Buckler", "ترس خشبي", "Battered cell wood reinforced with rusted iron bands.", "ترس خشبي قديم مقوّى بأربطة حديدية.", "Basic parry guard", "صد أساسي", defenseBonus = 8f, goldCost = 0, shardCost = 0, primaryHex = 0xFF78350F, glowHex = 0xFF9CA3AF, emblemIndex = 0),
        EquipmentDef("shield_iron_guard", EquipmentCategory.SHIELDS, ItemRarity.UNCOMMON, "Iron Guard Shield", "ترس الحارس الحديدي", "Standard kite shield issued to dungeon patrols.", "ترس حديدي متوازن لدوريات السجن.", "+10% parry window", "+10% نافذة الصد", defenseBonus = 14f, hpBonus = 10f, goldCost = 120, shardCost = 6, primaryHex = 0xFF64748B, glowHex = 0xFF34D399, emblemIndex = 1),
        EquipmentDef("shield_knight_tower", EquipmentCategory.SHIELDS, ItemRarity.RARE, "Knight's Tower Shield", "ترس الفارس البرجي", "Tall emblazoned steel shield forged for siege lines.", "ترس فولاذي طويل لحصار القلاع.", "Reduces heavy knocks", "يقلل الارتداد", defenseBonus = 22f, hpBonus = 18f, goldCost = 200, shardCost = 14, requiredLevel = 2, primaryHex = 0xFF94A3B8, glowHex = 0xFF60A5FA, emblemIndex = 2),
        EquipmentDef("shield_lion_king", EquipmentCategory.SHIELDS, ItemRarity.RARE, "King's Lion Shield", "درع الملك", "Royal bronze lion crest gleaming over blued steel.", "شعار الأسد الملكي البرونزي على الفولاذ الأزرق.", "+28 DEF • Counter boost", "دفاع +28 وهجوم مضاد", defenseBonus = 28f, hpBonus = 20f, goldCost = 180, shardCost = 12, requiredLevel = 2, primaryHex = 0xFFD97706, glowHex = 0xFF60A5FA, emblemIndex = 3),
        EquipmentDef("shield_amethyst_ward", EquipmentCategory.SHIELDS, ItemRarity.EPIC, "Amethyst Ward", "درع الجمشت", "Arcane crystal barrier woven into dark filigree.", "حاجز بلوري بنفسجي محاط بنقوش قوطية.", "Absorbs shadow hits", "يمتص ضرر الظل", defenseBonus = 34f, hpBonus = 26f, goldCost = 310, shardCost = 28, requiredLevel = 3, primaryHex = 0xFF581C87, glowHex = 0xFFA855F7, emblemIndex = 4),
        EquipmentDef("shield_eclipse_aegis", EquipmentCategory.SHIELDS, ItemRarity.LEGENDARY, "Eclipse Aegis", "إيجيس الكسوف", "Forged beneath the darkened sun to repel dragon fire.", "صُنع تحت الكسوف لرد نار التنين.", "High fire & crit resist", "مقاومة النار والحرجة", defenseBonus = 44f, hpBonus = 36f, goldCost = 470, shardCost = 48, requiredLevel = 4, primaryHex = 0xFF1E1B4B, glowHex = 0xFFF4D58A, emblemIndex = 5),
        EquipmentDef("shield_shadow_mirror", EquipmentCategory.SHIELDS, ItemRarity.MYTHIC, "Shadow Mirror Shield", "درع مرآة الظل", "Reflects whispers of dark magic back at the caster.", "يعكس سحر الظلام نحو المهاجم.", "Reflects 15% dmg", "يعكس 15% ضرر", defenseBonus = 52f, hpBonus = 44f, goldCost = 620, shardCost = 68, requiredLevel = 5, primaryHex = 0xFF3B0764, glowHex = 0xFFE879F9, emblemIndex = 6),
        EquipmentDef("shield_blood_crown", EquipmentCategory.SHIELDS, ItemRarity.ROYAL, "Blood Crown Aegis", "درع التاج القرمزي", "King Darius' ceremonial shield inlaid with crimson gold.", "درع الملك داريوس المرصع بالقرمزي والذهب.", "Supreme royal defense", "أقصى دفاع ملكي", defenseBonus = 60f, hpBonus = 55f, goldCost = 760, shardCost = 90, requiredLevel = 6, primaryHex = 0xFF991B1B, glowHex = 0xFFF4D58A, emblemIndex = 7),

        // 8 Armor Sets
        EquipmentDef(STARTER_ARMOR_ID, EquipmentCategory.ARMOR, ItemRarity.COMMON, "Prisoner's Garb", "رداء السجين", "Torn linen and weathered leather from the dungeon cells.", "كتان ممزق وجلد بالٍ من زنزانات السجن.", "Full mobility", "خفة حركة كاملة", defenseBonus = 6f, goldCost = 0, shardCost = 0, primaryHex = 0xFF57534E, glowHex = 0xFF9CA3AF, emblemIndex = 0),
        EquipmentDef("armor_leather_scout", EquipmentCategory.ARMOR, ItemRarity.UNCOMMON, "Shadow Scout Leather", "درع الكشاف الجلدي", "Supple boiled leather quiet enough for night infiltration.", "جلد معالج صامت للتسلل الليلي.", "Stealth noise -15%", "تقليل الضوضاء 15%", defenseBonus = 13f, hpBonus = 15f, speedFactor = 1.05f, goldCost = 140, shardCost = 10, primaryHex = 0xFF3F3F46, glowHex = 0xFF34D399, emblemIndex = 1),
        EquipmentDef("armor_chain_warden", EquipmentCategory.ARMOR, ItemRarity.RARE, "Warden's Chainmail", "درع السلاسل الحديدي", "Interlocking blackened steel rings worn by elites.", "حلقات فولاذ أسود متشابكة للحراس النخبة.", "Balanced poise", "ثبات متوازن", defenseBonus = 20f, hpBonus = 25f, goldCost = 230, shardCost = 18, requiredLevel = 2, primaryHex = 0xFF64748B, glowHex = 0xFF60A5FA, emblemIndex = 2),
        EquipmentDef("armor_knight_plate", EquipmentCategory.ARMOR, ItemRarity.RARE, "Citadel Knight Plate", "درع فارس القلعة", "Engraved gothic breastplate with pauldrons.", "درع صدر قوطي منقوش مع واقيات كتف.", "Heavy blow guard", "حماية من الضربات الثقيلة", defenseBonus = 28f, hpBonus = 34f, goldCost = 310, shardCost = 24, requiredLevel = 2, primaryHex = 0xFF94A3B8, glowHex = 0xFF60A5FA, emblemIndex = 3),
        EquipmentDef("armor_violet_raiment", EquipmentCategory.ARMOR, ItemRarity.EPIC, "Amethyst Shadow Mantle", "عباءة الظل البنفسجي", "Flowing arcane mantle edged in violet embroidery.", "عباءة سحرية مطرزة بالبنفسجي.", "+Energy regen", "تسريع طاقة الظل", defenseBonus = 36f, hpBonus = 44f, speedFactor = 1.04f, goldCost = 420, shardCost = 38, requiredLevel = 3, primaryHex = 0xFF4C1D95, glowHex = 0xFFA855F7, emblemIndex = 4),
        EquipmentDef("armor_dragonscale", EquipmentCategory.ARMOR, ItemRarity.LEGENDARY, "Dragonscale Cuirass", "درع حراشف التنين", "Layered eclipse scales immune to cinder strikes.", "حراشف الكسوف المصفوفة المقاومة للهب.", "Scorched guard", "مقاومة النيران", defenseBonus = 46f, hpBonus = 60f, goldCost = 580, shardCost = 58, requiredLevel = 4, primaryHex = 0xFF3F1D1D, glowHex = 0xFFF59E0B, emblemIndex = 5),
        EquipmentDef("armor_void_sovereign", EquipmentCategory.ARMOR, ItemRarity.MYTHIC, "Void Sovereign Plate", "درع حاكم الفراغ", "Weightless dark matter armor humming with shadow energy.", "درع فراغي خفيف ينبض بطاقة الظل.", "Shadow damage -25%", "تقليل ضرر الظل 25%", defenseBonus = 56f, hpBonus = 75f, speedFactor = 1.06f, goldCost = 720, shardCost = 78, requiredLevel = 5, primaryHex = 0xFF2E1065, glowHex = 0xFFE879F9, emblemIndex = 6),
        EquipmentDef("armor_royal_eclipse", EquipmentCategory.ARMOR, ItemRarity.ROYAL, "Royal Eclipse Regalia", "زي الكسوف الملكي", "Crimson velvet and gilded plate worthy of the true heir.", "مخمل قرمزي وصفائح مذهبة للوريث الحقيقي.", "All-stats royal aura", "هالة ملكية شاملة", defenseBonus = 68f, hpBonus = 95f, speedFactor = 1.08f, goldCost = 880, shardCost = 105, requiredLevel = 6, primaryHex = 0xFF7F1D1D, glowHex = 0xFFF4D58A, emblemIndex = 7)
    )

    fun byId(id: String): EquipmentDef? = items.firstOrNull { it.id == id }
    fun byCategory(category: EquipmentCategory): List<EquipmentDef> = items.filter { it.category == category }
    fun isOwned(id: String, purchased: Set<String>): Boolean =
        id == STARTER_SHIELD_ID || id == STARTER_ARMOR_ID || id in purchased
}


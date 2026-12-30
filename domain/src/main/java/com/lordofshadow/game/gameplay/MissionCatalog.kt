package com.lordofshadow.game.gameplay

import com.lordofshadow.core.common.GameLanguage

data class MissionDef(
    val id: String,
    val region: GameRegion,
    val orderInChapter: Int,
    val titleEn: String,
    val titleAr: String,
    val objectiveEn: String,
    val objectiveAr: String,
    val isOptionalSideQuest: Boolean = false,
    val rewardGold: Int = 55,
    val rewardShards: Int = 8,
    val rewardXp: Int = 60
) {
    fun title(language: GameLanguage): String = if (language == GameLanguage.AR) titleAr else titleEn
    fun objective(language: GameLanguage): String = if (language == GameLanguage.AR) objectiveAr else objectiveEn
}

/**
 * Multi-mission progression system expanding all 9 main story chapters plus side zones
 * so the campaign unfolds meaningfully without ending too early.
 */
object MissionCatalog {
    val allMissions: List<MissionDef> = listOf(
        // Ch 1: The Prisoner
        MissionDef("ch1_m1_escape", GameRegion.PRISON, 1, "Cell Break", "كسر الزنزانة", "Survive Darius's visit and steal the guard's key", "انجُ من زيارة داريوس وانتزع مفتاح الحارس"),
        MissionDef("ch1_m2_decree", GameRegion.PRISON, 2, "Forgotten Evidence", "الدليل المختوم", "Find the royal decree inside the lower cell wing", "اعثر على المرسوم الملكي داخل الجناح السفلي", isOptionalSideQuest = true, rewardGold = 70, rewardShards = 12),
        MissionDef("ch1_m2b_shackle", GameRegion.PRISON, 3, "Broken Shackles", "القيود المحطمة", "Recover the eclipse metal shard left beneath the cell floor", "استعد شظية معدن الكسوف أسفل أرضية الزنزانة", isOptionalSideQuest = true, rewardGold = 65, rewardShards = 14),
        MissionDef("ch1_m3_key", GameRegion.PRISON, 4, "Dungeon Key", "مفتاح السجن", "Recover the Prison Key from the north patrol alcove", "استعد مفتاح السجن من الرواق الشمالي"),
        MissionDef("ch1_m4_commander", GameRegion.PRISON, 5, "The Prison Commander", "قائد السجن", "Defeat the Prison Commander to escape the dungeon", "اهزم قائد السجن واهرب عبر البوابة الشرقية", rewardGold = 150, rewardShards = 20, rewardXp = 140),

        // Ch 2: The Forgotten World
        MissionDef("ch2_m1_shrines", GameRegion.SHROUDED_FOREST, 1, "Forest Shrines", "أضرحة الغابة", "Awaken all three ancient shadow shrines", "أيقظ أضرحة غابة الظل الثلاثة"),
        MissionDef("ch2_m2_village", GameRegion.SHROUDED_FOREST, 2, "Forgotten Village", "القرية المنسية", "Scout survivors and records in the abandoned village", "استكشف الناجين والسجلات في القرية المنسية", isOptionalSideQuest = true, rewardGold = 90, rewardShards = 15),
        MissionDef("ch2_m2b_whisper", GameRegion.SHROUDED_FOREST, 3, "Mother's Echo", "صدى الأم", "Follow the violet lanterns to uncover your mother's warning", "اتبع الفوانيس البنفسجية لكشف وصية والدة آدم", isOptionalSideQuest = true, rewardGold = 105, rewardShards = 18),
        MissionDef("ch2_m3_guardian", GameRegion.SHROUDED_FOREST, 4, "The Forest Guardian", "حارس الغابة", "Slay the Antler Wraith guarding the eastern trail", "اهزم حارس الغابة لفتح الطريق نحو القلعة المدمرة", rewardGold = 180, rewardShards = 25, rewardXp = 160),

        // Ch 3: The Betrayer (Kael)
        MissionDef("ch3_m1_fortress", GameRegion.FROST_BRIDGE, 1, "Ruined Fortress", "القلعة المدمرة", "Breach the frozen battlements held by royal knights", "اخترق أسوار القلعة المتجمدة وحراسها"),
        MissionDef("ch3_m2_truth", GameRegion.FROST_BRIDGE, 2, "Kael's Betrayal", "خيانة كايل", "Uncover why Kael sided with King Darius", "اكشف حقيقة انحياز كايل إلى داريوس", isOptionalSideQuest = true),
        MissionDef("ch3_m2b_oath", GameRegion.FROST_BRIDGE, 3, "Frost Oath", "قسم الجليد", "Break the royal captains defending the central arch", "اكسر القادة الملكيين الذين يحمون القوس الأوسط", isOptionalSideQuest = true, rewardGold = 140, rewardShards = 22),
        MissionDef("ch3_m3_kael", GameRegion.FROST_BRIDGE, 4, "Duel with Kael", "مبارزة كايل", "Defeat Kael — The Royal Heir to unlock Shadow Dash", "اهزم كايل لفتح قدرة اندفاع الظل", rewardGold = 210, rewardShards = 30, rewardXp = 180),

        // Ch 4: The Dark Sister (Lilith)
        MissionDef("ch4_m1_tower", GameRegion.ROAD_OF_BANNERS, 1, "Tower of Dark Magic", "برج السحر المظلم", "Survive the storm ambush and dark mages", "تجاوز كمين العاصفة وسحرة الظلام"),
        MissionDef("ch4_m2_relics", GameRegion.ROAD_OF_BANNERS, 2, "Lilith's Experiments", "تجارب ليليث", "Destroy the shadow conduits feeding the tower", "حطم قنوات الظل التي تغذي البرج", isOptionalSideQuest = true),
        MissionDef("ch4_m2b_mirrors", GameRegion.ROAD_OF_BANNERS, 3, "Shattered Mirrors", "المرايا المحطمة", "Unmask the mirror clones haunting the banner road", "اكشف نسخ المرايا التي تطارد طريق الرايات", isOptionalSideQuest = true, rewardGold = 155, rewardShards = 26),
        MissionDef("ch4_m3_lilith", GameRegion.ROAD_OF_BANNERS, 4, "The Dark Sister", "الأخت المظلمة", "Defeat Lilith to unlock Shadow Clone", "اهزم ليليث لفتح قدرة نسخة الظل", rewardGold = 230, rewardShards = 35, rewardXp = 200),

        // Ch 5: The Lost Sister (Seraphina)
        MissionDef("ch5_m1_palace", GameRegion.ROYAL_SIEGE, 1, "Phantom Palace", "قصر الطيف", "Infiltrate the royal colonnade past palace knights", "تسلل عبر أروقة قصر الطيف وتجاوز فرسانه"),
        MissionDef("ch5_m2_stealth", GameRegion.ROYAL_SIEGE, 2, "Silent Passage", "الممر الصامت", "Reach the outer court without falling to marksmen", "اعبر الساحة الخارجية دون السقوط أمام الرماة", isOptionalSideQuest = true),
        MissionDef("ch5_m2b_fountain", GameRegion.ROYAL_SIEGE, 3, "Fountain of Oaths", "نافورة العهود", "Read the royal family crest beside the silver fountain", "تأمل شعار العائلة الملكية بجوار النافورة الفضية", isOptionalSideQuest = true, rewardGold = 165, rewardShards = 28),
        MissionDef("ch5_m3_seraphina", GameRegion.ROYAL_SIEGE, 4, "The Lost Sister", "الأخت المفقودة", "Defeat Seraphina to unlock Phantom Speed", "اهزم سيرافينا لفتح سرعة الطيف", rewardGold = 250, rewardShards = 40, rewardXp = 220),

        // Ch 6: The Blood Secret
        MissionDef("ch6_m1_seals", GameRegion.CRYPT, 1, "Three Blood Seals", "أختام الدم الثلاثة", "Awaken Control, Restraint, and Sacrifice seals", "أيقظ أختام السيطرة وكبح النفس والتضحية"),
        MissionDef("ch6_m2_guardian", GameRegion.CRYPT, 2, "Ancient Shadow Guardian", "حارس الظل القديم", "Defeat the ancient temple guardian", "اهزم حارس المعبد القديم", rewardGold = 260, rewardShards = 45, rewardXp = 230),
        MissionDef("ch6_m2b_chronicle", GameRegion.CRYPT, 3, "Chronicle of the Eclipse", "سجل الكسوف", "Study the forgotten pact forged by the first Shadow King", "طالع العهد المنسي الذي صاغه ملك الظلال الأول", isOptionalSideQuest = true, rewardGold = 190, rewardShards = 34),
        MissionDef("ch6_m3_altar", GameRegion.CRYPT, 4, "The Blood Truth", "حقيقة الدم", "Claim the Shadow Cloak altar and learn your birthright", "استلم مذبح عباءة الظل واكشف سر ولادتك"),

        // Ch 7: The King's Army & Rare Shadow Dragon
        MissionDef("ch7_m1_camp", GameRegion.BLOOD_GATE, 1, "Royal Vanguard", "طليعة جيش الملك", "Break the royal formation guarding the Blood Gate", "اكسر تشكيلات الجيش الملكي على بوابة الدم"),
        MissionDef("ch7_m2_dragon", GameRegion.BLOOD_GATE, 2, "The Shadow Dragon", "تنين الظلال", "Slay the rare Shadow Dragon defending the capital", "اهزم تنين الظلال النادر الذي يحرس العاصمة", isOptionalSideQuest = true, rewardGold = 340, rewardShards = 60, rewardXp = 280),
        MissionDef("ch7_m2b_banners", GameRegion.BLOOD_GATE, 3, "Fall of the Crimson Wall", "سقوط السور القرمزي", "Raise your sword beyond the bloodstained gate arch", "اعبر قوس البوابة الملطخة بالدماء نحو قلعة الملك", isOptionalSideQuest = true, rewardGold = 220, rewardShards = 38),
        MissionDef("ch7_m3_general", GameRegion.BLOOD_GATE, 4, "The Royal General", "القائد الملكي العام", "Defeat the Royal General to storm Darius Castle", "اهزم القائد الملكي العام لدخول قلعة داريوس", rewardGold = 300, rewardShards = 50, rewardXp = 260),

        // Ch 8: The Shadow King
        MissionDef("ch8_m1_hall", GameRegion.ROYAL_THRONE, 1, "Royal Palace Guards", "حرس القصر الملكي", "Clear the colonnade inside Darius Castle", "طهّر أروقة قلعة داريوس من الحرس الملكي"),
        MissionDef("ch8_m2_secrets", GameRegion.ROYAL_THRONE, 2, "Hidden Chambers", "الغرف السرية", "Inspect the royal banners & throne dais clues", "تفحص الأسرار المخفية حول منصة العرش", isOptionalSideQuest = true),
        MissionDef("ch8_m2b_crown", GameRegion.ROYAL_THRONE, 3, "Shattered Crown", "التاج المحطم", "Confront Darius beneath the towering Eclipse Rose Window", "واجه داريوس تحت نافذة الكسوف العملاقة", isOptionalSideQuest = true, rewardGold = 280, rewardShards = 48),
        MissionDef("ch8_m3_darius", GameRegion.ROYAL_THRONE, 4, "King Darius", "الملك داريوس", "Defeat Darius — The Shadow King to unlock the Sanctuary", "اهزم الملك داريوس لفتح بوابة حرم نواة الظل", rewardGold = 450, rewardShards = 75, rewardXp = 360),

        // Ch 9: Lord of Shadow
        MissionDef("ch9_m1_descent", GameRegion.OATH_OF_FLAME, 1, "Sanctuary Descent", "النزول إلى الحرم", "Fight past the final guardians of the Shadow Core", "شق طريقك عبر الحراس الأخيرين لحرم نواة الظل"),
        MissionDef("ch9_m2_core", GameRegion.OATH_OF_FLAME, 2, "Shadow Absorption", "امتصاص نواة الظل", "Interact with the Shadow Core altar to transform", "اقترب من نواة الظل وامتصها للتحول النهائي"),
        MissionDef("ch9_m2b_eclipse", GameRegion.OATH_OF_FLAME, 3, "Beyond the Throne", "ما وراء العرش", "Hear the prophecy of the outer shadow realms", "استمع إلى نبوءة ممالك الظل البعيدة", isOptionalSideQuest = true, rewardGold = 360, rewardShards = 70),
        MissionDef("ch9_m3_ascension", GameRegion.OATH_OF_FLAME, 4, "Lord of Shadow", "سيد الظلال", "Awaken as the true Lord of Shadow", "استيقظ كـ سيد الظلال الحقيقي", rewardGold = 600, rewardShards = 120, rewardXp = 500),

        // Side Zones
        MissionDef("side_ash_patrol", GameRegion.CITY_OF_ASH, 1, "Ash Patrols", "دوريات الرماد", "Recover the forgotten village key and royal clue", "اعثر على مفتاح القرية المنسية والدليل الملكي", isOptionalSideQuest = true, rewardGold = 120, rewardShards = 20),
        MissionDef("side_mines_golem", GameRegion.DROWNED_MINES, 1, "Cavern Sentinel", "حارس الكهوف", "Outlast the Stone Golem and recover the sluice key", "تجاوز عملاق الحجر واستعد مفتاح السد", isOptionalSideQuest = true, rewardGold = 135, rewardShards = 24)
    )

    fun missionsFor(region: GameRegion): List<MissionDef> =
        allMissions.filter { it.region == region }.sortedBy { it.orderInChapter }

    fun storyChapterOrder(): List<GameRegion> = listOf(
        GameRegion.PRISON,
        GameRegion.SHROUDED_FOREST,
        GameRegion.FROST_BRIDGE,
        GameRegion.ROAD_OF_BANNERS,
        GameRegion.ROYAL_SIEGE,
        GameRegion.CRYPT,
        GameRegion.BLOOD_GATE,
        GameRegion.ROYAL_THRONE,
        GameRegion.OATH_OF_FLAME
    )

    fun prerequisiteChapter(region: GameRegion): GameRegion? = when (region) {
        GameRegion.PRISON -> null
        GameRegion.SHROUDED_FOREST -> GameRegion.PRISON
        GameRegion.FROST_BRIDGE -> GameRegion.SHROUDED_FOREST
        GameRegion.ROAD_OF_BANNERS -> GameRegion.FROST_BRIDGE
        GameRegion.ROYAL_SIEGE -> GameRegion.ROAD_OF_BANNERS
        GameRegion.CRYPT -> GameRegion.ROYAL_SIEGE
        GameRegion.BLOOD_GATE -> GameRegion.CRYPT
        GameRegion.ROYAL_THRONE -> GameRegion.BLOOD_GATE
        GameRegion.OATH_OF_FLAME -> GameRegion.ROYAL_THRONE
        GameRegion.CITY_OF_ASH -> GameRegion.PRISON
        GameRegion.DROWNED_MINES -> GameRegion.SHROUDED_FOREST
    }

    fun isChapterUnlocked(region: GameRegion, unlockedStages: Set<String>): Boolean {
        if (region == GameRegion.PRISON) return true
        return region.name in unlockedStages
    }
}

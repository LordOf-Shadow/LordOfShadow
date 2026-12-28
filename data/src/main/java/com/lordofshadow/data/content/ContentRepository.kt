package com.lordofshadow.data.content

import com.lordofshadow.game.gameplay.AudioCue

data class CampaignChapter(
    val number: Int,
    val titleEn: String,
    val titleAr: String,
    val locationEn: String,
    val locationAr: String,
    val conflictEn: String,
    val conflictAr: String,
    val targetMinutes: Int,
    val ambientCue: AudioCue,
    val musicCue: AudioCue,
    val playable: Boolean = false
)

data class CharacterProfile(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val roleEn: String,
    val roleAr: String,
    val powerEn: String,
    val powerAr: String,
    val playableInSlice: Boolean = false
)

data class AbilityRecord(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val summaryEn: String,
    val summaryAr: String,
    val unlockedInSlice: Boolean
)

object ContentRepository {
    val chapters: List<CampaignChapter> = listOf(
        CampaignChapter(
            1, "The Black Prison", "السجن الأسود",
            "Stone cells, fog, torchlight", "زنزانات حجرية، ضباب، مشاعل متقطعة",
            "Break the seals, defeat Warden of Chains, and escape", "كسر الأختام، هزيمة سجّان السلاسل، والهروب",
            14, AudioCue.AMBIENT_PRISON_DRONE, AudioCue.PRISON_MUSIC, playable = true
        ),
        CampaignChapter(
            2, "The City of Ash", "مدينة الرماد",
            "Dense streets, heavy rain, puddles", "أسواق حجرية، مطر غزير، أسطح ضيقة",
            "Rescue Layan from a royal patrol", "إنقاذ ليان من دورية ملكية",
            13, AudioCue.AMBIENT_RAIN_STORM, AudioCue.ESCAPE_MUSIC
        ),
        CampaignChapter(
            3, "The Blood Gate", "بوابة الدم",
            "Fortress bridge, thunder", "جسر حصين، رعد وعاصفة",
            "Break through royal guards", "اختراق حراس القصر الملكي",
            12, AudioCue.AMBIENT_RAIN_STORM, AudioCue.COMBAT_MUSIC
        ),
        CampaignChapter(
            4, "A Brother's Verdict", "حكم الأخ",
            "Glacier bridge, snow", "جسر جليدي، رياح وثلوج كثيفة",
            "Duel Kael, the frostbound brother", "مبارزة كايل الأخ المتجمد",
            14, AudioCue.AMBIENT_FROZEN_WIND, AudioCue.BOSS_MUSIC
        ),
        CampaignChapter(
            5, "The Shrouded Forest", "الغابة المحجوبة",
            "Mist, roots, ancient shrine", "ضباب متحرك، جذور، ضريح قديم",
            "Find Mira and defeat a corrupted beast", "العثور على ميرا وهزيمة الوحش الحارس",
            13, AudioCue.AMBIENT_FOREST_NIGHT, AudioCue.CRYPT_MUSIC
        ),
        CampaignChapter(
            6, "The Drowned Mines", "المناجم الغارقة",
            "Flooded tunnels, dripping water", "أنفاق حديدية غارقة بالماء",
            "Forge a blade against royal armor", "صناعة نصل الكسوف لكسر درع الملك",
            12, AudioCue.AMBIENT_DROWNED_MINES, AudioCue.CRYPT_MUSIC
        ),
        CampaignChapter(
            7, "The Oath of Flame", "قسم اللهب",
            "Volcanic citadel, ash", "قلعة بركانية، رماد متطاير",
            "Face Azran, the flamebound brother", "مواجهة آزران الأخ الأكبر",
            14, AudioCue.AMBIENT_DARK_CRYPT, AudioCue.BOSS_MUSIC
        ),
        CampaignChapter(
            8, "The Road of Banners", "طريق الرايات",
            "Ravine, storm, lightning", "طريق جبلي، عاصفة وبرق",
            "Unite survivors and protect the convoy", "توحيد الناجين وحماية القافلة",
            14, AudioCue.AMBIENT_RAIN_STORM, AudioCue.ESCAPE_MUSIC
        ),
        CampaignChapter(
            9, "The Royal Siege", "حصار القصر",
            "Capital walls and palace courts", "أسوار العاصمة وساحة التماثيل",
            "Fight through the royal elite", "اقتحام نخبة الحرس الملكي",
            15, AudioCue.AMBIENT_FROZEN_WIND, AudioCue.COMBAT_MUSIC
        ),
        CampaignChapter(
            10, "Father of Shadows", "أبو الظلال",
            "Eclipse throne hall", "قاعة العرش، كسوف فوق القصر",
            "Three-phase Darius boss and final choice", "زعيم داريوس بثلاث مراحل والنهاية",
            18, AudioCue.AMBIENT_DARK_CRYPT, AudioCue.CLOAK_REVEAL_MUSIC
        )
    )

    val characters: List<CharacterProfile> = listOf(
        CharacterProfile("protagonist_001", "Adam", "آدم", "Playable Heir", "الوريث القابل للعب", "Shadow Heart / Umbral Control", "قلب الظلال / السيطرة الكسوفية", true),
        CharacterProfile("boss_chain_warden", "Warden of Chains", "سجّان السلاسل", "Chapter 1 Boss", "زعيم الفصل الأول", "Sealed Chains & Shockwave Slam", "السلاسل المختومة وموجة الصدمة", true),
        CharacterProfile("father_001", "Darius", "داريوس", "King of the Eclipse Court", "ملك بلاط الكسوف", "Royal Dominion / Absolute Shadow", "السيادة الملكية / الظل المطلق"),
        CharacterProfile("brother_azran_001", "Azran", "آزران", "Crownfire Legion Commander", "قائد فيلق نار التاج", "Crownfire / Volcanic Flame", "نار التاج / اللهب البركاني"),
        CharacterProfile("brother_kael_001", "Kael", "كايل", "Relic Scholar", "باحث الآثار المحرّمة", "Winter Dominion / Ice Control", "سيادة الشتاء / التحكم بالجليد"),
        CharacterProfile("mira_001", "Mira", "ميرا", "Keeper of Forbidden Records", "حارسة السجلات المحرّمة", "Lumen Healing / Truth Sight", "الشفاء الضوئي / بصيرة الحقيقة"),
        CharacterProfile("layan_001", "Layan", "ليان", "Scout & Relic Hunter", "كشافة وصائدة آثار", "Infiltration & Reconnaissance", "التسلل والاستطلاع"),
        CharacterProfile("prison_guard_001", "Prison Guard", "حارس السجن", "Royal Watch Sentinel", "حارس الدورية الملكية", "Patrol, Vision & Alert", "الدورية والرصد والتنبيه", true)
    )

    val abilities: List<AbilityRecord> = listOf(
        AbilityRecord("shadow_dash", "Shadow Dash", "اندفاع الظل", "Instant umbral reposition with brief invulnerability.", "انتقال ظلي خاطف مع مناعة مؤقتة بعد فتح العباءة.", true),
        AbilityRecord("parry_ward", "Shadow Parry", "صدّ الظل", "Deflect enemy blows to stun and open critical counter windows.", "صدّ هجمات الأعداء لصعقهم وفتح نافذة ضربة مضاعفة.", true),
        AbilityRecord("tactical_dodge", "Evasive Roll", "مراوغة قتالية", "Quick dodge through attacks with tight stamina cost.", "تدحرج سريع لتفادي الضربات بتكلفة طاقة منخفضة.", true),
        AbilityRecord("shadow_bind", "Dark Bind", "قيد الظلام", "Snare enemies with chains of eclipse shadow.", "تقييد الأعداء بسلاسل من ظل الكسوف.", false),
        AbilityRecord("night_veil", "Veil of Night", "حجاب الليل", "Blend fully into dim corridors to slip past patrols.", "الاندماج بالظلام لتجاوز الدوريات.", false),
        AbilityRecord("eclipse_spear", "Eclipse Spear", "رمح الكسوف", "Long-range forged strike capable of piercing royal armor.", "ضربة بعيدة المدى تخترق الدروع الملكية.", false)
    )
}

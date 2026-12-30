package com.lordofshadow.data.content

import com.lordofshadow.game.gameplay.AudioCue
import com.lordofshadow.game.gameplay.GameRegion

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
    val playable: Boolean = false,
    val region: GameRegion? = null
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
            1, "The Prisoner", "السجين",
            "Adam's Prison beneath Darius Castle", "سجن آدم أسفل قلعة داريوس",
            "Break chains, defeat The Prison Commander, and escape", "كسر القيود وهزيمة قائد السجن والهروب",
            14, AudioCue.AMBIENT_PRISON_DRONE, AudioCue.PRISON_MUSIC, playable = true, region = GameRegion.PRISON
        ),
        CampaignChapter(
            2, "The Forgotten World", "العالم المنسي",
            "Shadow Forest & Forgotten Village", "غابة الظل والقرية المنسية",
            "Discover the Shadow Core truth & defeat The Forest Guardian", "كشف سر نواة الظل وهزيمة حارس الغابة",
            15, AudioCue.AMBIENT_FOREST_NIGHT, AudioCue.CRYPT_MUSIC, playable = true, region = GameRegion.SHROUDED_FOREST
        ),
        CampaignChapter(
            3, "The Betrayer", "الخائن",
            "The Ruined Royal Fortress", "القلعة الملكية المدمرة",
            "Duel Kael, the Royal Heir, and absorb Shadow Dash", "مبارزة كايل وامتصاص اندفاع الظل",
            14, AudioCue.AMBIENT_FROZEN_WIND, AudioCue.BOSS_MUSIC, playable = true, region = GameRegion.FROST_BRIDGE
        ),
        CampaignChapter(
            4, "The Dark Sister", "الأخت المظلمة",
            "The Tower of Dark Magic", "برج السحر المظلم",
            "Defeat Lilith, the Dark Sorceress, and gain Shadow Clone", "هزيمة ليليث وفتح نسخة الظل",
            15, AudioCue.AMBIENT_RAIN_STORM, AudioCue.ESCAPE_MUSIC, playable = true, region = GameRegion.ROAD_OF_BANNERS
        ),
        CampaignChapter(
            5, "The Lost Sister", "الأخت المفقودة",
            "The Phantom Palace", "قصر الطيف",
            "Prove yourself against Seraphina and gain Phantom Speed", "مبارزة سيرافينا وفتح سرعة الطيف",
            14, AudioCue.AMBIENT_FROZEN_WIND, AudioCue.COMBAT_MUSIC, playable = true, region = GameRegion.ROYAL_SIEGE
        ),
        CampaignChapter(
            6, "The Blood Secret", "سر الدم",
            "The Ancient Shadow Temple", "معبد الظل القديم",
            "Uncover the bloodline & defeat The Ancient Shadow Guardian", "كشف سر السلالة وهزيمة حارس الظل القديم",
            16, AudioCue.AMBIENT_DARK_CRYPT, AudioCue.CRYPT_MUSIC, playable = true, region = GameRegion.CRYPT
        ),
        CampaignChapter(
            7, "The King's Army", "جيش الملك",
            "The Royal Capital & Military Camps", "العاصمة الملكية ومعسكرات الجيش",
            "Fight the royal legions & defeat The Royal General", "اختراق جيش الملك وهزيمة القائد العام",
            16, AudioCue.AMBIENT_RAIN_STORM, AudioCue.COMBAT_MUSIC, playable = true, region = GameRegion.BLOOD_GATE
        ),
        CampaignChapter(
            8, "The Shadow King", "ملك الظلال",
            "Darius Castle — Throne Hall", "قلعة داريوس — قاعة العرش",
            "Confront Darius, the Shadow King, across five phases", "مواجهة داريوس ملك الظلال بخمس مراحل",
            18, AudioCue.AMBIENT_DARK_CRYPT, AudioCue.BOSS_MUSIC, playable = true, region = GameRegion.ROYAL_THRONE
        ),
        CampaignChapter(
            9, "Lord of Shadow", "سيد الظلال",
            "The Shadow Core Sanctuary", "حرم نواة الظل",
            "Absorb the complete Shadow Core and awaken the true heir", "امتصاص نواة الظل والتحول إلى سيد الظلال",
            12, AudioCue.AMBIENT_DARK_CRYPT, AudioCue.CLOAK_REVEAL_MUSIC, playable = true, region = GameRegion.OATH_OF_FLAME
        )
    )

    val characters: List<CharacterProfile> = listOf(
        CharacterProfile("adam", "ADAM", "آدم", "The Protagonist — Imprisoned Heir", "البطل — الوريث السجين", "Shadow Dash, Shadow Clone, Phantom Speed, Absorption & Transformation", "اندفاع الظل، نسخة الظل، سرعة الطيف، الامتصاص والتحول", true),
        CharacterProfile("darius", "DARIUS", "داريوس", "The Shadow King (Chapter 8 Boss)", "ملك الظلال (زعيم الفصل 8)", "Shadow Core, Royal Sword & Absolute Authority", "نواة الظل، السيف الملكي والسيادة المطلقة", true),
        CharacterProfile("kael", "KAEL", "كايل", "The First Son — Royal Heir (Chapter 3)", "الابن الأول — الوريث الملكي (الفصل 3)", "Heavy Royal Strikes & Shadow Dash", "ضربات ملكية ثقيلة واندفاع الظل", true),
        CharacterProfile("lilith", "LILITH", "ليليث", "The First Daughter — Dark Sorceress (Chapter 4)", "الابنة الأولى — الساحرة المظلمة (الفصل 4)", "Dark Magic, Illusions & Shadow Clone", "السحر المظلم، الأوهام ونسخة الظل", true),
        CharacterProfile("seraphina", "SERAPHINA", "سيرافينا", "The Second Daughter — Phantom Warrior (Chapter 5)", "الابنة الثانية — محاربة الطيف (الفصل 5)", "Rapid Combos, Teleportation & Phantom Speed", "هجمات خاطفة، انتقال آني وسرعة الطيف", true),
        CharacterProfile("prison_commander", "The Prison Commander", "قائد السجن", "Chapter 1 Boss", "زعيم الفصل الأول", "Sealed Chains & Fortress Cleave", "السلاسل المختومة وضربة الحصن", true),
        CharacterProfile("forest_guardian", "The Forest Guardian", "حارس الغابة", "Chapter 2 Boss", "زعيم الفصل الثاني", "Ancient Roots & Wraith Charge", "الجذور القديمة وهجوم الشبح", true),
        CharacterProfile("ancient_shadow_guardian", "The Ancient Shadow Guardian", "حارس الظل القديم", "Chapter 6 Boss", "زعيم الفصل السادس", "Bloodline Seals & Void Necromancy", "أختام السلالة وسحر الفراغ", true)
    )

    val abilities: List<AbilityRecord> = listOf(
        AbilityRecord("shadow_dash", "Shadow Dash", "اندفاع الظل", "Absorbed from Kael (Ch 3). Rapid umbral reposition through shadows.", "تُكتسب من كايل (الفصل 3) — انتقال سريع عبر الظلال.", true),
        AbilityRecord("shadow_clone", "Shadow Clone", "نسخة الظل", "Absorbed from Lilith (Ch 4). Summons a duplicate strike in combat.", "تُكتسب من ليليث (الفصل 4) — ضربة مزدوجة بنسخة ظل.", true),
        AbilityRecord("phantom_speed", "Phantom Speed", "سرعة الطيف", "Absorbed from Seraphina (Ch 5). Extreme dash speed and brief invisibility.", "تُكتسب من سيرافينا (الفصل 5) — سرعة فائقة واختفاء مؤقت.", true),
        AbilityRecord("shadow_absorption", "Shadow Absorption", "امتصاص الظل", "Adam's birthright power to inherit the strength of fallen foes.", "قدرة آدم الفطرية لامتصاص قوى الزعماء وإخوته.", true),
        AbilityRecord("shadow_transformation", "Shadow Transformation", "تحول الظلال", "Awakened inside the Shadow Core Sanctuary (Ch 9).", "يتيقظ في حرم نواة الظل (الفصل 9) لتحويل آدم إلى سيد الظلال.", true)
    )
}

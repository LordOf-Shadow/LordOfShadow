package com.lordofshadow.game.gameplay

import com.lordofshadow.core.common.GameLanguage

enum class CinematicSpeaker(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val hasCutoutPortrait: Boolean
) {
    ADAM("adam", "ADAM", "آدم", true),
    DARIUS("darius", "DARIUS — THE SHADOW KING", "داريوس — ملك الظلال", true),
    KAEL("kael", "KAEL — THE ROYAL HEIR", "كايل — الوريث الملكي", true),
    LILITH("lilith", "LILITH — THE DARK SISTER", "ليليث — الأخت المظلمة", true),
    SERAPHINA("seraphina", "SERAPHINA — THE LOST SISTER", "سيرافينا — الأخت المفقودة", true),
    GUARD("guard", "PRISON GUARD", "حارس السجن", false),
    NARRATOR("narrator", "ECHO OF SHADOW", "صدى الظل", false);

    fun displayName(language: GameLanguage): String = if (language == GameLanguage.AR) nameAr else nameEn
}

enum class DialogueSide { LEFT, RIGHT }

enum class CinematicMood {
    DARK_CONFRONTATION,
    SUSPENSE_ESCAPE,
    FAMILY_EMOTION,
    MYSTERY,
    BOSS_OMEN,
    EPIC_FINALE
}

data class CinematicLine(
    val speaker: CinematicSpeaker,
    val side: DialogueSide,
    val mood: CinematicMood,
    val textEn: String,
    val textAr: String,
    val emotionEn: String = "",
    val emotionAr: String = ""
) {
    fun text(language: GameLanguage): String = if (language == GameLanguage.AR) textAr else textEn
    fun emotion(language: GameLanguage): String = if (language == GameLanguage.AR) emotionAr else emotionEn
}

enum class EscapeBeat(
    val durationSec: Float,
    val captionEn: String,
    val captionAr: String,
    val showKeyCloseUp: Boolean = false
) {
    CELL_ALONE(1.9f, "Alone beneath the iron vault, Adam listens to footsteps echoing down the stone...", "وحيداً أسفل القبو الحديدي، يستمع آدم لوقع خطوات تتردد على الحجر..."),
    GUARD_APPROACH(1.7f, "A dungeon guard approaches the dark cell with a lantern and key ring.", "يقترب حارس السجن من الزنزانة المظلمة حاملاً الفانوس وحلقة المفاتيح."),
    GUARD_UNLOCKS(1.6f, "The lock turns. The cell door creaks ajar.", "يدور المفتاح في القفل… ويصدر الباب الحديدي صريراً خافتاً."),
    ADAM_WAITS(1.1f, "Adam stays motionless in the corner — waiting for the exact heartbeat.", "يبقى آدم صامتاً في الزاوية… ينتظر اللحظة الحاسمة."),
    ADAM_AMBUSH(1.3f, "In a flash of desperate steel, Adam strikes from the darkness!", "وفي لمحة من الحديد والظل، ينقض آدم من العتمة!"),
    GUARD_FALLS(1.2f, "The guard collapses silently onto the damp stone.", "يسقط الحارس بصمت فوق أرضية الحجر الرطب."),
    SEARCH_BODY(1.4f, "Adam searches the fallen guard's belt for a blade and the iron key.", "يفتش آدم حزام الحارس بحثاً عن سلاح ومفتاح الزنزانة."),
    KEY_PICKUP(1.3f, "His fingers close around cold, ornate dark steel.", "تطبق أصابعه على مفتاح فولاذي داكن ومنقوش."),
    KEY_CLOSE_UP(2.6f, "PRISON KEY ACQUIRED — Forged dark iron etched with the Eclipse Seal.", "تم الحصول على مفتاح السجن — حديد أسود منقوش بختم الكسوف.", showKeyCloseUp = true),
    WALK_TO_DOOR(1.4f, "Adam rises and steps quietly to the iron cell bars.", "ينهض آدم ويتجه بهدوء نحو قضبان الزنزانة."),
    UNLOCK_DOOR(1.6f, "The Prison Key bites into the rusted lock and snaps it free.", "يدور مفتاح السجن في القفل الصدئ ويفتحه."),
    EXIT_CELL(1.5f, "For the first time in seven winters, the cell door stands open.", "للمرة الأولى منذ سبعة شتاءات، يفتح باب الزنزانة."),
    CORRIDOR_PAN(2.1f, "Torchlight trembles down the prison corridor. Deeper halls await ahead.", "ترتجف المشاعل على امتداد ممر السجن… والهروب قد بدأ للتو."),
    GUARDS_ALERTED(1.7f, "Distant horns stir — upper guards sense the breach.", "تدق أبواق بعيدة… الحراس في الأعلى يشعرون بالاختراق."),
    HANDOFF_READY(1.0f, "Stay low. Reach the eastern gate and confront the Prison Commander.", "ابقَ في الظل. اتجه نحو البوابة الشرقية وواجه قائد السجن.");

    fun caption(language: GameLanguage): String = if (language == GameLanguage.AR) captionAr else captionEn
}

object CinematicScripts {
    val openingDariusConfrontation: List<CinematicLine> = listOf(
        CinematicLine(
            speaker = CinematicSpeaker.DARIUS,
            side = DialogueSide.RIGHT,
            mood = CinematicMood.DARK_CONFRONTATION,
            textEn = "Seven years in iron, and still your eyes refuse to bow. Look how the dark beneath these stones answers your breath, Adam.",
            textAr = "سبع سنوات في القيود وما زالت عيناك ترفضان الانحناء. انظر كيف يستجيب الظلام تحت هذه الحجارة لأنفاسك يا آدم.",
            emotionEn = "Cold & Commanding", emotionAr = "بارد ومتسلط"
        ),
        CinematicLine(
            speaker = CinematicSpeaker.ADAM,
            side = DialogueSide.LEFT,
            mood = CinematicMood.DARK_CONFRONTATION,
            textEn = "You stripped my name, chained me beneath your own palace, and called it treason. Tell me the truth, Father — what are you so afraid of?",
            textAr = "انتزعت اسمي وقيدتني أسفل قصرك وسميتها خيانة. قل لي الحقيقة يا أبي... ممّ تخاف إلى هذا الحد؟",
            emotionEn = "Exhausted & Defiant", emotionAr = "منهك ومتحدٍ"
        ),
        CinematicLine(
            speaker = CinematicSpeaker.DARIUS,
            side = DialogueSide.RIGHT,
            mood = CinematicMood.DARK_CONFRONTATION,
            textEn = "Afraid? No, boy. I guard a kingdom. The Shadow Core chose a reckless vessel the night you were born. Should it awaken in your blood, every tower of my crown will turn to ash.",
            textAr = "خائف؟ كلا يا فتى. أنا أحرس مملكة. نواة الظل اختارت وعاءً متهوراً ليلة ولادتك. إن استيقظت في دمك فسيغدو كل برج في تاجي رماداً.",
            emotionEn = "Threatening", emotionAr = "مهدد وحازم"
        ),
        CinematicLine(
            speaker = CinematicSpeaker.ADAM,
            side = DialogueSide.LEFT,
            mood = CinematicMood.DARK_CONFRONTATION,
            textEn = "Then you didn't lock away a traitor — you locked away the heir.",
            textAr = "إذن لم تسجن خائناً... بل سجنت الوريث.",
            emotionEn = "Resolute", emotionAr = "واثق ومصمم"
        ),
        CinematicLine(
            speaker = CinematicSpeaker.DARIUS,
            side = DialogueSide.RIGHT,
            mood = CinematicMood.DARK_CONFRONTATION,
            textEn = "A king's mercy ends where survival begins. Your brother and sisters stand as locks across this realm. Rot here where the eclipse cannot find you.",
            textAr = "رحمة الملوك تنتهي حيث يبدأ البقاء. إخوتك يقفون كأقفال تحرس هذه المملكة. تعفّن هنا حيث لا يجدك الكسوف.",
            emotionEn = "Icy Finality", emotionAr = "برود قاطع"
        ),
        CinematicLine(
            speaker = CinematicSpeaker.NARRATOR,
            side = DialogueSide.RIGHT,
            mood = CinematicMood.SUSPENSE_ESCAPE,
            textEn = "Heavy footsteps fade behind the iron gate. Silence settles over the black cell — until a single lantern flickers down the corridor.",
            textAr = "تتلاشى خطوات الملك الثقيلة خلف البوابة الحديدية. يسود صمت خانق… إلى أن يرتعش ضوء فانوس وحيد في الممر.",
            emotionEn = "Tension Builds", emotionAr = "تصاعد التوتر"
        )
    )

    fun chapterIntro(region: GameRegion): List<CinematicLine> = when (region) {
        GameRegion.FROST_BRIDGE -> listOf(
            CinematicLine(
                CinematicSpeaker.KAEL, DialogueSide.RIGHT, CinematicMood.FAMILY_EMOTION,
                "So the prisoner crawls out of the pit. Father gave me the blade to keep order — turn back, Adam, or fall on this ice.",
                "إذن خرج السجين من الحفرة. منحني أبينا السيف لحفظ النظام... عُد يا آدم وإلا سقطت فوق هذا الجليد.",
                "Stern", "صارم"
            ),
            CinematicLine(
                CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.FAMILY_EMOTION,
                "Kael… you knew why he buried me down there, and you said nothing. Stand aside — I am done begging for my bloodright.",
                "كايل... كنت تعلم لماذا دفنني هناك ولم تنطق بكلمة. تنحَّ جانباً، لقد انتهيت من استجداء حقي.",
                "Betrayed", "مجروح ومصمم"
            )
        )
        GameRegion.ROAD_OF_BANNERS -> listOf(
            CinematicLine(
                CinematicSpeaker.LILITH, DialogueSide.RIGHT, CinematicMood.MYSTERY,
                "Every mirror in this tower reflects your shadow, little brother. It hungers for the Core just as Father warned.",
                "كل مرآة في هذا البرج تعكس ظلك يا أخي الصغير. إنه يتعطش للنواة تماماً كما حذرنا أبينا.",
                "Dark Amusement", "سخرية مظلمة"
            ),
            CinematicLine(
                CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.FAMILY_EMOTION,
                "You turned our family name into a cage, Lilith. If illusions are all you trust, watch my blade break them.",
                "حولتِ اسم عائلتنا إلى قفص يا ليليث. إن كانت الأوهام كل ما تثقين به، فشاهدي نصلي يحطمها.",
                "Focused", "مركز"
            )
        )
        GameRegion.ROYAL_SIEGE -> listOf(
            CinematicLine(
                CinematicSpeaker.SERAPHINA, DialogueSide.RIGHT, CinematicMood.FAMILY_EMOTION,
                "I swore to protect the crown before you disappeared. Prove to me that you fight for more than hatred, Adam.",
                "أقسمت على حماية التاج قبل اختفائك. أثبت لي أنك تقاتل لشيء أسمى من الكراهية يا آدم.",
                "Conflicted", "ممزقة"
            ),
            CinematicLine(
                CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.FAMILY_EMOTION,
                "I didn't ask for this war, Seraphina. I only want the truth Darius stole from all of us.",
                "لم أطلب هذه الحرب يا سيرافينا. أريد فقط الحقيقة التي سرقها داريوس منا جميعاً.",
                "Solemn", "هادئ وحازم"
            )
        )
        GameRegion.ROYAL_THRONE -> listOf(
            CinematicLine(
                CinematicSpeaker.DARIUS, DialogueSide.RIGHT, CinematicMood.BOSS_OMEN,
                "You broke my prison, my knights, and my children's oaths. Come then, Heir of Shadow — kneel or take the throne by blood.",
                "حطمت سجني وفرساني وعهود أبنائي. تعال إذن يا وريث الظلال… اركع أو انتزع العرش بالدم.",
                "Wrathful Majesty", "هيبة غاضبة"
            ),
            CinematicLine(
                CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.EPIC_FINALE,
                "Your reign of fear ends tonight, Father. I claim the shadow — and the kingdom's dawn.",
                "حكم الخوف ينتهي الليلة يا أبي. سأنتزع الظل... وفجر هذه المملكة.",
                "Ascendant", "متأجج"
            )
        )
        GameRegion.OATH_OF_FLAME -> listOf(
            CinematicLine(
                CinematicSpeaker.NARRATOR, DialogueSide.RIGHT, CinematicMood.EPIC_FINALE,
                "Beyond the fallen throne waits the Shadow Core Sanctuary — pulsing like a forgotten black sun. Somewhere deeper still, an ancient voice stirs...",
                "خلف العرش الساقط يرقد حرم نواة الظل، نابضاً كشمس سوداء منسية. وفي أعماق أبعد، يتململ صوت قديم...",
                "Ominous", "مهيب"
            )
        )
        else -> emptyList()
    }

    val endingSequelDialogue: List<CinematicLine> = listOf(
        CinematicLine(
            CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.EPIC_FINALE,
            "The chains are broken. The Core answers to my will — not out of fear, but by blood and choice.",
            "تحطمت القيود. النواة تستجيب لإرادتي... لا بدافع الخوف، بل بالدم والاختيار.",
            "Transformed", "متحول"
        ),
        CinematicLine(
            CinematicSpeaker.NARRATOR, DialogueSide.RIGHT, CinematicMood.BOSS_OMEN,
            "The heir has awakened. The true war begins now.",
            "استيقظ الوريث... الآن تبدأ الحرب الحقيقية.",
            "Prophecy", "نبوءة"
        )
    )
}

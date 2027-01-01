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
    GUARD("guard", "PRISON GUARD", "حارس السجن", true),
    NARRATOR("narrator", "ECHO OF SHADOW", "صدى الظل", true);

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
    val emotionAr: String = "",
    val voiceId: String? = null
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
            emotionEn = "Cold & Commanding", emotionAr = "بارد ومتسلط",
            voiceId = "vo_darius_01"
        ),
        CinematicLine(
            speaker = CinematicSpeaker.ADAM,
            side = DialogueSide.LEFT,
            mood = CinematicMood.DARK_CONFRONTATION,
            textEn = "You stripped my name, chained me beneath your own palace, and called it treason. Tell me the truth, Father — what are you so afraid of?",
            textAr = "انتزعت اسمي وقيدتني أسفل قصرك وسميتها خيانة. قل لي الحقيقة يا أبي... ممّ تخاف إلى هذا الحد؟",
            emotionEn = "Exhausted & Defiant", emotionAr = "منهك ومتحدٍ",
            voiceId = "vo_adam_01"
        ),
        CinematicLine(
            speaker = CinematicSpeaker.DARIUS,
            side = DialogueSide.RIGHT,
            mood = CinematicMood.DARK_CONFRONTATION,
            textEn = "Afraid? No, boy. I guard a kingdom. The Shadow Core chose a reckless vessel the night you were born. Should it awaken in your blood, every tower of my crown will turn to ash.",
            textAr = "خائف؟ كلا يا فتى. أنا أحرس مملكة. نواة الظل اختارت وعاءً متهوراً ليلة ولادتك. إن استيقظت في دمك فسيغدو كل برج في تاجي رماداً.",
            emotionEn = "Threatening", emotionAr = "مهدد وحازم",
            voiceId = "vo_darius_02"
        ),
        CinematicLine(
            speaker = CinematicSpeaker.ADAM,
            side = DialogueSide.LEFT,
            mood = CinematicMood.DARK_CONFRONTATION,
            textEn = "Then you didn't lock away a traitor — you locked away the heir.",
            textAr = "إذن لم تسجن خائناً... بل سجنت الوريث.",
            emotionEn = "Resolute", emotionAr = "واثق ومصمم",
            voiceId = "vo_adam_02"
        ),
        CinematicLine(
            speaker = CinematicSpeaker.DARIUS,
            side = DialogueSide.RIGHT,
            mood = CinematicMood.DARK_CONFRONTATION,
            textEn = "A king's mercy ends where survival begins. Your brother and sisters stand as locks across this realm. Rot here where the eclipse cannot find you.",
            textAr = "رحمة الملوك تنتهي حيث يبدأ البقاء. إخوتك يقفون كأقفال تحرس هذه المملكة. تعفّن هنا حيث لا يجدك الكسوف.",
            emotionEn = "Icy Finality", emotionAr = "برود قاطع",
            voiceId = "vo_darius_03"
        ),
        CinematicLine(
            speaker = CinematicSpeaker.NARRATOR,
            side = DialogueSide.RIGHT,
            mood = CinematicMood.SUSPENSE_ESCAPE,
            textEn = "Heavy footsteps fade behind the iron gate. Silence settles over the black cell — until a single lantern flickers down the corridor.",
            textAr = "تتلاشى خطوات الملك الثقيلة خلف البوابة الحديدية. يسود صمت خانق… إلى أن يرتعش ضوء فانوس وحيد في الممر.",
            emotionEn = "Tension Builds", emotionAr = "تصاعد التوتر",
            voiceId = "vo_echo_01"
        )
    )

    fun chapterIntro(region: GameRegion): List<CinematicLine> = when (region) {
        GameRegion.SHROUDED_FOREST -> listOf(
            CinematicLine(
                CinematicSpeaker.NARRATOR, DialogueSide.RIGHT, CinematicMood.MYSTERY,
                "Cold fog curls around ancient black pines. The prison horns fade behind you — ahead lies the forgotten forest where Adam's mother once hid the Eclipse Shrines.",
                "يلتف الضباب البارد حول أشجار الصنوبر السوداء. تتلاشى أبواق السجن خلفك... وأمامك تقبع الغابة المنسية حيث أخفت والدة آدم أضرحة الكسوف.",
                "Eerie", "غامض",
                voiceId = "vo_echo_02"
            ),
            CinematicLine(
                CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.SUSPENSE_ESCAPE,
                "Three shrines sleep in this darkness. If my blood remembers the Shadow Core, these stones will speak.",
                "ثلاثة أضرحة تغفو في هذا الظلام. إن كان دمي يتذكر نواة الظل، فستنطق هذه الحجارة.",
                "Determined", "مصمم",
                voiceId = "vo_adam_05"
            )
        )
        GameRegion.FROST_BRIDGE -> listOf(
            CinematicLine(
                CinematicSpeaker.KAEL, DialogueSide.RIGHT, CinematicMood.FAMILY_EMOTION,
                "So the prisoner crawls out of the pit. Father gave me the blade to keep order — turn back, Adam, or fall on this ice.",
                "إذن خرج السجين من الحفرة. منحني أبينا السيف لحفظ النظام... عُد يا آدم وإلا سقطت فوق هذا الجليد.",
                "Stern", "صارم",
                voiceId = "vo_kael_01"
            ),
            CinematicLine(
                CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.FAMILY_EMOTION,
                "Kael… you knew why he buried me down there, and you said nothing. Stand aside — I am done begging for my bloodright.",
                "كايل... كنت تعلم لماذا دفنني هناك ولم تنطق بكلمة. تنحَّ جانباً، لقد انتهيت من استجداء حقي.",
                "Betrayed", "مجروح ومصمم",
                voiceId = "vo_adam_06"
            ),
            CinematicLine(
                CinematicSpeaker.KAEL, DialogueSide.RIGHT, CinematicMood.DARK_CONFRONTATION,
                "Words won't thaw steel. Show me the monster Father feared!",
                "الكلمات لا تذيب الفولاذ. أرني الوحش الذي خشي منه أبي!",
                "Challenging", "متحدٍ",
                voiceId = "vo_kael_02"
            )
        )
        GameRegion.ROAD_OF_BANNERS -> listOf(
            CinematicLine(
                CinematicSpeaker.LILITH, DialogueSide.RIGHT, CinematicMood.MYSTERY,
                "Every mirror in this tower reflects your shadow, little brother. It hungers for the Core just as Father warned.",
                "كل مرآة في هذا البرج تعكس ظلك يا أخي الصغير. إنه يتعطش للنواة تماماً كما حذرنا أبينا.",
                "Dark Amusement", "سخرية مظلمة",
                voiceId = "vo_lilith_01"
            ),
            CinematicLine(
                CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.FAMILY_EMOTION,
                "You turned our family name into a cage, Lilith. If illusions are all you trust, watch my blade break them.",
                "حولتِ اسم عائلتنا إلى قفص يا ليليث. إن كانت الأوهام كل ما تثقين به، فشاهدي نصلي يحطمها.",
                "Focused", "مركز",
                voiceId = "vo_adam_09"
            ),
            CinematicLine(
                CinematicSpeaker.LILITH, DialogueSide.RIGHT, CinematicMood.BOSS_OMEN,
                "Then step into the storm, Adam — let's see which reflection survives!",
                "إذن ادخل العاصفة يا آدم... لنرَ أي انعكاس سينجو!",
                "Wicked", "خبيثة",
                voiceId = "vo_lilith_02"
            )
        )
        GameRegion.ROYAL_SIEGE -> listOf(
            CinematicLine(
                CinematicSpeaker.SERAPHINA, DialogueSide.RIGHT, CinematicMood.FAMILY_EMOTION,
                "I swore to protect the crown before you disappeared. Prove to me that you fight for more than hatred, Adam.",
                "أقسمت على حماية التاج قبل اختفائك. أثبت لي أنك تقاتل لشيء أسمى من الكراهية يا آدم.",
                "Conflicted", "ممزقة",
                voiceId = "vo_seraphina_01"
            ),
            CinematicLine(
                CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.FAMILY_EMOTION,
                "I didn't ask for this war, Seraphina. I only want the truth Darius stole from all of us.",
                "لم أطلب هذه الحرب يا سيرافينا. أريد فقط الحقيقة التي سرقها داريوس منا جميعاً.",
                "Solemn", "هادئ وحازم",
                voiceId = "vo_adam_12"
            ),
            CinematicLine(
                CinematicSpeaker.SERAPHINA, DialogueSide.RIGHT, CinematicMood.FAMILY_EMOTION,
                "Forgive me, brother. My vow demands steel before mercy.",
                "سامحني يا أخي. عهدي يفرض السيف قبل الرحمة.",
                "Sorrowful", "حزينة",
                voiceId = "vo_seraphina_02"
            )
        )
        GameRegion.CRYPT -> listOf(
            CinematicLine(
                CinematicSpeaker.NARRATOR, DialogueSide.RIGHT, CinematicMood.MYSTERY,
                "Beneath the palace roots lies the Quiet Crypt. Three blood-forged seals bind the Shadow Cloak left behind by the first Eclipse King.",
                "تحت جذور القصر يرقد القبو الصامت. ثلاثة أختام دموية تقيد عباءة الظل التي تركها ملك الكسوف الأول.",
                "Ancient", "قديم",
                voiceId = "vo_echo_04"
            ),
            CinematicLine(
                CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.MYSTERY,
                "Control. Restraint. Sacrifice. Father forgot what the Shadow Core was meant to protect.",
                "السيطرة... كبح النفس... التضحية. لقد نسي أبي ما كان يجب على نواة الظل حمايته.",
                "Awakening", "متيقظ",
                voiceId = "vo_adam_15"
            )
        )
        GameRegion.BLOOD_GATE -> listOf(
            CinematicLine(
                CinematicSpeaker.NARRATOR, DialogueSide.RIGHT, CinematicMood.BOSS_OMEN,
                "The crimson fortress gate groans before the royal capital. King Darius's finest legions — and the Shadow Dragon above the battlements — stand ready.",
                "تئن بوابة الدم أمام أسوار العاصمة الملكية. أشرس كتائب الملك داريوس — وتنين الظلال فوق الأسوار — ينتظرونك.",
                "War Drums", "طبول حرب",
                voiceId = "vo_echo_07"
            ),
            CinematicLine(
                CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.DARK_CONFRONTATION,
                "No more running in the dark. Tonight the gates of Darius fall.",
                "لا مزيد من الهرب في العتمة. الليلة تسقط بوابات داريوس.",
                "Fierce", "شرس",
                voiceId = "vo_adam_16"
            )
        )
        GameRegion.ROYAL_THRONE -> listOf(
            CinematicLine(
                CinematicSpeaker.DARIUS, DialogueSide.RIGHT, CinematicMood.BOSS_OMEN,
                "You broke my prison, my knights, and my children's oaths. Come then, Heir of Shadow — kneel or take the throne by blood.",
                "حطمت سجني وفرساني وعهود أبنائي. تعال إذن يا وريث الظلال… اركع أو انتزع العرش بالدم.",
                "Wrathful Majesty", "هيبة غاضبة",
                voiceId = "vo_darius_04"
            ),
            CinematicLine(
                CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.EPIC_FINALE,
                "Your reign of fear ends tonight, Father. I claim the shadow — and the kingdom's dawn.",
                "حكم الخوف ينتهي الليلة يا أبي. سأنتزع الظل... وفجر هذه المملكة.",
                "Ascendant", "متأجج",
                voiceId = "vo_adam_18"
            )
        )
        GameRegion.OATH_OF_FLAME -> listOf(
            CinematicLine(
                CinematicSpeaker.NARRATOR, DialogueSide.RIGHT, CinematicMood.EPIC_FINALE,
                "Beyond the fallen throne waits the Shadow Core Sanctuary — pulsing like a forgotten black sun. Somewhere deeper still, an ancient voice stirs...",
                "خلف العرش الساقط يرقد حرم نواة الظل، نابضاً كشمس سوداء منسية. وفي أعماق أبعد، يتململ صوت قديم...",
                "Ominous", "مهيب",
                voiceId = "vo_echo_10"
            )
        )
        GameRegion.CITY_OF_ASH -> listOf(
            CinematicLine(
                CinematicSpeaker.NARRATOR, DialogueSide.RIGHT, CinematicMood.MYSTERY,
                "Ash falls like silent snow across the abandoned village. Darius erased every witness who knew the night Adam was born.",
                "يتساقط الرماد كثلج صامت فوق القرية المهجورة. لقد محا داريوس كل شاهد عرف ليلة ولادة آدم.",
                "Mournful", "حزين"
            )
        )
        GameRegion.DROWNED_MINES -> listOf(
            CinematicLine(
                CinematicSpeaker.NARRATOR, DialogueSide.RIGHT, CinematicMood.SUSPENSE_ESCAPE,
                "Subterranean rivers echo through drowned iron tunnels where ancient shadow ore was mined for the royal crown.",
                "تتردد أصداء الأنهار الجوفية في الأنفاق الغارقة حيث كان خام الظل يُستخرج لصناعة التاج الملكي.",
                "Tense", "متوتر"
            )
        )
        else -> emptyList()
    }

    /** Pre-encounter confrontation scenes triggered right as the player enters a boss battle! */
    fun bossEncounterIntro(archetype: EnemyArchetype): List<CinematicLine> = when (archetype) {
        EnemyArchetype.BOSS_KAEL -> listOf(
            CinematicLine(CinematicSpeaker.KAEL, DialogueSide.RIGHT, CinematicMood.BOSS_OMEN,
                "Draw your steel, brother. Only one heir leaves this bridge standing!",
                "اسحب سيفك يا أخي. وريث واحد فقط سيغادر هذا الجسر حياً!", "Furious", "غاضب",
                voiceId = "vo_kael_03"),
            CinematicLine(CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.DARK_CONFRONTATION,
                "Then remember my blade when the ice cracks beneath you!",
                "تذكّر نصلي إذن حين يتصدع الجليد تحت قدميك!", "Ready", "مستعد",
                voiceId = "vo_adam_07")
        )
        EnemyArchetype.BOSS_LILITH -> listOf(
            CinematicLine(CinematicSpeaker.LILITH, DialogueSide.RIGHT, CinematicMood.MYSTERY,
                "Can you tell flesh from illusion, Adam? My shadows dance sharper than steel!",
                "هل تفرّق بين الجسد والوهم يا آدم؟ ظلالي أحدّ من الفولاذ!", "Mocking", "ساخرة",
                voiceId = "vo_lilith_03"),
            CinematicLine(CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.DARK_CONFRONTATION,
                "Your illusions cast no shadow. Mine cuts right through them!",
                "أوهامك لا ظل لها. أما ظلي فيمزقها!", "Sharp", "حاد",
                voiceId = "vo_adam_10")
        )
        EnemyArchetype.BOSS_SERAPHINA -> listOf(
            CinematicLine(CinematicSpeaker.SERAPHINA, DialogueSide.RIGHT, CinematicMood.FAMILY_EMOTION,
                "Enough whispers! Cross blades with me and prove your heart hasn't turned black!",
                "كفى همساً! قارعني بالسيف وأثبت أن قلبك لم يتحول إلى سواد!", "Resolute", "حازمة",
                voiceId = "vo_seraphina_03"),
            CinematicLine(CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.FAMILY_EMOTION,
                "I fight so you can finally be free of his chains, Seraphina!",
                "أقاتل كي تتحرري أخيراً من قيوده يا سيرافينا!", "Determined", "مصمم",
                voiceId = "vo_adam_13")
        )
        EnemyArchetype.BOSS_FOREST_ALPHA -> listOf(
            CinematicLine(CinematicSpeaker.NARRATOR, DialogueSide.RIGHT, CinematicMood.BOSS_OMEN,
                "Antlers crowned in pale violet flame split the fog. The Forest Guardian rises to test the Eclipse heir!",
                "تخترق قرون متوجة بنار بنفسجية شاحبة الضباب. ينهض حارس الغابة لاختبار وريث الكسوف!", "Dread", "رهبة",
                voiceId = "vo_echo_03")
        )
        EnemyArchetype.BOSS_AZRAN -> listOf(
            CinematicLine(CinematicSpeaker.NARRATOR, DialogueSide.RIGHT, CinematicMood.MYSTERY,
                "Ancient bones rattle as Azran, Keeper of the Quiet Crypt, unseals a staff of pale storm-gold.",
                "ترتجف العظام القديمة بينما يرفع عزران — حارس القبو الصامت — عصاه المتوهجة بالذهب الشاحب.", "Solemn", "مهيب",
                voiceId = "vo_echo_05")
        )
        EnemyArchetype.BOSS_SHADOW_DRAGON -> listOf(
            CinematicLine(CinematicSpeaker.NARRATOR, DialogueSide.RIGHT, CinematicMood.BOSS_OMEN,
                "The sky tears open! Wings of obsidian smoke descend above the Blood Gate — the rare Shadow Dragon awakens!",
                "تنشق السماء! تهبط أجنحة من دخان السبج فوق بوابة الدم — لقد استيقظ تنين الظلال النادر!", "Terror", "رعب",
                voiceId = "vo_echo_08"),
            CinematicLine(CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.EPIC_FINALE,
                "A crown forged in fear bows to dragons. I command the dark!",
                "التاج المصنوع من الخوف ينحني للتنانين. أما أنا... فأحكم الظلام!", "Defiant", "متحدٍ",
                voiceId = "vo_adam_17")
        )
        EnemyArchetype.BOSS_DARIUS -> listOf(
            CinematicLine(CinematicSpeaker.DARIUS, DialogueSide.RIGHT, CinematicMood.DARK_CONFRONTATION,
                "Rise, Shadow Core! Show my foolish son the price of defying a king!",
                "انهضي يا نواة الظل! أري ابني الأحمق ثمن تحدّي الملك!", "Supreme Wrath", "غضب ملكي",
                voiceId = "vo_darius_05"),
            CinematicLine(CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.EPIC_FINALE,
                "This ends for both of us, Father — right here on your throne!",
                "هنا تنتهي قصتنا يا أبي... فوق عرشك بالذات!", "Fearless", "لا يهاب",
                voiceId = "vo_adam_19")
        )
        EnemyArchetype.ROYAL_CAPTAIN -> listOf(
            CinematicLine(CinematicSpeaker.GUARD, DialogueSide.RIGHT, CinematicMood.DARK_CONFRONTATION,
                "Halt, traitor! No prisoner marches past the Blood Gate alive!",
                "قف أيها الخائن! لا يمر سجين عبر بوابة الدم حياً!", "Commanding", "آمر")
        )
        else -> listOf(
            CinematicLine(CinematicSpeaker.GUARD, DialogueSide.RIGHT, CinematicMood.DARK_CONFRONTATION,
                "You stole my key and butchered my patrol! Back to the chains, prince!",
                "سرقت مفتاحي وفتكت بدوريتي! عد إلى قيودك أيها الأمير!", "Enraged", "غاضب",
                voiceId = "vo_guard_01"),
            CinematicLine(CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.SUSPENSE_ESCAPE,
                "Never again.",
                "ليس بعد الآن أبداً.", "Cold", "بارد",
                voiceId = "vo_adam_03")
        )
    }

    /** Mandatory unskippable story scenes played once after each major boss falls. */
    fun bossDeathCinematic(archetype: EnemyArchetype): List<CinematicLine> = when (archetype) {
        EnemyArchetype.BOSS_DARIUS -> listOf(
            CinematicLine(
                CinematicSpeaker.DARIUS, DialogueSide.RIGHT, CinematicMood.FAMILY_EMOTION,
                "The iron crown cracks at last… You bear more than my blood, Adam. You bear the night I feared.",
                "تصدّع التاج الحديدي أخيراً… أنت لا تحمل دمي فحسب يا آدم، بل تحمل الليل الذي خشيته.",
                "Defeated", "مهزوم",
                voiceId = "vo_darius_06"
            ),
            CinematicLine(
                CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.EPIC_FINALE,
                "Your cage dies with your fear, Father. I will master the Shadow Core myself.",
                "سيموت قفصك مع خوفك يا أبي. سأحكم نواة الظل بنفسي.",
                "Solemn", "مهيب",
                voiceId = "vo_adam_20"
            )
        )
        EnemyArchetype.BOSS_KAEL -> listOf(
            CinematicLine(
                CinematicSpeaker.KAEL, DialogueSide.RIGHT, CinematicMood.FAMILY_EMOTION,
                "I kept the winter watch for Father… yet you fought without turning cruel. Take the Shadow Dash, little brother.",
                "حرست جسر الصقيع لأجل أبي… لكنك قاتلت دون أن تقسو. خذ اندفاع الظل يا أخي الصغير.",
                "Humbled", "خاضع",
                voiceId = "vo_kael_04"
            ),
            CinematicLine(
                CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.FAMILY_EMOTION,
                "Rest, Kael. When this ends, our house will not rule through chains.",
                "استرح يا كايل. حين ينتهي هذا، لن تحكم عائلتنا بالقيود.",
                "Resolute", "مصمم",
                voiceId = "vo_adam_08"
            )
        )
        EnemyArchetype.BOSS_LILITH -> listOf(
            CinematicLine(
                CinematicSpeaker.LILITH, DialogueSide.RIGHT, CinematicMood.MYSTERY,
                "My mirrors shatter… only your true shadow remains. Keep my Clone power — you will need it against Darius.",
                "تتحطم مراياي… ولم يبقَ سوى ظلك الحقيقي. خذ قوة نسخة الظل، فستحتاجها أمام داريوس.",
                "Fading", "متلاشية",
                voiceId = "vo_lilith_04"
            ),
            CinematicLine(
                CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.DARK_CONFRONTATION,
                "No more illusions between us, Lilith.",
                "لا مزيد من الأوهام بيننا يا ليليث.",
                "Focused", "مركز",
                voiceId = "vo_adam_11"
            )
        )
        EnemyArchetype.BOSS_SERAPHINA -> listOf(
            CinematicLine(
                CinematicSpeaker.SERAPHINA, DialogueSide.RIGHT, CinematicMood.FAMILY_EMOTION,
                "You broke my oath without breaking my honor… Phantom Speed is yours. Free our kingdom, Adam.",
                "كسرت عهدي دون أن تكسر شرفي… سرعة الطيف ملكك الآن. حرّر مملكتنا يا آدم.",
                "Peaceful", "هادئة",
                voiceId = "vo_seraphina_04"
            ),
            CinematicLine(
                CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.FAMILY_EMOTION,
                "I swear it by the blade we crossed.",
                "أقسم بذلك النصل الذي تقاطع بيننا.",
                "Devoted", "وفيّ",
                voiceId = "vo_adam_14"
            )
        )
        EnemyArchetype.ROYAL_CAPTAIN -> listOf(
            CinematicLine(
                CinematicSpeaker.GUARD, DialogueSide.RIGHT, CinematicMood.DARK_CONFRONTATION,
                "The Blood Gate falls… Open the bars. Let the Shadow King answer to his son.",
                "سقطت بوابة الدم… افتحوا القضبان. دعوا ملك الظلال يواجه ابنه.",
                "Fallen", "ساقط",
                voiceId = "vo_guard_03"
            )
        )
        EnemyArchetype.BOSS_SHADOW_DRAGON -> listOf(
            CinematicLine(
                CinematicSpeaker.NARRATOR, DialogueSide.RIGHT, CinematicMood.EPIC_FINALE,
                "Obsidian wings fold into silent ash above the battlements. A rare Shadow Dragon Scale settles before Adam's boots.",
                "تنطوي أجنحة السبج رماداً صامتاً فوق الأسوار، وتسقط حرشفة تنين الظلال النادرة عند قدمي آدم.",
                "Triumph", "نصر",
                voiceId = "vo_echo_09"
            )
        )
        EnemyArchetype.BOSS_WARDEN -> listOf(
            CinematicLine(
                CinematicSpeaker.GUARD, DialogueSide.RIGHT, CinematicMood.SUSPENSE_ESCAPE,
                "He never ordered your death, Prince… only that what sleeps in your blood never leave this stone.",
                "لم يأمر الملك بموتك يا أمير… أمرنا فقط ألّا يغادر ما ينام في دمك هذه الحجارة.",
                "Warning", "تحذير",
                voiceId = "vo_guard_02"
            ),
            CinematicLine(
                CinematicSpeaker.ADAM, DialogueSide.LEFT, CinematicMood.DARK_CONFRONTATION,
                "Then it is already too late.",
                "إذن فقد فات الأوان بالفعل.",
                "Cold", "بارد",
                voiceId = "vo_adam_04"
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

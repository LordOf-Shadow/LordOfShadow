package com.lordofshadow.game

data class StoryChapter(
    val id: Int,
    val title: Map<String, String>,
    val synopsis: Map<String, String>,
    val minutes: Int,
    val location: String,
    val weather: WeatherType,
    val enemySet: List<String>,
    val objective: String
) {
    fun localizedTitle(tag: String) = title[tag] ?: title["en"].orEmpty()
    fun localizedSynopsis(tag: String) = synopsis[tag] ?: synopsis["en"].orEmpty()
}

enum class WeatherType { CLEAR, RAIN, FOG, FOREST_MIST, STORM, SNOW, ASH }

object StoryCampaign {
    private fun t(ar: String, en: String, fr: String, es: String, de: String, tr: String) =
        mapOf("ar" to ar, "en" to en, "fr" to fr, "es" to es, "de" to de, "tr" to tr)

    val chapters = listOf(
        StoryChapter(
            1,
            t("السجن الأسود","The Black Prison","La prison noire","La prisión negra","Das schwarze Gefängnis","Kara Zindan"),
            t("يستيقظ آدم مكبلاً. اتُّهم بتدمير بوابة المملكة، لكن القيود الملكية تخفي سرّاً أكبر. اعثر على المفتاح، واجه السجّان، واخرج إلى المطر.","Adam wakes in chains. Accused of destroying the kingdom gate, he discovers the royal restraints hide a deeper secret. Find the key, face the jailer, and escape into the rain.","Adam se réveille enchaîné. Accusé d’avoir détruit la porte du royaume, il découvre un secret derrière ses liens royaux.","Adam despierta encadenado. Acusado de destruir la puerta del reino, descubre un secreto tras sus grilletes.","Adam erwacht in Ketten. Er wird beschuldigt, das Tor zerstört zu haben, doch seine Fesseln verbergen ein Geheimnis.","Adam zincirlerle uyanır. Krallık kapısını yok etmekle suçlanır; ancak kelepçeler daha büyük bir sır saklar."),
            14, "Prison / underground cells", WeatherType.FOG,
            listOf("Prison Warden","Chain Guard","Shadow Hound"), "Escape the prison and recover the royal warrant."
        ),
        StoryChapter(
            2,
            t("مدينة الرماد","The City of Ash","La cité des cendres","La ciudad de ceniza","Die Aschenstadt","Kül Şehri"),
            t("تخرج إلى مدينة تمطر بلا توقف. تنقذ ليان من دورية ملكية وتعرف أن اسمك صار مطارداً في كل الأحياء.","You emerge into a rain-soaked city. Rescue Layan from a royal patrol and learn that your name is wanted in every district.","Vous atteignez une ville noyée sous la pluie. Sauvez Layan d’une patrouille royale.","Llegas a una ciudad empapada. Rescata a Layan de una patrulla real.","Du erreichst eine regengeplagte Stadt. Rette Layan vor einer königlichen Patrouille.","Yağmura boğulmuş şehre çıkarsın. Layan'ı kraliyet devriyesinden kurtar."),
            13, "Ash district / rooftops", WeatherType.RAIN,
            listOf("Royal Patrol","Crossbow Scout","Shield Guard"), "Rescue Layan and cross the flooded market."
        ),
        StoryChapter(
            3,
            t("بوابة الدم","The Blood Gate","La porte du sang","La Puerta de Sangre","Das Bluttor","Kan Kapısı"),
            t("تتعلم اندفاع الظل وتواجه حراس البوابة. خلف الجسر تجد سجلات تثبت أن أمر السجن صدر قبل الكارثة.","You master Shadow Dash and break through the gate guards. Behind the bridge, records show your imprisonment was ordered before the disaster.","Vous maîtrisez l’élan d’ombre et découvrez que l’ordre d’emprisonnement précédait la catastrophe.","Dominas el impulso sombrío y descubres que la orden de prisión llegó antes del desastre.","Du meisterst den Schattenstoß und findest Beweise, dass der Haftbefehl vor dem Unglück kam.","Gölge Atılımı'nı öğrenir ve felaketten önce hapsedilme emrinin verildiğini kanıtlarsın."),
            12, "Fortified bridge", WeatherType.STORM,
            listOf("Pikeman","Royal Archer","Blood Knight"), "Break the gate mechanism and seize the sealed records."
        ),
        StoryChapter(
            4,
            t("حكم الأخ","A Brother's Verdict","Le verdict d’un frère","El veredicto de un hermano","Das Urteil eines Bruders","Bir Kardeşin Hükmü"),
            t("يعترض كايل الطريق بقوة الجليد. تتحول المواجهة إلى مبارزة تكشف أن الأخ يخفي أمراً من الملك.","Kael blocks the pass with frost magic. The duel reveals that your brother is hiding an order from the king.","Kael bloque le passage avec sa magie de glace. Le duel révèle un ordre secret du roi.","Kael bloquea el paso con hielo. El duelo revela una orden secreta del rey.","Kael versperrt den Pass mit Frostmagie. Das Duell enthüllt einen geheimen Befehl.","Kael buz büyüsüyle geçidi kapatır. Düello, kralın gizli emrini ortaya çıkarır."),
            14, "Glacier bridge", WeatherType.SNOW,
            listOf("Frost Guard","Ice Stalker","Kael — Rival Boss"), "Survive Kael's trial and decide whether to spare him."
        ),
        StoryChapter(
            5,
            t("الغابة المحجوبة","The Shrouded Forest","La forêt voilée","El bosque velado","Der verhüllte Wald","Örtülü Orman"),
            t("تقودك آثار ميرا إلى غابة كثيفة الضباب. تواجه وحشاً فاسداً وتكتشف أن لعنة الظلال تتغذى على قلب قديم.","Mira's trail leads into a mist-filled forest. Defeat a corrupted beast and discover that the blight feeds on an ancient heart.","La piste de Mira mène à une forêt brumeuse où une créature corrompue protège un cœur ancien.","El rastro de Mira conduce a un bosque brumoso y a una bestia corrupta.","Miras Spur führt in einen Nebelwald zu einem verdorbenen Ungeheuer.","Mira'nın izi sisli ormana ve yozlaşmış bir canavara götürür."),
            13, "Ancient forest", WeatherType.FOREST_MIST,
            listOf("Corrupted Wolf","Root Wraith","Ancient Brute"), "Find Mira and cleanse the forest shrine."
        ),
        StoryChapter(
            6,
            t("المناجم الغارقة","The Drowned Mines","Les mines noyées","Las minas inundadas","Die versunkenen Minen","Sular Altındaki Madenler"),
            t("تدخل مناجم الحديد بحثاً عن سلاح قادر على كسر درع الملك. الماء يرتفع، والظلال تتحرك تحت السطح.","You descend into iron mines for a weapon able to pierce the king's armor. Water rises while shapes move beneath it.","Vous descendez dans les mines de fer pour trouver une arme capable de percer l’armure du roi.","Desciendes a las minas en busca de un arma capaz de atravesar la armadura real.","Du steigst in die Eisenminen hinab, um eine Waffe gegen die königliche Rüstung zu finden.","Kralın zırhını delebilecek bir silah için demir madenlerine inersin."),
            12, "Flooded iron mines", WeatherType.FOG,
            listOf("Mine Brute","Cave Leech","Blind Sentinel"), "Forge the Eclipse Edge and escape the rising water."
        ),
        StoryChapter(
            7,
            t("قسم اللهب","The Oath of Flame","Le serment des flammes","El juramento de la llama","Der Schwur der Flamme","Alev Yemini"),
            t("يواجهك آزران في ممر بركاني. قوته النارية تتفوق على قوتك، لكن ذكريات الطفولة تكشف سبب انقلابه.","Azran confronts you in a volcanic pass. His flame overwhelms your shadow, while childhood memories reveal why he turned against you.","Azran vous affronte dans un col volcanique. Ses flammes dominent l’ombre et le passé explique sa trahison.","Azran te enfrenta en un paso volcánico; los recuerdos revelan su traición.","Azran stellt dich in einem Vulkantal. Erinnerungen enthüllen seinen Verrat.","Azran volkan geçidinde karşına çıkar; geçmiş anılar ihanetinin nedenini açıklar."),
            14, "Volcanic citadel", WeatherType.ASH,
            listOf("Ash Raider","Flame Knight","Azran — Rival Boss"), "Defeat Azran or earn his reluctant alliance."
        ),
        StoryChapter(
            8,
            t("طريق الرايات","The Road of Banners","La route des bannières","El camino de los estandartes","Der Weg der Banner","Sancaklar Yolu"),
            t("تتحد مع الناجين في طريق القصر. عواصف المطر والبرق ترافق معركة مفتوحة ضد كتائب الملك.","You unite scattered survivors on the road to the palace. Rain and lightning frame a large battle against the king's legions.","Vous rassemblez les survivants sur la route du palais, sous la pluie et les éclairs.","Unes a los supervivientes en el camino al palacio bajo la lluvia y los rayos.","Du vereinst Überlebende auf dem Weg zum Palast in Regen und Blitzen.","Saray yolunda sağ kalanları birleştirir, yağmur ve şimşek altında lejyonlarla savaşırsın."),
            14, "Royal road / ravine", WeatherType.STORM,
            listOf("Royal Legion","Siege Archer","Iron Hound"), "Open the royal road and protect the allied convoy."
        ),
        StoryChapter(
            9,
            t("حصار القصر","The Royal Siege","Le siège royal","El asedio real","Die königliche Belagerung","Kraliyet Kuşatması"),
            t("تصل إلى العاصمة وتقاتل عبر الأسوار والساحات. يجتمع الإخوة أمام القصر ويظهر سر قلب الظلال.","You reach the capital and fight through its walls and courtyards. The siblings reunite as the secret of the Shadow Heart is exposed.","Vous atteignez la capitale. Les frères et sœur se retrouvent tandis que le secret du Cœur des ombres éclate.","Llegas a la capital y los hermanos se reúnen cuando se revela el secreto del Corazón Sombrío.","Du erreichst die Hauptstadt; die Geschwister vereinen sich, als das Geheimnis des Schattenherzens enthüllt wird.","Başkentte surları aşarsın; Gölge Kalbi'nin sırrı açığa çıkarken kardeşler buluşur."),
            15, "Capital / palace outer court", WeatherType.RAIN,
            listOf("Royal Elite","Royal Mage","Palace Juggernaut"), "Break the siege line and reach the throne hall."
        ),
        StoryChapter(
            10,
            t("أبو الظلال","Father of Shadows","Le père des ombres","El padre de las sombras","Vater der Schatten","Gölgelerin Babası"),
            t("تواجه داريوس في ثلاث مراحل: الملك المدرع، سيد الظلال، ثم الأب الذي يعرف الحقيقة كاملة. قرارك يحدد مصير المملكة.","Face Darius in three phases: the armored king, the Shadow Sovereign, and finally the father who knows the whole truth. Your choice decides the kingdom's future.","Affrontez Darius en trois phases : roi cuirassé, souverain des ombres, puis père qui connaît toute la vérité.","Enfréntate a Darius en tres fases. Tu decisión decidirá el futuro del reino.","Stelle dich Darius in drei Phasen. Deine Entscheidung bestimmt die Zukunft des Reiches.","Darius'la üç aşamada yüzleş. Kararın krallığın geleceğini belirleyecek."),
            18, "Throne hall / eclipse arena", WeatherType.STORM,
            listOf("Shadow Captain","Darius — Final Boss"), "Choose: destroy the Shadow Heart, claim the throne, or free your father."
        )
    )

    const val TARGET_MAIN_STORY_MINUTES = 139
}

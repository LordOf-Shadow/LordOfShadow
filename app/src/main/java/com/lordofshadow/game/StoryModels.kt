package com.lordofshadow.game

data class StoryChoice(
    val id: String,
    val text: String,
    val nextSceneId: String,
    val relationshipDelta: Int = 0
)

data class StoryScene(
    val id: String,
    val title: String,
    val narration: String,
    val choices: List<StoryChoice>
)

object ChapterOne {
    val scenes = listOf(
        StoryScene(
            id = "cell",
            title = "السجن الأسود",
            narration = "استيقظ آدم على أرض حجرية باردة. كانت القيود حول معصميه تحمل نقش العائلة الملكية. من خلف الباب جاء صوت الحارس: «أوامر الملك داريوس… لا يخرج أحد».",
            choices = listOf(
                StoryChoice("listen", "استمع إلى الحارس", "guard"),
                StoryChoice("inspect", "افحص القيود والزنزانة", "chains")
            )
        ),
        StoryScene(
            id = "guard",
            title = "صوت خلف الباب",
            narration = "سمع آدم الحارس يذكر أن الملك يخشى القوة التي بدأت تستيقظ داخل ابنه.",
            choices = listOf(StoryChoice("back", "تابع", "cell"))
        ),
        StoryScene(
            id = "chains",
            title = "علامة الظل",
            narration = "توهجت القيود عندما لمسها آدم. امتد ظله عكس اتجاه الضوء، وكأن شيئاً في داخله يجيب عن نداء قديم.",
            choices = listOf(StoryChoice("back", "تابع", "cell"))
        )
    )
}

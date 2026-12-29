package com.lordofshadow.feature.gameplay.config

/**
 * Centralized official developer identity and social link configuration.
 *
 * IMPORTANT: Never invent placeholder URLs. Leave a URL empty until the real
 * official developer link is confirmed; clicking an unconfigured button shows
 * an informative in-app message instead of opening a broken or fabricated page.
 */
enum class SocialPlatform(val id: String, val label: String) {
    INSTAGRAM("instagram", "Instagram"),
    YOUTUBE("youtube", "YouTube"),
    TELEGRAM("telegram", "Telegram"),
    WHATSAPP("whatsapp", "WhatsApp")
}

object DeveloperConfig {
    const val DEVELOPED_BY_LABEL = "DEVELOPED BY"
    const val STUDIO_NAME = "ALSTATH DEVE"
    const val APP_VERSION = "1.0.0"

    /** Populate with verified official HTTPS links before store release. */
    val socialUrls: Map<SocialPlatform, String> = mapOf(
        SocialPlatform.INSTAGRAM to "",
        SocialPlatform.YOUTUBE to "",
        SocialPlatform.TELEGRAM to "",
        SocialPlatform.WHATSAPP to ""
    )

    fun configuredUrlOrNull(platform: SocialPlatform): String? {
        val url = socialUrls[platform]?.trim().orEmpty()
        return url.takeIf { it.startsWith("https://") }
    }
}

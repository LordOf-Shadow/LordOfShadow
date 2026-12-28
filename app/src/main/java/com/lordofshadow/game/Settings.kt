package com.lordofshadow.game

data class GameSettings(
    val languageTag: String = "ar",
    val quality: GraphicsQuality = GraphicsQuality.HIGH,
    val targetFps: Int = 60,
    val musicEnabled: Boolean = true,
    val effectsEnabled: Boolean = true,
    val cinematicBars: Boolean = true
)

enum class GraphicsQuality(val labelKey: String, val renderScale: Float, val shadows: Boolean, val postFx: Boolean) {
    LOW("low", 0.65f, false, false),
    MEDIUM("medium", 0.80f, true, false),
    HIGH("high", 1.00f, true, true),
    ULTRA("ultra", 1.00f, true, true)
}

object SupportedLanguages {
    val all = listOf(
        "ar" to "العربية",
        "en" to "English",
        "fr" to "Français",
        "es" to "Español",
        "de" to "Deutsch",
        "tr" to "Türkçe"
    )
}

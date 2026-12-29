package com.lordofshadow.core.common

data class Vec2(val x: Float, val y: Float) {
    operator fun plus(other: Vec2) = Vec2(x + other.x, y + other.y)
    operator fun minus(other: Vec2) = Vec2(x - other.x, y - other.y)
    operator fun times(scale: Float) = Vec2(x * scale, y * scale)
    fun length(): Float = kotlin.math.sqrt(x * x + y * y)
    fun normalized(): Vec2 {
        val len = length()
        return if (len > 1e-5f) Vec2(x / len, y / len) else Zero
    }
    fun distanceTo(other: Vec2): Float = (this - other).length()

    companion object {
        val Zero = Vec2(0f, 0f)
    }
}

@JvmInline
value class EntityId(val value: String)

@JvmInline
value class RegionId(val value: String)

enum class GameLanguage(val code: String, val label: String) {
    EN("en", "English"),
    AR("ar", "العربية"),
    DE("de", "Deutsch"),
    ES("es", "Español"),
    FR("fr", "Français"),
    RU("ru", "Русский"),
    TR("tr", "Türkçe");

    companion object {
        /** Exact 6 locales exposed in the unified Settings Language tab. */
        val settingsLocales: List<GameLanguage> = listOf(AR, EN, FR, DE, ES, RU)
    }
}

enum class GraphicsQuality(val label: String, val fogLayers: Int, val particleScale: Float) {
    LOW("Low", 1, 0.4f),
    MEDIUM("Balanced", 2, 0.75f),
    HIGH("Cinematic", 3, 1.0f),
    ULTRA("Ultra", 4, 1.35f)
}

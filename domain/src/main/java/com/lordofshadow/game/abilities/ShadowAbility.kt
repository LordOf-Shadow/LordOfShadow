package com.lordofshadow.game.abilities

data class ShadowAbilityDefinition(
    val id: String,
    val name: String,
    val unlockChapter: Int,
    val energyCost: Int,
    val cooldownSeconds: Float,
    val combatDescription: String,
    val limitation: String
)

/** Progression catalogue. Only Shadow Dash is granted by the first cloak trial. */
object ShadowAbilityCatalog {
    val all = listOf(
        ShadowAbilityDefinition("dash", "Shadow Dash", 1, 22, 4.2f, "Short directional burst that crosses a small gap.", "Stops at solid collision and cannot be spammed."),
        ShadowAbilityDefinition("teleport", "Shadow Teleport", 3, 38, 10f, "Blink to a visible shadow anchor.", "Requires a valid landing point and line of sight."),
        ShadowAbilityDefinition("strike", "Shadow Strike", 4, 26, 7f, "A close-range shadow-assisted counter.", "Requires a locked target in melee range."),
        ShadowAbilityDefinition("invisibility", "Shadow Veil", 5, 34, 18f, "Briefly lowers enemy perception.", "Attacking or sprinting ends the veil."),
        ShadowAbilityDefinition("clone", "Shadow Clone", 6, 48, 25f, "Creates a decoy that draws attention.", "Elite hunters can identify the decoy after a delay."),
        ShadowAbilityDefinition("projectile", "Umbral Projectile", 7, 20, 5f, "Ranged shadow bolt.", "Reduced damage against warded enemies."),
        ShadowAbilityDefinition("execution", "Shadow Execution", 8, 55, 28f, "Finisher against a staggered low-health target.", "Cannot execute bosses above their stagger threshold."),
        ShadowAbilityDefinition("shield", "Night Aegis", 9, 42, 22f, "Short frontal barrier against projectiles.", "Does not block rear attacks or heavy grabs."),
        ShadowAbilityDefinition("manipulation", "Shadow Manipulation", 9, 30, 16f, "Move marked mechanisms and environmental objects.", "Only affects objects carrying a shadow sigil."),
        ShadowAbilityDefinition("transformation", "Eclipse Form", 10, 100, 75f, "Temporary ultimate transformation.", "Consumes all energy and has a long cooldown.")
    )

    fun unlockedBy(chapter: Int, ownsCloak: Boolean): List<ShadowAbilityDefinition> =
        if (!ownsCloak) emptyList() else all.filter { it.unlockChapter <= chapter }
}

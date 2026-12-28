package com.lordofshadow.game

data class HeroPower(
    val id: String,
    val name: String,
    val description: String,
    val cooldownSeconds: Float,
    val unlockChapter: Int
)

data class Weapon(
    val id: String,
    val name: String,
    val damage: Int,
    val speed: Float,
    val style: String
)

data class EnemyProfile(
    val id: String,
    val name: String,
    val health: Int,
    val threat: Int,
    val behavior: String
)

object CombatCodex {
    val powers = listOf(
        HeroPower("dash", "Shadow Dash", "Blink through an enemy and leave a damaging shadow trail.", 4f, 1),
        HeroPower("bind", "Umbral Bind", "Root a target briefly with living chains.", 9f, 2),
        HeroPower("veil", "Night Veil", "Reduce incoming damage and become hard to track.", 14f, 3),
        HeroPower("spear", "Eclipse Spear", "Throw a condensed spear of darkness through a line of foes.", 12f, 6),
        HeroPower("eclipse", "Eclipse Form", "Unleash the Shadow Heart for a short ultimate burst.", 60f, 10)
    )

    val weapons = listOf(
        Weapon("royal_sword", "Royal Longsword", 32, 1.0f, "Balanced"),
        Weapon("twin_blades", "Twin Night Blades", 22, 1.65f, "Fast combo"),
        Weapon("greatsword", "Eclipse Greatsword", 58, 0.55f, "Heavy stagger"),
        Weapon("spear", "Storm Pike", 38, 0.85f, "Long reach"),
        Weapon("chainblade", "Chain Blade", 28, 1.15f, "Pull and control"),
        Weapon("recurve_bow", "Ashen Bow", 26, 0.9f, "Ranged precision")
    )

    val enemies = listOf(
        EnemyProfile("warden", "Prison Warden", 90, 2, "Slow heavy strikes"),
        EnemyProfile("patrol", "Royal Patrol", 65, 2, "Sword and shield formation"),
        EnemyProfile("scout", "Crossbow Scout", 42, 3, "Ranged ambush"),
        EnemyProfile("hound", "Shadow Hound", 55, 3, "Fast flanking attacks"),
        EnemyProfile("wraith", "Root Wraith", 70, 4, "Area control and fear"),
        EnemyProfile("frost", "Frost Stalker", 85, 4, "Freezing ground attacks"),
        EnemyProfile("flame", "Flame Knight", 120, 5, "Fire arcs and armor"),
        EnemyProfile("juggernaut", "Palace Juggernaut", 220, 5, "Slow boss-like heavy attacks")
    )
}

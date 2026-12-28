package com.lordofshadow.game

data class CharacterProfile(
    val id: String,
    val name: String,
    val title: String,
    val power: String,
    val powerLevel: Int,
    val storyRole: String
)

object CharacterRoster {
    val all = listOf(
        CharacterProfile("adam", "Adam", "The Exiled Heir", "Shadow Heart / Umbral control", 8,
            "Framed for the destruction of the Blood Gate. His prison chains were built to suppress the power inside him."),
        CharacterProfile("darius", "Darius", "King of the Eclipse", "Royal Dominion / Absolute Shadow", 10,
            "Adam's father. He ordered the imprisonment to keep the Shadow Heart dormant, but his secret sacrifices destroyed the family."),
        CharacterProfile("azran", "Azran", "The Firstborn", "Crownfire / Volcanic flame", 9,
            "The eldest brother wants the throne and believes fear is the only thing holding the kingdom together."),
        CharacterProfile("kael", "Kael", "The Frostbound", "Winter Dominion / Ice control", 9,
            "The second brother guards the northern pass and carries the king's hidden order."),
        CharacterProfile("mira", "Mira", "The Last Light", "Lumen healing / Truth sight", 7,
            "The younger sister sees fragments of possible futures and can reveal hidden paths."),
        CharacterProfile("layan", "Layan", "The Rainblade", "Twin blades / Storm agility", 8,
            "A rebel fighter who knows the city routes and distrusts every member of the royal family.")
    )
}

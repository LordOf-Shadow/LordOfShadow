package com.cinematiclife.core.common

/** Stable identifiers shared by game data, manifests and runtime systems. */
@JvmInline
value class GameId(val value: String) {
    init { require(value.matches(Regex("[a-z][a-z0-9_.-]{2,63}"))) { "Invalid game id: $value" } }
    override fun toString(): String = value
}

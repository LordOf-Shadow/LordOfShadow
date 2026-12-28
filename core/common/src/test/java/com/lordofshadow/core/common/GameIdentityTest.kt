package com.cinematiclife.core.common

import org.junit.Assert.*
import org.junit.Test

class GameIdentityTest {
    @Test fun acceptsStableIds() { assertEquals("protagonist_001", GameId("protagonist_001").value) }
    @Test(expected = IllegalArgumentException::class) fun rejectsUnstableIds() { GameId("Not valid / path") }
}

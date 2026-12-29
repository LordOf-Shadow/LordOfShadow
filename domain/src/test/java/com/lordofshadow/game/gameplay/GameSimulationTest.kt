package com.lordofshadow.game.gameplay

import com.lordofshadow.core.common.GameLanguage
import com.lordofshadow.core.common.Vec2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameSimulationTest {
    @Test
    fun prisonBlueprintIncludesChainWardenBoss() {
        val prison = WorldBlueprint.buildPrison(null, GameLanguage.AR)
        val boss = prison.guards.firstOrNull { it.isBoss }
        assertTrue(boss != null && boss.alive)
        assertEquals(AudioCue.AMBIENT_PRISON_DRONE, prison.activeAmbientCue)
    }

    @Test
    fun gateStaysLockedWhileBossLivesEvenWithKey() {
        val prison = WorldBlueprint.buildPrison(
            CheckpointData(region = GameRegion.PRISON, playerX = 1100f, playerY = 435f, hasKey = true, bossDefeated = false),
            GameLanguage.EN
        )
        val res = GameSimulation.triggerInteract(prison, GameLanguage.EN)
        assertFalse(res.state.gateOpened)
    }

    @Test
    fun cryptThreeSealsUnlockShadowCloakAndDash() {
        var state = WorldBlueprint.buildCrypt(null, GameLanguage.AR)
        for (seal in state.seals) {
            state = state.copy(player = state.player.copy(x = seal.x, y = seal.y))
            state = GameSimulation.triggerInteract(state, GameLanguage.AR).state
        }
        assertTrue(state.seals.all { it.activated })

        val altar = state.cloakPedestalPosition!!
        state = state.copy(player = state.player.copy(x = altar.x, y = altar.y))
        val win = GameSimulation.triggerInteract(state, GameLanguage.AR)
        assertTrue(win.state.player.hasCloak)
        assertTrue(win.state.player.dashUnlocked)
        assertEquals(GameScreenMode.VICTORY, win.state.screenMode)
        assertTrue(win.events.contains(AudioCue.CLOAK_REVEAL_MUSIC))
    }

    @Test
    fun parryAndDodgeActionsRespondCleanly() {
        val start = WorldBlueprint.buildPrison(null, GameLanguage.AR)
        val parried = GameSimulation.triggerParry(start).state
        assertTrue(parried.player.parryTimer > 0f)

        val dashed = GameSimulation.triggerDash(start, GameLanguage.AR).state
        assertTrue(dashed.player.dashTimer > 0f)
        assertTrue(dashed.player.invulnTimer > 0f)

        val lockedStart = start.copy(player = start.player.copy(dashUnlocked = false))
        val dodged = GameSimulation.triggerDash(lockedStart, GameLanguage.AR).state
        assertTrue(dodged.player.dodgeTimer > 0f)
        assertTrue(dodged.player.invulnTimer > 0f)
    }

    @Test
    fun checkpointSnapshotPreservesProgress() {
        val prison = WorldBlueprint.buildPrison(
            CheckpointData(region = GameRegion.PRISON, playerX = 500f, playerY = 400f, hasKey = true, bossDefeated = true, evidenceRead = true),
            GameLanguage.AR
        )
        val snap = GameSimulation.snapshot(prison)
        assertTrue(snap.hasKey)
        assertTrue(snap.bossDefeated)
        assertTrue(snap.evidenceRead)
        assertTrue(snap.hasSavedProgress)
        assertEquals(Vec2(500f, 400f), Vec2(snap.playerX, snap.playerY))
    }
}

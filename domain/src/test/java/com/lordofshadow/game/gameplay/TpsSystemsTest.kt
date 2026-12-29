package com.lordofshadow.game.gameplay

import com.lordofshadow.core.animation.AnimationStateMachine
import com.lordofshadow.core.animation.CharacterAnimState
import com.lordofshadow.core.common.GameLanguage
import com.lordofshadow.core.common.Vec2
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TpsSystemsTest {

    @Test
    fun metalFragmentPickupAdvancesPrisonMissionAndGrantsRewards() {
        val base = WorldBlueprint.buildPrison(null, GameLanguage.AR)
        val frag = base.metalFragmentPosition!!
        val near = base.copy(player = base.player.copy(x = frag.x, y = frag.y))
        val res = GameSimulation.triggerInteract(near, GameLanguage.AR)
        assertTrue(res.state.player.metalFragmentCollected)
        assertEquals(base.player.gold + 35, res.state.player.gold)
        assertTrue(res.checkpointToSave?.metalFragmentCollected == true)
    }

    @Test
    fun shadowStrikeConsumesEnergyHitsNearbyEnemyAndStartsCooldown() {
        val base = WorldBlueprint.buildPrison(null, GameLanguage.EN)
        val guard = base.guards.first { !it.isBoss }
        val positioned = base.copy(player = base.player.copy(x = guard.x - 90f, y = guard.y, energy = 100f))
        val res = GameSimulation.triggerShadowStrike(positioned, GameLanguage.EN)
        val damaged = res.state.guards.first { it.id == guard.id }
        assertTrue("Shadow Strike must deal heavy damage", damaged.health < guard.health)
        assertTrue("Shadow Strike must consume mana", res.state.player.energy < 100f)
        assertTrue("Shadow Strike must trigger cooldown", res.state.player.shadowStrikeCooldown > 0f)
    }

    @Test
    fun shadowCloakAndDetectionApplyTimersAndCosts() {
        val base = WorldBlueprint.buildPrison(null, GameLanguage.AR)
        val cloakRes = GameSimulation.triggerShadowCloak(base, GameLanguage.AR)
        assertTrue(cloakRes.state.player.shadowCloakActiveTimer > 4f)
        assertTrue(cloakRes.state.player.isCrouching)

        val senseRes = GameSimulation.triggerShadowDetection(cloakRes.state)
        assertTrue(senseRes.state.player.shadowSenseTimer > 5f)
    }

    @Test
    fun potionHealsPlayerAndDecrementsCount() {
        val base = WorldBlueprint.buildPrison(null, GameLanguage.AR)
        val hurt = base.copy(player = base.player.copy(health = 40f, energy = 50f, potions = 5))
        val res = GameSimulation.usePotion(hurt, GameLanguage.AR)
        assertEquals(4, res.state.player.potions)
        assertEquals(85f, res.state.player.health, 0.01f)
        assertEquals(85f, res.state.player.energy, 0.01f)
    }

    @Test
    fun animationStateMachineCoversAllTpsStatesAndBlends() {
        assertEquals(CharacterAnimState.DEATH, AnimationStateMachine.resolvePlayerState(0f, false, 0f, 0f, isDead = true))
        assertEquals(CharacterAnimState.HIT, AnimationStateMachine.resolvePlayerState(0f, false, 0f, 0f, hitFlashTimer = 0.2f))
        assertEquals(CharacterAnimState.SHADOW_STRIKE, AnimationStateMachine.resolvePlayerState(0f, false, 0f, 0f, shadowStrikeTimer = 0.2f))
        assertEquals(CharacterAnimState.SHADOW_DASH, AnimationStateMachine.resolvePlayerState(0f, false, 0f, 0.2f))
        assertEquals(CharacterAnimState.BLOCK, AnimationStateMachine.resolvePlayerState(0f, false, 0f, 0f, parryTimer = 0.2f))
        assertEquals(CharacterAnimState.ATTACK_COMBO, AnimationStateMachine.resolvePlayerState(0f, false, 0.2f, 0f, comboStep = 1))
        assertEquals(CharacterAnimState.SPRINT, AnimationStateMachine.resolvePlayerState(220f, false, 0f, 0f, isSprinting = true))
        assertFalse(AnimationStateMachine.canInterrupt(CharacterAnimState.DEATH, CharacterAnimState.IDLE))
        val blend = AnimationStateMachine.blend(CharacterAnimState.IDLE, CharacterAnimState.RUN, 0.08f)
        assertEquals(0.5f, blend.blendWeight, 0.01f)
    }

    @Test
    fun prisonStaircaseRaisesPlayerElevationSmoothly() {
        val base = WorldBlueprint.buildPrison(null, GameLanguage.EN)
        val onStairs = base.copy(
            gateOpened = true,
            lockedGateBounds = null,
            player = base.player.copy(x = 1090f, y = 435f, yHeight = 0f)
        )
        val res = GameSimulation.step(onStairs, 1f, 0f, 0.05f, GameLanguage.EN)
        assertTrue("Adam's elevation must rise on the portal stairs", res.state.player.yHeight > 0.1f)
    }

    @Test
    fun checkpointSnapshotPreservesNewRpgAndMissionFields() {
        val base = WorldBlueprint.buildPrison(null, GameLanguage.AR)
        val modified = base.copy(
            player = base.player.copy(
                health = 72f,
                metalFragmentCollected = true,
                level = 3,
                gold = 450,
                shadowShards = 60,
                potions = 2
            )
        )
        val snap = GameSimulation.snapshot(modified)
        assertEquals(72f, snap.playerHealth, 0.01f)
        assertTrue(snap.metalFragmentCollected)
        assertEquals(3, snap.level)
        assertEquals(450, snap.gold)
        assertEquals(60, snap.shadowShards)
        assertEquals(2, snap.potions)
    }
}

package com.lordofshadow.game.gameplay

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class PrisonEscapeSessionTest {
    @Test fun prisonEscapeAndCloakTrialCanBeCompleted() {
        val session = PrisonEscapeSession()

        moveTo(session, WorldPoint(-1.25f, 0.55f))
        session.interact()
        assertEquals(MissionStage.DISTRACT_GUARD, session.snapshot().stage)

        session.throwScrap()
        assertEquals(MissionStage.STEAL_KEY, session.snapshot().stage)
        session.toggleSneak()
        moveTo(session, WorldPoint(0f, -1.45f))
        session.interact()
        assertTrue(session.snapshot().hasGuardKey)
        assertEquals(MissionStage.UNLOCK_GATE, session.snapshot().stage)

        session.interact()
        assertTrue(session.snapshot().gateOpen)
        assertEquals(MissionStage.ESCAPE_PRISON, session.snapshot().stage)

        session.toggleSneak()
        moveTo(session, WorldPoint(0f, -13.0f))
        assertEquals(WorldArea.SHADOW_SANCTUM, session.snapshot().area)
        assertEquals(MissionStage.FIND_RUNE_SEALS, session.snapshot().stage)

        listOf(
            WorldPoint(-1.65f, -3.7f),
            WorldPoint(1.65f, -5.15f),
            WorldPoint(0f, -7.15f)
        ).forEach { rune ->
            moveTo(session, rune)
            session.interact()
        }
        assertEquals(3, session.snapshot().runesFound)
        assertEquals(MissionStage.CLAIM_CLOAK, session.snapshot().stage)

        moveTo(session, WorldPoint(0f, -8.35f))
        session.interact()
        assertTrue(session.snapshot().hasShadowCloak)
        assertEquals(MissionStage.COMPLETE, session.snapshot().stage)
        assertFalse(session.snapshot().shadowEnergy < 99f)
    }

    @Test fun checkpointRestoresMissionProgress() {
        val session = PrisonEscapeSession()
        moveTo(session, WorldPoint(-1.25f, 0.55f))
        session.interact()
        val encoded = session.exportState()
        val restored = PrisonEscapeSession(encoded)
        assertEquals(MissionStage.DISTRACT_GUARD, restored.snapshot().stage)
        assertTrue(restored.snapshot().hasMetalShard)
        assertEquals(session.snapshot().player, restored.snapshot().player)
    }

    @Test fun keyCannotBeStolenWithoutCrouching() {
        val session = PrisonEscapeSession()
        moveTo(session, WorldPoint(-1.25f, 0.55f))
        session.interact()
        session.throwScrap()
        moveTo(session, WorldPoint(0f, -1.45f))
        session.interact()
        assertFalse(session.snapshot().hasGuardKey)
        assertEquals(MissionStage.STEAL_KEY, session.snapshot().stage)
    }

    private fun moveTo(session: PrisonEscapeSession, target: WorldPoint) {
        val startingArea = session.snapshot().area
        repeat(1200) {
            val snapshot = session.snapshot()
            if (snapshot.area != startingArea) return
            val p = snapshot.player
            val dx = target.x - p.x
            val dz = target.z - p.z
            val distance = hypot(dx, dz)
            if (distance <= 0.38f) return
            session.update(dx / distance, dz / distance, 0.05f)
        }
    }
}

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
        val reveal = GameSimulation.triggerInteract(state, GameLanguage.AR)
        assertTrue(reveal.state.player.hasCloak)
        assertTrue(reveal.state.player.dashUnlocked)
        assertTrue(reveal.state.gateOpened)
        assertTrue(reveal.state.exitPosition != null)
        assertEquals(GameScreenMode.PLAYING, reveal.state.screenMode)
        assertTrue(reveal.events.contains(AudioCue.CLOAK_REVEAL_MUSIC))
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

    @Test
    fun allEightRegionsBuildWithWallsEnemiesAndTorches() {
        val allArchetypes = mutableSetOf<EnemyArchetype>()
        for (region in GameRegion.entries) {
            val world = WorldBlueprint.buildRegion(region, null, GameLanguage.AR)
            assertEquals(region, world.region)
            assertTrue("${region.name} should have walls", world.walls.isNotEmpty())
            assertTrue("${region.name} should have guards", world.guards.isNotEmpty())
            assertTrue("${region.name} should have torches", world.torches.isNotEmpty())
            assertTrue("${region.name} should have objective", world.objectiveText.isNotBlank())
            world.guards.forEach { allArchetypes += it.archetype }
        }
        assertTrue(allArchetypes.size >= 8)
    }

    @Test
    fun shroudedForestContainsTreesAndShadowBeasts() {
        val forest = WorldBlueprint.buildRegion(GameRegion.SHROUDED_FOREST, null, GameLanguage.EN)
        assertTrue(forest.region.isForest)
        assertTrue(forest.biomeProps.any { it.kind == BiomePropKind.TREE })
        assertTrue(forest.guards.any { it.archetype == EnemyArchetype.SHADOW_BEAST })
        assertEquals(3, forest.seals.size)
        assertEquals(AudioCue.AMBIENT_FOREST_NIGHT, forest.activeAmbientCue)
    }

    @Test
    fun defeatingDariusOpensChapterNinePortalAndCoreAbsorptionTriggersVictory() {
        val throne = WorldBlueprint.buildRegion(GameRegion.ROYAL_THRONE, null, GameLanguage.AR)
        val darius = throne.guards.first { it.id == "boss_darius" }
        val nearDarius = throne.copy(
            player = throne.player.copy(x = darius.x - 42f, y = darius.y, facingAngle = 0f),
            guards = throne.guards.map { if (it.id == darius.id) it.copy(health = 10f) else it }
        )
        val result = GameSimulation.triggerStrike(nearDarius, GameLanguage.AR)
        assertEquals(GameScreenMode.PLAYING, result.state.screenMode)
        assertTrue(result.state.bossDefeated)
        assertTrue(result.state.gateOpened)
        assertTrue(result.state.exitPosition != null)

        val sanctuary = WorldBlueprint.buildRegion(GameRegion.OATH_OF_FLAME, null, GameLanguage.EN)
        val altar = sanctuary.cloakPedestalPosition!!
        val atAltar = sanctuary.copy(player = sanctuary.player.copy(x = altar.x, y = altar.y))
        val finale = GameSimulation.triggerInteract(atAltar, GameLanguage.EN)
        assertEquals(GameScreenMode.VICTORY, finale.state.screenMode)
        assertTrue(finale.state.player.shadowCoreAbsorbed)
        assertTrue(finale.state.dialogue?.text?.contains("The heir has awakened") == true)
    }

    @Test
    fun siblingBossesUnlockDashCloneAndPhantomSpeed() {
        val frost = WorldBlueprint.buildRegion(GameRegion.FROST_BRIDGE, null, GameLanguage.EN)
        val kael = frost.guards.first { it.id == "boss_kael" }
        val kaelRes = GameSimulation.triggerStrike(
            frost.copy(
                player = frost.player.copy(x = kael.x - 40f, y = kael.y, dashUnlocked = false),
                guards = frost.guards.map { if (it.id == kael.id) it.copy(health = 10f) else it }
            ),
            GameLanguage.EN
        )
        assertTrue(kaelRes.state.player.dashUnlocked)

        val banners = WorldBlueprint.buildRegion(GameRegion.ROAD_OF_BANNERS, null, GameLanguage.EN)
        val lilith = banners.guards.first { it.id == "boss_lilith" }
        val lilithRes = GameSimulation.triggerStrike(
            banners.copy(
                player = banners.player.copy(x = lilith.x - 40f, y = lilith.y),
                guards = banners.guards.map { if (it.id == lilith.id) it.copy(health = 10f) else it }
            ),
            GameLanguage.EN
        )
        assertTrue(lilithRes.state.player.shadowCloneUnlocked)

        val siege = WorldBlueprint.buildRegion(GameRegion.ROYAL_SIEGE, null, GameLanguage.EN)
        val seraphina = siege.guards.first { it.id == "boss_seraphina" }
        val seraRes = GameSimulation.triggerStrike(
            siege.copy(
                player = siege.player.copy(x = seraphina.x - 40f, y = seraphina.y),
                guards = siege.guards.map { if (it.id == seraphina.id) it.copy(health = 10f) else it }
            ),
            GameLanguage.EN
        )
        assertTrue(seraRes.state.player.phantomSpeedUnlocked)
    }

    @Test
    fun prisonBlueprintIncludesExtraGuardsAndChainWardenBoss() {
        val prison = WorldBlueprint.buildPrison(null, GameLanguage.AR)
        val boss = prison.guards.firstOrNull { it.isBoss }
        assertTrue(boss != null && boss.alive)
        assertTrue("Prison should have at least 6 enemies including boss", prison.guards.size >= 6)
        assertTrue(prison.guards.any { it.archetype == EnemyArchetype.ARCHER })
        assertTrue(prison.guards.any { it.archetype == EnemyArchetype.ELITE_GUARD })
        assertTrue(prison.guards.any { it.archetype == EnemyArchetype.SHADOW_BEAST })
        assertEquals(AudioCue.AMBIENT_PRISON_DRONE, prison.activeAmbientCue)
    }

    @Test
    fun swordDrawAnimationProgressesSmoothlyOnCombatAction() {
        val prison = WorldBlueprint.buildPrison(null, GameLanguage.AR)
        assertEquals(0f, prison.player.swordDrawProgress)
        val struck = GameSimulation.triggerStrike(prison, GameLanguage.AR).state
        assertTrue(struck.player.swordDrawnTimer > 0f)
        assertTrue(struck.player.swordDrawFlashTimer > 0f)

        var state = struck
        repeat(6) {
            state = GameSimulation.step(state, 0f, 0f, 0.04f, GameLanguage.AR).state
        }
        assertTrue("Sword draw should progress smoothly toward drawn pose", state.player.swordDrawProgress > 0.7f)
    }

    @Test
    fun portalTransitionIsBlockedByWallBetweenPlayerAndExit() {
        val prison = WorldBlueprint.buildPrison(
            CheckpointData(region = GameRegion.PRISON, playerX = 1290f, playerY = 435f, hasKey = true, bossDefeated = true, gateOpened = true),
            GameLanguage.EN
        )
        // Put a solid divider right between player and exit
        val walled = prison.copy(
            player = prison.player.copy(x = 1245f, y = 435f),
            walls = prison.walls + com.lordofshadow.game.world.RectBounds(1265f, 350f, 1280f, 520f)
        )
        val res = GameSimulation.step(walled, 0f, 0f, 0.016f, GameLanguage.EN)
        assertEquals(GameRegion.PRISON, res.state.region)
    }

    @Test
    fun regionOrderLinksExactNineChapterMasterStory() {
        val chain = generateSequence(GameRegion.PRISON) { it.nextRegion() }.toList()
        assertEquals(9, chain.size)
        assertEquals(GameRegion.PRISON, chain[0])
        assertEquals(GameRegion.SHROUDED_FOREST, chain[1])
        assertEquals(GameRegion.FROST_BRIDGE, chain[2])
        assertEquals(GameRegion.ROAD_OF_BANNERS, chain[3])
        assertEquals(GameRegion.ROYAL_SIEGE, chain[4])
        assertEquals(GameRegion.CRYPT, chain[5])
        assertEquals(GameRegion.BLOOD_GATE, chain[6])
        assertEquals(GameRegion.ROYAL_THRONE, chain[7])
        assertEquals(GameRegion.OATH_OF_FLAME, chain[8])
    }
}

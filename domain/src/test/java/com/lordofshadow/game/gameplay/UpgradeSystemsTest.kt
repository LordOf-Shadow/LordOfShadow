package com.lordofshadow.game.gameplay

import com.lordofshadow.core.common.GameLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpgradeSystemsTest {

    @Test
    fun weaponCatalogCoversSixCategoriesAndEighteenWeapons() {
        assertEquals(6, WeaponCategory.entries.size)
        assertEquals(18, WeaponCatalog.weapons.size)
        for (cat in WeaponCategory.entries) {
            assertEquals(
                "Category ${cat.name} should have 3 weapons",
                3,
                WeaponCatalog.weapons.count { it.category == cat }
            )
        }
        assertEquals(7, WeaponCatalog.inventoryItems.size)
    }

    @Test
    fun weaponStatsScaleAndUpgradeCostsCapAtFive() {
        val weapon = WeaponCatalog.byId("blacksteel_longsword")
        val base = WeaponCatalog.statsFor(weapon, 0)
        val plusThree = WeaponCatalog.statsFor(weapon, 3)
        val clamped = WeaponCatalog.statsFor(weapon, 99)

        assertTrue(plusThree.damage > base.damage)
        assertTrue(plusThree.attackSpeed > base.attackSpeed)
        assertTrue(plusThree.critChance > base.critChance)
        assertTrue(plusThree.critMultiplier > base.critMultiplier)
        assertEquals(WeaponCatalog.MAX_UPGRADE_LEVEL, clamped.upgradeLevel)

        val cost0 = WeaponCatalog.upgradeCost(weapon, 0)
        val cost2 = WeaponCatalog.upgradeCost(weapon, 2)
        assertNotNull(cost0)
        assertNotNull(cost2)
        assertTrue(cost2!!.gold > cost0!!.gold)
        assertTrue(cost2.shards > cost0.shards)
        assertNull(WeaponCatalog.upgradeCost(weapon, WeaponCatalog.MAX_UPGRADE_LEVEL))
    }

    @Test
    fun weaponUnlockGatingHonorsLevelBossAndShadowCore() {
        val kaelBlade = WeaponCatalog.byId("kael_frost_claymore")
        assertFalse(WeaponCatalog.isUnlocked(kaelBlade, playerLevel = 5, defeatedBossIds = emptySet(), shadowCoreAbsorbed = false))
        assertFalse(WeaponCatalog.isUnlocked(kaelBlade, playerLevel = 2, defeatedBossIds = setOf("boss_kael"), shadowCoreAbsorbed = false))
        assertTrue(WeaponCatalog.isUnlocked(kaelBlade, playerLevel = 3, defeatedBossIds = setOf("boss_kael"), shadowCoreAbsorbed = false))

        val sovereign = WeaponCatalog.byId("lord_of_shadow_sovereign")
        assertFalse(WeaponCatalog.isUnlocked(sovereign, playerLevel = 10, defeatedBossIds = setOf("boss_darius"), shadowCoreAbsorbed = false))
        assertTrue(WeaponCatalog.isUnlocked(sovereign, playerLevel = 7, defeatedBossIds = emptySet(), shadowCoreAbsorbed = true))
    }

    @Test
    fun missionCatalogCoversThirtyNineMissionsAndSequentialUnlocks() {
        assertEquals(39, MissionCatalog.allMissions.size)
        assertEquals(9, MissionCatalog.storyChapterOrder().size)
        assertTrue(MissionCatalog.isChapterUnlocked(GameRegion.PRISON, emptySet()))
        assertFalse(MissionCatalog.isChapterUnlocked(GameRegion.SHROUDED_FOREST, emptySet()))
        assertTrue(MissionCatalog.isChapterUnlocked(GameRegion.SHROUDED_FOREST, setOf(GameRegion.SHROUDED_FOREST.name)))
        assertEquals(GameRegion.PRISON, MissionCatalog.prerequisiteChapter(GameRegion.SHROUDED_FOREST))
        assertNull(MissionCatalog.prerequisiteChapter(GameRegion.PRISON))
    }

    @Test
    fun purchaseEquipAndUpgradeWeaponEnforceEconomyAndOwnership() {
        val baseCp = CheckpointData(gold = 500, shadowShards = 60, level = 3)
        // Cannot equip unowned weapon
        assertNull(GameSimulation.equipWeapon(baseCp, "blacksteel_longsword"))
        // Cannot buy boss-locked weapon even with funds
        assertNull(GameSimulation.purchaseWeapon(baseCp, "kael_frost_claymore"))

        val bought = GameSimulation.purchaseWeapon(baseCp, "blacksteel_longsword")
        assertNotNull(bought)
        assertEquals("blacksteel_longsword", bought!!.equippedWeaponId)
        assertTrue("blacksteel_longsword" in bought.purchasedWeaponIds)
        assertEquals(500 - 140, bought.gold)
        assertEquals(60 - 10, bought.shadowShards)

        // Cannot re-buy owned weapon
        assertNull(GameSimulation.purchaseWeapon(bought, "blacksteel_longsword"))

        val upgraded = GameSimulation.upgradeWeapon(bought, "blacksteel_longsword")
        assertNotNull(upgraded)
        assertEquals(1, upgraded!!.weaponUpgrades["blacksteel_longsword"])

        val swappedBack = GameSimulation.equipWeapon(upgraded, WeaponCatalog.STARTER_WEAPON_ID)
        assertNotNull(swappedBack)
        assertEquals(WeaponCatalog.STARTER_WEAPON_ID, swappedBack!!.equippedWeaponId)
    }

    @Test
    fun useEnergyPotionRestoresShadowEnergyAndDecrementsInventory() {
        val prison = WorldBlueprint.buildPrison(null, GameLanguage.EN).let {
            it.copy(player = it.player.copy(energy = 20f, maxEnergy = 100f, energyPotions = 2, potionCooldown = 0f))
        }
        val res = GameSimulation.useEnergyPotion(prison, GameLanguage.EN)
        assertEquals(80f, res.state.player.energy, 0.01f)
        assertEquals(1, res.state.player.energyPotions)
        assertTrue(res.events.contains(AudioCue.SFX_SHADOW_MAGIC))

        // Cooldown prevents double drink
        val blocked = GameSimulation.useEnergyPotion(res.state, GameLanguage.EN)
        assertEquals(1, blocked.state.player.energyPotions)
    }

    @Test
    fun autoEscapeTraversesAllFifteenBeatsShowsKeyCloseUpAndHandsOffInPrison() {
        var state = WorldBlueprint.buildPrison(null, GameLanguage.EN).copy(
            screenMode = GameScreenMode.AUTO_ESCAPE,
            autoEscapeBeatIndex = 0,
            autoEscapeBeatTimer = 0f,
            pendingKeyCloseUp = false
        )
        assertEquals(15, EscapeBeat.entries.size)

        var sawKeyCloseUp = false
        var steps = 0
        while (state.screenMode == GameScreenMode.AUTO_ESCAPE && steps < 400) {
            val res = GameSimulation.stepAutoEscape(state, 0.25f, GameLanguage.EN)
            state = res.state
            if (state.pendingKeyCloseUp) sawKeyCloseUp = true
            steps++
        }

        assertTrue("Key close-up beat should trigger during escape", sawKeyCloseUp)
        assertEquals(GameScreenMode.PLAYING, state.screenMode)
        assertEquals(GameRegion.PRISON, state.region)
        assertTrue(state.player.hasKey)
        assertTrue("prison_key" in state.collectedItemIds)
        assertTrue("ch1_m1_escape" in state.completedMissionIds)
        assertTrue(state.openingCinematicWatched)
        assertFalse(state.pendingKeyCloseUp)
    }

    @Test
    fun equippedWeaponScalesStrikeDamageInCombat() {
        val basePrison = WorldBlueprint.buildPrison(null, GameLanguage.EN)
        val target = basePrison.guards.first { !it.isBoss && it.alive }

        val starterWorld = basePrison.copy(
            player = basePrison.player.copy(
                x = target.x - 36f,
                y = target.y,
                facingAngle = 0f,
                equippedWeaponId = WeaponCatalog.STARTER_WEAPON_ID
            )
        )
        val heavyWorld = starterWorld.copy(
            player = starterWorld.player.copy(
                equippedWeaponId = "obsidian_bastard",
                purchasedWeaponIds = setOf(WeaponCatalog.STARTER_WEAPON_ID, "obsidian_bastard"),
                weaponUpgrades = mapOf("obsidian_bastard" to 3)
            )
        )

        val starterAfter = GameSimulation.triggerStrike(starterWorld, GameLanguage.EN).state.guards.first { it.id == target.id }
        val heavyAfter = GameSimulation.triggerStrike(heavyWorld, GameLanguage.EN).state.guards.first { it.id == target.id }
        val starterDmg = target.health - starterAfter.health
        val heavyDmg = target.health - heavyAfter.health

        assertTrue("Upgraded greatsword ($heavyDmg) should deal more damage than starter blade ($starterDmg)", heavyDmg > starterDmg * 2f)
    }

    @Test
    fun bloodGateOptionalDragonDropsScaleWithoutUnlockingGateBeforeGeneralFalls() {
        val bloodGate = WorldBlueprint.buildRegion(GameRegion.BLOOD_GATE, null, GameLanguage.EN)
        val dragon = bloodGate.guards.firstOrNull { it.id == "boss_shadow_dragon" }
        val general = bloodGate.guards.firstOrNull { it.id == "boss_royal_general" }
        assertNotNull("BLOOD_GATE must spawn rare boss_shadow_dragon", dragon)
        assertNotNull("BLOOD_GATE must spawn boss_royal_general", general)

        // Defeating the optional Shadow Dragon grants dragon_scale and mission ch7_m2_dragon
        val nearDragon = bloodGate.copy(
            player = bloodGate.player.copy(x = dragon!!.x - 36f, y = dragon.y, facingAngle = 0f, hasKey = true),
            guards = bloodGate.guards.map { if (it.id == dragon.id) it.copy(health = 5f) else it }
        )
        val dragonRes = GameSimulation.triggerStrike(nearDragon, GameLanguage.EN)
        assertTrue("boss_shadow_dragon" in dragonRes.state.defeatedBossIds)
        assertTrue("dragon_scale" in dragonRes.state.collectedItemIds)
        assertTrue("ch7_m2_dragon" in dragonRes.state.completedMissionIds)
        assertFalse("Gate boss flag should remain false while Royal General lives", dragonRes.state.bossDefeated)

        // Gate stays locked while Royal General still lives even after dragon falls
        val gatePos = dragonRes.state.gatePosition!!
        val atGateWhileGeneralLives = dragonRes.state.copy(
            player = dragonRes.state.player.copy(x = gatePos.x - 20f, y = gatePos.y, hasKey = true)
        )
        val lockedPrompt = GameSimulation.resolveInteractPrompt(atGateWhileGeneralLives, GameLanguage.EN)
        assertEquals("Defeat Boss", lockedPrompt?.label)
        assertFalse(GameSimulation.triggerInteract(atGateWhileGeneralLives, GameLanguage.EN).state.gateOpened)

        // Once Royal General falls, gate unlocks even if Shadow Dragon were still alive
        val nearGeneral = bloodGate.copy(
            player = bloodGate.player.copy(x = general!!.x - 36f, y = general.y, facingAngle = 0f, hasKey = true),
            guards = bloodGate.guards.map { if (it.id == general.id) it.copy(health = 5f) else it }
        )
        val generalRes = GameSimulation.triggerStrike(nearGeneral, GameLanguage.EN)
        assertTrue(generalRes.state.bossDefeated)
        val atGateAfterGeneral = generalRes.state.copy(
            player = generalRes.state.player.copy(x = gatePos.x - 20f, y = gatePos.y, hasKey = true)
        )
        assertEquals("Unlock Gate", GameSimulation.resolveInteractPrompt(atGateAfterGeneral, GameLanguage.EN)?.label)
        assertTrue(GameSimulation.triggerInteract(atGateAfterGeneral, GameLanguage.EN).state.gateOpened)
    }

    @Test
    fun jumpAppliesImpulseGravityLandingSquashAndCooldown() {
        val prison = WorldBlueprint.buildPrison(null, GameLanguage.EN)
        val jumped = GameSimulation.triggerJump(prison)
        assertTrue("Jump should apply upward velocity", jumped.state.player.verticalVelocity > 0f)
        assertTrue("Jump should start cooldown", jumped.state.player.jumpCooldown > 0f)

        // Second jump immediately blocked by cooldown
        val doubleJump = GameSimulation.triggerJump(jumped.state)
        assertEquals(jumped.state.player.verticalVelocity, doubleJump.state.player.verticalVelocity, 0.001f)

        var state = jumped.state
        var peakHeight = state.player.yHeight
        var landedWithSquash = false
        repeat(80) {
            state = GameSimulation.step(state, 0f, 0f, 0.02f, GameLanguage.EN).state
            if (state.player.yHeight > peakHeight) peakHeight = state.player.yHeight
            if (state.player.landingSquash > 0f) landedWithSquash = true
        }
        assertTrue("Player should rise above ground during jump (peak=$peakHeight)", peakHeight > 1.0f)
        assertTrue("Player should settle back to ground", state.player.yHeight <= 0.05f)
        assertTrue("Landing should trigger squash feedback", landedWithSquash)
    }

    @Test
    fun bossDefeatSetsDeathTimerAndEmitsRestoreOrEndingMusic() {
        val kaelBridge = WorldBlueprint.buildRegion(GameRegion.FROST_BRIDGE, null, GameLanguage.EN)
        val kael = kaelBridge.guards.first { it.id == "boss_kael" }
        val nearKael = kaelBridge.copy(
            player = kaelBridge.player.copy(x = kael.x - 36f, y = kael.y, facingAngle = 0f),
            guards = kaelBridge.guards.map { if (it.id == kael.id) it.copy(health = 5f) else it }
        )
        val res = GameSimulation.triggerStrike(nearKael, GameLanguage.EN)
        val fallenKael = res.state.guards.first { it.id == "boss_kael" }
        assertFalse(fallenKael.alive)
        assertTrue("Boss should keep deathTimer > 0 for collapse animation", fallenKael.deathTimer > 2.5f)
        assertTrue("Non-final boss defeat should restore exploration music", AudioCue.RESTORE_EXPLORATION_MUSIC in res.events)

        val stepped = GameSimulation.step(res.state, 0f, 0f, 0.5f, GameLanguage.EN).state
        val tickingKael = stepped.guards.first { it.id == "boss_kael" }
        assertTrue("deathTimer should decrement each simulation step", tickingKael.deathTimer < fallenKael.deathTimer)

        val throne = WorldBlueprint.buildRegion(GameRegion.ROYAL_THRONE, null, GameLanguage.EN)
        val darius = throne.guards.first { it.id == "boss_darius" }
        val nearDarius = throne.copy(
            player = throne.player.copy(x = darius.x - 36f, y = darius.y, facingAngle = 0f),
            guards = throne.guards.map { if (it.id == darius.id) it.copy(health = 5f) else it }
        )
        val dariusRes = GameSimulation.triggerStrike(nearDarius, GameLanguage.EN)
        assertTrue("Darius defeat should trigger ENDING_MUSIC", AudioCue.ENDING_MUSIC in dariusRes.events)
    }

    @Test
    fun bossDeathCinematicsExistInBothArabicAndEnglishForMajorBosses() {
        val majorBosses = listOf(
            EnemyArchetype.BOSS_DARIUS,
            EnemyArchetype.BOSS_KAEL,
            EnemyArchetype.BOSS_LILITH,
            EnemyArchetype.BOSS_SERAPHINA,
            EnemyArchetype.ROYAL_CAPTAIN,
            EnemyArchetype.BOSS_SHADOW_DRAGON,
            EnemyArchetype.BOSS_WARDEN
        )
        for (boss in majorBosses) {
            val lines = CinematicScripts.bossDeathCinematic(boss)
            assertTrue("Missing death cinematic for $boss", lines.isNotEmpty())
            for (line in lines) {
                assertTrue("Empty EN line for $boss", line.text(GameLanguage.EN).isNotBlank())
                assertTrue("Empty AR line for $boss", line.text(GameLanguage.AR).isNotBlank())
            }
        }
    }

    @Test
    fun allExtendedStageEnemiesSpawnClearOfWallsAndWithinWorldBounds() {
        val regions = listOf(
            GameRegion.CITY_OF_ASH,
            GameRegion.BLOOD_GATE,
            GameRegion.SHROUDED_FOREST,
            GameRegion.DROWNED_MINES,
            GameRegion.FROST_BRIDGE,
            GameRegion.ROAD_OF_BANNERS,
            GameRegion.ROYAL_SIEGE,
            GameRegion.ROYAL_THRONE
        )
        for (region in regions) {
            val state = WorldBlueprint.buildRegion(region, null, GameLanguage.EN)
            assertTrue("Stage $region should have rich enemy presence", state.guards.size >= 4)
            for (g in state.guards) {
                assertTrue("$region/${g.id} X out of bounds", g.x > 48f && g.x < region.worldWidth - 48f)
                assertTrue("$region/${g.id} Y out of bounds", g.y > 48f && g.y < region.worldHeight - 48f)
                val insideWall = state.walls.any { w -> g.x in w.left..w.right && g.y in w.top..w.bottom }
                assertFalse("Enemy ${g.id} in $region spawned inside a wall (${g.x}, ${g.y})", insideWall)
            }
        }
    }
}

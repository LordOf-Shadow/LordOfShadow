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

    @Test
    fun waterFootstepPlaysOnlyWhenGroundedOnWaterAndNeverOnStoneOrAirborne() {
        val pool = BiomeProp(BiomePropKind.WATER_POOL, x = 500f, y = 500f, scale = 1.0f)
        val base = WorldBlueprint.buildPrison(null, GameLanguage.EN).copy(
            walls = emptyList(),
            lockedGateBounds = null,
            biomeProps = listOf(pool)
        )

        // Grounded walking on water -> SFX_FOOTSTEP_WATER (never stone)
        val onWater = base.copy(player = base.player.copy(x = 500f, y = 500f, stepTimer = 0f, isCrouching = false))
        val waterStep = GameSimulation.step(onWater, 1f, 0f, 0.05f, GameLanguage.EN)
        assertTrue("Walking grounded on water should play SFX_FOOTSTEP_WATER", AudioCue.SFX_FOOTSTEP_WATER in waterStep.events)
        assertFalse("Water surface must not emit stone footsteps", AudioCue.SFX_FOOTSTEP_STONE in waterStep.events)

        // Walking on ordinary stone far from water -> NEVER water footsteps
        val onStone = base.copy(player = base.player.copy(x = 180f, y = 180f, stepTimer = 0f, isCrouching = false))
        val stoneStep = GameSimulation.step(onStone, 1f, 0f, 0.05f, GameLanguage.EN)
        assertFalse("Ordinary stone must never emit SFX_FOOTSTEP_WATER", AudioCue.SFX_FOOTSTEP_WATER in stoneStep.events)
        assertTrue("Prison stone floor should emit SFX_FOOTSTEP_STONE", AudioCue.SFX_FOOTSTEP_STONE in stoneStep.events)

        // Airborne over water -> no footsteps emitted while in air
        val airborneOverWater = base.copy(
            player = base.player.copy(x = 500f, y = 500f, yHeight = 1.2f, verticalVelocity = 4f, stepTimer = 0f)
        )
        val airStep = GameSimulation.step(airborneOverWater, 1f, 0f, 0.05f, GameLanguage.EN)
        assertFalse("Airborne player must not emit water footsteps", AudioCue.SFX_FOOTSTEP_WATER in airStep.events)
        assertFalse("Airborne player must not emit stone footsteps", AudioCue.SFX_FOOTSTEP_STONE in airStep.events)
    }

    @Test
    fun swordImpactClashEmitsOnlyOnConfirmedTargetHitAndBlockedByWalls() {
        val base = WorldBlueprint.buildPrison(null, GameLanguage.EN)
        val guard = base.guards.first { !it.isBoss && it.alive }

        // Miss: target far away -> NO SFX_SWORD_CLASH_IMPACT
        val farState = base.copy(
            player = base.player.copy(x = guard.x - 240f, y = guard.y, facingAngle = 0f, attackCooldown = 0f)
        )
        val missRes = GameSimulation.triggerStrike(farState, GameLanguage.EN)
        assertFalse("Miss must not emit SFX_SWORD_CLASH_IMPACT", AudioCue.SFX_SWORD_CLASH_IMPACT in missRes.events)

        // Wall between player and guard -> blocked by LOS, NO damage, NO clash impact
        val wallBetween = com.lordofshadow.game.world.RectBounds(
            left = guard.x - 24f,
            top = guard.y - 60f,
            right = guard.x - 10f,
            bottom = guard.y + 60f
        )
        val blockedState = base.copy(
            walls = listOf(wallBetween),
            lockedGateBounds = null,
            player = base.player.copy(x = guard.x - 42f, y = guard.y, facingAngle = 0f, attackCooldown = 0f)
        )
        val blockedRes = GameSimulation.triggerStrike(blockedState, GameLanguage.EN)
        assertFalse("Attack through solid wall must not play clash SFX", AudioCue.SFX_SWORD_CLASH_IMPACT in blockedRes.events)
        assertEquals(guard.health, blockedRes.state.guards.first { it.id == guard.id }.health, 0.01f)

        // Direct unobstructed hit -> SFX_SWORD_CLASH_IMPACT fires!
        val clearState = base.copy(
            walls = emptyList(),
            lockedGateBounds = null,
            player = base.player.copy(x = guard.x - 42f, y = guard.y, facingAngle = 0f, attackCooldown = 0f)
        )
        val hitRes = GameSimulation.triggerStrike(clearState, GameLanguage.EN)
        assertTrue("Confirmed hit must emit SFX_SWORD_CLASH_IMPACT", AudioCue.SFX_SWORD_CLASH_IMPACT in hitRes.events)
        assertTrue(hitRes.state.guards.first { it.id == guard.id }.health < guard.health)
    }

    @Test
    fun adamDeathTriggersMusicFallAdamExactlyOnceAndTransitionsToCaught() {
        val base = WorldBlueprint.buildPrison(null, GameLanguage.EN).copy(
            walls = emptyList(),
            lockedGateBounds = null,
            guards = emptyList()
        )
        // Healthy player taking normal state steps must NOT trigger death music
        val aliveStep = GameSimulation.step(base, 0f, 0f, 0.1f, GameLanguage.EN)
        assertFalse(AudioCue.ADAM_DEATH_MUSIC in aliveStep.events)

        // Drop health to zero -> first step emits ADAM_DEATH_MUSIC exactly once and locks inputs
        val dyingState = base.copy(player = base.player.copy(health = 0f))
        val firstDeath = GameSimulation.step(dyingState, 1f, 0f, 0.1f, GameLanguage.EN)
        assertTrue("First death step must emit ADAM_DEATH_MUSIC", AudioCue.ADAM_DEATH_MUSIC in firstDeath.events)
        assertTrue(firstDeath.state.player.deathCinematicTriggered)
        assertEquals(com.lordofshadow.core.animation.CharacterAnimState.DEATH, firstDeath.state.player.animState)
        assertEquals(GameScreenMode.PLAYING, firstDeath.state.screenMode)

        // Subsequent steps must NOT re-trigger ADAM_DEATH_MUSIC, and actions are blocked
        var cur = firstDeath.state
        var extraTriggers = 0
        repeat(40) {
            val res = GameSimulation.step(cur, 1f, 0f, 0.1f, GameLanguage.EN)
            if (AudioCue.ADAM_DEATH_MUSIC in res.events) extraTriggers++
            cur = res.state
        }
        assertEquals("ADAM_DEATH_MUSIC must never trigger more than once", 0, extraTriggers)
        assertEquals("After death sequence completes, mode must transition to CAUGHT", GameScreenMode.CAUGHT, cur.screenMode)
    }

    @Test
    fun enemiesCannotAttackPlayerThroughSolidWallsOrClosedDoors() {
        val base = WorldBlueprint.buildPrison(null, GameLanguage.EN)
        val guard = base.guards.first { !it.isBoss && it.alive }.copy(
            x = 400f,
            y = 400f,
            facingAngle = 0f,
            alertState = com.lordofshadow.game.ai.AlertState.CHASING,
            telegraphTimer = 0.04f,
            attackCooldown = 0f
        )
        val wall = com.lordofshadow.game.world.RectBounds(left = 416f, top = 340f, right = 428f, bottom = 460f)
        val walled = base.copy(
            walls = listOf(wall),
            lockedGateBounds = null,
            guards = listOf(guard),
            player = base.player.copy(x = 442f, y = 400f, health = 100f, invulnTimer = 0f)
        )
        val after = GameSimulation.step(walled, 0f, 0f, 0.1f, GameLanguage.EN)
        assertEquals("Enemy must not damage Adam through a solid wall", 100f, after.state.player.health, 0.01f)
    }

    @Test
    fun prisonGateAnimatesOpenSmoothlyAndTriggersDoorAudioOnce() {
        val base = WorldBlueprint.buildPrison(null, GameLanguage.EN)
        val gate = base.gatePosition!!
        val readyToOpen = base.copy(
            player = base.player.copy(x = gate.x - 24f, y = gate.y, hasKey = true),
            guards = emptyList(),
            bossDefeated = true
        )
        val unlocked = GameSimulation.triggerInteract(readyToOpen, GameLanguage.EN)
        assertTrue(unlocked.state.gateOpened)
        assertTrue(AudioCue.SFX_DOOR_IRON_OPEN in unlocked.events)
        assertTrue("gateOpenProgress must start slightly ajar rather than instant jump", unlocked.state.gateOpenProgress in 0.01f..0.25f)

        var cur = unlocked.state
        repeat(45) {
            cur = GameSimulation.step(cur, 0f, 0f, 0.05f, GameLanguage.EN).state
        }
        assertTrue("gateOpenProgress must smoothly reach open state", cur.gateOpenProgress > 0.95f)
    }

    @Test
    fun dialoguePortraitsEnabledForPrisonGuardAndEchoOfShadow() {
        assertTrue("GUARD must have cutout portrait enabled", CinematicSpeaker.GUARD.hasCutoutPortrait)
        assertTrue("NARRATOR (Echo of Shadow) must have cutout portrait enabled", CinematicSpeaker.NARRATOR.hasCutoutPortrait)
    }

    @Test
    fun shroudedForestContainsAllThreeNamedShrinesAndThreeHeadedHound() {
        val forest = WorldBlueprint.buildRegion(GameRegion.SHROUDED_FOREST, null, GameLanguage.EN)
        val names = forest.seals.map { it.name }
        assertTrue("Root Shrine must exist in Shrouded Forest", names.any { "Root" in it })
        assertTrue("Mist Shrine must exist in Shrouded Forest", names.any { "Mist" in it })
        assertTrue("Moon Shrine must exist in Shrouded Forest", names.any { "Moon" in it })
        assertTrue("Three-Headed Hound must patrol Shrouded Forest", forest.guards.any { it.archetype == EnemyArchetype.THREE_HEADED_HOUND })
    }

    @Test
    fun royalThroneSpawnsDefensiveFormationAndEscalatedDarius() {
        val throne = WorldBlueprint.buildRegion(GameRegion.ROYAL_THRONE, null, GameLanguage.EN)
        val archetypes = throne.guards.map { it.archetype }.toSet()
        assertTrue("ROYAL_THRONE must include Dark Fantasy Knight (FROST_KNIGHT)", EnemyArchetype.FROST_KNIGHT in archetypes)
        assertTrue("ROYAL_THRONE must include Lich Undead Sorcerer", EnemyArchetype.LICH_SORCERER in archetypes)
        assertTrue("ROYAL_THRONE must include Three-Headed Hound", EnemyArchetype.THREE_HEADED_HOUND in archetypes)
        val darius = throne.guards.firstOrNull { it.archetype == EnemyArchetype.BOSS_DARIUS }
        assertTrue("King Darius must guard the Royal Throne", darius != null)
        assertTrue("Escalated King Darius HP must exceed previous 420f", (darius?.maxHealth ?: 0f) >= 550f)
    }

    @Test
    fun arabicVoiceActingIdsMapUniquelyAcrossAllCinematicScripts() {
        val allLines = buildList {
            addAll(CinematicScripts.openingDariusConfrontation)
            GameRegion.entries.forEach { addAll(CinematicScripts.chapterIntro(it)) }
            EnemyArchetype.entries.forEach {
                addAll(CinematicScripts.bossEncounterIntro(it))
                addAll(CinematicScripts.bossDeathCinematic(it))
            }
            addAll(CinematicScripts.endingSequelDialogue)
        }
        val mappedLines = allLines.filter { it.voiceId != null }
        val uniqueVoiceIds = mappedLines.mapNotNull { it.voiceId }.toSet()

        assertEquals("Expected all 50 recorded Arabic voice clips mapped", 50, uniqueVoiceIds.size)
        // Shadow Echo 8 must be assigned to the Shadow Dragon encounter intro
        assertEquals(
            "vo_echo_08",
            CinematicScripts.bossEncounterIntro(EnemyArchetype.BOSS_SHADOW_DRAGON).first().voiceId
        )
        // Prison Guard clips 1..3 map to Warden intro, Warden death, Royal Captain death
        assertEquals(
            "vo_guard_01",
            CinematicScripts.bossEncounterIntro(EnemyArchetype.BOSS_WARDEN).first().voiceId
        )
        assertEquals(
            "vo_guard_02",
            CinematicScripts.bossDeathCinematic(EnemyArchetype.BOSS_WARDEN).first().voiceId
        )
        assertEquals(
            "vo_guard_03",
            CinematicScripts.bossDeathCinematic(EnemyArchetype.ROYAL_CAPTAIN).first().voiceId
        )
        // No voiceId reused across different dialogue texts
        val byVoiceId = mappedLines.groupBy { it.voiceId }
        for ((vid, entries) in byVoiceId) {
            val distinctArTexts = entries.map { it.textAr }.toSet()
            assertEquals("voiceId $vid reused for multiple different lines", 1, distinctArTexts.size)
        }
    }

    @Test
    fun equipmentCatalogCoversAxesShieldsArmorAndRarities() {
        assertEquals(6, EquipmentCatalog.byCategory(EquipmentCategory.AXES).size)
        assertEquals(8, EquipmentCatalog.byCategory(EquipmentCategory.SHIELDS).size)
        assertEquals(8, EquipmentCatalog.byCategory(EquipmentCategory.ARMOR).size)
        assertTrue(ItemRarity.UNCOMMON in ItemRarity.entries)
        assertTrue(ItemRarity.ROYAL in ItemRarity.entries)
        assertEquals(7, ItemRarity.entries.size)
        EquipmentCatalog.items.forEach { eq ->
            assertTrue("Missing AR name for ${eq.id}", eq.nameAr.isNotBlank())
            assertTrue("Missing EN name for ${eq.id}", eq.nameEn.isNotBlank())
        }
    }

    @Test
    fun purchaseAndEquipShieldAndArmorEnforcesLevelAndEconomy() {
        val cp = CheckpointData(gold = 1000, shadowShards = 100, level = 3)
        // Royal shield requires level 6
        assertNull(GameSimulation.purchaseEquipment(cp, "shield_blood_crown"))
        val boughtShield = GameSimulation.purchaseEquipment(cp, "shield_lion_king")
        assertNotNull(boughtShield)
        assertEquals("shield_lion_king", boughtShield!!.equippedShieldId)
        assertTrue("shield_lion_king" in boughtShield.purchasedEquipmentIds)
        assertEquals(1000 - 180, boughtShield.gold)

        val boughtArmor = GameSimulation.purchaseEquipment(boughtShield, "armor_violet_raiment")
        assertNotNull(boughtArmor)
        assertEquals("armor_violet_raiment", boughtArmor!!.equippedArmorId)
        val swappedBack = GameSimulation.equipEquipment(boughtArmor, EquipmentCatalog.STARTER_SHIELD_ID)
        assertNotNull(swappedBack)
        assertEquals(EquipmentCatalog.STARTER_SHIELD_ID, swappedBack!!.equippedShieldId)
    }

    @Test
    fun regularEnemyKillAwardsGoldAndShardsAndClearedGateAutoOpensOnApproach() {
        val base = WorldBlueprint.buildPrison(null, GameLanguage.EN)
        val guard = base.guards.first { !it.isBoss && it.alive }
        val nearLowHpGuard = base.copy(
            walls = emptyList(),
            lockedGateBounds = null,
            player = base.player.copy(x = guard.x - 36f, y = guard.y, facingAngle = 0f, gold = 100, shadowShards = 10),
            guards = base.guards.map { if (it.id == guard.id) it.copy(health = 5f) else it }
        )
        val killRes = GameSimulation.triggerStrike(nearLowHpGuard, GameLanguage.EN)
        assertTrue("Killing a regular guard should grant gold", killRes.state.player.gold > 100)
        assertTrue("Killing a regular guard should grant shadow shards", killRes.state.player.shadowShards > 10)

        // Approaching a cleared gate with key should auto-open without manual button tap
        val gate = base.gatePosition!!
        val approachingClearedGate = base.copy(
            player = base.player.copy(x = gate.x - 40f, y = gate.y, hasKey = true),
            guards = emptyList(),
            bossDefeated = true,
            gateOpened = false
        )
        val stepped = GameSimulation.step(approachingClearedGate, 0f, 0f, 0.05f, GameLanguage.EN)
        assertTrue("Cleared unlocked gate should auto-open when player approaches", stepped.state.gateOpened)
        assertNull("Auto-opened gate must clear lockedGateBounds", stepped.state.lockedGateBounds)
        assertTrue(AudioCue.SFX_DOOR_IRON_OPEN in stepped.events)
    }

    @Test
    fun collectibleCoinPickupGrantsGoldOnceAndPersistsId() {
        val base = WorldBlueprint.buildPrison(null, GameLanguage.EN)
        val coin = base.collectibleCoins.first()
        val atCoin = base.copy(
            walls = emptyList(),
            lockedGateBounds = null,
            guards = emptyList(),
            player = base.player.copy(x = coin.x, y = coin.y, gold = 50)
        )
        val firstStep = GameSimulation.step(atCoin, 0f, 0f, 0.05f, GameLanguage.EN)
        assertEquals(50 + coin.value, firstStep.state.player.gold)
        assertTrue(coin.id in firstStep.state.collectedCoinIds)
        assertTrue("reward_coin_${coin.id}" in firstStep.state.claimedRewardIds)
        assertTrue(AudioCue.SFX_KEY_PICKUP in firstStep.events)

        val snapshot = GameSimulation.snapshot(firstStep.state)
        assertEquals(CheckpointData.SAVE_SCHEMA_VERSION, snapshot.saveSchemaVersion)
        assertTrue(coin.id in snapshot.collectedCoinIds)

        // Reloading the region with the saved checkpoint must NOT award the same coin again
        val reloaded = WorldBlueprint.buildPrison(snapshot, GameLanguage.EN).copy(
            walls = emptyList(),
            lockedGateBounds = null,
            guards = emptyList(),
            player = firstStep.state.player.copy(x = coin.x, y = coin.y)
        )
        val secondStep = GameSimulation.step(reloaded, 0f, 0f, 0.05f, GameLanguage.EN)
        assertEquals(50 + coin.value, secondStep.state.player.gold)
    }

    @Test
    fun floorPuzzlePlateAwardsBonusOnceAndTracksClaimedReward() {
        val base = WorldBlueprint.buildPrison(null, GameLanguage.EN)
        val plate = base.puzzlePlates.first()
        val atPlate = base.copy(
            walls = emptyList(),
            lockedGateBounds = null,
            guards = emptyList(),
            player = base.player.copy(x = plate.x, y = plate.y, gold = 100, shadowShards = 5)
        )
        val res1 = GameSimulation.step(atPlate, 0f, 0f, 0.05f, GameLanguage.EN)
        assertTrue(res1.state.puzzlePlates.first { it.id == plate.id }.activated)
        assertTrue("reward_${plate.id}" in res1.state.claimedRewardIds)
        assertEquals(140, res1.state.player.gold)
        assertEquals(13, res1.state.player.shadowShards)
        assertTrue(AudioCue.SFX_LOCK_UNLOCK in res1.events)

        // Second step on the same plate must not re-award gold/shards
        val res2 = GameSimulation.step(res1.state, 0f, 0f, 0.05f, GameLanguage.EN)
        assertEquals(140, res2.state.player.gold)
        assertEquals(13, res2.state.player.shadowShards)
    }

    @Test
    fun duplicateBossAndObjectiveRewardsArePreventedByClaimedLedger() {
        val base = WorldBlueprint.buildPrison(null, GameLanguage.EN)
        val boss = base.guards.first { it.isBoss && it.alive }
        val alreadyClaimed = base.copy(
            walls = emptyList(),
            lockedGateBounds = null,
            claimedRewardIds = base.claimedRewardIds + "reward_boss_${boss.id}",
            player = base.player.copy(x = boss.x - 36f, y = boss.y, facingAngle = 0f, gold = 100, shadowShards = 10, xp = 0),
            guards = base.guards.map { if (it.id == boss.id) it.copy(health = 5f) else it }
        )
        val strikeRes = GameSimulation.triggerStrike(alreadyClaimed, GameLanguage.EN)
        assertFalse("Boss should be defeated", strikeRes.state.guards.first { it.id == boss.id }.alive)
        assertEquals("Claimed boss gold must not be duplicated", 100, strikeRes.state.player.gold)
        assertEquals("Claimed boss shards must not be duplicated", 10, strikeRes.state.player.shadowShards)
    }

    @Test
    fun lavaHazardDealsBurnDamageAndWaterPoolSlowsGroundedMovement() {
        val base = WorldBlueprint.buildPrison(null, GameLanguage.EN)
        val lavaProp = BiomeProp(kind = BiomePropKind.LAVA_POOL, x = 400f, y = 400f, scale = 1.2f)
        val inLava = base.copy(
            walls = emptyList(),
            lockedGateBounds = null,
            guards = emptyList(),
            biomeProps = listOf(lavaProp),
            player = base.player.copy(x = 400f, y = 400f, health = 100f, yHeight = 0f)
        )
        val afterLava = GameSimulation.step(inLava, 0f, 0f, 0.5f, GameLanguage.EN)
        assertTrue("Standing in lava must reduce player HP", afterLava.state.player.health < 100f)

        val waterProp = BiomeProp(kind = BiomePropKind.WATER_POOL, x = 400f, y = 400f, scale = 1.5f)
        val onDry = base.copy(
            walls = emptyList(),
            lockedGateBounds = null,
            guards = emptyList(),
            biomeProps = emptyList(),
            player = base.player.copy(x = 380f, y = 400f, yHeight = 0f)
        )
        val inWater = onDry.copy(biomeProps = listOf(waterProp))
        val dryMove = GameSimulation.step(onDry, 1f, 0f, 0.2f, GameLanguage.EN).state.player.x - 380f
        val wetMove = GameSimulation.step(inWater, 1f, 0f, 0.2f, GameLanguage.EN).state.player.x - 380f
        assertTrue("Grounded movement in water ($wetMove) should be slower than dry ($dryMove)", wetMove < dryMove)
    }

    @Test
    fun chasingGuardAlertsNearbyPatrolAllyAndWeaponKnockbackRespectsWalls() {
        val base = WorldBlueprint.buildPrison(null, GameLanguage.EN)
        val g1 = base.guards.first { !it.isBoss && it.alive }.copy(
            id = "chaser",
            x = 400f,
            y = 400f,
            alertState = com.lordofshadow.game.ai.AlertState.CHASING
        )
        val g2 = g1.copy(
            id = "ally",
            x = 520f,
            y = 400f,
            alertState = com.lordofshadow.game.ai.AlertState.PATROL
        )
        val worldAlert = base.copy(
            walls = emptyList(),
            lockedGateBounds = null,
            guards = listOf(g1, g2),
            player = base.player.copy(x = 360f, y = 400f, facingAngle = 0f, invulnTimer = 2f)
        )
        val alerted = GameSimulation.step(worldAlert, 0f, 0f, 0.05f, GameLanguage.EN)
        val allyAfter = alerted.state.guards.first { it.id == "ally" }
        assertEquals(
            "Nearby patrol ally should transition to INVESTIGATING when guard chases",
            com.lordofshadow.game.ai.AlertState.INVESTIGATING,
            allyAfter.alertState
        )

        // Knockback test: hitting a regular guard pushes it back along facing direction
        val target = g1.copy(id = "kb_target", x = 400f, y = 400f, health = 120f)
        val strikeWorld = base.copy(
            walls = emptyList(),
            lockedGateBounds = null,
            guards = listOf(target),
            player = base.player.copy(x = 364f, y = 400f, facingAngle = 0f)
        )
        val afterHit = GameSimulation.triggerStrike(strikeWorld, GameLanguage.EN)
        val pushedX = afterHit.state.guards.first { it.id == "kb_target" }.x
        assertTrue("Striking a regular guard should knock it back ($pushedX > 400)", pushedX > 400f)
    }

    @Test
    fun shadowCoreFinaleSetsGameCompletedFlagAndSchemaVersionTwo() {
        val finale = WorldBlueprint.buildRegion(GameRegion.OATH_OF_FLAME, null, GameLanguage.EN)
        val corePos = finale.cloakPedestalPosition!!
        val ready = finale.copy(
            walls = emptyList(),
            lockedGateBounds = null,
            guards = emptyList(),
            bossDefeated = true,
            player = finale.player.copy(x = corePos.x, y = corePos.y)
        )
        val res = GameSimulation.triggerInteract(ready, GameLanguage.EN)
        assertEquals(GameScreenMode.VICTORY, res.state.screenMode)
        assertTrue("Absorbing Shadow Core in OATH_OF_FLAME must set gameCompleted", res.state.gameCompleted)
        val snap = GameSimulation.snapshot(res.state)
        assertTrue(snap.gameCompleted)
        assertEquals(CheckpointData.SAVE_SCHEMA_VERSION, snap.saveSchemaVersion)
        assertEquals(2, snap.saveSchemaVersion)
    }
}



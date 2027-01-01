package com.lordofshadow.game.gameplay

import com.lordofshadow.core.common.GameLanguage
import com.lordofshadow.core.common.Vec2
import com.lordofshadow.game.world.RectBounds

object WorldBlueprint {
    fun buildPrison(
        checkpoint: CheckpointData? = null,
        language: GameLanguage = GameLanguage.AR
    ): WorldState {
        val walls = listOf(
            // Outer thick stone perimeter
            RectBounds(0f, 0f, 1420f, 48f),
            RectBounds(0f, 812f, 1420f, 860f),
            RectBounds(0f, 0f, 48f, 860f),
            RectBounds(1372f, 0f, 1420f, 860f),

            // Adam's cell partition (bottom-left with sealed corners and real doorway at x=210..310)
            RectBounds(48f, 530f, 210f, 570f),
            RectBounds(310f, 530f, 360f, 570f),
            RectBounds(320f, 570f, 360f, 812f),

            // Central stone colonnade pillars for stealth cover
            RectBounds(470f, 210f, 550f, 350f),
            RectBounds(470f, 510f, 550f, 650f),

            // Guard alcove & north cell wall
            RectBounds(640f, 48f, 680f, 200f),

            // Iron gate divider wall framing the eastern boss courtyard
            RectBounds(1110f, 48f, 1154f, 365f),
            RectBounds(1110f, 505f, 1154f, 812f)
        )

        val gateRect = RectBounds(1110f, 365f, 1154f, 505f)
        val hasKey = checkpoint?.hasKey == true
        val gateOpened = checkpoint?.gateOpened == true
        val evidenceRead = checkpoint?.evidenceRead == true
        val bossDefeated = checkpoint?.bossDefeated == true
        val isAr = language == GameLanguage.AR

        val guards = buildList {
            add(
                EnemyState(
                    id = "prison_guard_001",
                    name = if (isAr) "حارس الزنزانة" else "Cell Guard",
                    x = 640f,
                    y = 430f,
                    facingAngle = 0f,
                    waypoints = listOf(
                        Vec2(640f, 260f),
                        Vec2(800f, 260f),
                        Vec2(800f, 640f),
                        Vec2(640f, 640f)
                    )
                )
            )
            add(
                EnemyState(
                    id = "prison_warden_002",
                    name = if (isAr) "حارس الرواق" else "Hall Sentry",
                    x = 760f,
                    y = 140f,
                    facingAngle = Math.PI.toFloat() * 0.5f,
                    health = 72f,
                    maxHealth = 72f,
                    waypoints = listOf(
                        Vec2(720f, 130f),
                        Vec2(920f, 130f),
                        Vec2(920f, 260f),
                        Vec2(740f, 260f)
                    )
                )
            )
            add(
                EnemyState(
                    id = "prison_archer_003",
                    name = if (isAr) "رامي الساحة" else "Yard Archer",
                    x = 580f,
                    y = 695f,
                    facingAngle = -Math.PI.toFloat() * 0.65f,
                    health = 62f,
                    maxHealth = 62f,
                    archetype = EnemyArchetype.ARCHER,
                    waypoints = listOf(
                        Vec2(575f, 690f),
                        Vec2(760f, 705f)
                    )
                )
            )
            add(
                EnemyState(
                    id = "prison_elite_004",
                    name = if (isAr) "حارس البوابة النخبة" else "Gate Elite Guard",
                    x = 895f,
                    y = 620f,
                    facingAngle = Math.PI.toFloat(),
                    health = 108f,
                    maxHealth = 108f,
                    archetype = EnemyArchetype.ELITE_GUARD,
                    waypoints = listOf(
                        Vec2(880f, 520f),
                        Vec2(880f, 700f),
                        Vec2(980f, 680f)
                    )
                )
            )
            add(
                EnemyState(
                    id = "prison_beast_005",
                    name = if (isAr) "كلب الزنازين الظلي" else "Cell Shadow Hound",
                    x = 420f,
                    y = 145f,
                    facingAngle = 0f,
                    health = 68f,
                    maxHealth = 68f,
                    archetype = EnemyArchetype.SHADOW_BEAST,
                    waypoints = listOf(
                        Vec2(360f, 130f),
                        Vec2(570f, 130f),
                        Vec2(560f, 185f)
                    )
                )
            )
            if (!bossDefeated) {
                add(
                    EnemyState(
                        id = "boss_chain_warden",
                        name = if (isAr) "قائد السجن" else "The Prison Commander",
                        x = 995f,
                        y = 435f,
                        facingAngle = Math.PI.toFloat(),
                        health = 220f,
                        maxHealth = 220f,
                        waypoints = listOf(Vec2(995f, 360f), Vec2(995f, 515f)),
                        isBoss = true
                    )
                )
            }
        }

        val torches = listOf(
            TorchProp(140f, 585f, radius = 190f, phase = 0.2f),
            TorchProp(390f, 515f, radius = 195f, phase = 1.4f),
            TorchProp(460f, 200f, radius = 215f, phase = 2.6f),
            TorchProp(710f, 120f, radius = 205f, phase = 3.1f),
            TorchProp(1065f, 330f, radius = 225f, phase = 4.2f),
            TorchProp(1065f, 540f, radius = 225f, phase = 5.0f),
            TorchProp(1290f, 435f, radius = 240f, phase = 1.0f, isViolet = true)
        )

        val metalCollected = checkpoint?.metalFragmentCollected == true
        val startX = checkpoint?.takeIf { it.region == GameRegion.PRISON }?.playerX ?: 280f
        val startY = checkpoint?.takeIf { it.region == GameRegion.PRISON }?.playerY ?: 435f

        return WorldState(
            screenMode = GameScreenMode.PLAYING,
            region = GameRegion.PRISON,
            player = PlayerState(
                x = startX,
                y = startY,
                facingAngle = 0f,
                health = checkpoint?.playerHealth ?: 100f,
                level = checkpoint?.level ?: 1,
                gold = checkpoint?.gold ?: 120,
                shadowShards = checkpoint?.shadowShards ?: 25,
                potions = checkpoint?.potions ?: 5,
                energyPotions = checkpoint?.energyPotions ?: 2,
                metalFragmentCollected = metalCollected,
                hasKey = hasKey,
                hasCloak = checkpoint?.hasCloak == true,
                dashUnlocked = checkpoint?.dashUnlocked ?: true,
                shadowCloneUnlocked = checkpoint?.shadowCloneUnlocked == true,
                phantomSpeedUnlocked = checkpoint?.phantomSpeedUnlocked == true,
                shadowCoreAbsorbed = checkpoint?.shadowCoreAbsorbed == true,
                equippedWeaponId = checkpoint?.equippedWeaponId ?: WeaponCatalog.STARTER_WEAPON_ID,
                purchasedWeaponIds = checkpoint?.purchasedWeaponIds ?: setOf(WeaponCatalog.STARTER_WEAPON_ID),
                weaponUpgrades = checkpoint?.weaponUpgrades ?: emptyMap(),
                equippedShieldId = checkpoint?.equippedShieldId ?: EquipmentCatalog.STARTER_SHIELD_ID,
                equippedArmorId = checkpoint?.equippedArmorId ?: EquipmentCatalog.STARTER_ARMOR_ID,
                purchasedEquipmentIds = checkpoint?.purchasedEquipmentIds ?: setOf(EquipmentCatalog.STARTER_SHIELD_ID, EquipmentCatalog.STARTER_ARMOR_ID)
            ),
            guards = guards,
            walls = walls,
            lockedGateBounds = if (gateOpened) null else gateRect,
            torches = torches,
            collectibleCoins = defaultCoinsFor(GameRegion.PRISON, checkpoint?.collectedCoinIds ?: emptySet()),
            puzzlePlates = defaultPlatesFor(GameRegion.PRISON, checkpoint?.claimedRewardIds ?: emptySet()),
            biomeProps = listOf(
                BiomeProp(BiomePropKind.RUIN_PILLAR, 390f, 240f, 0.95f),
                BiomeProp(BiomePropKind.RUIN_PILLAR, 390f, 620f, 0.95f),
                BiomeProp(BiomePropKind.BANNER, 660f, 215f, 0.9f),
                BiomeProp(BiomePropKind.BANNER, 1085f, 240f, 1.05f),
                BiomeProp(BiomePropKind.BANNER, 1085f, 630f, 1.05f),
                BiomeProp(BiomePropKind.BRAZIER_STATUE, 955f, 305f, 1.05f),
                BiomeProp(BiomePropKind.BRAZIER_STATUE, 955f, 565f, 1.05f)
            ),
            metalFragmentPosition = if (metalCollected) null else Vec2(215f, 675f),
            keyPosition = if (hasKey || gateOpened) null else Vec2(855f, 125f),
            gatePosition = Vec2(1132f, 435f),
            exitPosition = Vec2(1290f, 435f),
            evidencePosition = Vec2(215f, 620f),
            evidenceRead = evidenceRead,
            gateOpened = gateOpened,
            bossDefeated = bossDefeated,
            objectiveText = prisonObjective(hasKey, gateOpened, bossDefeated, language, metalCollected),
            dialogue = if (!hasKey && !gateOpened && !evidenceRead) {
                DialogueCue(
                    speaker = if (isAr) "آدم" else "Adam",
                    text = if (isAr) {
                        "سبع سنوات في القيود... وختم السجن الملكي أسبق من انفجار بوابة الدم."
                    } else {
                        "Seven winters in chains... and the royal seal on my cell predates the Blood Gate."
                    },
                    remainingSeconds = 5.5f
                )
            } else null,
            activeMusicCue = AudioCue.PRISON_MUSIC,
            activeAmbientCue = if (bossDefeated) AudioCue.AMBIENT_RAIN_STORM else AudioCue.AMBIENT_PRISON_DRONE,
            unlockedStages = checkpoint?.unlockedStages ?: setOf(GameRegion.PRISON.name),
            defeatedBossIds = checkpoint?.defeatedBossIds ?: emptySet(),
            completedMissionIds = checkpoint?.completedMissionIds ?: emptySet(),
            collectedItemIds = checkpoint?.collectedItemIds ?: emptySet(),
            collectedCoinIds = checkpoint?.collectedCoinIds ?: emptySet(),
            claimedRewardIds = checkpoint?.claimedRewardIds ?: emptySet(),
            gameCompleted = checkpoint?.gameCompleted == true || checkpoint?.shadowCoreAbsorbed == true,
            openingCinematicWatched = checkpoint?.openingCinematicWatched == true
        )
    }

    fun buildCrypt(
        checkpoint: CheckpointData? = null,
        language: GameLanguage = GameLanguage.AR
    ): WorldState {
        val walls = listOf(
            RectBounds(0f, 0f, 1320f, 48f),
            RectBounds(0f, 812f, 1320f, 860f),
            RectBounds(0f, 0f, 48f, 860f),
            RectBounds(1272f, 0f, 1320f, 860f),

            // Sanctum pillars framing cross chamber
            RectBounds(300f, 220f, 385f, 305f),
            RectBounds(300f, 555f, 385f, 640f),
            RectBounds(935f, 220f, 1020f, 305f),
            RectBounds(935f, 555f, 1020f, 640f),

            // Altar framing stones
            RectBounds(540f, 340f, 580f, 400f),
            RectBounds(740f, 340f, 780f, 400f)
        )

        val isAr = language == GameLanguage.AR
        val activated = checkpoint?.activatedSealIds ?: emptySet()
        val seals = listOf(
            SealProp(
                id = "seal_control",
                name = if (isAr) "ختم السيطرة" else "Seal of Control",
                x = 200f,
                y = 200f,
                activated = "seal_control" in activated
            ),
            SealProp(
                id = "seal_restraint",
                name = if (isAr) "ختم كبح النفس" else "Seal of Restraint",
                x = 1120f,
                y = 200f,
                activated = "seal_restraint" in activated
            ),
            SealProp(
                id = "seal_sacrifice",
                name = if (isAr) "ختم التضحية" else "Seal of Sacrifice",
                x = 660f,
                y = 700f,
                activated = "seal_sacrifice" in activated
            )
        )

        val hasCloak = checkpoint?.hasCloak == true
        val dashUnlocked = checkpoint?.dashUnlocked == true

        val bossDefeated = checkpoint?.takeIf { it.region == GameRegion.CRYPT }?.bossDefeated == true
        val guards = buildList {
            add(
                EnemyState(
                    id = "crypt_sentinel_001",
                    name = if (isAr) "حارس المعبد القديم" else "Ancient Temple Warden",
                    x = 450f,
                    y = 180f,
                    facingAngle = 0f,
                    health = 104f,
                    maxHealth = 104f,
                    archetype = EnemyArchetype.UNDEAD_SENTINEL,
                    waypoints = listOf(
                        Vec2(430f, 155f),
                        Vec2(890f, 155f),
                        Vec2(890f, 635f),
                        Vec2(430f, 635f)
                    )
                )
            )
            if (!bossDefeated) {
                add(
                    EnemyState(
                        id = "boss_ancient_shadow_guardian",
                        name = if (isAr) "حارس الظل القديم" else "The Ancient Shadow Guardian",
                        x = 980f,
                        y = 430f,
                        facingAngle = Math.PI.toFloat(),
                        health = 340f,
                        maxHealth = 340f,
                        archetype = EnemyArchetype.BOSS_AZRAN,
                        isBoss = true,
                        waypoints = listOf(Vec2(980f, 300f), Vec2(980f, 560f))
                    )
                )
            }
        }

        val torches = listOf(
            TorchProp(200f, 120f, radius = 215f, phase = 0.5f, isViolet = true),
            TorchProp(1120f, 120f, radius = 215f, phase = 1.9f, isViolet = true),
            TorchProp(660f, 760f, radius = 215f, phase = 3.0f, isViolet = true),
            TorchProp(660f, 430f, radius = 290f, phase = 0.0f, isViolet = true),
            TorchProp(160f, 680f, radius = 175f, phase = 2.4f),
            TorchProp(1160f, 680f, radius = 175f, phase = 4.1f)
        )

        val startX = checkpoint?.takeIf { it.region == GameRegion.CRYPT }?.playerX ?: 160f
        val startY = checkpoint?.takeIf { it.region == GameRegion.CRYPT }?.playerY ?: 430f

        val unlocked = (checkpoint?.unlockedStages ?: setOf(GameRegion.PRISON.name)) + GameRegion.CRYPT.name
        return WorldState(
            screenMode = GameScreenMode.PLAYING,
            region = GameRegion.CRYPT,
            player = PlayerState(
                x = startX,
                y = startY,
                health = checkpoint?.playerHealth?.coerceAtLeast(65f) ?: 100f,
                level = checkpoint?.level ?: 1,
                gold = checkpoint?.gold ?: 120,
                shadowShards = checkpoint?.shadowShards ?: 25,
                potions = checkpoint?.potions ?: 5,
                energyPotions = checkpoint?.energyPotions ?: 2,
                hasKey = true,
                hasCloak = hasCloak,
                dashUnlocked = dashUnlocked,
                shadowCloneUnlocked = checkpoint?.shadowCloneUnlocked == true,
                phantomSpeedUnlocked = checkpoint?.phantomSpeedUnlocked == true,
                shadowCoreAbsorbed = checkpoint?.shadowCoreAbsorbed == true,
                equippedWeaponId = checkpoint?.equippedWeaponId ?: WeaponCatalog.STARTER_WEAPON_ID,
                purchasedWeaponIds = checkpoint?.purchasedWeaponIds ?: setOf(WeaponCatalog.STARTER_WEAPON_ID),
                weaponUpgrades = checkpoint?.weaponUpgrades ?: emptyMap(),
                equippedShieldId = checkpoint?.equippedShieldId ?: EquipmentCatalog.STARTER_SHIELD_ID,
                equippedArmorId = checkpoint?.equippedArmorId ?: EquipmentCatalog.STARTER_ARMOR_ID,
                purchasedEquipmentIds = checkpoint?.purchasedEquipmentIds ?: setOf(EquipmentCatalog.STARTER_SHIELD_ID, EquipmentCatalog.STARTER_ARMOR_ID)
            ),
            guards = guards,
            walls = walls,
            torches = torches,
            seals = seals,
            collectibleCoins = defaultCoinsFor(GameRegion.CRYPT, checkpoint?.collectedCoinIds ?: emptySet()),
            puzzlePlates = defaultPlatesFor(GameRegion.CRYPT, checkpoint?.claimedRewardIds ?: emptySet()),
            gateOpened = hasCloak,
            bossDefeated = bossDefeated,
            bossTriggerX = 760f,
            cloakPedestalPosition = Vec2(660f, 430f),
            exitPosition = Vec2(1190f, 430f),
            objectiveText = cryptObjective(seals.count { it.activated }, seals.size, hasCloak, language),
            dialogue = if (!hasCloak) {
                DialogueCue(
                    speaker = if (isAr) "سجل السلالة الملكية" else "Royal Bloodline Record",
                    text = if (isAr) {
                        "هذا هو معبد الظل القديم... نواة الظل اختارت آدم منذ ولادته، ولذلك سجنه داريوس."
                    } else {
                        "The Ancient Shadow Temple... the Shadow Core chose Adam at birth — that is why Darius imprisoned him."
                    },
                    remainingSeconds = 5.5f
                )
            } else null,
            activeMusicCue = AudioCue.CRYPT_MUSIC,
            activeAmbientCue = if (seals.count { it.activated } >= 2) AudioCue.AMBIENT_DROWNED_MINES else AudioCue.AMBIENT_DARK_CRYPT,
            unlockedStages = unlocked,
            defeatedBossIds = checkpoint?.defeatedBossIds ?: emptySet(),
            completedMissionIds = checkpoint?.completedMissionIds ?: emptySet(),
            collectedItemIds = checkpoint?.collectedItemIds ?: emptySet(),
            collectedCoinIds = checkpoint?.collectedCoinIds ?: emptySet(),
            claimedRewardIds = checkpoint?.claimedRewardIds ?: emptySet(),
            gameCompleted = checkpoint?.gameCompleted == true || checkpoint?.shadowCoreAbsorbed == true,
            openingCinematicWatched = checkpoint?.openingCinematicWatched == true
        )
    }

    internal fun defaultCoinsFor(region: GameRegion, collectedIds: Set<String>): List<CollectibleCoin> {
        val raw = when (region) {
            GameRegion.PRISON -> listOf(
                CollectibleCoin("coin_prison_1", 390f, 390f, 25),
                CollectibleCoin("coin_prison_2", 740f, 240f, 30),
                CollectibleCoin("coin_prison_3", 860f, 690f, 35)
            )
            GameRegion.SHROUDED_FOREST -> listOf(
                CollectibleCoin("coin_forest_1", 360f, 490f, 30),
                CollectibleCoin("coin_forest_2", 620f, 260f, 35),
                CollectibleCoin("coin_forest_3", 990f, 700f, 40)
            )
            GameRegion.FROST_BRIDGE -> listOf(
                CollectibleCoin("coin_frost_1", 430f, 410f, 35),
                CollectibleCoin("coin_frost_2", 760f, 300f, 40),
                CollectibleCoin("coin_frost_3", 860f, 540f, 45)
            )
            GameRegion.ROAD_OF_BANNERS -> listOf(
                CollectibleCoin("coin_banners_1", 420f, 450f, 35),
                CollectibleCoin("coin_banners_2", 950f, 240f, 45),
                CollectibleCoin("coin_banners_3", 950f, 660f, 45)
            )
            GameRegion.ROYAL_SIEGE -> listOf(
                CollectibleCoin("coin_siege_1", 480f, 470f, 40),
                CollectibleCoin("coin_siege_2", 890f, 260f, 50),
                CollectibleCoin("coin_siege_3", 890f, 680f, 50)
            )
            GameRegion.CRYPT -> listOf(
                CollectibleCoin("coin_crypt_1", 260f, 430f, 40),
                CollectibleCoin("coin_crypt_2", 660f, 210f, 50),
                CollectibleCoin("coin_crypt_3", 1080f, 650f, 55)
            )
            GameRegion.BLOOD_GATE -> listOf(
                CollectibleCoin("coin_blood_1", 410f, 440f, 45),
                CollectibleCoin("coin_blood_2", 900f, 300f, 55),
                CollectibleCoin("coin_blood_3", 900f, 580f, 55)
            )
            GameRegion.ROYAL_THRONE -> listOf(
                CollectibleCoin("coin_throne_1", 430f, 460f, 55),
                CollectibleCoin("coin_throne_2", 760f, 300f, 65),
                CollectibleCoin("coin_throne_3", 760f, 620f, 65)
            )
            GameRegion.OATH_OF_FLAME -> listOf(
                CollectibleCoin("coin_oath_1", 320f, 460f, 60),
                CollectibleCoin("coin_oath_2", 860f, 260f, 75)
            )
            GameRegion.CITY_OF_ASH -> listOf(
                CollectibleCoin("coin_ash_1", 530f, 560f, 35),
                CollectibleCoin("coin_ash_2", 860f, 340f, 40)
            )
            GameRegion.DROWNED_MINES -> listOf(
                CollectibleCoin("coin_mines_1", 470f, 250f, 35),
                CollectibleCoin("coin_mines_2", 1080f, 450f, 45)
            )
        }
        return raw.map { it.copy(collected = it.id in collectedIds) }
    }

    internal fun defaultPlatesFor(region: GameRegion, claimedRewardIds: Set<String>): List<FloorPuzzlePlate> {
        val raw = when (region) {
            GameRegion.PRISON -> listOf(FloorPuzzlePlate("plate_prison_vault", 730f, 580f))
            GameRegion.CRYPT -> listOf(FloorPuzzlePlate("plate_crypt_sigil", 440f, 430f))
            GameRegion.SHROUDED_FOREST -> listOf(FloorPuzzlePlate("plate_forest_rune", 660f, 490f))
            GameRegion.DROWNED_MINES -> listOf(FloorPuzzlePlate("plate_mines_sluice", 610f, 300f))
            else -> emptyList()
        }
        return raw.map { it.copy(activated = "reward_${it.id}" in claimedRewardIds) }
    }

    fun buildRegion(
        region: GameRegion,
        checkpoint: CheckpointData? = null,
        language: GameLanguage = GameLanguage.AR
    ): WorldState = when (region) {
        GameRegion.PRISON -> buildPrison(checkpoint, language)
        GameRegion.CRYPT -> buildCrypt(checkpoint, language)
        GameRegion.CITY_OF_ASH -> ExtendedStagesBlueprint.buildCityOfAsh(checkpoint, language)
        GameRegion.BLOOD_GATE -> ExtendedStagesBlueprint.buildBloodGate(checkpoint, language)
        GameRegion.SHROUDED_FOREST -> ExtendedStagesBlueprint.buildShroudedForest(checkpoint, language)
        GameRegion.DROWNED_MINES -> ExtendedStagesBlueprint.buildDrownedMines(checkpoint, language)
        GameRegion.FROST_BRIDGE -> ExtendedStagesBlueprint.buildFrostBridge(checkpoint, language)
        GameRegion.OATH_OF_FLAME -> ExtendedStagesBlueprint.buildOathOfFlame(checkpoint, language)
        GameRegion.ROAD_OF_BANNERS -> ExtendedStagesBlueprint.buildRoadOfBanners(checkpoint, language)
        GameRegion.ROYAL_SIEGE -> ExtendedStagesBlueprint.buildRoyalSiege(checkpoint, language)
        GameRegion.ROYAL_THRONE -> ExtendedStagesBlueprint.buildRoyalThrone(checkpoint, language)
    }

    fun regionObjective(
        region: GameRegion,
        hasKey: Boolean,
        gateOpened: Boolean,
        bossDefeated: Boolean,
        sealsDone: Int,
        sealsTotal: Int,
        hasCloak: Boolean,
        metalFragmentCollected: Boolean,
        language: GameLanguage = GameLanguage.AR
    ): String = when (region) {
        GameRegion.PRISON -> prisonObjective(hasKey, gateOpened, bossDefeated, language, metalFragmentCollected)
        GameRegion.CRYPT -> cryptObjective(sealsDone, sealsTotal, hasCloak, language)
        else -> ExtendedStagesBlueprint.stageObjective(region, hasKey, gateOpened, bossDefeated, sealsDone, sealsTotal, language)
    }

    fun prisonObjective(
        hasKey: Boolean,
        gateOpened: Boolean,
        bossDefeated: Boolean,
        language: GameLanguage = GameLanguage.AR,
        metalFragmentCollected: Boolean = true
    ): String {
        val isAr = language == GameLanguage.AR
        return when {
            gateOpened -> if (isAr) "اعبر البوابة نحو غابة الظل (الفصل 2: العالم المنسي)" else "Enter the portal to Shadow Forest (Ch 2: The Forgotten World)"
            hasKey && !bossDefeated -> if (isAr) "اهزم قائد السجن عند البوابة الشرقية" else "Defeat The Prison Commander at the eastern gate"
            hasKey -> if (isAr) "افتح البوابة الشرقية بمفتاح السجن" else "Unlock the eastern gate with the Prison Key"
            !metalFragmentCollected -> if (isAr) "اكسر قيودك وابحث عن سلاح أو مفتاح السجن" else "Escape the cell — find a weapon or the Prison Key"
            else -> if (isAr) "اسرق مفتاح السجن من الرواق الشمالي وتجنّب الدورية" else "Steal the Prison Key from the north alcove"
        }
    }

    fun cryptObjective(
        done: Int,
        total: Int,
        hasCloak: Boolean,
        language: GameLanguage = GameLanguage.AR
    ): String {
        val isAr = language == GameLanguage.AR
        return when {
            hasCloak -> if (isAr) "انكشف سر الدم — تقدّم إلى الفصل 7: جيش الملك" else "Blood Secret revealed — enter the portal to Ch 7: The King's Army"
            done < total -> if (isAr) "أيقظ أختام معبد الظل القديم ($done / $total)" else "Awaken the Shadow Temple Seals ($done / $total)"
            else -> if (isAr) "اهزم حارس الظل القديم واقترب من المذبح لكشف سر السلالة" else "Defeat the Ancient Shadow Guardian and claim the altar"
        }
    }
}

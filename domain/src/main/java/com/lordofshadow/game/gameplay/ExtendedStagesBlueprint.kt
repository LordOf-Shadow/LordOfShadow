package com.lordofshadow.game.gameplay

import com.lordofshadow.core.common.GameLanguage
import com.lordofshadow.core.common.Vec2
import com.lordofshadow.game.world.RectBounds

/**
 * Builders for the 9-Chapter Master Story stages & Open-World Side Zones:
 * Ch 2 Shrouded Forest (Forest Guardian), Ch 3 Frost Bridge (Kael),
 * Ch 4 Road of Banners (Lilith), Ch 5 Royal Siege (Seraphina),
 * Ch 7 Blood Gate (Royal General), Ch 8 Royal Throne (King Darius),
 * Ch 9 Oath of Flame (Shadow Core Sanctuary), plus Side Zones City of Ash & Drowned Mines.
 */
internal object ExtendedStagesBlueprint {

    fun buildCityOfAsh(checkpoint: CheckpointData?, language: GameLanguage): WorldState {
        val isAr = language == GameLanguage.AR
        val w = GameRegion.CITY_OF_ASH.worldWidth
        val h = GameRegion.CITY_OF_ASH.worldHeight
        val walls = listOf(
            RectBounds(0f, 0f, w, 48f),
            RectBounds(0f, h - 48f, w, h),
            RectBounds(0f, 0f, 48f, h),
            RectBounds(w - 48f, 0f, w, h),
            // Ruined market buildings & alleys
            RectBounds(280f, 160f, 460f, 340f),
            RectBounds(280f, 540f, 460f, 740f),
            RectBounds(640f, 290f, 790f, 560f),
            RectBounds(930f, 120f, 1080f, 310f),
            RectBounds(930f, 600f, 1080f, 790f),
            // Eastern courtyard gate wall
            RectBounds(1250f, 48f, 1296f, 385f),
            RectBounds(1250f, 535f, 1296f, h - 48f)
        )
        val hasKey = checkpoint?.takeIf { it.region == GameRegion.CITY_OF_ASH }?.hasKey == true
        val gateOpened = checkpoint?.takeIf { it.region == GameRegion.CITY_OF_ASH }?.gateOpened == true
        val guards = listOf(
            EnemyState(
                id = "ash_patrol_01", name = if (isAr) "دورية الرماد" else "Ash Patrol",
                x = 530f, y = 450f, facingAngle = 0f, health = 74f, maxHealth = 74f,
                archetype = EnemyArchetype.PRISON_GUARD,
                waypoints = listOf(Vec2(530f, 200f), Vec2(530f, 700f))
            ),
            EnemyState(
                id = "ash_archer_01", name = if (isAr) "رامي السطح" else "Alley Archer",
                x = 860f, y = 210f, facingAngle = Math.PI.toFloat() * 0.5f, health = 58f, maxHealth = 58f,
                archetype = EnemyArchetype.ARCHER,
                waypoints = listOf(Vec2(840f, 190f), Vec2(880f, 420f))
            ),
            EnemyState(
                id = "ash_elite_01", name = if (isAr) "حارس ليان" else "Patrol Sergeant",
                x = 1120f, y = 460f, facingAngle = Math.PI.toFloat(), health = 110f, maxHealth = 110f,
                archetype = EnemyArchetype.ELITE_GUARD,
                waypoints = listOf(Vec2(1130f, 350f), Vec2(1130f, 570f))
            ),
            EnemyState(
                id = "ash_hound_01", name = if (isAr) "كلب الرماد" else "Ash Hound",
                x = 600f, y = 140f, facingAngle = Math.PI.toFloat(), health = 68f, maxHealth = 68f,
                archetype = EnemyArchetype.SHADOW_BEAST,
                waypoints = listOf(Vec2(540f, 140f), Vec2(820f, 140f))
            ),
            EnemyState(
                id = "ash_undead_01", name = if (isAr) "شبح الرماد" else "Ash Revenant",
                x = 1160f, y = 240f, facingAngle = Math.PI.toFloat() * 0.5f, health = 82f, maxHealth = 82f,
                archetype = EnemyArchetype.UNDEAD_SENTINEL,
                waypoints = listOf(Vec2(1160f, 180f), Vec2(1160f, 700f))
            )
        )
        val torches = listOf(
            TorchProp(210f, 460f, 210f, 0.3f),
            TorchProp(550f, 160f, 205f, 1.1f),
            TorchProp(550f, 740f, 205f, 2.2f),
            TorchProp(860f, 460f, 220f, 3.0f),
            TorchProp(1210f, 360f, 230f, 3.8f),
            TorchProp(1210f, 560f, 230f, 4.6f),
            TorchProp(1430f, 460f, 250f, 0.7f, isViolet = true)
        )
        val props = listOf(
            BiomeProp(BiomePropKind.RUIN_PILLAR, 370f, 440f, 1.1f),
            BiomeProp(BiomePropKind.FOUNTAIN, 720f, 690f, 1.15f),
            BiomeProp(BiomePropKind.BANNER, 1230f, 320f, 1.0f),
            BiomeProp(BiomePropKind.BANNER, 1230f, 600f, 1.0f)
        )
        return baseWorld(
            region = GameRegion.CITY_OF_ASH,
            checkpoint = checkpoint,
            walls = walls,
            lockedGate = if (gateOpened) null else RectBounds(1250f, 385f, 1296f, 535f),
            guards = guards,
            torches = torches,
            props = props,
            keyPos = if (hasKey || gateOpened) null else Vec2(855f, 720f),
            gatePos = Vec2(1272f, 460f),
            exitPos = Vec2(1430f, 460f),
            evidencePos = Vec2(215f, 250f),
            hasKey = hasKey,
            gateOpened = gateOpened,
            bossDefeated = true,
            objective = stageObjective(GameRegion.CITY_OF_ASH, hasKey, gateOpened, true, 0, 0, language),
            dialogue = DialogueCue(
                speaker = if (isAr) "ليان" else "Layan",
                text = if (isAr) "المدينة تحترق تحت المطر! خذ مفتاح البوابة الشرقية من الزقاق الجنوبي ولحقني إلى بوابة الدم." else "The city burns under the rain! Grab the east gate key from the south alley and reach the Blood Gate.",
                remainingSeconds = 5.4f
            )
        )
    }

    fun buildBloodGate(checkpoint: CheckpointData?, language: GameLanguage): WorldState {
        val isAr = language == GameLanguage.AR
        val w = GameRegion.BLOOD_GATE.worldWidth
        val h = GameRegion.BLOOD_GATE.worldHeight
        val walls = listOf(
            RectBounds(0f, 0f, w, 58f),
            RectBounds(0f, h - 58f, w, h),
            RectBounds(0f, 0f, 48f, h),
            RectBounds(w - 48f, 0f, w, h),
            // Narrow fortress bridge parapets
            RectBounds(300f, 58f, 640f, 210f),
            RectBounds(300f, 670f, 640f, h - 58f),
            // Cover bastions
            RectBounds(740f, 250f, 810f, 340f),
            RectBounds(740f, 540f, 810f, 630f),
            // Blood Gate bulkhead
            RectBounds(1280f, 58f, 1328f, 365f),
            RectBounds(1280f, 515f, 1328f, h - 58f)
        )
        val same = checkpoint?.takeIf { it.region == GameRegion.BLOOD_GATE }
        val bossDefeated = same?.bossDefeated == true
        val hasKey = same?.hasKey == true || bossDefeated
        val gateOpened = same?.gateOpened == true
        val guards = buildList {
            add(
                EnemyState(
                    id = "bg_elite_01", name = if (isAr) "حارس البوابة" else "Gate Vanguard",
                    x = 500f, y = 440f, facingAngle = Math.PI.toFloat(), health = 96f, maxHealth = 96f,
                    archetype = EnemyArchetype.ELITE_GUARD,
                    waypoints = listOf(Vec2(450f, 330f), Vec2(580f, 550f))
                )
            )
            add(
                EnemyState(
                    id = "bg_archer_01", name = if (isAr) "رامي الحصن" else "Rampart Archer",
                    x = 850f, y = 210f, facingAngle = Math.PI.toFloat() * 0.7f, health = 66f, maxHealth = 66f,
                    archetype = EnemyArchetype.ARCHER,
                    waypoints = listOf(Vec2(850f, 180f), Vec2(960f, 220f))
                )
            )
            add(
                EnemyState(
                    id = "bg_archer_02", name = if (isAr) "رامي الجسر" else "Bridge Archer",
                    x = 850f, y = 670f, facingAngle = -Math.PI.toFloat() * 0.7f, health = 66f, maxHealth = 66f,
                    archetype = EnemyArchetype.ARCHER,
                    waypoints = listOf(Vec2(850f, 690f), Vec2(960f, 650f))
                )
            )
            add(
                EnemyState(
                    id = "bg_knight_01", name = if (isAr) "فارس السور" else "Rampart Knight",
                    x = 1020f, y = 300f, facingAngle = Math.PI.toFloat(), health = 104f, maxHealth = 104f,
                    archetype = EnemyArchetype.FROST_KNIGHT,
                    waypoints = listOf(Vec2(980f, 250f), Vec2(1060f, 320f))
                )
            )
            add(
                EnemyState(
                    id = "bg_undead_01", name = if (isAr) "حارس المذبح" else "Blood Sentinel",
                    x = 1020f, y = 590f, facingAngle = Math.PI.toFloat(), health = 92f, maxHealth = 92f,
                    archetype = EnemyArchetype.UNDEAD_SENTINEL,
                    waypoints = listOf(Vec2(980f, 560f), Vec2(1060f, 620f))
                )
            )
            if ("boss_shadow_dragon" !in (checkpoint?.defeatedBossIds ?: emptySet())) {
                add(
                    EnemyState(
                        id = "boss_shadow_dragon",
                        name = if (isAr) "تنين الظلال النادر" else "The Shadow Dragon",
                        x = 760f, y = 440f, facingAngle = Math.PI.toFloat(),
                        health = 390f, maxHealth = 390f,
                        archetype = EnemyArchetype.BOSS_SHADOW_DRAGON,
                        isBoss = true,
                        waypoints = listOf(Vec2(760f, 290f), Vec2(940f, 440f), Vec2(760f, 590f))
                    )
                )
            }
            if (!bossDefeated) {
                add(
                    EnemyState(
                        id = "boss_royal_general", name = if (isAr) "القائد الملكي العام" else "The Royal General",
                        x = 1130f, y = 440f, facingAngle = Math.PI.toFloat(), health = 310f, maxHealth = 310f,
                        archetype = EnemyArchetype.ROYAL_CAPTAIN,
                        isBoss = true,
                        waypoints = listOf(Vec2(1120f, 340f), Vec2(1120f, 540f))
                    )
                )
            }
        }
        val torches = listOf(
            TorchProp(260f, 300f, 210f, 0.2f),
            TorchProp(260f, 580f, 210f, 1.3f),
            TorchProp(680f, 440f, 230f, 2.5f),
            TorchProp(1210f, 330f, 240f, 3.6f),
            TorchProp(1210f, 550f, 240f, 4.1f),
            TorchProp(1450f, 440f, 260f, 0.8f, isViolet = true)
        )
        val props = listOf(
            BiomeProp(BiomePropKind.BANNER, 660f, 200f, 1.2f),
            BiomeProp(BiomePropKind.BANNER, 660f, 680f, 1.2f),
            BiomeProp(BiomePropKind.BRAZIER_STATUE, 1250f, 290f, 1.1f),
            BiomeProp(BiomePropKind.BRAZIER_STATUE, 1250f, 590f, 1.1f)
        )
        return baseWorld(
            region = GameRegion.BLOOD_GATE,
            checkpoint = checkpoint,
            walls = walls,
            lockedGate = if (gateOpened) null else RectBounds(1280f, 365f, 1328f, 515f),
            guards = guards,
            torches = torches,
            props = props,
            keyPos = if (hasKey || gateOpened) null else Vec2(960f, 440f),
            gatePos = Vec2(1304f, 440f),
            exitPos = Vec2(1450f, 440f),
            hasKey = hasKey,
            gateOpened = gateOpened,
            bossDefeated = bossDefeated,
            bossTriggerX = 900f,
            objective = stageObjective(GameRegion.BLOOD_GATE, hasKey, gateOpened, bossDefeated, 0, 0, language),
            dialogue = DialogueCue(
                speaker = if (isAr) "آدم" else "Adam",
                text = if (isAr) "جيش الملك يحمي العاصمة عند بوابة الدم! اهزم القائد الملكي العام لفتح الطريق إلى قلعة داريوس." else "The King's army holds the Blood Gate! Defeat the Royal General to storm Darius's castle.",
                remainingSeconds = 5.4f
            )
        )
    }

    fun buildShroudedForest(checkpoint: CheckpointData?, language: GameLanguage): WorldState {
        val isAr = language == GameLanguage.AR
        val w = GameRegion.SHROUDED_FOREST.worldWidth
        val h = GameRegion.SHROUDED_FOREST.worldHeight
        val walls = listOf(
            RectBounds(0f, 0f, w, 48f),
            RectBounds(0f, h - 48f, w, h),
            RectBounds(0f, 0f, 48f, h),
            RectBounds(w - 48f, 0f, w, h),
            // Ancient root clusters & standing stones
            RectBounds(330f, 170f, 420f, 270f),
            RectBounds(330f, 690f, 420f, 790f),
            RectBounds(710f, 380f, 810f, 480f),
            RectBounds(1040f, 180f, 1130f, 270f),
            RectBounds(1040f, 710f, 1130f, 800f),
            // Shrine portal wall
            RectBounds(1350f, 48f, 1394f, 415f),
            RectBounds(1350f, 565f, 1394f, h - 48f)
        )
        val same = checkpoint?.takeIf { it.region == GameRegion.SHROUDED_FOREST }
        val activated = same?.activatedSealIds ?: emptySet()
        val bossDefeated = same?.bossDefeated == true
        val gateOpened = same?.gateOpened == true
        val seals = listOf(
            SealProp("forest_seal_1", if (isAr) "ضريح الجذور" else "Root Shrine", 470f, 160f, "forest_seal_1" in activated),
            SealProp("forest_seal_2", if (isAr) "ضريح الضباب" else "Mist Shrine", 470f, 820f, "forest_seal_2" in activated),
            SealProp("forest_seal_3", if (isAr) "ضريح القمر" else "Moon Shrine", 960f, 490f, "forest_seal_3" in activated)
        )
        val guards = buildList {
            add(
                EnemyState(
                    id = "forest_beast_01", name = if (isAr) "ذئب الظل" else "Shadow Wolf",
                    x = 520f, y = 340f, facingAngle = 0f, health = 72f, maxHealth = 72f,
                    archetype = EnemyArchetype.SHADOW_BEAST,
                    waypoints = listOf(Vec2(480f, 250f), Vec2(690f, 340f), Vec2(560f, 560f))
                )
            )
            add(
                EnemyState(
                    id = "forest_beast_02", name = if (isAr) "الكلب ذو الرؤوس الثلاثة" else "Three-Headed Hound",
                    x = 620f, y = 700f, facingAngle = -0.6f, health = 96f, maxHealth = 96f,
                    archetype = EnemyArchetype.THREE_HEADED_HOUND,
                    waypoints = listOf(Vec2(520f, 750f), Vec2(850f, 670f))
                )
            )
            add(
                EnemyState(
                    id = "forest_archer_01", name = if (isAr) "صياد الضباب" else "Mist Ranger",
                    x = 920f, y = 260f, facingAngle = Math.PI.toFloat() * 0.6f, health = 66f, maxHealth = 66f,
                    archetype = EnemyArchetype.ARCHER,
                    waypoints = listOf(Vec2(880f, 240f), Vec2(980f, 300f))
                )
            )
            add(
                EnemyState(
                    id = "forest_undead_01", name = if (isAr) "هائم الغابة" else "Fog Wraith",
                    x = 760f, y = 700f, facingAngle = Math.PI.toFloat(), health = 82f, maxHealth = 82f,
                    archetype = EnemyArchetype.UNDEAD_SENTINEL,
                    waypoints = listOf(Vec2(690f, 700f), Vec2(880f, 700f))
                )
            )
            add(
                EnemyState(
                    id = "forest_elite_01", name = if (isAr) "حارس الأطلال" else "Shrine Guard",
                    x = 1200f, y = 260f, facingAngle = Math.PI.toFloat() * 0.5f, health = 96f, maxHealth = 96f,
                    archetype = EnemyArchetype.ELITE_GUARD,
                    waypoints = listOf(Vec2(1200f, 200f), Vec2(1200f, 740f))
                )
            )
            if (!bossDefeated) {
                add(
                    EnemyState(
                        id = "boss_forest_guardian", name = if (isAr) "حارس الغابة" else "The Forest Guardian",
                        x = 1210f, y = 490f, facingAngle = Math.PI.toFloat(), health = 280f, maxHealth = 280f,
                        archetype = EnemyArchetype.BOSS_FOREST_ALPHA,
                        isBoss = true,
                        waypoints = listOf(Vec2(1210f, 350f), Vec2(1210f, 630f))
                    )
                )
            }
        }
        val torches = listOf(
            TorchProp(470f, 160f, 210f, 0.4f, isViolet = true),
            TorchProp(470f, 820f, 210f, 1.8f, isViolet = true),
            TorchProp(960f, 490f, 230f, 2.9f, isViolet = true),
            TorchProp(1480f, 490f, 260f, 0.5f, isViolet = true)
        )
        val props = listOf(
            BiomeProp(BiomePropKind.TREE, 240f, 220f, 1.2f),
            BiomeProp(BiomePropKind.TREE, 240f, 760f, 1.3f),
            BiomeProp(BiomePropKind.TREE, 580f, 140f, 1.15f),
            BiomeProp(BiomePropKind.TREE, 610f, 860f, 1.25f),
            BiomeProp(BiomePropKind.TREE, 860f, 140f, 1.4f),
            BiomeProp(BiomePropKind.TREE, 890f, 840f, 1.3f),
            BiomeProp(BiomePropKind.TREE, 1180f, 160f, 1.2f),
            BiomeProp(BiomePropKind.TREE, 1180f, 820f, 1.2f),
            BiomeProp(BiomePropKind.CRYSTAL, 760f, 330f, 1.0f),
            BiomeProp(BiomePropKind.CRYSTAL, 760f, 540f, 1.0f),
            BiomeProp(BiomePropKind.FOUNTAIN, 470f, 490f, 1.1f)
        )
        return baseWorld(
            region = GameRegion.SHROUDED_FOREST,
            checkpoint = checkpoint,
            walls = walls,
            lockedGate = if (gateOpened) null else RectBounds(1350f, 415f, 1394f, 565f),
            guards = guards,
            torches = torches,
            props = props,
            seals = seals,
            gatePos = Vec2(1372f, 490f),
            exitPos = Vec2(1490f, 490f),
            hasKey = seals.all { it.activated },
            gateOpened = gateOpened,
            bossDefeated = bossDefeated,
            bossTriggerX = 1020f,
            objective = stageObjective(GameRegion.SHROUDED_FOREST, seals.all { it.activated }, gateOpened, bossDefeated, seals.count { it.activated }, seals.size, language),
            dialogue = DialogueCue(
                speaker = if (isAr) "آدم" else "Adam",
                text = if (isAr) "هذه هي غابة الظل... أيقظ الأضرحة الثلاثة واهزم حارس الغابة لتشق طريقك نحو القلعة المدمرة وكايل." else "The Shadow Forest... awaken all three shrines and defeat The Forest Guardian to reach Kael.",
                remainingSeconds = 5.4f
            )
        )
    }

    fun buildDrownedMines(checkpoint: CheckpointData?, language: GameLanguage): WorldState {
        val isAr = language == GameLanguage.AR
        val w = GameRegion.DROWNED_MINES.worldWidth
        val h = GameRegion.DROWNED_MINES.worldHeight
        val walls = listOf(
            RectBounds(0f, 0f, w, 48f),
            RectBounds(0f, h - 48f, w, h),
            RectBounds(0f, 0f, 48f, h),
            RectBounds(w - 48f, 0f, w, h),
            // Flooded tunnel dividers
            RectBounds(300f, 48f, 360f, 330f),
            RectBounds(300f, 570f, 360f, h - 48f),
            RectBounds(640f, 220f, 700f, 680f),
            RectBounds(940f, 48f, 1000f, 340f),
            RectBounds(940f, 560f, 1000f, h - 48f),
            // Sluice gate wall
            RectBounds(1240f, 48f, 1286f, 385f),
            RectBounds(1240f, 515f, 1286f, h - 48f)
        )
        val same = checkpoint?.takeIf { it.region == GameRegion.DROWNED_MINES }
        val hasKey = same?.hasKey == true
        val gateOpened = same?.gateOpened == true
        val guards = listOf(
            EnemyState(
                id = "mine_undead_01", name = if (isAr) "حارس المنجم الغارق" else "Drowned Sentinel",
                x = 500f, y = 210f, facingAngle = Math.PI.toFloat() * 0.5f, health = 92f, maxHealth = 92f,
                archetype = EnemyArchetype.UNDEAD_SENTINEL,
                waypoints = listOf(Vec2(480f, 160f), Vec2(480f, 740f))
            ),
            EnemyState(
                id = "mine_golem_01", name = if (isAr) "عملاق الحجر" else "Stone Golem",
                x = 820f, y = 450f, facingAngle = Math.PI.toFloat(), health = 160f, maxHealth = 160f,
                archetype = EnemyArchetype.STONE_GOLEM,
                waypoints = listOf(Vec2(820f, 250f), Vec2(820f, 680f))
            ),
            EnemyState(
                id = "mine_elite_01", name = if (isAr) "حارس السد" else "Sluice Warden",
                x = 1120f, y = 450f, facingAngle = Math.PI.toFloat(), health = 118f, maxHealth = 118f,
                archetype = EnemyArchetype.ELITE_GUARD,
                waypoints = listOf(Vec2(1120f, 360f), Vec2(1120f, 540f))
            ),
            EnemyState(
                id = "mine_archer_01", name = if (isAr) "رامي النفق" else "Tunnel Marksman",
                x = 500f, y = 700f, facingAngle = -Math.PI.toFloat() * 0.5f, health = 66f, maxHealth = 66f,
                archetype = EnemyArchetype.ARCHER,
                waypoints = listOf(Vec2(430f, 690f), Vec2(560f, 700f))
            ),
            EnemyState(
                id = "mine_hound_01", name = if (isAr) "كلب الأعماق" else "Abyss Hound",
                x = 1120f, y = 220f, facingAngle = Math.PI.toFloat(), health = 76f, maxHealth = 76f,
                archetype = EnemyArchetype.SHADOW_BEAST,
                waypoints = listOf(Vec2(1070f, 180f), Vec2(1160f, 300f))
            )
        )
        val torches = listOf(
            TorchProp(220f, 450f, 210f, 0.2f),
            TorchProp(520f, 450f, 220f, 1.5f, isViolet = true),
            TorchProp(820f, 150f, 210f, 2.4f),
            TorchProp(820f, 750f, 210f, 3.3f),
            TorchProp(1420f, 450f, 255f, 0.9f, isViolet = true)
        )
        val props = listOf(
            BiomeProp(BiomePropKind.WATER_POOL, 470f, 450f, 1.8f),
            BiomeProp(BiomePropKind.WATER_POOL, 820f, 520f, 1.6f),
            BiomeProp(BiomePropKind.CRYSTAL, 610f, 160f, 1.2f),
            BiomeProp(BiomePropKind.CRYSTAL, 1080f, 740f, 1.15f)
        )
        return baseWorld(
            region = GameRegion.DROWNED_MINES,
            checkpoint = checkpoint,
            walls = walls,
            lockedGate = if (gateOpened) null else RectBounds(1240f, 385f, 1286f, 515f),
            guards = guards,
            torches = torches,
            props = props,
            keyPos = if (hasKey || gateOpened) null else Vec2(820f, 760f),
            gatePos = Vec2(1263f, 450f),
            exitPos = Vec2(1420f, 450f),
            hasKey = hasKey,
            gateOpened = gateOpened,
            bossDefeated = true,
            objective = stageObjective(GameRegion.DROWNED_MINES, hasKey, gateOpened, true, 0, 0, language),
            dialogue = DialogueCue(
                speaker = if (isAr) "آدم" else "Adam",
                text = if (isAr) "معدن هذه المناجم يخترق الدروع الملكية... ابحث عن مفتاح السد وتجاوز الحارس الحجري." else "Mine steel breaks royal armor... find the sluice key past the Stone Golem.",
                remainingSeconds = 5.0f
            )
        )
    }

    fun buildFrostBridge(checkpoint: CheckpointData?, language: GameLanguage): WorldState {
        val isAr = language == GameLanguage.AR
        val w = GameRegion.FROST_BRIDGE.worldWidth
        val h = GameRegion.FROST_BRIDGE.worldHeight
        val walls = listOf(
            RectBounds(0f, 0f, w, 64f),
            RectBounds(0f, h - 64f, w, h),
            RectBounds(0f, 0f, 48f, h),
            RectBounds(w - 48f, 0f, w, h),
            // Glacier bridge narrows
            RectBounds(260f, 64f, 660f, 180f),
            RectBounds(260f, 640f, 660f, h - 64f),
            // Ice gate
            RectBounds(1250f, 64f, 1296f, 345f),
            RectBounds(1250f, 475f, 1296f, h - 64f)
        )
        val same = checkpoint?.takeIf { it.region == GameRegion.FROST_BRIDGE }
        val bossDefeated = same?.bossDefeated == true
        val gateOpened = same?.gateOpened == true
        val guards = buildList {
            add(
                EnemyState(
                    id = "frost_knight_01", name = if (isAr) "فارس الجليد" else "Frost Knight",
                    x = 560f, y = 320f, facingAngle = Math.PI.toFloat(), health = 112f, maxHealth = 112f,
                    archetype = EnemyArchetype.FROST_KNIGHT,
                    waypoints = listOf(Vec2(500f, 260f), Vec2(620f, 540f))
                )
            )
            add(
                EnemyState(
                    id = "frost_archer_01", name = if (isAr) "رامي الصقيع" else "Frost Archer",
                    x = 820f, y = 220f, facingAngle = Math.PI.toFloat() * 0.7f, health = 70f, maxHealth = 70f,
                    archetype = EnemyArchetype.ARCHER,
                    waypoints = listOf(Vec2(760f, 190f), Vec2(900f, 240f))
                )
            )
            add(
                EnemyState(
                    id = "frost_hound_01", name = if (isAr) "ذئب الجليد" else "Ice Hound",
                    x = 780f, y = 600f, facingAngle = Math.PI.toFloat(), health = 78f, maxHealth = 78f,
                    archetype = EnemyArchetype.SHADOW_BEAST,
                    waypoints = listOf(Vec2(730f, 550f), Vec2(880f, 620f))
                )
            )
            if (!bossDefeated) {
                add(
                    EnemyState(
                        id = "boss_kael", name = if (isAr) "كايل — الوريث الملكي" else "Kael — The Royal Heir",
                        x = 1040f, y = 410f, facingAngle = Math.PI.toFloat(), health = 320f, maxHealth = 320f,
                        archetype = EnemyArchetype.BOSS_KAEL,
                        isBoss = true,
                        waypoints = listOf(Vec2(1040f, 300f), Vec2(1040f, 520f))
                    )
                )
            }
        }
        val torches = listOf(
            TorchProp(260f, 240f, 210f, 0.2f, isViolet = true),
            TorchProp(260f, 580f, 210f, 1.4f, isViolet = true),
            TorchProp(740f, 200f, 220f, 2.2f, isViolet = true),
            TorchProp(740f, 620f, 220f, 3.1f, isViolet = true),
            TorchProp(1400f, 410f, 260f, 0.6f, isViolet = true)
        )
        val props = listOf(
            BiomeProp(BiomePropKind.ICE_SPIRE, 420f, 140f, 1.4f),
            BiomeProp(BiomePropKind.ICE_SPIRE, 420f, 680f, 1.3f),
            BiomeProp(BiomePropKind.ICE_SPIRE, 900f, 150f, 1.5f),
            BiomeProp(BiomePropKind.ICE_SPIRE, 900f, 670f, 1.5f)
        )
        return baseWorld(
            region = GameRegion.FROST_BRIDGE,
            checkpoint = checkpoint,
            walls = walls,
            lockedGate = if (gateOpened) null else RectBounds(1250f, 345f, 1296f, 475f),
            guards = guards,
            torches = torches,
            props = props,
            gatePos = Vec2(1273f, 410f),
            exitPos = Vec2(1400f, 410f),
            hasKey = true,
            gateOpened = gateOpened,
            bossDefeated = bossDefeated,
            bossTriggerX = 760f,
            objective = stageObjective(GameRegion.FROST_BRIDGE, true, gateOpened, bossDefeated, 0, 0, language),
            dialogue = DialogueCue(
                speaker = if (isAr) "كايل" else "Kael",
                text = if (isAr) "أنت مجرد وريث مكسور يا آدم... اهزمني إن أردت انتزاع اندفاع الظل!" else "You are a broken heir, Adam... defeat me if you claim the Shadow Dash!",
                remainingSeconds = 5.6f
            )
        )
    }

    fun buildOathOfFlame(checkpoint: CheckpointData?, language: GameLanguage): WorldState {
        val isAr = language == GameLanguage.AR
        val w = GameRegion.OATH_OF_FLAME.worldWidth
        val h = GameRegion.OATH_OF_FLAME.worldHeight
        val walls = listOf(
            RectBounds(0f, 0f, w, 52f),
            RectBounds(0f, h - 52f, w, h),
            RectBounds(0f, 0f, 48f, h),
            RectBounds(w - 48f, 0f, w, h),
            // Volcanic obsidian buttresses
            RectBounds(340f, 150f, 430f, 340f),
            RectBounds(340f, 580f, 430f, 770f),
            RectBounds(690f, 290f, 770f, 630f),
            // Sealed citadel gatehouse wall
            RectBounds(1270f, 52f, 1320f, 385f),
            RectBounds(1270f, 535f, 1320f, h - 52f)
        )
        val same = checkpoint?.takeIf { it.region == GameRegion.OATH_OF_FLAME }
        val coreAbsorbed = same?.shadowCoreAbsorbed == true || checkpoint?.shadowCoreAbsorbed == true
        val guards = listOf(
            EnemyState(
                id = "core_sentinel_01", name = if (isAr) "حارس نواة الظل" else "Shadow Core Sentinel",
                x = 520f, y = 260f, facingAngle = Math.PI.toFloat(), health = 118f, maxHealth = 118f,
                archetype = EnemyArchetype.ELITE_GUARD,
                waypoints = listOf(Vec2(510f, 200f), Vec2(510f, 710f))
            ),
            EnemyState(
                id = "core_golem_01", name = if (isAr) "عملاق الأوبسيديان" else "Obsidian Guardian",
                x = 870f, y = 460f, facingAngle = Math.PI.toFloat(), health = 165f, maxHealth = 165f,
                archetype = EnemyArchetype.STONE_GOLEM,
                waypoints = listOf(Vec2(860f, 260f), Vec2(860f, 660f))
            ),
            EnemyState(
                id = "core_knight_01", name = if (isAr) "فارس الكسوف الأخير" else "Final Eclipse Knight",
                x = 640f, y = 740f, facingAngle = -Math.PI.toFloat() * 0.5f, health = 128f, maxHealth = 128f,
                archetype = EnemyArchetype.FROST_KNIGHT,
                waypoints = listOf(Vec2(580f, 740f), Vec2(780f, 740f))
            )
        )
        val torches = listOf(
            TorchProp(250f, 300f, 240f, 0.2f, isViolet = true),
            TorchProp(250f, 620f, 240f, 1.4f, isViolet = true),
            TorchProp(600f, 460f, 250f, 2.2f, isViolet = true),
            TorchProp(1110f, 460f, 360f, 0.0f, isViolet = true),
            TorchProp(1210f, 320f, 240f, 3.0f, isViolet = true),
            TorchProp(1210f, 600f, 240f, 4.1f, isViolet = true)
        )
        val props = listOf(
            BiomeProp(BiomePropKind.CRYSTAL, 500f, 460f, 1.5f),
            BiomeProp(BiomePropKind.CRYSTAL, 930f, 210f, 1.35f),
            BiomeProp(BiomePropKind.CRYSTAL, 930f, 710f, 1.35f),
            BiomeProp(BiomePropKind.BRAZIER_STATUE, 1040f, 300f, 1.3f),
            BiomeProp(BiomePropKind.BRAZIER_STATUE, 1040f, 620f, 1.3f),
            BiomeProp(BiomePropKind.BANNER, 1230f, 260f, 1.25f),
            BiomeProp(BiomePropKind.BANNER, 1230f, 660f, 1.25f)
        )
        return baseWorld(
            region = GameRegion.OATH_OF_FLAME,
            checkpoint = checkpoint,
            walls = walls,
            lockedGate = null,
            guards = guards,
            torches = torches,
            props = props,
            gatePos = null,
            exitPos = null,
            cloakPedestalPos = Vec2(1110f, 460f),
            hasKey = true,
            gateOpened = true,
            bossDefeated = true,
            bossTriggerX = 830f,
            objective = stageObjective(GameRegion.OATH_OF_FLAME, true, true, coreAbsorbed, 0, 0, language),
            dialogue = DialogueCue(
                speaker = if (isAr) "نواة الظل" else "The Shadow Core",
                text = if (isAr) "سقط الملك داريوس... اقترب من نواة الظل لتحقق التحول الأخير وتصبح سيد الظلال!" else "King Darius has fallen... approach the Shadow Core altar to awaken your final transformation!",
                remainingSeconds = 5.8f
            )
        )
    }

    fun buildRoadOfBanners(checkpoint: CheckpointData?, language: GameLanguage): WorldState {
        val isAr = language == GameLanguage.AR
        val w = GameRegion.ROAD_OF_BANNERS.worldWidth
        val h = GameRegion.ROAD_OF_BANNERS.worldHeight
        val walls = listOf(
            RectBounds(0f, 0f, w, 52f),
            RectBounds(0f, h - 52f, w, h),
            RectBounds(0f, 0f, 48f, h),
            RectBounds(w - 48f, 0f, w, h),
            // Ravine cliffs framing the storm pass
            RectBounds(260f, 52f, 580f, 210f),
            RectBounds(260f, 690f, 580f, h - 52f),
            RectBounds(720f, 320f, 820f, 580f),
            // Barricade gate wall
            RectBounds(1320f, 52f, 1370f, 375f),
            RectBounds(1320f, 525f, 1370f, h - 52f)
        )
        val same = checkpoint?.takeIf { it.region == GameRegion.ROAD_OF_BANNERS }
        val bossDefeated = same?.bossDefeated == true
        val gateOpened = same?.gateOpened == true
        val guards = buildList {
            add(
                EnemyState(
                    id = "banner_beast_01", name = if (isAr) "مطارِد العاصفة" else "Storm Stalker",
                    x = 460f, y = 450f, facingAngle = Math.PI.toFloat(), health = 82f, maxHealth = 82f,
                    archetype = EnemyArchetype.SHADOW_BEAST,
                    waypoints = listOf(Vec2(420f, 310f), Vec2(620f, 590f))
                )
            )
            add(
                EnemyState(
                    id = "banner_archer_01", name = if (isAr) "رامي الوادي" else "Ravine Archer",
                    x = 890f, y = 210f, facingAngle = Math.PI.toFloat() * 0.7f, health = 72f, maxHealth = 72f,
                    archetype = EnemyArchetype.ARCHER,
                    waypoints = listOf(Vec2(870f, 190f), Vec2(1010f, 230f))
                )
            )
            add(
                EnemyState(
                    id = "banner_elite_01", name = if (isAr) "فارس القافلة المتمرد" else "Rogue Outrider",
                    x = 890f, y = 680f, facingAngle = -Math.PI.toFloat() * 0.7f, health = 114f, maxHealth = 114f,
                    archetype = EnemyArchetype.ELITE_GUARD,
                    waypoints = listOf(Vec2(860f, 650f), Vec2(1020f, 700f))
                )
            )
            add(
                EnemyState(
                    id = "banner_frost_01", name = if (isAr) "فارس الراية" else "Banner Knight",
                    x = 640f, y = 310f, facingAngle = Math.PI.toFloat() * 0.5f, health = 112f, maxHealth = 112f,
                    archetype = EnemyArchetype.FROST_KNIGHT,
                    waypoints = listOf(Vec2(640f, 260f), Vec2(640f, 640f))
                )
            )
            add(
                EnemyState(
                    id = "banner_undead_01", name = if (isAr) "طيف العاصفة" else "Storm Revenant",
                    x = 1020f, y = 450f, facingAngle = Math.PI.toFloat(), health = 92f, maxHealth = 92f,
                    archetype = EnemyArchetype.UNDEAD_SENTINEL,
                    waypoints = listOf(Vec2(960f, 340f), Vec2(1060f, 560f))
                )
            )
            if (!bossDefeated) {
                add(
                    EnemyState(
                        id = "boss_lilith", name = if (isAr) "ليليث — الساحرة المظلمة" else "Lilith — The Dark Sorceress",
                        x = 1150f, y = 450f, facingAngle = Math.PI.toFloat(), health = 330f, maxHealth = 330f,
                        archetype = EnemyArchetype.BOSS_LILITH,
                        isBoss = true,
                        waypoints = listOf(Vec2(1150f, 300f), Vec2(1150f, 600f))
                    )
                )
            }
        }
        val torches = listOf(
            TorchProp(230f, 270f, 220f, 0.3f),
            TorchProp(230f, 630f, 220f, 1.5f),
            TorchProp(650f, 450f, 240f, 2.5f),
            TorchProp(1250f, 320f, 240f, 3.6f),
            TorchProp(1250f, 580f, 240f, 4.4f),
            TorchProp(1490f, 450f, 260f, 0.7f, isViolet = true)
        )
        val props = listOf(
            BiomeProp(BiomePropKind.BANNER, 320f, 240f, 1.25f),
            BiomeProp(BiomePropKind.BANNER, 320f, 660f, 1.25f),
            BiomeProp(BiomePropKind.BANNER, 610f, 200f, 1.3f),
            BiomeProp(BiomePropKind.BANNER, 610f, 700f, 1.3f),
            BiomeProp(BiomePropKind.RUIN_PILLAR, 960f, 450f, 1.15f),
            BiomeProp(BiomePropKind.WATER_POOL, 560f, 540f, 1.4f)
        )
        return baseWorld(
            region = GameRegion.ROAD_OF_BANNERS,
            checkpoint = checkpoint,
            walls = walls,
            lockedGate = if (gateOpened) null else RectBounds(1320f, 375f, 1370f, 525f),
            guards = guards,
            torches = torches,
            props = props,
            gatePos = Vec2(1345f, 450f),
            exitPos = Vec2(1500f, 450f),
            hasKey = true,
            gateOpened = gateOpened,
            bossDefeated = bossDefeated,
            bossTriggerX = 870f,
            objective = stageObjective(GameRegion.ROAD_OF_BANNERS, true, gateOpened, bossDefeated, 0, 0, language),
            dialogue = DialogueCue(
                speaker = if (isAr) "ليليث" else "Lilith",
                text = if (isAr) "هل تستطيع هزيمة أوهام برج السحر؟ انتصر عليّ لتفتح قدرة نسخة الظل!" else "Can you shatter my illusions? Defeat me to unlock the Shadow Clone power!",
                remainingSeconds = 5.6f
            )
        )
    }

    fun buildRoyalSiege(checkpoint: CheckpointData?, language: GameLanguage): WorldState {
        val isAr = language == GameLanguage.AR
        val w = GameRegion.ROYAL_SIEGE.worldWidth
        val h = GameRegion.ROYAL_SIEGE.worldHeight
        val walls = listOf(
            RectBounds(0f, 0f, w, 52f),
            RectBounds(0f, h - 52f, w, h),
            RectBounds(0f, 0f, 48f, h),
            RectBounds(w - 48f, 0f, w, h),
            // Outer statue court colonnade
            RectBounds(360f, 180f, 440f, 260f),
            RectBounds(360f, 680f, 440f, 760f),
            RectBounds(720f, 180f, 800f, 260f),
            RectBounds(720f, 680f, 800f, 760f),
            // Great palace door bulkhead
            RectBounds(1320f, 52f, 1372f, 395f),
            RectBounds(1320f, 545f, 1372f, h - 52f)
        )
        val same = checkpoint?.takeIf { it.region == GameRegion.ROYAL_SIEGE }
        val bossDefeated = same?.bossDefeated == true
        val gateOpened = same?.gateOpened == true
        val guards = buildList {
            add(
                EnemyState(
                    id = "siege_elite_01", name = if (isAr) "نخبة الحرس الملكي" else "Royal Vanguard",
                    x = 540f, y = 350f, facingAngle = Math.PI.toFloat(), health = 124f, maxHealth = 124f,
                    archetype = EnemyArchetype.ELITE_GUARD,
                    waypoints = listOf(Vec2(540f, 260f), Vec2(540f, 680f))
                )
            )
            add(
                EnemyState(
                    id = "siege_frost_01", name = if (isAr) "فارس القصر" else "Palace Knight",
                    x = 840f, y = 590f, facingAngle = Math.PI.toFloat(), health = 132f, maxHealth = 132f,
                    archetype = EnemyArchetype.FROST_KNIGHT,
                    waypoints = listOf(Vec2(840f, 300f), Vec2(840f, 650f))
                )
            )
            add(
                EnemyState(
                    id = "siege_archer_01", name = if (isAr) "رامي السور الملكي" else "Wall Marksman",
                    x = 960f, y = 190f, facingAngle = Math.PI.toFloat() * 0.7f, health = 78f, maxHealth = 78f,
                    archetype = EnemyArchetype.ARCHER,
                    waypoints = listOf(Vec2(920f, 180f), Vec2(1060f, 210f))
                )
            )
            add(
                EnemyState(
                    id = "siege_golem_01", name = if (isAr) "حارس الساحة الحجري" else "Court Golem",
                    x = 980f, y = 520f, facingAngle = Math.PI.toFloat(), health = 158f, maxHealth = 158f,
                    archetype = EnemyArchetype.STONE_GOLEM,
                    waypoints = listOf(Vec2(940f, 380f), Vec2(1040f, 660f))
                )
            )
            add(
                EnemyState(
                    id = "siege_undead_01", name = if (isAr) "حارس الطيف" else "Phantom Sentinel",
                    x = 600f, y = 710f, facingAngle = Math.PI.toFloat(), health = 96f, maxHealth = 96f,
                    archetype = EnemyArchetype.UNDEAD_SENTINEL,
                    waypoints = listOf(Vec2(510f, 710f), Vec2(650f, 710f))
                )
            )
            if (!bossDefeated) {
                add(
                    EnemyState(
                        id = "boss_seraphina", name = if (isAr) "سيرافينا — محاربة الطيف" else "Seraphina — The Phantom Warrior",
                        x = 1160f, y = 470f, facingAngle = Math.PI.toFloat(), health = 365f, maxHealth = 365f,
                        archetype = EnemyArchetype.BOSS_SERAPHINA,
                        isBoss = true,
                        waypoints = listOf(Vec2(1160f, 340f), Vec2(1160f, 600f))
                    )
                )
            }
        }
        val torches = listOf(
            TorchProp(250f, 260f, 225f, 0.2f, isViolet = true),
            TorchProp(250f, 680f, 225f, 1.3f, isViolet = true),
            TorchProp(620f, 470f, 240f, 2.2f, isViolet = true),
            TorchProp(1250f, 340f, 250f, 3.1f, isViolet = true),
            TorchProp(1250f, 600f, 250f, 4.0f, isViolet = true),
            TorchProp(1500f, 470f, 270f, 0.5f, isViolet = true)
        )
        val props = listOf(
            BiomeProp(BiomePropKind.BRAZIER_STATUE, 400f, 130f, 1.25f),
            BiomeProp(BiomePropKind.BRAZIER_STATUE, 400f, 810f, 1.25f),
            BiomeProp(BiomePropKind.BRAZIER_STATUE, 760f, 130f, 1.25f),
            BiomeProp(BiomePropKind.BRAZIER_STATUE, 760f, 810f, 1.25f),
            BiomeProp(BiomePropKind.FOUNTAIN, 580f, 470f, 1.25f),
            BiomeProp(BiomePropKind.BANNER, 1285f, 300f, 1.35f),
            BiomeProp(BiomePropKind.BANNER, 1285f, 640f, 1.35f)
        )
        return baseWorld(
            region = GameRegion.ROYAL_SIEGE,
            checkpoint = checkpoint,
            walls = walls,
            lockedGate = if (gateOpened) null else RectBounds(1320f, 395f, 1372f, 545f),
            guards = guards,
            torches = torches,
            props = props,
            gatePos = Vec2(1346f, 470f),
            exitPos = Vec2(1500f, 470f),
            hasKey = true,
            gateOpened = gateOpened,
            bossDefeated = bossDefeated,
            bossTriggerX = 890f,
            objective = stageObjective(GameRegion.ROYAL_SIEGE, true, gateOpened, bossDefeated, 0, 0, language),
            dialogue = DialogueCue(
                speaker = if (isAr) "سيرافينا" else "Seraphina",
                text = if (isAr) "اختبر سرعتي في قصر الطيف يا آدم... إن هزمتني ستنال سرعة الطيف!" else "Match my blade inside the Phantom Palace, Adam — claim Phantom Speed if you can!",
                remainingSeconds = 5.6f
            )
        )
    }

    fun buildRoyalThrone(checkpoint: CheckpointData?, language: GameLanguage): WorldState {
        val isAr = language == GameLanguage.AR
        val w = GameRegion.ROYAL_THRONE.worldWidth
        val h = GameRegion.ROYAL_THRONE.worldHeight
        val walls = listOf(
            RectBounds(0f, 0f, w, 52f),
            RectBounds(0f, h - 52f, w, h),
            RectBounds(0f, 0f, 48f, h),
            RectBounds(w - 48f, 0f, w, h),
            // Grand palace colonnade
            RectBounds(360f, 170f, 440f, 250f),
            RectBounds(360f, 670f, 440f, 750f),
            RectBounds(680f, 170f, 760f, 250f),
            RectBounds(680f, 670f, 760f, 750f),
            RectBounds(1000f, 170f, 1080f, 250f),
            RectBounds(1000f, 670f, 1080f, 750f)
        )
        val same = checkpoint?.takeIf { it.region == GameRegion.ROYAL_THRONE }
        val bossDefeated = same?.bossDefeated == true
        val guards = buildList {
            add(
                EnemyState(
                    id = "throne_elite_01", name = if (isAr) "حرس العرش الملكي" else "Royal Throne Guard",
                    x = 500f, y = 310f, facingAngle = Math.PI.toFloat(), health = 128f, maxHealth = 128f,
                    archetype = EnemyArchetype.ELITE_GUARD,
                    waypoints = listOf(Vec2(500f, 250f), Vec2(500f, 650f))
                )
            )
            add(
                EnemyState(
                    id = "throne_hound_01", name = if (isAr) "الكلب الجهنمي" else "Three-Headed Hound",
                    x = 590f, y = 620f, facingAngle = Math.PI.toFloat(), health = 112f, maxHealth = 112f,
                    archetype = EnemyArchetype.THREE_HEADED_HOUND,
                    waypoints = listOf(Vec2(540f, 520f), Vec2(700f, 650f))
                )
            )
            add(
                EnemyState(
                    id = "throne_frost_01", name = if (isAr) "فارس الظلام" else "Dark Fantasy Knight",
                    x = 800f, y = 580f, facingAngle = Math.PI.toFloat(), health = 148f, maxHealth = 148f,
                    archetype = EnemyArchetype.FROST_KNIGHT,
                    waypoints = listOf(Vec2(800f, 280f), Vec2(800f, 640f))
                )
            )
            add(
                EnemyState(
                    id = "throne_lich_01", name = if (isAr) "الساحر الميت الليتش" else "Lich Undead Sorcerer",
                    x = 960f, y = 260f, facingAngle = Math.PI.toFloat() * 0.75f, health = 124f, maxHealth = 124f,
                    archetype = EnemyArchetype.LICH_SORCERER,
                    waypoints = listOf(Vec2(910f, 220f), Vec2(1010f, 300f))
                )
            )
            add(
                EnemyState(
                    id = "throne_archer_01", name = if (isAr) "رامي القصر الأعلى" else "High Sorceress",
                    x = 880f, y = 190f, facingAngle = Math.PI.toFloat() * 0.7f, health = 84f, maxHealth = 84f,
                    archetype = EnemyArchetype.ARCHER,
                    waypoints = listOf(Vec2(830f, 180f), Vec2(930f, 240f))
                )
            )
            add(
                EnemyState(
                    id = "throne_hound_02", name = if (isAr) "حارس داريوس ذو الرؤوس الثلاثة" else "Royal Three-Headed Hound",
                    x = 980f, y = 660f, facingAngle = -Math.PI.toFloat() * 0.75f, health = 118f, maxHealth = 118f,
                    archetype = EnemyArchetype.THREE_HEADED_HOUND,
                    waypoints = listOf(Vec2(900f, 610f), Vec2(1040f, 700f))
                )
            )
            add(
                EnemyState(
                    id = "throne_undead_01", name = if (isAr) "حاصد الأرواح" else "Soul Reaper",
                    x = 1120f, y = 320f, facingAngle = Math.PI.toFloat(), health = 112f, maxHealth = 112f,
                    archetype = EnemyArchetype.UNDEAD_SENTINEL,
                    waypoints = listOf(Vec2(1080f, 270f), Vec2(1140f, 400f))
                )
            )
            if (!bossDefeated) {
                add(
                    EnemyState(
                        id = "boss_darius", name = if (isAr) "الملك داريوس — ملك الظلال" else "Darius — The Shadow King",
                        x = 1230f, y = 460f, facingAngle = Math.PI.toFloat(), health = 580f, maxHealth = 580f,
                        archetype = EnemyArchetype.BOSS_DARIUS,
                        isBoss = true,
                        waypoints = listOf(Vec2(1230f, 310f), Vec2(1230f, 610f))
                    )
                )
            }
        }
        val torches = listOf(
            TorchProp(260f, 240f, 230f, 0.2f, isViolet = true),
            TorchProp(260f, 680f, 230f, 1.4f, isViolet = true),
            TorchProp(600f, 460f, 260f, 2.1f, isViolet = true),
            TorchProp(960f, 240f, 240f, 3.0f, isViolet = true),
            TorchProp(960f, 680f, 240f, 4.1f, isViolet = true),
            TorchProp(1350f, 460f, 320f, 0.0f, isViolet = true),
            TorchProp(1420f, 460f, 260f, 0.7f, isViolet = true)
        )
        val props = listOf(
            BiomeProp(BiomePropKind.BANNER, 400f, 120f, 1.3f),
            BiomeProp(BiomePropKind.BANNER, 400f, 800f, 1.3f),
            BiomeProp(BiomePropKind.BANNER, 720f, 120f, 1.3f),
            BiomeProp(BiomePropKind.BANNER, 720f, 800f, 1.3f),
            BiomeProp(BiomePropKind.FOUNTAIN, 560f, 460f, 1.22f),
            BiomeProp(BiomePropKind.FOUNTAIN, 920f, 460f, 1.22f),
            BiomeProp(BiomePropKind.BRAZIER_STATUE, 1340f, 300f, 1.35f),
            BiomeProp(BiomePropKind.BRAZIER_STATUE, 1340f, 620f, 1.35f)
        )
        return baseWorld(
            region = GameRegion.ROYAL_THRONE,
            checkpoint = checkpoint,
            walls = walls,
            lockedGate = null,
            guards = guards,
            torches = torches,
            props = props,
            gatePos = null,
            exitPos = Vec2(1420f, 460f),
            hasKey = true,
            gateOpened = bossDefeated,
            bossDefeated = bossDefeated,
            bossTriggerX = 860f,
            objective = stageObjective(GameRegion.ROYAL_THRONE, true, bossDefeated, bossDefeated, 0, 0, language),
            dialogue = DialogueCue(
                speaker = if (isAr) "الملك داريوس" else "King Darius",
                text = if (isAr) "كل ما هربت منه يا آدم كان ليقودك إلى هذا العرش. اهزمني لتفتح بوابة حرم نواة الظل!" else "Every prison, fortress, and trial forged you for this throne. Defeat me to open the Shadow Core Sanctuary!",
                remainingSeconds = 5.8f
            )
        )
    }

    private fun baseWorld(
        region: GameRegion,
        checkpoint: CheckpointData?,
        walls: List<RectBounds>,
        lockedGate: RectBounds?,
        guards: List<EnemyState>,
        torches: List<TorchProp>,
        props: List<BiomeProp>,
        seals: List<SealProp> = emptyList(),
        keyPos: Vec2? = null,
        gatePos: Vec2? = null,
        exitPos: Vec2? = null,
        evidencePos: Vec2? = null,
        cloakPedestalPos: Vec2? = null,
        hasKey: Boolean = false,
        gateOpened: Boolean = false,
        bossDefeated: Boolean = false,
        bossTriggerX: Float = 860f,
        objective: String,
        dialogue: DialogueCue?
    ): WorldState {
        val spawn = region.defaultSpawn()
        val same = checkpoint?.takeIf { it.region == region }
        val unlocked = (checkpoint?.unlockedStages ?: setOf(GameRegion.PRISON.name)) + region.name
        return WorldState(
            screenMode = GameScreenMode.PLAYING,
            region = region,
            player = PlayerState(
                x = same?.playerX ?: spawn.x,
                y = same?.playerY ?: spawn.y,
                facingAngle = 0f,
                health = checkpoint?.playerHealth?.coerceAtLeast(65f) ?: 100f,
                level = checkpoint?.level ?: 1,
                gold = checkpoint?.gold ?: 120,
                shadowShards = checkpoint?.shadowShards ?: 25,
                potions = checkpoint?.potions ?: 5,
                energyPotions = checkpoint?.energyPotions ?: 2,
                hasKey = hasKey,
                hasCloak = checkpoint?.hasCloak ?: true,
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
            lockedGateBounds = lockedGate,
            torches = torches,
            biomeProps = props,
            seals = seals,
            collectibleCoins = WorldBlueprint.defaultCoinsFor(region, checkpoint?.collectedCoinIds ?: emptySet()),
            puzzlePlates = WorldBlueprint.defaultPlatesFor(region, checkpoint?.claimedRewardIds ?: emptySet()),
            keyPosition = keyPos,
            gatePosition = gatePos,
            exitPosition = exitPos,
            evidencePosition = evidencePos,
            cloakPedestalPosition = cloakPedestalPos,
            gateOpened = gateOpened,
            bossDefeated = bossDefeated,
            bossTriggerX = bossTriggerX,
            objectiveText = objective,
            dialogue = dialogue,
            activeMusicCue = region.defaultMusic,
            activeAmbientCue = region.defaultAmbient,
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

    fun stageObjective(
        region: GameRegion,
        hasKey: Boolean,
        gateOpened: Boolean,
        bossDefeated: Boolean,
        sealsDone: Int,
        sealsTotal: Int,
        language: GameLanguage
    ): String {
        val isAr = language == GameLanguage.AR
        return when (region) {
            GameRegion.CITY_OF_ASH -> when {
                gateOpened -> if (isAr) "اعبر البوابة نحو بوابة الدم" else "Enter the east portal to the Blood Gate"
                hasKey -> if (isAr) "افتح بوابة القرية المنسية" else "Unlock the Forgotten Village gate"
                else -> if (isAr) "تجاوز الدوريات واجمع مفتاح القرية المنسية" else "Slip past patrols and take the village key"
            }
            GameRegion.BLOOD_GATE -> when {
                gateOpened -> if (isAr) "اعبر بوابة الدم نحو الفصل 8: قلعة داريوس" else "Enter the portal to Ch 8: Darius Castle"
                !bossDefeated -> if (isAr) "اهزم القائد الملكي العام على بوابة الدم" else "Defeat The Royal General at the Blood Gate"
                else -> if (isAr) "افتح بوابة الدم وتقدم نحو العرش" else "Unlock the Blood Gate and march to the throne"
            }
            GameRegion.SHROUDED_FOREST -> when {
                gateOpened -> if (isAr) "اعبر البوابة نحو الفصل 3: القلعة المدمرة (كايل)" else "Enter the portal to Ch 3: The Betrayer (Kael)"
                sealsDone < sealsTotal -> if (isAr) "أيقظ أضرحة غابة الظل ($sealsDone / $sealsTotal)" else "Awaken the Shadow Forest shrines ($sealsDone / $sealsTotal)"
                !bossDefeated -> if (isAr) "اهزم حارس الغابة" else "Defeat The Forest Guardian"
                else -> if (isAr) "افتح بوابة الغابة الشرقية" else "Unlock the eastern forest gate"
            }
            GameRegion.DROWNED_MINES -> when {
                gateOpened -> if (isAr) "اعبر النفق نحو معبد الظل القديم" else "Pass through to the Ancient Shadow Temple"
                hasKey -> if (isAr) "افتح بوابة السد بمفتاح الكهوف" else "Unlock the sluice gate"
                else -> if (isAr) "اعثر على مفتاح السد خلف عملاق الحجر" else "Recover the sluice key past the Stone Golem"
            }
            GameRegion.FROST_BRIDGE -> when {
                gateOpened -> if (isAr) "اعبر البوابة نحو الفصل 4: برج السحر المظلم (ليليث)" else "Advance to Ch 4: The Dark Sister (Lilith)"
                !bossDefeated -> if (isAr) "بارز كايل — الوريث الملكي وافتح اندفاع الظل" else "Duel Kael — The Royal Heir (unlock Shadow Dash)"
                else -> if (isAr) "افتح بوابة القلعة المدمرة" else "Unlock the ruined fortress gate"
            }
            GameRegion.OATH_OF_FLAME -> when {
                bossDefeated -> if (isAr) "استيقظ الوريث — الآن تبدأ الحرب الحقيقية!" else "The heir has awakened. The true war begins now."
                else -> if (isAr) "اقترب من نواة الظل وامتصها للتحول إلى سيد الظلال" else "Approach and absorb the Shadow Core at the altar"
            }
            GameRegion.ROAD_OF_BANNERS -> when {
                gateOpened -> if (isAr) "اعبر البوابة نحو الفصل 5: قصر الطيف (سيرافينا)" else "Advance to Ch 5: The Lost Sister (Seraphina)"
                !bossDefeated -> if (isAr) "اهزم ليليث — الساحرة المظلمة وافتح نسخة الظل" else "Defeat Lilith — The Dark Sorceress (unlock Shadow Clone)"
                else -> if (isAr) "افتح بوابة برج السحر" else "Unlock the dark magic tower gate"
            }
            GameRegion.ROYAL_SIEGE -> when {
                gateOpened -> if (isAr) "اعبر البوابة نحو الفصل 6: معبد الظل القديم" else "Advance to Ch 6: Ancient Shadow Temple"
                !bossDefeated -> if (isAr) "اهزم سيرافينا — محاربة الطيف وافتح سرعة الطيف" else "Defeat Seraphina — The Phantom Warrior (unlock Phantom Speed)"
                else -> if (isAr) "افتح بوابة قصر الطيف" else "Unlock the Phantom Palace gate"
            }
            GameRegion.ROYAL_THRONE -> when {
                bossDefeated -> if (isAr) "سقط الملك داريوس! ادخل البوابة إلى الفصل 9: حرم نواة الظل" else "Darius has fallen! Enter the portal to Ch 9: Shadow Core Sanctuary"
                else -> if (isAr) "واجه الملك داريوس — ملك الظلال في قلعته" else "Confront Darius — The Shadow King in his castle"
            }
            else -> ""
        }
    }
}

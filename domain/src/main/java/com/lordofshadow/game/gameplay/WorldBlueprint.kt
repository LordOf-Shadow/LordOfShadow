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

            // Adam's cell partition (bottom-left with arched doorway)
            RectBounds(48f, 530f, 220f, 570f),
            RectBounds(320f, 530f, 360f, 812f),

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
            if (!bossDefeated) {
                add(
                    EnemyState(
                        id = "boss_chain_warden",
                        name = if (isAr) "سجّان السلاسل" else "Warden of Chains",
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
                metalFragmentCollected = metalCollected,
                hasKey = hasKey,
                hasCloak = checkpoint?.hasCloak == true,
                dashUnlocked = checkpoint?.dashUnlocked ?: true
            ),
            guards = guards,
            walls = walls,
            lockedGateBounds = if (gateOpened) null else gateRect,
            torches = torches,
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
            activeAmbientCue = if (bossDefeated) AudioCue.AMBIENT_RAIN_STORM else AudioCue.AMBIENT_PRISON_DRONE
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

        val guards = listOf(
            EnemyState(
                id = "crypt_sentinel_001",
                name = if (isAr) "حارس القبو الصامت" else "Crypt Sentinel",
                x = 450f,
                y = 180f,
                facingAngle = 0f,
                health = 90f,
                maxHealth = 90f,
                waypoints = listOf(
                    Vec2(430f, 155f),
                    Vec2(890f, 155f),
                    Vec2(890f, 635f),
                    Vec2(430f, 635f)
                )
            )
        )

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

        return WorldState(
            screenMode = GameScreenMode.PLAYING,
            region = GameRegion.CRYPT,
            player = PlayerState(
                x = startX,
                y = startY,
                hasKey = true,
                hasCloak = hasCloak,
                dashUnlocked = dashUnlocked
            ),
            guards = guards,
            walls = walls,
            torches = torches,
            seals = seals,
            gateOpened = true,
            bossDefeated = true,
            cloakPedestalPosition = Vec2(660f, 430f),
            objectiveText = cryptObjective(seals.count { it.activated }, seals.size, hasCloak, language),
            dialogue = if (!hasCloak) {
                DialogueCue(
                    speaker = if (isAr) "ملاحظة ميرا" else "Mira's Note",
                    text = if (isAr) {
                        "أسفل السجن يرقد القبو الصامت. أيقظ أختام السيطرة وكبح النفس والتضحية لتستحق العباءة."
                    } else {
                        "Beneath the prison lies the Quiet Crypt. Awaken Control, Restraint, and Sacrifice to claim the Cloak."
                    },
                    remainingSeconds = 5.5f
                )
            } else null,
            activeMusicCue = AudioCue.CRYPT_MUSIC,
            activeAmbientCue = if (seals.count { it.activated } >= 2) AudioCue.AMBIENT_DROWNED_MINES else AudioCue.AMBIENT_DARK_CRYPT
        )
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
            gateOpened -> if (isAr) "اعبر البوابة البنفسجية إلى القبو الصامت" else "Enter the violet portal to the Quiet Crypt"
            hasKey && !bossDefeated -> if (isAr) "اهزم سجّان السلاسل لفتح البوابة الشرقية" else "Defeat the Warden of Chains at the eastern gate"
            hasKey -> if (isAr) "افتح البوابة الشرقية بمفتاح السجّان" else "Unlock the eastern gate with the Warden's Key"
            !metalFragmentCollected -> if (isAr) "اهرب من السجن الأسود — ابحث عن قطعة معدن أو مفتاح السجّان" else "Escape the Black Prison — find a metal fragment or the Warden's Key"
            else -> if (isAr) "اسرق مفتاح السجّان من الرواق الشمالي وتجنّب الدورية" else "Steal the Warden's Key from the north alcove"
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
            hasCloak -> if (isAr) "استيقظت عباءة الظل — جرّب مهارات الظل في المحراب" else "Shadow Cloak awakened — test Shadow powers in the sanctum"
            done < total -> if (isAr) "أيقظ أختام القبو الصامت ($done / $total)" else "Awaken the Crypt Seals ($done / $total)"
            else -> if (isAr) "اقترب من المذبح المركزي لاستلام عباءة الظل" else "Approach the central altar to claim the Shadow Cloak"
        }
    }
}

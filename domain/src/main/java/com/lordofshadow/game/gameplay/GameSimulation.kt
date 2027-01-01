package com.lordofshadow.game.gameplay

import com.lordofshadow.core.animation.AnimationStateMachine
import com.lordofshadow.core.common.GameLanguage
import com.lordofshadow.core.common.Vec2
import com.lordofshadow.game.ai.AlertState
import com.lordofshadow.game.ai.GuardPerception
import com.lordofshadow.game.ai.GuardPerceptionInput
import com.lordofshadow.game.world.CollisionResolver
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object GameSimulation {
    private const val PLAYER_RADIUS = 18f
    private const val GUARD_RADIUS = 19f
    private const val BOSS_RADIUS = 26f
    private const val WALK_SPEED = 192f
    private const val SPRINT_SPEED = 278f
    private const val CROUCH_SPEED = 108f
    private const val DODGE_SPEED = 390f
    private const val DASH_SPEED = 540f
    private const val SHADOW_STRIKE_SPEED = 490f
    private const val GUARD_PATROL_SPEED = 78f
    private const val GUARD_INVESTIGATE_SPEED = 108f
    private const val GUARD_CHASE_SPEED = 148f
    private const val BOSS_CHASE_SPEED = 116f
    private const val BOSS_ARENA_TRIGGER_X = 815f

    fun step(
        current: WorldState,
        moveX: Float,
        moveY: Float,
        dt: Float,
        language: GameLanguage = GameLanguage.AR
    ): SimulationResult {
        if (current.screenMode != GameScreenMode.PLAYING) {
            return SimulationResult(current)
        }

        val isAr = language == GameLanguage.AR
        val events = mutableListOf<AudioCue>()
        val spawnedFloats = mutableListOf<FloatingText>()
        var nextFloatId = current.nextFloatingId
        var checkpoint: CheckpointData? = null
        val obstacles = if (current.lockedGateBounds != null) {
            current.walls + current.lockedGateBounds
        } else {
            current.walls
        }

        // Player timers & energy regen
        var p = current.player

        // Adam Death Sequence: locks controls/combat/footsteps and plays music_Fall_Adam.mp3 ONCE before CAUGHT UI
        if (p.deathCinematicTriggered || p.health <= 0f) {
            val triggerNow = !p.deathCinematicTriggered
            val nextDeathTimer = if (triggerNow) 3.2f else (p.deathSequenceTimer - dt).coerceAtLeast(0f)
            if (triggerNow) {
                events += AudioCue.ADAM_DEATH_MUSIC
            }
            val nextPlayer = p.copy(
                speed = 0f,
                isSprinting = false,
                deathSequenceTimer = nextDeathTimer,
                deathCinematicTriggered = true,
                animState = com.lordofshadow.core.animation.CharacterAnimState.DEATH
            )
            val nextMode = if (!triggerNow && nextDeathTimer <= 0f) GameScreenMode.CAUGHT else current.screenMode
            val nextFloats = current.floatingTexts.mapNotNull { ft ->
                val rem = ft.remainingSeconds - dt
                if (rem > 0f) ft.copy(y = ft.y - dt * 28f, remainingSeconds = rem) else null
            }
            val nextSlashes = current.slashArcs.mapNotNull { s ->
                val na = s.alpha - dt * 4.5f
                if (na > 0f) s.copy(alpha = na) else null
            }
            return SimulationResult(
                state = current.copy(
                    screenMode = nextMode,
                    player = nextPlayer,
                    slashArcs = nextSlashes,
                    floatingTexts = nextFloats,
                    elapsedTime = current.elapsedTime + dt,
                    cameraShake = (current.cameraShake - dt * 2.2f).coerceAtLeast(0f),
                    activeMusicCue = if (triggerNow) AudioCue.ADAM_DEATH_MUSIC else current.activeMusicCue
                ),
                events = events
            )
        }
        val attackTimer = (p.attackTimer - dt).coerceAtLeast(0f)
        val attackCooldown = (p.attackCooldown - dt).coerceAtLeast(0f)
        val comboWindowTimer = (p.comboWindowTimer - dt).coerceAtLeast(0f)
        val comboStep = if (comboWindowTimer <= 0f) 0 else p.comboStep
        val parryTimer = (p.parryTimer - dt).coerceAtLeast(0f)
        val parryCooldown = (p.parryCooldown - dt).coerceAtLeast(0f)
        val parrySuccessFlash = (p.parrySuccessFlash - dt).coerceAtLeast(0f)
        val dodgeTimer = (p.dodgeTimer - dt).coerceAtLeast(0f)
        val dashTimer = (p.dashTimer - dt).coerceAtLeast(0f)
        val dashCooldown = (p.dashCooldown - dt).coerceAtLeast(0f)
        val shadowStrikeTimer = (p.shadowStrikeTimer - dt).coerceAtLeast(0f)
        val shadowStrikeCooldown = (p.shadowStrikeCooldown - dt).coerceAtLeast(0f)
        val shadowCloakActiveTimer = (p.shadowCloakActiveTimer - dt).coerceAtLeast(0f)
        val shadowCloakCooldown = (p.shadowCloakCooldown - dt).coerceAtLeast(0f)
        val shadowSenseTimer = (p.shadowSenseTimer - dt).coerceAtLeast(0f)
        val shadowSenseCooldown = (p.shadowSenseCooldown - dt).coerceAtLeast(0f)
        val potionCooldown = (p.potionCooldown - dt).coerceAtLeast(0f)
        val hitFlashTimer = (p.hitFlashTimer - dt).coerceAtLeast(0f)
        val interactTimer = (p.interactTimer - dt).coerceAtLeast(0f)
        val invulnTimer = (p.invulnTimer - dt).coerceAtLeast(0f)
        val jumpCooldown = (p.jumpCooldown - dt).coerceAtLeast(0f)
        var landingSquash = (p.landingSquash - dt * 4.5f).coerceAtLeast(0f)
        val energy = (p.energy + dt * 19f).coerceAtMost(p.maxEnergy)

        val inputLen = sqrt(moveX * moveX + moveY * moveY).coerceAtMost(1f)
        val sprinting = !p.isCrouching && inputLen > 0.88f && energy > 5f
        val moveSpeed = when {
            shadowStrikeTimer > 0f -> SHADOW_STRIKE_SPEED
            dashTimer > 0f -> DASH_SPEED
            dodgeTimer > 0f -> DODGE_SPEED
            parryTimer > 0f -> 58f
            p.isCrouching -> CROUCH_SPEED
            sprinting -> SPRINT_SPEED
            else -> WALK_SPEED
        }

        val dirX: Float
        val dirY: Float
        val nextFacing: Float
        if (dashTimer > 0f || dodgeTimer > 0f || shadowStrikeTimer > 0f) {
            dirX = cos(p.facingAngle)
            dirY = sin(p.facingAngle)
            nextFacing = p.facingAngle
        } else if (inputLen > 0.05f) {
            dirX = (moveX / inputLen) * inputLen
            dirY = (moveY / inputLen) * inputLen
            nextFacing = atan2(dirY, dirX)
        } else {
            dirX = 0f
            dirY = 0f
            nextFacing = p.facingAngle
        }

        val (resolvedX, resolvedY) = CollisionResolver.resolveCircleSweptAgainstWalls(
            startX = p.x,
            startY = p.y,
            targetX = p.x + dirX * moveSpeed * dt,
            targetY = p.y + dirY * moveSpeed * dt,
            radius = PLAYER_RADIUS,
            worldWidth = current.region.worldWidth,
            worldHeight = current.region.worldHeight,
            obstacles = obstacles
        )
        val onWaterNow = isOnWaterSurface(resolvedX, resolvedY, current.biomeProps)
        val onLavaNow = current.biomeProps.any { prop ->
            prop.kind == BiomePropKind.LAVA_POOL &&
                Vec2(resolvedX, resolvedY).distanceTo(Vec2(prop.x, prop.y)) <= 78f * prop.scale
        }
        val waterSlowFactor = if (onWaterNow && p.yHeight <= 0.1f && dashTimer <= 0f) 0.84f else 1.0f
        val (finalResolvedX, finalResolvedY) = if (waterSlowFactor < 1.0f) {
            CollisionResolver.resolveCircleSweptAgainstWalls(
                startX = p.x,
                startY = p.y,
                targetX = p.x + dirX * moveSpeed * waterSlowFactor * dt,
                targetY = p.y + dirY * moveSpeed * waterSlowFactor * dt,
                radius = PLAYER_RADIUS,
                worldWidth = current.region.worldWidth,
                worldHeight = current.region.worldHeight,
                obstacles = obstacles
            )
        } else {
            resolvedX to resolvedY
        }
        val actualSpeed = sqrt((finalResolvedX - p.x) * (finalResolvedX - p.x) + (finalResolvedY - p.y) * (finalResolvedY - p.y)) /
            dt.coerceAtLeast(0.001f)
        val resolvedX2 = finalResolvedX
        val resolvedY2 = finalResolvedY

        // Smooth elevation along the eastern Prison staircase + jump gravity arc
        val targetHeight = if (current.region == GameRegion.PRISON && resolvedY2 in 350f..520f) {
            when {
                resolvedX2 >= 1110f -> 1.8f
                resolvedX2 >= 990f -> ((resolvedX2 - 990f) / 120f) * 1.8f
                else -> 0f
            }
        } else 0f
        val isAirborne = p.yHeight > targetHeight + 0.01f || p.verticalVelocity > 0f
        val nextVertVel: Float
        val nextYHeight: Float
        if (isAirborne) {
            val integratedVel = p.verticalVelocity - 24f * dt
            val integratedY = p.yHeight + integratedVel * dt
            if (integratedY <= targetHeight) {
                if (p.verticalVelocity < -1.5f) {
                    landingSquash = 1.0f
                    events += if (onWaterNow) AudioCue.SFX_FOOTSTEP_WATER else AudioCue.SFX_FOOTSTEP_STONE
                }
                nextYHeight = targetHeight
                nextVertVel = 0f
            } else {
                nextYHeight = integratedY
                nextVertVel = integratedVel
            }
        } else {
            nextYHeight = p.yHeight + (targetHeight - p.yHeight) * (dt * 10f).coerceAtMost(1f)
            nextVertVel = 0f
        }

        var stepTimer = p.stepTimer - dt
        if (!isAirborne && actualSpeed > 35f && !p.isCrouching && dashTimer <= 0f && dodgeTimer <= 0f && p.health > 0f && !p.deathCinematicTriggered && stepTimer <= 0f) {
            stepTimer = if (sprinting) 0.25f else 0.34f
            events += when {
                onWaterNow -> AudioCue.SFX_FOOTSTEP_WATER
                current.region == GameRegion.CRYPT || current.region == GameRegion.DROWNED_MINES ||
                    current.region == GameRegion.ROYAL_THRONE || current.region == GameRegion.PRISON -> AudioCue.SFX_FOOTSTEP_STONE
                current.region == GameRegion.SHROUDED_FOREST || current.region == GameRegion.ROAD_OF_BANNERS -> AudioCue.SFX_FOOTSTEP_GRASS
                else -> AudioCue.SFX_FOOTSTEP
            }
        }

        val animState = AnimationStateMachine.resolvePlayerState(
            speed = actualSpeed,
            crouching = p.isCrouching,
            attackTimer = attackTimer,
            dashTimer = dashTimer,
            dodgeTimer = dodgeTimer,
            parryTimer = parryTimer,
            comboStep = comboStep,
            isSprinting = sprinting,
            shadowStrikeTimer = shadowStrikeTimer,
            hitFlashTimer = hitFlashTimer,
            interactTimer = interactTimer,
            isDead = p.health <= 0f
        )

        p = p.copy(
            x = resolvedX2,
            y = resolvedY2,
            yHeight = nextYHeight,
            verticalVelocity = nextVertVel,
            jumpCooldown = jumpCooldown,
            landingSquash = landingSquash,
            facingAngle = nextFacing,
            speed = actualSpeed,
            isSprinting = sprinting,
            energy = energy,
            attackTimer = attackTimer,
            attackCooldown = attackCooldown,
            comboStep = comboStep,
            comboWindowTimer = comboWindowTimer,
            parryTimer = parryTimer,
            parryCooldown = parryCooldown,
            parrySuccessFlash = parrySuccessFlash,
            dodgeTimer = dodgeTimer,
            dashTimer = dashTimer,
            dashCooldown = dashCooldown,
            shadowStrikeTimer = shadowStrikeTimer,
            shadowStrikeCooldown = shadowStrikeCooldown,
            shadowCloakActiveTimer = shadowCloakActiveTimer,
            shadowCloakCooldown = shadowCloakCooldown,
            shadowSenseTimer = shadowSenseTimer,
            shadowSenseCooldown = shadowSenseCooldown,
            potionCooldown = potionCooldown,
            hitFlashTimer = hitFlashTimer,
            interactTimer = interactTimer,
            invulnTimer = invulnTimer,
            stepTimer = stepTimer,
            animState = animState
        )

        // Visual FX updates
        val afterimages = buildList {
            for (img in current.afterimages) {
                val na = img.alpha - dt * 2.8f
                if (na > 0f) add(img.copy(alpha = na))
            }
            if (dashTimer > 0f || dodgeTimer > 0f) {
                add(DashAfterimage(p.x, p.y, if (dashTimer > 0f) 0.78f else 0.45f, isShadow = dashTimer > 0f))
            }
        }

        val newRipples = mutableListOf<NoiseRipple>()
        for (r in current.ripples) {
            val na = r.alpha - dt * (if (r.isDanger) 1.5f else 0.9f)
            if (na > 0f) {
                val expand = when {
                    r.isDanger -> 260f
                    r.isShadow -> 230f
                    else -> 170f
                }
                newRipples += r.copy(radius = r.radius + dt * expand, alpha = na)
            }
        }

        val slashes = current.slashArcs.mapNotNull { s ->
            val na = s.alpha - dt * 4.5f
            if (na > 0f) s.copy(alpha = na) else null
        }

        // Boss activation check across all stages featuring a live boss
        val bossPresent = current.guards.any { it.isBoss && it.alive }
        var bossActive = current.bossEncounterActive
        if (bossPresent && !bossActive && p.x >= current.bossTriggerX) {
            bossActive = true
            val activeBossArchetype = current.guards.firstOrNull { it.isBoss && it.alive }?.archetype
            events += bossMusicCueFor(activeBossArchetype)
            if (current.guards.any { it.alive && it.archetype == EnemyArchetype.BOSS_SHADOW_DRAGON }) {
                events += AudioCue.SFX_DRAGON_ROAR
            }
        }

        // Collectible coins & floor puzzle plates (immediate pickup + non-duplicate reward ledger)
        var updatedCoinIds = current.collectedCoinIds
        var updatedClaimedRewards = current.claimedRewardIds
        var coinGoldGained = 0
        val updatedCoins = current.collectibleCoins.map { coin ->
            if (coin.collected || coin.id in updatedCoinIds) {
                coin.copy(collected = true)
            } else if (!isAirborne && Vec2(p.x, p.y).distanceTo(Vec2(coin.x, coin.y)) <= 44f) {
                val rewardKey = "reward_coin_${coin.id}"
                updatedCoinIds = updatedCoinIds + coin.id
                if (rewardKey !in updatedClaimedRewards) {
                    updatedClaimedRewards = updatedClaimedRewards + rewardKey
                    coinGoldGained += coin.value
                    events += AudioCue.SFX_KEY_PICKUP
                    spawnedFloats += FloatingText(nextFloatId++, "+${coin.value}G", coin.x, coin.y - 26f, 0.95f, isParry = true)
                }
                coin.copy(collected = true)
            } else coin
        }
        var plateGoldGained = 0
        var plateShardsGained = 0
        var plateActivatedNow = false
        val updatedPlates = current.puzzlePlates.map { plate ->
            if (!plate.activated && !isAirborne && Vec2(p.x, p.y).distanceTo(Vec2(plate.x, plate.y)) <= 46f) {
                val rewardKey = "reward_${plate.id}"
                plateActivatedNow = true
                newRipples += NoiseRipple(plate.x, plate.y, 28f, 0.95f, isShadow = true)
                events += AudioCue.SFX_LOCK_UNLOCK
                if (rewardKey !in updatedClaimedRewards) {
                    updatedClaimedRewards = updatedClaimedRewards + rewardKey
                    plateGoldGained += 40
                    plateShardsGained += 8
                    spawnedFloats += FloatingText(nextFloatId++, if (isAr) "+40G لغز!" else "+40G PUZZLE!", plate.x, plate.y - 34f, 1.15f, isParry = true)
                }
                plate.copy(activated = true)
            } else plate
        }
        if (coinGoldGained > 0 || plateGoldGained > 0 || plateShardsGained > 0) {
            p = p.copy(
                gold = p.gold + coinGoldGained + plateGoldGained,
                shadowShards = p.shadowShards + plateShardsGained
            )
        }

        // Lava hazard burn damage when grounded
        var hitDamage = if (onLavaNow && !isAirborne && p.invulnTimer <= 0f) 12f * dt else 0f

        // Guards & Boss AI (with ally alert propagation)
        val alertSourcePos = current.guards.firstOrNull { it.alive && !it.isBoss && it.alertState == AlertState.CHASING }?.let { Vec2(p.x, p.y) }
        var distractPos = current.distractStonePosition
        var playerCaught = false
        var anyChasing = false
        var parriedThisFrame = false
        var dialogueUpdate = current.dialogue?.let {
            val rem = it.remainingSeconds - dt
            if (rem > 0f) it.copy(remainingSeconds = rem) else null
        }

        val updatedGuards = current.guards.map { g ->
            if (!g.alive) {
                return@map if (g.deathTimer > 0f) {
                    g.copy(deathTimer = (g.deathTimer - dt).coerceAtLeast(0f))
                } else g
            }
            if (g.stunnedTimer > 0f) {
                return@map g.copy(
                    stunnedTimer = (g.stunnedTimer - dt).coerceAtLeast(0f),
                    alertState = AlertState.STUNNED,
                    telegraphTimer = 0f,
                    bossPhase = BossAttackPhase.RECOVER,
                    suspicion = (g.suspicion - dt * 0.25f).coerceAtLeast(0f)
                )
            }

            if (g.isBoss) {
                if (!bossActive) {
                    return@map g.copy(facingAngle = atan2(p.y - g.y, p.x - g.x))
                }
                anyChasing = true
                val dx = p.x - g.x
                val dy = p.y - g.y
                val dist = sqrt(dx * dx + dy * dy)
                val angleToPlayer = atan2(dy, dx)
                val phaseTwo = g.health <= g.maxHealth * 0.5f
                var gx = g.x
                var gy = g.y
                var gAngle = g.facingAngle
                var bPhase = g.bossPhase
                var bTimer = (g.bossPhaseTimer - dt).coerceAtLeast(0f)
                var stunned = g.stunnedTimer

                if (phaseTwo && !g.bossPhaseTwo) {
                    newRipples += NoiseRipple(g.x, g.y, 28f, 1.0f, isDanger = true)
                    events += AudioCue.SFX_SHADOW_MAGIC
                    dialogueUpdate = DialogueCue(
                        speaker = g.name,
                        text = if (isAr) "تزداد قوتي في الظلام! لن تتجاوز هذه الساحة!" else "My strength surges in the dark! You will not leave this arena!",
                        remainingSeconds = 3.8f
                    )
                }

                when (bPhase) {
                    BossAttackPhase.IDLE -> {
                        val diff = GuardPerception.normalizeAngle(angleToPlayer - gAngle)
                        gAngle += diff * (dt * 6f).coerceAtMost(1f)
                        if (dist > 82f) {
                            val baseSpeed = BOSS_CHASE_SPEED * g.archetype.speedMultiplier
                            val move = (if (phaseTwo) baseSpeed * 1.2f else baseSpeed) * dt
                            val (rx, ry) = CollisionResolver.resolveCircleSweptAgainstWalls(
                                startX = g.x,
                                startY = g.y,
                                targetX = g.x + (dx / dist) * move,
                                targetY = g.y + (dy / dist) * move,
                                radius = BOSS_RADIUS,
                                worldWidth = current.region.worldWidth,
                                worldHeight = current.region.worldHeight,
                                obstacles = obstacles
                            )
                            gx = rx
                            gy = ry
                        } else {
                            bPhase = if (phaseTwo && (current.elapsedTime.toInt() % 2 == 0)) {
                                BossAttackPhase.TELEGRAPH_SLAM
                            } else {
                                BossAttackPhase.TELEGRAPH_CLEAVE
                            }
                            bTimer = if (phaseTwo) 0.56f else 0.72f
                            events += AudioCue.SFX_SWORD_SWING
                        }
                    }
                    BossAttackPhase.TELEGRAPH_CLEAVE -> {
                        val diff = GuardPerception.normalizeAngle(angleToPlayer - gAngle)
                        gAngle += diff * (dt * 3f).coerceAtMost(1f)
                        if (bTimer <= 0f) {
                            bPhase = BossAttackPhase.STRIKE_CLEAVE
                            bTimer = 0.16f
                            if (dist < g.archetype.attackRange + 8f && CollisionResolver.hasLineOfSight(g.x, g.y, p.x, p.y, obstacles)) {
                                if (p.parryTimer > 0f) {
                                    parriedThisFrame = true
                                    stunned = 2.1f
                                    bPhase = BossAttackPhase.RECOVER
                                    events += AudioCue.SFX_PARRY_CLANG
                                    spawnedFloats += FloatingText(
                                        nextFloatId++,
                                        if (isAr) "صدّ مثالي!" else "PARRY!",
                                        p.x,
                                        p.y - 34f,
                                        1.1f,
                                        isParry = true
                                    )
                                } else if (p.invulnTimer <= 0f) {
                                    val phaseMult = when {
                                        g.archetype == EnemyArchetype.BOSS_DARIUS && g.health < g.maxHealth * 0.25f -> 1.40f
                                        phaseTwo -> 1.25f
                                        else -> 1.0f
                                    }
                                    hitDamage += g.archetype.baseDamage * phaseMult
                                    events += AudioCue.SFX_SWORD_HIT
                                }
                            }
                        }
                    }
                    BossAttackPhase.STRIKE_CLEAVE -> {
                        if (bTimer <= 0f) {
                            bPhase = BossAttackPhase.RECOVER
                            val enraged = g.archetype == EnemyArchetype.BOSS_DARIUS && g.health < g.maxHealth * 0.25f
                            bTimer = if (enraged) 0.62f else if (phaseTwo) 0.85f else 1.25f
                        }
                    }
                    BossAttackPhase.TELEGRAPH_SLAM -> {
                        if (bTimer <= 0f) {
                            bPhase = BossAttackPhase.STRIKE_SLAM
                            bTimer = 0.22f
                            newRipples += NoiseRipple(g.x, g.y, 26f, 1.0f, isDanger = true)
                            events += AudioCue.SFX_SHADOW_MAGIC
                            if (dist < 138f && p.invulnTimer <= 0f && CollisionResolver.hasLineOfSight(g.x, g.y, p.x, p.y, obstacles)) {
                                if (p.parryTimer > 0f) {
                                    parriedThisFrame = true
                                    stunned = 1.6f
                                    events += AudioCue.SFX_PARRY_CLANG
                                    spawnedFloats += FloatingText(
                                        nextFloatId++,
                                        if (isAr) "صدّ!" else "PARRY!",
                                        p.x,
                                        p.y - 34f,
                                        1.0f,
                                        isParry = true
                                    )
                                } else {
                                    hitDamage += 30f
                                }
                            }
                        }
                    }
                    BossAttackPhase.STRIKE_SLAM -> {
                        if (bTimer <= 0f) {
                            bPhase = BossAttackPhase.RECOVER
                            bTimer = 1.35f
                        }
                    }
                    BossAttackPhase.RECOVER -> {
                        if (bTimer <= 0f) {
                            bPhase = BossAttackPhase.IDLE
                        }
                    }
                }

                return@map g.copy(
                    x = gx,
                    y = gy,
                    facingAngle = gAngle,
                    alertState = if (stunned > 0f) AlertState.STUNNED else AlertState.CHASING,
                    stunnedTimer = stunned,
                    bossPhase = bPhase,
                    bossPhaseTimer = bTimer,
                    bossPhaseTwo = phaseTwo
                )
            }

            // Distance-tiered throttling: distant calm patrolling guards skip expensive LOS checks
            val distToPlayer = sqrt((p.x - g.x) * (p.x - g.x) + (p.y - g.y) * (p.y - g.y))
            val isDistantCalm = distToPlayer > 780f && g.alertState == AlertState.PATROL && distractPos == null
            val los = if (isDistantCalm) false else CollisionResolver.hasLineOfSight(g.x, g.y, p.x, p.y, obstacles)
            val effectiveNoise = distractPos ?: alertSourcePos?.takeIf {
                g.alertState == AlertState.PATROL && Vec2(g.x, g.y).distanceTo(it) <= 280f
            }
            val perception = GuardPerception.evaluate(
                GuardPerceptionInput(
                    guardX = g.x,
                    guardY = g.y,
                    facingAngle = g.facingAngle,
                    targetX = p.x,
                    targetY = p.y,
                    targetCrouching = p.isCrouching,
                    targetCloaked = p.hasCloak || p.shadowCloakActiveTimer > 0f,
                    hasLineOfSight = los,
                    noiseX = effectiveNoise?.x,
                    noiseY = effectiveNoise?.y
                )
            )
            var suspicion = (g.suspicion + perception.suspicionDelta * dt).coerceIn(0f, 1.3f)
            var alert = g.alertState
            var invTarget = g.investigateTarget
            var invTimer = (g.investigateTimer - dt).coerceAtLeast(0f)

            if (perception.hearsNoise && effectiveNoise != null && alert != AlertState.CHASING) {
                alert = AlertState.INVESTIGATING
                invTarget = effectiveNoise
                invTimer = 4.5f
                suspicion = maxOf(suspicion, 0.55f)
            } else if (suspicion >= 1.0f || (perception.canSeeTarget && perception.distanceToTarget < 110f)) {
                alert = AlertState.CHASING
                invTarget = Vec2(p.x, p.y)
                invTimer = 3.2f
            } else if (suspicion >= 0.35f && alert != AlertState.INVESTIGATING) {
                alert = AlertState.SUSPICIOUS
                invTarget = Vec2(p.x, p.y)
                invTimer = 2.0f
            } else if (invTimer <= 0f && suspicion < 0.25f) {
                alert = AlertState.PATROL
                invTarget = null
            }

            if (alert == AlertState.CHASING) anyChasing = true

            var wpIdx = g.waypointIndex
            val targetPoint: Vec2
            val gSpeed: Float
            when (alert) {
                AlertState.CHASING -> {
                    targetPoint = Vec2(p.x, p.y)
                    gSpeed = GUARD_CHASE_SPEED * g.archetype.speedMultiplier
                }
                AlertState.INVESTIGATING, AlertState.SUSPICIOUS -> {
                    targetPoint = invTarget ?: g.waypoints[wpIdx % g.waypoints.size]
                    gSpeed = GUARD_INVESTIGATE_SPEED * g.archetype.speedMultiplier
                }
                else -> {
                    targetPoint = g.waypoints[wpIdx % g.waypoints.size]
                    gSpeed = GUARD_PATROL_SPEED * g.archetype.speedMultiplier
                }
            }

            val dx = targetPoint.x - g.x
            val dy = targetPoint.y - g.y
            val dist = sqrt(dx * dx + dy * dy)
            var gx = g.x
            var gy = g.y
            var gAngle = g.facingAngle
            val keepDistance = if (g.archetype.isRanged && alert == AlertState.CHASING) 130f else 14f
            if (dist > keepDistance) {
                val ndx = dx / dist
                val ndy = dy / dist
                val desiredAngle = atan2(ndy, ndx)
                val diff = GuardPerception.normalizeAngle(desiredAngle - gAngle)
                gAngle += diff * (dt * 6f).coerceAtMost(1f)
                val move = gSpeed * dt
                val (rgx, rgy) = CollisionResolver.resolveCircleSweptAgainstWalls(
                    startX = g.x,
                    startY = g.y,
                    targetX = g.x + ndx * move,
                    targetY = g.y + ndy * move,
                    radius = GUARD_RADIUS,
                    worldWidth = current.region.worldWidth,
                    worldHeight = current.region.worldHeight,
                    obstacles = obstacles
                )
                // Corner-navigation fallback: if blocked while chasing, slide perpendicular around corner
                val movedDist = sqrt((rgx - g.x) * (rgx - g.x) + (rgy - g.y) * (rgy - g.y))
                if (alert == AlertState.CHASING && move > 0.1f && movedDist < move * 0.25f) {
                    val sign = if ((g.id.hashCode() and 1) == 0) 1f else -1f
                    val (sx, sy) = CollisionResolver.resolveCircleSweptAgainstWalls(
                        startX = g.x,
                        startY = g.y,
                        targetX = g.x - ndy * sign * move,
                        targetY = g.y + ndx * sign * move,
                        radius = GUARD_RADIUS,
                        worldWidth = current.region.worldWidth,
                        worldHeight = current.region.worldHeight,
                        obstacles = obstacles
                    )
                    gx = sx
                    gy = sy
                } else {
                    gx = rgx
                    gy = rgy
                }
            } else if (alert == AlertState.PATROL) {
                wpIdx = (wpIdx + 1) % g.waypoints.size
            } else if (alert == AlertState.INVESTIGATING) {
                gAngle += dt * 1.4f
                if (invTimer <= 0.1f) {
                    alert = AlertState.PATROL
                    invTarget = null
                    distractPos = null
                }
            }

            var attackCd = (g.attackCooldown - dt).coerceAtLeast(0f)
            var telegraph = (g.telegraphTimer - dt).coerceAtLeast(0f)
            var stunned = g.stunnedTimer
            val atkReach = g.archetype.attackRange
            if (alert == AlertState.CHASING && los && perception.distanceToTarget < atkReach && attackCd <= 0f) {
                if (telegraph <= 0f) {
                    telegraph = if (g.archetype.isRanged) 0.62f else 0.42f
                }
            }
            if (telegraph > 0f && telegraph - dt <= 0f && los && perception.distanceToTarget < atkReach + 16f) {
                attackCd = if (g.archetype.isRanged) 1.75f else 1.25f
                if (p.parryTimer > 0f) {
                    parriedThisFrame = true
                    stunned = 1.9f
                    events += AudioCue.SFX_PARRY_CLANG
                    spawnedFloats += FloatingText(
                        nextFloatId++,
                        if (isAr) "صدّ مثالي!" else "PARRY!",
                        p.x,
                        p.y - 34f,
                        1.0f,
                        isParry = true
                    )
                } else if (p.invulnTimer <= 0f) {
                    hitDamage += g.archetype.baseDamage
                    events += AudioCue.SFX_ARMOR_HIT
                }
            }

            g.copy(
                x = gx,
                y = gy,
                facingAngle = gAngle,
                alertState = if (stunned > 0f) AlertState.STUNNED else alert,
                suspicion = suspicion,
                stunnedTimer = stunned,
                attackCooldown = attackCd,
                telegraphTimer = telegraph,
                waypointIndex = wpIdx,
                investigateTarget = invTarget,
                investigateTimer = invTimer
            )
        }

        if (parriedThisFrame) {
            p = p.copy(
                parrySuccessFlash = 0.45f,
                energy = (p.energy + 25f).coerceAtMost(p.maxEnergy)
            )
        }

        if (hitDamage > 0f) {
            val shieldDef = EquipmentCatalog.byId(p.equippedShieldId)?.defenseBonus ?: 0f
            val armorDef = EquipmentCatalog.byId(p.equippedArmorId)?.defenseBonus ?: 0f
            val totalDef = shieldDef + armorDef
            val mitigation = (totalDef / (totalDef + 140f)).coerceIn(0f, 0.48f)
            val finalDamage = (hitDamage * (1f - mitigation)).coerceAtLeast(1f)
            val newHealth = (p.health - finalDamage).coerceAtLeast(0f)
            val triggerDeathNow = newHealth <= 0f && !p.deathCinematicTriggered
            p = p.copy(
                health = newHealth,
                invulnTimer = 0.85f,
                hitFlashTimer = 0.28f,
                deathSequenceTimer = if (triggerDeathNow) 3.2f else p.deathSequenceTimer,
                deathCinematicTriggered = p.deathCinematicTriggered || triggerDeathNow,
                animState = if (newHealth <= 0f) com.lordofshadow.core.animation.CharacterAnimState.DEATH else p.animState
            )
            spawnedFloats += FloatingText(
                nextFloatId++,
                "-${finalDamage.toInt()}",
                p.x,
                p.y - 28f,
                0.85f,
                isCritical = true
            )
            if (triggerDeathNow) {
                events += AudioCue.ADAM_DEATH_MUSIC
            }
        }

        // Sword draw / unsheathe animation state: draws smoothly when in combat or near threat, sheathes after ~5.5s
        val combatEngaged = attackTimer > 0f || parryTimer > 0f || dashTimer > 0f || shadowStrikeTimer > 0f || bossActive || anyChasing
        val wasSheathed = p.swordDrawnTimer <= 0f
        var swordDrawnTimer = if (combatEngaged) 5.5f else (p.swordDrawnTimer - dt).coerceAtLeast(0f)
        var swordDrawFlashTimer = (p.swordDrawFlashTimer - dt).coerceAtLeast(0f)
        if (combatEngaged && wasSheathed && p.swordDrawProgress < 0.25f) {
            swordDrawFlashTimer = 0.45f
            newRipples += NoiseRipple(p.x, p.y, 16f, 0.72f, isShadow = true)
        }
        val targetDraw = if (swordDrawnTimer > 0f) 1f else 0f
        val drawRate = if (targetDraw > p.swordDrawProgress) 5.2f else 2.4f
        val nextDrawProgress = if (targetDraw > p.swordDrawProgress) {
            (p.swordDrawProgress + dt * drawRate).coerceAtMost(1f)
        } else {
            (p.swordDrawProgress - dt * drawRate).coerceAtLeast(0f)
        }
        p = p.copy(
            swordDrawProgress = nextDrawProgress,
            swordDrawnTimer = swordDrawnTimer,
            swordDrawFlashTimer = swordDrawFlashTimer
        )

        if (current.ripples.isEmpty() && updatedGuards.none { it.alertState == AlertState.INVESTIGATING }) {
            distractPos = null
        }

        // Floating text update
        val updatedFloats = buildList {
            for (ft in current.floatingTexts) {
                val rem = ft.remainingSeconds - dt
                if (rem > 0f) add(ft.copy(y = ft.y - dt * 28f, remainingSeconds = rem))
            }
            addAll(spawnedFloats)
        }

        val prompt = resolveInteractPrompt(current.copy(player = p, guards = updatedGuards), language)

        // Transition to the next story chapter only when stepping through an unobstructed open doorway/portal
        val nextRegion = current.region.nextRegion()
        if (nextRegion != null && current.gateOpened && current.exitPosition != null) {
            if (Vec2(p.x, p.y).distanceTo(current.exitPosition) < 62f &&
                CollisionResolver.hasLineOfSight(p.x, p.y, current.exitPosition.x, current.exitPosition.y, obstacles)
            ) {
                val spawn = nextRegion.defaultSpawn()
                val nextCheckpoint = CheckpointData(
                    region = nextRegion,
                    playerX = spawn.x,
                    playerY = spawn.y,
                    playerHealth = p.maxHealth,
                    hasKey = nextRegion in setOf(
                        GameRegion.CRYPT,
                        GameRegion.FROST_BRIDGE,
                        GameRegion.OATH_OF_FLAME,
                        GameRegion.ROAD_OF_BANNERS,
                        GameRegion.ROYAL_SIEGE,
                        GameRegion.ROYAL_THRONE
                    ),
                    gateOpened = false,
                    evidenceRead = current.evidenceRead,
                    bossDefeated = false,
                    hasCloak = p.hasCloak || current.region == GameRegion.CRYPT,
                    dashUnlocked = p.dashUnlocked || current.region == GameRegion.CRYPT || current.region == GameRegion.FROST_BRIDGE,
                    shadowCloneUnlocked = p.shadowCloneUnlocked || current.region == GameRegion.ROAD_OF_BANNERS,
                    phantomSpeedUnlocked = p.phantomSpeedUnlocked || current.region == GameRegion.ROYAL_SIEGE,
                    shadowCoreAbsorbed = p.shadowCoreAbsorbed,
                    level = p.level,
                    gold = p.gold,
                    shadowShards = p.shadowShards,
                    potions = p.potions,
                    energyPotions = p.energyPotions,
                    equippedWeaponId = p.equippedWeaponId,
                    purchasedWeaponIds = p.purchasedWeaponIds,
                    weaponUpgrades = p.weaponUpgrades,
                    equippedShieldId = p.equippedShieldId,
                    equippedArmorId = p.equippedArmorId,
                    purchasedEquipmentIds = p.purchasedEquipmentIds,
                    defeatedBossIds = current.defeatedBossIds,
                    completedMissionIds = current.completedMissionIds,
                    collectedItemIds = current.collectedItemIds,
                    collectedCoinIds = updatedCoinIds,
                    claimedRewardIds = updatedClaimedRewards,
                    currentMissionId = current.currentMissionId,
                    gameCompleted = current.gameCompleted,
                    openingCinematicWatched = current.openingCinematicWatched,
                    hasSavedProgress = true,
                    unlockedStages = current.unlockedStages + current.region.name + nextRegion.name
                )
                return SimulationResult(
                    state = WorldBlueprint.buildRegion(nextRegion, nextCheckpoint, language).copy(
                        checkpointFlashTimer = 2.6f,
                        elapsedTime = current.elapsedTime + dt
                    ),
                    events = events + AudioCue.SFX_SHADOW_MAGIC + nextRegion.defaultMusic + nextRegion.defaultAmbient,
                    checkpointToSave = nextCheckpoint
                )
            }
        }

        // Determine dynamic music & ambient cue per biome
        val liveActiveBoss = updatedGuards.firstOrNull { it.isBoss && it.alive }
        val desiredMusic = when {
            p.deathCinematicTriggered || p.health <= 0f -> AudioCue.ADAM_DEATH_MUSIC
            bossActive && liveActiveBoss != null -> bossMusicCueFor(liveActiveBoss.archetype)
            anyChasing -> AudioCue.COMBAT_MUSIC
            p.isCrouching -> AudioCue.STEALTH_MUSIC
            current.region == GameRegion.PRISON && (p.hasKey || current.gateOpened) -> AudioCue.ESCAPE_MUSIC
            else -> current.region.defaultMusic
        }
        val nearFountain = current.biomeProps.any {
            it.kind == BiomePropKind.FOUNTAIN && Vec2(p.x, p.y).distanceTo(Vec2(it.x, it.y)) < 260f
        }
        val desiredAmbient = when {
            nearFountain -> AudioCue.AMBIENT_FOUNTAIN_WATER
            current.region == GameRegion.PRISON -> if (p.x > 760f || current.gateOpened) AudioCue.AMBIENT_RAIN_STORM else AudioCue.AMBIENT_PRISON_DRONE
            current.region == GameRegion.CRYPT -> if (current.seals.count { it.activated } >= 2) AudioCue.AMBIENT_DROWNED_MINES else AudioCue.AMBIENT_DARK_CRYPT
            else -> current.region.defaultAmbient
        }

        if (desiredMusic != current.activeMusicCue && desiredMusic != AudioCue.ADAM_DEATH_MUSIC) events += desiredMusic
        if (desiredAmbient != current.activeAmbientCue) events += desiredAmbient

        val screenMode = if (playerCaught && !p.deathCinematicTriggered) GameScreenMode.CAUGHT else current.screenMode
        val cameraShake = (current.cameraShake - dt * 2.5f).coerceAtLeast(0f)
            .let {
                when {
                    parriedThisFrame -> maxOf(it, 0.55f)
                    hitDamage > 0f -> 0.85f
                    else -> it
                }
            }

        val autoOpenGateNow = !current.gateOpened &&
            current.gatePosition != null &&
            p.hasKey &&
            Vec2(p.x, p.y).distanceTo(current.gatePosition) < 82f &&
            when (current.region) {
                GameRegion.BLOOD_GATE -> updatedGuards.none { it.alive && it.id == "boss_royal_general" }
                else -> updatedGuards.none { it.alive && it.isBoss }
            }
        val effectiveGateOpened = current.gateOpened || autoOpenGateNow
        val effectiveLockedBounds = if (effectiveGateOpened) null else current.lockedGateBounds
        if (autoOpenGateNow) {
            events += AudioCue.SFX_LOCK_UNLOCK
            events += AudioCue.SFX_DOOR_IRON_OPEN
        }

        val targetGateProgress = if (effectiveGateOpened) 1f else 0f
        val nextGateProgress = current.gateOpenProgress + (targetGateProgress - current.gateOpenProgress) * (dt * 1.85f).coerceAtMost(1f)
        val clampedGateProgress = if (kotlin.math.abs(targetGateProgress - nextGateProgress) < 0.005f) targetGateProgress else nextGateProgress.coerceIn(0f, 1f)

        val next = current.copy(
            screenMode = screenMode,
            player = p,
            guards = updatedGuards,
            gateOpened = effectiveGateOpened,
            lockedGateBounds = effectiveLockedBounds,
            gateOpenProgress = clampedGateProgress,
            bossEncounterActive = bossActive,
            distractStonePosition = distractPos,
            afterimages = afterimages,
            ripples = newRipples,
            slashArcs = slashes,
            floatingTexts = updatedFloats,
            nextFloatingId = nextFloatId,
            dialogue = dialogueUpdate,
            seals = current.seals,
            collectibleCoins = updatedCoins,
            puzzlePlates = updatedPlates,
            collectedCoinIds = updatedCoinIds,
            claimedRewardIds = updatedClaimedRewards,
            interactPrompt = prompt,
            elapsedTime = current.elapsedTime + dt,
            cameraShake = cameraShake,
            checkpointFlashTimer = if (plateActivatedNow) 2.0f else (current.checkpointFlashTimer - dt).coerceAtLeast(0f),
            cloakRevealTimer = (current.cloakRevealTimer - dt).coerceAtLeast(0f),
            distractCooldown = (current.distractCooldown - dt).coerceAtLeast(0f),
            activeMusicCue = desiredMusic,
            activeAmbientCue = desiredAmbient
        )

        if (coinGoldGained > 0 || plateActivatedNow) {
            checkpoint = snapshot(next)
        }
        return SimulationResult(next, events, checkpoint)
    }

    fun toggleStealth(current: WorldState): SimulationResult {
        if (current.screenMode != GameScreenMode.PLAYING || current.player.health <= 0f || current.player.deathCinematicTriggered) return SimulationResult(current)
        val nextCrouch = !current.player.isCrouching
        return SimulationResult(
            state = current.copy(player = current.player.copy(isCrouching = nextCrouch)),
            events = listOf(AudioCue.SFX_UI_SELECT)
        )
    }

    fun triggerJump(current: WorldState): SimulationResult {
        if (current.screenMode != GameScreenMode.PLAYING || current.player.health <= 0f || current.player.deathCinematicTriggered) return SimulationResult(current)
        val p = current.player
        val groundHeight = if (current.region == GameRegion.PRISON && p.y in 350f..520f) {
            when {
                p.x >= 1110f -> 1.8f
                p.x >= 990f -> ((p.x - 990f) / 120f) * 1.8f
                else -> 0f
            }
        } else 0f
        if (p.jumpCooldown > 0f || p.yHeight > groundHeight + 0.12f) return SimulationResult(current)
        return SimulationResult(
            state = current.copy(
                player = p.copy(
                    verticalVelocity = 9.2f,
                    jumpCooldown = 0.58f,
                    landingSquash = 0f,
                    isCrouching = false
                )
            ),
            events = listOf(AudioCue.SFX_FOOTSTEP)
        )
    }

    private fun bossMusicCueFor(archetype: EnemyArchetype?): AudioCue = when (archetype) {
        EnemyArchetype.BOSS_KAEL -> AudioCue.KAEL_MUSIC
        EnemyArchetype.BOSS_LILITH -> AudioCue.ROYAL_ARMY_MUSIC
        EnemyArchetype.BOSS_SERAPHINA -> AudioCue.SERAPHINA_MUSIC
        EnemyArchetype.ROYAL_CAPTAIN, EnemyArchetype.BOSS_SHADOW_DRAGON -> AudioCue.ROYAL_GENERAL_MUSIC
        EnemyArchetype.BOSS_DARIUS -> AudioCue.DARIUS_MUSIC
        else -> AudioCue.ROYAL_ARMY_MUSIC
    }

    private fun deathDurationFor(g: EnemyState): Float = when {
        !g.isBoss -> 0.65f
        g.archetype == EnemyArchetype.BOSS_DARIUS || g.archetype == EnemyArchetype.BOSS_SHADOW_DRAGON -> 3.6f
        else -> 3.2f
    }

    /** Returns true only when the character stands over a shallow water pool or fountain basin. */
    fun isOnWaterSurface(x: Float, y: Float, props: List<BiomeProp>): Boolean {
        for (prop in props) {
            when (prop.kind) {
                BiomePropKind.WATER_POOL -> {
                    val r = 95f * prop.scale
                    val dx = x - prop.x
                    val dy = y - prop.y
                    if (dx * dx + dy * dy <= r * r) return true
                }
                BiomePropKind.FOUNTAIN -> {
                    val r = 88f * prop.scale
                    val dx = x - prop.x
                    val dy = y - prop.y
                    if (dx * dx + dy * dy <= r * r) return true
                }
                else -> Unit
            }
        }
        return false
    }

    fun triggerParry(current: WorldState): SimulationResult {
        if (current.screenMode != GameScreenMode.PLAYING || current.player.health <= 0f || current.player.deathCinematicTriggered) return SimulationResult(current)
        val p = current.player
        if (p.parryCooldown > 0f || p.energy < 14f) return SimulationResult(current)
        val drawFlash = if (p.swordDrawProgress < 0.2f) 0.45f else p.swordDrawFlashTimer
        return SimulationResult(
            state = current.copy(
                player = p.copy(
                    parryTimer = 0.42f,
                    parryCooldown = 0.65f,
                    energy = p.energy - 14f,
                    swordDrawnTimer = 5.5f,
                    swordDrawFlashTimer = drawFlash
                ),
                slashArcs = current.slashArcs + SlashArc(p.x, p.y, p.facingAngle, 0.9f, isParry = true),
                ripples = if (p.swordDrawProgress < 0.2f) current.ripples + NoiseRipple(p.x, p.y, 16f, 0.72f, isShadow = true) else current.ripples
            ),
            events = listOf(AudioCue.SFX_UI_SELECT)
        )
    }

    fun triggerDistract(current: WorldState, language: GameLanguage = GameLanguage.AR): SimulationResult {
        if (current.screenMode != GameScreenMode.PLAYING || current.player.health <= 0f || current.player.deathCinematicTriggered) return SimulationResult(current)
        if (current.distractCooldown > 0f || current.distractCharges <= 0) return SimulationResult(current)
        val isAr = language == GameLanguage.AR
        val p = current.player
        val throwDist = 225f
        val obstacles = if (current.lockedGateBounds != null) current.walls + current.lockedGateBounds else current.walls
        val (tx, ty) = CollisionResolver.resolveCircleAgainstWalls(
            x = p.x + cos(p.facingAngle) * throwDist,
            y = p.y + sin(p.facingAngle) * throwDist,
            radius = 10f,
            worldWidth = current.region.worldWidth,
            worldHeight = current.region.worldHeight,
            obstacles = obstacles
        )
        return SimulationResult(
            state = current.copy(
                distractStonePosition = Vec2(tx, ty),
                distractCooldown = 2.8f,
                distractCharges = current.distractCharges - 1,
                ripples = current.ripples + NoiseRipple(tx, ty, 20f, 0.95f),
                dialogue = DialogueCue(
                    speaker = if (isAr) "آدم" else "Adam",
                    text = if (isAr) "صوت الحجر سيجذب أنظار الحارس بعيداً." else "A clatter of stone should draw their eyes away.",
                    remainingSeconds = 2.8f
                )
            ),
            events = listOf(AudioCue.SFX_FOOTSTEP_STONE)
        )
    }

    fun triggerStrike(current: WorldState, language: GameLanguage = GameLanguage.AR): SimulationResult {
        if (current.screenMode != GameScreenMode.PLAYING || current.player.health <= 0f || current.player.deathCinematicTriggered) return SimulationResult(current)
        val isAr = language == GameLanguage.AR
        val p = current.player
        if (p.attackCooldown > 0f) return SimulationResult(current)
        val obstacles = if (current.lockedGateBounds != null) current.walls + current.lockedGateBounds else current.walls

        val weapon = WeaponCatalog.byId(p.equippedWeaponId)
        val wStats = WeaponCatalog.statsFor(weapon, p.weaponUpgrades[weapon.id] ?: 0)
        val nextCombo = if (p.comboWindowTimer > 0f) (p.comboStep + 1) % 3 else 0
        val comboMult = when (nextCombo) {
            2 -> if (weapon.id == "obsidian_bastard") 1.72f else 1.50f
            1 -> 1.18f
            else -> 1.00f
        }
        val baseReach = when (weapon.visualStyle) {
            WeaponVisualStyle.GREATSWORD, WeaponVisualStyle.WARHAMMER -> if (nextCombo == 2) 104f else 90f
            WeaponVisualStyle.TWIN_DAGGER -> if (nextCombo == 2) 82f else 72f
            else -> if (nextCombo == 2) 92f else 80f
        }
        val knockbackDist = when (weapon.visualStyle) {
            WeaponVisualStyle.GREATSWORD, WeaponVisualStyle.WARHAMMER -> 24f
            WeaponVisualStyle.TWIN_DAGGER -> 9f
            else -> 15f
        }
        val reach = if (weapon.id == "ancient_temple_halberd") baseReach * 1.20f else baseReach

        var hitAny = false
        var hitArmored = false
        var hitDragon = false
        var bossJustDefeated = false
        val newlyDefeatedBosses = mutableSetOf<String>()
        var nextFloatId = current.nextFloatingId
        val newFloats = mutableListOf<FloatingText>()

        val newGuards = current.guards.map { g ->
            if (!g.alive) return@map g
            val dx = g.x - p.x
            val dy = g.y - p.y
            val dist = sqrt(dx * dx + dy * dy)
            val isBehind = g.alertState != AlertState.CHASING && p.isCrouching && !g.isBoss
            val isPunish = g.stunnedTimer > 0f || g.bossPhase == BossAttackPhase.RECOVER
            if (dist <= reach && CollisionResolver.hasLineOfSight(p.x, p.y, g.x, g.y, obstacles)) {
                hitAny = true
                if (g.archetype.isHeavy) hitArmored = true
                if (g.archetype == EnemyArchetype.BOSS_SHADOW_DRAGON) hitDragon = true
                // Deterministic crit check scaled by weapon critChance
                val roll = ((nextFloatId * 37 + nextCombo * 17) % 100) / 100f
                val isCrit = isBehind || roll < wStats.critChance
                val mult = when {
                    isBehind -> wStats.critMultiplier * (if (weapon.id == "royal_assassin_fangs") 1.30f else 1.25f)
                    isPunish -> 1.55f * (if (weapon.id == "blacksteel_longsword") 1.15f else 1.0f)
                    isCrit -> wStats.critMultiplier
                    else -> 1.0f
                }
                val damage = wStats.damage * comboMult * mult
                val nh = (g.health - damage).coerceAtLeast(0f)
                val dead = nh <= 0f
                if (dead && g.isBoss) {
                    bossJustDefeated = true
                    newlyDefeatedBosses += g.id
                } else if (dead) {
                    val killGold = when (g.archetype) {
                        EnemyArchetype.ELITE_GUARD, EnemyArchetype.FROST_KNIGHT, EnemyArchetype.STONE_GOLEM -> 32
                        EnemyArchetype.LICH_SORCERER, EnemyArchetype.THREE_HEADED_HOUND -> 26
                        else -> 18
                    }
                    newFloats += FloatingText(
                        id = nextFloatId++,
                        text = "+${killGold}G",
                        x = g.x,
                        y = g.y - 52f,
                        remainingSeconds = 1.0f,
                        isParry = true
                    )
                }
                newFloats += FloatingText(
                    id = nextFloatId++,
                    text = if (isBehind || isPunish || isCrit) "${damage.toInt()}!" else "${damage.toInt()}",
                    x = g.x,
                    y = g.y - 32f,
                    remainingSeconds = 0.85f,
                    isCritical = isBehind || isPunish || isCrit || nextCombo == 2
                )
                val dDur = if (dead) deathDurationFor(g) else 0f
                val kLen = dist.coerceAtLeast(1f)
                val (kbX, kbY) = if (!g.isBoss && !dead) {
                    CollisionResolver.resolveCircleSweptAgainstWalls(
                        startX = g.x,
                        startY = g.y,
                        targetX = g.x + (dx / kLen) * knockbackDist,
                        targetY = g.y + (dy / kLen) * knockbackDist,
                        radius = GUARD_RADIUS,
                        worldWidth = current.region.worldWidth,
                        worldHeight = current.region.worldHeight,
                        obstacles = obstacles
                    )
                } else g.x to g.y
                g.copy(
                    x = kbX,
                    y = kbY,
                    health = nh,
                    alive = !dead,
                    deathTimer = if (dead) dDur else g.deathTimer,
                    deathDuration = if (dead) dDur else g.deathDuration,
                    stunnedTimer = if (!g.isBoss) 1.35f else g.stunnedTimer,
                    alertState = if (!g.isBoss) AlertState.STUNNED else g.alertState
                )
            } else {
                g
            }
        }
        val regularKillsGold = current.guards.zip(newGuards).sumOf { (before, after) ->
            if (before.alive && !after.alive && !before.isBoss) {
                when (before.archetype) {
                    EnemyArchetype.ELITE_GUARD, EnemyArchetype.FROST_KNIGHT, EnemyArchetype.STONE_GOLEM -> 32
                    EnemyArchetype.LICH_SORCERER, EnemyArchetype.THREE_HEADED_HOUND -> 26
                    else -> 18
                }
            } else 0
        }

        val events = mutableListOf(AudioCue.SFX_SWORD_SWING)
        val isHeavyWeapon = weapon.visualStyle == WeaponVisualStyle.GREATSWORD || weapon.visualStyle == WeaponVisualStyle.WARHAMMER
        if (hitAny) {
            // Verified Saif's_voice.mp3 metallic clash plays ONLY on confirmed target contact!
            events += AudioCue.SFX_SWORD_CLASH_IMPACT
            events += when {
                weapon.id == "lord_of_shadow_sovereign" -> AudioCue.SFX_SHADOW_EXPLOSION
                nextCombo == 2 || isHeavyWeapon -> AudioCue.SFX_HEAVY_SWORD_HIT
                hitArmored -> AudioCue.SFX_ARMOR_HIT
                else -> AudioCue.SFX_SWORD_HIT
            }
            if (hitDragon) events += AudioCue.SFX_DRAGON_ROAR
        }
        if (bossJustDefeated) {
            events += AudioCue.SFX_SHADOW_MAGIC
            events += if ("boss_darius" in newlyDefeatedBosses) AudioCue.ENDING_MUSIC else AudioCue.RESTORE_EXPLORATION_MUSIC
        }

        val mainGateBossStillAlive = when (current.region) {
            GameRegion.BLOOD_GATE -> newGuards.any { it.alive && it.id == "boss_royal_general" }
            else -> newGuards.any { it.alive && it.isBoss }
        }
        val nextBossDefeated = current.bossDefeated || (bossJustDefeated && !mainGateBossStillAlive)
        val defeatedBoss = newGuards.firstOrNull { it.id in newlyDefeatedBosses }
        val defeatedBossId = defeatedBoss?.id
        val defeatedBossName = defeatedBoss?.name
        val unlockedDashNow = p.dashUnlocked || ("boss_kael" in newlyDefeatedBosses)
        val unlockedCloneNow = p.shadowCloneUnlocked || ("boss_lilith" in newlyDefeatedBosses)
        val unlockedPhantomNow = p.phantomSpeedUnlocked || ("boss_seraphina" in newlyDefeatedBosses)
        val thronePortalOpen = current.gateOpened || ("boss_darius" in newlyDefeatedBosses && current.region == GameRegion.ROYAL_THRONE)
        val updatedDefeatedBossIds = current.defeatedBossIds + newlyDefeatedBosses
        val updatedItems = if ("boss_shadow_dragon" in newlyDefeatedBosses) {
            current.collectedItemIds + "dragon_scale"
        } else current.collectedItemIds
        val updatedMissions = buildSet {
            addAll(current.completedMissionIds)
            if ("boss_chain_warden" in newlyDefeatedBosses) add("ch1_m4_commander")
            if ("boss_forest_guardian" in newlyDefeatedBosses) add("ch2_m3_guardian")
            if ("boss_kael" in newlyDefeatedBosses) add("ch3_m3_kael")
            if ("boss_lilith" in newlyDefeatedBosses) add("ch4_m3_lilith")
            if ("boss_seraphina" in newlyDefeatedBosses) add("ch5_m3_seraphina")
            if ("boss_ancient_shadow_guardian" in newlyDefeatedBosses) add("ch6_m2_guardian")
            if ("boss_shadow_dragon" in newlyDefeatedBosses) add("ch7_m2_dragon")
            if ("boss_royal_general" in newlyDefeatedBosses) add("ch7_m3_general")
            if ("boss_darius" in newlyDefeatedBosses) add("ch8_m3_darius")
        }

        val xpGain = if (bossJustDefeated) 140 else if (hitAny) 12 else 0
        val newXp = p.xp + xpGain
        val levelUpThreshold = p.level * 150
        val leveledUp = newXp >= levelUpThreshold
        val nextLevel = if (leveledUp) p.level + 1 else p.level
        val remainderXp = if (leveledUp) newXp - levelUpThreshold else newXp
        val energyBonus = if (hitAny && weapon.id == "umbral_reaver") 3f else 0f
        val lifesteal = if (hitAny && weapon.id == "darius_eclipse_crownblade") 6f else 0f

        val nextDialogue = when {
            "boss_shadow_dragon" in newlyDefeatedBosses -> DialogueCue(
                speaker = if (isAr) "تنين الظلال" else "The Shadow Dragon",
                text = if (isAr) "سقط حارس السماء النادر! حصلت على حرشفة تنين الظلال و300 قطعة ذهبية!" else "The rare Shadow Dragon falls! Claimed Shadow Dragon Scale & 300 Gold!",
                remainingSeconds = 6.0f
            )
            bossJustDefeated && current.region == GameRegion.ROYAL_THRONE -> DialogueCue(
                speaker = if (isAr) "الملك داريوس" else "King Darius",
                text = if (isAr) "سقط عرشي... لكن نواة الظل ما زالت تنتظرك خلف البوابة الشرقية يا آدم." else "My throne falls... the Shadow Core Sanctuary awaits beyond the eastern portal, Adam.",
                remainingSeconds = 6.2f
            )
            "boss_kael" in newlyDefeatedBosses -> DialogueCue(
                speaker = if (isAr) "كايل" else "Kael",
                text = if (isAr) "قوتك تفوق التوقع... انتزعت قدرة اندفاع الظل! البوابة الشرقية مفتوحة." else "Your strength surpasses winter... Shadow Dash is yours! The east gate yields.",
                remainingSeconds = 5.6f
            )
            "boss_lilith" in newlyDefeatedBosses -> DialogueCue(
                speaker = if (isAr) "ليليث" else "Lilith",
                text = if (isAr) "حطمت أوهامي يا أخي... خذ قدرة نسخة الظل وواصل طريقك نحو سيرافينا." else "You shattered my illusions, brother... claim Shadow Clone and face Seraphina.",
                remainingSeconds = 5.6f
            )
            "boss_seraphina" in newlyDefeatedBosses -> DialogueCue(
                speaker = if (isAr) "سيرافينا" else "Seraphina",
                text = if (isAr) "نصل الطيف يعترف بك الآن... فتحت سرعة الطيف! الطريق إلى معبد الظل أمامك." else "The phantom blade acknowledges you... Phantom Speed unlocked! Onward to the Ancient Temple.",
                remainingSeconds = 5.6f
            )
            bossJustDefeated && current.region == GameRegion.PRISON -> DialogueCue(
                speaker = if (isAr) "قائد السجن" else "The Prison Commander",
                text = if (isAr) {
                    "لم يأمر الملك بموتك يا أمير... أمرنا فقط ألّا نسمح لما بداخلك بالخروج."
                } else {
                    "The King never ordered your death, Prince... only to keep what sleeps inside contained."
                },
                remainingSeconds = 5.5f
            )
            bossJustDefeated -> DialogueCue(
                speaker = defeatedBossName ?: (if (isAr) "الزعيم" else "Boss"),
                text = if (isAr) "انكسر الحصن أمامك... البوابة الشرقية أصبحت مفتوحة!" else "Our defense shatters before you... the eastern gate yields!",
                remainingSeconds = 4.6f
            )
            hitAny && newGuards.any { !it.alive && it.id == "prison_guard_001" } -> DialogueCue(
                speaker = if (isAr) "الحارس" else "Guard",
                text = if (isAr) "البوابة الشرقية محروسة... قائد السجن ينتظرك." else "The eastern gate is guarded... The Prison Commander awaits.",
                remainingSeconds = 3.8f
            )
            else -> current.dialogue
        }

        val speedCooldownFactor = (1f / wStats.attackSpeed.coerceAtLeast(0.5f))
        val baseCd = if (nextCombo == 2) 0.50f else 0.34f
        val drawFlash = if (p.swordDrawProgress < 0.2f) 0.45f else p.swordDrawFlashTimer
        val extraRipples = buildList {
            if (p.swordDrawProgress < 0.2f) add(NoiseRipple(p.x, p.y, 16f, 0.72f, isShadow = true))
            if (hitAny && weapon.id == "lord_of_shadow_sovereign") add(NoiseRipple(p.x, p.y, 48f, 1.0f, isShadow = true))
        }
        // Non-duplicate boss reward ledger
        var bossGoldAward = 0
        var bossShardAward = 0
        val newBossRewardKeys = mutableSetOf<String>()
        for (bid in newlyDefeatedBosses) {
            val rk = "reward_boss_$bid"
            if (rk !in current.claimedRewardIds) {
                newBossRewardKeys += rk
                bossGoldAward += if (bid == "boss_shadow_dragon") 300 else 150
                bossShardAward += if (bid == "boss_shadow_dragon") 60 else 20
            }
        }
        val next = current.copy(
            player = p.copy(
                attackTimer = 0.24f,
                attackCooldown = (baseCd * speedCooldownFactor).coerceIn(0.18f, 0.68f),
                comboStep = nextCombo,
                comboWindowTimer = 0.95f,
                swordDrawnTimer = 5.5f,
                swordDrawFlashTimer = drawFlash,
                dashUnlocked = unlockedDashNow,
                shadowCloneUnlocked = unlockedCloneNow,
                phantomSpeedUnlocked = unlockedPhantomNow,
                energy = (p.energy + energyBonus).coerceAtMost(p.maxEnergy),
                health = (p.health + lifesteal).coerceAtMost(p.maxHealth),
                gold = p.gold + regularKillsGold + bossGoldAward,
                shadowShards = p.shadowShards + (if (regularKillsGold > 0) 2 else 0) + bossShardAward,
                xp = remainderXp,
                level = nextLevel,
                animState = if (nextCombo == 2) {
                    com.lordofshadow.core.animation.CharacterAnimState.ATTACK_HEAVY
                } else {
                    com.lordofshadow.core.animation.CharacterAnimState.ATTACK
                }
            ),
            guards = newGuards,
            gateOpened = thronePortalOpen,
            bossDefeated = nextBossDefeated,
            bossEncounterActive = if (bossJustDefeated && !newGuards.any { it.alive && it.isBoss }) false else current.bossEncounterActive,
            slashArcs = current.slashArcs + SlashArc(p.x, p.y, p.facingAngle, 1f, isHeavy = nextCombo == 2 || isHeavyWeapon),
            ripples = current.ripples + extraRipples,
            floatingTexts = current.floatingTexts + newFloats,
            nextFloatingId = nextFloatId,
            cameraShake = if (hitAny) (if (nextCombo == 2 || isHeavyWeapon) 0.68f else 0.42f) else current.cameraShake,
            checkpointFlashTimer = if (bossJustDefeated) 2.4f else current.checkpointFlashTimer,
            defeatedBossIds = updatedDefeatedBossIds,
            completedMissionIds = updatedMissions,
            collectedItemIds = updatedItems,
            claimedRewardIds = current.claimedRewardIds + newBossRewardKeys,
            objectiveText = WorldBlueprint.regionObjective(
                region = current.region,
                hasKey = p.hasKey,
                gateOpened = thronePortalOpen,
                bossDefeated = nextBossDefeated,
                sealsDone = current.seals.count { it.activated },
                sealsTotal = current.seals.size,
                hasCloak = p.hasCloak,
                metalFragmentCollected = p.metalFragmentCollected,
                language = language
            ),
            dialogue = nextDialogue
        )
        val checkpointToSave = if (bossJustDefeated || leveledUp) snapshot(next) else null
        return SimulationResult(next, events, checkpointToSave)
    }

    fun triggerDash(current: WorldState, language: GameLanguage = GameLanguage.AR): SimulationResult {
        if (current.screenMode != GameScreenMode.PLAYING || current.player.health <= 0f || current.player.deathCinematicTriggered) return SimulationResult(current)
        val p = current.player
        if (p.dashCooldown > 0f) return SimulationResult(current)

        val drawFlash = if (p.swordDrawProgress < 0.2f) 0.45f else p.swordDrawFlashTimer
        return if (p.dashUnlocked && p.energy >= 26f) {
            // Upgraded Shadow Dash (boosted further by Seraphina's Phantom Speed!)
            val phantomBoost = p.phantomSpeedUnlocked
            SimulationResult(
                state = current.copy(
                    player = p.copy(
                        energy = p.energy - (if (phantomBoost) 20f else 26f),
                        dashTimer = if (phantomBoost) 0.34f else 0.26f,
                        dashCooldown = if (phantomBoost) 0.75f else 1.05f,
                        invulnTimer = if (phantomBoost) 0.50f else 0.36f,
                        shadowCloakActiveTimer = if (phantomBoost) maxOf(p.shadowCloakActiveTimer, 0.55f) else p.shadowCloakActiveTimer,
                        swordDrawnTimer = 5.5f,
                        swordDrawFlashTimer = drawFlash
                    ),
                    afterimages = if (phantomBoost) {
                        current.afterimages + DashAfterimage(p.x, p.y, 0.85f, isShadow = true)
                    } else current.afterimages,
                    ripples = current.ripples + NoiseRipple(p.x, p.y, if (phantomBoost) 26f else 18f, 0.9f, isShadow = true),
                    cameraShake = 0.25f
                ),
                events = listOf(AudioCue.SFX_SHADOW_MAGIC)
            )
        } else if (p.energy >= 18f) {
            // Tactical Dodge Roll (available from Chapter 1 start!)
            SimulationResult(
                state = current.copy(
                    player = p.copy(
                        energy = p.energy - 18f,
                        dodgeTimer = 0.24f,
                        dashCooldown = 0.72f,
                        invulnTimer = 0.32f,
                        swordDrawnTimer = 5.5f,
                        swordDrawFlashTimer = drawFlash
                    )
                ),
                events = listOf(AudioCue.SFX_FOOTSTEP)
            )
        } else {
            SimulationResult(current)
        }
    }

    fun triggerInteract(current: WorldState, language: GameLanguage = GameLanguage.AR): SimulationResult {
        if (current.screenMode != GameScreenMode.PLAYING || current.player.health <= 0f || current.player.deathCinematicTriggered) return SimulationResult(current)
        val isAr = language == GameLanguage.AR
        val p = current.player
        val playerPos = Vec2(p.x, p.y)

        // 0. Metal fragment pickup (Mission step 1, non-duplicate reward)
        val frag = current.metalFragmentPosition
        if (frag != null && !p.metalFragmentCollected && playerPos.distanceTo(frag) < 82f) {
            val rk = "reward_metal_fragment"
            val firstClaim = rk !in current.claimedRewardIds
            val np = p.copy(
                metalFragmentCollected = true,
                gold = p.gold + if (firstClaim) 35 else 0,
                xp = p.xp + if (firstClaim) 40 else 0,
                interactTimer = 0.35f
            )
            val next = current.copy(
                player = np,
                metalFragmentPosition = null,
                claimedRewardIds = current.claimedRewardIds + rk,
                checkpointFlashTimer = 2.0f,
                objectiveText = WorldBlueprint.prisonObjective(np.hasKey, current.gateOpened, current.bossDefeated, language, true),
                dialogue = DialogueCue(
                    speaker = if (isAr) "آدم" else "Adam",
                    text = if (isAr) "قطعة معدن حادة… تصلح لتشتيت الحارس أو فتح المزلاج." else "A sharp metal fragment… useful to distract the guard or pry the lock.",
                    remainingSeconds = 4.2f
                )
            )
            return SimulationResult(
                state = next,
                events = listOf(AudioCue.SFX_UI_SELECT),
                checkpointToSave = snapshot(next)
            )
        }

        // 1. Royal decree evidence (non-duplicate reward)
        val ev = current.evidencePosition
        if (ev != null && !current.evidenceRead && playerPos.distanceTo(ev) < 78f) {
            val rk = "reward_decree_${current.region.name}"
            val firstClaim = rk !in current.claimedRewardIds
            val np = p.copy(
                gold = p.gold + if (firstClaim) 50 else 0,
                shadowShards = p.shadowShards + if (firstClaim) 5 else 0,
                interactTimer = 0.35f
            )
            val next = current.copy(
                player = np,
                evidenceRead = true,
                collectedItemIds = current.collectedItemIds + "royal_decree",
                claimedRewardIds = current.claimedRewardIds + rk,
                completedMissionIds = current.completedMissionIds + if (current.region == GameRegion.PRISON) setOf("ch1_m2_decree") else setOf("side_ash_patrol"),
                checkpointFlashTimer = 2.0f,
                dialogue = DialogueCue(
                    speaker = if (isAr) "المرسوم الملكي" else "Royal Decree",
                    text = if (isAr) {
                        "وقّعه الملك داريوس قبل سقوط بوابة الدم بيوم كامل. لم تكن محاكمة… بل كانت خطة."
                    } else {
                        "Signed by King Darius one full day BEFORE the Blood Gate fell. This was never a trial."
                    },
                    remainingSeconds = 5.8f
                )
            )
            return SimulationResult(
                state = next,
                events = listOf(AudioCue.SFX_KEY_PICKUP),
                checkpointToSave = snapshot(next)
            )
        }

        // 2. Warden's key pickup
        val keyPos = current.keyPosition
        if (keyPos != null && !p.hasKey && playerPos.distanceTo(keyPos) < 78f) {
            val np = p.copy(hasKey = true)
            val next = current.copy(
                player = np,
                keyPosition = null,
                collectedItemIds = current.collectedItemIds + "prison_key",
                completedMissionIds = current.completedMissionIds + if (current.region == GameRegion.PRISON) setOf("ch1_m3_key") else emptySet(),
                checkpointFlashTimer = 2.2f,
                objectiveText = WorldBlueprint.regionObjective(
                    current.region, true, current.gateOpened, current.bossDefeated,
                    current.seals.count { it.activated }, current.seals.size,
                    np.hasCloak, np.metalFragmentCollected, language
                ),
                dialogue = DialogueCue(
                    speaker = if (isAr) "آدم" else "Adam",
                    text = if (isAr) "حصلت على مفتاح البوابة! تقدّم لفتح الطريق نحو المرحلة التالية." else "Got the gate key! Unlock the eastern gate to press onward.",
                    remainingSeconds = 3.8f
                )
            )
            return SimulationResult(
                state = next,
                events = listOf(AudioCue.SFX_KEY_PICKUP, AudioCue.ESCAPE_MUSIC),
                checkpointToSave = snapshot(next)
            )
        }

        // 3. Iron gate unlock
        val gatePos = current.gatePosition
        if (gatePos != null && !current.gateOpened && playerPos.distanceTo(gatePos) < 98f) {
            val liveBoss = when (current.region) {
                GameRegion.BLOOD_GATE -> current.guards.firstOrNull { it.alive && it.id == "boss_royal_general" }
                else -> current.guards.firstOrNull { it.isBoss && it.alive }
            }
            val nextRegion = current.region.nextRegion()
            return when {
                liveBoss != null -> SimulationResult(
                    state = current.copy(
                        dialogue = DialogueCue(
                            speaker = liveBoss.name,
                            text = if (isAr) "لن تفتح البوابة ما دمت حياً!" else "That gate stays sealed while I stand!",
                            remainingSeconds = 3.0f
                        )
                    ),
                    events = listOf(AudioCue.SFX_UI_SELECT)
                )
                p.hasKey -> {
                    val next = current.copy(
                        gateOpened = true,
                        gateOpenProgress = 0.08f,
                        lockedGateBounds = null,
                        checkpointFlashTimer = 2.2f,
                        objectiveText = WorldBlueprint.regionObjective(
                            current.region, true, true, true,
                            current.seals.count { it.activated }, current.seals.size,
                            p.hasCloak, p.metalFragmentCollected, language
                        ),
                        dialogue = DialogueCue(
                            speaker = if (isAr) "آدم" else "Adam",
                            text = if (nextRegion != null) {
                                if (isAr) "انفتحت الأقفال الملكية. خلفها ${nextRegion.title(language)}." else "The royal locks yield. Beyond lies ${nextRegion.title(language)}."
                            } else {
                                if (isAr) "انفتحت البوابة!" else "The gate yields!"
                            },
                            remainingSeconds = 3.8f
                        )
                    )
                    SimulationResult(
                        state = next,
                        events = listOf(AudioCue.SFX_LOCK_UNLOCK, AudioCue.SFX_DOOR_IRON_OPEN),
                        checkpointToSave = snapshot(next)
                    )
                }
                else -> SimulationResult(
                    state = current.copy(
                        dialogue = DialogueCue(
                            speaker = if (isAr) "آدم" else "Adam",
                            text = if (current.seals.isNotEmpty() && current.seals.any { !it.activated }) {
                                if (isAr) "البوابة مختومة! أيقظ جميع الأضرحة أولاً." else "The gate is sealed! Awaken all shrines first."
                            } else {
                                if (isAr) "موصدة بحديد القصر. أحتاج مفتاح البوابة." else "Locked by royal iron. I need the gate key."
                            },
                            remainingSeconds = 3.2f
                        )
                    ),
                    events = listOf(AudioCue.SFX_UI_SELECT)
                )
            }
        }

        // 4. Crypt & Forest seals
        for (seal in current.seals) {
            if (!seal.activated && playerPos.distanceTo(Vec2(seal.x, seal.y)) < 84f) {
                val updatedSeals = current.seals.map { if (it.id == seal.id) it.copy(activated = true) else it }
                val count = updatedSeals.count { it.activated }
                val allDone = count == updatedSeals.size
                val next = current.copy(
                    seals = updatedSeals,
                    player = if (current.region == GameRegion.SHROUDED_FOREST && allDone) p.copy(hasKey = true) else p,
                    ripples = current.ripples + NoiseRipple(seal.x, seal.y, 24f, 1f, isShadow = true),
                    checkpointFlashTimer = 2.0f,
                    objectiveText = WorldBlueprint.regionObjective(
                        current.region,
                        p.hasKey || (current.region == GameRegion.SHROUDED_FOREST && allDone),
                        current.gateOpened,
                        current.bossDefeated,
                        count,
                        updatedSeals.size,
                        p.hasCloak,
                        p.metalFragmentCollected,
                        language
                    ),
                    dialogue = DialogueCue(
                        speaker = seal.name,
                        text = if (allDone) {
                            if (current.region == GameRegion.CRYPT) {
                                if (isAr) "استجابت الأختام الثلاثة. المذبح المركزي يناديك!" else "All three seals yield. The central altar awakens!"
                            } else {
                                if (isAr) "استيقظت أضرحة الغابة! اهزم الوحش الحارس وافتح البوابة الشرقية." else "All forest shrines awaken! Defeat the Alpha and open the east gate."
                            }
                        } else {
                            if (isAr) "يتوهج الختم القديم بالبنفسجي ($count / ${updatedSeals.size})." else "The ancient sigil burns violet ($count / ${updatedSeals.size})."
                        },
                        remainingSeconds = 4.2f
                    )
                )
                return SimulationResult(
                    state = next,
                    events = listOf(AudioCue.SFX_SHADOW_MAGIC),
                    checkpointToSave = snapshot(next)
                )
            }
        }

        // 5. Altar interactions: Shadow Core Sanctuary finale (Ch 9) & Ancient Shadow Temple Cloak (Ch 6)
        val altar = current.cloakPedestalPosition
        if (altar != null && current.region == GameRegion.OATH_OF_FLAME && !p.shadowCoreAbsorbed && playerPos.distanceTo(altar) < 106f) {
            val coreRk = "reward_shadow_core"
            val firstCore = coreRk !in current.claimedRewardIds
            val np = p.copy(
                hasCloak = true,
                dashUnlocked = true,
                shadowCloneUnlocked = true,
                phantomSpeedUnlocked = true,
                shadowCoreAbsorbed = true,
                energy = p.maxEnergy,
                health = p.maxHealth,
                level = p.level + if (firstCore) 2 else 0,
                shadowShards = p.shadowShards + if (firstCore) 100 else 0
            )
            val next = current.copy(
                screenMode = GameScreenMode.VICTORY,
                player = np,
                gateOpened = true,
                bossDefeated = true,
                gameCompleted = true,
                cloakRevealTimer = 3.2f,
                checkpointFlashTimer = 3.0f,
                objectiveText = if (isAr) {
                    "استيقظ الوريث — الآن تبدأ الحرب الحقيقية!"
                } else {
                    "The heir has awakened. The true war begins now."
                },
                ripples = current.ripples + NoiseRipple(altar.x, altar.y, 48f, 1f, isShadow = true),
                dialogue = DialogueCue(
                    speaker = if (isAr) "سيد الظلال" else "Lord of Shadow",
                    text = if (isAr) {
                        "استيقظ الوريث... الآن تبدأ الحرب الحقيقية."
                    } else {
                        "The heir has awakened. The true war begins now."
                    },
                    remainingSeconds = 7.0f
                ),
                unlockedStages = current.unlockedStages + GameRegion.OATH_OF_FLAME.name,
                collectedItemIds = current.collectedItemIds + "shadow_core_relic",
                claimedRewardIds = current.claimedRewardIds + coreRk,
                completedMissionIds = current.completedMissionIds + setOf("ch9_m2_core", "ch9_m3_ascension")
            )
            return SimulationResult(
                state = next,
                events = listOf(AudioCue.SFX_SHADOW_EXPLOSION, AudioCue.CLOAK_REVEAL_MUSIC),
                checkpointToSave = snapshot(next)
            )
        }
        if (altar != null && !p.hasCloak && playerPos.distanceTo(altar) < 96f) {
            val allActivated = current.seals.all { it.activated }
            return if (allActivated) {
                val np = p.copy(hasCloak = true, dashUnlocked = true, energy = p.maxEnergy, health = p.maxHealth)
                val next = current.copy(
                    player = np,
                    gateOpened = true,
                    cloakRevealTimer = 2.6f,
                    checkpointFlashTimer = 2.6f,
                    objectiveText = WorldBlueprint.cryptObjective(3, 3, true, language),
                    ripples = current.ripples + NoiseRipple(altar.x, altar.y, 35f, 1f, isShadow = true),
                    dialogue = DialogueCue(
                        speaker = if (isAr) "عباءة الظل" else "Shadow Cloak",
                        text = if (isAr) {
                            "استيقظت الحقيقة الملكية! اعبر البوابة الشرقية نحو الفصل 7: جيش الملك."
                        } else {
                            "The royal secret awakens! Step through the east portal to Ch 7: The King's Army."
                        },
                        remainingSeconds = 5.4f
                    ),
                    unlockedStages = current.unlockedStages + GameRegion.BLOOD_GATE.name,
                    collectedItemIds = current.collectedItemIds + "shadow_cloak",
                    completedMissionIds = current.completedMissionIds + setOf("ch6_m1_seals", "ch6_m3_altar")
                )
                SimulationResult(
                    state = next,
                    events = listOf(AudioCue.SFX_SHADOW_MAGIC, AudioCue.CLOAK_REVEAL_MUSIC),
                    checkpointToSave = snapshot(next)
                )
            } else {
                val rem = current.seals.count { !it.activated }
                SimulationResult(
                    state = current.copy(
                        dialogue = DialogueCue(
                            speaker = if (isAr) "المذبح" else "Altar",
                            text = if (isAr) "لا تزال العباءة مقيدة. تبقّى $rem ختم/أختام." else "The Shadow Cloak remains bound. $rem seal(s) still sleep.",
                            remainingSeconds = 3.2f
                        )
                    ),
                    events = listOf(AudioCue.SFX_UI_SELECT)
                )
            }
        }

        return SimulationResult(current)
    }

    fun triggerShadowStrike(current: WorldState, language: GameLanguage = GameLanguage.AR): SimulationResult {
        if (current.screenMode != GameScreenMode.PLAYING || current.player.health <= 0f || current.player.deathCinematicTriggered) return SimulationResult(current)
        val p = current.player
        if (p.shadowStrikeCooldown > 0f || p.energy < 30f) return SimulationResult(current)
        val obstacles = if (current.lockedGateBounds != null) current.walls + current.lockedGateBounds else current.walls
        val isAr = language == GameLanguage.AR
        val reach = 175f
        var hitAny = false
        var bossJustDefeated = false
        var nextFloatId = current.nextFloatingId
        val newFloats = mutableListOf<FloatingText>()

        val weapon = WeaponCatalog.byId(p.equippedWeaponId)
        val cloneBonus = p.shadowCloneUnlocked
        val weaponMult = when (weapon.id) {
            "void_whisper_blade" -> 1.20f
            "lilith_eclipse_edge" -> 1.25f
            else -> 1.0f
        }
        val dmg = (if (cloneBonus) 88f else 62f) * weaponMult
        val newlyDefeatedBosses = mutableSetOf<String>()
        val newGuards = current.guards.map { g ->
            if (!g.alive) return@map g
            val dist = Vec2(p.x, p.y).distanceTo(Vec2(g.x, g.y))
            if (dist <= reach && CollisionResolver.hasLineOfSight(p.x, p.y, g.x, g.y, obstacles)) {
                hitAny = true
                val nh = (g.health - dmg).coerceAtLeast(0f)
                val dead = nh <= 0f
                if (dead && g.isBoss) {
                    bossJustDefeated = true
                    newlyDefeatedBosses += g.id
                }
                newFloats += FloatingText(
                    id = nextFloatId++,
                    text = if (cloneBonus) {
                        if (isAr) "نسخة الظل ${dmg.toInt()}!" else "CLONE ${dmg.toInt()}!"
                    } else {
                        if (isAr) "ضربة ظل ${dmg.toInt()}!" else "SHADOW ${dmg.toInt()}!"
                    },
                    x = g.x,
                    y = g.y - 36f,
                    remainingSeconds = 1.0f,
                    isCritical = true
                )
                val dDur = if (dead) deathDurationFor(g) else 0f
                g.copy(
                    health = nh,
                    alive = !dead,
                    deathTimer = if (dead) dDur else g.deathTimer,
                    deathDuration = if (dead) dDur else g.deathDuration,
                    stunnedTimer = if (!g.isBoss) 1.8f else g.stunnedTimer,
                    alertState = if (!g.isBoss) AlertState.STUNNED else g.alertState
                )
            } else g
        }
        val drawFlash = if (p.swordDrawProgress < 0.2f) 0.45f else p.swordDrawFlashTimer
        val ssBossKeys = newlyDefeatedBosses.map { "reward_boss_$it" }.filter { it !in current.claimedRewardIds }.toSet()
        val ssBossGold = ssBossKeys.sumOf { if (it.endsWith("boss_shadow_dragon")) 300 else 150 }
        val np = p.copy(
            energy = (p.energy - 30f).coerceAtLeast(0f),
            shadowStrikeTimer = 0.24f,
            shadowStrikeCooldown = if (cloneBonus) 3.4f else 4.2f,
            invulnTimer = 0.30f,
            swordDrawnTimer = 5.5f,
            swordDrawFlashTimer = drawFlash,
            dashUnlocked = p.dashUnlocked || ("boss_kael" in newlyDefeatedBosses),
            shadowCloneUnlocked = p.shadowCloneUnlocked || ("boss_lilith" in newlyDefeatedBosses),
            phantomSpeedUnlocked = p.phantomSpeedUnlocked || ("boss_seraphina" in newlyDefeatedBosses),
            shadowShards = if (hitAny) p.shadowShards + 2 else p.shadowShards,
            gold = p.gold + ssBossGold,
            level = if (ssBossKeys.isNotEmpty()) p.level + 1 else p.level
        )
        val events = mutableListOf(if (cloneBonus) AudioCue.SFX_SHADOW_EXPLOSION else AudioCue.SFX_SHADOW_MAGIC)
        if (hitAny) {
            events += AudioCue.SFX_SWORD_CLASH_IMPACT
            events += AudioCue.SFX_HEAVY_SWORD_HIT
        }
        if (bossJustDefeated) {
            events += if ("boss_darius" in newlyDefeatedBosses) AudioCue.ENDING_MUSIC else AudioCue.RESTORE_EXPLORATION_MUSIC
        }
        val thronePortalOpen = current.gateOpened || ("boss_darius" in newlyDefeatedBosses && current.region == GameRegion.ROYAL_THRONE)
        val mainGateBossStillAlive = when (current.region) {
            GameRegion.BLOOD_GATE -> newGuards.any { it.alive && it.id == "boss_royal_general" }
            else -> newGuards.any { it.alive && it.isBoss }
        }
        val nextBossDefeated = current.bossDefeated || (bossJustDefeated && !mainGateBossStillAlive)
        val updatedItems = if ("boss_shadow_dragon" in newlyDefeatedBosses) {
            current.collectedItemIds + "dragon_scale"
        } else current.collectedItemIds
        val extraAfterimages = if (cloneBonus) {
            listOf(
                DashAfterimage(p.x - cos(p.facingAngle) * 28f, p.y - sin(p.facingAngle) * 28f, 0.85f, isShadow = true),
                DashAfterimage(p.x + sin(p.facingAngle) * 24f, p.y - cos(p.facingAngle) * 24f, 0.75f, isShadow = true)
            )
        } else emptyList()
        val extraRipples = if (cloneBonus) {
            listOf(NoiseRipple(p.x, p.y, 44f, 0.9f, isShadow = true))
        } else emptyList()
        val next = current.copy(
            player = np,
            guards = newGuards,
            gateOpened = thronePortalOpen,
            bossDefeated = nextBossDefeated,
            bossEncounterActive = if (bossJustDefeated && !newGuards.any { it.alive && it.isBoss }) false else current.bossEncounterActive,
            afterimages = current.afterimages + extraAfterimages,
            slashArcs = current.slashArcs + SlashArc(p.x, p.y, p.facingAngle, 1.0f, isHeavy = true),
            ripples = current.ripples + NoiseRipple(p.x, p.y, 26f, 1.0f, isShadow = true) + extraRipples,
            floatingTexts = current.floatingTexts + newFloats,
            nextFloatingId = nextFloatId,
            cameraShake = if (hitAny) 0.72f else 0.35f,
            defeatedBossIds = current.defeatedBossIds + newlyDefeatedBosses,
            collectedItemIds = updatedItems,
            claimedRewardIds = current.claimedRewardIds + ssBossKeys,
            objectiveText = WorldBlueprint.regionObjective(
                current.region, np.hasKey, thronePortalOpen, nextBossDefeated,
                current.seals.count { it.activated }, current.seals.size,
                np.hasCloak, np.metalFragmentCollected, language
            )
        )
        return SimulationResult(next, events, if (bossJustDefeated) snapshot(next) else null)
    }

    fun triggerShadowCloak(current: WorldState, language: GameLanguage = GameLanguage.AR): SimulationResult {
        if (current.screenMode != GameScreenMode.PLAYING || current.player.health <= 0f || current.player.deathCinematicTriggered) return SimulationResult(current)
        val p = current.player
        if (p.shadowCloakCooldown > 0f || p.energy < 24f) return SimulationResult(current)
        val isAr = language == GameLanguage.AR
        return SimulationResult(
            state = current.copy(
                player = p.copy(
                    energy = (p.energy - 24f).coerceAtLeast(0f),
                    shadowCloakActiveTimer = 5.0f,
                    shadowCloakCooldown = 9.0f,
                    isCrouching = true
                ),
                ripples = current.ripples + NoiseRipple(p.x, p.y, 18f, 0.85f, isShadow = true),
                dialogue = DialogueCue(
                    speaker = if (isAr) "آدم" else "Adam",
                    text = if (isAr) "تلاشى جسدك في الظلام لمدة 5 ثوانٍ." else "You vanish into shadow for 5 seconds.",
                    remainingSeconds = 2.4f
                )
            ),
            events = listOf(AudioCue.SFX_SHADOW_MAGIC)
        )
    }

    fun triggerShadowDetection(current: WorldState): SimulationResult {
        if (current.screenMode != GameScreenMode.PLAYING || current.player.health <= 0f || current.player.deathCinematicTriggered) return SimulationResult(current)
        val p = current.player
        if (p.shadowSenseCooldown > 0f || p.energy < 15f) return SimulationResult(current)
        return SimulationResult(
            state = current.copy(
                player = p.copy(
                    energy = (p.energy - 15f).coerceAtLeast(0f),
                    shadowSenseTimer = 6.0f,
                    shadowSenseCooldown = 7.5f
                ),
                ripples = current.ripples + NoiseRipple(p.x, p.y, 40f, 0.95f, isShadow = true)
            ),
            events = listOf(AudioCue.SFX_SHADOW_MAGIC)
        )
    }

    fun usePotion(current: WorldState, language: GameLanguage = GameLanguage.AR): SimulationResult {
        if (current.screenMode != GameScreenMode.PLAYING || current.player.health <= 0f || current.player.deathCinematicTriggered) return SimulationResult(current)
        val p = current.player
        if (p.potions <= 0 || p.potionCooldown > 0f || (p.health >= p.maxHealth && p.energy >= p.maxEnergy)) {
            return SimulationResult(current)
        }
        val isAr = language == GameLanguage.AR
        val healAmt = 45f
        val newHp = (p.health + healAmt).coerceAtMost(p.maxHealth)
        val newMp = (p.energy + 35f).coerceAtMost(p.maxEnergy)
        return SimulationResult(
            state = current.copy(
                player = p.copy(
                    health = newHp,
                    energy = newMp,
                    potions = p.potions - 1,
                    potionCooldown = 1.2f
                ),
                floatingTexts = current.floatingTexts + FloatingText(
                    id = current.nextFloatingId,
                    text = if (isAr) "+${(newHp - p.health).toInt()} شفاء" else "+${(newHp - p.health).toInt()} HP",
                    x = p.x,
                    y = p.y - 32f,
                    remainingSeconds = 1.0f,
                    isHeal = true
                ),
                nextFloatingId = current.nextFloatingId + 1
            ),
            events = listOf(AudioCue.SFX_UI_SELECT)
        )
    }

    fun useEnergyPotion(current: WorldState, language: GameLanguage = GameLanguage.AR): SimulationResult {
        if (current.screenMode != GameScreenMode.PLAYING || current.player.health <= 0f || current.player.deathCinematicTriggered) return SimulationResult(current)
        val p = current.player
        if (p.energyPotions <= 0 || p.potionCooldown > 0f || p.energy >= p.maxEnergy) {
            return SimulationResult(current)
        }
        val isAr = language == GameLanguage.AR
        val newMp = (p.energy + 60f).coerceAtMost(p.maxEnergy)
        return SimulationResult(
            state = current.copy(
                player = p.copy(
                    energy = newMp,
                    energyPotions = p.energyPotions - 1,
                    potionCooldown = 1.0f
                ),
                floatingTexts = current.floatingTexts + FloatingText(
                    id = current.nextFloatingId,
                    text = if (isAr) "+${(newMp - p.energy).toInt()} طاقة" else "+${(newMp - p.energy).toInt()} MP",
                    x = p.x,
                    y = p.y - 32f,
                    remainingSeconds = 1.0f,
                    isParry = true
                ),
                nextFloatingId = current.nextFloatingId + 1
            ),
            events = listOf(AudioCue.SFX_SHADOW_MAGIC)
        )
    }

    /**
     * Advances the 15-beat scripted prison escape sequence inside the dungeon cell & corridor.
     * Hands control cleanly to the player inside Chapter 1 (never teleports outside the prison).
     */
    fun stepAutoEscape(
        current: WorldState,
        dt: Float,
        language: GameLanguage = GameLanguage.AR
    ): SimulationResult {
        if (current.screenMode != GameScreenMode.AUTO_ESCAPE) return SimulationResult(current)
        val beats = EscapeBeat.entries
        val idx = current.autoEscapeBeatIndex.coerceIn(0, beats.lastIndex)
        val beat = beats[idx]
        var nextTimer = current.autoEscapeBeatTimer + dt
        var nextIdx = idx
        val events = mutableListOf<AudioCue>()

        if (nextTimer >= beat.durationSec) {
            nextTimer = 0f
            nextIdx = idx + 1
            if (nextIdx <= beats.lastIndex) {
                when (beats[nextIdx]) {
                    EscapeBeat.GUARD_UNLOCKS -> events += AudioCue.SFX_LOCK_UNLOCK
                    EscapeBeat.ADAM_AMBUSH -> events += AudioCue.SFX_SWORD_SWING
                    EscapeBeat.GUARD_FALLS -> events += AudioCue.SFX_SWORD_HIT
                    EscapeBeat.KEY_PICKUP, EscapeBeat.KEY_CLOSE_UP -> events += AudioCue.SFX_KEY_PICKUP
                    EscapeBeat.UNLOCK_DOOR -> events += AudioCue.SFX_LOCK_UNLOCK
                    EscapeBeat.EXIT_CELL -> events += AudioCue.SFX_DOOR_IRON_OPEN
                    EscapeBeat.GUARDS_ALERTED -> events += AudioCue.ESCAPE_MUSIC
                    else -> Unit
                }
            }
        }

        // Complete sequence and hand off seamlessly inside Chapter 1 prison corridor
        if (nextIdx > beats.lastIndex) {
            val handedOff = current.copy(
                screenMode = GameScreenMode.PLAYING,
                player = current.player.copy(
                    x = 280f,
                    y = 435f,
                    facingAngle = 0f,
                    hasKey = true,
                    metalFragmentCollected = true,
                    swordDrawnTimer = 5.5f,
                    swordDrawProgress = 1f
                ),
                collectedItemIds = current.collectedItemIds + "prison_key",
                completedMissionIds = current.completedMissionIds + "ch1_m1_escape",
                openingCinematicWatched = true,
                autoEscapeBeatIndex = 0,
                autoEscapeBeatTimer = 0f,
                pendingKeyCloseUp = false,
                objectiveText = WorldBlueprint.prisonObjective(true, false, false, language, true),
                dialogue = DialogueCue(
                    speaker = if (language == GameLanguage.AR) "آدم" else "Adam",
                    text = if (language == GameLanguage.AR) {
                        "خرجت من الزنزانة! ابقَ في الظل وتقدّم إلى البوابة الشرقية لمواجهة قائد السجن."
                    } else {
                        "Out of the cell! Stay low and advance to the eastern gate to face the Prison Commander."
                    },
                    remainingSeconds = 5.0f
                )
            )
            return SimulationResult(
                state = handedOff,
                events = events + AudioCue.SFX_DOOR_IRON_OPEN + AudioCue.ESCAPE_MUSIC,
                checkpointToSave = snapshot(handedOff)
            )
        }

        // Interpolate Adam's scripted movement strictly inside the prison cell -> doorway -> corridor
        val activeBeat = beats[nextIdx]
        val (ax, ay, angle) = when (activeBeat) {
            EscapeBeat.CELL_ALONE, EscapeBeat.GUARD_APPROACH, EscapeBeat.GUARD_UNLOCKS -> Triple(165f, 675f, -0.55f)
            EscapeBeat.ADAM_WAITS -> Triple(205f, 650f, -0.8f)
            EscapeBeat.ADAM_AMBUSH -> Triple(248f, 608f, -1.0f)
            EscapeBeat.GUARD_FALLS, EscapeBeat.SEARCH_BODY, EscapeBeat.KEY_PICKUP, EscapeBeat.KEY_CLOSE_UP -> Triple(252f, 598f, -1.1f)
            EscapeBeat.WALK_TO_DOOR -> Triple(258f, 565f, -1.57f)
            EscapeBeat.UNLOCK_DOOR -> Triple(260f, 545f, -1.57f)
            EscapeBeat.EXIT_CELL -> Triple(268f, 492f, -1.1f)
            EscapeBeat.CORRIDOR_PAN, EscapeBeat.GUARDS_ALERTED, EscapeBeat.HANDOFF_READY -> Triple(280f, 435f, 0f)
        }
        val next = current.copy(
            player = current.player.copy(
                x = current.player.x + (ax - current.player.x) * (dt * 4.5f).coerceAtMost(1f),
                y = current.player.y + (ay - current.player.y) * (dt * 4.5f).coerceAtMost(1f),
                facingAngle = angle,
                swordDrawProgress = if (activeBeat.ordinal >= EscapeBeat.ADAM_AMBUSH.ordinal) 1f else 0f
            ),
            autoEscapeBeatIndex = nextIdx,
            autoEscapeBeatTimer = nextTimer,
            pendingKeyCloseUp = activeBeat.showKeyCloseUp,
            elapsedTime = current.elapsedTime + dt
        )
        return SimulationResult(next, events)
    }

    fun resolveInteractPrompt(state: WorldState, language: GameLanguage = GameLanguage.AR): InteractPrompt? {
        val isAr = language == GameLanguage.AR
        val pos = Vec2(state.player.x, state.player.y)
        state.metalFragmentPosition?.takeIf { !state.player.metalFragmentCollected && pos.distanceTo(it) < 82f }?.let {
            return InteractPrompt(if (isAr) "أخذ قطعة المعدن" else "Take Metal Fragment", it.x, it.y)
        }
        state.evidencePosition?.takeIf { !state.evidenceRead && pos.distanceTo(it) < 78f }?.let {
            return InteractPrompt(if (isAr) "قراءة المرسوم" else "Read Decree", it.x, it.y)
        }
        state.keyPosition?.takeIf { !state.player.hasKey && pos.distanceTo(it) < 78f }?.let {
            return InteractPrompt(if (isAr) "أخذ المفتاح" else "Take Key", it.x, it.y)
        }
        state.gatePosition?.takeIf { !state.gateOpened && pos.distanceTo(it) < 98f }?.let {
            val bossAlive = when (state.region) {
                GameRegion.BLOOD_GATE -> state.guards.any { g -> g.alive && g.id == "boss_royal_general" }
                else -> state.guards.any { g -> g.isBoss && g.alive }
            }
            val lbl = when {
                bossAlive -> if (isAr) "اهزم الزعيم أولاً" else "Defeat Boss"
                state.player.hasKey -> if (isAr) "فتح البوابة" else "Unlock Gate"
                else -> if (isAr) "بوابة مقفلة" else "Locked Gate"
            }
            return InteractPrompt(lbl, it.x, it.y)
        }
        state.seals.firstOrNull { !it.activated && pos.distanceTo(Vec2(it.x, it.y)) < 84f }?.let {
            return InteractPrompt(if (isAr) "كسر ${it.name}" else "Break ${it.name}", it.x, it.y)
        }
        state.cloakPedestalPosition?.takeIf {
            state.region == GameRegion.OATH_OF_FLAME && !state.player.shadowCoreAbsorbed && pos.distanceTo(it) < 106f
        }?.let {
            return InteractPrompt(
                if (isAr) "امتصاص نواة الظل" else "Absorb Shadow Core",
                it.x,
                it.y
            )
        }
        state.cloakPedestalPosition?.takeIf { !state.player.hasCloak && pos.distanceTo(it) < 96f }?.let {
            val ready = state.seals.all { s -> s.activated }
            return InteractPrompt(
                if (ready) (if (isAr) "استلام عباءة الظل" else "Claim Shadow Cloak") else (if (isAr) "مذبح مقيد" else "Bound Altar"),
                it.x,
                it.y
            )
        }
        return null
    }

    fun purchaseWeapon(cp: CheckpointData, weaponId: String): CheckpointData? {
        val weapon = WeaponCatalog.byId(weaponId)
        if (weapon.id in cp.purchasedWeaponIds) return null
        if (!WeaponCatalog.isUnlocked(weapon, cp.level, cp.defeatedBossIds, cp.shadowCoreAbsorbed)) return null
        if (cp.gold < weapon.goldCost || cp.shadowShards < weapon.shardCost) return null
        return cp.copy(
            gold = cp.gold - weapon.goldCost,
            shadowShards = cp.shadowShards - weapon.shardCost,
            purchasedWeaponIds = cp.purchasedWeaponIds + weapon.id,
            equippedWeaponId = weapon.id
        )
    }

    fun equipWeapon(cp: CheckpointData, weaponId: String): CheckpointData? {
        if (weaponId !in cp.purchasedWeaponIds) return null
        return cp.copy(equippedWeaponId = weaponId)
    }

    fun upgradeWeapon(cp: CheckpointData, weaponId: String): CheckpointData? {
        if (weaponId !in cp.purchasedWeaponIds) return null
        val weapon = WeaponCatalog.byId(weaponId)
        val currentLvl = cp.weaponUpgrades[weaponId] ?: 0
        val cost = WeaponCatalog.upgradeCost(weapon, currentLvl) ?: return null
        if (cp.gold < cost.gold || cp.shadowShards < cost.shards) return null
        return cp.copy(
            gold = cp.gold - cost.gold,
            shadowShards = cp.shadowShards - cost.shards,
            weaponUpgrades = cp.weaponUpgrades + (weaponId to (currentLvl + 1))
        )
    }

    fun purchaseEquipment(cp: CheckpointData, equipmentId: String): CheckpointData? {
        val item = EquipmentCatalog.byId(equipmentId) ?: return null
        if (EquipmentCatalog.isOwned(item.id, cp.purchasedEquipmentIds)) return null
        if (cp.level < item.requiredLevel) return null
        if (cp.gold < item.goldCost || cp.shadowShards < item.shardCost) return null
        val updatedSet = cp.purchasedEquipmentIds + item.id
        return cp.copy(
            gold = cp.gold - item.goldCost,
            shadowShards = cp.shadowShards - item.shardCost,
            purchasedEquipmentIds = updatedSet,
            equippedShieldId = if (item.category == EquipmentCategory.SHIELDS) item.id else cp.equippedShieldId,
            equippedArmorId = if (item.category == EquipmentCategory.ARMOR) item.id else cp.equippedArmorId
        )
    }

    fun equipEquipment(cp: CheckpointData, equipmentId: String): CheckpointData? {
        val item = EquipmentCatalog.byId(equipmentId) ?: return null
        if (!EquipmentCatalog.isOwned(item.id, cp.purchasedEquipmentIds)) return null
        return when (item.category) {
            EquipmentCategory.SHIELDS -> cp.copy(equippedShieldId = item.id)
            EquipmentCategory.ARMOR -> cp.copy(equippedArmorId = item.id)
            EquipmentCategory.AXES -> cp
        }
    }

    fun snapshot(state: WorldState): CheckpointData = CheckpointData(
        saveSchemaVersion = CheckpointData.SAVE_SCHEMA_VERSION,
        region = state.region,
        currentMissionId = state.currentMissionId,
        playerX = state.player.x,
        playerY = state.player.y,
        playerHealth = state.player.health,
        metalFragmentCollected = state.player.metalFragmentCollected,
        hasKey = state.player.hasKey,
        gateOpened = state.gateOpened,
        evidenceRead = state.evidenceRead,
        bossDefeated = state.bossDefeated,
        activatedSealIds = state.seals.filter { it.activated }.map { it.id }.toSet(),
        hasCloak = state.player.hasCloak,
        dashUnlocked = state.player.dashUnlocked,
        shadowCloneUnlocked = state.player.shadowCloneUnlocked,
        phantomSpeedUnlocked = state.player.phantomSpeedUnlocked,
        shadowCoreAbsorbed = state.player.shadowCoreAbsorbed,
        gameCompleted = state.gameCompleted || state.player.shadowCoreAbsorbed,
        level = state.player.level,
        gold = state.player.gold,
        shadowShards = state.player.shadowShards,
        potions = state.player.potions,
        energyPotions = state.player.energyPotions,
        equippedWeaponId = state.player.equippedWeaponId,
        purchasedWeaponIds = state.player.purchasedWeaponIds,
        weaponUpgrades = state.player.weaponUpgrades,
        equippedShieldId = state.player.equippedShieldId,
        equippedArmorId = state.player.equippedArmorId,
        purchasedEquipmentIds = state.player.purchasedEquipmentIds,
        defeatedBossIds = state.defeatedBossIds,
        completedMissionIds = state.completedMissionIds,
        collectedItemIds = state.collectedItemIds,
        collectedCoinIds = state.collectedCoinIds,
        claimedRewardIds = state.claimedRewardIds,
        openingCinematicWatched = state.openingCinematicWatched,
        hasSavedProgress = true,
        unlockedStages = state.unlockedStages + state.region.name
    )
}

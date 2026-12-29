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

        val (resolvedX, resolvedY) = CollisionResolver.resolveCircleAgainstWalls(
            x = p.x + dirX * moveSpeed * dt,
            y = p.y + dirY * moveSpeed * dt,
            radius = PLAYER_RADIUS,
            worldWidth = current.region.worldWidth,
            worldHeight = current.region.worldHeight,
            obstacles = obstacles
        )
        val actualSpeed = sqrt((resolvedX - p.x) * (resolvedX - p.x) + (resolvedY - p.y) * (resolvedY - p.y)) /
            dt.coerceAtLeast(0.001f)

        // Smooth elevation along the eastern Prison staircase leading to the violet portal
        val targetHeight = if (current.region == GameRegion.PRISON && resolvedY in 350f..520f) {
            when {
                resolvedX >= 1110f -> 1.8f
                resolvedX >= 990f -> ((resolvedX - 990f) / 120f) * 1.8f
                else -> 0f
            }
        } else 0f
        val nextYHeight = p.yHeight + (targetHeight - p.yHeight) * (dt * 10f).coerceAtMost(1f)

        var stepTimer = p.stepTimer - dt
        if (actualSpeed > 35f && !p.isCrouching && dashTimer <= 0f && dodgeTimer <= 0f && stepTimer <= 0f) {
            stepTimer = if (sprinting) 0.25f else 0.34f
            events += if (current.region == GameRegion.CRYPT) AudioCue.SFX_FOOTSTEP_STONE else AudioCue.SFX_FOOTSTEP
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
            x = resolvedX,
            y = resolvedY,
            yHeight = nextYHeight,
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

        // Boss activation check
        val bossPresent = current.guards.any { it.isBoss && it.alive }
        var bossActive = current.bossEncounterActive
        if (bossPresent && !bossActive && current.region == GameRegion.PRISON && p.x >= BOSS_ARENA_TRIGGER_X) {
            bossActive = true
            events += AudioCue.BOSS_MUSIC
        }

        // Guards & Boss AI
        var distractPos = current.distractStonePosition
        var playerCaught = false
        var hitDamage = 0f
        var anyChasing = false
        var parriedThisFrame = false
        var dialogueUpdate = current.dialogue?.let {
            val rem = it.remainingSeconds - dt
            if (rem > 0f) it.copy(remainingSeconds = rem) else null
        }

        val updatedGuards = current.guards.map { g ->
            if (!g.alive) return@map g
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
                        speaker = if (isAr) "سجّان السلاسل" else "Warden of Chains",
                        text = if (isAr) "لن تمر! سلاسل القصر تختم ما في داخلك!" else "You shall not pass! The royal chains seal what stirs inside!",
                        remainingSeconds = 3.8f
                    )
                }

                when (bPhase) {
                    BossAttackPhase.IDLE -> {
                        val diff = GuardPerception.normalizeAngle(angleToPlayer - gAngle)
                        gAngle += diff * (dt * 6f).coerceAtMost(1f)
                        if (dist > 82f) {
                            val move = (if (phaseTwo) BOSS_CHASE_SPEED * 1.2f else BOSS_CHASE_SPEED) * dt
                            val (rx, ry) = CollisionResolver.resolveCircleAgainstWalls(
                                g.x + (dx / dist) * move,
                                g.y + (dy / dist) * move,
                                BOSS_RADIUS,
                                current.region.worldWidth,
                                current.region.worldHeight,
                                obstacles
                            )
                            gx = rx
                            gy = ry
                        } else {
                            bPhase = if (phaseTwo && (current.elapsedTime.toInt() % 2 == 0)) {
                                BossAttackPhase.TELEGRAPH_SLAM
                            } else {
                                BossAttackPhase.TELEGRAPH_CLEAVE
                            }
                            bTimer = if (phaseTwo) 0.58f else 0.72f
                            events += AudioCue.SFX_SWORD_SWING
                        }
                    }
                    BossAttackPhase.TELEGRAPH_CLEAVE -> {
                        val diff = GuardPerception.normalizeAngle(angleToPlayer - gAngle)
                        gAngle += diff * (dt * 3f).coerceAtMost(1f)
                        if (bTimer <= 0f) {
                            bPhase = BossAttackPhase.STRIKE_CLEAVE
                            bTimer = 0.16f
                            if (dist < 104f) {
                                if (p.parryTimer > 0f) {
                                    parriedThisFrame = true
                                    stunned = 2.1f
                                    bPhase = BossAttackPhase.RECOVER
                                    events += AudioCue.SFX_SWORD_HIT
                                    spawnedFloats += FloatingText(
                                        nextFloatId++,
                                        if (isAr) "صدّ مثالي!" else "PARRY!",
                                        p.x,
                                        p.y - 34f,
                                        1.1f,
                                        isParry = true
                                    )
                                } else if (p.invulnTimer <= 0f) {
                                    hitDamage += if (phaseTwo) 32f else 24f
                                    events += AudioCue.SFX_SWORD_HIT
                                }
                            }
                        }
                    }
                    BossAttackPhase.STRIKE_CLEAVE -> {
                        if (bTimer <= 0f) {
                            bPhase = BossAttackPhase.RECOVER
                            bTimer = if (phaseTwo) 0.85f else 1.25f
                        }
                    }
                    BossAttackPhase.TELEGRAPH_SLAM -> {
                        if (bTimer <= 0f) {
                            bPhase = BossAttackPhase.STRIKE_SLAM
                            bTimer = 0.22f
                            newRipples += NoiseRipple(g.x, g.y, 26f, 1.0f, isDanger = true)
                            events += AudioCue.SFX_SHADOW_MAGIC
                            if (dist < 138f && p.invulnTimer <= 0f) {
                                if (p.parryTimer > 0f) {
                                    parriedThisFrame = true
                                    stunned = 1.6f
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

            // Standard patrolling guard AI
            val los = CollisionResolver.hasLineOfSight(g.x, g.y, p.x, p.y, obstacles)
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
                    noiseX = distractPos?.x,
                    noiseY = distractPos?.y
                )
            )
            var suspicion = (g.suspicion + perception.suspicionDelta * dt).coerceIn(0f, 1.3f)
            var alert = g.alertState
            var invTarget = g.investigateTarget
            var invTimer = (g.investigateTimer - dt).coerceAtLeast(0f)

            if (perception.hearsNoise && distractPos != null && alert != AlertState.CHASING) {
                alert = AlertState.INVESTIGATING
                invTarget = distractPos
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
                    gSpeed = GUARD_CHASE_SPEED
                }
                AlertState.INVESTIGATING, AlertState.SUSPICIOUS -> {
                    targetPoint = invTarget ?: g.waypoints[wpIdx % g.waypoints.size]
                    gSpeed = GUARD_INVESTIGATE_SPEED
                }
                else -> {
                    targetPoint = g.waypoints[wpIdx % g.waypoints.size]
                    gSpeed = GUARD_PATROL_SPEED
                }
            }

            val dx = targetPoint.x - g.x
            val dy = targetPoint.y - g.y
            val dist = sqrt(dx * dx + dy * dy)
            var gx = g.x
            var gy = g.y
            var gAngle = g.facingAngle
            if (dist > 14f) {
                val ndx = dx / dist
                val ndy = dy / dist
                val desiredAngle = atan2(ndy, ndx)
                val diff = GuardPerception.normalizeAngle(desiredAngle - gAngle)
                gAngle += diff * (dt * 6f).coerceAtMost(1f)
                val move = gSpeed * dt
                val (rgx, rgy) = CollisionResolver.resolveCircleAgainstWalls(
                    x = g.x + ndx * move,
                    y = g.y + ndy * move,
                    radius = GUARD_RADIUS,
                    worldWidth = current.region.worldWidth,
                    worldHeight = current.region.worldHeight,
                    obstacles = obstacles
                )
                gx = rgx
                gy = rgy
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
            if (alert == AlertState.CHASING && perception.distanceToTarget < 52f && attackCd <= 0f) {
                if (telegraph <= 0f) {
                    telegraph = 0.42f
                }
            }
            if (telegraph > 0f && telegraph - dt <= 0f && perception.distanceToTarget < 64f) {
                attackCd = 1.25f
                if (p.parryTimer > 0f) {
                    parriedThisFrame = true
                    stunned = 1.9f
                    events += AudioCue.SFX_SWORD_HIT
                    spawnedFloats += FloatingText(
                        nextFloatId++,
                        if (isAr) "صدّ مثالي!" else "PARRY!",
                        p.x,
                        p.y - 34f,
                        1.0f,
                        isParry = true
                    )
                } else if (p.invulnTimer <= 0f) {
                    hitDamage += 22f
                    events += AudioCue.SFX_SWORD_HIT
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
            val newHealth = (p.health - hitDamage).coerceAtLeast(0f)
            p = p.copy(health = newHealth, invulnTimer = 0.85f, hitFlashTimer = 0.28f)
            spawnedFloats += FloatingText(
                nextFloatId++,
                "-${hitDamage.toInt()}",
                p.x,
                p.y - 28f,
                0.85f,
                isCritical = true
            )
            if (newHealth <= 0f) {
                playerCaught = true
            }
        }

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

        // Transition out of Prison when passing the eastern exit
        if (current.region == GameRegion.PRISON && current.gateOpened && current.exitPosition != null) {
            if (Vec2(p.x, p.y).distanceTo(current.exitPosition) < 60f) {
                val cryptCheckpoint = CheckpointData(
                    region = GameRegion.CRYPT,
                    playerX = 160f,
                    playerY = 430f,
                    hasKey = true,
                    gateOpened = true,
                    evidenceRead = current.evidenceRead,
                    bossDefeated = true,
                    hasCloak = false,
                    dashUnlocked = false,
                    hasSavedProgress = true
                )
                return SimulationResult(
                    state = WorldBlueprint.buildCrypt(cryptCheckpoint, language).copy(
                        checkpointFlashTimer = 2.6f,
                        elapsedTime = current.elapsedTime + dt
                    ),
                    events = events + AudioCue.SFX_SHADOW_MAGIC + AudioCue.CRYPT_MUSIC + AudioCue.AMBIENT_DARK_CRYPT,
                    checkpointToSave = cryptCheckpoint
                )
            }
        }

        // Determine dynamic music cue
        val desiredMusic = when {
            bossActive && updatedGuards.any { it.isBoss && it.alive } -> AudioCue.BOSS_MUSIC
            anyChasing -> AudioCue.COMBAT_MUSIC
            p.isCrouching -> AudioCue.STEALTH_MUSIC
            current.region == GameRegion.CRYPT -> AudioCue.CRYPT_MUSIC
            p.hasKey || current.gateOpened -> AudioCue.ESCAPE_MUSIC
            else -> AudioCue.PRISON_MUSIC
        }
        val desiredAmbient = when (current.region) {
            GameRegion.PRISON -> if (p.x > 760f || current.gateOpened) AudioCue.AMBIENT_RAIN_STORM else AudioCue.AMBIENT_PRISON_DRONE
            GameRegion.CRYPT -> if (current.seals.count { it.activated } >= 2) AudioCue.AMBIENT_DROWNED_MINES else AudioCue.AMBIENT_DARK_CRYPT
        }

        if (desiredMusic != current.activeMusicCue) events += desiredMusic
        if (desiredAmbient != current.activeAmbientCue) events += desiredAmbient

        val screenMode = if (playerCaught) GameScreenMode.CAUGHT else current.screenMode
        val cameraShake = (current.cameraShake - dt * 2.5f).coerceAtLeast(0f)
            .let {
                when {
                    parriedThisFrame -> maxOf(it, 0.55f)
                    hitDamage > 0f -> 0.85f
                    else -> it
                }
            }

        val next = current.copy(
            screenMode = screenMode,
            player = p,
            guards = updatedGuards,
            bossEncounterActive = bossActive,
            distractStonePosition = distractPos,
            afterimages = afterimages,
            ripples = newRipples,
            slashArcs = slashes,
            floatingTexts = updatedFloats,
            nextFloatingId = nextFloatId,
            dialogue = dialogueUpdate,
            interactPrompt = prompt,
            elapsedTime = current.elapsedTime + dt,
            cameraShake = cameraShake,
            checkpointFlashTimer = (current.checkpointFlashTimer - dt).coerceAtLeast(0f),
            cloakRevealTimer = (current.cloakRevealTimer - dt).coerceAtLeast(0f),
            distractCooldown = (current.distractCooldown - dt).coerceAtLeast(0f),
            activeMusicCue = desiredMusic,
            activeAmbientCue = desiredAmbient
        )

        return SimulationResult(next, events, checkpoint)
    }

    fun toggleStealth(current: WorldState): SimulationResult {
        if (current.screenMode != GameScreenMode.PLAYING) return SimulationResult(current)
        val nextCrouch = !current.player.isCrouching
        return SimulationResult(
            state = current.copy(player = current.player.copy(isCrouching = nextCrouch)),
            events = listOf(AudioCue.SFX_UI_SELECT)
        )
    }

    fun triggerParry(current: WorldState): SimulationResult {
        if (current.screenMode != GameScreenMode.PLAYING) return SimulationResult(current)
        val p = current.player
        if (p.parryCooldown > 0f || p.energy < 14f) return SimulationResult(current)
        return SimulationResult(
            state = current.copy(
                player = p.copy(
                    parryTimer = 0.42f,
                    parryCooldown = 0.65f,
                    energy = p.energy - 14f
                ),
                slashArcs = current.slashArcs + SlashArc(p.x, p.y, p.facingAngle, 0.9f, isParry = true)
            ),
            events = listOf(AudioCue.SFX_UI_SELECT)
        )
    }

    fun triggerDistract(current: WorldState, language: GameLanguage = GameLanguage.AR): SimulationResult {
        if (current.screenMode != GameScreenMode.PLAYING) return SimulationResult(current)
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
        if (current.screenMode != GameScreenMode.PLAYING) return SimulationResult(current)
        val isAr = language == GameLanguage.AR
        val p = current.player
        if (p.attackCooldown > 0f) return SimulationResult(current)

        val nextCombo = if (p.comboWindowTimer > 0f) (p.comboStep + 1) % 3 else 0
        val baseDamage = when (nextCombo) {
            2 -> 48f
            1 -> 34f
            else -> 28f
        }
        val reach = if (nextCombo == 2) 90f else 78f

        var hitAny = false
        var bossJustDefeated = false
        var nextFloatId = current.nextFloatingId
        val newFloats = mutableListOf<FloatingText>()

        val newGuards = current.guards.map { g ->
            if (!g.alive) return@map g
            val dx = g.x - p.x
            val dy = g.y - p.y
            val dist = sqrt(dx * dx + dy * dy)
            val isBehind = g.alertState != AlertState.CHASING && p.isCrouching && !g.isBoss
            val isPunish = g.stunnedTimer > 0f || g.bossPhase == BossAttackPhase.RECOVER
            if (dist <= reach) {
                hitAny = true
                val mult = when {
                    isBehind -> 2.4f
                    isPunish -> 1.55f
                    else -> 1.0f
                }
                val damage = baseDamage * mult
                val nh = (g.health - damage).coerceAtLeast(0f)
                val dead = nh <= 0f
                if (dead && g.isBoss) bossJustDefeated = true
                newFloats += FloatingText(
                    id = nextFloatId++,
                    text = if (isBehind || isPunish) "${damage.toInt()}!" else "${damage.toInt()}",
                    x = g.x,
                    y = g.y - 32f,
                    remainingSeconds = 0.85f,
                    isCritical = isBehind || isPunish || nextCombo == 2
                )
                g.copy(
                    health = nh,
                    alive = !dead,
                    stunnedTimer = if (!g.isBoss) 1.35f else g.stunnedTimer,
                    alertState = if (!g.isBoss) AlertState.STUNNED else g.alertState
                )
            } else {
                g
            }
        }

        val events = mutableListOf(AudioCue.SFX_SWORD_SWING)
        if (hitAny) events += AudioCue.SFX_SWORD_HIT
        if (bossJustDefeated) {
            events += AudioCue.SFX_SHADOW_MAGIC
            events += AudioCue.ESCAPE_MUSIC
        }

        val nextBossDefeated = current.bossDefeated || bossJustDefeated
        val nextDialogue = when {
            bossJustDefeated -> DialogueCue(
                speaker = if (isAr) "سجّان السلاسل" else "Warden of Chains",
                text = if (isAr) {
                    "لم يأمر الملك بموتك يا أمير... أمرنا فقط ألّا نسمح لما بداخلك بالخروج."
                } else {
                    "The King never ordered your death, Prince... only to keep what sleeps inside contained."
                },
                remainingSeconds = 5.5f
            )
            hitAny && newGuards.any { !it.alive && it.id == "prison_guard_001" } -> DialogueCue(
                speaker = if (isAr) "الحارس" else "Guard",
                text = if (isAr) "البوابة الشرقية محروسة... سجّان السلاسل ينتظرك." else "The eastern gate is guarded... the Warden of Chains awaits.",
                remainingSeconds = 3.8f
            )
            else -> current.dialogue
        }

        val checkpointToSave = if (bossJustDefeated) {
            snapshot(current.copy(bossDefeated = true, guards = newGuards))
        } else null

        val next = current.copy(
            player = p.copy(
                attackTimer = 0.24f,
                attackCooldown = if (nextCombo == 2) 0.50f else 0.34f,
                comboStep = nextCombo,
                comboWindowTimer = 0.95f,
                animState = if (nextCombo == 2) {
                    com.lordofshadow.core.animation.CharacterAnimState.ATTACK_HEAVY
                } else {
                    com.lordofshadow.core.animation.CharacterAnimState.ATTACK
                }
            ),
            guards = newGuards,
            bossDefeated = nextBossDefeated,
            bossEncounterActive = if (bossJustDefeated) false else current.bossEncounterActive,
            slashArcs = current.slashArcs + SlashArc(p.x, p.y, p.facingAngle, 1f, isHeavy = nextCombo == 2),
            floatingTexts = current.floatingTexts + newFloats,
            nextFloatingId = nextFloatId,
            cameraShake = if (hitAny) (if (nextCombo == 2) 0.65f else 0.40f) else current.cameraShake,
            checkpointFlashTimer = if (bossJustDefeated) 2.4f else current.checkpointFlashTimer,
            objectiveText = if (current.region == GameRegion.PRISON) {
                WorldBlueprint.prisonObjective(p.hasKey, current.gateOpened, nextBossDefeated, language)
            } else current.objectiveText,
            dialogue = nextDialogue
        )
        return SimulationResult(next, events, checkpointToSave)
    }

    fun triggerDash(current: WorldState, language: GameLanguage = GameLanguage.AR): SimulationResult {
        if (current.screenMode != GameScreenMode.PLAYING) return SimulationResult(current)
        val p = current.player
        if (p.dashCooldown > 0f) return SimulationResult(current)

        return if (p.dashUnlocked && p.energy >= 26f) {
            // Upgraded Shadow Dash!
            SimulationResult(
                state = current.copy(
                    player = p.copy(
                        energy = p.energy - 26f,
                        dashTimer = 0.26f,
                        dashCooldown = 1.05f,
                        invulnTimer = 0.36f
                    ),
                    ripples = current.ripples + NoiseRipple(p.x, p.y, 18f, 0.9f, isShadow = true),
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
                        invulnTimer = 0.32f
                    )
                ),
                events = listOf(AudioCue.SFX_FOOTSTEP)
            )
        } else {
            SimulationResult(current)
        }
    }

    fun triggerInteract(current: WorldState, language: GameLanguage = GameLanguage.AR): SimulationResult {
        if (current.screenMode != GameScreenMode.PLAYING) return SimulationResult(current)
        val isAr = language == GameLanguage.AR
        val p = current.player
        val playerPos = Vec2(p.x, p.y)

        // 0. Metal fragment pickup (Mission step 1)
        val frag = current.metalFragmentPosition
        if (frag != null && !p.metalFragmentCollected && playerPos.distanceTo(frag) < 82f) {
            val np = p.copy(
                metalFragmentCollected = true,
                gold = p.gold + 35,
                xp = p.xp + 40,
                interactTimer = 0.35f
            )
            val next = current.copy(
                player = np,
                metalFragmentPosition = null,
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

        // 1. Royal decree evidence
        val ev = current.evidencePosition
        if (ev != null && !current.evidenceRead && playerPos.distanceTo(ev) < 78f) {
            val np = p.copy(gold = p.gold + 50, shadowShards = p.shadowShards + 5, interactTimer = 0.35f)
            val cp = snapshot(current.copy(player = np, evidenceRead = true))
            return SimulationResult(
                state = current.copy(
                    player = np,
                    evidenceRead = true,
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
                ),
                events = listOf(AudioCue.SFX_UI_SELECT),
                checkpointToSave = cp
            )
        }

        // 2. Warden's key pickup
        val keyPos = current.keyPosition
        if (keyPos != null && !p.hasKey && playerPos.distanceTo(keyPos) < 78f) {
            val np = p.copy(hasKey = true)
            val next = current.copy(
                player = np,
                keyPosition = null,
                checkpointFlashTimer = 2.2f,
                objectiveText = WorldBlueprint.prisonObjective(true, current.gateOpened, current.bossDefeated, language),
                dialogue = DialogueCue(
                    speaker = if (isAr) "آدم" else "Adam",
                    text = if (isAr) "مفتاح البوابة الحديدية. بقي تجاوز سجّان السلاسل." else "The iron gate key. Now face the Warden of Chains.",
                    remainingSeconds = 3.8f
                )
            )
            return SimulationResult(
                state = next,
                events = listOf(AudioCue.SFX_UI_SELECT, AudioCue.ESCAPE_MUSIC),
                checkpointToSave = snapshot(next)
            )
        }

        // 3. Iron gate unlock
        val gatePos = current.gatePosition
        if (gatePos != null && !current.gateOpened && playerPos.distanceTo(gatePos) < 98f) {
            val bossAlive = current.guards.any { it.isBoss && it.alive }
            return when {
                bossAlive -> SimulationResult(
                    state = current.copy(
                        dialogue = DialogueCue(
                            speaker = if (isAr) "سجّان السلاسل" else "Warden of Chains",
                            text = if (isAr) "لن تفتح البوابة ما دمت حياً!" else "That gate stays sealed while I stand!",
                            remainingSeconds = 3.0f
                        )
                    ),
                    events = listOf(AudioCue.SFX_UI_SELECT)
                )
                p.hasKey -> {
                    val next = current.copy(
                        gateOpened = true,
                        lockedGateBounds = null,
                        checkpointFlashTimer = 2.2f,
                        objectiveText = WorldBlueprint.prisonObjective(true, true, true, language),
                        dialogue = DialogueCue(
                            speaker = if (isAr) "آدم" else "Adam",
                            text = if (isAr) "انفتحت الأقفال الملكية. خلفها القبو الصامت." else "The royal locks yield. Beyond lies the Quiet Crypt.",
                            remainingSeconds = 3.8f
                        )
                    )
                    SimulationResult(
                        state = next,
                        events = listOf(AudioCue.SFX_SHADOW_MAGIC),
                        checkpointToSave = snapshot(next)
                    )
                }
                else -> SimulationResult(
                    state = current.copy(
                        dialogue = DialogueCue(
                            speaker = if (isAr) "آدم" else "Adam",
                            text = if (isAr) "موصدة بحديد القصر. أحتاج مفتاح السجّان في الرواق الشمالي." else "Locked by royal iron. I need the Warden's Key in the north alcove.",
                            remainingSeconds = 3.2f
                        )
                    ),
                    events = listOf(AudioCue.SFX_UI_SELECT)
                )
            }
        }

        // 4. Crypt seals
        for (seal in current.seals) {
            if (!seal.activated && playerPos.distanceTo(Vec2(seal.x, seal.y)) < 84f) {
                val updatedSeals = current.seals.map { if (it.id == seal.id) it.copy(activated = true) else it }
                val count = updatedSeals.count { it.activated }
                val next = current.copy(
                    seals = updatedSeals,
                    ripples = current.ripples + NoiseRipple(seal.x, seal.y, 24f, 1f, isShadow = true),
                    checkpointFlashTimer = 2.0f,
                    objectiveText = WorldBlueprint.cryptObjective(count, updatedSeals.size, p.hasCloak, language),
                    dialogue = DialogueCue(
                        speaker = seal.name,
                        text = if (count == updatedSeals.size) {
                            if (isAr) "استجابت الأختام الثلاثة. المذبح المركزي يناديك!" else "All three seals yield. The central altar awakens!"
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

        // 5. Shadow Cloak altar reward
        val altar = current.cloakPedestalPosition
        if (altar != null && !p.hasCloak && playerPos.distanceTo(altar) < 96f) {
            val allActivated = current.seals.all { it.activated }
            return if (allActivated) {
                val np = p.copy(hasCloak = true, dashUnlocked = true, energy = p.maxEnergy, health = p.maxHealth)
                val next = current.copy(
                    player = np,
                    screenMode = GameScreenMode.VICTORY,
                    cloakRevealTimer = 2.6f,
                    checkpointFlashTimer = 2.6f,
                    objectiveText = WorldBlueprint.cryptObjective(3, 3, true, language),
                    ripples = current.ripples + NoiseRipple(altar.x, altar.y, 35f, 1f, isShadow = true),
                    dialogue = DialogueCue(
                        speaker = if (isAr) "عباءة الظل" else "Shadow Cloak",
                        text = if (isAr) {
                            "يا وريث الكسوف، الظلام يتذكّر اسمك. استيقظ اندفاع الظل."
                        } else {
                            "Heir of the Eclipse, the darkness remembers your name. Shadow Dash awakened."
                        },
                        remainingSeconds = 5.0f
                    )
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
        if (current.screenMode != GameScreenMode.PLAYING) return SimulationResult(current)
        val p = current.player
        if (p.shadowStrikeCooldown > 0f || p.energy < 30f) return SimulationResult(current)
        val isAr = language == GameLanguage.AR
        val reach = 175f
        var hitAny = false
        var bossJustDefeated = false
        var nextFloatId = current.nextFloatingId
        val newFloats = mutableListOf<FloatingText>()

        val newGuards = current.guards.map { g ->
            if (!g.alive) return@map g
            val dist = Vec2(p.x, p.y).distanceTo(Vec2(g.x, g.y))
            if (dist <= reach) {
                hitAny = true
                val dmg = 62f
                val nh = (g.health - dmg).coerceAtLeast(0f)
                val dead = nh <= 0f
                if (dead && g.isBoss) bossJustDefeated = true
                newFloats += FloatingText(
                    id = nextFloatId++,
                    text = if (isAr) "ضربة ظل ${dmg.toInt()}!" else "SHADOW ${dmg.toInt()}!",
                    x = g.x,
                    y = g.y - 36f,
                    remainingSeconds = 1.0f,
                    isCritical = true
                )
                g.copy(
                    health = nh,
                    alive = !dead,
                    stunnedTimer = if (!g.isBoss) 1.8f else g.stunnedTimer,
                    alertState = if (!g.isBoss) AlertState.STUNNED else g.alertState
                )
            } else g
        }
        val np = p.copy(
            energy = (p.energy - 30f).coerceAtLeast(0f),
            shadowStrikeTimer = 0.24f,
            shadowStrikeCooldown = 4.2f,
            invulnTimer = 0.30f,
            shadowShards = if (hitAny) p.shadowShards + 2 else p.shadowShards,
            gold = if (bossJustDefeated) p.gold + 300 else p.gold,
            level = if (bossJustDefeated) p.level + 1 else p.level
        )
        val events = mutableListOf(AudioCue.SFX_SHADOW_MAGIC)
        if (hitAny) events += AudioCue.SFX_SWORD_HIT
        val nextBossDefeated = current.bossDefeated || bossJustDefeated
        val next = current.copy(
            player = np,
            guards = newGuards,
            bossDefeated = nextBossDefeated,
            bossEncounterActive = if (bossJustDefeated) false else current.bossEncounterActive,
            slashArcs = current.slashArcs + SlashArc(p.x, p.y, p.facingAngle, 1.0f, isHeavy = true),
            ripples = current.ripples + NoiseRipple(p.x, p.y, 26f, 1.0f, isShadow = true),
            floatingTexts = current.floatingTexts + newFloats,
            nextFloatingId = nextFloatId,
            cameraShake = if (hitAny) 0.72f else 0.35f,
            objectiveText = if (current.region == GameRegion.PRISON) {
                WorldBlueprint.prisonObjective(np.hasKey, current.gateOpened, nextBossDefeated, language, np.metalFragmentCollected)
            } else current.objectiveText
        )
        return SimulationResult(next, events, if (bossJustDefeated) snapshot(next) else null)
    }

    fun triggerShadowCloak(current: WorldState, language: GameLanguage = GameLanguage.AR): SimulationResult {
        if (current.screenMode != GameScreenMode.PLAYING) return SimulationResult(current)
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
        if (current.screenMode != GameScreenMode.PLAYING) return SimulationResult(current)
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
        if (current.screenMode != GameScreenMode.PLAYING) return SimulationResult(current)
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
            val bossAlive = state.guards.any { g -> g.isBoss && g.alive }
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

    fun snapshot(state: WorldState): CheckpointData = CheckpointData(
        region = state.region,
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
        level = state.player.level,
        gold = state.player.gold,
        shadowShards = state.player.shadowShards,
        potions = state.player.potions,
        hasSavedProgress = true
    )
}

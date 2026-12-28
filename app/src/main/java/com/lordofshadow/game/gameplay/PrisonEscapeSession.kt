package com.lordofshadow.game.gameplay

import com.lordofshadow.game.MissionLocalization
import com.lordofshadow.game.world.Aabb2D
import com.lordofshadow.game.world.WorldCollision
import com.lordofshadow.game.ai.EnemyPerception
import com.lordofshadow.game.ai.PerceptionInput

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** First playable vertical slice: stealth-based prison escape followed by the Shadow Cloak trial. */
enum class MissionStage {
    FIND_SHARD,
    DISTRACT_GUARD,
    STEAL_KEY,
    UNLOCK_GATE,
    ESCAPE_PRISON,
    FIND_RUNE_SEALS,
    CLAIM_CLOAK,
    COMPLETE
}

enum class GuardState { PATROL, INVESTIGATE, SEARCH, ALERT, KNOCKED_OUT }
enum class WorldArea { PRISON, SHADOW_SANCTUM }
enum class GameEvent { NONE, FOOTSTEP, SCRAP_THROW, KEY_STOLEN, GATE_OPENED, GUARD_ALERT, PLAYER_HIT, GUARD_HIT, CLOAK_REVEAL, ABILITY_CAST }

data class WorldPoint(val x: Float, val z: Float) {
    fun distanceTo(other: WorldPoint): Float = hypot(x - other.x, z - other.z)
}

data class PrisonEscapeSnapshot(
    val player: WorldPoint,
    val guard: WorldPoint,
    val stage: MissionStage,
    val area: WorldArea,
    val guardState: GuardState,
    val awareness: Float,
    val health: Float,
    val shadowEnergy: Float,
    val sneaking: Boolean,
    val hasMetalShard: Boolean,
    val hasGuardKey: Boolean,
    val gateOpen: Boolean,
    val hasShadowCloak: Boolean,
    val runesFound: Int,
    val guardHealth: Float,
    val message: String,
    val event: GameEvent,
    val revision: Long
) {
    val objective: String
        get() = MissionLocalization.objective(stage, "ar")

    fun objectiveFor(languageTag: String): String = MissionLocalization.objective(stage, languageTag)
    fun messageFor(languageTag: String): String = MissionLocalization.message(message, languageTag)
}

class PrisonEscapeSession(savedState: String? = null) {
    private var player = WorldPoint(0.0f, 0.25f)
    private var guard = WorldPoint(0.35f, -5.0f)
    private var stage = MissionStage.FIND_SHARD
    private var area = WorldArea.PRISON
    private var guardState = GuardState.PATROL
    private var guardPatrolDirection = 1f
    private var guardSearchSeconds = 0f
    private var noiseTarget: WorldPoint? = null
    private var awareness = 0f
    private var health = 100f
    private var shadowEnergy = 100f
    private var guardHealth = 100f
    private var sneaking = false
    private var hasMetalShard = false
    private var hasGuardKey = false
    private var gateOpen = false
    private var hasShadowCloak = false
    private val runeLocations = listOf(
        WorldPoint(-1.65f, -3.7f),
        WorldPoint(1.65f, -5.15f),
        WorldPoint(0.0f, -7.15f)
    )
    private val foundRunes = mutableSetOf<Int>()
    private val prisonCollision = WorldCollision(
        listOf(Aabb2D(-2.32f, 0.10f, -1.78f, 0.98f)) // broken cot footprint
    )
    private val sanctumCollision = WorldCollision(
        listOf(
            Aabb2D(-3.82f, -4.25f, -3.18f, -3.55f),
            Aabb2D(3.18f, -4.25f, 3.82f, -3.55f),
            Aabb2D(-3.82f, -7.15f, -3.18f, -6.45f),
            Aabb2D(3.18f, -7.15f, 3.82f, -6.45f)
        )
    )
    private var message = "استيقظ آدم في الزنزانة. لا تثق بصوت الحارس."
    private var event = GameEvent.NONE
    private var revision = 0L
    private var attackCooldown = 0f
    private var dashCooldown = 0f
    private var footstepTimer = 0f
    private var movementNoise = 0f
    private val perception = EnemyPerception(sightRange = 5.1f, hearingRange = 7.0f)

    init {
        if (!savedState.isNullOrBlank() && savedState != "start") restoreState(savedState)
    }

    /** Compact versioned checkpoint stored by DataStore. Numeric fields use Kotlin's locale-neutral representation. */
    fun exportState(): String = listOf(
        "v1", player.x, player.z, guard.x, guard.z, stage.name, area.name, guardState.name,
        awareness, health, shadowEnergy, sneaking, hasMetalShard, hasGuardKey, gateOpen,
        hasShadowCloak, foundRunes.sorted().joinToString(","), guardHealth,
        guardPatrolDirection, guardSearchSeconds,
        noiseTarget?.x ?: "none", noiseTarget?.z ?: "none", attackCooldown, dashCooldown, footstepTimer
    ).joinToString("|")

    private fun restoreState(encoded: String) {
        runCatching {
            val values = encoded.split('|')
            require(values.firstOrNull() == "v1" && values.size >= 25)
            fun floatAt(index: Int, fallback: Float) = values[index].toFloatOrNull() ?: fallback
            fun boolAt(index: Int, fallback: Boolean) = values[index].toBooleanStrictOrNull() ?: fallback
            player = WorldPoint(floatAt(1, player.x), floatAt(2, player.z))
            guard = WorldPoint(floatAt(3, guard.x), floatAt(4, guard.z))
            stage = MissionStage.valueOf(values[5])
            area = WorldArea.valueOf(values[6])
            guardState = GuardState.valueOf(values[7])
            awareness = floatAt(8, awareness).coerceIn(0f, 100f)
            health = floatAt(9, health).coerceIn(0f, 100f)
            shadowEnergy = floatAt(10, shadowEnergy).coerceIn(0f, 100f)
            sneaking = boolAt(11, sneaking)
            hasMetalShard = boolAt(12, hasMetalShard)
            hasGuardKey = boolAt(13, hasGuardKey)
            gateOpen = boolAt(14, gateOpen)
            hasShadowCloak = boolAt(15, hasShadowCloak)
            foundRunes.clear()
            values[16].split(',').mapNotNull { it.toIntOrNull() }.filter { it in 0..2 }.forEach(foundRunes::add)
            guardHealth = floatAt(17, guardHealth).coerceIn(0f, 100f)
            guardPatrolDirection = floatAt(18, guardPatrolDirection)
            guardSearchSeconds = floatAt(19, guardSearchSeconds).coerceAtLeast(0f)
            noiseTarget = if (values[20] == "none" || values[21] == "none") null
                else WorldPoint(floatAt(20, 0f), floatAt(21, 0f))
            attackCooldown = floatAt(22, 0f).coerceAtLeast(0f)
            dashCooldown = floatAt(23, 0f).coerceAtLeast(0f)
            footstepTimer = floatAt(24, 0f).coerceAtLeast(0f)
            message = "تم تحميل نقطة الحفظ. أكمل مهمتك."
        }
    }

    fun snapshot(): PrisonEscapeSnapshot = PrisonEscapeSnapshot(
        player = player,
        guard = guard,
        stage = stage,
        area = area,
        guardState = guardState,
        awareness = awareness,
        health = health,
        shadowEnergy = shadowEnergy,
        sneaking = sneaking,
        hasMetalShard = hasMetalShard,
        hasGuardKey = hasGuardKey,
        gateOpen = gateOpen,
        hasShadowCloak = hasShadowCloak,
        runesFound = foundRunes.size,
        guardHealth = guardHealth,
        message = message,
        event = event,
        revision = revision
    )

    /** Frame-independent movement update. Inputs are normalized in the controller. */
    fun update(moveX: Float, moveZ: Float, deltaSeconds: Float) {
        val dt = deltaSeconds.coerceIn(0f, 0.05f)
        if (dt <= 0f || stage == MissionStage.COMPLETE) return
        event = GameEvent.NONE
        movementNoise = 0f
        attackCooldown = max(0f, attackCooldown - dt)
        dashCooldown = max(0f, dashCooldown - dt)
        shadowEnergy = min(100f, shadowEnergy + 5.5f * dt)

        val magnitude = hypot(moveX, moveZ).coerceAtMost(1f)
        if (magnitude > 0.025f) {
            movementNoise = when {
                sneaking -> 0.18f
                magnitude > 0.75f -> 1.0f
                else -> 0.58f
            }
            val speed = if (sneaking) 1.15f else 2.35f
            val dx = moveX / max(1f, magnitude) * speed * dt
            val dz = moveZ / max(1f, magnitude) * speed * dt
            movePlayer(dx, dz)
            footstepTimer += dt
            val stepInterval = if (sneaking) 0.72f else 0.42f
            if (footstepTimer >= stepInterval) {
                footstepTimer = 0f
                event = GameEvent.FOOTSTEP
                if (area == WorldArea.PRISON && !sneaking && player.distanceTo(guard) < 3.3f && guardState == GuardState.PATROL) {
                    awareness = min(100f, awareness + 5.0f)
                }
            }
            if (!sneaking && magnitude > 0.55f) awareness = min(100f, awareness + 4.5f * dt)
        }

        updateGuard(dt)
        updateDetection(dt)
        updateMissionTriggers()
        revision++
    }

    fun toggleSneak() {
        sneaking = !sneaking
        message = if (sneaking) "انحنى آدم. خطواته أصبحت أقل وضوحاً." else "عاد آدم إلى الوقوف. انتبه لصوت خطواتك."
        revision++
    }

    fun interact() {
        event = GameEvent.NONE
        when (stage) {
            MissionStage.FIND_SHARD -> {
                if (player.distanceTo(WorldPoint(-1.25f, 0.55f)) <= 1.25f) {
                    hasMetalShard = true
                    stage = MissionStage.DISTRACT_GUARD
                    message = "وجدت قطعة حديد من سرير مكسور. يمكن رميها نحو أنبوب الماء لإحداث صوت."
                } else message = "اقترب من الفراش المكسور قرب الجدار الأيسر."
            }
            MissionStage.DISTRACT_GUARD -> {
                message = if (hasMetalShard) "اضغط زر الإلهاء لرمي قطعة الحديد نحو الأنبوب البعيد." else "تحتاج إلى قطعة حديد أولاً."
            }
            MissionStage.STEAL_KEY -> {
                if ((guardState == GuardState.INVESTIGATE || guardState == GuardState.SEARCH) && player.distanceTo(guard) <= 2.55f) {
                    if (sneaking) {
                        hasGuardKey = true
                        stage = MissionStage.UNLOCK_GATE
                        message = "انتزعت المفتاح من حزام الحارس دون أن يلاحظ. عد إلى قفل البوابة."
                        event = GameEvent.KEY_STOLEN
                    } else {
                        awareness = min(100f, awareness + 32f)
                        message = "أنت مكشوف! انحنِ أولاً ثم اقترب من خلف الحارس."
                    }
                } else message = "انتظر حتى يبتعد الحارس عن البوابة ثم اقترب منه بهدوء."
            }
            MissionStage.UNLOCK_GATE -> {
                if (player.distanceTo(WorldPoint(0f, -1.55f)) <= 1.4f) {
                    if (hasGuardKey) {
                        gateOpen = true
                        stage = MissionStage.ESCAPE_PRISON
                        message = "دار المفتاح بصوت معدني. البوابة ارتفعت؛ اعبر الممر نحو فتحة التصريف."
                        event = GameEvent.GATE_OPENED
                    } else message = "القفل يحتاج إلى مفتاح الحارس."
                } else message = "اقترب من قفل البوابة الحديدية."
            }
            MissionStage.ESCAPE_PRISON -> message = "اتبع الممر حتى فتحة التصريف في نهايته."
            MissionStage.FIND_RUNE_SEALS -> interactWithRune()
            MissionStage.CLAIM_CLOAK -> {
                if (player.distanceTo(WorldPoint(0f, -8.35f)) <= 1.7f) {
                    hasShadowCloak = true
                    stage = MissionStage.COMPLETE
                    shadowEnergy = 100f
                    message = "ارتفعت عباءة الظل حول كتفي آدم. همس صوت قديم: الآن فقط بدأت الحقيقة."
                    event = GameEvent.CLOAK_REVEAL
                } else message = "اقترب من مذبح العباءة في نهاية القاعة."
            }
            MissionStage.COMPLETE -> message = "عباءة الظل أصبحت لك. غادرت المقبرة من الممر الشرقي."
        }
        revision++
    }

    fun throwScrap() {
        if (stage != MissionStage.DISTRACT_GUARD || !hasMetalShard) {
            message = "لا توجد قطعة مناسبة لإحداث الإلهاء الآن."
        } else {
            noiseTarget = WorldPoint(1.15f, -3.0f)
            guardState = GuardState.INVESTIGATE
            guardSearchSeconds = 6.5f
            stage = MissionStage.STEAL_KEY
            message = "ارتطمت قطعة الحديد بالأنبوب. تحرك الحارس ليتحقق من الصوت؛ انحنِ واسرق المفتاح."
            event = GameEvent.SCRAP_THROW
        }
        revision++
    }

    fun attack() {
        if (attackCooldown > 0f) return
        attackCooldown = 0.72f
        if (area == WorldArea.PRISON && guardState != GuardState.KNOCKED_OUT && player.distanceTo(guard) <= 2.15f) {
            guardHealth = max(0f, guardHealth - 38f)
            if (guardHealth <= 0f) {
                guardState = GuardState.KNOCKED_OUT
                event = GameEvent.GUARD_HIT
                message = "سقط الحارس فاقداً الوعي. يمكنك أخذ المفتاح دون التسلل."
                if (stage == MissionStage.STEAL_KEY) {
                    hasGuardKey = true
                    stage = MissionStage.UNLOCK_GATE
                }
            } else {
                guardState = GuardState.ALERT
                awareness = 100f
                message = "أصبت الحارس لكنه أطلق الإنذار! استعد للرد."
                event = GameEvent.GUARD_HIT
            }
        } else message = "لا يوجد خصم ضمن مدى السلاح."
        revision++
    }

    fun useShadowDash(directionX: Float = 0f, directionZ: Float = -1f) {
        if (!hasShadowCloak) {
            message = "لم تستيقظ عباءة الظل بعد."
        } else if (dashCooldown > 0f || shadowEnergy < 22f) {
            message = "طاقة الظل غير كافية أو القدرة في فترة إعادة الشحن."
        } else {
            val length = hypot(directionX, directionZ).coerceAtLeast(0.001f)
            val dashDistance = if (area == WorldArea.PRISON) 1.75f else 1.5f
            val candidate = WorldPoint(
                player.x + directionX / length * dashDistance,
                player.z + directionZ / length * dashDistance
            )
            if (isWalkable(candidate)) {
                player = candidate
                shadowEnergy -= 22f
                dashCooldown = 4.2f
                message = "اندفع آدم خلال الظلال تاركاً أثراً أسود خلفه."
                event = GameEvent.ABILITY_CAST
            } else message = "لا يمكن الاندفاع عبر العائق."
        }
        revision++
    }

    private fun movePlayer(dx: Float, dz: Float) {
        val collision = if (area == WorldArea.PRISON) prisonCollision else sanctumCollision
        val bounds = when (area) {
            WorldArea.PRISON -> {
                val maxX = if (gateOpen) 3.0f else 2.05f
                val minZ = if (gateOpen) -13.5f else -1.75f
                WorldPoint(maxX, minZ)
            }
            WorldArea.SHADOW_SANCTUM -> WorldPoint(4.0f, -10.0f)
        }
        val minX = -bounds.x
        val maxX = bounds.x
        val minZ = bounds.z
        val maxZ = if (area == WorldArea.PRISON) 1.5f else 1.5f
        val (nextX, nextZ) = collision.slideMove(player.x, player.z, dx, dz, radius = 0.24f)
        val clampedX = nextX.coerceIn(minX, maxX)
        val clampedZ = nextZ.coerceIn(minZ, maxZ)
        player = WorldPoint(clampedX, clampedZ)
    }

    private fun isWalkable(point: WorldPoint): Boolean {
        return when (area) {
            WorldArea.PRISON -> {
                val maxX = if (gateOpen) 3.0f else 2.05f
                val minZ = if (gateOpen) -13.5f else -1.75f
                point.x in -maxX..maxX && point.z in minZ..1.5f && prisonCollision.isCapsulePositionFree(point.x, point.z, 0.24f)
            }
            WorldArea.SHADOW_SANCTUM -> point.x in -4.0f..4.0f && point.z in -10.0f..1.5f && sanctumCollision.isCapsulePositionFree(point.x, point.z, 0.24f)
        }
    }

    private fun updateGuard(dt: Float) {
        if (area != WorldArea.PRISON || guardState == GuardState.KNOCKED_OUT) return
        when (guardState) {
            GuardState.PATROL -> {
                val targetZ = if (guardPatrolDirection > 0f) -7.4f else -4.8f
                guard = moveTowards(guard, WorldPoint(0.35f, targetZ), 0.72f * dt)
                if (abs(guard.z - targetZ) < 0.12f) guardPatrolDirection *= -1f
            }
            GuardState.INVESTIGATE -> {
                val target = noiseTarget ?: WorldPoint(1.15f, -3f)
                guard = moveTowards(guard, target, 1.4f * dt)
                if (guard.distanceTo(target) < 0.18f) guardState = GuardState.SEARCH
            }
            GuardState.SEARCH -> {
                guardSearchSeconds -= dt
                if (guardSearchSeconds <= 0f) {
                    guardState = GuardState.PATROL
                    noiseTarget = null
                }
            }
            GuardState.ALERT -> {
                guard = moveTowards(guard, player, 1.55f * dt)
                if (guard.distanceTo(player) < 0.8f) {
                    health = max(0f, health - 10f * dt)
                    event = GameEvent.PLAYER_HIT
                    if (health <= 0f) {
                        health = 100f
                        player = if (gateOpen) WorldPoint(0f, -2.7f) else WorldPoint(0f, 0.25f)
                        awareness = 15f
                        guardState = GuardState.SEARCH
                        guardSearchSeconds = 2f
                        message = "أمسك بك الحارس وأعادك إلى نقطة آمنة. حاول التسلل بهدوء."
                    }
                }
            }
            GuardState.KNOCKED_OUT -> Unit
        }
    }

    private fun updateDetection(dt: Float) {
        if (area != WorldArea.PRISON || guardState == GuardState.KNOCKED_OUT) return
        if (guardState == GuardState.INVESTIGATE || guardState == GuardState.SEARCH) {
            awareness = max(0f, awareness - 14f * dt)
            return
        }
        val distance = player.distanceTo(guard)
        val guardFacesPlayerSide = player.z > guard.z - 0.25f
        val perceptionResult = perception.evaluate(
            PerceptionInput(
                distanceMeters = distance,
                playerInForwardArc = guardFacesPlayerSide,
                playerIsSneaking = sneaking,
                noiseLevel = movementNoise,
                visibilityFactor = if (area == WorldArea.PRISON) 0.82f else 1f
            ),
            currentSuspicion = awareness,
            deltaSeconds = dt
        )
        awareness = perceptionResult.suspicion
        if (perceptionResult.heardNoise && guardState == GuardState.PATROL) {
            guardState = GuardState.INVESTIGATE
            noiseTarget = player
            guardSearchSeconds = 3.8f
            message = "توقف الحارس فجأة. سمع حركة في الممر ويحاول تحديد مصدرها."
        }
        if (perceptionResult.canIdentifyPlayer && guardState != GuardState.ALERT) {
            guardState = GuardState.ALERT
            message = "اكتشف الحارس وجودك! اختبئ أو واجهه."
            event = GameEvent.GUARD_ALERT
        }
    }

    private fun updateMissionTriggers() {
        if (area == WorldArea.PRISON && stage == MissionStage.ESCAPE_PRISON && player.z <= -12.65f) {
            area = WorldArea.SHADOW_SANCTUM
            player = WorldPoint(0f, 0.1f)
            guardState = GuardState.KNOCKED_OUT
            stage = MissionStage.FIND_RUNE_SEALS
            message = "خرج آدم من فتحة التصريف إلى مقبرة تحت الأرض. ثلاثة أختام تحرس عباءة الظل."
            event = GameEvent.NONE
        }
    }

    private fun interactWithRune() {
        val nearest = runeLocations.indices
            .filterNot { it in foundRunes }
            .map { it to player.distanceTo(runeLocations[it]) }
            .minByOrNull { it.second }
        if (nearest != null && nearest.second <= 1.25f) {
            foundRunes += nearest.first
            message = when (foundRunes.size) {
                1 -> "استجاب الختم الأول. تذكّر آدم صوت أبيه في قاعة التدريب."
                2 -> "أضاء الختم الثاني. سمعت همس أخيك آزران من خلف الحجر."
                3 -> "اكتملت الأختام الثلاثة. انفتح المذبح وظهرت العباءة."
                else -> "الختم مستقر."
            }
            if (foundRunes.size == 3) stage = MissionStage.CLAIM_CLOAK
        } else {
            message = "ابحث عن الختم المتبقي. الأختام تتوهج قرب الأعمدة الحجرية."
        }
    }

    private fun moveTowards(from: WorldPoint, to: WorldPoint, maxDistance: Float): WorldPoint {
        val dx = to.x - from.x
        val dz = to.z - from.z
        val distance = hypot(dx, dz)
        if (distance <= maxDistance || distance < 0.0001f) return to
        return WorldPoint(from.x + dx / distance * maxDistance, from.z + dz / distance * maxDistance)
    }
}

import com.lordofshadow.game.gameplay.*
import kotlin.math.hypot

private fun moveTo(session: PrisonEscapeSession, target: WorldPoint) {
    val startingArea = session.snapshot().area
    repeat(1800) {
        val state = session.snapshot()
        if (state.area != startingArea) return
        val dx = target.x - state.player.x
        val dz = target.z - state.player.z
        val distance = hypot(dx, dz)
        if (distance <= 0.22f) return
        session.update(dx / distance, dz / distance, 1f / 60f)
    }
    error("Could not reach target $target; current=${session.snapshot().player}")
}

fun main() {
    val session = PrisonEscapeSession()

    moveTo(session, WorldPoint(-1.25f, 0.55f))
    session.interact()
    check(session.snapshot().stage == MissionStage.DISTRACT_GUARD)

    session.throwScrap()
    session.toggleSneak()
    moveTo(session, WorldPoint(0f, -1.45f))
    session.interact()
    check(session.snapshot().hasGuardKey) { "Stealth key pickup failed: ${session.snapshot()}" }

    session.toggleSneak()
    session.interact()
    check(session.snapshot().gateOpen)
    moveTo(session, WorldPoint(0f, -13.0f))
    check(session.snapshot().area == WorldArea.SHADOW_SANCTUM)

    listOf(
        WorldPoint(-1.65f, -3.7f),
        WorldPoint(1.65f, -5.15f),
        WorldPoint(0f, -7.15f)
    ).forEach { rune ->
        moveTo(session, rune)
        session.interact()
    }
    moveTo(session, WorldPoint(0f, -8.35f))
    session.interact()
    check(session.snapshot().stage == MissionStage.COMPLETE)
    check(session.snapshot().hasShadowCloak)

    val restored = PrisonEscapeSession(session.exportState())
    check(restored.snapshot().stage == MissionStage.COMPLETE)
    check(restored.snapshot().hasShadowCloak)
    println("PASS: prison escape -> three seals -> Shadow Cloak -> save/restore")
}

package com.lordofshadow.core.graphics

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import com.lordofshadow.core.common.GraphicsQuality
import com.lordofshadow.game.ai.AlertState
import com.lordofshadow.game.gameplay.BiomePropKind
import com.lordofshadow.game.gameplay.BossAttackPhase
import com.lordofshadow.game.gameplay.EnemyArchetype
import com.lordofshadow.game.gameplay.GameRegion
import com.lordofshadow.game.gameplay.EnemyState
import com.lordofshadow.game.gameplay.PlayerState
import com.lordofshadow.game.gameplay.WorldState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val ObsidianBg = Color(0xFF0E0C12)
private val PrisonFloor = Color(0xFF1F1C24)
private val CryptFloor = Color(0xFF171321)
private val StoneTopPrison = Color(0xFF332E3A)
private val StoneTopCrypt = Color(0xFF282038)
private val StoneEdge = Color(0xFF473F4E)
private val GoldAccent = Color(0xFFC8A66B)
private val GoldBright = Color(0xFFFFD885)
private val WarmTorch = Color(0xFFFFA347)
private val VioletShadow = Color(0xFF9F6CFF)
private val AlertRed = Color(0xFFE04C4C)
private val AlertAmber = Color(0xFFEAB349)

@Composable
fun ShadowWorldCanvas(
    world: WorldState,
    cameraYawOffset: Float,
    quality: GraphicsQuality,
    modifier: Modifier = Modifier
) {
    val floatingPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 26f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            setShadowLayer(6f, 0f, 2f, android.graphics.Color.BLACK)
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val viewW = size.width
        val viewH = size.height
        if (viewW <= 0f || viewH <= 0f) return@Canvas

        drawRect(color = ObsidianBg, size = size)

        val shakeX = if (world.cameraShake > 0f) sin(world.elapsedTime * 58f) * 9f * world.cameraShake else 0f
        val shakeY = if (world.cameraShake > 0f) cos(world.elapsedTime * 64f) * 7f * world.cameraShake else 0f

        val zoom = (minOf(viewW / 920f, viewH / 540f)).coerceIn(0.66f, 1.45f)
        val camX = world.player.x + sin(cameraYawOffset) * 32f
        val camY = world.player.y

        withTransform({
            translate(viewW / 2f + shakeX, viewH / 2f + shakeY)
            scale(zoom, zoom, pivot = Offset.Zero)
            translate(-camX, -camY)
        }) {
            drawFloorTiles(world)
            drawBossArenaMarkings(world)
            drawExitPortal(world)
            drawSeals(world)
            drawEvidenceAndKey(world)
            drawAltar(world)
            drawGuardVisionCones(world)
            drawRipples(world)
            drawWalls(world)
            drawBiomePropsCanvas(world)
            drawLockedGate(world)
            drawDashAfterimages(world)
            drawPlayer(world.player, world.elapsedTime)
            drawSlashArcs(world)
            world.guards.filter { it.alive }.forEach { drawGuardOrBoss(it, world.elapsedTime) }
            drawTorchGlows(world, quality)
            drawAmbientParticles(world, quality)
            drawFloatingTexts(world, floatingPaint)
        }

        val vignetteColor = when (world.region) {
            GameRegion.CRYPT, GameRegion.ROYAL_THRONE, GameRegion.ROYAL_SIEGE -> Color(0xCC0A0614)
            GameRegion.SHROUDED_FOREST -> Color(0xC205120C)
            GameRegion.DROWNED_MINES -> Color(0xC2061016)
            GameRegion.FROST_BRIDGE -> Color(0xB80A1420)
            GameRegion.BLOOD_GATE -> Color(0xC2140608)
            GameRegion.OATH_OF_FLAME -> Color(0xC41A0804)
            GameRegion.ROAD_OF_BANNERS -> Color(0xC00B0E18)
            else -> Color(0xBB09080C)
        }
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(Color.Transparent, vignetteColor),
                center = Offset(viewW / 2f, viewH / 2f),
                radius = maxOf(viewW, viewH) * 0.62f
            ),
            size = size
        )

        if (world.player.parrySuccessFlash > 0f) {
            drawRect(
                color = GoldBright.copy(alpha = (world.player.parrySuccessFlash / 0.45f) * 0.20f),
                size = size
            )
        }

        if (world.cloakRevealTimer > 0f) {
            drawRect(
                color = VioletShadow.copy(alpha = (world.cloakRevealTimer / 2.6f) * 0.30f),
                size = size
            )
        }
    }
}

@Composable
fun ShadowMiniMap(
    world: WorldState,
    cameraYawRadians: Float = 0f,
    modifier: Modifier = Modifier
) {
    val labelPaint = remember {
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textAlign = Paint.Align.CENTER
            textSize = 22f
            color = android.graphics.Color.rgb(236, 204, 128)
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            setShadowLayer(4f, 0f, 1f, android.graphics.Color.BLACK)
        }
    }

    Canvas(
        modifier = modifier
            .size(106.dp)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(Color(0xDD0B0910))
            .border(2.dp, GoldAccent.copy(alpha = 0.85f), androidx.compose.foundation.shape.CircleShape)
    ) {
        val cx = size.width * 0.5f
        val cy = size.height * 0.5f
        val mapScale = 0.14f // local radar magnification around player

        // Inner antique ring
        drawCircle(
            color = GoldAccent.copy(alpha = 0.25f),
            radius = size.minDimension * 0.44f,
            center = Offset(cx, cy),
            style = Stroke(width = 1.5f)
        )

        val px = world.player.x
        val py = world.player.y

        // Walls translated relative to Adam
        for (wall in world.walls) {
            val l = cx + (wall.left - px) * mapScale
            val t = cy + (wall.top - py) * mapScale
            val r = cx + (wall.right - px) * mapScale
            val b = cy + (wall.bottom - py) * mapScale
            drawRect(
                color = Color(0xFF4B4457),
                topLeft = Offset(l, t),
                size = Size((r - l).coerceAtLeast(1.5f), (b - t).coerceAtLeast(1.5f))
            )
        }

        // Gate
        world.lockedGateBounds?.let { g ->
            drawRect(
                color = AlertRed,
                topLeft = Offset(cx + (g.left - px) * mapScale, cy + (g.top - py) * mapScale),
                size = Size(((g.right - g.left) * mapScale).coerceAtLeast(2.5f), (g.bottom - g.top) * mapScale)
            )
        }

        // Key / Fragment / Portal / Seals
        world.metalFragmentPosition?.let {
            drawCircle(Color(0xFFD5DCF0), radius = 3.2f, center = Offset(cx + (it.x - px) * mapScale, cy + (it.y - py) * mapScale))
        }
        world.keyPosition?.let {
            drawCircle(GoldBright, radius = 4.0f, center = Offset(cx + (it.x - px) * mapScale, cy + (it.y - py) * mapScale))
        }
        world.exitPosition?.let {
            drawCircle(VioletShadow, radius = 4.8f, center = Offset(cx + (it.x - px) * mapScale, cy + (it.y - py) * mapScale))
        }
        for (s in world.seals) {
            drawCircle(
                color = if (s.activated) VioletShadow else GoldAccent,
                radius = 3.8f,
                center = Offset(cx + (s.x - px) * mapScale, cy + (s.y - py) * mapScale)
            )
        }

        // Enemies & Warden Boss
        for (g in world.guards) {
            if (!g.alive) continue
            val gx = cx + (g.x - px) * mapScale
            val gy = cy + (g.y - py) * mapScale
            drawCircle(
                color = if (g.isBoss) Color(0xFFFF2442) else AlertRed,
                radius = if (g.isBoss) 5.5f else 3.4f,
                center = Offset(gx, gy)
            )
        }

        // Player golden directional arrow at radar center
        val facingDeg = (world.player.facingAngle * 180f / PI).toFloat() + 90f
        rotate(degrees = facingDeg, pivot = Offset(cx, cy)) {
            val arrow = Path().apply {
                moveTo(cx, cy - 8f)
                lineTo(cx + 5.5f, cy + 6f)
                lineTo(cx, cy + 3f)
                lineTo(cx - 5.5f, cy + 6f)
                close()
            }
            drawPath(arrow, color = GoldBright)
        }

        // N compass indicator
        val nAngle = -cameraYawRadians - (PI * 0.5).toFloat()
        val nx = cx + cos(nAngle) * (size.minDimension * 0.39f)
        val ny = cy + sin(nAngle) * (size.minDimension * 0.39f) + 7f
        drawIntoCanvas { canvas ->
            canvas.nativeCanvas.drawText("N", nx, ny, labelPaint)
        }
    }
}

private fun DrawScope.drawFloorTiles(world: WorldState) {
    val w = world.region.worldWidth
    val h = world.region.worldHeight
    val base = when (world.region) {
        GameRegion.CRYPT -> CryptFloor
        GameRegion.CITY_OF_ASH -> Color(0xFF1D1A1E)
        GameRegion.BLOOD_GATE -> Color(0xFF231618)
        GameRegion.SHROUDED_FOREST -> Color(0xFF121F18)
        GameRegion.DROWNED_MINES -> Color(0xFF132028)
        GameRegion.FROST_BRIDGE -> Color(0xFF1E2D3B)
        GameRegion.OATH_OF_FLAME -> Color(0xFF241410)
        GameRegion.ROAD_OF_BANNERS -> Color(0xFF1B1F29)
        GameRegion.ROYAL_SIEGE -> Color(0xFF1F1C2A)
        GameRegion.ROYAL_THRONE -> Color(0xFF1B1626)
        GameRegion.PRISON -> PrisonFloor
    }
    drawRect(color = base, topLeft = Offset.Zero, size = Size(w, h))

    val tileSize = 64f
    val seamColor = when (world.region) {
        GameRegion.CRYPT, GameRegion.ROYAL_THRONE, GameRegion.ROYAL_SIEGE -> Color(0xFF231C33)
        GameRegion.SHROUDED_FOREST -> Color(0xFF1B2E24)
        GameRegion.FROST_BRIDGE -> Color(0xFF2A3E52)
        GameRegion.DROWNED_MINES -> Color(0xFF1B2E38)
        GameRegion.BLOOD_GATE -> Color(0xFF311E22)
        GameRegion.OATH_OF_FLAME -> Color(0xFF3A1E14)
        GameRegion.ROAD_OF_BANNERS -> Color(0xFF252B3A)
        else -> Color(0xFF28232E)
    }
    var x = 0f
    while (x <= w) {
        drawLine(seamColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1.6f)
        x += tileSize
    }
    var y = 0f
    while (y <= h) {
        drawLine(seamColor, Offset(0f, y), Offset(w, y), strokeWidth = 1.6f)
        y += tileSize
    }

    if (world.region == GameRegion.CRYPT) {
        drawRect(
            color = GoldAccent.copy(alpha = 0.08f),
            topLeft = Offset(120f, 395f),
            size = Size(1080f, 70f)
        )
        drawCircle(
            color = VioletShadow.copy(alpha = 0.16f),
            radius = 132f,
            center = Offset(660f, 430f),
            style = Stroke(width = 3f)
        )
    }
}

private fun DrawScope.drawBossArenaMarkings(world: WorldState) {
    if (world.region != GameRegion.PRISON) return
    val cx = 975f
    val cy = 435f
    val active = world.bossEncounterActive && !world.bossDefeated
    drawCircle(
        color = (if (active) AlertRed else GoldAccent).copy(alpha = if (active) 0.20f else 0.09f),
        radius = 148f,
        center = Offset(cx, cy),
        style = Stroke(width = 3.2f)
    )
    drawCircle(
        color = (if (active) AlertRed else GoldAccent).copy(alpha = 0.08f),
        radius = 96f,
        center = Offset(cx, cy),
        style = Stroke(width = 1.6f)
    )
}

private fun DrawScope.drawWalls(world: WorldState) {
    val topColor = when (world.region) {
        GameRegion.CRYPT, GameRegion.ROYAL_THRONE, GameRegion.ROYAL_SIEGE -> StoneTopCrypt
        GameRegion.SHROUDED_FOREST -> Color(0xFF1F362B)
        GameRegion.FROST_BRIDGE -> Color(0xFF3E5B75)
        GameRegion.DROWNED_MINES -> Color(0xFF243947)
        GameRegion.BLOOD_GATE -> Color(0xFF42272C)
        GameRegion.OATH_OF_FLAME -> Color(0xFF4A251B)
        GameRegion.ROAD_OF_BANNERS -> Color(0xFF32394A)
        else -> StoneTopPrison
    }
    for (wall in world.walls) {
        val width = wall.right - wall.left
        val height = wall.bottom - wall.top
        drawRect(
            color = Color.Black.copy(alpha = 0.55f),
            topLeft = Offset(wall.left + 8f, wall.top + 12f),
            size = Size(width, height)
        )
        drawRect(
            color = topColor.copy(alpha = 0.88f),
            topLeft = Offset(wall.left, wall.top),
            size = Size(width, height)
        )
        drawRect(
            color = StoneEdge.copy(alpha = 0.48f),
            topLeft = Offset(wall.left + 3f, wall.top + 3f),
            size = Size((width - 6f).coerceAtLeast(2f), (height - 6f).coerceAtLeast(2f)),
            style = Stroke(width = 2.2f)
        )
    }
}

private fun DrawScope.drawBiomePropsCanvas(world: WorldState) {
    for (prop in world.biomeProps) {
        val s = prop.scale
        when (prop.kind) {
            BiomePropKind.TREE -> {
                drawCircle(Color.Black.copy(alpha = 0.4f), radius = 34f * s, center = Offset(prop.x + 6f, prop.y + 8f))
                drawCircle(Color(0xFF163D28), radius = 32f * s, center = Offset(prop.x, prop.y))
                drawCircle(Color(0xFF235A3B), radius = 21f * s, center = Offset(prop.x - 4f, prop.y - 4f))
            }
            BiomePropKind.WATER_POOL -> {
                drawOval(Color(0x99164E63), topLeft = Offset(prop.x - 46f * s, prop.y - 34f * s), size = Size(92f * s, 68f * s))
                drawOval(Color(0x5538BDF8), topLeft = Offset(prop.x - 36f * s, prop.y - 24f * s), size = Size(72f * s, 48f * s), style = Stroke(2f))
            }
            BiomePropKind.CRYSTAL -> {
                drawCircle(Color(0x5538BDF8), radius = 24f * s, center = Offset(prop.x, prop.y))
                drawCircle(Color(0xFF7DD3FC), radius = 10f * s, center = Offset(prop.x, prop.y))
            }
            BiomePropKind.ICE_SPIRE -> {
                drawCircle(Color(0x55BAE6FD), radius = 28f * s, center = Offset(prop.x, prop.y))
                drawRect(Color(0xCCE0F2FE), topLeft = Offset(prop.x - 10f * s, prop.y - 10f * s), size = Size(20f * s, 20f * s))
            }
            BiomePropKind.BANNER -> {
                drawRect(Color(0xFF8C1D28), topLeft = Offset(prop.x - 10f * s, prop.y - 18f * s), size = Size(20f * s, 36f * s))
                drawRect(GoldAccent, topLeft = Offset(prop.x - 10f * s, prop.y - 18f * s), size = Size(20f * s, 4f * s))
            }
            BiomePropKind.RUIN_PILLAR -> {
                drawCircle(Color(0xFF474454), radius = 18f * s, center = Offset(prop.x, prop.y))
                drawCircle(StoneEdge, radius = 14f * s, center = Offset(prop.x, prop.y), style = Stroke(2f))
            }
            BiomePropKind.BRAZIER_STATUE -> {
                drawCircle(Color(0x55FFA347), radius = 26f * s, center = Offset(prop.x, prop.y))
                drawCircle(Color(0xFF524A5C), radius = 14f * s, center = Offset(prop.x, prop.y))
                drawCircle(WarmTorch, radius = 7f * s, center = Offset(prop.x, prop.y))
            }
            BiomePropKind.LAVA_POOL -> {
                drawOval(Color(0xAA9A1F0A), topLeft = Offset(prop.x - 46f * s, prop.y - 34f * s), size = Size(92f * s, 68f * s))
                drawOval(Color(0xCCFB923C), topLeft = Offset(prop.x - 32f * s, prop.y - 22f * s), size = Size(64f * s, 44f * s))
                drawOval(Color(0xBBFEF08A), topLeft = Offset(prop.x - 16f * s, prop.y - 11f * s), size = Size(32f * s, 22f * s))
            }
            BiomePropKind.ASH_TREE -> {
                drawCircle(Color.Black.copy(alpha = 0.4f), radius = 28f * s, center = Offset(prop.x + 5f, prop.y + 6f))
                drawCircle(Color(0xFF271F1E), radius = 22f * s, center = Offset(prop.x, prop.y))
                drawCircle(Color(0xFFF97316).copy(alpha = 0.65f), radius = 7f * s, center = Offset(prop.x - 4f, prop.y - 3f))
            }
            BiomePropKind.FOUNTAIN -> {
                val pulse = 0.5f + 0.5f * kotlin.math.sin(world.elapsedTime * 3.8f + prop.x * 0.05f)
                drawCircle(Color.Black.copy(alpha = 0.35f), radius = 42f * s, center = Offset(prop.x + 4f, prop.y + 6f))
                drawCircle(Color(0xFF474454), radius = 38f * s, center = Offset(prop.x, prop.y))
                drawCircle(Color(0xCC0E7490), radius = 30f * s, center = Offset(prop.x, prop.y))
                drawCircle(
                    Color(0x997DD3FC),
                    radius = (14f + 10f * pulse) * s,
                    center = Offset(prop.x, prop.y),
                    style = Stroke(width = 2.2f)
                )
                drawCircle(Color(0xFF6B6573), radius = 9f * s, center = Offset(prop.x, prop.y))
                drawCircle(Color(0xFFE0F2FE).copy(alpha = 0.78f + 0.2f * pulse), radius = 4.5f * s, center = Offset(prop.x, prop.y))
            }
        }
    }
}

private fun DrawScope.drawLockedGate(world: WorldState) {
    val gate = world.lockedGateBounds ?: return
    val w = gate.right - gate.left
    val h = gate.bottom - gate.top
    drawRect(color = Color(0xFF141118), topLeft = Offset(gate.left, gate.top), size = Size(w, h))
    val bars = 6
    val step = h / (bars + 1)
    for (i in 1..bars) {
        val by = gate.top + i * step
        drawLine(Color(0xFF6B6573), Offset(gate.left + 4f, by), Offset(gate.right - 4f, by), strokeWidth = 5f)
    }
    val bossAlive = when (world.region) {
        GameRegion.BLOOD_GATE -> world.guards.any { it.alive && it.id == "boss_royal_general" }
        else -> world.guards.any { it.isBoss && it.alive }
    }
    val lockColor = when {
        bossAlive -> AlertRed
        world.player.hasKey -> GoldAccent
        else -> AlertRed.copy(alpha = 0.78f)
    }
    drawCircle(
        color = lockColor.copy(alpha = 0.35f),
        radius = 22f + sin(world.elapsedTime * 3.5f) * 3f,
        center = Offset(gate.left + w / 2f, gate.top + h / 2f)
    )
    drawCircle(lockColor, radius = 9f, center = Offset(gate.left + w / 2f, gate.top + h / 2f))
}

private fun DrawScope.drawExitPortal(world: WorldState) {
    val exit = world.exitPosition ?: return
    val pulse = sin(world.elapsedTime * 3f) * 8f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(VioletShadow.copy(alpha = if (world.gateOpened) 0.58f else 0.18f), Color.Transparent),
            center = Offset(exit.x, exit.y),
            radius = 80f + pulse
        ),
        radius = 80f + pulse,
        center = Offset(exit.x, exit.y)
    )
    drawCircle(
        color = if (world.gateOpened) GoldAccent else VioletShadow.copy(alpha = 0.45f),
        radius = 30f,
        center = Offset(exit.x, exit.y),
        style = Stroke(width = 3f)
    )
}

private fun DrawScope.drawEvidenceAndKey(world: WorldState) {
    world.evidencePosition?.let { ev ->
        val alpha = if (world.evidenceRead) 0.35f else 1f
        val bob = sin(world.elapsedTime * 2.8f) * 2.5f
        drawCircle(GoldAccent.copy(alpha = 0.22f * alpha), radius = 24f, center = Offset(ev.x, ev.y + bob))
        drawRoundRect(
            color = Color(0xFFD6BE8F).copy(alpha = alpha),
            topLeft = Offset(ev.x - 10f, ev.y - 12f + bob),
            size = Size(20f, 24f),
            cornerRadius = CornerRadius(3f, 3f)
        )
        drawLine(Color(0xFF422F1C).copy(alpha = alpha), Offset(ev.x - 6f, ev.y - 4f + bob), Offset(ev.x + 6f, ev.y - 4f + bob), strokeWidth = 2f)
        drawLine(Color(0xFF422F1C).copy(alpha = alpha), Offset(ev.x - 6f, ev.y + 3f + bob), Offset(ev.x + 4f, ev.y + 3f + bob), strokeWidth = 2f)
    }

    world.keyPosition?.let { k ->
        val pulse = sin(world.elapsedTime * 4f) * 5f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(GoldAccent.copy(alpha = 0.58f), Color.Transparent),
                center = Offset(k.x, k.y),
                radius = 46f + pulse
            ),
            radius = 46f + pulse,
            center = Offset(k.x, k.y)
        )
        drawCircle(GoldAccent, radius = 9f, center = Offset(k.x - 6f, k.y), style = Stroke(width = 3.5f))
        drawLine(GoldAccent, Offset(k.x + 2f, k.y), Offset(k.x + 18f, k.y), strokeWidth = 3.5f, cap = StrokeCap.Round)
        drawLine(GoldAccent, Offset(k.x + 14f, k.y), Offset(k.x + 14f, k.y + 7f), strokeWidth = 3f)
    }
}

private fun DrawScope.drawSeals(world: WorldState) {
    for (seal in world.seals) {
        val activeColor = if (seal.activated) VioletShadow else GoldAccent.copy(alpha = 0.7f)
        val pulse = sin(world.elapsedTime * 3.2f) * 6f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(activeColor.copy(alpha = if (seal.activated) 0.55f else 0.26f), Color.Transparent),
                center = Offset(seal.x, seal.y),
                radius = 60f + pulse
            ),
            radius = 60f + pulse,
            center = Offset(seal.x, seal.y)
        )
        drawCircle(activeColor, radius = 28f, center = Offset(seal.x, seal.y), style = Stroke(width = if (seal.activated) 4f else 2.5f))
        rotate(world.elapsedTime * (if (seal.activated) 38f else 12f), pivot = Offset(seal.x, seal.y)) {
            drawRect(activeColor, Offset(seal.x - 14f, seal.y - 14f), Size(28f, 28f), style = Stroke(width = 2.4f))
        }
        drawCircle(activeColor, radius = 6f, center = Offset(seal.x, seal.y))
    }
}

private fun DrawScope.drawAltar(world: WorldState) {
    val altar = world.cloakPedestalPosition ?: return
    val ready = world.seals.all { it.activated }
    val glowColor = when {
        world.player.hasCloak -> GoldAccent
        ready -> VioletShadow
        else -> Color(0xFF5D5370)
    }
    val pulse = sin(world.elapsedTime * 2.8f) * 10f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(glowColor.copy(alpha = if (ready) 0.65f else 0.28f), Color.Transparent),
            center = Offset(altar.x, altar.y),
            radius = 98f + pulse
        ),
        radius = 98f + pulse,
        center = Offset(altar.x, altar.y)
    )
    drawCircle(Color(0xFF1D1829), radius = 38f, center = Offset(altar.x, altar.y))
    drawCircle(glowColor, radius = 38f, center = Offset(altar.x, altar.y), style = Stroke(width = 3.5f))
    if (!world.player.hasCloak) {
        val path = Path().apply {
            moveTo(altar.x, altar.y - 22f)
            lineTo(altar.x + 17f, altar.y + 10f)
            lineTo(altar.x, altar.y + 22f)
            lineTo(altar.x - 17f, altar.y + 10f)
            close()
        }
        drawPath(path, color = if (ready) VioletShadow else Color(0xFF3E354D))
        drawPath(path, color = GoldAccent.copy(alpha = 0.7f), style = Stroke(width = 1.6f))
    }
}

private fun DrawScope.drawGuardVisionCones(world: WorldState) {
    for (g in world.guards) {
        if (!g.alive || g.alertState == AlertState.STUNNED || g.isBoss) continue
        val coneColor = when (g.alertState) {
            AlertState.CHASING -> AlertRed
            AlertState.SUSPICIOUS, AlertState.INVESTIGATING -> AlertAmber
            else -> WarmTorch
        }
        val range = 220f
        val halfFov = 0.52f
        val path = Path().apply {
            moveTo(g.x, g.y)
            val steps = 14
            for (i in 0..steps) {
                val a = g.facingAngle - halfFov + (halfFov * 2f) * (i.toFloat() / steps)
                lineTo(g.x + cos(a) * range, g.y + sin(a) * range)
            }
            close()
        }
        drawPath(
            path = path,
            brush = Brush.radialGradient(
                colors = listOf(coneColor.copy(alpha = if (g.alertState == AlertState.CHASING) 0.36f else 0.22f), Color.Transparent),
                center = Offset(g.x, g.y),
                radius = range
            )
        )
    }
}

private fun DrawScope.drawRipples(world: WorldState) {
    for (r in world.ripples) {
        val color = when {
            r.isDanger -> AlertRed
            r.isShadow -> VioletShadow
            else -> GoldAccent
        }
        drawCircle(
            color = color.copy(alpha = r.alpha.coerceIn(0f, 1f)),
            radius = r.radius,
            center = Offset(r.x, r.y),
            style = Stroke(width = if (r.isDanger || r.isShadow) 5f else 2.5f)
        )
    }
}

private fun DrawScope.drawDashAfterimages(world: WorldState) {
    for (img in world.afterimages) {
        drawCircle(
            color = (if (img.isShadow) VioletShadow else GoldAccent).copy(alpha = img.alpha * 0.52f),
            radius = 20f,
            center = Offset(img.x, img.y)
        )
    }
}

private fun DrawScope.drawPlayer(player: PlayerState, time: Float) {
    val cx = player.x
    val cy = player.y
    val scale = if (player.isCrouching) 0.84f else 1.0f

    if (player.hasCloak) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(VioletShadow.copy(alpha = 0.45f), Color.Transparent),
                center = Offset(cx, cy),
                radius = 48f
            ),
            radius = 48f,
            center = Offset(cx, cy)
        )
    }

    // Active Parry Ward ring
    if (player.parryTimer > 0f) {
        drawCircle(
            color = GoldBright.copy(alpha = 0.85f),
            radius = 30f + sin(time * 24f) * 2f,
            center = Offset(cx, cy),
            style = Stroke(width = 4f)
        )
    }

    drawCircle(Color.Black.copy(alpha = 0.55f), radius = 20f * scale, center = Offset(cx + 3f, cy + 7f))

    rotate(degrees = (player.facingAngle * 180f / PI).toFloat(), pivot = Offset(cx, cy)) {
        val wave = sin(time * 6f) * 3.5f
        val cloakPath = Path().apply {
            moveTo(cx + 6f * scale, cy)
            lineTo(cx - 24f * scale, cy - 14f * scale + wave)
            lineTo(cx - 19f * scale, cy)
            lineTo(cx - 24f * scale, cy + 14f * scale + wave)
            close()
        }
        drawPath(cloakPath, color = if (player.hasCloak) Color(0xFF3E236B) else Color(0xFF282330))
        drawOval(
            color = if (player.invulnTimer > 0f) Color.White else Color(0xFF17151B),
            topLeft = Offset(cx - 12f * scale, cy - 15f * scale),
            size = Size(24f * scale, 30f * scale)
        )
        drawCircle(
            color = if (player.hasCloak) GoldAccent else Color(0xFF8C7754),
            radius = 9.5f * scale,
            center = Offset(cx + 2f * scale, cy)
        )
        drawCircle(Color(0xFF17151B), radius = 6.5f * scale, center = Offset(cx + 4f * scale, cy))
        drawLine(
            color = if (player.hasCloak) VioletShadow else Color(0xFFC9CDD6),
            start = Offset(cx + 4f * scale, cy + 12f * scale),
            end = Offset(cx + 25f * scale, cy + 14f * scale),
            strokeWidth = 3.2f,
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawSlashArcs(world: WorldState) {
    for (s in world.slashArcs) {
        val deg = (s.angle * 180f / PI).toFloat()
        val color = when {
            s.isParry -> GoldBright
            s.isHeavy -> AlertAmber
            world.player.hasCloak -> VioletShadow
            else -> GoldAccent
        }
        val radius = if (s.isHeavy) 74f else if (s.isParry) 42f else 58f
        drawArc(
            color = color.copy(alpha = s.alpha),
            startAngle = deg - (if (s.isHeavy) 70f else 55f),
            sweepAngle = if (s.isHeavy) 140f else 110f,
            useCenter = false,
            topLeft = Offset(s.x - radius, s.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = (if (s.isHeavy) 11f else 8f) * s.alpha + 2f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawGuardOrBoss(g: EnemyState, time: Float) {
    if (g.isBoss) {
        // Boss attack telegraph rings/arcs
        when (g.bossPhase) {
            BossAttackPhase.TELEGRAPH_CLEAVE -> {
                val deg = (g.facingAngle * 180f / PI).toFloat()
                drawArc(
                    color = AlertRed.copy(alpha = 0.65f + sin(time * 24f) * 0.25f),
                    startAngle = deg - 65f,
                    sweepAngle = 130f,
                    useCenter = true,
                    topLeft = Offset(g.x - 102f, g.y - 102f),
                    size = Size(204f, 204f)
                )
            }
            BossAttackPhase.TELEGRAPH_SLAM -> {
                drawCircle(
                    color = AlertRed.copy(alpha = 0.32f + sin(time * 28f) * 0.14f),
                    radius = 136f,
                    center = Offset(g.x, g.y)
                )
                drawCircle(
                    color = AlertRed,
                    radius = 136f,
                    center = Offset(g.x, g.y),
                    style = Stroke(width = 4f)
                )
            }
            else -> Unit
        }

        // Phase 2 fiery/violet shadow aura
        if (g.bossPhaseTwo) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(AlertRed.copy(alpha = 0.42f), Color.Transparent),
                    center = Offset(g.x, g.y),
                    radius = 66f
                ),
                radius = 66f,
                center = Offset(g.x, g.y)
            )
        }

        // Rotating sealed chains ring
        rotate(time * (if (g.bossPhaseTwo) 95f else 48f), pivot = Offset(g.x, g.y)) {
            drawCircle(
                color = if (g.stunnedTimer > 0f) VioletShadow else GoldAccent.copy(alpha = 0.72f),
                radius = 36f,
                center = Offset(g.x, g.y),
                style = Stroke(width = 2.6f)
            )
        }

        drawCircle(Color.Black.copy(alpha = 0.65f), radius = 29f, center = Offset(g.x + 4f, g.y + 8f))
        rotate((g.facingAngle * 180f / PI).toFloat(), pivot = Offset(g.x, g.y)) {
            drawOval(
                color = if (g.stunnedTimer > 0f) Color(0xFF473D54) else Color(0xFF3E1922),
                topLeft = Offset(g.x - 22f, g.y - 24f),
                size = Size(44f, 48f)
            )
            // Crowned helm
            drawCircle(Color(0xFFC8A66B), radius = 12f, center = Offset(g.x + 4f, g.y))
            drawCircle(Color(0xFF17151B), radius = 8f, center = Offset(g.x + 6f, g.y))
            // Massive chain greataxe
            drawLine(Color(0xFFA098A8), Offset(g.x - 10f, g.y + 22f), Offset(g.x + 46f, g.y + 22f), strokeWidth = 5f)
            drawCircle(AlertRed, radius = 9f, center = Offset(g.x + 42f, g.y + 22f))
        }
        return
    }

    // Normal guard telegraph warning ring
    if (g.telegraphTimer > 0f) {
        drawCircle(
            color = AlertRed.copy(alpha = 0.65f),
            radius = 32f,
            center = Offset(g.x, g.y),
            style = Stroke(width = 3.5f)
        )
    }

    drawCircle(Color.Black.copy(alpha = 0.55f), radius = 21f, center = Offset(g.x + 3f, g.y + 7f))
    val bodyColor = when {
        g.alertState == AlertState.CHASING -> Color(0xFF6B1E24)
        g.alertState == AlertState.STUNNED -> Color(0xFF3E3B42)
        g.archetype == EnemyArchetype.SHADOW_BEAST -> Color(0xFF231630)
        g.archetype == EnemyArchetype.STONE_GOLEM -> Color(0xFF4F544C)
        g.archetype == EnemyArchetype.FROST_KNIGHT -> Color(0xFF2C5378)
        g.archetype == EnemyArchetype.ARCHER -> Color(0xFF274A33)
        g.archetype == EnemyArchetype.ELITE_GUARD -> Color(0xFF5D2129)
        g.archetype == EnemyArchetype.UNDEAD_SENTINEL -> Color(0xFF2A4A52)
        else -> Color(0xFF473A32)
    }
    val sc = g.archetype.visualScale
    rotate((g.facingAngle * 180f / PI).toFloat(), pivot = Offset(g.x, g.y)) {
        drawOval(bodyColor, Offset(g.x - 14f * sc, g.y - 16f * sc), Size(28f * sc, 32f * sc))
        drawCircle(Color(0xFF9C95A1), radius = 9f * sc, center = Offset(g.x + 2f, g.y))
        drawLine(Color(0xFF8C7B65), Offset(g.x - 8f, g.y + 15f * sc), Offset(g.x + 28f * sc, g.y + 15f * sc), strokeWidth = 3f)
        drawCircle(WarmTorch.copy(alpha = 0.85f), radius = 5f + sin(time * 8f) * 0.8f, center = Offset(g.x + 18f, g.y - 12f))
    }

    if (g.alertState != AlertState.PATROL) {
        val badgeColor = when (g.alertState) {
            AlertState.CHASING -> AlertRed
            AlertState.STUNNED -> VioletShadow
            else -> AlertAmber
        }
        drawCircle(badgeColor, radius = 6f, center = Offset(g.x, g.y - 30f))
    }

    if (g.health < g.maxHealth) {
        val bw = 38f
        val ratio = (g.health / g.maxHealth).coerceIn(0f, 1f)
        drawRect(Color.Black.copy(alpha = 0.7f), Offset(g.x - bw / 2f, g.y - 42f), Size(bw, 5f))
        drawRect(AlertRed, Offset(g.x - bw / 2f, g.y - 42f), Size(bw * ratio, 5f))
    }
}

private fun DrawScope.drawTorchGlows(world: WorldState, quality: GraphicsQuality) {
    val layers = quality.fogLayers
    for (t in world.torches) {
        val flicker = 1f + sin(world.elapsedTime * 6.5f + t.phase) * 0.08f
        val r = t.radius * flicker
        val color = if (t.isViolet) VioletShadow else WarmTorch
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(color.copy(alpha = if (layers >= 3) 0.24f else 0.16f), Color.Transparent),
                center = Offset(t.x, t.y),
                radius = r
            ),
            radius = r,
            center = Offset(t.x, t.y)
        )
        drawCircle(color, radius = 5.5f, center = Offset(t.x, t.y))
    }
}

private fun DrawScope.drawAmbientParticles(world: WorldState, quality: GraphicsQuality) {
    val count = (32 * quality.particleScale).toInt().coerceAtLeast(8)
    val w = world.region.worldWidth
    val h = world.region.worldHeight
    val isFloating = world.region in setOf(GameRegion.CRYPT, GameRegion.SHROUDED_FOREST, GameRegion.ROYAL_THRONE, GameRegion.OATH_OF_FLAME)
    val isSnow = world.region == GameRegion.FROST_BRIDGE
    val pColor = when (world.region) {
        GameRegion.CRYPT, GameRegion.ROYAL_THRONE, GameRegion.ROYAL_SIEGE -> VioletShadow.copy(alpha = 0.45f)
        GameRegion.SHROUDED_FOREST -> Color(0xFF6EE7B7).copy(alpha = 0.42f)
        GameRegion.FROST_BRIDGE -> Color(0xFFE0F2FE).copy(alpha = 0.58f)
        GameRegion.OATH_OF_FLAME -> Color(0xFFFB923C).copy(alpha = 0.56f)
        GameRegion.ROAD_OF_BANNERS -> Color(0xFFFDE68A).copy(alpha = 0.36f)
        GameRegion.BLOOD_GATE -> Color(0xFFFCA5A5).copy(alpha = 0.36f)
        else -> Color(0xFFB6C2D9).copy(alpha = 0.34f)
    }
    for (i in 0 until count) {
        val seed = i * 173.3f
        val px = ((seed * 3.1f + world.elapsedTime * (22f + i % 15)) % w)
        val vy = when {
            isFloating -> -14f
            isSnow -> 42f
            else -> 92f
        }
        val py = ((seed * 1.7f + world.elapsedTime * vy) % h + h) % h
        if (isFloating || isSnow) {
            drawCircle(pColor, radius = if (isSnow) 3.0f else 2.6f, center = Offset(px, py))
        } else {
            drawLine(pColor, Offset(px, py), Offset(px - 3f, py + 13f), strokeWidth = 1.4f)
        }
    }
}

private fun DrawScope.drawFloatingTexts(world: WorldState, paint: Paint) {
    drawIntoCanvas { canvas ->
        for (ft in world.floatingTexts) {
            val alpha = (ft.remainingSeconds * 255f).toInt().coerceIn(0, 255)
            paint.color = when {
                ft.isParry -> android.graphics.Color.argb(alpha, 255, 218, 120)
                ft.isCritical -> android.graphics.Color.argb(alpha, 255, 108, 92)
                ft.isHeal -> android.graphics.Color.argb(alpha, 140, 235, 175)
                else -> android.graphics.Color.argb(alpha, 245, 238, 224)
            }
            paint.textSize = if (ft.isParry || ft.isCritical) 30f else 24f
            canvas.nativeCanvas.drawText(ft.text, ft.x, ft.y, paint)
        }
    }
}

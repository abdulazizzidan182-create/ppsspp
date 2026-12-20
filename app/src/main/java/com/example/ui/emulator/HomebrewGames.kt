package com.example.ui.emulator

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

interface HomebrewEngine {
    val score: Int
    val level: Int
    val isGameOver: Boolean
    val statusLabel: String

    fun reset()
    fun step(dt: Float, input: PspInputState, onSfx: (Double) -> Unit)
    fun draw(scope: DrawScope, accent: Color, gold: Color)
    fun serializeState(): String
    fun restoreState(json: String): Boolean
}

// -----------------------------------------------------------------------------
// 1. VECTOR BREAKOUT (HBR-00101)
// -----------------------------------------------------------------------------
class VectorBreakoutEngine : HomebrewEngine {
    private data class Brick(val x: Float, val y: Float, val w: Float, val h: Float, val hp: Int, val colorIdx: Int)
    private data class Spark(var x: Float, var y: Float, var vx: Float, var vy: Float, var life: Float, val color: Color)

    override var score: Int = 0
        private set
    override var level: Int = 1
        private set
    override var isGameOver: Boolean = false
        private set
    override val statusLabel: String
        get() = if (isGameOver) "GAME OVER • Press X" else "LV $level • LIVES $lives"

    private var lives = 3
    private var paddleX = 0.5f
    private val paddleW = 0.22f
    private var ballX = 0.5f
    private var ballY = 0.72f
    private var ballVx = 0.38f
    private var ballVy = -0.52f
    private var ballLaunched = true
    private val bricks = mutableListOf<Brick>()
    private val sparks = mutableListOf<Spark>()
    private var prevAction = false

    private val brickColors = listOf(
        Color(0xFF38BDF8),
        Color(0xFFFBBF24),
        Color(0xFF34D399),
        Color(0xFFFB7185),
        Color(0xFFC084FC)
    )

    init {
        buildBricks(1)
    }

    private fun buildBricks(lvl: Int) {
        bricks.clear()
        val rows = (3 + lvl).coerceAtMost(6)
        val cols = 8
        val padX = 0.04f
        val gap = 0.012f
        val bw = (1f - padX * 2 - gap * (cols - 1)) / cols
        val bh = 0.048f
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val hp = if (r == 0 && lvl >= 2) 2 else 1
                bricks.add(Brick(padX + c * (bw + gap), 0.14f + r * (bh + gap), bw, bh, hp, (r + lvl) % brickColors.size))
            }
        }
    }

    override fun reset() {
        score = 0
        level = 1
        lives = 3
        isGameOver = false
        paddleX = 0.5f
        resetBall()
        sparks.clear()
        buildBricks(1)
    }

    private fun resetBall() {
        ballX = paddleX
        ballY = 0.79f
        ballVx = (if (Random.nextBoolean()) 1f else -1f) * (0.34f + level * 0.03f)
        ballVy = -(0.50f + level * 0.04f)
        ballLaunched = true
    }

    override fun step(dt: Float, input: PspInputState, onSfx: (Double) -> Unit) {
        val actionPressed = input.cross || input.circle
        if (isGameOver) {
            if (actionPressed && !prevAction) reset()
            prevAction = actionPressed
            return
        }
        prevAction = actionPressed

        val boost = if (input.rTrigger || input.square) 1.55f else 1f
        paddleX = (paddleX + input.moveX * 0.85f * boost * dt).coerceIn(paddleW / 2f + 0.02f, 1f - paddleW / 2f - 0.02f)

        // Update sparks
        val iter = sparks.iterator()
        while (iter.hasNext()) {
            val s = iter.next()
            s.x += s.vx * dt
            s.y += s.vy * dt
            s.life -= dt * 2.2f
            if (s.life <= 0f) iter.remove()
        }

        if (!ballLaunched) return

        val speedMul = if (input.lTrigger) 0.75f else if (input.rTrigger) 1.25f else 1f
        ballX += ballVx * speedMul * dt
        ballY += ballVy * speedMul * dt

        if (ballX <= 0.02f) {
            ballX = 0.02f; ballVx = abs(ballVx); onSfx(390.0)
        } else if (ballX >= 0.98f) {
            ballX = 0.98f; ballVx = -abs(ballVx); onSfx(390.0)
        }
        if (ballY <= 0.06f) {
            ballY = 0.06f; ballVy = abs(ballVy); onSfx(430.0)
        }

        // Paddle collision
        val paddleTop = 0.84f
        if (ballVy > 0f && ballY in (paddleTop - 0.02f)..(paddleTop + 0.04f) &&
            abs(ballX - paddleX) <= paddleW * 0.56f
        ) {
            ballY = paddleTop - 0.02f
            val hitOffset = ((ballX - paddleX) / (paddleW / 2f)).coerceIn(-1f, 1f)
            val speed = hypot(ballVx, ballVy).coerceIn(0.55f, 0.95f)
            ballVx = hitOffset * speed * 0.78f
            ballVy = -kotlin.math.sqrt((speed * speed - ballVx * ballVx).coerceAtLeast(0.18f))
            onSfx(520.0)
        }

        // Brick collision
        var hitIndex = -1
        for (i in bricks.indices) {
            val b = bricks[i]
            if (ballX in (b.x - 0.015f)..(b.x + b.w + 0.015f) &&
                ballY in (b.y - 0.02f)..(b.y + b.h + 0.02f)
            ) {
                hitIndex = i
                break
            }
        }
        if (hitIndex >= 0) {
            val b = bricks[hitIndex]
            ballVy = -ballVy
            val col = brickColors[b.colorIdx]
            repeat(6) {
                sparks.add(
                    Spark(
                        b.x + b.w / 2f,
                        b.y + b.h / 2f,
                        (Random.nextFloat() - 0.5f) * 0.8f,
                        (Random.nextFloat() - 0.5f) * 0.8f,
                        1f,
                        col
                    )
                )
            }
            if (b.hp <= 1) {
                bricks.removeAt(hitIndex)
                score += 100 * level
                onSfx(740.0 + (hitIndex % 5) * 45.0)
            } else {
                bricks[hitIndex] = b.copy(hp = b.hp - 1)
                score += 40
                onSfx(620.0)
            }
            if (bricks.isEmpty()) {
                level++
                score += 500
                buildBricks(level)
                resetBall()
                onSfx(980.0)
            }
        }

        if (ballY > 0.96f) {
            lives--
            onSfx(190.0)
            if (lives <= 0) {
                isGameOver = true
            } else {
                resetBall()
            }
        }
    }

    override fun draw(scope: DrawScope, accent: Color, gold: Color) = with(scope) {
        val w = size.width
        val h = size.height

        drawRect(
            Brush.verticalGradient(listOf(Color(0xFF040D1E), Color(0xFF08224A), Color(0xFF040A16)))
        )

        // Subtle arena grid
        val gridCol = accent.copy(alpha = 0.08f)
        for (i in 1..9) {
            val gx = w * (i / 10f)
            drawLine(gridCol, Offset(gx, 0f), Offset(gx, h), 1f)
            val gy = h * (i / 10f)
            drawLine(gridCol, Offset(0f, gy), Offset(w, gy), 1f)
        }

        // Bricks
        bricks.forEach { b ->
            val col = brickColors[b.colorIdx]
            drawRoundRect(
                brush = Brush.verticalGradient(listOf(col.copy(alpha = 0.95f), col.copy(alpha = 0.55f))),
                topLeft = Offset(b.x * w, b.y * h),
                size = Size(b.w * w, b.h * h),
                cornerRadius = CornerRadius(6f, 6f)
            )
            drawRoundRect(
                color = Color.White.copy(alpha = if (b.hp > 1) 0.9f else 0.45f),
                topLeft = Offset(b.x * w, b.y * h),
                size = Size(b.w * w, b.h * h),
                cornerRadius = CornerRadius(6f, 6f),
                style = Stroke(width = if (b.hp > 1) 2.6f else 1.1f)
            )
        }

        // Sparks
        sparks.forEach { s ->
            drawCircle(
                color = s.color.copy(alpha = s.life.coerceIn(0f, 1f)),
                radius = 5f * s.life,
                center = Offset(s.x * w, s.y * h)
            )
        }

        // Paddle
        val px = (paddleX - paddleW / 2f) * w
        val py = 0.84f * h
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(accent, Color.White, accent)),
            topLeft = Offset(px, py),
            size = Size(paddleW * w, 0.032f * h),
            cornerRadius = CornerRadius(12f, 12f)
        )

        // Glowing plasma ball
        val bx = ballX * w
        val by = ballY * h
        drawCircle(color = gold.copy(alpha = 0.35f), radius = 18f, center = Offset(bx, by))
        drawCircle(color = Color.White, radius = 9f, center = Offset(bx, by))
    }

    override fun serializeState(): String {
        val obj = JSONObject()
        obj.put("score", score)
        obj.put("level", level)
        obj.put("lives", lives)
        obj.put("paddleX", paddleX.toDouble())
        obj.put("ballX", ballX.toDouble())
        obj.put("ballY", ballY.toDouble())
        obj.put("ballVx", ballVx.toDouble())
        obj.put("ballVy", ballVy.toDouble())
        val arr = JSONArray()
        bricks.forEach { b ->
            val bo = JSONObject()
            bo.put("x", b.x.toDouble()); bo.put("y", b.y.toDouble())
            bo.put("w", b.w.toDouble()); bo.put("h", b.h.toDouble())
            bo.put("hp", b.hp); bo.put("c", b.colorIdx)
            arr.put(bo)
        }
        obj.put("bricks", arr)
        return obj.toString()
    }

    override fun restoreState(json: String): Boolean = runCatching {
        val obj = JSONObject(json)
        score = obj.getInt("score")
        level = obj.getInt("level")
        lives = obj.getInt("lives")
        paddleX = obj.getDouble("paddleX").toFloat()
        ballX = obj.getDouble("ballX").toFloat()
        ballY = obj.getDouble("ballY").toFloat()
        ballVx = obj.getDouble("ballVx").toFloat()
        ballVy = obj.getDouble("ballVy").toFloat()
        isGameOver = false
        val arr = obj.getJSONArray("bricks")
        bricks.clear()
        for (i in 0 until arr.length()) {
            val bo = arr.getJSONObject(i)
            bricks.add(
                Brick(
                    bo.getDouble("x").toFloat(),
                    bo.getDouble("y").toFloat(),
                    bo.getDouble("w").toFloat(),
                    bo.getDouble("h").toFloat(),
                    bo.getInt("hp"),
                    bo.getInt("c")
                )
            )
        }
        true
    }.getOrDefault(false)
}

// -----------------------------------------------------------------------------
// 2. STARFIELD DRIFT (HBR-00102)
// -----------------------------------------------------------------------------
class StarfieldDriftEngine : HomebrewEngine {
    private data class Star(var x: Float, var y: Float, var speed: Float, val r: Float)
    private data class Hazard(var x: Float, var y: Float, val radius: Float, val isRing: Boolean)
    private data class Bolt(var x: Float, var y: Float)

    override var score: Int = 0
        private set
    override var level: Int = 1
        private set
    override var isGameOver: Boolean = false
        private set
    override val statusLabel: String
        get() = if (isGameOver) "HULL BREACH • Press X" else "LV $level • SHIELD $shield"

    private var shipX = 0.5f
    private var shipY = 0.78f
    private var shield = 3
    private var spawnTimer = 0f
    private var fireCooldown = 0f
    private var prevAction = false
    private val stars = List(42) {
        Star(Random.nextFloat(), Random.nextFloat(), 0.25f + Random.nextFloat() * 0.7f, 1.5f + Random.nextFloat() * 2.5f)
    }
    private val hazards = mutableListOf<Hazard>()
    private val bolts = mutableListOf<Bolt>()

    override fun reset() {
        score = 0; level = 1; shield = 3; isGameOver = false
        shipX = 0.5f; shipY = 0.78f
        hazards.clear(); bolts.clear(); spawnTimer = 0f
    }

    override fun step(dt: Float, input: PspInputState, onSfx: (Double) -> Unit) {
        val actionPressed = input.cross || input.circle
        if (isGameOver) {
            if (actionPressed && !prevAction) reset()
            prevAction = actionPressed
            return
        }
        prevAction = actionPressed

        shipX = (shipX + input.moveX * 0.78f * dt).coerceIn(0.08f, 0.92f)
        shipY = (shipY + input.moveY * 0.60f * dt).coerceIn(0.35f, 0.88f)

        stars.forEach { s ->
            s.y += s.speed * (1f + level * 0.1f) * dt
            if (s.y > 1.02f) { s.y = -0.02f; s.x = Random.nextFloat() }
        }

        fireCooldown -= dt
        if ((input.cross || input.square) && fireCooldown <= 0f) {
            bolts.add(Bolt(shipX, shipY - 0.05f))
            fireCooldown = 0.18f
            onSfx(880.0)
        }

        spawnTimer -= dt
        if (spawnTimer <= 0f) {
            val isRing = Random.nextFloat() < 0.36f
            hazards.add(Hazard(0.10f + Random.nextFloat() * 0.80f, -0.06f, if (isRing) 0.055f else 0.042f, isRing))
            spawnTimer = (0.72f - level * 0.05f).coerceAtLeast(0.28f)
        }

        val bIter = bolts.iterator()
        while (bIter.hasNext()) {
            val b = bIter.next()
            b.y -= 1.25f * dt
            if (b.y < -0.05f) bIter.remove()
        }

        val hIter = hazards.iterator()
        while (hIter.hasNext()) {
            val hz = hIter.next()
            hz.y += (0.38f + level * 0.05f) * dt
            if (!hz.isRing) {
                val hitBolt = bolts.firstOrNull { hypot(it.x - hz.x, it.y - hz.y) < hz.radius + 0.03f }
                if (hitBolt != null) {
                    bolts.remove(hitBolt)
                    hIter.remove()
                    score += 75
                    level = 1 + score / 600
                    onSfx(460.0)
                    continue
                }
            }
            if (hypot(shipX - hz.x, shipY - hz.y) < hz.radius + 0.04f) {
                hIter.remove()
                if (hz.isRing) {
                    score += 150
                    level = 1 + score / 600
                    onSfx(940.0)
                } else {
                    shield--
                    onSfx(180.0)
                    if (shield <= 0) isGameOver = true
                }
                continue
            }
            if (hz.y > 1.08f) hIter.remove()
        }
    }

    override fun draw(scope: DrawScope, accent: Color, gold: Color) = with(scope) {
        val w = size.width; val h = size.height
        drawRect(Brush.verticalGradient(listOf(Color(0xFF020714), Color(0xFF081F44), Color(0xFF030B1A))))

        stars.forEach { s ->
            drawCircle(Color.White.copy(alpha = 0.65f), s.r, Offset(s.x * w, s.y * h))
        }
        bolts.forEach { b ->
            drawRoundRect(
                color = accent,
                topLeft = Offset(b.x * w - 3f, b.y * h - 14f),
                size = Size(6f, 24f),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }
        hazards.forEach { hz ->
            val c = Offset(hz.x * w, hz.y * h)
            val rad = hz.radius * minOf(w, h)
            if (hz.isRing) {
                drawCircle(gold.copy(alpha = 0.25f), rad * 1.25f, c)
                drawCircle(gold, rad, c, style = Stroke(width = 5f))
            } else {
                drawCircle(Color(0xFFFB7185).copy(alpha = 0.28f), rad * 1.2f, c)
                drawCircle(Color(0xFF475569), rad, c)
                drawCircle(Color(0xFFFB7185), rad, c, style = Stroke(width = 2.5f))
            }
        }
        // Delta starfighter
        val sx = shipX * w; val sy = shipY * h
        val path = Path().apply {
            moveTo(sx, sy - 26f)
            lineTo(sx + 22f, sy + 20f)
            lineTo(sx, sy + 10f)
            lineTo(sx - 22f, sy + 20f)
            close()
        }
        drawCircle(gold.copy(alpha = 0.55f), 10f, Offset(sx, sy + 18f))
        drawPath(path, color = Color(0xFFE2E8F0))
        drawPath(path, color = accent, style = Stroke(width = 2.5f))
    }

    override fun serializeState(): String = JSONObject()
        .put("score", score).put("level", level).put("shield", shield)
        .put("shipX", shipX.toDouble()).put("shipY", shipY.toDouble()).toString()

    override fun restoreState(json: String): Boolean = runCatching {
        val o = JSONObject(json)
        score = o.getInt("score"); level = o.getInt("level"); shield = o.getInt("shield")
        shipX = o.getDouble("shipX").toFloat(); shipY = o.getDouble("shipY").toFloat()
        hazards.clear(); bolts.clear(); isGameOver = false
        true
    }.getOrDefault(false)
}

// -----------------------------------------------------------------------------
// 3. VOXEL CUBE BENCH (HBR-00103) — Interactive 3D GPU Projection Showcase
// -----------------------------------------------------------------------------
class VoxelCubeBenchEngine : HomebrewEngine {
    override var score: Int = 0
        private set
    override var level: Int = 1
        private set
    override val isGameOver: Boolean = false
    override val statusLabel: String
        get() = "3D MESH • ${if (wireframeOnly) "WIRE" else "SOLID"} • ${"%.1f".format(spinSpeed)}x"

    private var rotX = 0.55f
    private var rotY = 0.8f
    private var spinSpeed = 1.0f
    private var wireframeOnly = false
    private var colorIdx = 0
    private var prevTri = false
    private var prevCir = false

    private val vertices = listOf(
        floatArrayOf(-1f, -1f, -1f), floatArrayOf(1f, -1f, -1f),
        floatArrayOf(1f, 1f, -1f), floatArrayOf(-1f, 1f, -1f),
        floatArrayOf(-1f, -1f, 1f), floatArrayOf(1f, -1f, 1f),
        floatArrayOf(1f, 1f, 1f), floatArrayOf(-1f, 1f, 1f)
    )
    private val edges = listOf(
        0 to 1, 1 to 2, 2 to 3, 3 to 0,
        4 to 5, 5 to 6, 6 to 7, 7 to 4,
        0 to 4, 1 to 5, 2 to 6, 3 to 7
    )
    private val palettes = listOf(
        Color(0xFF38BDF8), Color(0xFFFBBF24), Color(0xFF34D399), Color(0xFFC084FC), Color(0xFFFB7185)
    )

    override fun reset() {
        rotX = 0.55f; rotY = 0.8f; spinSpeed = 1.0f; wireframeOnly = false; colorIdx = 0; score = 0
    }

    override fun step(dt: Float, input: PspInputState, onSfx: (Double) -> Unit) {
        if (input.triangle && !prevTri) { colorIdx = (colorIdx + 1) % palettes.size; onSfx(700.0) }
        if (input.circle && !prevCir) { wireframeOnly = !wireframeOnly; onSfx(540.0) }
        prevTri = input.triangle; prevCir = input.circle
        if (input.lTrigger) spinSpeed = (spinSpeed - dt * 1.4f).coerceIn(0.2f, 3.5f)
        if (input.rTrigger) spinSpeed = (spinSpeed + dt * 1.4f).coerceIn(0.2f, 3.5f)

        rotY += (0.85f * spinSpeed + input.moveX * 2.2f) * dt
        rotX += (0.45f * spinSpeed + input.moveY * 2.2f) * dt
        score = (rotY * 12).toInt().coerceAtLeast(0)
        level = (spinSpeed * 10).toInt().coerceAtLeast(1)
    }

    override fun draw(scope: DrawScope, accent: Color, gold: Color) = with(scope) {
        val w = size.width; val h = size.height
        val mainColor = palettes[colorIdx]
        drawRect(Brush.verticalGradient(listOf(Color(0xFF040B1A), Color(0xFF091D3A), Color(0xFF030812))))

        // Perspective horizon floor grid
        val horizonY = h * 0.62f
        val floorColor = mainColor.copy(alpha = 0.16f)
        for (i in 0..8) {
            val fy = horizonY + (h - horizonY) * (i / 8f) * (i / 8f)
            drawLine(floorColor, Offset(0f, fy), Offset(w, fy), 1.2f)
        }
        for (i in -6..6) {
            drawLine(floorColor, Offset(w * 0.5f + i * 26f, horizonY), Offset(w * 0.5f + i * 150f, h), 1.2f)
        }

        val scale = minOf(w, h) * 0.25f
        val cx = w * 0.5f; val cy = h * 0.45f
        val cxR = cos(rotX); val sxR = sin(rotX)
        val cyR = cos(rotY); val syR = sin(rotY)

        fun project(v: FloatArray, mult: Float): Offset {
            val x = v[0] * mult; val y = v[1] * mult; val z = v[2] * mult
            val x1 = x * cyR + z * syR
            val z1 = -x * syR + z * cyR
            val y2 = y * cxR - z1 * sxR
            val z2 = y * sxR + z1 * cxR
            val dist = 3.6f / (3.6f + z2)
            return Offset(cx + x1 * scale * dist, cy + y2 * scale * dist)
        }

        val outerPts = vertices.map { project(it, 1f) }
        val innerPts = vertices.map { project(it, 0.52f) }

        if (!wireframeOnly) {
            val frontFace = Path().apply {
                moveTo(outerPts[4].x, outerPts[4].y)
                lineTo(outerPts[5].x, outerPts[5].y)
                lineTo(outerPts[6].x, outerPts[6].y)
                lineTo(outerPts[7].x, outerPts[7].y)
                close()
            }
            drawPath(frontFace, color = mainColor.copy(alpha = 0.22f))
        }

        edges.forEach { (a, b) ->
            drawLine(mainColor.copy(alpha = 0.92f), outerPts[a], outerPts[b], strokeWidth = 3.2f)
            drawLine(gold.copy(alpha = 0.85f), innerPts[a], innerPts[b], strokeWidth = 2.0f)
        }
        outerPts.forEach { p -> drawCircle(Color.White, 4.5f, p) }
    }

    override fun serializeState(): String = JSONObject()
        .put("rotX", rotX.toDouble()).put("rotY", rotY.toDouble())
        .put("spin", spinSpeed.toDouble()).put("wire", wireframeOnly)
        .put("color", colorIdx).put("score", score).toString()

    override fun restoreState(json: String): Boolean = runCatching {
        val o = JSONObject(json)
        rotX = o.getDouble("rotX").toFloat(); rotY = o.getDouble("rotY").toFloat()
        spinSpeed = o.getDouble("spin").toFloat(); wireframeOnly = o.getBoolean("wire")
        colorIdx = o.getInt("color"); score = o.getInt("score")
        true
    }.getOrDefault(false)
}

// -----------------------------------------------------------------------------
// 4. CIRCUIT SERPENT (HBR-00104)
// -----------------------------------------------------------------------------
class CircuitSerpentEngine : HomebrewEngine {
    override var score: Int = 0
        private set
    override var level: Int = 1
        private set
    override var isGameOver: Boolean = false
        private set
    override val statusLabel: String
        get() = if (isGameOver) "CIRCUIT FAULT • Press X" else "LV $level • LEN ${body.size}"

    private val cols = 20
    private val rows = 12
    private var dirX = 1
    private var dirY = 0
    private var nextDirX = 1
    private var nextDirY = 0
    private var tickTimer = 0f
    private val body = mutableListOf<Pair<Int, Int>>()
    private var orb = 14 to 6
    private var prevAction = false

    init { reset() }

    override fun reset() {
        score = 0; level = 1; isGameOver = false
        dirX = 1; dirY = 0; nextDirX = 1; nextDirY = 0
        body.clear()
        body.addAll(listOf(8 to 6, 7 to 6, 6 to 6, 5 to 6))
        spawnOrb()
    }

    private fun spawnOrb() {
        var nx: Int; var ny: Int
        var tries = 0
        do {
            nx = Random.nextInt(1, cols - 1)
            ny = Random.nextInt(1, rows - 1)
            tries++
        } while ((nx to ny) in body && tries < 50)
        orb = nx to ny
    }

    override fun step(dt: Float, input: PspInputState, onSfx: (Double) -> Unit) {
        val actionPressed = input.cross || input.circle
        if (isGameOver) {
            if (actionPressed && !prevAction) reset()
            prevAction = actionPressed
            return
        }
        prevAction = actionPressed

        if (input.left && dirX != 1) { nextDirX = -1; nextDirY = 0 }
        else if (input.right && dirX != -1) { nextDirX = 1; nextDirY = 0 }
        else if (input.up && dirY != 1) { nextDirX = 0; nextDirY = -1 }
        else if (input.down && dirY != -1) { nextDirX = 0; nextDirY = 1 }

        val interval = (0.16f - level * 0.01f).coerceAtLeast(0.065f)
        tickTimer += dt
        if (tickTimer < interval) return
        tickTimer = 0f

        dirX = nextDirX; dirY = nextDirY
        val head = body.first()
        val nh = ((head.first + dirX + cols) % cols) to ((head.second + dirY + rows) % rows)
        if (nh in body) {
            isGameOver = true
            onSfx(180.0)
            return
        }
        body.add(0, nh)
        if (nh == orb) {
            score += 100
            level = 1 + score / 400
            onSfx(820.0)
            spawnOrb()
        } else {
            body.removeAt(body.lastIndex)
        }
    }

    override fun draw(scope: DrawScope, accent: Color, gold: Color) = with(scope) {
        val w = size.width; val h = size.height
        val cw = w / cols; val ch = h / rows
        drawRect(Brush.verticalGradient(listOf(Color(0xFF041411), Color(0xFF07251E), Color(0xFF030D0B))))

        val gridCol = Color(0xFF34D399).copy(alpha = 0.09f)
        for (c in 0..cols) drawLine(gridCol, Offset(c * cw, 0f), Offset(c * cw, h), 1f)
        for (r in 0..rows) drawLine(gridCol, Offset(0f, r * ch), Offset(w, r * ch), 1f)

        // Glowing orb
        val ox = (orb.first + 0.5f) * cw; val oy = (orb.second + 0.5f) * ch
        drawCircle(accent.copy(alpha = 0.35f), minOf(cw, ch) * 0.65f, Offset(ox, oy))
        drawCircle(gold, minOf(cw, ch) * 0.32f, Offset(ox, oy))

        body.forEachIndexed { idx, (gx, gy) ->
            val segCol = if (idx == 0) gold else Color(0xFF34D399).copy(alpha = (1f - idx * 0.04f).coerceAtLeast(0.45f))
            drawRoundRect(
                color = segCol,
                topLeft = Offset(gx * cw + 2f, gy * ch + 2f),
                size = Size(cw - 4f, ch - 4f),
                cornerRadius = CornerRadius(6f, 6f)
            )
        }
    }

    override fun serializeState(): String {
        val arr = JSONArray()
        body.forEach { (x, y) -> arr.put(JSONArray().put(x).put(y)) }
        return JSONObject().put("score", score).put("level", level)
            .put("dirX", dirX).put("dirY", dirY)
            .put("orbX", orb.first).put("orbY", orb.second)
            .put("body", arr).toString()
    }

    override fun restoreState(json: String): Boolean = runCatching {
        val o = JSONObject(json)
        score = o.getInt("score"); level = o.getInt("level")
        dirX = o.getInt("dirX"); dirY = o.getInt("dirY")
        nextDirX = dirX; nextDirY = dirY
        orb = o.getInt("orbX") to o.getInt("orbY")
        val arr = o.getJSONArray("body")
        body.clear()
        for (i in 0 until arr.length()) {
            val pair = arr.getJSONArray(i)
            body.add(pair.getInt(0) to pair.getInt(1))
        }
        isGameOver = false
        true
    }.getOrDefault(false)
}

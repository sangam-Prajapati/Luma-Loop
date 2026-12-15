package com.example.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.GameMode
import com.example.engine.TileBitmask
import com.example.ui.theme.LocalLumaPalette
import com.example.ui.theme.LumaPalette
import com.example.ui.theme.PipeGeometryStyle
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Delicate ambient pinpoint dust/star motes drifting gently in the background.
 * Pre-allocated primitive arrays avoid object allocations inside DrawScope.
 */
private class AmbientParticleSystem(val count: Int = 24) {
    val x = FloatArray(count)
    val y = FloatArray(count)
    val vx = FloatArray(count)
    val vy = FloatArray(count)
    val radiusDp = FloatArray(count)
    val baseAlpha = FloatArray(count)
    val phase = FloatArray(count)

    init {
        val rng = Random(4207L)
        for (i in 0 until count) {
            x[i] = rng.nextFloat()
            y[i] = rng.nextFloat()
            vx[i] = (rng.nextFloat() - 0.5f) * 0.011f
            vy[i] = -0.006f - rng.nextFloat() * 0.012f
            radiusDp[i] = 1.1f + rng.nextFloat() * 1.9f
            baseAlpha[i] = 0.14f + rng.nextFloat() * 0.24f
            phase[i] = rng.nextFloat() * (2f * PI.toFloat())
        }
    }

    fun step(dtSeconds: Float) {
        for (i in 0 until count) {
            x[i] = (x[i] + vx[i] * dtSeconds + 1f) % 1f
            y[i] = (y[i] + vy[i] * dtSeconds + 1f) % 1f
        }
    }
}

/**
 * Fixed-capacity pool of tap shockwave rings and newly-connected edge spark flares.
 */
private class InteractionEffectPool(
    val maxRipples: Int = 10,
    val maxEdgeSparks: Int = 20
) {
    // Tile tap concentric ripples (grid coordinates)
    val rippleRow = FloatArray(maxRipples)
    val rippleCol = FloatArray(maxRipples)
    val rippleAge = FloatArray(maxRipples) { -1f }
    private var rippleCursor = 0

    // Newly-connected edge flashes (grid coordinates where edge midpoint sits on half-integers)
    val sparkRow = FloatArray(maxEdgeSparks)
    val sparkCol = FloatArray(maxEdgeSparks)
    val sparkAge = FloatArray(maxEdgeSparks) { -1f }
    private var sparkCursor = 0

    fun reset() {
        for (i in rippleAge.indices) rippleAge[i] = -1f
        for (i in sparkAge.indices) sparkAge[i] = -1f
    }

    fun spawnTapRipple(row: Int, col: Int, newlyConnectedMask: Int) {
        rippleRow[rippleCursor] = row.toFloat()
        rippleCol[rippleCursor] = col.toFloat()
        rippleAge[rippleCursor] = 0f
        rippleCursor = (rippleCursor + 1) % maxRipples

        if (newlyConnectedMask != 0) {
            if ((newlyConnectedMask and TileBitmask.TOP) != 0) spawnEdgeSpark(row - 0.5f, col.toFloat())
            if ((newlyConnectedMask and TileBitmask.RIGHT) != 0) spawnEdgeSpark(row.toFloat(), col + 0.5f)
            if ((newlyConnectedMask and TileBitmask.BOTTOM) != 0) spawnEdgeSpark(row + 0.5f, col.toFloat())
            if ((newlyConnectedMask and TileBitmask.LEFT) != 0) spawnEdgeSpark(row.toFloat(), col - 0.5f)
        }
    }

    private fun spawnEdgeSpark(gridR: Float, gridC: Float) {
        sparkRow[sparkCursor] = gridR
        sparkCol[sparkCursor] = gridC
        sparkAge[sparkCursor] = 0f
        sparkCursor = (sparkCursor + 1) % maxEdgeSparks
    }

    fun step(dtSeconds: Float) {
        for (i in rippleAge.indices) {
            if (rippleAge[i] >= 0f) {
                rippleAge[i] += dtSeconds
                if (rippleAge[i] >= 0.36f) rippleAge[i] = -1f
            }
        }
        for (i in sparkAge.indices) {
            if (sparkAge[i] >= 0f) {
                sparkAge[i] += dtSeconds
                if (sparkAge[i] >= 0.42f) sparkAge[i] = -1f
            }
        }
    }
}

/**
 * Radial sparkle burst emitted when a puzzle circuit is solved (28 particles).
 */
private class SolveSparkSystem(val count: Int = 28) {
    val angle = FloatArray(count)
    val speed = FloatArray(count)
    val startOffset = FloatArray(count)
    val sizeDp = FloatArray(count)
    val lifetime = FloatArray(count)
    var active: Boolean = false
    var ageSeconds: Float = 0f

    fun trigger(seed: Long) {
        val rng = Random(seed * 7919L + 13L)
        for (i in 0 until count) {
            angle[i] = (i.toFloat() / count) * (2f * PI.toFloat()) + (rng.nextFloat() - 0.5f) * 0.25f
            speed[i] = 0.25f + rng.nextFloat() * 0.65f
            startOffset[i] = rng.nextFloat() * 0.18f
            sizeDp[i] = 2.2f + rng.nextFloat() * 3.4f
            lifetime[i] = 0.85f + rng.nextFloat() * 0.55f
        }
        active = true
        ageSeconds = 0f
    }

    fun reset() {
        active = false
        ageSeconds = 0f
    }

    fun step(dtSeconds: Float) {
        if (!active) return
        ageSeconds += dtSeconds
        if (ageSeconds > 1.6f) {
            active = false
        }
    }
}

/**
 * Per-tile rotation and bounce animation state using primitive arrays for 60fps+ efficiency.
 */
private class TileMotionPool(capacity: Int = 81) {
    val angleOffsets = FloatArray(capacity)
    val scales = FloatArray(capacity) { 1f }

    fun reset(totalCells: Int) {
        val limit = totalCells.coerceAtMost(angleOffsets.size)
        for (i in 0 until limit) {
            angleOffsets[i] = 0f
            scales[i] = 1f
        }
    }

    fun triggerRotation(index: Int, deltaAngle: Float) {
        if (index !in angleOffsets.indices) return
        angleOffsets[index] += deltaAngle
        scales[index] = 0.88f
    }

    fun step(dtSeconds: Float, totalCells: Int) {
        val limit = totalCells.coerceAtMost(angleOffsets.size)
        val rotDecay = exp(-22f * dtSeconds)
        val scaleDecay = exp(-18f * dtSeconds)
        for (i in 0 until limit) {
            val angle = angleOffsets[i]
            if (angle != 0f) {
                val next = angle * rotDecay
                angleOffsets[i] = if (abs(next) < 0.15f) 0f else next
            }
            val scale = scales[i]
            if (scale != 1f) {
                val next = 1f + (scale - 1f) * scaleDecay
                scales[i] = if (abs(next - 1f) < 0.002f) 1f else next
            }
        }
    }
}

@Composable
fun AmbientBokehCanvas(modifier: Modifier = Modifier) {
    val palette = LocalLumaPalette.current
    val particles = remember { AmbientParticleSystem(24) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    particles.step(dt)
                    elapsedSec += dt
                }
                lastNanos = now
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        for (i in 0 until particles.count) {
            val twinkle = 0.55f + 0.45f * sin(elapsedSec * 1.3f + particles.phase[i])
            val alpha = (particles.baseAlpha[i] * twinkle).coerceIn(0.05f, 0.42f)
            val cx = particles.x[i] * w
            val cy = particles.y[i] * h
            val r = particles.radiusDp[i].dp.toPx()
            drawCircle(
                color = palette.particleColor.copy(alpha = alpha),
                radius = r,
                center = Offset(cx, cy)
            )
        }
    }
}

@Composable
fun GameCanvas(
    uiState: GameUiState,
    onTileTap: (row: Int, col: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalLumaPalette.current
    val density = LocalDensity.current
    val boardCd = stringResource(R.string.cd_puzzle_board)

    val tileMotion = remember { TileMotionPool(81) }
    val interactionEffects = remember { InteractionEffectPool() }
    val solveSparks = remember { SolveSparkSystem(28) }
    val reusablePath = remember { Path() }

    var frameClockSec by remember { mutableFloatStateOf(0f) }
    var solveElapsedSec by remember { mutableFloatStateOf(0f) }
    var lastHandledTapId by remember { mutableLongStateOf(0L) }
    var lastHandledSolveId by remember { mutableLongStateOf(0L) }

    LaunchedEffect(uiState.boardRevision) {
        tileMotion.reset(uiState.rows * uiState.cols)
        interactionEffects.reset()
        solveSparks.reset()
        solveElapsedSec = 0f
        lastHandledTapId = 0L
        lastHandledSolveId = 0L
    }

    LaunchedEffect(uiState.lastTapEvent?.eventId) {
        val event = uiState.lastTapEvent ?: return@LaunchedEffect
        if (event.eventId != lastHandledTapId) {
            lastHandledTapId = event.eventId
            val idx = event.row * uiState.cols + event.col
            tileMotion.triggerRotation(idx, event.deltaAngle)
            interactionEffects.spawnTapRipple(event.row, event.col, event.newlyConnectedMask)
        }
    }

    LaunchedEffect(uiState.solvedEventId) {
        if (uiState.isSolved && uiState.solvedEventId != 0L && uiState.solvedEventId != lastHandledSolveId) {
            lastHandledSolveId = uiState.solvedEventId
            solveElapsedSec = 0f
            solveSparks.trigger(uiState.solvedEventId + uiState.levelNumber)
        }
    }

    LaunchedEffect(uiState.boardRevision, uiState.isSolved) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    frameClockSec += dt
                    tileMotion.step(dt, uiState.rows * uiState.cols)
                    interactionEffects.step(dt)
                    if (uiState.isSolved) {
                        solveElapsedSec += dt
                        solveSparks.step(dt)
                    }
                }
                lastNanos = now
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .semantics { contentDescription = boardCd }
            .testTag("puzzle_board_canvas")
    ) {
        if (!uiState.isReady || uiState.rows == 0 || uiState.cols == 0) return@BoxWithConstraints

        val availWidthPx = constraints.maxWidth.toFloat()
        val availHeightPx = constraints.maxHeight.toFloat()
        val minCellPx = with(density) { 36.dp.toPx() }
        val maxCellPx = with(density) { 84.dp.toPx() }
        val paddingPx = with(density) { 20.dp.toPx() }

        val usableW = (availWidthPx - paddingPx * 2f).coerceAtLeast(minCellPx)
        val usableH = (availHeightPx - paddingPx * 2f).coerceAtLeast(minCellPx)
        val cellPx = min(usableW / uiState.cols, usableH / uiState.rows).coerceIn(minCellPx, maxCellPx)

        val boardW = cellPx * uiState.cols
        val boardH = cellPx * uiState.rows
        val originX = (availWidthPx - boardW) * 0.5f
        val originY = (availHeightPx - boardH) * 0.5f

        val centerRow = (uiState.rows - 1) * 0.5f
        val centerCol = (uiState.cols - 1) * 0.5f

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(uiState.boardRevision, originX, originY, cellPx, uiState.rows, uiState.cols) {
                    detectTapGestures { offset ->
                        val col = ((offset.x - originX) / cellPx).toInt()
                        val row = ((offset.y - originY) / cellPx).toInt()
                        if (row in 0 until uiState.rows && col in 0 until uiState.cols) {
                            onTileTap(row, col)
                        }
                    }
                }
        ) {
            val animClock = frameClockSec
            val halfCell = cellPx * 0.5f
            val cellGapPx = 1.25.dp.toPx()
            val baseStrokeWidth = if (palette.pipeHollowCore != null) {
                cellPx * 0.148f
            } else {
                cellPx * 0.140f
            }
            val coreStrokeWidth = cellPx * 0.068f
            val endCapRadius = baseStrokeWidth * 0.78f
            val cornerJoin = StrokeJoin.Round

            // 1. Soft celebration bloom behind the board ONLY when solved
            val boardCenter = Offset(originX + boardW * 0.5f, originY + boardH * 0.5f)
            if (uiState.isSolved) {
                val auraPulse = 0.14f + 0.06f * sin(animClock * 2.8f)
                drawCircle(
                    color = palette.pipeSolved.copy(alpha = auraPulse),
                    radius = maxOf(boardW, boardH) * 0.56f,
                    center = boardCenter
                )
            }

            // 2. Render crisp subtle square tile backdrops
            for (r in 0 until uiState.rows) {
                for (c in 0 until uiState.cols) {
                    if (uiState.grid[r][c] == TileBitmask.EMPTY) continue
                    val cellLeft = originX + c * cellPx
                    val cellTop = originY + r * cellPx
                    drawRect(
                        color = palette.gridCellFill,
                        topLeft = Offset(cellLeft + cellGapPx, cellTop + cellGapPx),
                        size = Size(cellPx - cellGapPx * 2f, cellPx - cellGapPx * 2f)
                    )
                }
            }

            // 3. Expanding concentric tap ripples behind the pipe strokes
            for (i in 0 until interactionEffects.maxRipples) {
                val age = interactionEffects.rippleAge[i]
                if (age < 0f) continue
                val t = (age / 0.36f).coerceIn(0f, 1f)
                val eased = 1f - (1f - t) * (1f - t)
                val rx = originX + (interactionEffects.rippleCol[i] + 0.5f) * cellPx
                val ry = originY + (interactionEffects.rippleRow[i] + 0.5f) * cellPx
                val radius = cellPx * (0.20f + 0.56f * eased)
                val alpha = (1f - t) * (if (palette.isLight) 0.30f else 0.38f)
                drawCircle(
                    color = palette.pipeActive.copy(alpha = alpha),
                    radius = radius,
                    center = Offset(rx, ry),
                    style = Stroke(width = cellPx * 0.035f * (1f - t * 0.5f))
                )
            }

            // 4. Render each puzzle pipe tile
            for (r in 0 until uiState.rows) {
                for (c in 0 until uiState.cols) {
                    val mask = uiState.grid[r][c]
                    if (mask == TileBitmask.EMPTY) continue

                    val cellLeft = originX + c * cellPx
                    val cellTop = originY + r * cellPx
                    val cx = cellLeft + halfCell
                    val cy = cellTop + halfCell
                    val idx = r * uiState.cols + c

                    val angleOffset = if (idx in tileMotion.angleOffsets.indices) tileMotion.angleOffsets[idx] else 0f
                    val tileScale = if (idx in tileMotion.scales.indices) tileMotion.scales[idx] else 1f

                    var waveProgress = 0f
                    var waveCrest = 0f
                    if (uiState.isSolved) {
                        val dist = hypot((r - centerRow).toDouble(), (c - centerCol).toDouble()).toFloat()
                        val delaySec = dist * 0.085f
                        waveProgress = ((solveElapsedSec - delaySec) / 0.26f).coerceIn(0f, 1f)
                        waveCrest = sin(waveProgress * PI.toFloat()).coerceAtLeast(0f)
                    }

                    val strokeColor = lerp(palette.pipeActive, palette.pipeSolved, waveProgress)
                    val coreColor = if (palette.pipeHollowCore != null && palette.pipeSolvedCore != null) {
                        lerp(palette.pipeHollowCore, palette.pipeSolvedCore, waveProgress)
                    } else {
                        null
                    }

                    withTransform({
                        if (angleOffset != 0f) {
                            rotate(degrees = angleOffset, pivot = Offset(cx, cy))
                        }
                        if (tileScale != 1f) {
                            scale(scaleX = tileScale, scaleY = tileScale, pivot = Offset(cx, cy))
                        }
                    }) {
                        drawTileGeometry(
                            path = reusablePath,
                            mask = mask,
                            cx = cx,
                            cy = cy,
                            halfCell = halfCell,
                            baseStrokeWidth = baseStrokeWidth,
                            coreStrokeWidth = coreStrokeWidth,
                            endCapRadius = endCapRadius,
                            strokeColor = strokeColor,
                            coreColor = coreColor,
                            palette = palette,
                            cornerJoin = cornerJoin,
                            waveCrest = waveCrest,
                            isSolved = waveProgress > 0.85f
                        )
                    }
                }
            }

            // 5. Newly-connected edge spark flares (instant luminous click feedback!)
            for (i in 0 until interactionEffects.maxEdgeSparks) {
                val age = interactionEffects.sparkAge[i]
                if (age < 0f) continue
                val t = (age / 0.42f).coerceIn(0f, 1f)
                val eased = 1f - (1f - t) * (1f - t)
                val sx = originX + (interactionEffects.sparkCol[i] + 0.5f) * cellPx
                val sy = originY + (interactionEffects.sparkRow[i] + 0.5f) * cellPx
                val fade = (1f - t) * (1f - t)

                drawCircle(
                    color = palette.pipeSolved.copy(alpha = fade * 0.45f),
                    radius = cellPx * (0.10f + 0.24f * eased),
                    center = Offset(sx, sy)
                )
                drawCircle(
                    color = Color.White.copy(alpha = fade * 0.90f),
                    radius = cellPx * 0.075f * (1f - t * 0.4f),
                    center = Offset(sx, sy)
                )
            }

            // 6. Break Mode: pulsing collision sparks at touching opposite boundaries
            if (uiState.mode == GameMode.BREAK && !uiState.isSolved) {
                val sparkPulse = 0.65f + 0.35f * sin(animClock * 6.5f)
                for (r in 0 until uiState.rows) {
                    for (c in 0 until uiState.cols) {
                        val mask = uiState.grid[r][c]
                        if (mask == TileBitmask.EMPTY) continue
                        if (TileBitmask.isEdgeMatched(uiState.grid, r, c, TileBitmask.RIGHT)) {
                            val mx = originX + (c + 1) * cellPx
                            val my = originY + r * cellPx + halfCell
                            drawCircle(
                                color = palette.collisionSpark.copy(alpha = 0.32f * sparkPulse),
                                radius = cellPx * 0.14f,
                                center = Offset(mx, my)
                            )
                            drawCircle(
                                color = palette.collisionSpark.copy(alpha = 0.92f),
                                radius = cellPx * 0.065f,
                                center = Offset(mx, my)
                            )
                        }
                        if (TileBitmask.isEdgeMatched(uiState.grid, r, c, TileBitmask.BOTTOM)) {
                            val mx = originX + c * cellPx + halfCell
                            val my = originY + (r + 1) * cellPx
                            drawCircle(
                                color = palette.collisionSpark.copy(alpha = 0.32f * sparkPulse),
                                radius = cellPx * 0.14f,
                                center = Offset(mx, my)
                            )
                            drawCircle(
                                color = palette.collisionSpark.copy(alpha = 0.92f),
                                radius = cellPx * 0.065f,
                                center = Offset(mx, my)
                            )
                        }
                    }
                }
            }

            // 7. Hint animated dashed square border around the misaligned tile
            uiState.hintCell?.let { (hr, hc) ->
                if (!uiState.isSolved && hr in 0 until uiState.rows && hc in 0 until uiState.cols) {
                    val hLeft = originX + hc * cellPx + cellPx * 0.04f
                    val hTop = originY + hr * cellPx + cellPx * 0.04f
                    val hSize = cellPx * 0.92f
                    val dashPhase = (animClock * 42f) % 24f
                    val hintPulse = 0.72f + 0.28f * sin(animClock * 5f)
                    drawRoundRect(
                        color = palette.pipeSolved.copy(alpha = 0.12f * hintPulse),
                        topLeft = Offset(hLeft, hTop),
                        size = Size(hSize, hSize),
                        cornerRadius = CornerRadius(cellPx * 0.14f, cellPx * 0.14f)
                    )
                    drawRoundRect(
                        color = palette.pipeSolved.copy(alpha = 0.95f * hintPulse),
                        topLeft = Offset(hLeft, hTop),
                        size = Size(hSize, hSize),
                        cornerRadius = CornerRadius(cellPx * 0.14f, cellPx * 0.14f),
                        style = Stroke(
                            width = cellPx * 0.044f,
                            pathEffect = PathEffect.dashPathEffect(
                                floatArrayOf(cellPx * 0.16f, cellPx * 0.11f),
                                phase = dashPhase
                            )
                        )
                    )
                }
            }

            // 8. Radial sparkle burst on solve
            if (solveSparks.active) {
                val maxTravel = maxOf(boardW, boardH) * 0.62f
                val age = solveSparks.ageSeconds
                for (i in 0 until solveSparks.count) {
                    val life = solveSparks.lifetime[i]
                    val localT = (age / life).coerceIn(0f, 1f)
                    if (localT >= 1f) continue
                    val eased = 1f - (1f - localT) * (1f - localT)
                    val dist = (solveSparks.startOffset[i] + solveSparks.speed[i] * eased) * maxTravel
                    val sx = boardCenter.x + cos(solveSparks.angle[i]) * dist
                    val sy = boardCenter.y + sin(solveSparks.angle[i]) * dist
                    val fade = (1f - localT) * (1f - localT)
                    val radiusPx = solveSparks.sizeDp[i].dp.toPx() * (0.4f + 0.6f * (1f - localT))

                    drawCircle(
                        color = palette.pipeSolved.copy(alpha = fade * 0.40f),
                        radius = radiusPx * 2.1f,
                        center = Offset(sx, sy)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = fade * 0.95f),
                        radius = radiusPx,
                        center = Offset(sx, sy)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawTileGeometry(
    path: Path,
    mask: Int,
    cx: Float,
    cy: Float,
    halfCell: Float,
    baseStrokeWidth: Float,
    coreStrokeWidth: Float,
    endCapRadius: Float,
    strokeColor: Color,
    coreColor: Color?,
    palette: LumaPalette,
    cornerJoin: StrokeJoin,
    waveCrest: Float,
    isSolved: Boolean
) {
    path.reset()
    val bitCount = TileBitmask.edgeCount(mask)
    val isCurved = palette.geometryStyle == PipeGeometryStyle.CURVED
    val edgeRadius = halfCell
    val topX = cx
    val topY = cy - edgeRadius
    val rightX = cx + edgeRadius
    val rightY = cy
    val bottomX = cx
    val bottomY = cy + edgeRadius
    val leftX = cx - edgeRadius
    val leftY = cy

    when {
        bitCount == 1 -> {
            when (mask) {
                TileBitmask.TOP -> {
                    path.moveTo(topX, topY)
                    path.lineTo(cx, cy)
                }
                TileBitmask.RIGHT -> {
                    path.moveTo(rightX, rightY)
                    path.lineTo(cx, cy)
                }
                TileBitmask.BOTTOM -> {
                    path.moveTo(bottomX, bottomY)
                    path.lineTo(cx, cy)
                }
                TileBitmask.LEFT -> {
                    path.moveTo(leftX, leftY)
                    path.lineTo(cx, cy)
                }
            }
        }
        TileBitmask.isStraight(mask) -> {
            if (mask == (TileBitmask.TOP or TileBitmask.BOTTOM)) {
                path.moveTo(topX, topY)
                path.lineTo(bottomX, bottomY)
            } else {
                path.moveTo(leftX, leftY)
                path.lineTo(rightX, rightY)
            }
        }
        TileBitmask.isCorner(mask) -> {
            if (isCurved) {
                addCornerArc(path, mask, cx, cy, edgeRadius)
            } else {
                addAngularCorner(path, mask, cx, cy, edgeRadius)
            }
        }
        bitCount == 3 -> {
            if (isCurved) {
                when (mask) {
                    TileBitmask.TOP or TileBitmask.RIGHT or TileBitmask.BOTTOM -> {
                        addCornerArc(path, TileBitmask.TOP or TileBitmask.RIGHT, cx, cy, edgeRadius)
                        addCornerArc(path, TileBitmask.RIGHT or TileBitmask.BOTTOM, cx, cy, edgeRadius)
                    }
                    TileBitmask.RIGHT or TileBitmask.BOTTOM or TileBitmask.LEFT -> {
                        addCornerArc(path, TileBitmask.RIGHT or TileBitmask.BOTTOM, cx, cy, edgeRadius)
                        addCornerArc(path, TileBitmask.BOTTOM or TileBitmask.LEFT, cx, cy, edgeRadius)
                    }
                    TileBitmask.BOTTOM or TileBitmask.LEFT or TileBitmask.TOP -> {
                        addCornerArc(path, TileBitmask.BOTTOM or TileBitmask.LEFT, cx, cy, edgeRadius)
                        addCornerArc(path, TileBitmask.LEFT or TileBitmask.TOP, cx, cy, edgeRadius)
                    }
                    else -> {
                        addCornerArc(path, TileBitmask.LEFT or TileBitmask.TOP, cx, cy, edgeRadius)
                        addCornerArc(path, TileBitmask.TOP or TileBitmask.RIGHT, cx, cy, edgeRadius)
                    }
                }
            } else {
                when (mask) {
                    TileBitmask.TOP or TileBitmask.RIGHT or TileBitmask.BOTTOM -> {
                        path.moveTo(topX, topY)
                        path.lineTo(bottomX, bottomY)
                        path.moveTo(cx, cy)
                        path.lineTo(rightX, rightY)
                    }
                    TileBitmask.RIGHT or TileBitmask.BOTTOM or TileBitmask.LEFT -> {
                        path.moveTo(leftX, leftY)
                        path.lineTo(rightX, rightY)
                        path.moveTo(cx, cy)
                        path.lineTo(bottomX, bottomY)
                    }
                    TileBitmask.BOTTOM or TileBitmask.LEFT or TileBitmask.TOP -> {
                        path.moveTo(topX, topY)
                        path.lineTo(bottomX, bottomY)
                        path.moveTo(cx, cy)
                        path.lineTo(leftX, leftY)
                    }
                    else -> {
                        path.moveTo(leftX, leftY)
                        path.lineTo(rightX, rightY)
                        path.moveTo(cx, cy)
                        path.lineTo(topX, topY)
                    }
                }
            }
        }
        bitCount == 4 -> {
            if (isCurved) {
                addCornerArc(path, TileBitmask.TOP or TileBitmask.RIGHT, cx, cy, edgeRadius)
                addCornerArc(path, TileBitmask.RIGHT or TileBitmask.BOTTOM, cx, cy, edgeRadius)
                addCornerArc(path, TileBitmask.BOTTOM or TileBitmask.LEFT, cx, cy, edgeRadius)
                addCornerArc(path, TileBitmask.LEFT or TileBitmask.TOP, cx, cy, edgeRadius)
            } else {
                path.moveTo(topX, topY)
                path.lineTo(bottomX, bottomY)
                path.moveTo(leftX, leftY)
                path.lineTo(rightX, rightY)
            }
        }
    }

    // Pass 1: Smooth multi-layer neon glow aura
    if (palette.hasOuterGlow) {
        val glowBoost = 1f + waveCrest * 0.65f + (if (isSolved) 0.16f else 0f)
        drawPath(
            path = path,
            color = strokeColor.copy(alpha = (0.055f + waveCrest * 0.08f).coerceAtMost(0.20f)),
            style = Stroke(
                width = baseStrokeWidth * 3.4f * glowBoost,
                cap = StrokeCap.Round,
                join = cornerJoin
            )
        )
        drawPath(
            path = path,
            color = strokeColor.copy(alpha = (0.12f + waveCrest * 0.12f).coerceAtMost(0.30f)),
            style = Stroke(
                width = baseStrokeWidth * 2.4f * glowBoost,
                cap = StrokeCap.Round,
                join = cornerJoin
            )
        )
        drawPath(
            path = path,
            color = strokeColor.copy(alpha = (0.24f + waveCrest * 0.16f).coerceAtMost(0.45f)),
            style = Stroke(
                width = baseStrokeWidth * 1.65f * glowBoost,
                cap = StrokeCap.Round,
                join = cornerJoin
            )
        )
        drawPath(
            path = path,
            color = strokeColor.copy(alpha = (0.42f + waveCrest * 0.20f).coerceAtMost(0.65f)),
            style = Stroke(
                width = baseStrokeWidth * 1.24f * glowBoost,
                cap = StrokeCap.Round,
                join = cornerJoin
            )
        )
    }

    // Pass 2: Primary pipe tube
    drawPath(
        path = path,
        color = strokeColor,
        style = Stroke(
            width = baseStrokeWidth,
            cap = StrokeCap.Round,
            join = cornerJoin
        )
    )

    // End-cap circle bulb for 1-bit terminal stubs
    if (bitCount == 1) {
        if (palette.hasOuterGlow) {
            drawCircle(
                color = strokeColor.copy(alpha = 0.22f + waveCrest * 0.18f),
                radius = endCapRadius * 1.75f,
                center = Offset(cx, cy)
            )
        }
        drawCircle(
            color = strokeColor,
            radius = endCapRadius,
            center = Offset(cx, cy)
        )
    }

    // Pass 3: Dark hollow neon tube core
    if (coreColor != null) {
        drawPath(
            path = path,
            color = coreColor,
            style = Stroke(
                width = coreStrokeWidth,
                cap = StrokeCap.Round,
                join = cornerJoin
            )
        )
        if (bitCount == 1) {
            drawCircle(
                color = coreColor,
                radius = endCapRadius * 0.50f,
                center = Offset(cx, cy)
            )
        }
    } else if (bitCount == 1) {
        drawCircle(
            color = palette.gridCellFill,
            radius = endCapRadius * 0.42f,
            center = Offset(cx, cy)
        )
    }
}

private fun addCornerArc(
    path: Path,
    mask: Int,
    cx: Float,
    cy: Float,
    h: Float
) {
    val diameter = h * 2f
    when (mask) {
        TileBitmask.TOP or TileBitmask.RIGHT -> {
            val rect = Rect(
                offset = Offset(cx, cy - diameter),
                size = Size(diameter, diameter)
            )
            path.arcTo(rect, startAngleDegrees = 90f, sweepAngleDegrees = 90f, forceMoveTo = true)
        }
        TileBitmask.RIGHT or TileBitmask.BOTTOM -> {
            val rect = Rect(
                offset = Offset(cx, cy),
                size = Size(diameter, diameter)
            )
            path.arcTo(rect, startAngleDegrees = 180f, sweepAngleDegrees = 90f, forceMoveTo = true)
        }
        TileBitmask.BOTTOM or TileBitmask.LEFT -> {
            val rect = Rect(
                offset = Offset(cx - diameter, cy),
                size = Size(diameter, diameter)
            )
            path.arcTo(rect, startAngleDegrees = 270f, sweepAngleDegrees = 90f, forceMoveTo = true)
        }
        TileBitmask.LEFT or TileBitmask.TOP -> {
            val rect = Rect(
                offset = Offset(cx - diameter, cy - diameter),
                size = Size(diameter, diameter)
            )
            path.arcTo(rect, startAngleDegrees = 0f, sweepAngleDegrees = 90f, forceMoveTo = true)
        }
    }
}

private fun addAngularCorner(
    path: Path,
    mask: Int,
    cx: Float,
    cy: Float,
    h: Float
) {
    when (mask) {
        TileBitmask.TOP or TileBitmask.RIGHT -> {
            path.moveTo(cx, cy - h)
            path.lineTo(cx, cy)
            path.lineTo(cx + h, cy)
        }
        TileBitmask.RIGHT or TileBitmask.BOTTOM -> {
            path.moveTo(cx + h, cy)
            path.lineTo(cx, cy)
            path.lineTo(cx, cy + h)
        }
        TileBitmask.BOTTOM or TileBitmask.LEFT -> {
            path.moveTo(cx, cy + h)
            path.lineTo(cx, cy)
            path.lineTo(cx - h, cy)
        }
        TileBitmask.LEFT or TileBitmask.TOP -> {
            path.moveTo(cx - h, cy)
            path.lineTo(cx, cy)
            path.lineTo(cx, cy - h)
        }
    }
}

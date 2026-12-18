package com.example.games.billiard

import androidx.compose.ui.graphics.Color
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

enum class BallSuit {
    OPEN,
    SOLIDS,
    STRIPES
}

data class PoolBall(
    val id: Int, // 0 = cue, 1..7 = solids, 8 = eight ball, 9..15 = stripes
    val x: Float,
    val y: Float,
    val vx: Float = 0f,
    val vy: Float = 0f,
    val pocketed: Boolean = false
) {
    val isCue: Boolean get() = id == 0
    val isEight: Boolean get() = id == 8
    val isSolid: Boolean get() = id in 1..7
    val isStripe: Boolean get() = id in 9..15

    val color: Color
        get() = when (id) {
            0 -> Color(0xFFF8FAFC)
            1, 9 -> Color(0xFFFACC15)
            2, 10 -> Color(0xFF2563EB)
            3, 11 -> Color(0xFFEF4444)
            4, 12 -> Color(0xFF7C3AED)
            5, 13 -> Color(0xFFF97316)
            6, 14 -> Color(0xFF16A34A)
            7, 15 -> Color(0xFF991B1B)
            8 -> Color(0xFF111827)
            else -> Color.White
        }
}

data class BilliardUiState(
    val balls: List<PoolBall> = initialRack(),
    val hasStarted: Boolean = false,
    val isVsBot: Boolean = true,
    val currentPlayer: Int = 1, // 1 or 2 (2 is Bot when isVsBot)
    val player1Suit: BallSuit = BallSuit.OPEN,
    val player2Suit: BallSuit = BallSuit.OPEN,
    val isMoving: Boolean = false,
    val isBallInHand: Boolean = false,
    val isBreakShot: Boolean = true,
    val aimAngle: Float = 0f,
    val sliderPower: Float = 0.65f,
    val statusMessage: String = "Tarik dari bola putih atau atur arah lalu Tembak!",
    val winner: Int? = null, // 1 or 2
    val winReason: String = "",
    val pocketedThisTurn: List<Int> = emptyList(),
    val cueScratchedThisTurn: Boolean = false,
    val firstBallHitId: Int? = null,
    val railHitsThisTurn: Int = 0
)

object TableGeometry {
    const val WIDTH = 2.0f
    const val HEIGHT = 1.0f
    const val BALL_RADIUS = 0.029f
    const val CORNER_POCKET_RADIUS = 0.062f
    const val SIDE_POCKET_RADIUS = 0.056f

    val POCKETS = listOf(
        Triple(0.036f, 0.036f, CORNER_POCKET_RADIUS),
        Triple(1.000f, 0.024f, SIDE_POCKET_RADIUS),
        Triple(1.964f, 0.036f, CORNER_POCKET_RADIUS),
        Triple(0.036f, 0.964f, CORNER_POCKET_RADIUS),
        Triple(1.000f, 0.976f, SIDE_POCKET_RADIUS),
        Triple(1.964f, 0.964f, CORNER_POCKET_RADIUS)
    )
}

fun initialRack(): List<PoolBall> {
    val list = mutableListOf<PoolBall>()
    // Cue ball on left kitchen
    list.add(PoolBall(id = 0, x = 0.50f, y = 0.50f))

    val r = TableGeometry.BALL_RADIUS
    val dx = r * 1.78f
    val dy = r * 2.06f
    val apexX = 1.44f
    val apexY = 0.50f

    // Standard triangle rack order with 8-ball in center (row 2, col 1)
    val rackOrder = listOf(
        1,
        9, 2,
        3, 8, 10,
        11, 4, 12, 5,
        6, 13, 14, 7, 15
    )

    var idx = 0
    for (row in 0..4) {
        val x = apexX + row * dx
        val startY = apexY - (row * dy) / 2f
        for (col in 0..row) {
            val y = startY + col * dy
            list.add(PoolBall(id = rackOrder[idx], x = x, y = y))
            idx++
        }
    }
    return list
}

class BilliardViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(BilliardUiState())
    val uiState: StateFlow<BilliardUiState> = _uiState.asStateFlow()

    private var onWinRecorded: (() -> Unit)? = null

    fun setWinCallback(callback: () -> Unit) {
        onWinRecorded = callback
    }

    fun setMode(vsBot: Boolean) {
        val s = _uiState.value
        if (s.hasStarted || s.isVsBot == vsBot) return
        _uiState.update { it.copy(isVsBot = vsBot) }
    }

    fun startGame() {
        val s = _uiState.value
        _uiState.value = BilliardUiState(
            balls = initialRack(),
            hasStarted = true,
            isVsBot = s.isVsBot,
            statusMessage = "Giliran Pemain 1 • Break Shot!"
        )
    }

    fun surrender() {
        val s = _uiState.value
        if (!s.hasStarted || s.winner != null) return
        val surrendering = if (s.isVsBot) 1 else s.currentPlayer
        val winner = if (surrendering == 1) 2 else 1
        if (winner == 1 || !s.isVsBot) {
            onWinRecorded?.invoke()
        }
        _uiState.update {
            it.copy(
                isMoving = false,
                winner = winner,
                winReason = "${playerName(surrendering, it.isVsBot)} menyerah."
            )
        }
    }

    fun returnToSetup() {
        val s = _uiState.value
        _uiState.value = BilliardUiState(
            balls = initialRack(),
            hasStarted = false,
            isVsBot = s.isVsBot,
            statusMessage = "Pilih mode lalu tekan BERMAIN"
        )
    }

    fun resetGame(vsBot: Boolean = _uiState.value.isVsBot) {
        _uiState.update {
            BilliardUiState(
                balls = initialRack(),
                hasStarted = true,
                isVsBot = vsBot,
                statusMessage = "Giliran Pemain 1 • Break Shot!"
            )
        }
    }

    fun setAimAngle(angle: Float) {
        val s = _uiState.value
        if (s.isMoving || s.winner != null || (s.isVsBot && s.currentPlayer == 2)) return
        _uiState.update { it.copy(aimAngle = angle) }
    }

    fun setSliderPower(power: Float) {
        _uiState.update { it.copy(sliderPower = power.coerceIn(0.1f, 1.0f)) }
    }

    fun aimTowardTablePoint(tx: Float, ty: Float) {
        val s = _uiState.value
        if (s.isMoving || s.winner != null || (s.isVsBot && s.currentPlayer == 2)) return
        val cue = s.balls.firstOrNull { it.isCue && !it.pocketed } ?: return
        if (s.isBallInHand) {
            placeCueBall(tx, ty)
            return
        }
        val angle = atan2(ty - cue.y, tx - cue.x)
        _uiState.update { it.copy(aimAngle = angle) }
    }

    fun placeCueBall(tx: Float, ty: Float) {
        val s = _uiState.value
        if (!s.isBallInHand || s.isMoving || s.winner != null) return
        val r = TableGeometry.BALL_RADIUS
        val cx = tx.coerceIn(r + 0.03f, TableGeometry.WIDTH - r - 0.03f)
        val cy = ty.coerceIn(r + 0.03f, TableGeometry.HEIGHT - r - 0.03f)

        val overlaps = s.balls.any { !it.isCue && !it.pocketed && hypot(it.x - cx, it.y - cy) < r * 2.15f }
        if (overlaps) return

        val updated = s.balls.map {
            if (it.isCue) it.copy(x = cx, y = cy, vx = 0f, vy = 0f, pocketed = false) else it
        }
        _uiState.update {
            it.copy(
                balls = updated,
                isBallInHand = false,
                statusMessage = "${playerName(it.currentPlayer, it.isVsBot)} siap membidik!"
            )
        }
    }

    fun shoot(angle: Float = _uiState.value.aimAngle, power: Float = _uiState.value.sliderPower) {
        val s = _uiState.value
        if (s.isMoving || s.winner != null || s.isBallInHand) return
        val speed = (power.coerceIn(0.08f, 1.0f)) * 3.1f
        val vx = cos(angle) * speed
        val vy = sin(angle) * speed

        val updated = s.balls.map {
            if (it.isCue && !it.pocketed) it.copy(vx = vx, vy = vy) else it
        }
        _uiState.update {
            it.copy(
                balls = updated,
                aimAngle = angle,
                isMoving = true,
                pocketedThisTurn = emptyList(),
                cueScratchedThisTurn = false,
                firstBallHitId = null,
                railHitsThisTurn = 0,
                statusMessage = "${playerName(it.currentPlayer, it.isVsBot)} menembak..."
            )
        }
    }

    fun stepPhysics(dtSeconds: Float) {
        val s = _uiState.value
        if (!s.isMoving || s.winner != null) return

        val clampedDt = dtSeconds.coerceIn(0.001f, 0.033f)
        val subSteps = 4
        val subDt = clampedDt / subSteps
        val r = TableGeometry.BALL_RADIUS
        val arr = s.balls.toMutableList()
        val newlyPocketed = s.pocketedThisTurn.toMutableList()
        var scratched = s.cueScratchedThisTurn
        var firstHitId = s.firstBallHitId
        var railHits = s.railHitsThisTurn

        repeat(subSteps) {
            // Move balls
            for (i in arr.indices) {
                val b = arr[i]
                if (b.pocketed) continue
                var nx = b.x + b.vx * subDt
                var ny = b.y + b.vy * subDt
                var nvx = b.vx
                var nvy = b.vy

                // Check pockets first
                var inPocket = false
                for ((px, py, pr) in TableGeometry.POCKETS) {
                    if (hypot(nx - px, ny - py) <= pr) {
                        inPocket = true
                        break
                    }
                }

                if (inPocket) {
                    if (b.isCue) {
                        scratched = true
                    } else if (!newlyPocketed.contains(b.id)) {
                        newlyPocketed.add(b.id)
                    }
                    arr[i] = b.copy(vx = 0f, vy = 0f, pocketed = true)
                    continue
                }

                // Cushion collisions (only when not inside pocket mouth)
                val nearSidePocketX = kotlin.math.abs(nx - 1.0f) < 0.06f
                val nearCornerPocket = (nx < 0.08f || nx > TableGeometry.WIDTH - 0.08f) &&
                    (ny < 0.08f || ny > TableGeometry.HEIGHT - 0.08f)

                var hitRail = false
                if (!nearCornerPocket) {
                    if (nx - r < 0.024f) {
                        nx = 0.024f + r
                        nvx = kotlin.math.abs(nvx) * 0.84f
                        hitRail = true
                    } else if (nx + r > TableGeometry.WIDTH - 0.024f) {
                        nx = TableGeometry.WIDTH - 0.024f - r
                        nvx = -kotlin.math.abs(nvx) * 0.84f
                        hitRail = true
                    }
                    if (!nearSidePocketX) {
                        if (ny - r < 0.024f) {
                            ny = 0.024f + r
                            nvy = kotlin.math.abs(nvy) * 0.84f
                            hitRail = true
                        } else if (ny + r > TableGeometry.HEIGHT - 0.024f) {
                            ny = TableGeometry.HEIGHT - 0.024f - r
                            nvy = -kotlin.math.abs(nvy) * 0.84f
                            hitRail = true
                        }
                    }
                }
                if (hitRail && (!b.isCue || firstHitId != null)) {
                    railHits++
                }

                // Friction
                val damp = exp(-1.22f * subDt)
                nvx *= damp
                nvy *= damp
                if (hypot(nvx, nvy) < 0.012f) {
                    nvx = 0f
                    nvy = 0f
                }

                arr[i] = b.copy(x = nx, y = ny, vx = nvx, vy = nvy)
            }

            // Elastic ball-ball collisions
            for (i in 0 until arr.size) {
                val a = arr[i]
                if (a.pocketed) continue
                for (j in i + 1 until arr.size) {
                    val b = arr[j]
                    if (b.pocketed) continue
                    val dx = b.x - a.x
                    val dy = b.y - a.y
                    val dist = hypot(dx, dy)
                    val minDist = r * 2f
                    if (dist < minDist && dist > 0.00001f) {
                        if (firstHitId == null) {
                            if (a.isCue) firstHitId = b.id
                            else if (b.isCue) firstHitId = a.id
                        }
                        val nx = dx / dist
                        val ny = dy / dist
                        val overlap = (minDist - dist) * 0.5f

                        val ax = a.x - nx * overlap
                        val ay = a.y - ny * overlap
                        val bx = b.x + nx * overlap
                        val by = b.y + ny * overlap

                        val rvx = b.vx - a.vx
                        val rvy = b.vy - a.vy
                        val velAlongNormal = rvx * nx + rvy * ny

                        var avx = a.vx
                        var avy = a.vy
                        var bvx = b.vx
                        var bvy = b.vy

                        if (velAlongNormal < 0f) {
                            val restitution = 0.94f
                            val impulse = -(1f + restitution) * velAlongNormal * 0.5f
                            avx -= impulse * nx
                            avy -= impulse * ny
                            bvx += impulse * nx
                            bvy += impulse * ny
                        }

                        arr[i] = a.copy(x = ax, y = ay, vx = avx, vy = avy)
                        arr[j] = b.copy(x = bx, y = by, vx = bvx, vy = bvy)
                    }
                }
            }
        }

        val stillMoving = arr.any { !it.pocketed && (it.vx != 0f || it.vy != 0f) }
        if (stillMoving) {
            _uiState.update {
                it.copy(
                    balls = arr,
                    pocketedThisTurn = newlyPocketed,
                    cueScratchedThisTurn = scratched,
                    firstBallHitId = firstHitId,
                    railHitsThisTurn = railHits
                )
            }
        } else {
            finishTurn(arr, newlyPocketed, scratched, firstHitId, railHits)
        }
    }

    private fun finishTurn(
        finalBalls: List<PoolBall>,
        pocketedIds: List<Int>,
        scratched: Boolean,
        firstHitId: Int?,
        railHits: Int
    ) {
        val s = _uiState.value
        val cur = s.currentPlayer
        val other = if (cur == 1) 2 else 1
        var p1Suit = s.player1Suit
        var p2Suit = s.player2Suit
        var workingBalls = finalBalls

        val curSuitBefore = if (cur == 1) p1Suit else p2Suit
        val solidsLeft = workingBalls.count { it.isSolid && !it.pocketed }
        val stripesLeft = workingBalls.count { it.isStripe && !it.pocketed }

        // Evaluate official 8-Ball fouls
        val noBallHit = firstHitId == null
        val wrongFirstHit = if (!s.isBreakShot && firstHitId != null) {
            when (curSuitBefore) {
                BallSuit.OPEN -> firstHitId == 8
                BallSuit.SOLIDS -> if (solidsLeft > 0) firstHitId !in 1..7 else firstHitId != 8
                BallSuit.STRIPES -> if (stripesLeft > 0) firstHitId !in 9..15 else firstHitId != 8
            }
        } else {
            false
        }
        val noRailFoul = if (s.isBreakShot) {
            pocketedIds.isEmpty() && railHits < 4
        } else {
            pocketedIds.isEmpty() && firstHitId != null && railHits == 0
        }
        val isFoul = scratched || noBallHit || wrongFirstHit || noRailFoul

        // Check 8-ball pocketed
        var reSpottedEight = false
        if (pocketedIds.contains(8)) {
            if (s.isBreakShot) {
                // Official WPA 8-Ball: 8-ball on break is re-spotted on foot spot (not a loss)
                val spot = findSafeFootSpot(workingBalls)
                workingBalls = workingBalls.map {
                    if (it.isEight) it.copy(x = spot.first, y = spot.second, vx = 0f, vy = 0f, pocketed = false) else it
                }
                reSpottedEight = true
            } else {
                val remainingOwn = when (curSuitBefore) {
                    BallSuit.OPEN -> 1
                    BallSuit.SOLIDS -> solidsLeft
                    BallSuit.STRIPES -> stripesLeft
                }
                val won = remainingOwn == 0 && !isFoul
                val winner = if (won) cur else other
                val reason = when {
                    won -> "${playerName(cur, s.isVsBot)} memasukkan bola 8 secara sah!"
                    scratched -> "${playerName(cur, s.isVsBot)} scratch saat memasukkan bola 8."
                    isFoul -> "${playerName(cur, s.isVsBot)} melakukan foul saat memasukkan bola 8."
                    else -> "${playerName(cur, s.isVsBot)} memasukkan bola 8 terlalu cepat!"
                }
                if (winner == 1 || !s.isVsBot) {
                    onWinRecorded?.invoke()
                }
                _uiState.update {
                    it.copy(
                        balls = workingBalls,
                        isMoving = false,
                        winner = winner,
                        winReason = reason,
                        statusMessage = reason
                    )
                }
                return
            }
        }

        // Assign suits after break shot only on a legal shot
        val nonEightPocketed = pocketedIds.filter { it != 8 }
        if (!isFoul && p1Suit == BallSuit.OPEN && nonEightPocketed.isNotEmpty() && !s.isBreakShot) {
            val firstId = nonEightPocketed.first()
            val chosen = if (firstId in 1..7) BallSuit.SOLIDS else BallSuit.STRIPES
            if (cur == 1) {
                p1Suit = chosen
                p2Suit = if (chosen == BallSuit.SOLIDS) BallSuit.STRIPES else BallSuit.SOLIDS
            } else {
                p2Suit = chosen
                p1Suit = if (chosen == BallSuit.SOLIDS) BallSuit.STRIPES else BallSuit.SOLIDS
            }
        }

        // Determine if current player keeps turn
        val curSuitAfter = if (cur == 1) p1Suit else p2Suit
        val pocketedOwn = when (curSuitAfter) {
            BallSuit.OPEN -> nonEightPocketed.isNotEmpty()
            BallSuit.SOLIDS -> nonEightPocketed.any { it in 1..7 }
            BallSuit.STRIPES -> nonEightPocketed.any { it in 9..15 }
        }

        val nextPlayer = if (!isFoul && (pocketedOwn || (s.isBreakShot && reSpottedEight))) cur else other

        if (scratched) {
            val safeSpot = findSafeCueSpot(workingBalls)
            workingBalls = workingBalls.map {
                if (it.isCue) it.copy(x = safeSpot.first, y = safeSpot.second, vx = 0f, vy = 0f, pocketed = false) else it
            }
        }

        val foulReason = when {
            scratched -> "Foul (Scratch)! ${playerName(nextPlayer, s.isVsBot)} dapat Ball-in-Hand."
            noBallHit -> "Foul (Tidak menyentuh bola)! ${playerName(nextPlayer, s.isVsBot)} dapat Ball-in-Hand."
            wrongFirstHit -> "Foul (Salah bola pertama)! ${playerName(nextPlayer, s.isVsBot)} dapat Ball-in-Hand."
            noRailFoul -> if (s.isBreakShot) {
                "Break tidak sah (<4 bola ke ban)! ${playerName(nextPlayer, s.isVsBot)} dapat Ball-in-Hand."
            } else {
                "Foul (Tidak menyentuh ban)! ${playerName(nextPlayer, s.isVsBot)} dapat Ball-in-Hand."
            }
            else -> null
        }

        val status = when {
            foulReason != null -> foulReason
            reSpottedEight -> "Bola 8 masuk saat break & diletakkan ulang! Lanjut ${playerName(nextPlayer, s.isVsBot)}."
            pocketedOwn -> "${playerName(cur, s.isVsBot)} masuk bola! Lanjut menembak."
            else -> "Giliran ${playerName(nextPlayer, s.isVsBot)}."
        }

        _uiState.update {
            it.copy(
                balls = workingBalls,
                isMoving = false,
                isBreakShot = false,
                currentPlayer = nextPlayer,
                player1Suit = p1Suit,
                player2Suit = p2Suit,
                isBallInHand = isFoul,
                statusMessage = status
            )
        }

        if (s.isVsBot && nextPlayer == 2) {
            triggerBotTurn()
        }
    }

    private fun findSafeFootSpot(balls: List<PoolBall>): Pair<Float, Float> {
        val r = TableGeometry.BALL_RADIUS
        for (step in 0..8) {
            val cx = 1.44f + step * r * 1.1f
            val cy = 0.50f
            val blocked = balls.any { !it.isEight && !it.pocketed && hypot(it.x - cx, it.y - cy) < r * 2.15f }
            if (!blocked) return cx to cy
        }
        return 1.44f to 0.50f
    }

    private fun findSafeCueSpot(balls: List<PoolBall>): Pair<Float, Float> {
        val r = TableGeometry.BALL_RADIUS
        val candidates = listOf(
            0.45f to 0.50f,
            0.35f to 0.35f,
            0.35f to 0.65f,
            0.60f to 0.50f,
            1.00f to 0.50f
        )
        for ((cx, cy) in candidates) {
            val blocked = balls.any { !it.isCue && !it.pocketed && hypot(it.x - cx, it.y - cy) < r * 2.2f }
            if (!blocked) return cx to cy
        }
        return 0.25f to 0.50f
    }

    private fun triggerBotTurn() {
        viewModelScope.launch {
            delay(850)
            val s = _uiState.value
            if (s.winner != null || !s.isVsBot || s.currentPlayer != 2 || s.isMoving) return@launch

            if (s.isBallInHand) {
                val safe = findSafeCueSpot(s.balls)
                placeCueBall(safe.first, safe.second)
                delay(450)
            }

            val latest = _uiState.value
            val cue = latest.balls.firstOrNull { it.isCue && !it.pocketed } ?: return@launch
            val botSuit = latest.player2Suit
            val targets = when (botSuit) {
                BallSuit.OPEN -> latest.balls.filter { !it.isCue && !it.isEight && !it.pocketed }
                BallSuit.SOLIDS -> {
                    val solids = latest.balls.filter { it.isSolid && !it.pocketed }
                    solids.ifEmpty { latest.balls.filter { it.isEight && !it.pocketed } }
                }
                BallSuit.STRIPES -> {
                    val stripes = latest.balls.filter { it.isStripe && !it.pocketed }
                    stripes.ifEmpty { latest.balls.filter { it.isEight && !it.pocketed } }
                }
            }

            var bestAngle = 0f
            var bestScore = -1f
            var bestPower = 0.65f

            for (target in targets) {
                for ((px, py, _) in TableGeometry.POCKETS) {
                    val toPocketX = px - target.x
                    val toPocketY = py - target.y
                    val pocketDist = hypot(toPocketX, toPocketY)
                    if (pocketDist < 0.01f) continue
                    val ux = toPocketX / pocketDist
                    val uy = toPocketY / pocketDist

                    // Ghost ball position
                    val ghostX = target.x - ux * (TableGeometry.BALL_RADIUS * 2f)
                    val ghostY = target.y - uy * (TableGeometry.BALL_RADIUS * 2f)
                    if (ghostX < 0.04f || ghostX > TableGeometry.WIDTH - 0.04f ||
                        ghostY < 0.04f || ghostY > TableGeometry.HEIGHT - 0.04f
                    ) continue

                    val cueToGhostX = ghostX - cue.x
                    val cueToGhostY = ghostY - cue.y
                    val cueDist = hypot(cueToGhostX, cueToGhostY)
                    if (cueDist < 0.01f) continue
                    val cux = cueToGhostX / cueDist
                    val cuy = cueToGhostY / cueDist

                    val alignment = cux * ux + cuy * uy
                    if (alignment < 0.28f) continue

                    // Penalize obstructed path
                    val blocked = latest.balls.any { other ->
                        if (other.id == cue.id || other.id == target.id || other.pocketed) return@any false
                        pointToSegmentDist(other.x, other.y, cue.x, cue.y, ghostX, ghostY) < TableGeometry.BALL_RADIUS * 1.95f
                    }
                    val score = alignment / (1f + pocketDist + cueDist * 0.5f) - if (blocked) 0.9f else 0f
                    if (score > bestScore) {
                        bestScore = score
                        bestAngle = atan2(cueToGhostY, cueToGhostX)
                        bestPower = (0.45f + (cueDist + pocketDist) * 0.22f).coerceIn(0.45f, 0.88f)
                    }
                }
            }

            if (bestScore <= 0f && targets.isNotEmpty()) {
                val fallback = targets.random()
                bestAngle = atan2(fallback.y - cue.y, fallback.x - cue.x)
                bestPower = 0.65f
            } else {
                // Slight natural variance
                bestAngle += (Random.nextFloat() - 0.5f) * (PI.toFloat() / 90f)
            }

            shoot(bestAngle, bestPower)
        }
    }

    private fun pointToSegmentDist(px: Float, py: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        val dx = x2 - x1
        val dy = y2 - y1
        val lenSq = dx * dx + dy * dy
        if (lenSq == 0f) return hypot(px - x1, py - y1)
        val t = (((px - x1) * dx + (py - y1) * dy) / lenSq).coerceIn(0f, 1f)
        return hypot(px - (x1 + t * dx), py - (y1 + t * dy))
    }

    private fun playerName(player: Int, isVsBot: Boolean): String =
        if (player == 1) "Pemain 1" else if (isVsBot) "Bot" else "Pemain 2"
}

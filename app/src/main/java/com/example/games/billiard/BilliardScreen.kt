package com.example.games.billiard

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SportsBaseball
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.LocalSoundManager
import com.example.audio.SfxType
import com.example.ui.components.GameResultOverlay
import com.example.ui.components.GameTopBar
import com.example.ui.components.LockedModeBadge
import com.example.ui.components.SurrenderButton
import com.example.ui.components.VersusSetupOverlay
import com.example.ui.theme.ArcadeBg
import com.example.ui.theme.ArcadeBorder
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ArcadeSurfaceElevated
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun BilliardScreen(
    onBack: () -> Unit,
    onRecordWin: () -> Unit,
    viewModel: BilliardViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sound = LocalSoundManager.current

    LaunchedEffect(Unit) {
        viewModel.setWinCallback(onRecordWin)
    }

    val isMatchActive = state.hasStarted && state.winner == null
    BackHandler(enabled = isMatchActive) {
        // Locked during active match until surrender or completion
    }

    LaunchedEffect(state.pocketedThisTurn.size) {
        if (state.hasStarted && state.pocketedThisTurn.isNotEmpty()) {
            sound.playSfx(SfxType.CAPTURE)
        }
    }

    LaunchedEffect(state.isBallInHand) {
        if (state.hasStarted && state.isBallInHand) {
            sound.playSfx(SfxType.WRONG)
        }
    }

    // 60 FPS Physics Loop when balls are in motion
    LaunchedEffect(state.isMoving) {
        if (!state.isMoving) return@LaunchedEffect
        sound.playSfx(SfxType.BALL_HIT)
        var lastNanos = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val dt = (now - lastNanos) / 1_000_000_000f
            lastNanos = now
            viewModel.stepPhysics(dt)
            if (!viewModel.uiState.value.isMoving) break
        }
    }

    var dragStart by remember { mutableStateOf<Offset?>(null) }
    var dragCurrent by remember { mutableStateOf<Offset?>(null) }
    var activePullPower by remember { mutableFloatStateOf(0f) }

    val isPlayerTurn = isMatchActive && !state.isMoving && !(state.isVsBot && state.currentPlayer == 2)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeBg)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GameTopBar(
                title = "8-Ball Offline",
                subtitle = state.statusMessage,
                accentColor = BrandEmerald,
                onBack = onBack,
                canExit = !isMatchActive,
                onRestart = null,
                trailingContent = {
                    val p2Label = if (state.isVsBot) "Bot" else "P2"
                    SuitBadge(
                        playerLabel = "P1",
                        suit = state.player1Suit,
                        isActive = state.currentPlayer == 1 && isMatchActive,
                        balls = state.balls
                    )
                    SuitBadge(
                        playerLabel = p2Label,
                        suit = state.player2Suit,
                        isActive = state.currentPlayer == 2 && isMatchActive,
                        balls = state.balls
                    )
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left Control Panel (Mode Locked + Surrender during active play)
                Surface(
                    color = ArcadeSurface,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, ArcadeBorder),
                    modifier = Modifier
                        .width(220.dp)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            LockedModeBadge(
                                modeLabel = if (state.isVsBot) "Lawan Bot" else "2 Pemain (Sama Orang)",
                                accentColor = BrandEmerald
                            )

                            Surface(
                                color = ArcadeSurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (state.isBallInHand) BrandAmber else ArcadeBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = if (state.isBallInHand) "BALL-IN-HAND" else "CARA MAIN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (state.isBallInHand) BrandAmber else BrandEmerald
                                    )
                                    Text(
                                        text = if (state.isBallInHand) {
                                            "Ketuk meja untuk meletakkan bola putih di posisi aman."
                                        } else {
                                            "Tarik mundur di meja lalu lepas, atau ketuk arah & tekan Tembak."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Kekuatan",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                                Text(
                                    text = "${(state.sliderPower * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = BrandEmerald
                                )
                            }
                            Slider(
                                value = state.sliderPower,
                                onValueChange = { viewModel.setSliderPower(it) },
                                valueRange = 0.12f..1.0f,
                                enabled = isPlayerTurn && !state.isBallInHand,
                                colors = SliderDefaults.colors(
                                    thumbColor = BrandEmerald,
                                    activeTrackColor = BrandEmerald
                                ),
                                modifier = Modifier.testTag("billiard_power_slider")
                            )
                            Button(
                                onClick = { viewModel.shoot() },
                                enabled = isPlayerTurn && !state.isBallInHand,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrandEmerald,
                                    contentColor = Color.White
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("billiard_shoot_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.SportsBaseball,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Tembak!", style = MaterialTheme.typography.labelLarge)
                            }
                            if (isMatchActive) {
                                SurrenderButton(onSurrender = { viewModel.surrender() })
                            }
                        }
                    }
                }

                // Right Billiard Table Canvas
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    val railPad = 18.dp
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .aspectRatio(2.0f, matchHeightConstraintsFirst = maxWidth > maxHeight * 2f)
                            .clip(RoundedCornerShape(22.dp))
                            .pointerInput(isPlayerTurn, state.isBallInHand) {
                                if (!isPlayerTurn) return@pointerInput
                                detectTapGestures { offset ->
                                    val padPx = railPad.toPx()
                                    val feltW = size.width - padPx * 2f
                                    val feltH = size.height - padPx * 2f
                                    if (feltW <= 0f || feltH <= 0f) return@detectTapGestures
                                    val tx = ((offset.x - padPx) / feltW) * TableGeometry.WIDTH
                                    val ty = ((offset.y - padPx) / feltH) * TableGeometry.HEIGHT
                                    viewModel.aimTowardTablePoint(tx, ty)
                                }
                            }
                            .pointerInput(isPlayerTurn, state.isBallInHand) {
                                if (!isPlayerTurn) return@pointerInput
                                detectDragGestures(
                                    onDragStart = { start ->
                                        if (state.isBallInHand) {
                                            val padPx = railPad.toPx()
                                            val feltW = size.width - padPx * 2f
                                            val feltH = size.height - padPx * 2f
                                            val tx = ((start.x - padPx) / feltW) * TableGeometry.WIDTH
                                            val ty = ((start.y - padPx) / feltH) * TableGeometry.HEIGHT
                                            viewModel.placeCueBall(tx, ty)
                                        } else {
                                            dragStart = start
                                            dragCurrent = start
                                            activePullPower = 0f
                                        }
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        if (state.isBallInHand) {
                                            val padPx = railPad.toPx()
                                            val feltW = size.width - padPx * 2f
                                            val feltH = size.height - padPx * 2f
                                            val tx = ((change.position.x - padPx) / feltW) * TableGeometry.WIDTH
                                            val ty = ((change.position.y - padPx) / feltH) * TableGeometry.HEIGHT
                                            viewModel.placeCueBall(tx, ty)
                                        } else {
                                            dragCurrent = change.position
                                            val s = dragStart
                                            if (s != null) {
                                                val dx = s.x - change.position.x
                                                val dy = s.y - change.position.y
                                                val dist = hypot(dx, dy)
                                                if (dist > 14f) {
                                                    val angle = atan2(dy, dx)
                                                    val p = (dist / (size.width * 0.25f)).coerceIn(0.08f, 1.0f)
                                                    activePullPower = p
                                                    viewModel.setAimAngle(angle)
                                                } else {
                                                    activePullPower = 0f
                                                }
                                            }
                                        }
                                    },
                                    onDragEnd = {
                                        if (!state.isBallInHand && activePullPower >= 0.08f) {
                                            viewModel.shoot(state.aimAngle, activePullPower)
                                        }
                                        dragStart = null
                                        dragCurrent = null
                                        activePullPower = 0f
                                    },
                                    onDragCancel = {
                                        dragStart = null
                                        dragCurrent = null
                                        activePullPower = 0f
                                    }
                                )
                            }
                            .testTag("billiard_table_canvas")
                    ) {
                        val padPx = railPad.toPx()
                        val feltW = size.width - padPx * 2f
                        val feltH = size.height - padPx * 2f
                        val scaleX = feltW / TableGeometry.WIDTH
                        val scaleY = feltH / TableGeometry.HEIGHT

                        fun toScreen(tx: Float, ty: Float): Offset =
                            Offset(padPx + tx * scaleX, padPx + ty * scaleY)

                        drawRoundRect(
                            brush = Brush.linearGradient(
                                listOf(Color(0xFF5C2D16), Color(0xFF3E1C0D), Color(0xFF5C2D16))
                            ),
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = CornerRadius(24f, 24f)
                        )

                        drawRoundRect(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFF0F766E), Color(0xFF065F46), Color(0xFF064E3B)),
                                center = Offset(size.width / 2f, size.height / 2f),
                                radius = size.width * 0.65f
                            ),
                            topLeft = Offset(padPx, padPx),
                            size = Size(feltW, feltH),
                            cornerRadius = CornerRadius(14f, 14f)
                        )

                        drawLine(
                            color = Color.White.copy(alpha = 0.14f),
                            start = toScreen(0.50f, 0.04f),
                            end = toScreen(0.50f, 0.96f),
                            strokeWidth = 2f
                        )

                        for (i in 1..7) {
                            if (i == 4) continue
                            val x = padPx + (feltW * i / 8f)
                            drawCircle(Color(0xFFFDE68A).copy(alpha = 0.7f), radius = 3.5f, center = Offset(x, padPx * 0.5f))
                            drawCircle(Color(0xFFFDE68A).copy(alpha = 0.7f), radius = 3.5f, center = Offset(x, size.height - padPx * 0.5f))
                        }

                        TableGeometry.POCKETS.forEach { (px, py, pr) ->
                            val center = toScreen(px, py)
                            val rad = pr * scaleX
                            drawCircle(color = Color(0xFF1F2937), radius = rad * 1.15f, center = center)
                            drawCircle(color = Color(0xFF030712), radius = rad * 0.92f, center = center)
                        }

                        val cue = state.balls.firstOrNull { it.isCue && !it.pocketed }
                        if (cue != null && isPlayerTurn && !state.isBallInHand) {
                            val cueCenter = toScreen(cue.x, cue.y)
                            val dirX = cos(state.aimAngle)
                            val dirY = sin(state.aimAngle)

                            val rayLen = feltW * 0.52f
                            val endPt = Offset(cueCenter.x + dirX * rayLen, cueCenter.y + dirY * rayLen)

                            drawLine(
                                color = Color.White.copy(alpha = 0.65f),
                                start = cueCenter,
                                end = endPt,
                                strokeWidth = 2.5f,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                            )

                            val pullDist = (if (activePullPower > 0f) activePullPower else state.sliderPower * 0.4f) * 44f
                            val stickStart = Offset(
                                cueCenter.x - dirX * (TableGeometry.BALL_RADIUS * scaleX + 10f + pullDist),
                                cueCenter.y - dirY * (TableGeometry.BALL_RADIUS * scaleY + 10f + pullDist)
                            )
                            val stickEnd = Offset(
                                stickStart.x - dirX * 155f,
                                stickStart.y - dirY * 155f
                            )
                            drawLine(
                                color = Color(0xFFFDE68A),
                                start = stickStart,
                                end = stickEnd,
                                strokeWidth = 7f,
                                cap = StrokeCap.Round
                            )
                            drawLine(
                                color = BrandCyan,
                                start = stickStart,
                                end = Offset(stickStart.x - dirX * 10f, stickStart.y - dirY * 10f),
                                strokeWidth = 7f,
                                cap = StrokeCap.Round
                            )
                        }

                        val ballRadiusPx = TableGeometry.BALL_RADIUS * scaleX
                        state.balls.filter { !it.pocketed }.forEach { ball ->
                            val c = toScreen(ball.x, ball.y)
                            drawCircle(
                                color = Color.Black.copy(alpha = 0.32f),
                                radius = ballRadiusPx,
                                center = Offset(c.x + 2.5f, c.y + 3f)
                            )
                            drawCircle(
                                color = if (ball.isStripe) Color(0xFFF8FAFC) else ball.color,
                                radius = ballRadiusPx,
                                center = c
                            )
                            if (ball.isStripe) {
                                drawCircle(
                                    color = ball.color,
                                    radius = ballRadiusPx * 0.72f,
                                    center = c,
                                    style = Stroke(width = ballRadiusPx * 0.45f)
                                )
                            }
                            if (!ball.isCue) {
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.92f),
                                    radius = ballRadiusPx * 0.38f,
                                    center = c
                                )
                                if (ball.isEight) {
                                    drawCircle(
                                        color = Color.Black,
                                        radius = ballRadiusPx * 0.14f,
                                        center = Offset(c.x, c.y - ballRadiusPx * 0.1f),
                                        style = Stroke(width = 1.6f)
                                    )
                                    drawCircle(
                                        color = Color.Black,
                                        radius = ballRadiusPx * 0.15f,
                                        center = Offset(c.x, c.y + ballRadiusPx * 0.12f),
                                        style = Stroke(width = 1.6f)
                                    )
                                }
                            } else if (state.isBallInHand) {
                                drawCircle(
                                    color = BrandAmber,
                                    radius = ballRadiusPx + 5f,
                                    center = c,
                                    style = Stroke(width = 2.5f)
                                )
                            }
                            drawCircle(
                                color = Color.White.copy(alpha = 0.35f),
                                radius = ballRadiusPx * 0.28f,
                                center = Offset(c.x - ballRadiusPx * 0.32f, c.y - ballRadiusPx * 0.32f)
                            )
                        }
                    }
                }
            }
        }

        // Pre-Game Setup Overlay (must choose Sama Orang or Lawan Bot then press BERMAIN)
        VersusSetupOverlay(
            visible = !state.hasStarted && state.winner == null,
            gameTitle = "8-Ball Offline",
            subtitle = "Pilih lawan main kamu sebelum memulai pertandingan billiard.",
            isVsBot = state.isVsBot,
            onSelectVsBot = { viewModel.setMode(it) },
            accentColor = BrandEmerald,
            onStartGame = { viewModel.startGame() },
            onBackToLobby = onBack
        )

        val winner = state.winner
        if (winner != null) {
            val isHumanVictory = winner == 1 || !state.isVsBot
            val winnerName = if (winner == 1) "Pemain 1" else if (state.isVsBot) "Bot" else "Pemain 2"
            GameResultOverlay(
                visible = true,
                isVictory = isHumanVictory,
                title = "$winnerName Menang!",
                message = state.winReason,
                accentColor = BrandEmerald,
                playAgainLabel = "Pilih Mode",
                onPlayAgain = { viewModel.returnToSetup() },
                onBackToLobby = onBack
            )
        }
    }
}

@Composable
private fun SuitBadge(
    playerLabel: String,
    suit: BallSuit,
    isActive: Boolean,
    balls: List<PoolBall>
) {
    val remaining = when (suit) {
        BallSuit.OPEN -> 7
        BallSuit.SOLIDS -> balls.count { it.isSolid && !it.pocketed }
        BallSuit.STRIPES -> balls.count { it.isStripe && !it.pocketed }
    }
    val suitText = when (suit) {
        BallSuit.OPEN -> "Bebas"
        BallSuit.SOLIDS -> "Solid ($remaining)"
        BallSuit.STRIPES -> "Stripe ($remaining)"
    }
    Surface(
        color = if (isActive) BrandEmerald.copy(alpha = 0.22f) else ArcadeSurfaceElevated,
        border = BorderStroke(1.dp, if (isActive) BrandEmerald else ArcadeBorder),
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (isActive) BrandEmerald else TextSecondary)
            )
            Text(
                text = "$playerLabel: $suitText",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (isActive) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

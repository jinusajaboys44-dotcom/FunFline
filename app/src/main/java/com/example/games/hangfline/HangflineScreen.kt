package com.example.games.hangfline

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.audio.LocalSoundManager
import com.example.audio.SfxType
import com.example.games.words.WordCategory
import com.example.games.words.WordKeyboard
import com.example.ui.components.GameResultOverlay
import com.example.ui.components.GameTopBar
import com.example.ui.components.LockedModeBadge
import com.example.ui.components.SoloStartOverlay
import com.example.ui.theme.ArcadeBg
import com.example.ui.theme.ArcadeBorder
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ArcadeSurfaceElevated
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCrimson
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandPink
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun HangflineScreen(
    onBack: () -> Unit,
    onRecordWin: () -> Unit,
    viewModel: HangflineViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sound = LocalSoundManager.current

    LaunchedEffect(Unit) {
        viewModel.setWinCallback(onRecordWin)
    }

    var prevMistakes by remember { mutableIntStateOf(0) }
    var prevGuessedSize by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.guessedLetters.size, state.mistakes, state.hasStarted) {
        if (!state.hasStarted) {
            prevMistakes = 0
            prevGuessedSize = 0
            return@LaunchedEffect
        }
        if (state.guessedLetters.size > prevGuessedSize && state.status == HangflineStatus.PLAYING) {
            sound.playSfx(if (state.mistakes > prevMistakes) SfxType.WRONG else SfxType.CORRECT)
        }
        prevMistakes = state.mistakes
        prevGuessedSize = state.guessedLetters.size
    }

    val isPlayingActive = state.hasStarted && state.status == HangflineStatus.PLAYING

    BackHandler(enabled = isPlayingActive) {
        // Locked until the solo round finishes
    }

    // Only animate rope sway while stickman is visible and game is active (saves battery/GPU)
    val sway = if (isPlayingActive && state.mistakes >= 1) {
        val infiniteTransition = rememberInfiniteTransition(label = "gallows_sway")
        val v by infiniteTransition.animateFloat(
            initialValue = -1f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1800, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "sway"
        )
        v
    } else 0f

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
                title = "Hangfline",
                subtitle = if (isPlayingActive) {
                    "1 Pemain • Selesaikan tebakan sebelum keluar"
                } else {
                    "1 Pemain • Tebak kata sebelum orang lidi selesai digantung"
                },
                accentColor = BrandPink,
                onBack = onBack,
                canExit = !isPlayingActive,
                onRestart = null,
                trailingContent = {
                    Surface(
                        color = BrandPink.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, BrandPink.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Person, null, tint = BrandPink, modifier = Modifier.size(14.dp))
                            Text(
                                text = "1 Pemain",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandPink
                            )
                        }
                    }
                    Surface(
                        color = ArcadeSurfaceElevated,
                        border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.LocalFireDepartment, null, tint = BrandAmber, modifier = Modifier.size(14.dp))
                            Text(
                                text = "Streak ${state.streak}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandAmber
                            )
                        }
                    }
                }
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Left Panel: Gallows & Mistake Counter
                Surface(
                    color = ArcadeSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, ArcadeBorder),
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Tiang Gantungan",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary
                            )
                            Surface(
                                color = if (state.mistakes >= 4) BrandCrimson.copy(alpha = 0.2f) else ArcadeSurfaceElevated,
                                border = BorderStroke(
                                    1.dp,
                                    if (state.mistakes >= 4) BrandCrimson else ArcadeBorder
                                ),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "Salah: ${state.mistakes}/${state.maxMistakes}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (state.mistakes >= 4) BrandCrimson else TextPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .padding(8.dp)
                                .testTag("hangfline_canvas")
                        ) {
                            val w = size.width
                            val h = size.height
                            val baseY = h * 0.88f
                            val poleX = w * 0.26f
                            val topY = h * 0.12f
                            val ropeX = w * 0.64f
                            val ropeTopY = topY
                            val ropeBottomY = h * 0.27f

                            val gallowsColor = Color(0xFF94A3B8)
                            drawLine(gallowsColor, Offset(w * 0.12f, baseY), Offset(w * 0.44f, baseY), strokeWidth = 10f, cap = StrokeCap.Round)
                            drawLine(gallowsColor, Offset(poleX, baseY), Offset(poleX, topY), strokeWidth = 10f, cap = StrokeCap.Round)
                            drawLine(gallowsColor, Offset(poleX, topY), Offset(ropeX, topY), strokeWidth = 10f, cap = StrokeCap.Round)
                            drawLine(gallowsColor, Offset(poleX, h * 0.28f), Offset(poleX + (ropeX - poleX) * 0.35f, topY), strokeWidth = 7f, cap = StrokeCap.Round)

                            val swayOffset = sway * 4.5f
                            val headCx = ropeX + swayOffset
                            val headR = minOf(w, h) * 0.085f
                            val headCy = ropeBottomY + headR

                            drawLine(BrandAmber, Offset(ropeX, ropeTopY), Offset(headCx, ropeBottomY), strokeWidth = 5f, cap = StrokeCap.Round)

                            val stickColor = if (state.status == HangflineStatus.LOST) BrandCrimson else BrandPink
                            val stickWidth = 7f

                            if (state.mistakes >= 1) {
                                drawCircle(
                                    color = stickColor,
                                    radius = headR,
                                    center = Offset(headCx, headCy),
                                    style = Stroke(width = stickWidth)
                                )
                                if (state.status == HangflineStatus.LOST) {
                                    val ex = headR * 0.32f
                                    val ey = headCy - headR * 0.15f
                                    val er = headR * 0.15f
                                    drawLine(stickColor, Offset(headCx - ex - er, ey - er), Offset(headCx - ex + er, ey + er), strokeWidth = 3f)
                                    drawLine(stickColor, Offset(headCx - ex + er, ey - er), Offset(headCx - ex - er, ey + er), strokeWidth = 3f)
                                    drawLine(stickColor, Offset(headCx + ex - er, ey - er), Offset(headCx + ex + er, ey + er), strokeWidth = 3f)
                                    drawLine(stickColor, Offset(headCx + ex + er, ey - er), Offset(headCx + ex - er, ey + er), strokeWidth = 3f)
                                } else {
                                    drawCircle(stickColor, radius = 3.5f, center = Offset(headCx - headR * 0.32f, headCy - headR * 0.15f))
                                    drawCircle(stickColor, radius = 3.5f, center = Offset(headCx + headR * 0.32f, headCy - headR * 0.15f))
                                }
                            }

                            val neckY = headCy + headR
                            val hipY = neckY + h * 0.25f

                            if (state.mistakes >= 2) {
                                drawLine(stickColor, Offset(headCx, neckY), Offset(headCx, hipY), strokeWidth = stickWidth, cap = StrokeCap.Round)
                            }
                            val shoulderY = neckY + h * 0.06f
                            if (state.mistakes >= 3) {
                                drawLine(stickColor, Offset(headCx, shoulderY), Offset(headCx - w * 0.11f, shoulderY + h * 0.12f), strokeWidth = stickWidth, cap = StrokeCap.Round)
                            }
                            if (state.mistakes >= 4) {
                                drawLine(stickColor, Offset(headCx, shoulderY), Offset(headCx + w * 0.11f, shoulderY + h * 0.12f), strokeWidth = stickWidth, cap = StrokeCap.Round)
                            }
                            if (state.mistakes >= 5) {
                                drawLine(stickColor, Offset(headCx, hipY), Offset(headCx - w * 0.10f, hipY + h * 0.16f), strokeWidth = stickWidth, cap = StrokeCap.Round)
                            }
                            if (state.mistakes >= 6) {
                                drawLine(stickColor, Offset(headCx, hipY), Offset(headCx + w * 0.10f, hipY + h * 0.16f), strokeWidth = stickWidth, cap = StrokeCap.Round)
                            }
                        }

                        LockedModeBadge(
                            modeLabel = "1 Pemain • Kategori: ${state.category.label}",
                            accentColor = BrandPink
                        )
                    }
                }

                // Right Panel: Word Slots, Clue & QWERTY Keyboard
                Surface(
                    color = ArcadeSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, ArcadeBorder),
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = ArcadeSurfaceElevated,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, ArcadeBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                    Text(
                                        text = "KATEGORI: ${state.entry.category.label.uppercase()}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrandPink
                                    )
                                    Text(
                                        text = state.entry.hint,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Button(
                                onClick = { viewModel.useHint() },
                                enabled = state.hintsRemaining > 0 && isPlayingActive,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = BrandAmber,
                                    contentColor = Color(0xFF1E1B18)
                                ),
                                contentPadding = PaddingValues(horizontal = 12.dp),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("hangfline_hint_button")
                            ) {
                                Icon(Icons.Rounded.Lightbulb, null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Bantu (${state.hintsRemaining})")
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            state.entry.word.forEach { ch ->
                                val revealed = ch in state.guessedLetters || state.status == HangflineStatus.LOST
                                val missed = ch !in state.guessedLetters && state.status == HangflineStatus.LOST
                                Surface(
                                    color = when {
                                        missed -> BrandCrimson.copy(alpha = 0.2f)
                                        revealed -> BrandEmerald.copy(alpha = 0.16f)
                                        else -> ArcadeSurfaceElevated
                                    },
                                    border = BorderStroke(
                                        1.5.dp,
                                        when {
                                            missed -> BrandCrimson
                                            revealed -> BrandEmerald
                                            else -> ArcadeBorder
                                        }
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f, fill = false)
                                        .width(36.dp)
                                        .height(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = if (revealed) ch.toString() else "",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = if (missed) BrandCrimson else TextPrimary,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }

                        WordKeyboard(
                            guessedLetters = state.guessedLetters,
                            targetWord = state.entry.word,
                            enabled = isPlayingActive,
                            accentColor = BrandPink,
                            onLetterClick = { viewModel.guessLetter(it) }
                        )
                    }
                }
            }
        }

        SoloStartOverlay(
            visible = !state.hasStarted,
            gameTitle = "Hangfline",
            description = "Tebak kata yang tersembunyi huruf demi huruf. 6 kali salah, orang lidi akan lengkap di tiang gantungan dan kamu kalah!",
            accentColor = BrandPink,
            onStartGame = { viewModel.startGame() },
            onBackToLobby = onBack,
            categorySelector = {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(WordCategory.entries) { cat ->
                        val selected = state.category == cat
                        Surface(
                            color = if (selected) BrandPink.copy(alpha = 0.24f) else ArcadeSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) BrandPink else ArcadeBorder),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { viewModel.selectCategory(cat) }
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = cat.label,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) TextPrimary else TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        )

        if (state.hasStarted && state.status != HangflineStatus.PLAYING) {
            val won = state.status == HangflineStatus.WON
            GameResultOverlay(
                visible = true,
                isVictory = won,
                title = if (won) "Selamat! Kamu Menang!" else "Tergantung! Kalah!",
                message = if (won) {
                    "Kata \"${state.entry.word}\" berhasil ditebak sebelum orang lidi selesai digantung!"
                } else {
                    "Orang lidi telah terbentuk penuh. Jawaban yang benar: \"${state.entry.word}\"."
                },
                accentColor = BrandPink,
                playAgainLabel = "Main Lagi",
                onPlayAgain = { viewModel.returnToSetup() },
                onBackToLobby = onBack
            )
        }
    }
}

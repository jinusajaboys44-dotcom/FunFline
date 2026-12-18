package com.example.games.burnword

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.offset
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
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
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandFlame
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun BurnWordScreen(
    onBack: () -> Unit,
    onRecordWin: () -> Unit,
    viewModel: BurnWordViewModel = viewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val sound = LocalSoundManager.current

    LaunchedEffect(Unit) {
        viewModel.setWinCallback(onRecordWin)
    }

    var prevGuessedSize by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.guessedLetters.size, state.mistakes, state.hasStarted) {
        if (!state.hasStarted) {
            prevGuessedSize = 0
            return@LaunchedEffect
        }
        if (state.guessedLetters.size > prevGuessedSize && state.status == BurnWordStatus.PLAYING) {
            sound.playSfx(if (state.lastDelta > 0) SfxType.WRONG else SfxType.CORRECT)
        }
        prevGuessedSize = state.guessedLetters.size
    }

    val isPlayingActive = state.hasStarted && state.status == BurnWordStatus.PLAYING
    val explosionProgress = remember { Animatable(0f) }
    var showResultModal by remember { mutableStateOf(false) }

    val isLocked = state.hasStarted && (state.status == BurnWordStatus.PLAYING || !showResultModal)
    BackHandler(enabled = isLocked) {
        // Locked until round ends and result overlay appears
    }

    val animatedFire by animateFloatAsState(
        targetValue = state.fireLevel,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "fire_level"
    )

    // Lightweight frame loop: runs ONLY while actively playing or exploding
    var timeSec by remember { mutableFloatStateOf(0f) }
    val shouldAnimateFlame = state.hasStarted && (state.status == BurnWordStatus.PLAYING || !showResultModal)
    LaunchedEffect(shouldAnimateFlame) {
        if (!shouldAnimateFlame) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            timeSec += (now - last) / 1_000_000_000f
            last = now
        }
    }

    LaunchedEffect(state.hasStarted, state.status) {
        if (!state.hasStarted) {
            explosionProgress.snapTo(0f)
            showResultModal = false
            return@LaunchedEffect
        }
        when (state.status) {
            BurnWordStatus.PLAYING -> {
                explosionProgress.snapTo(0f)
                showResultModal = false
            }
            BurnWordStatus.EXPLODED -> {
                sound.playSfx(SfxType.EXPLOSION)
                explosionProgress.snapTo(0f)
                explosionProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 820, easing = FastOutSlowInEasing)
                )
                showResultModal = true
            }
            BurnWordStatus.EXTINGUISHED -> {
                sound.playSfx(SfxType.CORRECT)
                delay(500)
                showResultModal = true
            }
        }
    }

    val shakeMagnitude = if (state.hasStarted && state.status == BurnWordStatus.EXPLODED && explosionProgress.value < 0.7f) {
        (1f - explosionProgress.value) * 16f
    } else 0f
    val shakeX = (sin(timeSec * 55f) * shakeMagnitude).roundToInt()
    val shakeY = (cos(timeSec * 67f) * shakeMagnitude).roundToInt()

    // Pre-allocated Paths to avoid GC pressure on older phones
    val outerPath = remember { Path() }
    val midPath = remember { Path() }
    val corePath = remember { Path() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeBg)
            .offset { IntOffset(shakeX, shakeY) }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GameTopBar(
                title = "BurnWord Offline",
                subtitle = if (isPlayingActive) {
                    "1 Pemain • Selesaikan kata sebelum api meledak"
                } else {
                    "1 Pemain • Benar mengecilkan api, salah membesarkan hingga meledak!"
                },
                accentColor = BrandFlame,
                onBack = onBack,
                canExit = !isLocked,
                onRestart = null,
                trailingContent = {
                    Surface(
                        color = BrandFlame.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, BrandFlame.copy(alpha = 0.5f)),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.Person, null, tint = BrandFlame, modifier = Modifier.size(14.dp))
                            Text("1 Pemain", style = MaterialTheme.typography.labelSmall, color = BrandFlame)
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
                            Text("Streak ${state.streak}", style = MaterialTheme.typography.labelSmall, color = BrandAmber)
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
                // Left Panel: Dynamic Fire Simulation Canvas
                Surface(
                    color = ArcadeSurface,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(
                        1.2.dp,
                        if (animatedFire > 0.75f) BrandCrimson else ArcadeBorder
                    ),
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = when (state.status) {
                                        BurnWordStatus.EXTINGUISHED -> "Api Padam!"
                                        BurnWordStatus.EXPLODED -> "BOOM! Meledak!"
                                        else -> when (state.lastDelta) {
                                            1 -> "Salah! Api Membesar"
                                            -1 -> "Benar! Api Mengecil"
                                            else -> "Intensitas Api"
                                        }
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = when {
                                        state.status == BurnWordStatus.EXTINGUISHED -> BrandCyan
                                        state.lastDelta == 1 || state.status == BurnWordStatus.EXPLODED -> BrandFlame
                                        state.lastDelta == -1 -> BrandEmerald
                                        else -> TextPrimary
                                    }
                                )
                                Text(
                                    text = "Salah: ${state.mistakes}/${state.maxMistakes}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (state.mistakes >= 4) BrandCrimson else TextSecondary
                                )
                            }

                            LinearProgressIndicator(
                                progress = { (animatedFire / 1.0f).coerceIn(0f, 1f) },
                                color = when {
                                    animatedFire > 0.72f -> BrandCrimson
                                    animatedFire > 0.40f -> BrandFlame
                                    else -> BrandAmber
                                },
                                trackColor = ArcadeSurfaceElevated,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                            )
                        }

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                                .testTag("burnword_fire_canvas")
                        ) {
                            val w = size.width
                            val h = size.height
                            val cx = w / 2f
                            val baseY = h * 0.84f

                            drawRoundRect(
                                color = Color(0xFF3F2E26),
                                topLeft = Offset(cx - w * 0.24f, baseY - 10f),
                                size = Size(w * 0.48f, 16f),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                            drawRoundRect(
                                color = Color(0xFF5C4033),
                                topLeft = Offset(cx - w * 0.18f, baseY - 18f),
                                size = Size(w * 0.36f, 14f),
                                cornerRadius = CornerRadius(7f, 7f)
                            )

                            val fireIntensity = animatedFire.coerceIn(0f, 1.4f)

                            if (state.status == BurnWordStatus.EXPLODED) {
                                val ep = explosionProgress.value
                                val maxR = maxOf(w, h) * 0.78f
                                val shockR = maxR * ep
                                val fade = (1f - ep).coerceIn(0f, 1f)

                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = fade),
                                            BrandAmber.copy(alpha = fade * 0.9f),
                                            BrandFlame.copy(alpha = fade * 0.65f),
                                            Color.Transparent
                                        ),
                                        center = Offset(cx, baseY - h * 0.25f),
                                        radius = (shockR + 40f).coerceAtLeast(10f)
                                    ),
                                    radius = shockR + 40f,
                                    center = Offset(cx, baseY - h * 0.25f)
                                )
                                drawCircle(
                                    color = BrandFlame.copy(alpha = fade * 0.9f),
                                    radius = shockR,
                                    center = Offset(cx, baseY - h * 0.25f),
                                    style = Stroke(width = (22f * fade).coerceAtLeast(2f))
                                )
                                for (i in 0..17) {
                                    val angle = (i * 20.0) * PI / 180.0
                                    val dist = shockR * (0.45f + (i % 4) * 0.18f)
                                    val px = cx + cos(angle).toFloat() * dist
                                    val py = (baseY - h * 0.25f) + sin(angle).toFloat() * dist
                                    drawCircle(
                                        color = if (i % 2 == 0) Color(0xFFFEF08A).copy(alpha = fade) else BrandCrimson.copy(alpha = fade),
                                        radius = (10f - i % 4 * 2f) * fade.coerceAtLeast(0.2f),
                                        center = Offset(px, py)
                                    )
                                }
                            } else if (fireIntensity > 0.01f) {
                                val flameHeight = h * 0.72f * fireIntensity
                                val flameWidth = w * 0.56f * (0.35f + fireIntensity * 0.75f)
                                val wobble1 = sin(timeSec * 8.5f) * (8f + fireIntensity * 14f)
                                val wobble2 = cos(timeSec * 11.2f) * (6f + fireIntensity * 10f)

                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            BrandFlame.copy(alpha = (0.35f * fireIntensity).coerceAtMost(0.65f)),
                                            Color.Transparent
                                        ),
                                        center = Offset(cx, baseY - flameHeight * 0.42f),
                                        radius = maxOf(flameWidth, flameHeight) * 1.15f
                                    ),
                                    radius = maxOf(flameWidth, flameHeight) * 1.15f,
                                    center = Offset(cx, baseY - flameHeight * 0.42f)
                                )

                                outerPath.reset()
                                outerPath.moveTo(cx + wobble1, baseY - flameHeight)
                                outerPath.cubicTo(
                                    cx + flameWidth * 0.72f, baseY - flameHeight * 0.52f,
                                    cx + flameWidth * 0.58f, baseY - 6f,
                                    cx, baseY
                                )
                                outerPath.cubicTo(
                                    cx - flameWidth * 0.58f, baseY - 6f,
                                    cx - flameWidth * 0.72f, baseY - flameHeight * 0.52f,
                                    cx + wobble1, baseY - flameHeight
                                )
                                outerPath.close()
                                drawPath(
                                    path = outerPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(BrandFlame, Color(0xFFDC2626)),
                                        startY = baseY - flameHeight,
                                        endY = baseY
                                    )
                                )

                                val midH = flameHeight * 0.72f
                                val midW = flameWidth * 0.62f
                                midPath.reset()
                                midPath.moveTo(cx + wobble2, baseY - midH)
                                midPath.cubicTo(
                                    cx + midW * 0.65f, baseY - midH * 0.48f,
                                    cx + midW * 0.5f, baseY - 4f,
                                    cx, baseY
                                )
                                midPath.cubicTo(
                                    cx - midW * 0.5f, baseY - 4f,
                                    cx - midW * 0.65f, baseY - midH * 0.48f,
                                    cx + wobble2, baseY - midH
                                )
                                midPath.close()
                                drawPath(
                                    path = midPath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(BrandAmber, BrandFlame),
                                        startY = baseY - midH,
                                        endY = baseY
                                    )
                                )

                                val coreH = flameHeight * 0.42f
                                val coreW = flameWidth * 0.34f
                                corePath.reset()
                                corePath.moveTo(cx - wobble1 * 0.4f, baseY - coreH)
                                corePath.cubicTo(
                                    cx + coreW * 0.6f, baseY - coreH * 0.4f,
                                    cx + coreW * 0.45f, baseY - 2f,
                                    cx, baseY
                                )
                                corePath.cubicTo(
                                    cx - coreW * 0.45f, baseY - 2f,
                                    cx - coreW * 0.6f, baseY - coreH * 0.4f,
                                    cx - wobble1 * 0.4f, baseY - coreH
                                )
                                corePath.close()
                                drawPath(
                                    path = corePath,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(Color(0xFFFFFBEB), Color(0xFFFDE047)),
                                        startY = baseY - coreH,
                                        endY = baseY
                                    )
                                )

                                val emberCount = (3 + (fireIntensity * 8).toInt()).coerceAtMost(11)
                                for (i in 0 until emberCount) {
                                    val cycle = ((timeSec * (0.65f + fireIntensity * 0.5f) + i * 0.17f) % 1f)
                                    val ex = cx + sin(timeSec * 3f + i * 2.1f) * flameWidth * 0.45f
                                    val ey = baseY - cycle * (flameHeight * 1.15f + 24f)
                                    val alpha = (1f - cycle).coerceIn(0f, 1f)
                                    drawCircle(
                                        color = Color(0xFFFDE047).copy(alpha = alpha),
                                        radius = (2.5f + fireIntensity * 3f) * alpha,
                                        center = Offset(ex, ey)
                                    )
                                }
                            } else {
                                for (i in 0..5) {
                                    val cycle = ((timeSec * 0.5f + i * 0.18f) % 1f)
                                    val sx = cx + cos(i * 1.1f + timeSec) * 34f
                                    val sy = baseY - 18f - cycle * 50f
                                    drawCircle(
                                        color = BrandCyan.copy(alpha = (1f - cycle) * 0.65f),
                                        radius = 3.5f,
                                        center = Offset(sx, sy)
                                    )
                                }
                            }
                        }

                        LockedModeBadge(
                            modeLabel = "1 Pemain • Kategori: ${state.category.label}",
                            accentColor = BrandFlame
                        )
                    }
                }

                // Right Panel: Clue, Word Slots & Keyboard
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
                                        color = BrandFlame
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
                                    .testTag("burnword_hint_button")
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
                                val revealed = ch in state.guessedLetters || state.status == BurnWordStatus.EXPLODED
                                val missed = ch !in state.guessedLetters && state.status == BurnWordStatus.EXPLODED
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
                            accentColor = BrandFlame,
                            onLetterClick = { viewModel.guessLetter(it) }
                        )
                    }
                }
            }
        }

        SoloStartOverlay(
            visible = !state.hasStarted,
            gameTitle = "BurnWord Offline",
            description = "Tebak huruf yang tepat untuk mengecilkan dan memadamkan api! 6 kali salah, api akan membesar dan meledak!",
            accentColor = BrandFlame,
            onStartGame = { viewModel.startGame() },
            onBackToLobby = onBack,
            categorySelector = {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(WordCategory.entries) { cat ->
                        val selected = state.category == cat
                        Surface(
                            color = if (selected) BrandFlame.copy(alpha = 0.24f) else ArcadeSurfaceElevated,
                            border = BorderStroke(1.dp, if (selected) BrandFlame else ArcadeBorder),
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

        if (state.hasStarted && showResultModal && state.status != BurnWordStatus.PLAYING) {
            val won = state.status == BurnWordStatus.EXTINGUISHED
            GameResultOverlay(
                visible = true,
                isVictory = won,
                title = if (won) "Api Padam! Menang!" else "DUAR! Api Meledak!",
                message = if (won) {
                    "Semua huruf \"${state.entry.word}\" benar! Api mengecil dan menghilang."
                } else {
                    "Terlalu banyak huruf salah, api membesar dan meledak! Jawaban: \"${state.entry.word}\"."
                },
                accentColor = BrandFlame,
                playAgainLabel = "Main Lagi",
                onPlayAgain = { viewModel.returnToSetup() },
                onBackToLobby = onBack
            )
        }
    }
}

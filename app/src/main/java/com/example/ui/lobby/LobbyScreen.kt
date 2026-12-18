package com.example.ui.lobby

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.LocalSoundManager
import com.example.audio.SfxType
import com.example.data.ArcadeStats
import com.example.data.GameId
import com.example.ui.theme.ArcadeBg
import com.example.ui.theme.ArcadeBorder
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ArcadeSurfaceElevated
import com.example.ui.theme.BrandAmber
import com.example.ui.theme.BrandCyan
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandFlame
import com.example.ui.theme.BrandPink
import com.example.ui.theme.BrandViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.launch

enum class LobbyFilter(val label: String) {
    ALL("Semua (5)"),
    SOLO("1 Pemain"),
    VERSUS("2 Pemain / Bot")
}

data class GameCatalogItem(
    val id: GameId,
    val title: String,
    val description: String,
    val categoryLabel: String,
    val isSoloOnly: Boolean,
    val accentColor: Color,
    val secondaryColor: Color,
    val wins: Int,
    val testTag: String
)

fun filterLobbyGames(
    catalog: List<GameCatalogItem>,
    filter: LobbyFilter,
    query: String
): List<GameCatalogItem> {
    val trimmed = query.trim()
    return catalog.filter { item ->
        val matchesCategory = when (filter) {
            LobbyFilter.ALL -> true
            LobbyFilter.SOLO -> item.isSoloOnly
            LobbyFilter.VERSUS -> !item.isSoloOnly
        }
        val matchesQuery = trimmed.isEmpty() ||
            item.title.contains(trimmed, ignoreCase = true) ||
            item.description.contains(trimmed, ignoreCase = true) ||
            item.categoryLabel.contains(trimmed, ignoreCase = true)
        matchesCategory && matchesQuery
    }
}

fun shouldShowComingSoonCard(query: String): Boolean {
    val trimmed = query.trim().lowercase()
    if (trimmed.isEmpty()) return true
    return "coming soon".contains(trimmed) ||
        "segera hadir".contains(trimmed) ||
        "baru".contains(trimmed) ||
        "update".contains(trimmed)
}

@Composable
fun LobbyScreen(
    stats: ArcadeStats,
    onSelectGame: (GameId) -> Unit,
    onToggleHaptics: () -> Unit,
    onToggleSfx: () -> Unit = {},
    onToggleMusic: () -> Unit = {}
) {
    val sound = LocalSoundManager.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var selectedFilter by remember { mutableStateOf(LobbyFilter.ALL) }
    var searchQuery by remember { mutableStateOf("") }

    val catalog = remember(stats) {
        listOf(
            GameCatalogItem(
                id = GameId.BILLIARD,
                title = "8-Ball Offline",
                description = "Billiard 2D dengan fisika tumbukan realistis, Ball-in-Hand, & Bot.",
                categoryLabel = "2 Pemain • Bot",
                isSoloOnly = false,
                accentColor = BrandEmerald,
                secondaryColor = Color(0xFF065F46),
                wins = stats.billiardWins,
                testTag = "card_billiard"
            ),
            GameCatalogItem(
                id = GameId.CHESS,
                title = "Chess Offline",
                description = "Catur lengkap: rokade, en passant, promosi pion, & AI Minimax.",
                categoryLabel = "2 Pemain • Bot",
                isSoloOnly = false,
                accentColor = BrandViolet,
                secondaryColor = Color(0xFF3730A3),
                wins = stats.chessWins,
                testTag = "card_chess"
            ),
            GameCatalogItem(
                id = GameId.HANGFLINE,
                title = "Hangfline",
                description = "Tebak kata sebelum gambar orang lidi di tiang gantungan lengkap!",
                categoryLabel = "1 Pemain",
                isSoloOnly = true,
                accentColor = BrandPink,
                secondaryColor = Color(0xFF831843),
                wins = stats.hangflineWins,
                testTag = "card_hangfline"
            ),
            GameCatalogItem(
                id = GameId.TICTACTOE,
                title = "Tic Tac Toe Offline",
                description = "Duel klasik 3x3 bergaya neon. Main berdua atau lawan Bot pintar.",
                categoryLabel = "2 Pemain • Bot",
                isSoloOnly = false,
                accentColor = BrandCyan,
                secondaryColor = Color(0xFF155E75),
                wins = stats.tictactoeWins,
                testTag = "card_tictactoe"
            ),
            GameCatalogItem(
                id = GameId.BURNWORD,
                title = "BurnWord Offline",
                description = "Salah huruf api membesar & meledak! Benar semua, api padam.",
                categoryLabel = "1 Pemain",
                isSoloOnly = true,
                accentColor = BrandFlame,
                secondaryColor = Color(0xFF7C2D12),
                wins = stats.burnwordWins,
                testTag = "card_burnword"
            )
        )
    }

    val filteredGames = remember(catalog, selectedFilter, searchQuery) {
        filterLobbyGames(catalog, selectedFilter, searchQuery)
    }
    val showComingSoon = remember(searchQuery) { shouldShowComingSoonCard(searchQuery) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ArcadeBg)
    ) {
        // Lightweight flat-alpha atmospheric accents (no Skia radial shader compilation on cold start)
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = BrandViolet.copy(alpha = 0.08f),
                center = Offset(size.width * 0.14f, size.height * 0.18f),
                radius = size.maxDimension * 0.34f
            )
            drawCircle(
                color = BrandPink.copy(alpha = 0.07f),
                center = Offset(size.width * 0.86f, size.height * 0.82f),
                radius = size.maxDimension * 0.32f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Landscape Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.funfline_logo),
                        contentDescription = "Logo FunFline",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.headlineMedium,
                                color = TextPrimary
                            )
                            Surface(
                                color = BrandEmerald.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, BrandEmerald.copy(alpha = 0.45f)),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WifiOff,
                                        contentDescription = null,
                                        tint = BrandEmerald,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "OFFLINE • GRATIS • NO ADS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrandEmerald
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Pilih game seru tanpa koneksi internet & tanpa iklan",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Right Controls: Total Wins, SFX, Music, Haptics
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = ArcadeSurfaceElevated,
                        border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = "Total Kemenangan",
                                tint = BrandAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "${stats.totalWins}",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary
                            )
                        }
                    }

                    HeaderToggleIcon(
                        active = stats.sfxEnabled,
                        activeIcon = Icons.AutoMirrored.Rounded.VolumeUp,
                        inactiveIcon = Icons.AutoMirrored.Rounded.VolumeOff,
                        activeColor = BrandEmerald,
                        contentDescription = if (stats.sfxEnabled) "Efek Suara Aktif" else "Efek Suara Nonaktif",
                        testTag = "sfx_toggle_button",
                        onClick = onToggleSfx
                    )

                    HeaderToggleIcon(
                        active = stats.musicEnabled,
                        activeIcon = Icons.Rounded.MusicNote,
                        inactiveIcon = Icons.Rounded.MusicOff,
                        activeColor = BrandViolet,
                        contentDescription = if (stats.musicEnabled) "Lagu Aktif" else "Lagu Nonaktif",
                        testTag = "music_toggle_button",
                        onClick = onToggleMusic
                    )

                    HeaderToggleIcon(
                        active = stats.hapticsEnabled,
                        activeIcon = Icons.Rounded.Vibration,
                        inactiveIcon = Icons.Rounded.Block,
                        activeColor = BrandCyan,
                        contentDescription = if (stats.hapticsEnabled) "Getar Aktif" else "Getar Nonaktif",
                        testTag = "haptic_toggle_button",
                        onClick = onToggleHaptics
                    )
                }
            }

            // Compact Search Bar + Category Filter Toolbar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = ArcadeSurface,
                    border = BorderStroke(
                        1.dp,
                        if (searchQuery.isNotEmpty()) BrandViolet else ArcadeBorder
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(start = 14.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Cari permainan",
                            tint = if (searchQuery.isNotEmpty()) BrandViolet else TextSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (searchQuery.isEmpty()) {
                                Text(
                                    text = "Cari judul permainan... (contoh: Chess, 8-Ball, Hangfline)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                                cursorBrush = SolidColor(BrandViolet),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("lobby_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    sound.playSfx(SfxType.TAP)
                                    searchQuery = ""
                                },
                                modifier = Modifier.testTag("lobby_search_clear")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Hapus pencarian",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                LobbyFilter.entries.forEach { filter ->
                    val selected = selectedFilter == filter
                    Surface(
                        color = if (selected) BrandViolet.copy(alpha = 0.24f) else ArcadeSurface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) BrandViolet else ArcadeBorder
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                sound.playSfx(SfxType.TAP)
                                selectedFilter = filter
                            }
                            .testTag("filter_${filter.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.padding(horizontal = 14.dp)
                        ) {
                            Text(
                                text = filter.label,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                color = if (selected) TextPrimary else TextSecondary
                            )
                        }
                    }
                }
            }

            // Horizontal Landscape Game Cards Carousel + Coming Soon Card
            if (filteredGames.isEmpty() && !showComingSoon) {
                Surface(
                    color = ArcadeSurface,
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, ArcadeBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SearchOff,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Permainan \"$searchQuery\" tidak ditemukan",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Coba kata kunci lain atau ubah filter kategori.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        OutlinedButton(
                            onClick = {
                                sound.playSfx(SfxType.TAP)
                                searchQuery = ""
                                selectedFilter = LobbyFilter.ALL
                            },
                            border = BorderStroke(1.dp, BrandViolet),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("lobby_reset_search")
                        ) {
                            Text("Reset Pencarian", color = BrandViolet)
                        }
                    }
                }
            } else {
                LazyRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(vertical = 4.dp)
                ) {
                    items(filteredGames, key = { it.id.name }) { game ->
                        GameShowcaseCard(
                            game = game,
                            onPlay = { onSelectGame(game.id) }
                        )
                    }
                    if (showComingSoon) {
                        item(key = "coming_soon_card") {
                            ComingSoonShowcaseCard(
                                onClick = {
                                    sound.playSfx(SfxType.CORRECT)
                                    scope.launch {
                                        snackbarHostState.currentSnackbarData?.dismiss()
                                        snackbarHostState.showSnackbar(
                                            "Game offline ringan baru sedang disiapkan untuk pembaruan FunFline berikutnya!"
                                        )
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 12.dp, start = 20.dp, end = 20.dp)
        )
    }
}

@Composable
private fun HeaderToggleIcon(
    active: Boolean,
    activeIcon: ImageVector,
    inactiveIcon: ImageVector,
    activeColor: Color,
    contentDescription: String,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        color = ArcadeSurfaceElevated,
        border = BorderStroke(
            1.dp,
            if (active) activeColor.copy(alpha = 0.55f) else ArcadeBorder
        ),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.size(48.dp)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(testTag)
        ) {
            Icon(
                imageVector = if (active) activeIcon else inactiveIcon,
                contentDescription = contentDescription,
                tint = if (active) activeColor else TextSecondary,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun ComingSoonShowcaseCard(
    onClick: () -> Unit
) {
    Surface(
        color = ArcadeSurface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.2.dp, BrandAmber.copy(alpha = 0.4f)),
        modifier = Modifier
            .width(248.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("card_coming_soon")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ArcadeSurfaceElevated.copy(alpha = 0.7f)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawRoundRect(
                        color = BrandAmber.copy(alpha = 0.35f),
                        topLeft = Offset(10f, 10f),
                        size = Size(size.width - 20f, size.height - 20f),
                        cornerRadius = CornerRadius(24f, 24f),
                        style = Stroke(
                            width = 3f,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                        )
                    )
                    // Subtle decorative floating dots
                    drawCircle(BrandViolet.copy(alpha = 0.45f), radius = 7f, center = Offset(size.width * 0.22f, size.height * 0.32f))
                    drawCircle(BrandCyan.copy(alpha = 0.45f), radius = 5f, center = Offset(size.width * 0.78f, size.height * 0.28f))
                    drawCircle(BrandPink.copy(alpha = 0.40f), radius = 6f, center = Offset(size.width * 0.76f, size.height * 0.74f))
                    drawCircle(BrandEmerald.copy(alpha = 0.40f), radius = 5f, center = Offset(size.width * 0.24f, size.height * 0.72f))
                }

                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(BrandAmber.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = BrandAmber,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Surface(
                    color = ArcadeBg.copy(alpha = 0.8f),
                    border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "SEGERA HADIR",
                        style = MaterialTheme.typography.labelSmall,
                        color = BrandAmber,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Coming Soon",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Game offline ringan seru lainnya sedang disiapkan untuk kamu!",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = onClick,
                border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.65f)),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("coming_soon_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    tint = BrandAmber,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Nantikan Update",
                    style = MaterialTheme.typography.labelLarge,
                    color = BrandAmber
                )
            }
        }
    }
}

@Composable
private fun GameShowcaseCard(
    game: GameCatalogItem,
    onPlay: () -> Unit
) {
    Surface(
        color = ArcadeSurface,
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.2.dp, game.accentColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .width(248.dp)
            .fillMaxHeight()
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onPlay)
            .testTag(game.testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Artwork Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(game.secondaryColor.copy(alpha = 0.42f))
            ) {
                GameThumbnailArt(
                    gameId = game.id,
                    accentColor = game.accentColor,
                    modifier = Modifier.fillMaxSize()
                )

                // Category Pill
                Surface(
                    color = ArcadeBg.copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, game.accentColor.copy(alpha = 0.45f)),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (game.isSoloOnly) Icons.Rounded.Person else Icons.Rounded.People,
                            contentDescription = null,
                            tint = game.accentColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Text(
                            text = game.categoryLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                }

                // Win count pill
                if (game.wins > 0) {
                    Surface(
                        color = ArcadeBg.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = BrandAmber,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${game.wins}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BrandAmber
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Game Title & Description
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = game.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Button(
                onClick = onPlay,
                colors = ButtonDefaults.buttonColors(
                    containerColor = game.accentColor,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("${game.testTag}_play")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Mainkan",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun GameThumbnailArt(
    gameId: GameId,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h / 2f + 6f

        when (gameId) {
            GameId.BILLIARD -> {
                // Mini Pool Felt & 8-Ball + Cue
                drawRoundRect(
                    color = Color(0xFF064E3B),
                    topLeft = Offset(w * 0.14f, h * 0.24f),
                    size = Size(w * 0.72f, h * 0.58f),
                    cornerRadius = CornerRadius(14f, 14f)
                )
                drawRoundRect(
                    color = Color(0xFF78350F),
                    topLeft = Offset(w * 0.14f, h * 0.24f),
                    size = Size(w * 0.72f, h * 0.58f),
                    cornerRadius = CornerRadius(14f, 14f),
                    style = Stroke(width = 6f)
                )
                // Cue stick
                drawLine(
                    color = Color(0xFFFDE68A),
                    start = Offset(w * 0.18f, h * 0.70f),
                    end = Offset(w * 0.44f, h * 0.56f),
                    strokeWidth = 6f,
                    cap = StrokeCap.Round
                )
                // White cue ball
                drawCircle(
                    color = Color.White,
                    radius = 12f,
                    center = Offset(w * 0.48f, h * 0.54f)
                )
                // 8-ball
                drawCircle(
                    color = Color(0xFF111827),
                    radius = 14f,
                    center = Offset(w * 0.67f, h * 0.46f)
                )
                drawCircle(
                    color = Color.White,
                    radius = 6f,
                    center = Offset(w * 0.67f, h * 0.46f)
                )
                // Red & Yellow balls
                drawCircle(color = Color(0xFFEF4444), radius = 11f, center = Offset(w * 0.74f, h * 0.62f))
                drawCircle(color = Color(0xFFFACC15), radius = 11f, center = Offset(w * 0.58f, h * 0.38f))
            }

            GameId.CHESS -> {
                // Mini Checkered Board + King Crown Silhouette
                val boardSize = minOf(w, h) * 0.58f
                val left = cx - boardSize / 2f
                val top = cy - boardSize / 2f
                val cell = boardSize / 4f
                for (r in 0..3) {
                    for (c in 0..3) {
                        val isLight = (r + c) % 2 == 0
                        drawRect(
                            color = if (isLight) Color(0xFFE2E8F0).copy(alpha = 0.25f) else accentColor.copy(alpha = 0.35f),
                            topLeft = Offset(left + c * cell, top + r * cell),
                            size = Size(cell, cell)
                        )
                    }
                }
                // Stylized Knight/King Crown silhouette in center
                val path = Path().apply {
                    moveTo(cx - 22f, cy + 20f)
                    lineTo(cx + 22f, cy + 20f)
                    lineTo(cx + 18f, cy + 10f)
                    lineTo(cx + 24f, cy - 10f)
                    lineTo(cx + 10f, cy - 2f)
                    lineTo(cx, cy - 20f)
                    lineTo(cx - 10f, cy - 2f)
                    lineTo(cx - 24f, cy - 10f)
                    lineTo(cx - 18f, cy + 10f)
                    close()
                }
                drawPath(path = path, color = Color.White)
            }

            GameId.HANGFLINE -> {
                // Mini Gallows + Stickman Silhouette
                val gx = cx - 22f
                val gy = cy + 26f
                drawLine(Color.White.copy(alpha = 0.85f), Offset(gx - 18f, gy), Offset(gx + 22f, gy), strokeWidth = 5f, cap = StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.85f), Offset(gx, gy), Offset(gx, gy - 64f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawLine(Color.White.copy(alpha = 0.85f), Offset(gx, gy - 64f), Offset(gx + 38f, gy - 64f), strokeWidth = 5f, cap = StrokeCap.Round)
                drawLine(BrandAmber, Offset(gx + 38f, gy - 64f), Offset(gx + 38f, gy - 50f), strokeWidth = 3f)
                // Stickman
                drawCircle(accentColor, radius = 9f, center = Offset(gx + 38f, gy - 41f), style = Stroke(width = 3.5f))
                drawLine(accentColor, Offset(gx + 38f, gy - 32f), Offset(gx + 38f, gy - 12f), strokeWidth = 3.5f, cap = StrokeCap.Round)
                drawLine(accentColor, Offset(gx + 38f, gy - 26f), Offset(gx + 26f, gy - 18f), strokeWidth = 3.5f, cap = StrokeCap.Round)
                drawLine(accentColor, Offset(gx + 38f, gy - 26f), Offset(gx + 50f, gy - 18f), strokeWidth = 3.5f, cap = StrokeCap.Round)
                drawLine(accentColor, Offset(gx + 38f, gy - 12f), Offset(gx + 28f, gy - 1f), strokeWidth = 3.5f, cap = StrokeCap.Round)
                drawLine(accentColor, Offset(gx + 38f, gy - 12f), Offset(gx + 48f, gy - 1f), strokeWidth = 3.5f, cap = StrokeCap.Round)
            }

            GameId.TICTACTOE -> {
                // Mini Neon 3x3 Grid with X & O
                val s = minOf(w, h) * 0.56f
                val l = cx - s / 2f
                val t = cy - s / 2f
                val c = s / 3f
                val gridColor = Color.White.copy(alpha = 0.3f)
                drawLine(gridColor, Offset(l + c, t), Offset(l + c, t + s), strokeWidth = 3f)
                drawLine(gridColor, Offset(l + 2 * c, t), Offset(l + 2 * c, t + s), strokeWidth = 3f)
                drawLine(gridColor, Offset(l, t + c), Offset(l + s, t + c), strokeWidth = 3f)
                drawLine(gridColor, Offset(l, t + 2 * c), Offset(l + s, t + 2 * c), strokeWidth = 3f)
                // X in top-left
                val p = 8f
                drawLine(BrandCyan, Offset(l + p, t + p), Offset(l + c - p, t + c - p), strokeWidth = 5f, cap = StrokeCap.Round)
                drawLine(BrandCyan, Offset(l + c - p, t + p), Offset(l + p, t + c - p), strokeWidth = 5f, cap = StrokeCap.Round)
                // O in center
                drawCircle(BrandPink, radius = c * 0.34f, center = Offset(cx, cy), style = Stroke(width = 5f))
                // X in bottom-right
                drawLine(BrandCyan, Offset(l + 2 * c + p, t + 2 * c + p), Offset(l + s - p, t + s - p), strokeWidth = 5f, cap = StrokeCap.Round)
                drawLine(BrandCyan, Offset(l + s - p, t + 2 * c + p), Offset(l + 2 * c + p, t + s - p), strokeWidth = 5f, cap = StrokeCap.Round)
            }

            GameId.BURNWORD -> {
                // Mini Layered Flame
                val outer = Path().apply {
                    moveTo(cx, cy - 38f)
                    cubicTo(cx + 28f, cy - 12f, cx + 32f, cy + 28f, cx, cy + 32f)
                    cubicTo(cx - 32f, cy + 28f, cx - 28f, cy - 12f, cx, cy - 38f)
                    close()
                }
                val inner = Path().apply {
                    moveTo(cx, cy - 16f)
                    cubicTo(cx + 16f, cy, cx + 18f, cy + 24f, cx, cy + 26f)
                    cubicTo(cx - 18f, cy + 24f, cx - 16f, cy, cx, cy - 16f)
                    close()
                }
                drawPath(outer, color = BrandFlame)
                drawPath(inner, color = BrandAmber)
                drawCircle(Color(0xFFFDE047), radius = 3.5f, center = Offset(cx - 22f, cy - 16f))
                drawCircle(BrandFlame, radius = 3f, center = Offset(cx + 24f, cy - 22f))
            }
        }
    }
}

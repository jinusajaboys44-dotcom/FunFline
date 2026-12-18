package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SentimentVeryDissatisfied
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.audio.LocalSoundManager
import com.example.audio.SfxType
import com.example.ui.theme.ArcadeBg
import com.example.ui.theme.ArcadeBorder
import com.example.ui.theme.ArcadeSurface
import com.example.ui.theme.ArcadeSurfaceElevated
import com.example.ui.theme.BrandCrimson
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandPink
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun GameTopBar(
    title: String,
    accentColor: Color,
    onBack: () -> Unit,
    canExit: Boolean = true,
    onRestart: (() -> Unit)? = null,
    subtitle: String? = null,
    trailingContent: @Composable (() -> Unit)? = null
) {
    val sound = LocalSoundManager.current
    Surface(
        color = ArcadeSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, ArcadeBorder.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f, fill = false)
            ) {
                IconButton(
                    onClick = {
                        sound.playSfx(SfxType.TAP)
                        onBack()
                    },
                    enabled = canExit,
                    modifier = Modifier.testTag("game_back_button")
                ) {
                    Icon(
                        imageVector = if (canExit) Icons.AutoMirrored.Rounded.ArrowBack else Icons.Rounded.Lock,
                        contentDescription = if (canExit) "Kembali ke Lobi" else "Terkunci selama permainan",
                        tint = if (canExit) TextPrimary else TextMuted
                    )
                }
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (subtitle != null) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                trailingContent?.invoke()
                if (onRestart != null) {
                    IconButton(
                        onClick = onRestart,
                        modifier = Modifier.testTag("game_restart_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Ulangi Permainan",
                            tint = TextPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun LockedModeBadge(
    modeLabel: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accentColor.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = "Mode Terkunci",
                tint = accentColor,
                modifier = Modifier.size(16.dp)
            )
            Column {
                Text(
                    text = "MODE TERKUNCI",
                    style = MaterialTheme.typography.labelSmall,
                    color = accentColor
                )
                Text(
                    text = modeLabel,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun SurrenderButton(
    onSurrender: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sound = LocalSoundManager.current
    OutlinedButton(
        onClick = {
            sound.playSfx(SfxType.TAP)
            onSurrender()
        },
        border = BorderStroke(1.dp, BrandCrimson.copy(alpha = 0.75f)),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = BrandCrimson,
            containerColor = BrandCrimson.copy(alpha = 0.10f)
        ),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("surrender_button")
    ) {
        Icon(
            imageVector = Icons.Rounded.Flag,
            contentDescription = null,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text("Menyerah", style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
fun VersusSetupOverlay(
    visible: Boolean,
    gameTitle: String,
    subtitle: String,
    isVsBot: Boolean,
    onSelectVsBot: (Boolean) -> Unit,
    accentColor: Color,
    onStartGame: () -> Unit,
    onBackToLobby: () -> Unit,
    extraOptions: (@Composable () -> Unit)? = null
) {
    val sound = LocalSoundManager.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.94f),
        exit = fadeOut() + scaleOut(targetScale = 0.94f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ArcadeBg.copy(alpha = 0.86f))
                .clickable(enabled = false) {},
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = ArcadeSurface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.7f)),
                modifier = Modifier
                    .widthIn(min = 360.dp, max = 480.dp)
                    .padding(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = gameTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    PlayModeToggle(
                        isVsBot = isVsBot,
                        onSelectMode = onSelectVsBot,
                        accentColor = accentColor,
                        modifier = Modifier.fillMaxWidth()
                    )

                    extraOptions?.invoke()

                    Text(
                        text = "Pilihan mode terkunci selama bermain hingga selesai atau menyerah.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                sound.playSfx(SfxType.TAP)
                                onBackToLobby()
                            },
                            border = BorderStroke(1.dp, ArcadeBorder),
                            modifier = Modifier
                                .weight(0.42f)
                                .height(48.dp)
                                .testTag("setup_lobby_button")
                        ) {
                            Icon(Icons.Rounded.Home, null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Lobi", color = TextPrimary)
                        }
                        Button(
                            onClick = {
                                sound.playSfx(SfxType.TAP)
                                onStartGame()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(0.58f)
                                .height(48.dp)
                                .testTag("start_game_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("BERMAIN", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SoloStartOverlay(
    visible: Boolean,
    gameTitle: String,
    description: String,
    accentColor: Color,
    onStartGame: () -> Unit,
    onBackToLobby: () -> Unit,
    categorySelector: (@Composable () -> Unit)? = null
) {
    val sound = LocalSoundManager.current
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.94f),
        exit = fadeOut() + scaleOut(targetScale = 0.94f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ArcadeBg.copy(alpha = 0.86f))
                .clickable(enabled = false) {},
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = ArcadeSurface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(1.5.dp, accentColor.copy(alpha = 0.7f)),
                modifier = Modifier
                    .widthIn(min = 360.dp, max = 500.dp)
                    .padding(18.dp)
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = gameTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = TextPrimary
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    categorySelector?.invoke()

                    Text(
                        text = "Setelah dimulai, permainan tidak dapat ditinggalkan sampai selesai!",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted,
                        textAlign = TextAlign.Center
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                sound.playSfx(SfxType.TAP)
                                onBackToLobby()
                            },
                            border = BorderStroke(1.dp, ArcadeBorder),
                            modifier = Modifier
                                .weight(0.4f)
                                .height(48.dp)
                                .testTag("setup_lobby_button")
                        ) {
                            Icon(Icons.Rounded.Home, null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Lobi", color = TextPrimary)
                        }
                        Button(
                            onClick = {
                                sound.playSfx(SfxType.TAP)
                                onStartGame()
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = Color.White
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(0.6f)
                                .height(48.dp)
                                .testTag("start_game_button")
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Mulai Permainan", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PlayModeToggle(
    isVsBot: Boolean,
    onSelectMode: (Boolean) -> Unit,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ArcadeSurfaceElevated,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ArcadeBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ModePill(
                label = "Sama Orang",
                icon = Icons.Rounded.People,
                selected = !isVsBot,
                accentColor = accentColor,
                onClick = { onSelectMode(false) },
                testTag = "mode_2p_button",
                modifier = Modifier.weight(1f)
            )
            ModePill(
                label = "Lawan Bot",
                icon = Icons.Rounded.SmartToy,
                selected = isVsBot,
                accentColor = accentColor,
                onClick = { onSelectMode(true) },
                testTag = "mode_bot_button",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun ModePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    val sound = LocalSoundManager.current
    Surface(
        color = if (selected) accentColor.copy(alpha = 0.22f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, accentColor) else null,
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable {
                sound.playSfx(SfxType.TAP)
                onClick()
            }
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accentColor else TextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                color = if (selected) TextPrimary else TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun GameResultOverlay(
    visible: Boolean,
    isVictory: Boolean,
    title: String,
    message: String,
    accentColor: Color,
    onPlayAgain: () -> Unit,
    onBackToLobby: () -> Unit,
    playAgainLabel: String = "Main Lagi"
) {
    val sound = LocalSoundManager.current
    LaunchedEffect(visible, isVictory) {
        if (visible) {
            sound.playSfx(if (isVictory) SfxType.WIN else SfxType.LOSE)
        }
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(initialScale = 0.9f),
        exit = fadeOut() + scaleOut(targetScale = 0.9f)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(ArcadeBg.copy(alpha = 0.80f))
                .clickable(enabled = false) {},
            contentAlignment = Alignment.Center
        ) {
            Surface(
                color = ArcadeSurface,
                shape = RoundedCornerShape(24.dp),
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            if (isVictory) accentColor else BrandCrimson,
                            BrandPink
                        )
                    )
                ),
                tonalElevation = 12.dp,
                modifier = Modifier
                    .widthIn(min = 320.dp, max = 440.dp)
                    .padding(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(
                                (if (isVictory) BrandEmerald else BrandCrimson).copy(alpha = 0.18f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isVictory) Icons.Rounded.EmojiEvents else Icons.Rounded.SentimentVeryDissatisfied,
                            contentDescription = null,
                            tint = if (isVictory) BrandEmerald else BrandCrimson,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextSecondary,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedButton(
                            onClick = onBackToLobby,
                            border = BorderStroke(1.dp, ArcadeBorder),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("result_lobby_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Home,
                                contentDescription = null,
                                tint = TextPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Lobi", color = TextPrimary)
                        }

                        Button(
                            onClick = onPlayAgain,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = accentColor,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("result_restart_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(playAgainLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}

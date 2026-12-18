package com.example.games.words

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.ArcadeBorder
import com.example.ui.theme.ArcadeSurfaceElevated
import com.example.ui.theme.BrandCrimson
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary

private val QWERTY_ROWS = listOf(
    listOf('Q', 'W', 'E', 'R', 'T', 'Y', 'U', 'I', 'O', 'P'),
    listOf('A', 'S', 'D', 'F', 'G', 'H', 'J', 'K', 'L'),
    listOf('Z', 'X', 'C', 'V', 'B', 'N', 'M')
)

@Composable
fun WordKeyboard(
    guessedLetters: Set<Char>,
    targetWord: String,
    enabled: Boolean,
    accentColor: Color,
    onLetterClick: (Char) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        QWERTY_ROWS.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
            ) {
                row.forEach { ch ->
                    val isGuessed = ch in guessedLetters
                    val isCorrect = isGuessed && ch in targetWord
                    val isWrong = isGuessed && ch !in targetWord

                    val bgColor = when {
                        isCorrect -> BrandEmerald.copy(alpha = 0.25f)
                        isWrong -> BrandCrimson.copy(alpha = 0.16f)
                        else -> ArcadeSurfaceElevated
                    }
                    val borderColor = when {
                        isCorrect -> BrandEmerald
                        isWrong -> BrandCrimson.copy(alpha = 0.5f)
                        else -> ArcadeBorder
                    }
                    val textColor = when {
                        isCorrect -> BrandEmerald
                        isWrong -> TextMuted
                        else -> TextPrimary
                    }

                    Surface(
                        color = bgColor,
                        border = BorderStroke(1.dp, borderColor),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(enabled = enabled && !isGuessed) { onLetterClick(ch) }
                            .testTag("key_$ch")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Text(
                                text = ch.toString(),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = textColor
                            )
                        }
                    }
                }
            }
        }
    }
}

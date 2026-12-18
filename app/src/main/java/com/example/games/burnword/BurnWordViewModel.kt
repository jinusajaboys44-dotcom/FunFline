package com.example.games.burnword

import androidx.lifecycle.ViewModel
import com.example.games.words.WordBank
import com.example.games.words.WordCategory
import com.example.games.words.WordEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class BurnWordStatus {
    PLAYING,
    EXTINGUISHED,
    EXPLODED
}

data class BurnWordUiState(
    val category: WordCategory = WordCategory.ALL,
    val entry: WordEntry = WordBank.pickRandom(WordCategory.ALL),
    val hasStarted: Boolean = false,
    val guessedLetters: Set<Char> = emptySet(),
    val mistakes: Int = 0,
    val maxMistakes: Int = 6,
    val fireLevel: Float = 0.40f,
    val lastDelta: Int = 0,
    val hintsRemaining: Int = 2,
    val streak: Int = 0,
    val status: BurnWordStatus = BurnWordStatus.PLAYING
)

class BurnWordViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(BurnWordUiState())
    val uiState: StateFlow<BurnWordUiState> = _uiState.asStateFlow()

    private var onWinRecorded: (() -> Unit)? = null

    fun setWinCallback(callback: () -> Unit) {
        onWinRecorded = callback
    }

    fun selectCategory(category: WordCategory) {
        val s = _uiState.value
        if (s.hasStarted && s.status == BurnWordStatus.PLAYING) return
        _uiState.update { it.copy(category = category) }
    }

    fun startGame() {
        val s = _uiState.value
        val nextEntry = WordBank.pickRandom(s.category, excluding = s.entry.word)
        _uiState.update {
            it.copy(
                entry = nextEntry,
                hasStarted = true,
                guessedLetters = emptySet(),
                mistakes = 0,
                fireLevel = 0.40f,
                lastDelta = 0,
                hintsRemaining = 2,
                status = BurnWordStatus.PLAYING
            )
        }
    }

    fun returnToSetup() {
        _uiState.update {
            it.copy(
                hasStarted = false,
                guessedLetters = emptySet(),
                mistakes = 0,
                fireLevel = 0.40f,
                lastDelta = 0,
                hintsRemaining = 2,
                status = BurnWordStatus.PLAYING
            )
        }
    }

    fun guessLetter(ch: Char) {
        val s = _uiState.value
        if (!s.hasStarted || s.status != BurnWordStatus.PLAYING || ch in s.guessedLetters) return

        val updatedGuessed = s.guessedLetters + ch
        val isCorrect = ch in s.entry.word
        val allRevealed = s.entry.word.all { it in updatedGuessed }

        if (isCorrect) {
            val newFire = if (allRevealed) 0f else (s.fireLevel - 0.09f).coerceAtLeast(0.08f)
            val newStatus = if (allRevealed) BurnWordStatus.EXTINGUISHED else BurnWordStatus.PLAYING
            if (newStatus == BurnWordStatus.EXTINGUISHED) {
                onWinRecorded?.invoke()
            }
            _uiState.update {
                it.copy(
                    guessedLetters = updatedGuessed,
                    fireLevel = newFire,
                    lastDelta = -1,
                    status = newStatus,
                    streak = if (newStatus == BurnWordStatus.EXTINGUISHED) it.streak + 1 else it.streak
                )
            }
        } else {
            val newMistakes = s.mistakes + 1
            val exploded = newMistakes >= s.maxMistakes
            val newFire = if (exploded) 1.35f else (s.fireLevel + 0.14f).coerceAtMost(0.98f)
            val newStatus = if (exploded) BurnWordStatus.EXPLODED else BurnWordStatus.PLAYING
            _uiState.update {
                it.copy(
                    guessedLetters = updatedGuessed,
                    mistakes = newMistakes,
                    fireLevel = newFire,
                    lastDelta = 1,
                    status = newStatus,
                    streak = if (exploded) 0 else it.streak
                )
            }
        }
    }

    fun useHint() {
        val s = _uiState.value
        if (!s.hasStarted || s.status != BurnWordStatus.PLAYING || s.hintsRemaining <= 0) return
        val unguessed = s.entry.word.filter { it !in s.guessedLetters }.toSet()
        if (unguessed.isEmpty()) return
        val reveal = unguessed.random()
        _uiState.update { it.copy(hintsRemaining = it.hintsRemaining - 1) }
        guessLetter(reveal)
    }
}

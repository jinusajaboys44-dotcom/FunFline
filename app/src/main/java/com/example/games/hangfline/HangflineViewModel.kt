package com.example.games.hangfline

import androidx.lifecycle.ViewModel
import com.example.games.words.WordBank
import com.example.games.words.WordCategory
import com.example.games.words.WordEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class HangflineStatus {
    PLAYING,
    WON,
    LOST
}

data class HangflineUiState(
    val category: WordCategory = WordCategory.ALL,
    val entry: WordEntry = WordBank.pickRandom(WordCategory.ALL),
    val hasStarted: Boolean = false,
    val guessedLetters: Set<Char> = emptySet(),
    val mistakes: Int = 0,
    val maxMistakes: Int = 6,
    val hintsRemaining: Int = 2,
    val streak: Int = 0,
    val status: HangflineStatus = HangflineStatus.PLAYING
)

class HangflineViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(HangflineUiState())
    val uiState: StateFlow<HangflineUiState> = _uiState.asStateFlow()

    private var onWinRecorded: (() -> Unit)? = null

    fun setWinCallback(callback: () -> Unit) {
        onWinRecorded = callback
    }

    fun selectCategory(category: WordCategory) {
        val s = _uiState.value
        if (s.hasStarted && s.status == HangflineStatus.PLAYING) return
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
                hintsRemaining = 2,
                status = HangflineStatus.PLAYING
            )
        }
    }

    fun returnToSetup() {
        _uiState.update {
            it.copy(
                hasStarted = false,
                guessedLetters = emptySet(),
                mistakes = 0,
                hintsRemaining = 2,
                status = HangflineStatus.PLAYING
            )
        }
    }

    fun guessLetter(ch: Char) {
        val s = _uiState.value
        if (!s.hasStarted || s.status != HangflineStatus.PLAYING || ch in s.guessedLetters) return

        val updatedGuessed = s.guessedLetters + ch
        val isCorrect = ch in s.entry.word
        val updatedMistakes = if (isCorrect) s.mistakes else s.mistakes + 1

        val allRevealed = s.entry.word.all { it in updatedGuessed }
        val newStatus = when {
            allRevealed -> HangflineStatus.WON
            updatedMistakes >= s.maxMistakes -> HangflineStatus.LOST
            else -> HangflineStatus.PLAYING
        }

        if (newStatus == HangflineStatus.WON) {
            onWinRecorded?.invoke()
        }

        _uiState.update {
            it.copy(
                guessedLetters = updatedGuessed,
                mistakes = updatedMistakes,
                status = newStatus,
                streak = when (newStatus) {
                    HangflineStatus.WON -> it.streak + 1
                    HangflineStatus.LOST -> 0
                    HangflineStatus.PLAYING -> it.streak
                }
            )
        }
    }

    fun useHint() {
        val s = _uiState.value
        if (!s.hasStarted || s.status != HangflineStatus.PLAYING || s.hintsRemaining <= 0) return
        val unguessed = s.entry.word.filter { it !in s.guessedLetters }.toSet()
        if (unguessed.isEmpty()) return
        val revealChar = unguessed.random()
        _uiState.update { it.copy(hintsRemaining = it.hintsRemaining - 1) }
        guessLetter(revealChar)
    }
}

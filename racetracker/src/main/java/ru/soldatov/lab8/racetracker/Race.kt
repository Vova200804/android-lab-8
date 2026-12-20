package ru.soldatov.lab8.racetracker

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.*
import java.util.logging.Logger

class RaceParticipant(
    val name: String,
    val maxProgress: Int = 100,
    val progressDelayMillis: Long = 500L,
    private val progressIncrement: Int = 1,
    private val initialProgress: Int = 0
) {
    init {
        require(maxProgress > 0 && initialProgress in 0..maxProgress)
        require(progressDelayMillis > 0 && progressIncrement > 0)
    }

    var currentProgress by mutableIntStateOf(initialProgress)
        private set

    val progressFactor get() = currentProgress.toFloat() / maxProgress

    suspend fun run() {
        try {
            while (currentProgress < maxProgress) {
                delay(progressDelayMillis)
                currentProgress += minOf(progressIncrement, maxProgress - currentProgress)
            }
        } catch (cancelled: CancellationException) {
            Logger.getLogger("RaceParticipant").info("$name: ${cancelled.message}")
            throw cancelled
        }
    }

    fun reset() { currentProgress = 0 }
}

enum class Phase { Ready, Running, Paused, Finished }

class RaceViewModel : ViewModel() {
    val first = RaceParticipant("Player 1")
    val second = RaceParticipant("Player 2", progressIncrement = 2)
    var phase by mutableStateOf(Phase.Ready)
        private set
    var winner by mutableStateOf<String?>(null)
        private set
    val raceInProgress get() = phase == Phase.Running
    // Два нажатия до следующего кадра могут оставить ту же фазу.
    // Счётчик позволяет отличить возобновление от отменённого запуска.
    var runId by mutableIntStateOf(0)
        private set

    private var runningJob: Job? = null

    fun toggle() {
        if (raceInProgress) {
            runningJob?.cancel()
            phase = Phase.Paused
        } else {
            if (phase == Phase.Finished) reset()
            runId++
            phase = Phase.Running
        }
    }

    // Запуск принадлежит LaunchedEffect. При повороте создаётся новый эффект,
    // а оставшийся прогресс обоих игроков берётся из той же ViewModel.
    suspend fun runRace(requestedId: Int = runId) {
        if (!raceInProgress || requestedId != runId) return
        val job = currentCoroutineContext().job
        runningJob = job
        try {
            coroutineScope {
                launch { runParticipant(first) }
                launch { runParticipant(second) }
            }
            phase = Phase.Finished
        } finally {
            if (runningJob === job) runningJob = null
        }
    }

    private suspend fun runParticipant(participant: RaceParticipant) {
        participant.run()
        if (winner == null) winner = participant.name
    }

    fun reset() {
        runningJob?.cancel()
        first.reset()
        second.reset()
        winner = null
        phase = Phase.Ready
    }
}

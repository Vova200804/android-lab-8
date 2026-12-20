package ru.soldatov.lab8.racetracker

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import java.util.logging.Logger

class RaceParticipant(
    val name: String,
    val progressDelayMillis: Long,
    val maxProgress: Int = 100
) {
    var currentProgress by mutableIntStateOf(0)
        private set

    suspend fun run() {
        try {
            while (currentProgress < maxProgress) {
                delay(progressDelayMillis)
                currentProgress++
            }
        } catch (cancelled: CancellationException) {
            Logger.getLogger("Race").info("$name — забег прерван")
            throw cancelled
        }
    }

    fun reset() { currentProgress = 0 }
}

enum class Phase { Ready, Running, Paused, Finished }

class RaceViewModel : ViewModel() {
    val first = RaceParticipant("Игрок 1", 125L)
    val second = RaceParticipant("Игрок 2", 95L)
    var phase by mutableStateOf(Phase.Ready)
        private set
    var winner by mutableStateOf<String?>(null)
        private set
    private var race: Job? = null

    fun toggle() {
        if (phase == Phase.Running) {
            race?.cancel()
            phase = Phase.Paused
            return
        }
        if (phase == Phase.Finished) reset()
        phase = Phase.Running
        race = viewModelScope.launch {
            // Отмена родителя при паузе или сбросе останавливает обе дорожки.
            coroutineScope {
                for (runner in listOf(first, second)) {
                    launch {
                        runner.run()
                        if (winner == null) winner = runner.name
                    }
                }
            }
            phase = Phase.Finished
        }
    }

    fun reset() {
        race?.cancel()
        first.reset()
        second.reset()
        winner = null
        phase = Phase.Ready
    }
}

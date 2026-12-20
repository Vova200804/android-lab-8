package ru.soldatov.lab8.racetracker

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RaceTest {
    @get:Rule val main = MainDispatcherRule()

    @Test fun firstStepAfterDelay() = runTest {
        val participant = RaceParticipant("Тест")
        launch { participant.run() }
        advanceTimeBy(participant.progressDelayMillis)
        assertEquals(0, participant.currentProgress)
        runCurrent()
        assertEquals(1, participant.currentProgress)
    }

    @Test fun stopsAtOneHundred() = runTest {
        val participant = RaceParticipant("Тест")
        launch { participant.run() }
        advanceTimeBy(participant.progressDelayMillis * participant.maxProgress)
        runCurrent()
        assertEquals(100, participant.currentProgress)
    }

    @Test fun customStartAndStepRespectLimitAndReset() = runTest {
        val participant = RaceParticipant("Тест", initialProgress = 95, progressIncrement = 3)
        assertEquals(95, participant.currentProgress)
        launch { participant.run() }
        advanceTimeBy(500)
        runCurrent()
        assertEquals(98, participant.currentProgress)
        advanceUntilIdle()
        assertEquals(100, participant.currentProgress)
        participant.reset()
        assertEquals(0, participant.currentProgress)
    }

    @Test fun waitsForBothRunnersAndKeepsWinner() = runTest {
        val race = RaceViewModel()
        race.toggle()
        launch { race.runRace() }
        advanceTimeBy(25_000)
        runCurrent()
        assertEquals(100, race.second.currentProgress)
        assertEquals(50, race.first.currentProgress)
        assertEquals(Phase.Running, race.phase)
        advanceUntilIdle()
        assertEquals(Phase.Finished, race.phase)
        assertEquals(100, race.first.currentProgress)
        assertEquals(race.second.name, race.winner)
    }

    @Test fun pauseResumeAndResetCancelTimers() = runTest {
        val race = RaceViewModel()
        race.toggle()
        launch { race.runRace() }
        advanceTimeBy(2000)
        race.toggle()
        val progress = race.second.currentProgress
        advanceTimeBy(20_000)
        assertEquals(progress, race.second.currentProgress)
        race.toggle()
        launch { race.runRace() }
        advanceTimeBy(1000)
        assertTrue(race.second.currentProgress > progress)
        race.reset()
        advanceUntilIdle()
        assertEquals(0, race.first.currentProgress)
        assertEquals(0, race.second.currentProgress)
        assertEquals(Phase.Ready, race.phase)
    }

    @Test fun pauseAndResumeBeforeNextFrameStartJustOneNewRace() = runTest {
        val race = RaceViewModel()
        race.toggle()
        val old = race.runId
        launch { race.runRace(old) }
        advanceTimeBy(600)
        assertEquals(1, race.first.currentProgress)
        race.toggle()
        race.toggle()
        assertTrue(race.runId > old)
        // Запоздалый эффект от прежнего старта уже не должен пройти проверку.
        launch { race.runRace(old) }
        launch { race.runRace(race.runId) }
        advanceTimeBy(600)
        assertEquals(2, race.first.currentProgress)
        assertEquals(4, race.second.currentProgress)
        race.reset()
        advanceUntilIdle()
    }
}

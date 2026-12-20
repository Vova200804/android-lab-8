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
        val participant = RaceParticipant("Тест", 50)
        launch { participant.run() }
        advanceTimeBy(50)
        assertEquals(0, participant.currentProgress)
        runCurrent()
        assertEquals(1, participant.currentProgress)
    }

    @Test fun stopsAtOneHundred() = runTest {
        val participant = RaceParticipant("Тест", 30)
        launch { participant.run() }
        advanceTimeBy(30L * 100)
        runCurrent()
        assertEquals(100, participant.currentProgress)
    }

    @Test fun waitsForBothRunnersAndKeepsWinner() = runTest {
        val race = RaceViewModel()
        race.toggle()
        advanceTimeBy(10_000)
        assertEquals(100, race.second.currentProgress)
        assertTrue(race.first.currentProgress in 1..99)
        assertEquals(Phase.Running, race.phase)
        advanceUntilIdle()
        assertEquals(Phase.Finished, race.phase)
        assertEquals(100, race.first.currentProgress)
        assertEquals(race.second.name, race.winner)
    }

    @Test fun pauseResumeAndResetCancelTimers() = runTest {
        val race = RaceViewModel()
        race.toggle()
        advanceTimeBy(2000)
        race.toggle()
        val progress = race.second.currentProgress
        advanceTimeBy(20_000)
        assertEquals(progress, race.second.currentProgress)
        race.toggle()
        advanceTimeBy(1000)
        assertTrue(race.second.currentProgress > progress)
        race.reset()
        advanceUntilIdle()
        assertEquals(0, race.first.currentProgress)
        assertEquals(0, race.second.currentProgress)
        assertEquals(Phase.Ready, race.phase)
    }
}

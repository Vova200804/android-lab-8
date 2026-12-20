package ru.soldatov.lab8.racetracker

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class RaceUiTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun controlsAndRotationState() {
        val start = ui.activity.getString(R.string.start)
        val pause = ui.activity.getString(R.string.pause)
        val reset = ui.activity.getString(R.string.reset)
        ui.onNodeWithText(start).performScrollTo().performClick()
        ui.mainClock.advanceTimeBy(1100)
        ui.onNodeWithText(pause).performScrollTo().performClick()
        val model = androidx.lifecycle.ViewModelProvider(ui.activity)[RaceViewModel::class.java]
        val progress = model.second.currentProgress
        ui.runOnIdle { check(model.phase == Phase.Paused) }
        ui.activityRule.scenario.recreate()
        ui.runOnIdle {
            val restored = androidx.lifecycle.ViewModelProvider(ui.activity)[RaceViewModel::class.java]
            check(restored.phase == Phase.Paused && restored.second.currentProgress == progress)
        }
        ui.onNodeWithText(start).performScrollTo().assertIsDisplayed().performClick()
        ui.onNodeWithText(reset).performScrollTo().performClick()
        ui.onAllNodesWithText("0%").assertCountEquals(2)
        ui.onNodeWithText(start).assertExists()
    }
}

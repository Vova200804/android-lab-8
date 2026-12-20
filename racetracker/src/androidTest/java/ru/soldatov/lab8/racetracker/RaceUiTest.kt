package ru.soldatov.lab8.racetracker

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class RaceUiTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun controlsAndRotationState() {
        ui.onNodeWithText("Старт").performScrollTo().performClick()
        ui.onNodeWithText("Пауза").performScrollTo().performClick()
        ui.activityRule.scenario.recreate()
        ui.onNodeWithText("Продолжить").performScrollTo().assertIsDisplayed().performClick()
        ui.onNodeWithText("Сброс").performScrollTo().performClick()
        ui.onAllNodesWithText("0%").assertCountEquals(2)
        ui.onNodeWithText("Старт").assertExists()
    }
}

package ru.soldatov.lab8.marsphotos

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test

class MarsUiTest {
    @get:Rule val ui = createComposeRule()

    @Test fun retryOpensGalleryAndPhotoCanBeViewed() {
        // Пустой адрес исключает обращение к реальному серверу.
        val images = listOf(MarsPhoto("42", ""))
        ui.setContent {
            var state by remember { mutableStateOf<MarsState>(MarsState.Error("Нет сети")) }
            MarsScreen(state) { state = MarsState.Gallery(images) }
        }
        ui.onNodeWithText("Повторить").performScrollTo().performClick()
        ui.onNodeWithText("№ 42").performClick()
        ui.onNodeWithText("Снимок № 42").assertExists()
        ui.onNodeWithContentDescription("К галерее").performClick()
        ui.onNodeWithText("Снимков в архиве · 1").assertExists()
    }
}

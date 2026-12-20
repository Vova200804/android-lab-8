package ru.soldatov.lab8.marsphotos

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test
import ru.soldatov.lab8.marsphotos.model.MarsPhoto

class MarsUiTest {
    @get:Rule val ui = createComposeRule()

    @Test fun retryOpensGalleryAndPhotoCanBeViewed() {
        // Пустой адрес исключает обращение к реальному серверу.
        val images = listOf(MarsPhoto("42", ""))
        ui.setContent {
            var state by remember { mutableStateOf<MarsUiState>(MarsUiState.Error) }
            MarsPhotosApp(state) { state = MarsUiState.Success(images) }
        }
        ui.onNodeWithText("Mars Photos").assertIsDisplayed()
        ui.onNodeWithTag("retry").performScrollTo().performClick()
        ui.onNodeWithTag("photo-42").assertIsDisplayed().performClick()
        ui.onNodeWithTag("viewer").assertIsDisplayed()
        ui.onNodeWithTag("back").performClick()
        ui.onNodeWithTag("photo-42").assertIsDisplayed()
        ui.onNodeWithText("№ 42").assertDoesNotExist()
    }
}

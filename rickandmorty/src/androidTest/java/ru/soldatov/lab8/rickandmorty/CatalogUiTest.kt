package ru.soldatov.lab8.rickandmorty

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewmodel.compose.viewModel
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class CatalogUiTest {
    @get:Rule val ui = createComposeRule()

    @Test fun retryPaginationDetailsAndReturn() {
        val repository = object : CatalogRepository {
            var firstAttempt = true

            override suspend fun page(number: Int): Page {
                if (firstAttempt) {
                    firstAttempt = false
                    throw IOException("offline")
                }
                val ids = if (number == 1) 1..10 else 11..11
                return Page(PageInfo(11, 2), ids.map { id ->
                    Person(id, "Герой $id", "Human", "", "Alive", "Male", "",
                        Place(), Place(), listOf("https://example.org/episode/12"))
                })
            }

            override suspend fun episodes(ids: List<Int>) = listOf(Episode(ids.single(), "S02E01", "Серия 12"))
        }
        ui.setContent {
            CatalogApp(viewModel { PeopleViewModel(repository) }, viewModel { DetailsViewModel(repository) })
        }
        ui.onNodeWithText("Повторить").performScrollTo().performClick()
        ui.waitUntil(5000) { ui.onAllNodesWithTag("people").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("people").performScrollToIndex(9)
        ui.waitUntil(5000) {
            ui.onAllNodesWithText("Загружено · 11 из 11").fetchSemanticsNodes().isNotEmpty()
        }
        ui.onNodeWithTag("people").performScrollToIndex(10)
        ui.onNodeWithText("Герой 11").performClick()
        ui.onNodeWithText("Персонаж № 11").assertExists()
        ui.onNodeWithTag("details").performScrollToIndex(2)
        ui.waitUntil(5000) { ui.onAllNodesWithText("S02E01").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("details").performScrollToNode(hasText("S02E01"))
        ui.onNodeWithText("Серия 12").assertIsDisplayed()
        ui.onNodeWithContentDescription("К списку").performClick()
        ui.onNodeWithText("Герой 11").assertIsDisplayed()
    }
}

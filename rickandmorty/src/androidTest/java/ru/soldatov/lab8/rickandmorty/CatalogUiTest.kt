package ru.soldatov.lab8.rickandmorty

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewmodel.compose.viewModel
import com.google.gson.Gson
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
                if (number == 2) {
                    val json = """
                        {"info":{"count":12,"pages":2},"results":[
                            {"id":11,"name":"Рик Санчез","episode":["https://example.org/episode/12"]},
                            {"id":12,"name":"Морти Смит","image":null}
                        ]}
                    """
                    return Gson().fromJson(json, Page::class.java)
                }
                return Page(PageInfo(12, 2), (1..10).map { id ->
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
            ui.onAllNodesWithText("Загружено · 12 из 12").fetchSemanticsNodes().isNotEmpty()
        }
        ui.onNodeWithTag("people").performScrollToIndex(11)
        ui.onNodeWithText("МС", useUnmergedTree = true).assertIsDisplayed()
        ui.onNodeWithTag("people").performScrollToIndex(10)
        ui.onNodeWithText("РС", useUnmergedTree = true).assertIsDisplayed()
        ui.onNodeWithText("Рик Санчез").performClick()
        ui.onNodeWithText("Персонаж № 11").assertExists()
        ui.onNodeWithText("РС").assertIsDisplayed()
        ui.onNodeWithTag("details").performScrollToIndex(2)
        ui.waitUntil(5000) { ui.onAllNodesWithText("S02E01").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("details").performScrollToNode(hasText("S02E01"))
        ui.onNodeWithText("Серия 12").assertIsDisplayed()
        ui.onNodeWithContentDescription("К списку").performClick()
        ui.onNodeWithText("Рик Санчез").assertIsDisplayed()
    }
}

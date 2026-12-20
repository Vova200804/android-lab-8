package ru.soldatov.lab8.rickandmorty

import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewmodel.compose.viewModel
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class CatalogUiTest {
    @get:Rule val ui = createComposeRule()

    @Test fun offlinePaginationDetailsAndReturn() {
        val offline = object : CatalogRepository {
            override suspend fun page(number: Int): Page = throw IOException("offline")
            override suspend fun episodes(ids: List<Int>): List<Episode> = error("Unexpected call")
        }
        ui.setContent {
            val resources = LocalContext.current.resources
            val sources = Sources(offline, SampleCatalog {
                resources.openRawResource(R.raw.examples).bufferedReader()
            })
            CatalogApp(viewModel { PeopleViewModel(sources) }, viewModel { DetailsViewModel(sources) })
        }
        ui.onNodeWithText("Открыть примеры").performScrollTo().performClick()
        ui.waitUntil(5000) { ui.onAllNodesWithTag("people").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("people").performScrollToIndex(9)
        ui.waitUntil(5000) {
            ui.onAllNodesWithText("Примеры · 20 из 20").fetchSemanticsNodes().isNotEmpty()
        }
        ui.onNodeWithTag("people").performScrollToIndex(10)
        ui.onNodeWithText("Albert Einstein").performClick()
        ui.onNodeWithText("Персонаж № 11").assertExists()
        ui.onNodeWithTag("details").performScrollToIndex(2)
        ui.waitUntil(5000) { ui.onAllNodesWithText("S02E01").fetchSemanticsNodes().isNotEmpty() }
        ui.onNodeWithTag("details").performScrollToNode(hasText("S02E01"))
        ui.onNodeWithText("A Rickle in Time").assertIsDisplayed()
        ui.onNodeWithContentDescription("К списку").performClick()
        ui.onNodeWithText("Albert Einstein").assertIsDisplayed()
    }
}

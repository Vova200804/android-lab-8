package ru.soldatov.lab8.rickandmorty

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class CatalogTest {
    @get:Rule val main = MainDispatcherRule()
    private val first = Person(
        1, "First", "Human", "", "Alive", "Male", "",
        Place(), Place(), listOf("https://example.org/episode/4", "https://example.org/episode/5/")
    )
    private val second = first.copy(id = 2, name = "Second", episode = listOf("5"))

    private inner class FakeRepository : CatalogRepository {
        val pages = mutableListOf<Int>()
        var failNext = false
        override suspend fun page(number: Int): Page {
            pages.add(number)
            checkNetwork()
            val people = if (number == 1) listOf(first) else listOf(first, second)
            return Page(PageInfo(2, 2), people)
        }

        override suspend fun episodes(ids: List<Int>): List<Episode> {
            checkNetwork()
            delay(10)
            return ids.map { Episode(it, "S01E0$it", "Episode $it") }
        }

        private fun checkNetwork() {
            if (failNext) {
                failNext = false
                throw IOException("offline")
            }
        }
    }

    @Test fun pageFailurePreservesRowsAndRetriesSamePageOnce() = runTest {
        val repo = FakeRepository()
        val vm = PeopleViewModel(Sources(repo, repo))
        vm.nextPage()
        runCurrent()
        assertEquals(listOf(1), repo.pages)
        repo.failNext = true
        vm.nextPage()
        runCurrent()
        assertNotNull(vm.state.value.error)
        assertEquals(1, vm.state.value.page)
        assertEquals(listOf(first), vm.state.value.people)
        vm.nextPage()
        vm.nextPage()
        advanceUntilIdle()
        assertNull(vm.state.value.error)
        assertEquals(listOf(first, second), vm.state.value.people)
        vm.nextPage()
        advanceUntilIdle()
        assertEquals(listOf(1, 2, 2), repo.pages)
    }

    @Test fun samplesAndNetworkUseSeparateRepositories() = runTest {
        val real = FakeRepository().apply { failNext = true }
        val samples = FakeRepository()
        val vm = PeopleViewModel(Sources(real, samples))
        runCurrent()
        assertNotNull(vm.state.value.error)
        vm.restart(true)
        runCurrent()
        assertTrue(vm.state.value.demo)
        assertEquals(listOf(1), samples.pages)
        vm.restart(false)
        runCurrent()
        assertFalse(vm.state.value.demo)
        assertEquals(listOf(1, 1), real.pages)
    }

    @Test fun detailErrorKeepsPersonAndSupportsRetry() = runTest {
        val repo = FakeRepository().apply { failNext = true }
        val vm = DetailsViewModel(Sources(repo, repo))
        vm.open(first, false)
        runCurrent()
        assertEquals(first, vm.state.value.person)
        assertNotNull(vm.state.value.error)
        vm.open(first, false)
        advanceUntilIdle()
        assertEquals(listOf(4, 5), vm.state.value.episodes.map { it.id })
        assertNull(vm.state.value.error)
    }

    @Test fun previousRequestCannotReplaceNewDetails() = runTest {
        val repo = FakeRepository()
        val vm = DetailsViewModel(Sources(repo, repo))
        vm.open(first, true)
        runCurrent()
        vm.open(second, true)
        advanceUntilIdle()
        assertEquals(second, vm.state.value.person)
        assertEquals(listOf(5), vm.state.value.episodes.map { it.id })
        vm.open(first, true)
        runCurrent()
        vm.close()
        advanceUntilIdle()
        assertEquals(DetailsState(), vm.state.value)
    }

    @Test fun repositoryHandlesSingleObjectAndArrayResponses() = runTest {
        val calls = mutableListOf<String>()
        val fakeApi = object : CatalogApi {
            override suspend fun people(number: Int): Page = error("Unexpected call")
            override suspend fun episode(id: Int): Episode {
                calls.add(id.toString())
                return Episode(id, "S01E01", "First")
            }
            override suspend fun episodes(ids: String): List<Episode> {
                calls.add(ids)
                return listOf(Episode(5, "S01E05", "Five"), Episode(4, "S01E04", "Four"))
            }
        }
        val repo = NetworkCatalog(fakeApi)
        assertTrue(repo.episodes(emptyList()).isEmpty())
        assertEquals(5, repo.episodes(second.episodeIds()).single().id)
        assertEquals(listOf(4, 5), repo.episodes(first.episodeIds()).map { it.id })
        assertEquals(listOf("5", "4,5"), calls)
    }
}

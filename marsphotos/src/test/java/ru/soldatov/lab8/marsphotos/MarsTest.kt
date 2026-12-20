package ru.soldatov.lab8.marsphotos

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class MarsTest {
    @get:Rule val main = MainDispatcherRule()
    private val photos = listOf(MarsPhoto("7", "https://example.org/seven.jpg"))

    @Test fun serializationReadsApiFields() {
        val json = """[{"id":"7","img_src":"https://example.org/seven.jpg"}]"""
        assertEquals(photos, Json.decodeFromString<List<MarsPhoto>>(json))
    }

    @Test fun repositoryReturnsFakeApiPhotos() = runTest {
        val api = MarsApi { photos }
        assertEquals(photos, NetworkMarsRepository(api).photos())
    }

    @Test fun repositoryNormalizesInsecureUrlsAndDuplicateIds() = runTest {
        val api = MarsApi { listOf(MarsPhoto("7", "http://example.org/seven.jpg")) + photos }
        assertEquals(photos, NetworkMarsRepository(api).photos())
    }

    @Test fun viewModelLoadsFromFakeRepository() = runTest {
        val vm = MarsViewModel(MarsRepository { photos })
        assertEquals(MarsState.Loading, vm.state.value)
        runCurrent()
        assertEquals(MarsState.Gallery(photos), vm.state.value)
    }

    @Test fun retryAfterOfflineDoesNotStartConcurrentRequests() = runTest {
        var attempts = 0
        val vm = MarsViewModel(MarsRepository {
            if (++attempts == 1) throw IOException("offline")
            photos
        })
        runCurrent()
        assertTrue(vm.state.value is MarsState.Error)
        vm.retry()
        vm.retry()
        runCurrent()
        assertEquals(2, attempts)
        assertEquals(MarsState.Gallery(photos), vm.state.value)
    }
}

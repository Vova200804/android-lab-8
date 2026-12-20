package ru.soldatov.lab8.marsphotos

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.*
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import java.io.IOException
import ru.soldatov.lab8.marsphotos.model.MarsPhoto
import ru.soldatov.lab8.marsphotos.network.MarsApiService
import ru.soldatov.lab8.marsphotos.data.MarsPhotosRepository
import ru.soldatov.lab8.marsphotos.data.NetworkMarsPhotosRepository

@OptIn(ExperimentalCoroutinesApi::class)
class MarsTest {
    @get:Rule val main = MainDispatcherRule()
    private val photos = listOf(MarsPhoto("7", "https://example.org/seven.jpg"))

    @Test fun serializationReadsApiFields() {
        val json = """[{"id":"7","img_src":"https://example.org/seven.jpg"}]"""
        assertEquals(photos, Json.decodeFromString<List<MarsPhoto>>(json))
    }

    @Test fun repositoryReturnsFakeApiPhotos() = runTest {
        val api = MarsApiService { photos }
        assertEquals(photos, NetworkMarsPhotosRepository(api).getMarsPhotos())
    }

    @Test fun repositoryNormalizesInsecureUrlsAndDuplicateIds() = runTest {
        val api = MarsApiService { listOf(MarsPhoto("7", "http://example.org/seven.jpg")) + photos }
        assertEquals(photos, NetworkMarsPhotosRepository(api).getMarsPhotos())
    }

    @Test fun viewModelLoadsFromFakeRepository() = runTest {
        val vm = MarsViewModel(MarsPhotosRepository { photos })
        assertEquals(MarsUiState.Loading, vm.marsUiState)
        runCurrent()
        assertEquals(MarsUiState.Success(photos), vm.marsUiState)
    }

    @Test fun retryAfterOfflineDoesNotStartConcurrentRequests() = runTest {
        var attempts = 0
        val vm = MarsViewModel(MarsPhotosRepository {
            if (++attempts == 1) throw IOException("offline")
            photos
        })
        runCurrent()
        assertTrue(vm.marsUiState is MarsUiState.Error)
        vm.getMarsPhotos()
        vm.getMarsPhotos()
        runCurrent()
        assertEquals(2, attempts)
        assertEquals(MarsUiState.Success(photos), vm.marsUiState)
    }
}

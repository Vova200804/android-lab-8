package ru.soldatov.lab8.marsphotos

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ru.soldatov.lab8.marsphotos.data.MarsPhotosRepository
import ru.soldatov.lab8.marsphotos.model.MarsPhoto

sealed interface MarsUiState {
    data object Loading : MarsUiState
    data class Success(val photos: List<MarsPhoto>) : MarsUiState
    data object Error : MarsUiState
}

class MarsViewModel(private val marsPhotosRepository: MarsPhotosRepository) : ViewModel() {
    var marsUiState: MarsUiState by mutableStateOf(MarsUiState.Loading)
        private set
    private var loading = false

    init { getMarsPhotos() }

    fun getMarsPhotos() {
        if (loading) return
        loading = true
        marsUiState = MarsUiState.Loading
        viewModelScope.launch {
            try {
                marsUiState = MarsUiState.Success(marsPhotosRepository.getMarsPhotos())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                marsUiState = MarsUiState.Error
            } finally {
                loading = false
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as MarsPhotosApplication
                MarsViewModel(app.container.marsPhotosRepository)
            }
        }
    }
}

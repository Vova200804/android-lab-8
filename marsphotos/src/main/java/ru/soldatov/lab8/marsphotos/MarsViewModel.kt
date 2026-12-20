package ru.soldatov.lab8.marsphotos

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import retrofit2.HttpException
import java.io.IOException

sealed interface MarsState {
    data object Loading : MarsState
    data class Gallery(val photos: List<MarsPhoto>) : MarsState
    data class Error(val message: String) : MarsState
}

class MarsViewModel(private val repository: MarsRepository) : ViewModel() {
    private val _state = MutableStateFlow<MarsState>(MarsState.Loading)
    val state = _state.asStateFlow()

    init { load() }

    fun retry() {
        if (_state.value != MarsState.Loading) load()
    }

    private fun load() {
        _state.value = MarsState.Loading
        viewModelScope.launch {
            _state.value = try {
                MarsState.Gallery(repository.photos())
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                MarsState.Error(when (error) {
                    is HttpException -> "Сервер вернул код ${error.code()}. Попробуйте позже."
                    is IOException -> "Проверьте подключение к интернету и попробуйте снова."
                    else -> "Не удалось прочитать ответ сервера."
                })
            }
        }
    }
}

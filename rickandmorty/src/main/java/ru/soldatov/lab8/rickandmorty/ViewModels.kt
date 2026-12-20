package ru.soldatov.lab8.rickandmorty

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import retrofit2.HttpException
import java.io.IOException

data class PeopleState(
    val people: List<Person> = emptyList(),
    val page: Int = 0,
    val totalPages: Int = 1,
    val count: Int = 0,
    val loading: Boolean = false,
    val error: String? = null
)

private fun Exception.friendlyMessage() = when (this) {
    is HttpException -> "Ошибка сервера (${code()}). Попробуйте позже."
    is IOException -> "Проверьте интернет и повторите запрос."
    else -> "Не получилось прочитать данные."
}

class PeopleViewModel(private val repository: CatalogRepository) : ViewModel() {
    private val _state = MutableStateFlow(PeopleState())
    val state = _state.asStateFlow()
    private var request: Job? = null

    init { nextPage() }

    fun restart() {
        request?.cancel()
        _state.value = PeopleState()
        nextPage()
    }

    fun nextPage() {
        val current = _state.value
        if (current.loading || current.page >= current.totalPages) return
        _state.value = current.copy(loading = true, error = null)
        request = viewModelScope.launch {
            val number = current.page + 1
            val updated = try {
                val result = repository.page(number)
                current.copy(
                    people = (current.people + result.results).distinctBy { it.id },
                    page = number, totalPages = result.info.pages, count = result.info.count,
                    error = null
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                // При повторе запросим ту же страницу, не потеряв загруженные строки.
                current.copy(error = e.friendlyMessage())
            }
            // Опоздавшая ошибка отменённого запроса тоже не должна изменять экран.
            ensureActive()
            _state.value = updated
        }
    }
}

data class DetailsState(
    val person: Person? = null,
    val episodes: List<Episode> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null
)

class DetailsViewModel(private val repository: CatalogRepository) : ViewModel() {
    private val _state = MutableStateFlow(DetailsState())
    val state = _state.asStateFlow()
    private var request: Job? = null

    fun open(person: Person) {
        request?.cancel()
        val initial = DetailsState(person)
        _state.value = initial.copy(loading = true)
        request = viewModelScope.launch {
            val updated = try {
                initial.copy(episodes = repository.episodes(person.episodeIds()))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                initial.copy(error = e.friendlyMessage())
            }
            ensureActive()
            _state.value = updated
        }
    }

    fun close() {
        request?.cancel()
        _state.value = DetailsState()
    }
}

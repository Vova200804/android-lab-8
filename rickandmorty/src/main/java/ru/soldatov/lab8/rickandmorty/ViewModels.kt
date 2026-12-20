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
    val error: String? = null,
    val demo: Boolean = false
)

private fun Exception.friendlyMessage() = when (this) {
    is HttpException -> "Ошибка сервера (${code()}). Попробуйте позже."
    is IOException -> "Проверьте интернет и повторите запрос."
    else -> "Не получилось прочитать данные."
}

class PeopleViewModel(private val sources: Sources) : ViewModel() {
    private val _state = MutableStateFlow(PeopleState())
    val state = _state.asStateFlow()
    private var request: Job? = null

    init { nextPage() }

    fun restart(demo: Boolean) {
        request?.cancel()
        _state.value = PeopleState(demo = demo)
        nextPage()
    }

    fun nextPage() {
        val current = _state.value
        if (current.loading || current.page >= current.totalPages) return
        _state.value = current.copy(loading = true, error = null)
        request = viewModelScope.launch {
            val number = current.page + 1
            _state.value = try {
                val result = sources.repository(current.demo).page(number)
                ensureActive()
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
        }
    }
}

data class DetailsState(
    val person: Person? = null,
    val demo: Boolean = false,
    val episodes: List<Episode> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null
)

class DetailsViewModel(private val sources: Sources) : ViewModel() {
    private val _state = MutableStateFlow(DetailsState())
    val state = _state.asStateFlow()
    private var request: Job? = null

    fun open(person: Person, demo: Boolean) {
        request?.cancel()
        val initial = DetailsState(person, demo)
        _state.value = initial.copy(loading = true)
        request = viewModelScope.launch {
            _state.value = try {
                val episodes = sources.repository(demo).episodes(person.episodeIds())
                ensureActive()
                initial.copy(episodes = episodes)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                initial.copy(error = e.friendlyMessage())
            }
        }
    }

    fun close() {
        request?.cancel()
        _state.value = DetailsState()
    }
}

package ru.soldatov.lab8.rickandmorty

import android.app.Application
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*

data class Place(val name: String? = null)

// Gson возвращает null и при пропуске поля, и при явном null в JSON.
data class Person(
    val id: Int,
    val name: String?,
    val species: String?,
    val image: String?,
    val status: String?,
    val gender: String?,
    val type: String?,
    val origin: Place?,
    val location: Place?,
    val episode: List<String>?
) {
    val displayName get() = name?.takeIf { it.isNotBlank() } ?: "Персонаж № $id"

    // API возвращает ссылки вида /episode/42.
    fun episodeIds() = episode.orEmpty().map { it.trimEnd('/').substringAfterLast('/').toInt() }.distinct()
}

data class Episode(val id: Int, val episode: String, val name: String)
data class PageInfo(val count: Int, val pages: Int)
data class Page(val info: PageInfo, val results: List<Person>)

interface CatalogApi {
    @GET("character")
    suspend fun people(@Query("page") number: Int): Page

    @GET("episode/{id}")
    suspend fun episode(@Path("id") id: Int): Episode

    @GET("episode/{ids}")
    suspend fun episodes(@Path("ids") ids: String): List<Episode>
}

interface CatalogRepository {
    suspend fun page(number: Int): Page
    suspend fun episodes(ids: List<Int>): List<Episode>
}

class NetworkCatalog(private val api: CatalogApi) : CatalogRepository {
    override suspend fun page(number: Int) = api.people(number)

    // Для одного номера API отдаёт объект, для нескольких — массив.
    override suspend fun episodes(ids: List<Int>): List<Episode> = when (ids.size) {
        0 -> emptyList()
        1 -> listOf(api.episode(ids.first()))
        else -> api.episodes(ids.joinToString(",")).sortedBy { it.id }
    }
}

class LabApplication : Application() {
    val repository: CatalogRepository by lazy {
        val api = Retrofit.Builder()
            .baseUrl("https://rickandmortyapi.com/api/")
            .addConverterFactory(GsonConverterFactory.create())
            .build().create(CatalogApi::class.java)
        NetworkCatalog(api)
    }
}

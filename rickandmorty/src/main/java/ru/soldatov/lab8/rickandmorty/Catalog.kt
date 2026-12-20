package ru.soldatov.lab8.rickandmorty

import android.app.Application
import com.google.gson.Gson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.*
import java.io.Reader

data class Place(val name: String = "unknown")

data class Person(
    val id: Int,
    val name: String,
    val species: String,
    val image: String,
    val status: String,
    val gender: String,
    val type: String,
    val origin: Place,
    val location: Place,
    val episode: List<String>
) {
    // API возвращает ссылки, а в локальной выборке достаточно номеров.
    fun episodeIds() = episode.map { it.trimEnd('/').substringAfterLast('/').toInt() }.distinct()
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

class SampleCatalog(private val openFile: () -> Reader) : CatalogRepository {
    private data class Data(val people: List<Person>, val episodes: List<Episode>)
    private val data by lazy { openFile().use { Gson().fromJson(it, Data::class.java) } }

    override suspend fun page(number: Int): Page = withContext(Dispatchers.IO) {
        val people = data.people
        val size = 10
        val pages = (people.size + size - 1) / size
        Page(PageInfo(people.size, pages), people.drop((number - 1) * size).take(size))
    }

    override suspend fun episodes(ids: List<Int>): List<Episode> = withContext(Dispatchers.IO) {
        data.episodes.filter { it.id in ids }
    }
}

class Sources(val network: CatalogRepository, val samples: CatalogRepository) {
    fun repository(demo: Boolean) = if (demo) samples else network
}

class LabApplication : Application() {
    val sources by lazy {
        val api = Retrofit.Builder()
            .baseUrl("https://rickandmortyapi.com/api/")
            .addConverterFactory(GsonConverterFactory.create())
            .build().create(CatalogApi::class.java)
        Sources(NetworkCatalog(api), SampleCatalog {
            resources.openRawResource(R.raw.examples).bufferedReader()
        })
    }
}

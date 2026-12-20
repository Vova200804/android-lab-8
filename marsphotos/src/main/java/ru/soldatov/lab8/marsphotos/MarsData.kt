package ru.soldatov.lab8.marsphotos

import android.app.Application
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import retrofit2.http.GET

@Serializable
data class MarsPhoto(val id: String, @SerialName("img_src") val imgSrc: String)

fun interface MarsApi {
    @GET("photos")
    suspend fun photos(): List<MarsPhoto>
}

fun interface MarsRepository {
    suspend fun photos(): List<MarsPhoto>
}

class NetworkMarsRepository(private val api: MarsApi) : MarsRepository {
    override suspend fun photos(): List<MarsPhoto> =
        api.photos().distinctBy { it.id }.map { photo ->
            // Старые записи могут ссылаться на тот же сервер по HTTP.
            val address = photo.imgSrc
            if (address.startsWith("http://")) {
                photo.copy(imgSrc = "https://" + address.removePrefix("http://"))
            } else photo
        }
}

class AppContainer {
    private val format = Json { ignoreUnknownKeys = true }

    private val api by lazy {
        Retrofit.Builder()
            .baseUrl("https://android-kotlin-fun-mars-server.appspot.com/")
            .addConverterFactory(
                format.asConverterFactory("application/json".toMediaType())
            )
            .build().create(MarsApi::class.java)
    }
    val repository: MarsRepository by lazy { NetworkMarsRepository(api) }
}

class LabApplication : Application() {
    val container = AppContainer()
}

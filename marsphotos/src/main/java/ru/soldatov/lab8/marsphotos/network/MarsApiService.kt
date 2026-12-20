package ru.soldatov.lab8.marsphotos.network

import retrofit2.http.GET
import ru.soldatov.lab8.marsphotos.model.MarsPhoto

fun interface MarsApiService {
    @GET("photos")
    suspend fun getPhotos(): List<MarsPhoto>
}

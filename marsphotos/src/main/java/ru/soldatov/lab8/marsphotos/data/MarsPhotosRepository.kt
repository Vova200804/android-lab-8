package ru.soldatov.lab8.marsphotos.data

import ru.soldatov.lab8.marsphotos.model.MarsPhoto
import ru.soldatov.lab8.marsphotos.network.MarsApiService

fun interface MarsPhotosRepository {
    suspend fun getMarsPhotos(): List<MarsPhoto>
}

class NetworkMarsPhotosRepository(private val marsApiService: MarsApiService) : MarsPhotosRepository {
    override suspend fun getMarsPhotos(): List<MarsPhoto> =
        marsApiService.getPhotos().distinctBy { it.id }.map { photo ->
            // Для старых адресов используем защищённый вариант той же ссылки.
            val address = photo.imgSrc
            if (address.startsWith("http://")) {
                photo.copy(imgSrc = "https://" + address.removePrefix("http://"))
            } else photo
        }
}

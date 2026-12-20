package ru.soldatov.lab8.marsphotos

import android.app.Application
import ru.soldatov.lab8.marsphotos.data.AppContainer
import ru.soldatov.lab8.marsphotos.data.DefaultAppContainer

class MarsPhotosApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer()
    }
}

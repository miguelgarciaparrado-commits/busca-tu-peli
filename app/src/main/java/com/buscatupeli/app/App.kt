package com.buscatupeli.app

import android.app.Application
import com.buscatupeli.app.data.AppContainer

class App : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        instance = this
    }

    companion object {
        @Volatile private var instance: App? = null
        fun container(): AppContainer = requireNotNull(instance) {
            "App.onCreate no ejecutado todavía"
        }.container
    }
}

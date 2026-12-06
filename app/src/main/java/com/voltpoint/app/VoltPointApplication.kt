package com.voltpoint.app

import android.app.Application
import android.content.Context
import com.voltpoint.app.core.AppContainer
import org.osmdroid.config.Configuration
import java.io.File

class VoltPointApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        configureOsmdroid()
        container = AppContainer(this)
    }

    private fun configureOsmdroid() {
        val config = Configuration.getInstance()
        config.load(this, getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
        config.userAgentValue = "VoltPoint/${BuildConfig.VERSION_NAME} (${BuildConfig.APPLICATION_ID}; course project)"
        val base = File(cacheDir, "osmdroid")
        config.osmdroidBasePath = base
        config.osmdroidTileCache = File(base, "tiles")
        config.tileFileSystemCacheMaxBytes = 50L * 1024 * 1024
        config.tileFileSystemCacheTrimBytes = 40L * 1024 * 1024
    }
}

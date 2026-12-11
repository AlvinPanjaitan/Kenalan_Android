package com.kenalan.app

import android.app.Application
import org.osmdroid.config.Configuration

class KenalanApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // OSMdroid requires a valid User-Agent per OpenStreetMap tile usage policy.
        Configuration.getInstance().apply {
            userAgentValue = "$packageName/${BuildConfig.VERSION_NAME}"
            load(applicationContext, getSharedPreferences("osmdroid", MODE_PRIVATE))
        }
    }
}

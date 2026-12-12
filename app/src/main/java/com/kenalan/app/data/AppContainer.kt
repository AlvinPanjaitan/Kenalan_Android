package com.kenalan.app.data

import android.content.Context
import com.kenalan.app.data.local.SettingsDataStore
import com.kenalan.app.data.repository.AuthRepository

class AppContainer(context: Context) {
    val settingsDataStore: SettingsDataStore = SettingsDataStore(context.applicationContext)
    val authRepository: AuthRepository = AuthRepository()
}

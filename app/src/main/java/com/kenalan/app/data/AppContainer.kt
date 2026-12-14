package com.kenalan.app.data

import android.content.Context
import com.kenalan.app.data.local.SettingsDataStore
import com.kenalan.app.data.repository.AuthRepository
import com.kenalan.app.data.repository.ProfileRepository

class AppContainer(context: Context) {
    val settingsDataStore: SettingsDataStore = SettingsDataStore(context.applicationContext)
    val authRepository: AuthRepository = AuthRepository()
    val profileRepository: ProfileRepository = ProfileRepository()
}

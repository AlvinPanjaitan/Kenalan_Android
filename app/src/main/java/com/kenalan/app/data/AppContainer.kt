package com.kenalan.app.data

import android.content.Context
import com.kenalan.app.data.local.SettingsDataStore
import com.kenalan.app.data.repository.AuthRepository
import com.kenalan.app.data.repository.LocationContextRepository
import com.kenalan.app.data.repository.ProfileRepository
import com.kenalan.app.data.repository.SocialRepository
import com.kenalan.app.data.repository.StampRepository

class AppContainer(context: Context) {
    val settingsDataStore: SettingsDataStore = SettingsDataStore(context.applicationContext)
    val authRepository: AuthRepository = AuthRepository()
    val profileRepository: ProfileRepository = ProfileRepository()
    val stampRepository: StampRepository = StampRepository()
    val socialRepository: SocialRepository = SocialRepository()
    val locationContextRepository: LocationContextRepository = LocationContextRepository()
}

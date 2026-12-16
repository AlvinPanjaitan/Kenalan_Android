package com.kenalan.app.ui.navigation

object Routes {
    const val WELCOME = "welcome"
    const val LOGIN = "login"
    const val FORGOT_PASSWORD = "forgot_password"
    const val ACTIVATE_NFC = "activate_nfc"
    const val ACTIVATE_NFC_WITH_TOKEN = "activate_nfc/{token}"
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val EDIT_PROFILE = "edit_profile"
    const val STAMP_THREAD = "stamp_thread/{stampId}"
    const val STAMP_HISTORY = "stamp_history/{userId}"
    const val USER_PROFILE = "user_profile/{userId}"

    fun activateNfc(token: String? = null): String {
        val cleaned = token?.trim().orEmpty()
        return if (cleaned.isNotEmpty()) "activate_nfc/$cleaned" else ACTIVATE_NFC
    }

    fun stampThread(stampId: String): String = "stamp_thread/$stampId"
    fun stampHistory(userId: String): String = "stamp_history/$userId"
    fun userProfile(userId: String): String = "user_profile/$userId"
}

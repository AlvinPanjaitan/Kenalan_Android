package com.kenalan.app.ui.navigation

object Routes {
    const val WELCOME = "welcome"
    const val LOGIN = "login"
    const val FORGOT_PASSWORD = "forgot_password"
    const val ACTIVATE_NFC = "activate_nfc"
    const val ACTIVATE_NFC_WITH_TOKEN = "activate_nfc/{token}"
    const val HOME = "home"
    const val SETTINGS = "settings"

    fun activateNfc(token: String? = null): String {
        val cleaned = token?.trim().orEmpty()
        return if (cleaned.isNotEmpty()) "activate_nfc/$cleaned" else ACTIVATE_NFC
    }
}

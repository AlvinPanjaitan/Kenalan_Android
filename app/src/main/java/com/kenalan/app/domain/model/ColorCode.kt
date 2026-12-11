package com.kenalan.app.domain.model

enum class ColorCode(
    val key: String,
    val emoji: String,
    val label: String,
    val title: String,
    val description: String,
    val shouldPulse: Boolean = false
) {
    MINT(
        key = "mint",
        emoji = "🟢",
        label = "Mint",
        title = "Open to Chat",
        description = "Sapa aku! Aku lagi santai dan terbuka buat ngobrol."
    ),
    YELLOW(
        key = "yellow",
        emoji = "🟡",
        label = "Yellow",
        title = "Focus Mode",
        description = "Lagi fokus ngerjain sesuatu. Sapa singkat aja ya."
    ),
    GREY(
        key = "grey",
        emoji = "⚪",
        label = "Grey",
        title = "Do Not Disturb",
        description = "Sedang butuh waktu sendiri. Nanti aku balik lagi."
    ),
    RED(
        key = "red",
        emoji = "🔴",
        label = "Red",
        title = "Open for Connection",
        description = "Aktif nyari kenalan baru — jangan ragu kirim PING!",
        shouldPulse = true
    );

    companion object {
        val DEFAULT: ColorCode = MINT

        fun fromKey(key: String?): ColorCode {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: DEFAULT
        }
    }
}

package com.kenalan.app.domain.model

enum class ThemeMode(
    val key: String,
    val label: String,
    val description: String
) {
    SYSTEM("system", "Ikuti Sistem", "Otomatis menyesuaikan tema perangkat"),
    LIGHT("light", "Terang (Light)", "Tampilan cerah pastel khas Kenalan"),
    DARK("dark", "Gelap (Dark)", "Nyaman dipakai di ruangan redup");

    companion object {
        fun fromKey(key: String?): ThemeMode {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: SYSTEM
        }
    }
}

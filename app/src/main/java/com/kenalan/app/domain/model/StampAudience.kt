package com.kenalan.app.domain.model

enum class StampAudience(
    val key: String,
    val label: String,
    val description: String
) {
    PUBLIC("public", "Publik", "Semua pengguna di sekitar bisa melihat"),
    MUTUAL("mutual", "Mutual aja", "Hanya terlihat oleh kamu dan mutualan");

    companion object {
        fun fromKey(key: String?): StampAudience {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PUBLIC
        }
    }
}

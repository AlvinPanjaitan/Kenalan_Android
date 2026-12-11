package com.kenalan.app.domain.model

enum class SocialVisibility(
    val key: String,
    val label: String,
    val hint: String
) {
    PUBLIC("public", "Publik", "Siapa saja bisa lihat"),
    MUTUAL("mutual", "Mutual aja", "Hanya yang sudah mutualan"),
    OFF("off", "Off", "Disembunyikan");

    companion object {
        val DEFAULT: SocialVisibility = PUBLIC

        fun fromKey(key: String?): SocialVisibility {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: DEFAULT
        }
    }
}

enum class SocialNetwork(
    val key: String,
    val label: String,
    val baseUrl: String,
    val placeholder: String,
    val maxLength: Int
) {
    INSTAGRAM(
        key = "instagram",
        label = "Instagram",
        baseUrl = "https://instagram.com/",
        placeholder = "username atau link",
        maxLength = 300
    ),
    LINKEDIN(
        key = "linkedin",
        label = "LinkedIn",
        baseUrl = "https://linkedin.com/in/",
        placeholder = "nama-kamu atau link",
        maxLength = 300
    ),
    WHATSAPP(
        key = "whatsapp",
        label = "WhatsApp",
        baseUrl = "https://wa.me/",
        placeholder = "08xxx atau +62xxx",
        maxLength = 64
    ),
    LINE(
        key = "line",
        label = "LINE",
        baseUrl = "https://line.me/ti/p/~",
        placeholder = "LINE ID",
        maxLength = 300
    ),
    SPOTIFY(
        key = "spotify",
        label = "Spotify",
        baseUrl = "https://open.spotify.com/user/",
        placeholder = "user id atau link",
        maxLength = 300
    );

    fun toExternalUrl(rawValue: String): String? {
        val trimmed = rawValue.trim()
        if (trimmed.isEmpty()) return null
        if (trimmed.startsWith("http://", ignoreCase = true) ||
            trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return trimmed
        }
        return when (this) {
            WHATSAPP -> {
                val digits = trimmed.filter { it.isDigit() }
                if (digits.isEmpty()) return null
                val normalized = if (digits.startsWith("0")) "62${digits.drop(1)}" else digits
                "$baseUrl$normalized"
            }
            else -> "$baseUrl${trimmed.removePrefix("@")}"
        }
    }

    companion object {
        fun defaultVisibilityMap(): Map<String, SocialVisibility> {
            return entries.associate { it.key to SocialVisibility.DEFAULT }
        }
    }
}

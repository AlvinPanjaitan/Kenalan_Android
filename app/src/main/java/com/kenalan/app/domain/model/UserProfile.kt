package com.kenalan.app.domain.model

data class UserProfile(
    val id: String,
    val username: String,
    val fullName: String,
    val avatarUrl: String = "",
    val faculty: String = "",
    val major: String = "",
    val batch: String = "",
    val bio: String = "",
    val colorCode: ColorCode = ColorCode.DEFAULT,
    val interests: List<String> = emptyList(),
    val isDiscoverable: Boolean = true,
    val stampHistoryPublic: Boolean = false,
    val instagram: String = "",
    val linkedin: String = "",
    val spotify: String = "",
    val whatsapp: String = "",
    val line: String = "",
    val socialVisibility: Map<String, SocialVisibility> = SocialNetwork.defaultVisibilityMap(),
    val createdAt: String = ""
) {
    val firstName: String
        get() = fullName.trim().split(" ").firstOrNull().orEmpty().ifBlank { username }

    fun socialHandle(network: SocialNetwork): String = when (network) {
        SocialNetwork.INSTAGRAM -> instagram
        SocialNetwork.LINKEDIN -> linkedin
        SocialNetwork.SPOTIFY -> spotify
        SocialNetwork.WHATSAPP -> whatsapp
        SocialNetwork.LINE -> line
    }
}

package com.kenalan.app.domain.model

data class LocationStamp(
    val id: String,
    val userId: String,
    val locationLabel: String = "",
    val imageUrl: String? = null,
    val lat: Double? = null,
    val lng: Double? = null,
    val audience: StampAudience = StampAudience.PUBLIC,
    val message: String,
    val createdAt: String,
    val expiresAt: String = "",
    val author: UserProfile? = null,
    val replyCount: Int = 0
)

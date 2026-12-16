package com.kenalan.app.data.remote.supabase

import com.kenalan.app.domain.model.LocationStamp
import com.kenalan.app.domain.model.StampAudience
import com.kenalan.app.domain.model.StampReply
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CountRowDto(
    val count: Int = 0
)

@Serializable
data class StampRowDto(
    val id: String,
    @SerialName("user_id") val userId: String,
    @SerialName("location_label") val locationLabel: String? = null,
    @SerialName("image_url") val imageUrl: String? = null,
    val lat: Double? = null,
    val lng: Double? = null,
    val audience: String? = null,
    val message: String = "",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("expires_at") val expiresAt: String? = null,
    val profile: ProfileRowDto? = null,
    @SerialName("reply_count") val replyCountRows: List<CountRowDto>? = null
)

@Serializable
data class StampReplyRowDto(
    val id: String,
    @SerialName("stamp_id") val stampId: String,
    @SerialName("user_id") val userId: String,
    val message: String = "",
    @SerialName("created_at") val createdAt: String = "",
    val profile: ProfileRowDto? = null
)

@Serializable
data class CreateStampPayloadDto(
    @SerialName("user_id") val userId: String,
    val message: String,
    @SerialName("location_label") val locationLabel: String,
    @SerialName("image_url") val imageUrl: String?,
    val lat: Double,
    val lng: Double,
    val audience: String
)

@Serializable
data class CreateStampReplyPayloadDto(
    @SerialName("stamp_id") val stampId: String,
    @SerialName("user_id") val userId: String,
    val message: String
)

@Serializable
data class CreatePingPayloadDto(
    @SerialName("sender_id") val senderId: String,
    @SerialName("receiver_id") val receiverId: String,
    val message: String,
    val status: String = "pending"
)

fun StampRowDto.toDomain(): LocationStamp {
    val replies = replyCountRows?.firstOrNull()?.count ?: 0
    return LocationStamp(
        id = id,
        userId = userId,
        locationLabel = locationLabel.orEmpty(),
        imageUrl = imageUrl?.takeIf { it.isNotBlank() },
        lat = lat,
        lng = lng,
        audience = StampAudience.fromKey(audience),
        message = message,
        createdAt = createdAt,
        expiresAt = expiresAt.orEmpty(),
        author = profile?.toDomain(),
        replyCount = replies
    )
}

fun StampReplyRowDto.toDomain(): StampReply {
    return StampReply(
        id = id,
        stampId = stampId,
        userId = userId,
        message = message,
        createdAt = createdAt,
        author = profile?.toDomain()
    )
}

package com.kenalan.app.data.remote.supabase

import com.kenalan.app.domain.model.ColorCode
import com.kenalan.app.domain.model.NfcTokenInfo
import com.kenalan.app.domain.model.NfcTokenStatus
import com.kenalan.app.domain.model.SocialNetwork
import com.kenalan.app.domain.model.SocialVisibility
import com.kenalan.app.domain.model.UserProfile
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProfileRowDto(
    val id: String,
    val username: String = "",
    @SerialName("full_name") val fullName: String = "",
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val faculty: String? = null,
    val major: String? = null,
    val batch: String? = null,
    val bio: String? = null,
    @SerialName("color_code") val colorCode: String? = null,
    val interests: List<String>? = null,
    @SerialName("is_discoverable") val isDiscoverable: Boolean? = true,
    @SerialName("stamp_history_public") val stampHistoryPublic: Boolean? = false,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class ProfileSocialsRpcDto(
    val instagram: String? = null,
    val linkedin: String? = null,
    val spotify: String? = null,
    val whatsapp: String? = null,
    val line: String? = null,
    @SerialName("social_visibility") val socialVisibility: Map<String, String>? = null
)

@Serializable
data class ProfileUpsertDto(
    val id: String,
    val username: String,
    @SerialName("full_name") val fullName: String,
    @SerialName("avatar_url") val avatarUrl: String,
    val faculty: String,
    val major: String,
    val bio: String,
    @SerialName("color_code") val colorCode: String
)

@Serializable
data class NfcTokenRpcDto(
    val status: String = "",
    @SerialName("owner_id") val ownerId: String? = null
)

fun ProfileRowDto.toDomain(socials: ProfileSocialsRpcDto? = null): UserProfile {
    val visibilityMap = SocialNetwork.defaultVisibilityMap().toMutableMap()
    socials?.socialVisibility?.forEach { (key, value) ->
        visibilityMap[key] = SocialVisibility.fromKey(value)
    }

    return UserProfile(
        id = id,
        username = username,
        fullName = fullName.ifBlank { username },
        avatarUrl = avatarUrl.orEmpty(),
        faculty = faculty.orEmpty(),
        major = major.orEmpty(),
        batch = batch.orEmpty(),
        bio = bio.orEmpty(),
        colorCode = ColorCode.fromKey(colorCode),
        interests = interests.orEmpty(),
        isDiscoverable = isDiscoverable ?: true,
        stampHistoryPublic = stampHistoryPublic ?: false,
        instagram = socials?.instagram.orEmpty(),
        linkedin = socials?.linkedin.orEmpty(),
        spotify = socials?.spotify.orEmpty(),
        whatsapp = socials?.whatsapp.orEmpty(),
        line = socials?.line.orEmpty(),
        socialVisibility = visibilityMap,
        createdAt = createdAt.orEmpty()
    )
}

fun NfcTokenRpcDto.toDomain(rawToken: String): NfcTokenInfo {
    val parsedStatus = if (status.equals("claimed", ignoreCase = true)) {
        NfcTokenStatus.CLAIMED
    } else {
        NfcTokenStatus.UNCLAIMED
    }
    return NfcTokenInfo(
        token = rawToken.trim().uppercase(),
        status = parsedStatus,
        ownerId = ownerId
    )
}

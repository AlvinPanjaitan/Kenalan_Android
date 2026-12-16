package com.kenalan.app.domain.model

enum class PingStatus(val key: String) {
    PENDING("pending"),
    ACCEPTED("accepted"),
    DECLINED("declined");

    companion object {
        fun fromKey(key: String?): PingStatus {
            return entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: PENDING
        }
    }
}

data class PingItem(
    val id: String,
    val senderId: String,
    val receiverId: String,
    val message: String,
    val status: PingStatus = PingStatus.PENDING,
    val createdAt: String = "",
    val respondedAt: String? = null,
    val sender: UserProfile? = null,
    val receiver: UserProfile? = null
)

data class MutualProfile(
    val profile: UserProfile,
    val mutualSince: String = ""
)

data class BlockedUser(
    val profile: UserProfile,
    val blockedAt: String = ""
)

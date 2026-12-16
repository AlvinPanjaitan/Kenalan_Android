package com.kenalan.app.domain.model

data class StampReply(
    val id: String,
    val stampId: String,
    val userId: String,
    val message: String,
    val createdAt: String,
    val author: UserProfile? = null
)

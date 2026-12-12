package com.kenalan.app.domain.model

enum class NfcTokenStatus {
    UNCLAIMED,
    CLAIMED
}

data class NfcTokenInfo(
    val token: String,
    val status: NfcTokenStatus,
    val ownerId: String? = null
)

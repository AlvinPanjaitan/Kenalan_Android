package com.kenalan.app.data.repository

import com.kenalan.app.data.remote.supabase.ProfileRowDto
import com.kenalan.app.data.remote.supabase.SupabaseClientProvider
import com.kenalan.app.data.remote.supabase.toDomain
import com.kenalan.app.domain.model.BlockedUser
import com.kenalan.app.domain.model.MutualProfile
import com.kenalan.app.domain.model.PingItem
import com.kenalan.app.domain.model.PingStatus
import com.kenalan.app.domain.model.UserProfile
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
private data class PingRowDto(
    val id: String,
    @SerialName("sender_id") val senderId: String,
    @SerialName("receiver_id") val receiverId: String,
    val message: String = "",
    val status: String = "pending",
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("responded_at") val respondedAt: String? = null,
    val sender: ProfileRowDto? = null,
    val receiver: ProfileRowDto? = null
)

@Serializable
private data class MutualRowDto(
    @SerialName("created_at") val createdAt: String = "",
    @SerialName("user_a_id") val userAId: String,
    @SerialName("user_b_id") val userBId: String,
    val a: ProfileRowDto? = null,
    val b: ProfileRowDto? = null
)

@Serializable
private data class IdOnlyRow(val id: String)

@Serializable
private data class BlockParticipantRow(
    @SerialName("blocker_id") val blockerId: String,
    @SerialName("blocked_id") val blockedId: String
)

@Serializable
private data class BlockedUserRowDto(
    @SerialName("created_at") val createdAt: String = "",
    val blocked: ProfileRowDto? = null
)

@Serializable
private data class CreateReportPayloadDto(
    @SerialName("reporter_id") val reporterId: String,
    @SerialName("reported_id") val reportedId: String,
    val reason: String
)

class SocialRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client }
) {
    private val client: SupabaseClient
        get() = clientProvider()

    suspend fun fetchRecommendedProfiles(userId: String, limit: Int = 24): List<UserProfile> {
        if (userId.isBlank()) return emptyList()

        val mutuals = fetchMutuals(userId)
        val blockedIds = fetchAllBlockedPeerIds(userId)
        val excluded = buildSet {
            add(userId)
            mutuals.forEach { add(it.profile.id) }
            addAll(blockedIds)
        }

        val rows = try {
            client.postgrest.from("profiles")
                .select(columns = Columns.raw(AuthRepository.PROFILE_COLUMNS)) {
                    filter { eq("is_discoverable", true) }
                    limit((limit + excluded.size).toLong())
                }
                .decodeList<ProfileRowDto>()
        } catch (e: Exception) {
            throw IllegalStateException("Gagal memuat rekomendasi: ${e.message}")
        }

        return rows
            .filter { it.id !in excluded }
            .take(limit)
            .map { it.toDomain() }
    }

    suspend fun fetchIncomingPings(userId: String): List<PingItem> {
        if (userId.isBlank()) return emptyList()

        val rows = try {
            client.postgrest.from("pings")
                .select(
                    columns = Columns.raw(
                        "$PING_COLUMNS, sender:profiles!pings_sender_id_fkey(${StampRepository.PROFILE_EMBED})"
                    )
                ) {
                    filter { eq("receiver_id", userId) }
                    order(column = "created_at", order = Order.DESCENDING)
                }
                .decodeList<PingRowDto>()
        } catch (e: Exception) {
            throw IllegalStateException("Gagal memuat PING masuk: ${e.message}")
        }

        val blockedIds = fetchAllBlockedPeerIds(userId)
        return rows
            .filter { it.senderId !in blockedIds }
            .map { it.toDomain() }
    }

    suspend fun fetchSentPings(userId: String): List<PingItem> {
        if (userId.isBlank()) return emptyList()

        val rows = try {
            client.postgrest.from("pings")
                .select(
                    columns = Columns.raw(
                        "$PING_COLUMNS, receiver:profiles!pings_receiver_id_fkey(${StampRepository.PROFILE_EMBED})"
                    )
                ) {
                    filter { eq("sender_id", userId) }
                    order(column = "created_at", order = Order.DESCENDING)
                }
                .decodeList<PingRowDto>()
        } catch (e: Exception) {
            throw IllegalStateException("Gagal memuat PING terkirim: ${e.message}")
        }

        return rows.map { it.toDomain() }
    }

    suspend fun hasPendingPing(senderId: String, receiverId: String): Boolean {
        if (senderId.isBlank() || receiverId.isBlank()) return false
        val row = try {
            client.postgrest.from("pings")
                .select(columns = Columns.raw("id")) {
                    filter {
                        eq("sender_id", senderId)
                        eq("receiver_id", receiverId)
                        eq("status", "pending")
                    }
                }
                .decodeSingleOrNull<IdOnlyRow>()
        } catch (e: Exception) {
            throw IllegalStateException("Gagal memeriksa PING: ${e.message}")
        }
        return row != null
    }

    suspend fun respondToPing(pingId: String, status: PingStatus) {
        if (status != PingStatus.ACCEPTED && status != PingStatus.DECLINED) {
            throw IllegalArgumentException("Status PING tidak valid.")
        }
        try {
            client.postgrest.rpc(
                function = "respond_to_ping",
                parameters = buildJsonObject {
                    put("p_ping_id", pingId)
                    put("p_status", status.key)
                }
            )
        } catch (e: Exception) {
            throw IllegalStateException(
                AuthRepository.stripRpcCode(e.message, "Gagal memperbarui PING.")
            )
        }
    }

    suspend fun fetchMutuals(userId: String): List<MutualProfile> {
        if (userId.isBlank()) return emptyList()

        val rows = try {
            client.postgrest.from("mutuals")
                .select(
                    columns = Columns.raw(
                        "created_at,user_a_id,user_b_id," +
                            "a:profiles!mutuals_user_a_id_fkey(${StampRepository.PROFILE_EMBED})," +
                            "b:profiles!mutuals_user_b_id_fkey(${StampRepository.PROFILE_EMBED})"
                    )
                ) {
                    filter {
                        or {
                            eq("user_a_id", userId)
                            eq("user_b_id", userId)
                        }
                    }
                    order(column = "created_at", order = Order.DESCENDING)
                }
                .decodeList<MutualRowDto>()
        } catch (e: Exception) {
            throw IllegalStateException("Gagal memuat mutualan: ${e.message}")
        }

        return rows.mapNotNull { row ->
            val peer = if (row.userAId == userId) row.b else row.a
            peer?.let { MutualProfile(profile = it.toDomain(), mutualSince = row.createdAt) }
        }
    }

    suspend fun isMutualWith(userId: String, otherId: String): Boolean {
        if (userId.isBlank() || otherId.isBlank()) return false
        val (a, b) = orderedPair(userId, otherId)
        val row = try {
            client.postgrest.from("mutuals")
                .select(columns = Columns.raw("id")) {
                    filter {
                        eq("user_a_id", a)
                        eq("user_b_id", b)
                    }
                }
                .decodeSingleOrNull<IdOnlyRow>()
        } catch (e: Exception) {
            throw IllegalStateException("Gagal memeriksa status mutual: ${e.message}")
        }
        return row != null
    }

    suspend fun removeMutual(userId: String, otherId: String) {
        val (a, b) = orderedPair(userId, otherId)
        try {
            client.postgrest.from("mutuals").delete {
                filter {
                    eq("user_a_id", a)
                    eq("user_b_id", b)
                }
            }
        } catch (e: Exception) {
            throw IllegalStateException("Gagal memutuskan mutual: ${e.message}")
        }
    }

    suspend fun blockUser(blockedId: String) {
        try {
            client.postgrest.rpc(
                function = "block_user",
                parameters = buildJsonObject { put("p_blocked_id", blockedId) }
            )
        } catch (e: Exception) {
            throw IllegalStateException(
                AuthRepository.stripRpcCode(e.message, "Gagal memblokir pengguna.")
            )
        }
    }

    suspend fun unblockUser(blockerId: String, blockedId: String) {
        try {
            client.postgrest.from("blocks").delete {
                filter {
                    eq("blocker_id", blockerId)
                    eq("blocked_id", blockedId)
                }
            }
        } catch (e: Exception) {
            throw IllegalStateException("Gagal membuka blokir: ${e.message}")
        }
    }

    suspend fun fetchBlockedUsers(blockerId: String): List<BlockedUser> {
        if (blockerId.isBlank()) return emptyList()
        val rows = try {
            client.postgrest.from("blocks")
                .select(
                    columns = Columns.raw(
                        "created_at,blocked:profiles!blocks_blocked_id_fkey(${StampRepository.PROFILE_EMBED})"
                    )
                ) {
                    filter { eq("blocker_id", blockerId) }
                    order(column = "created_at", order = Order.DESCENDING)
                }
                .decodeList<BlockedUserRowDto>()
        } catch (e: Exception) {
            throw IllegalStateException("Gagal memuat daftar blokir: ${e.message}")
        }

        return rows.mapNotNull { row ->
            row.blocked?.let { BlockedUser(profile = it.toDomain(), blockedAt = row.createdAt) }
        }
    }

    suspend fun reportUser(reporterId: String, reportedId: String, reason: String) {
        val trimmed = reason.trim()
        if (trimmed.length !in 1..1000) {
            throw IllegalArgumentException("Alasan laporan harus berisi 1 sampai 1000 karakter.")
        }
        try {
            client.postgrest.from("reports").insert(
                CreateReportPayloadDto(
                    reporterId = reporterId,
                    reportedId = reportedId,
                    reason = trimmed
                )
            )
        } catch (e: Exception) {
            throw IllegalStateException("Gagal mengirim laporan: ${e.message}")
        }
    }

    private suspend fun fetchAllBlockedPeerIds(userId: String): Set<String> {
        val rows = runCatching {
            client.postgrest.from("blocks")
                .select(columns = Columns.raw("blocker_id,blocked_id")) {
                    filter {
                        or {
                            eq("blocker_id", userId)
                            eq("blocked_id", userId)
                        }
                    }
                }
                .decodeList<BlockParticipantRow>()
        }.getOrDefault(emptyList())

        return rows.mapTo(HashSet()) { row ->
            if (row.blockerId == userId) row.blockedId else row.blockerId
        }
    }

    private fun PingRowDto.toDomain(): PingItem = PingItem(
        id = id,
        senderId = senderId,
        receiverId = receiverId,
        message = message,
        status = PingStatus.fromKey(status),
        createdAt = createdAt,
        respondedAt = respondedAt,
        sender = sender?.toDomain(),
        receiver = receiver?.toDomain()
    )

    private fun orderedPair(u1: String, u2: String): Pair<String, String> {
        return if (u1 < u2) u1 to u2 else u2 to u1
    }

    companion object {
        private const val PING_COLUMNS =
            "id,sender_id,receiver_id,message,status,created_at,responded_at"
    }
}

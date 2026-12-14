package com.kenalan.app.data.repository

import com.kenalan.app.data.remote.supabase.ProfileRowDto
import com.kenalan.app.data.remote.supabase.ProfileSocialsRpcDto
import com.kenalan.app.data.remote.supabase.SupabaseClientProvider
import com.kenalan.app.data.remote.supabase.toDomain
import com.kenalan.app.domain.model.ColorCode
import com.kenalan.app.domain.model.UserProfile
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

@Serializable
private data class PingIdRow(
    val id: String,
    @SerialName("sender_id") val senderId: String
)

@Serializable
private data class BlockPairRow(
    @SerialName("blocker_id") val blockerId: String,
    @SerialName("blocked_id") val blockedId: String
)

class ProfileRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client }
) {
    private val client: SupabaseClient
        get() = clientProvider()

    suspend fun fetchProfile(userId: String): UserProfile? {
        if (userId.isBlank()) return null

        val row = try {
            client.postgrest.from("profiles")
                .select(columns = Columns.raw(AuthRepository.PROFILE_COLUMNS)) {
                    filter { eq("id", userId) }
                }
                .decodeSingleOrNull<ProfileRowDto>()
        } catch (e: Exception) {
            throw IllegalStateException("Gagal memuat profil: ${e.message}")
        } ?: return null

        val socials = runCatching {
            client.postgrest.rpc(
                function = "get_profile_socials",
                parameters = buildJsonObject { put("p_profile_id", userId) }
            ).decodeAsOrNull<ProfileSocialsRpcDto>()
        }.getOrNull()

        return row.toDomain(socials)
    }

    suspend fun fetchMutualCount(userId: String): Int {
        if (userId.isBlank()) return 0
        return try {
            client.postgrest.rpc(
                function = "count_mutuals",
                parameters = buildJsonObject { put("p_user_id", userId) }
            ).decodeAs<Int>()
        } catch (e: Exception) {
            throw IllegalStateException("Gagal menghitung mutual: ${e.message}")
        }
    }

    suspend fun fetchPendingIncomingPingCount(userId: String): Int {
        if (userId.isBlank()) return 0
        val pings = try {
            client.postgrest.from("pings")
                .select(columns = Columns.raw("id,sender_id")) {
                    filter {
                        eq("receiver_id", userId)
                        eq("status", "pending")
                    }
                }
                .decodeList<PingIdRow>()
        } catch (_: Exception) {
            return 0
        }

        if (pings.isEmpty()) return 0

        val blocks = runCatching {
            client.postgrest.from("blocks")
                .select(columns = Columns.raw("blocker_id,blocked_id")) {
                    filter {
                        or {
                            eq("blocker_id", userId)
                            eq("blocked_id", userId)
                        }
                    }
                }
                .decodeList<BlockPairRow>()
        }.getOrDefault(emptyList())

        val blockedIds = blocks.mapTo(HashSet()) { row ->
            if (row.blockerId == userId) row.blockedId else row.blockerId
        }

        return pings.count { it.senderId !in blockedIds }
    }

    suspend fun updateColorCode(userId: String, colorCode: ColorCode): UserProfile {
        val updatedRow = try {
            client.postgrest.from("profiles")
                .update(buildJsonObject { put("color_code", colorCode.key) }) {
                    filter { eq("id", userId) }
                    select(columns = Columns.raw(AuthRepository.PROFILE_COLUMNS))
                }
                .decodeSingleOrNull<ProfileRowDto>()
        } catch (e: Exception) {
            throw IllegalStateException("Gagal memperbarui status: ${e.message}")
        } ?: throw IllegalStateException("Profil tidak ditemukan.")

        val socials = runCatching {
            client.postgrest.rpc(
                function = "get_profile_socials",
                parameters = buildJsonObject { put("p_profile_id", userId) }
            ).decodeAsOrNull<ProfileSocialsRpcDto>()
        }.getOrNull()

        return updatedRow.toDomain(socials)
    }

    suspend fun setDiscoverable(userId: String, discoverable: Boolean): UserProfile {
        val updatedRow = try {
            client.postgrest.from("profiles")
                .update(buildJsonObject { put("is_discoverable", discoverable) }) {
                    filter { eq("id", userId) }
                    select(columns = Columns.raw(AuthRepository.PROFILE_COLUMNS))
                }
                .decodeSingleOrNull<ProfileRowDto>()
        } catch (e: Exception) {
            throw IllegalStateException("Gagal mengubah pengaturan rekomendasi: ${e.message}")
        } ?: throw IllegalStateException("Profil tidak ditemukan.")

        val socials = runCatching {
            client.postgrest.rpc(
                function = "get_profile_socials",
                parameters = buildJsonObject { put("p_profile_id", userId) }
            ).decodeAsOrNull<ProfileSocialsRpcDto>()
        }.getOrNull()

        return updatedRow.toDomain(socials)
    }

    suspend fun setStampHistoryPublic(userId: String, isPublic: Boolean): UserProfile {
        val updatedRow = try {
            client.postgrest.from("profiles")
                .update(buildJsonObject { put("stamp_history_public", isPublic) }) {
                    filter { eq("id", userId) }
                    select(columns = Columns.raw(AuthRepository.PROFILE_COLUMNS))
                }
                .decodeSingleOrNull<ProfileRowDto>()
        } catch (e: Exception) {
            throw IllegalStateException("Gagal mengubah privasi history stamp: ${e.message}")
        } ?: throw IllegalStateException("Profil tidak ditemukan.")

        val socials = runCatching {
            client.postgrest.rpc(
                function = "get_profile_socials",
                parameters = buildJsonObject { put("p_profile_id", userId) }
            ).decodeAsOrNull<ProfileSocialsRpcDto>()
        }.getOrNull()

        return updatedRow.toDomain(socials)
    }
}

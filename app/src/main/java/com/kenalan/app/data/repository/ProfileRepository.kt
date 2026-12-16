package com.kenalan.app.data.repository

import com.kenalan.app.data.remote.supabase.ProfileRowDto
import com.kenalan.app.data.remote.supabase.ProfileSocialsRpcDto
import com.kenalan.app.data.remote.supabase.SupabaseClientProvider
import com.kenalan.app.data.remote.supabase.toDomain
import com.kenalan.app.domain.model.ColorCode
import com.kenalan.app.domain.model.SocialNetwork
import com.kenalan.app.domain.model.SocialVisibility
import com.kenalan.app.domain.model.UserProfile
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class ProfileUpdateRequest(
    val fullName: String,
    val username: String,
    val faculty: String,
    val major: String,
    val batch: String,
    val bio: String,
    val avatarUrl: String,
    val colorCode: ColorCode,
    val interests: List<String>,
    val isDiscoverable: Boolean,
    val stampHistoryPublic: Boolean,
    val socials: Map<SocialNetwork, String>,
    val socialVisibility: Map<String, SocialVisibility>
)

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

        return attachSocials(updatedRow)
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

        return attachSocials(updatedRow)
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

        return attachSocials(updatedRow)
    }

    suspend fun updateFullProfile(userId: String, request: ProfileUpdateRequest): UserProfile {
        val trimmedName = request.fullName.trim()
        val trimmedUsername = request.username.trim().lowercase()
        if (trimmedName.length !in 3..80) {
            throw IllegalArgumentException("Nama lengkap harus berisi 3–80 karakter.")
        }
        if (!USERNAME_REGEX.matches(trimmedUsername)) {
            throw IllegalArgumentException(
                "Username hanya boleh huruf kecil, angka, titik, dan garis bawah (3–24 karakter)."
            )
        }

        SocialNetwork.entries.forEach { net ->
            val value = request.socials[net].orEmpty().trim()
            if (value.length > net.maxLength) {
                throw IllegalArgumentException("Kontak ${net.label} maksimal ${net.maxLength} karakter.")
            }
        }

        val profilePayload = buildJsonObject {
            put("full_name", trimmedName)
            put("username", trimmedUsername)
            put("faculty", request.faculty.trim())
            put("major", request.major.trim())
            put("batch", request.batch.trim())
            put("bio", request.bio.trim())
            put("avatar_url", request.avatarUrl.trim())
            put("color_code", request.colorCode.key)
            put("interests", JsonArray(request.interests.map { JsonPrimitive(it) }))
            put("is_discoverable", request.isDiscoverable)
            put("stamp_history_public", request.stampHistoryPublic)
        }

        val updatedRow = try {
            client.postgrest.from("profiles")
                .update(profilePayload) {
                    filter { eq("id", userId) }
                    select(columns = Columns.raw(AuthRepository.PROFILE_COLUMNS))
                }
                .decodeSingleOrNull<ProfileRowDto>()
        } catch (e: Exception) {
            val raw = e.message.orEmpty()
            val friendly = when {
                raw.contains("23505") -> "Username ini sudah dipakai."
                raw.contains("23514") -> "Username hanya boleh huruf, angka, titik, dan underscore (3–24 karakter)."
                else -> "Gagal menyimpan profil: $raw"
            }
            throw IllegalStateException(friendly)
        } ?: throw IllegalStateException("Profil tidak ditemukan.")

        val socialsJson = buildJsonObject {
            SocialNetwork.entries.forEach { net ->
                put(net.key, request.socials[net].orEmpty().trim())
            }
        }
        val visibilityJson = buildJsonObject {
            SocialNetwork.entries.forEach { net ->
                val vis = request.socialVisibility[net.key] ?: SocialVisibility.DEFAULT
                put(net.key, vis.key)
            }
        }

        val savedSocials = try {
            client.postgrest.rpc(
                function = "save_profile_socials",
                parameters = buildJsonObject {
                    put("p_socials", socialsJson)
                    put("p_visibility", visibilityJson)
                }
            ).decodeAsOrNull<ProfileSocialsRpcDto>()
        } catch (e: Exception) {
            throw IllegalStateException(
                "Gagal menyimpan kontak profil: ${AuthRepository.stripRpcCode(e.message, e.message.orEmpty())}"
            )
        }

        return updatedRow.toDomain(savedSocials)
    }

    private suspend fun attachSocials(row: ProfileRowDto): UserProfile {
        val socials = runCatching {
            client.postgrest.rpc(
                function = "get_profile_socials",
                parameters = buildJsonObject { put("p_profile_id", row.id) }
            ).decodeAsOrNull<ProfileSocialsRpcDto>()
        }.getOrNull()
        return row.toDomain(socials)
    }

    companion object {
        private val USERNAME_REGEX = Regex("^[a-z0-9_.]{3,24}$")
    }
}

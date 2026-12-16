package com.kenalan.app.data.repository

import android.content.Context
import android.net.Uri
import com.kenalan.app.data.remote.supabase.CreatePingPayloadDto
import com.kenalan.app.data.remote.supabase.CreateStampPayloadDto
import com.kenalan.app.data.remote.supabase.CreateStampReplyPayloadDto
import com.kenalan.app.data.remote.supabase.StampReplyRowDto
import com.kenalan.app.data.remote.supabase.StampRowDto
import com.kenalan.app.data.remote.supabase.SupabaseClientProvider
import com.kenalan.app.data.remote.supabase.toDomain
import com.kenalan.app.domain.model.LocationStamp
import com.kenalan.app.domain.model.StampAudience
import com.kenalan.app.domain.model.StampReply
import com.kenalan.app.util.GeoUtils
import com.kenalan.app.util.ImageCompressionHelper
import com.kenalan.app.util.TimeUtils
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import java.util.UUID
import kotlin.random.Random

class StampRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client }
) {
    private val client: SupabaseClient
        get() = clientProvider()

    suspend fun fetchRecentStamps(): List<LocationStamp> {
        val rows = try {
            client.postgrest.from("location_stamps")
                .select(
                    columns = Columns.raw(
                        "$STAMP_COLUMNS, profile:profiles($PROFILE_EMBED), reply_count:stamp_replies(count)"
                    )
                ) {
                    filter { gte("created_at", TimeUtils.isoSince()) }
                    order(column = "created_at", order = Order.DESCENDING)
                }
                .decodeList<StampRowDto>()
        } catch (e: Exception) {
            throw IllegalStateException("Gagal memuat stamp: ${e.message}")
        }
        return rows.map { it.toDomain() }
    }

    suspend fun fetchStamp(stampId: String): LocationStamp? {
        if (stampId.isBlank()) return null
        val row = try {
            client.postgrest.from("location_stamps")
                .select(
                    columns = Columns.raw(
                        "$STAMP_COLUMNS, profile:profiles($PROFILE_EMBED), reply_count:stamp_replies(count)"
                    )
                ) {
                    filter { eq("id", stampId) }
                }
                .decodeSingleOrNull<StampRowDto>()
        } catch (e: Exception) {
            throw IllegalStateException("Gagal memuat stamp: ${e.message}")
        }
        return row?.toDomain()
    }

    suspend fun fetchStampHistory(
        userId: String,
        windowMs: Long = TimeUtils.STAMP_HISTORY_MS
    ): List<LocationStamp> {
        if (userId.isBlank()) return emptyList()
        val rows = try {
            client.postgrest.from("location_stamps")
                .select(
                    columns = Columns.raw(
                        "$STAMP_COLUMNS, profile:profiles($PROFILE_EMBED), reply_count:stamp_replies(count)"
                    )
                ) {
                    filter {
                        eq("user_id", userId)
                        gte("created_at", TimeUtils.isoSince(windowMs))
                    }
                    order(column = "created_at", order = Order.DESCENDING)
                }
                .decodeList<StampRowDto>()
        } catch (e: Exception) {
            throw IllegalStateException("Gagal memuat history stamp: ${e.message}")
        }
        return rows.map { it.toDomain() }
    }

    suspend fun fetchStampReplies(stampId: String): List<StampReply> {
        if (stampId.isBlank()) return emptyList()
        val rows = try {
            client.postgrest.from("stamp_replies")
                .select(
                    columns = Columns.raw("id,stamp_id,user_id,message,created_at,profile:profiles($PROFILE_EMBED)")
                ) {
                    filter { eq("stamp_id", stampId) }
                    order(column = "created_at", order = Order.ASCENDING)
                }
                .decodeList<StampReplyRowDto>()
        } catch (e: Exception) {
            throw IllegalStateException("Gagal memuat balasan: ${e.message}")
        }
        return rows.map { it.toDomain() }
    }

    suspend fun createStampReply(
        stampId: String,
        userId: String,
        message: String
    ): StampReply {
        val trimmed = message.trim()
        if (trimmed.length !in 1..500) {
            throw IllegalArgumentException("Balasan harus berisi 1 sampai 500 karakter.")
        }

        val row = try {
            client.postgrest.from("stamp_replies")
                .insert(
                    CreateStampReplyPayloadDto(
                        stampId = stampId,
                        userId = userId,
                        message = trimmed
                    )
                ) {
                    select(
                        columns = Columns.raw(
                            "id,stamp_id,user_id,message,created_at,profile:profiles($PROFILE_EMBED)"
                        )
                    )
                }
                .decodeSingle<StampReplyRowDto>()
        } catch (e: Exception) {
            throw IllegalStateException("Gagal mengirim balasan: ${e.message}")
        }
        return row.toDomain()
    }

    suspend fun uploadImageToBucket(
        context: Context,
        bucket: String,
        imageUri: Uri,
        userId: String
    ): Pair<String, Int> {
        val maxDim = if (bucket == "profile") 800 else 1200
        val compressed = ImageCompressionHelper.compressUriToWebp(
            context = context,
            uri = imageUri,
            maxDimension = maxDim
        )
        val cleanUserId = userId.replace(Regex("[^a-zA-Z0-9_-]"), "").ifBlank { "user" }
        val suffix = UUID.randomUUID().toString().take(8)
        val filePath = "$cleanUserId/${System.currentTimeMillis()}-$suffix.webp"

        try {
            client.storage.from(bucket).upload(
                path = filePath,
                data = compressed.bytes
            ) {
                upsert = true
                contentType = ContentType("image", "webp")
            }
            val url = client.storage.from(bucket).publicUrl(filePath)
            return url to compressed.sizeKb
        } catch (e: Exception) {
            throw IllegalStateException("Gagal mengunggah foto ke storage: ${e.message}")
        }
    }

    suspend fun createStamp(
        userId: String,
        message: String,
        locationLabel: String,
        imageUrl: String?,
        audience: StampAudience,
        lat: Double?,
        lng: Double?
    ): LocationStamp {
        val trimmedMessage = message.trim()
        if (trimmedMessage.length !in 4..180) {
            throw IllegalArgumentException("Pesan stamp harus berisi 4 sampai 180 karakter.")
        }
        val trimmedLabel = locationLabel.trim()
        if (trimmedLabel.length > 120) {
            throw IllegalArgumentException("Keterangan lokasi maksimal 120 karakter.")
        }

        val resolvedLat = lat ?: (GeoUtils.CAMPUS_CENTER.lat + (Random.nextDouble() - 0.5) * 0.004)
        val resolvedLng = lng ?: (GeoUtils.CAMPUS_CENTER.lng + (Random.nextDouble() - 0.5) * 0.004)

        val row = try {
            client.postgrest.from("location_stamps")
                .insert(
                    CreateStampPayloadDto(
                        userId = userId,
                        message = trimmedMessage,
                        locationLabel = trimmedLabel,
                        imageUrl = imageUrl?.takeIf { it.isNotBlank() },
                        lat = resolvedLat,
                        lng = resolvedLng,
                        audience = audience.key
                    )
                ) {
                    select(columns = Columns.raw("$STAMP_COLUMNS, profile:profiles($PROFILE_EMBED)"))
                }
                .decodeSingle<StampRowDto>()
        } catch (e: Exception) {
            throw IllegalStateException("Gagal membuat stamp: ${e.message}")
        }

        return row.toDomain()
    }

    suspend fun deleteStamp(stampId: String, userId: String) {
        try {
            client.postgrest.from("location_stamps").delete {
                filter {
                    eq("id", stampId)
                    eq("user_id", userId)
                }
            }
        } catch (e: Exception) {
            throw IllegalStateException("Gagal menghapus stamp: ${e.message}")
        }
    }

    suspend fun sendPing(senderId: String, receiverId: String, message: String) {
        val trimmed = message.trim()
        if (senderId == receiverId) {
            throw IllegalArgumentException("Tidak bisa mengirim PING ke diri sendiri.")
        }
        if (trimmed.length !in 1..220) {
            throw IllegalArgumentException("Pesan PING harus berisi 1 sampai 220 karakter.")
        }

        try {
            client.postgrest.from("pings").insert(
                CreatePingPayloadDto(
                    senderId = senderId,
                    receiverId = receiverId,
                    message = trimmed
                )
            )
        } catch (e: Exception) {
            val raw = e.message.orEmpty()
            val friendly = when {
                raw.contains("23505") || raw.contains("duplicate", ignoreCase = true) ->
                    "Kamu sudah mengirim PING ke orang ini, tunggu balasannya ya."
                raw.contains("PING_QUOTA_REACHED") ->
                    "Batas PING tercapai (maks $MAX_PENDING_PINGS yang belum dibalas). Tunggu balasan dulu ya."
                raw.contains("USER_BLOCKED") ->
                    "Kamu tidak bisa mengirim PING ke pengguna ini."
                else -> AuthRepository.stripRpcCode(raw, "Gagal mengirim PING.")
            }
            throw IllegalStateException(friendly)
        }
    }

    companion object {
        const val MAX_PENDING_PINGS = 5
        const val STAMP_COLUMNS =
            "id,user_id,location_label,image_url,lat,lng,audience,message,created_at,expires_at"
        const val PROFILE_EMBED =
            "id,username,full_name,avatar_url,faculty,major,batch,bio,color_code,interests,created_at"
    }
}

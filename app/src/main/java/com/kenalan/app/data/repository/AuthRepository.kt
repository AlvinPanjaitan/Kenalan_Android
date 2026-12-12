package com.kenalan.app.data.repository

import com.kenalan.app.BuildConfig
import com.kenalan.app.data.remote.supabase.NfcTokenRpcDto
import com.kenalan.app.data.remote.supabase.ProfileRowDto
import com.kenalan.app.data.remote.supabase.ProfileSocialsRpcDto
import com.kenalan.app.data.remote.supabase.ProfileUpsertDto
import com.kenalan.app.data.remote.supabase.SupabaseClientProvider
import com.kenalan.app.data.remote.supabase.toDomain
import com.kenalan.app.domain.model.AvatarPresets
import com.kenalan.app.domain.model.ColorCode
import com.kenalan.app.domain.model.NfcTokenInfo
import com.kenalan.app.domain.model.NfcTokenStatus
import com.kenalan.app.domain.model.UserProfile
import io.github.jan.supabase.SupabaseClient
import io.github.jan.supabase.auth.OtpType
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Columns
import kotlinx.coroutines.flow.StateFlow
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

data class SignUpRequest(
    val token: String,
    val email: String,
    val password: String,
    val fullName: String,
    val username: String,
    val faculty: String = "",
    val major: String = "",
    val bio: String = ""
)

data class SignUpOutcome(
    val userId: String?,
    val needsEmailConfirmation: Boolean
)

class AuthRepository(
    private val clientProvider: () -> SupabaseClient = { SupabaseClientProvider.client }
) {
    private val client: SupabaseClient
        get() = clientProvider()

    val isConfigured: Boolean
        get() = SupabaseClientProvider.isConfigured

    val sessionStatus: StateFlow<SessionStatus>
        get() = client.auth.sessionStatus

    suspend fun awaitInitialization() {
        if (!isConfigured) return
        client.auth.awaitInitialization()
    }

    fun currentUserId(): String? {
        if (!isConfigured) return null
        return client.auth.currentUserOrNull()?.id
    }

    fun currentUserEmail(): String? {
        if (!isConfigured) return null
        return client.auth.currentUserOrNull()?.email
    }

    suspend fun signIn(email: String, password: String): UserProfile? {
        val normalizedEmail = email.trim()
        if (!EMAIL_REGEX.matches(normalizedEmail)) {
            throw IllegalArgumentException("Format email tidak valid.")
        }
        if (password.length < 6) {
            throw IllegalArgumentException("Password minimal 6 karakter.")
        }

        try {
            client.auth.signInWith(Email) {
                this.email = normalizedEmail
                this.password = password
            }
        } catch (e: Exception) {
            throw IllegalStateException(translateAuthError(e.message))
        }

        val uid = client.auth.currentUserOrNull()?.id
            ?: throw IllegalStateException("Sesi login tidak ditemukan.")
        return fetchProfile(uid)
    }

    suspend fun resolveNfcToken(rawToken: String): NfcTokenInfo? {
        val normalized = rawToken.trim().uppercase()
        if (normalized.isEmpty()) return null

        val rows = try {
            client.postgrest.rpc(
                function = "resolve_nfc_token",
                parameters = buildJsonObject { put("p_token", normalized) }
            ).decodeList<NfcTokenRpcDto>()
        } catch (e: Exception) {
            throw IllegalStateException(stripRpcCode(e.message, "Gagal memeriksa token NFC."))
        }

        return rows.firstOrNull()?.toDomain(normalized)
    }

    suspend fun signUpWithNfcToken(request: SignUpRequest): SignUpOutcome {
        val normalizedToken = request.token.trim().uppercase()
        val normalizedEmail = request.email.trim().lowercase()
        val normalizedUsername = request.username.trim().lowercase()
        val trimmedName = request.fullName.trim()

        if (normalizedToken.isEmpty()) {
            throw IllegalArgumentException("Aktivasi akun memerlukan token NFC yang valid.")
        }
        if (trimmedName.length !in 3..80) {
            throw IllegalArgumentException("Nama lengkap harus berisi 3–80 karakter.")
        }
        if (!USERNAME_REGEX.matches(normalizedUsername)) {
            throw IllegalArgumentException(
                "Username harus 3–24 karakter: huruf kecil, angka, titik, atau garis bawah."
            )
        }
        if (!EMAIL_REGEX.matches(normalizedEmail)) {
            throw IllegalArgumentException("Format email tidak valid.")
        }
        if (request.password.length < 6) {
            throw IllegalArgumentException("Password minimal 6 karakter.")
        }

        val tokenInfo = resolveNfcToken(normalizedToken)
        if (tokenInfo == null || tokenInfo.status != NfcTokenStatus.UNCLAIMED) {
            throw IllegalStateException("Token NFC tidak valid atau sudah diklaim.")
        }

        val redirectUrl = BuildConfig.APP_URL.trim().trimEnd('/').ifBlank { null }

        try {
            client.auth.signUpWith(Email, redirectUrl = redirectUrl) {
                email = normalizedEmail
                password = request.password
                data = buildJsonObject {
                    put("full_name", trimmedName)
                    put("username", normalizedUsername)
                    put("nfc_token", normalizedToken)
                    put("faculty", request.faculty.trim())
                    put("major", request.major.trim())
                    put("bio", request.bio.trim())
                }
            }
        } catch (e: Exception) {
            throw IllegalStateException(translateAuthError(e.message))
        }

        val session = client.auth.currentSessionOrNull()
        val uid = session?.user?.id ?: client.auth.currentUserOrNull()?.id

        if (session != null && uid != null) {
            runCatching {
                client.postgrest.from("profiles").upsert(
                    ProfileUpsertDto(
                        id = uid,
                        username = normalizedUsername,
                        fullName = trimmedName,
                        avatarUrl = AvatarPresets.defaultFor(normalizedUsername.ifBlank { trimmedName }),
                        faculty = request.faculty.trim(),
                        major = request.major.trim(),
                        bio = request.bio.trim(),
                        colorCode = ColorCode.DEFAULT.key
                    )
                )
            }
        }

        return SignUpOutcome(
            userId = uid,
            needsEmailConfirmation = session == null
        )
    }

    suspend fun resendConfirmationEmail(email: String) {
        val normalized = email.trim().lowercase()
        if (!EMAIL_REGEX.matches(normalized)) {
            throw IllegalArgumentException("Masukkan alamat email yang valid.")
        }
        try {
            client.auth.resendEmail(OtpType.Email.SIGNUP, email = normalized)
        } catch (e: Exception) {
            throw IllegalStateException(translateAuthError(e.message))
        }
    }

    suspend fun requestPasswordReset(email: String) {
        val normalized = email.trim().lowercase()
        if (!EMAIL_REGEX.matches(normalized)) {
            throw IllegalArgumentException("Masukkan alamat email yang valid.")
        }

        val base = BuildConfig.APP_URL.trim().trimEnd('/')
        val redirectUrl = if (base.isNotEmpty()) "$base/reset-password" else null

        try {
            client.auth.resetPasswordForEmail(email = normalized, redirectUrl = redirectUrl)
        } catch (e: Exception) {
            throw IllegalStateException(translateAuthError(e.message))
        }
    }

    suspend fun changePassword(currentPassword: String, newPassword: String) {
        if (newPassword.length < 8) {
            throw IllegalArgumentException("Password baru minimal 8 karakter.")
        }
        val email = currentUserEmail()
            ?: throw IllegalStateException("Email akun tidak tersedia untuk verifikasi password.")

        try {
            client.auth.signInWith(Email) {
                this.email = email
                this.password = currentPassword
            }
        } catch (_: Exception) {
            throw IllegalStateException("Password saat ini tidak cocok.")
        }

        try {
            client.auth.updateUser {
                password = newPassword
            }
        } catch (e: Exception) {
            throw IllegalStateException(translateAuthError(e.message))
        }
    }

    suspend fun fetchProfile(userId: String): UserProfile? {
        if (userId.isBlank()) return null

        val row = try {
            client.postgrest.from("profiles")
                .select(columns = Columns.raw(PROFILE_COLUMNS)) {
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

    suspend fun signOut() {
        try {
            client.auth.signOut()
        } catch (e: Exception) {
            throw IllegalStateException("Gagal keluar akun: ${e.message}")
        }
    }

    companion object {
        const val PROFILE_COLUMNS =
            "id,username,full_name,avatar_url,faculty,major,batch,bio,color_code,interests,is_discoverable,stamp_history_public,created_at"

        private val EMAIL_REGEX = Regex("^\\S+@\\S+\\.\\S+$")
        private val USERNAME_REGEX = Regex("^[a-z0-9_.]{3,24}$")
        private val RPC_CODE_PREFIX = Regex("^[A-Z][A-Z0-9_]+:\\s*")

        fun stripRpcCode(raw: String?, fallback: String): String {
            val cleaned = raw.orEmpty().replace(RPC_CODE_PREFIX, "").trim()
            return cleaned.ifBlank { fallback }
        }

        fun translateAuthError(message: String?): String {
            val raw = message.orEmpty()
            val m = raw.lowercase()
            return when {
                m.contains("nfc_token_required") -> "Pendaftaran harus dimulai dari token NFC yang valid."
                m.contains("nfc_token_invalid") -> "Token NFC sudah digunakan atau tidak valid."
                m.contains("username_taken") -> "Username ini sudah dipakai."
                m.contains("invalid login credentials") -> "Email atau password salah."
                m.contains("email not confirmed") -> "Email belum diverifikasi. Silakan cek inbox atau folder spam kamu."
                m.contains("already registered") -> "Email ini sudah terdaftar. Silakan langsung masuk."
                m.contains("password should be at least") -> "Password belum memenuhi panjang minimum."
                m.contains("email rate limit") || m.contains("rate limit") -> "Terlalu banyak percobaan. Tunggu sebentar ya."
                m.contains("unable to validate email") -> "Format email tidak valid."
                raw.isNotBlank() -> raw
                else -> "Terjadi kesalahan saat menghubungi server."
            }
        }
    }
}

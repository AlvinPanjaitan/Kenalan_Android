package com.kenalan.app.ui.screens.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kenalan.app.data.repository.AuthRepository
import com.kenalan.app.data.repository.SignUpRequest
import com.kenalan.app.domain.model.NfcTokenInfo
import com.kenalan.app.domain.model.NfcTokenStatus
import java.text.Normalizer
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ActivatePhase {
    NO_TOKEN,
    CHECKING,
    INVALID,
    CLAIMED,
    READY,
    DONE
}

data class ActivateNfcUiState(
    val phase: ActivatePhase = ActivatePhase.NO_TOKEN,
    val activeToken: String = "",
    val manualToken: String = "",
    val tokenRecord: NfcTokenInfo? = null,
    val lookupError: String? = null,
    val fullName: String = "",
    val username: String = "",
    val usernameTouched: Boolean = false,
    val email: String = "",
    val password: String = "",
    val passwordVisible: Boolean = false,
    val faculty: String = "",
    val major: String = "",
    val bio: String = "",
    val isSubmitting: Boolean = false,
    val formError: String? = null,
    val registeredEmail: String = "",
    val hasDirectSession: Boolean = false,
    val isResending: Boolean = false,
    val resendCountdown: Int = 0,
    val resendFeedback: String? = null
) {
    val canRegister: Boolean
        get() = fullName.trim().length >= 3 &&
            username.trim().length >= 3 &&
            EMAIL_PATTERN.matches(email.trim()) &&
            password.length >= 6 &&
            !isSubmitting

    companion object {
        private val EMAIL_PATTERN = Regex("^\\S+@\\S+\\.\\S+$")
    }
}

class ActivateNfcViewModel(
    private val authRepository: AuthRepository,
    initialToken: String? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(ActivateNfcUiState())
    val uiState: StateFlow<ActivateNfcUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null

    init {
        val cleaned = initialToken?.trim().orEmpty()
        if (cleaned.isNotEmpty()) {
            checkToken(cleaned)
        }
    }

    fun onManualTokenChange(value: String) {
        _uiState.update { it.copy(manualToken = value.uppercase(), lookupError = null) }
    }

    fun submitManualToken() {
        val cleaned = _uiState.value.manualToken.trim()
        if (cleaned.isEmpty()) return
        checkToken(cleaned)
    }

    fun resetToManualEntry() {
        _uiState.update {
            it.copy(
                phase = ActivatePhase.NO_TOKEN,
                activeToken = "",
                lookupError = null,
                tokenRecord = null
            )
        }
    }

    fun checkToken(rawToken: String = _uiState.value.activeToken) {
        val normalized = rawToken.trim().uppercase()
        if (normalized.isEmpty()) {
            _uiState.update { it.copy(phase = ActivatePhase.NO_TOKEN, activeToken = "") }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    phase = ActivatePhase.CHECKING,
                    activeToken = normalized,
                    lookupError = null
                )
            }
            try {
                val record = authRepository.resolveNfcToken(normalized)
                if (record == null) {
                    _uiState.update {
                        it.copy(
                            phase = ActivatePhase.INVALID,
                            tokenRecord = null,
                            lookupError = null
                        )
                    }
                    return@launch
                }

                if (record.status == NfcTokenStatus.CLAIMED) {
                    if (record.ownerId.isNullOrBlank()) {
                        _uiState.update {
                            it.copy(
                                phase = ActivatePhase.INVALID,
                                tokenRecord = record,
                                lookupError = "Token ini ditandai sudah diklaim tapi tidak punya pemilik."
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                phase = ActivatePhase.CLAIMED,
                                tokenRecord = record
                            )
                        }
                    }
                } else {
                    _uiState.update {
                        it.copy(
                            phase = ActivatePhase.READY,
                            tokenRecord = record
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        phase = ActivatePhase.INVALID,
                        lookupError = e.message ?: "Gagal memeriksa token NFC."
                    )
                }
            }
        }
    }

    fun onFullNameChange(value: String) {
        _uiState.update { state ->
            val suggested = if (state.usernameTouched) {
                state.username
            } else {
                suggestUsername(value)
            }
            state.copy(fullName = value, username = suggested, formError = null)
        }
    }

    fun onUsernameChange(value: String) {
        _uiState.update {
            it.copy(
                username = value.lowercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '.' },
                usernameTouched = true,
                formError = null
            )
        }
    }

    fun onEmailChange(value: String) {
        _uiState.update { it.copy(email = value, formError = null) }
    }

    fun onPasswordChange(value: String) {
        _uiState.update { it.copy(password = value, formError = null) }
    }

    fun togglePasswordVisibility() {
        _uiState.update { it.copy(passwordVisible = !it.passwordVisible) }
    }

    fun onFacultyChange(value: String) {
        _uiState.update { it.copy(faculty = value, formError = null) }
    }

    fun onMajorChange(value: String) {
        _uiState.update { it.copy(major = value, formError = null) }
    }

    fun onBioChange(value: String) {
        if (value.length <= 160) {
            _uiState.update { it.copy(bio = value, formError = null) }
        }
    }

    fun submitRegistration() {
        val state = _uiState.value
        if (!state.canRegister) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true, formError = null) }
            try {
                val outcome = authRepository.signUpWithNfcToken(
                    SignUpRequest(
                        token = state.activeToken,
                        email = state.email.trim(),
                        password = state.password,
                        fullName = state.fullName.trim(),
                        username = state.username.trim(),
                        faculty = state.faculty.trim(),
                        major = state.major.trim(),
                        bio = state.bio.trim()
                    )
                )
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        phase = ActivatePhase.DONE,
                        registeredEmail = state.email.trim(),
                        hasDirectSession = !outcome.needsEmailConfirmation
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSubmitting = false,
                        formError = e.message ?: "Pendaftaran gagal. Coba lagi."
                    )
                }
            }
        }
    }

    fun resendConfirmationEmail() {
        val state = _uiState.value
        if (state.isResending || state.resendCountdown > 0 || state.registeredEmail.isBlank()) return

        viewModelScope.launch {
            _uiState.update { it.copy(isResending = true, resendFeedback = null) }
            try {
                authRepository.resendConfirmationEmail(state.registeredEmail)
                _uiState.update {
                    it.copy(
                        isResending = false,
                        resendFeedback = "Email verifikasi baru sudah dikirim ke kotak masukmu."
                    )
                }
                startCountdown()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isResending = false,
                        resendFeedback = "Gagal mengirim ulang: ${e.message}"
                    )
                }
            }
        }
    }

    private fun startCountdown() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch {
            for (sec in 60 downTo 1) {
                _uiState.update { it.copy(resendCountdown = sec) }
                delay(1_000L)
            }
            _uiState.update { it.copy(resendCountdown = 0) }
        }
    }

    private fun suggestUsername(name: String): String {
        val normalized = Normalizer.normalize(name.lowercase(), Normalizer.Form.NFD)
        return normalized
            .replace(Regex("[\\u0300-\\u036f]"), "")
            .replace(Regex("[^a-z0-9]"), "")
            .take(18)
    }

    companion object {
        fun factory(
            authRepository: AuthRepository,
            initialToken: String? = null
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return ActivateNfcViewModel(authRepository, initialToken) as T
            }
        }
    }
}

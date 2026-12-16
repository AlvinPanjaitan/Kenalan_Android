package com.kenalan.app.ui.screens.profile

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kenalan.app.data.repository.ProfileRepository
import com.kenalan.app.data.repository.ProfileUpdateRequest
import com.kenalan.app.data.repository.StampRepository
import com.kenalan.app.domain.model.AvatarPresets
import com.kenalan.app.domain.model.ColorCode
import com.kenalan.app.domain.model.SocialNetwork
import com.kenalan.app.domain.model.SocialVisibility
import com.kenalan.app.domain.model.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class EditProfileUiState(
    val isLoading: Boolean = true,
    val loadError: String? = null,
    val fullName: String = "",
    val username: String = "",
    val faculty: String = "",
    val major: String = "",
    val batch: String = "",
    val bio: String = "",
    val avatarUrl: String = "",
    val colorCode: ColorCode = ColorCode.DEFAULT,
    val interestsText: String = "",
    val isDiscoverable: Boolean = true,
    val stampHistoryPublic: Boolean = false,
    val socials: Map<SocialNetwork, String> = SocialNetwork.entries.associateWith { "" },
    val socialVisibility: Map<String, SocialVisibility> = SocialNetwork.defaultVisibilityMap(),
    val isUploadingAvatar: Boolean = false,
    val isSaving: Boolean = false,
    val snackbarMessage: String? = null
) {
    val canSave: Boolean
        get() = fullName.trim().length >= 3 &&
            username.trim().length >= 3 &&
            !isSaving &&
            !isUploadingAvatar
}

class EditProfileViewModel(
    private val userId: String,
    private val profileRepository: ProfileRepository,
    private val stampRepository: StampRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(EditProfileUiState())
    val uiState: StateFlow<EditProfileUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, loadError = null) }
            try {
                val profile = profileRepository.fetchProfile(userId)
                if (profile == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            loadError = "Profil kamu belum terbentuk. Coba login ulang."
                        )
                    }
                    return@launch
                }
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        fullName = profile.fullName,
                        username = profile.username,
                        faculty = profile.faculty,
                        major = profile.major,
                        batch = profile.batch,
                        bio = profile.bio,
                        avatarUrl = profile.avatarUrl,
                        colorCode = profile.colorCode,
                        interestsText = profile.interests.joinToString(", "),
                        isDiscoverable = profile.isDiscoverable,
                        stampHistoryPublic = profile.stampHistoryPublic,
                        socials = SocialNetwork.entries.associateWith { net -> profile.socialHandle(net) },
                        socialVisibility = profile.socialVisibility
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        loadError = e.message ?: "Gagal memuat data profil."
                    )
                }
            }
        }
    }

    fun onFullNameChange(v: String) = _uiState.update { it.copy(fullName = v) }
    fun onUsernameChange(v: String) = _uiState.update {
        it.copy(username = v.lowercase().filter { ch -> ch.isLetterOrDigit() || ch == '_' || ch == '.' })
    }
    fun onFacultyChange(v: String) = _uiState.update { it.copy(faculty = v) }
    fun onMajorChange(v: String) = _uiState.update { it.copy(major = v) }
    fun onBatchChange(v: String) = _uiState.update { it.copy(batch = v.filter { ch -> ch.isDigit() }.take(4)) }
    fun onBioChange(v: String) {
        if (v.length <= 160) _uiState.update { it.copy(bio = v) }
    }
    fun onInterestsChange(v: String) = _uiState.update { it.copy(interestsText = v) }
    fun onColorCodeChange(code: ColorCode) = _uiState.update { it.copy(colorCode = code) }
    fun onDiscoverableChange(v: Boolean) = _uiState.update { it.copy(isDiscoverable = v) }
    fun onHistoryPublicChange(v: Boolean) = _uiState.update { it.copy(stampHistoryPublic = v) }
    fun onSelectPresetAvatar(url: String) = _uiState.update { it.copy(avatarUrl = url) }
    fun onShuffleAvatar() = _uiState.update { it.copy(avatarUrl = AvatarPresets.random()) }
    fun onClearAvatar() = _uiState.update { it.copy(avatarUrl = "") }

    fun onSocialHandleChange(network: SocialNetwork, value: String) {
        _uiState.update { state ->
            state.copy(socials = state.socials.toMutableMap().apply { put(network, value) })
        }
    }

    fun onSocialVisibilityChange(network: SocialNetwork, visibility: SocialVisibility) {
        _uiState.update { state ->
            state.copy(
                socialVisibility = state.socialVisibility.toMutableMap().apply {
                    put(network.key, visibility)
                }
            )
        }
    }

    fun uploadAvatar(context: Context, uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isUploadingAvatar = true) }
            try {
                val (url, sizeKb) = stampRepository.uploadImageToBucket(
                    context = context,
                    bucket = "profile",
                    imageUri = uri,
                    userId = userId
                )
                _uiState.update {
                    it.copy(
                        avatarUrl = url,
                        isUploadingAvatar = false,
                        snackbarMessage = "Foto profil siap ($sizeKb KB, WebP)"
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isUploadingAvatar = false,
                        snackbarMessage = e.message ?: "Gagal mengunggah foto profil."
                    )
                }
            }
        }
    }

    fun save(onSaved: (UserProfile) -> Unit) {
        val state = _uiState.value
        if (!state.canSave) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                val interests = state.interestsText
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
                    .distinct()

                val updated = profileRepository.updateFullProfile(
                    userId = userId,
                    request = ProfileUpdateRequest(
                        fullName = state.fullName,
                        username = state.username,
                        faculty = state.faculty,
                        major = state.major,
                        batch = state.batch,
                        bio = state.bio,
                        avatarUrl = state.avatarUrl,
                        colorCode = state.colorCode,
                        interests = interests,
                        isDiscoverable = state.isDiscoverable,
                        stampHistoryPublic = state.stampHistoryPublic,
                        socials = state.socials,
                        socialVisibility = state.socialVisibility
                    )
                )
                _uiState.update { it.copy(isSaving = false) }
                onSaved(updated)
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        snackbarMessage = e.message ?: "Gagal menyimpan profil."
                    )
                }
            }
        }
    }

    fun clearSnackbar() = _uiState.update { it.copy(snackbarMessage = null) }

    companion object {
        fun factory(
            userId: String,
            profileRepository: ProfileRepository,
            stampRepository: StampRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return EditProfileViewModel(userId, profileRepository, stampRepository) as T
            }
        }
    }
}

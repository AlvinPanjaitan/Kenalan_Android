package com.kenalan.app.ui.screens.thread

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kenalan.app.data.repository.StampRepository
import com.kenalan.app.domain.model.LocationStamp
import com.kenalan.app.domain.model.StampReply
import com.kenalan.app.util.DeviceLocationHelper
import com.kenalan.app.util.GeoPointData
import com.kenalan.app.util.TimeUtils
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class StampThreadUiState(
    val stamp: LocationStamp? = null,
    val replies: List<StampReply> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val draftReply: String = "",
    val isSendingReply: Boolean = false,
    val isDeleting: Boolean = false,
    val showDeleteDialog: Boolean = false,
    val showLocationSheet: Boolean = false,
    val userCoords: GeoPointData? = null,
    val isLocating: Boolean = false,
    val snackbarMessage: String? = null
) {
    val isExpired: Boolean
        get() = stamp != null && !TimeUtils.isFresh(stamp.createdAt)
}

class StampThreadViewModel(
    private val stampId: String,
    private val currentUserId: String,
    private val stampRepository: StampRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(StampThreadUiState())
    val uiState: StateFlow<StampThreadUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = it.stamp == null, errorMessage = null) }
            try {
                val stampDeferred = async { stampRepository.fetchStamp(stampId) }
                val repliesDeferred = async { stampRepository.fetchStampReplies(stampId) }
                val stamp = stampDeferred.await()
                if (stamp == null) {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = "Stamp ini sudah hangus, dihapus, atau hanya untuk mutual pembuatnya."
                        )
                    }
                    return@launch
                }
                val replies = repliesDeferred.await()
                _uiState.update {
                    it.copy(
                        stamp = stamp,
                        replies = replies,
                        isLoading = false,
                        errorMessage = null
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Gagal memuat thread."
                    )
                }
            }
        }
    }

    fun onDraftReplyChange(value: String) {
        if (value.length <= 500) {
            _uiState.update { it.copy(draftReply = value) }
        }
    }

    fun sendReply() {
        val state = _uiState.value
        val message = state.draftReply.trim()
        if (message.isEmpty() || state.isSendingReply || state.isExpired) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSendingReply = true) }
            try {
                val created = stampRepository.createStampReply(
                    stampId = stampId,
                    userId = currentUserId,
                    message = message
                )
                _uiState.update {
                    it.copy(
                        replies = it.replies + created,
                        draftReply = "",
                        isSendingReply = false
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isSendingReply = false,
                        snackbarMessage = e.message ?: "Gagal mengirim balasan."
                    )
                }
            }
        }
    }

    fun setDeleteDialogVisible(visible: Boolean) {
        _uiState.update { it.copy(showDeleteDialog = visible) }
    }

    fun confirmDelete(onDeleted: () -> Unit) {
        if (_uiState.value.isDeleting) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true, showDeleteDialog = false) }
            try {
                stampRepository.deleteStamp(stampId, currentUserId)
                onDeleted()
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isDeleting = false,
                        snackbarMessage = e.message ?: "Gagal menghapus stamp."
                    )
                }
            }
        }
    }

    fun setLocationSheetVisible(visible: Boolean) {
        _uiState.update { it.copy(showLocationSheet = visible) }
    }

    fun fetchLocation(context: Context) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLocating = true) }
            val coords = DeviceLocationHelper.getCurrentLocation(context)
            _uiState.update {
                it.copy(
                    userCoords = coords ?: it.userCoords,
                    isLocating = false,
                    snackbarMessage = if (coords == null) "Gagal mendapatkan lokasi GPS." else null
                )
            }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    companion object {
        fun factory(
            stampId: String,
            currentUserId: String,
            stampRepository: StampRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return StampThreadViewModel(stampId, currentUserId, stampRepository) as T
            }
        }
    }
}

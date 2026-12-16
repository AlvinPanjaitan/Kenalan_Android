package com.kenalan.app.ui.screens.mutualan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.kenalan.app.data.repository.SocialRepository
import com.kenalan.app.domain.model.MutualProfile
import com.kenalan.app.domain.model.PingItem
import com.kenalan.app.domain.model.PingStatus
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class MutualanSegment {
    PINGS,
    MUTUALS
}

data class MutualanUiState(
    val segment: MutualanSegment = MutualanSegment.PINGS,
    val incoming: List<PingItem> = emptyList(),
    val sent: List<PingItem> = emptyList(),
    val mutuals: List<MutualProfile> = emptyList(),
    val isLoading: Boolean = true,
    val errorMessage: String? = null,
    val respondingPingId: String? = null,
    val snackbarMessage: String? = null
) {
    val pendingIncoming: List<PingItem>
        get() = incoming.filter { it.status == PingStatus.PENDING }

    val pendingSent: List<PingItem>
        get() = sent.filter { it.status == PingStatus.PENDING }
}

class MutualanViewModel(
    private val currentUserId: String,
    private val socialRepository: SocialRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(MutualanUiState())
    val uiState: StateFlow<MutualanUiState> = _uiState.asStateFlow()

    init {
        load()
    }

    fun selectSegment(segment: MutualanSegment) {
        _uiState.update { it.copy(segment = segment) }
    }

    fun load(onPendingCountChanged: ((Int) -> Unit)? = null) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = it.incoming.isEmpty() && it.mutuals.isEmpty(),
                    errorMessage = null
                )
            }
            try {
                val incomingDef = async { socialRepository.fetchIncomingPings(currentUserId) }
                val sentDef = async { socialRepository.fetchSentPings(currentUserId) }
                val mutualsDef = async { socialRepository.fetchMutuals(currentUserId) }

                val incoming = incomingDef.await()
                val sent = sentDef.await()
                val mutuals = mutualsDef.await()

                _uiState.update {
                    it.copy(
                        incoming = incoming,
                        sent = sent,
                        mutuals = mutuals,
                        isLoading = false,
                        errorMessage = null
                    )
                }
                onPendingCountChanged?.invoke(incoming.count { it.status == PingStatus.PENDING })
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Gagal memuat koneksi."
                    )
                }
            }
        }
    }

    fun respond(
        ping: PingItem,
        status: PingStatus,
        onPendingCountChanged: (Int) -> Unit
    ) {
        if (_uiState.value.respondingPingId != null) return
        viewModelScope.launch {
            _uiState.update { it.copy(respondingPingId = ping.id) }
            try {
                socialRepository.respondToPing(ping.id, status)
                if (status == PingStatus.ACCEPTED) {
                    val senderName = ping.sender?.firstName ?: "dia"
                    _uiState.update {
                        it.copy(
                            respondingPingId = null,
                            segment = MutualanSegment.MUTUALS,
                            snackbarMessage = "Kamu dan $senderName sekarang mutualan!"
                        )
                    }
                    load(onPendingCountChanged)
                } else {
                    _uiState.update { state ->
                        val updatedIncoming = state.incoming.map {
                            if (it.id == ping.id) it.copy(status = PingStatus.DECLINED) else it
                        }
                        onPendingCountChanged(updatedIncoming.count { it.status == PingStatus.PENDING })
                        state.copy(
                            incoming = updatedIncoming,
                            respondingPingId = null,
                            snackbarMessage = "PING ditolak."
                        )
                    }
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        respondingPingId = null,
                        snackbarMessage = e.message ?: "Gagal memproses PING."
                    )
                }
            }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    companion object {
        fun factory(
            currentUserId: String,
            socialRepository: SocialRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return MutualanViewModel(currentUserId, socialRepository) as T
            }
        }
    }
}

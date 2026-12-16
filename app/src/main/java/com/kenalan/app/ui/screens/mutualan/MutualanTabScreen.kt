package com.kenalan.app.ui.screens.mutualan

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MarkEmailUnread
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kenalan.app.domain.model.ColorCode
import com.kenalan.app.domain.model.MutualProfile
import com.kenalan.app.domain.model.PingItem
import com.kenalan.app.domain.model.PingStatus
import com.kenalan.app.ui.components.ColorCodeBadge
import com.kenalan.app.ui.components.KenalanEmptyState
import com.kenalan.app.ui.components.KenalanErrorState
import com.kenalan.app.ui.components.KenalanLoadingState
import com.kenalan.app.ui.components.KenalanTopToastHost
import com.kenalan.app.ui.components.UserAvatar
import com.kenalan.app.ui.theme.KenalanThemeTokens
import com.kenalan.app.util.TimeUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MutualanTabScreen(
    viewModel: MutualanViewModel,
    onOpenUserProfile: (String) -> Unit,
    onOpenExploreTab: () -> Unit,
    onPendingCountChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    val pendingIncoming = uiState.pendingIncoming
    val pendingSent = uiState.pendingSent

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Mutualan",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            text = "${uiState.mutuals.size} koneksi · ${pendingIncoming.size} PING menunggu",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.load(onPendingCountChanged) }) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Muat ulang"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surface
            ) {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    SegmentedButton(
                        selected = uiState.segment == MutualanSegment.PINGS,
                        onClick = { viewModel.selectSegment(MutualanSegment.PINGS) },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        val label = if (pendingIncoming.isNotEmpty()) {
                            "PING masuk (${pendingIncoming.size})"
                        } else {
                            "PING masuk"
                        }
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    SegmentedButton(
                        selected = uiState.segment == MutualanSegment.MUTUALS,
                        onClick = { viewModel.selectSegment(MutualanSegment.MUTUALS) },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        val label = if (uiState.mutuals.isNotEmpty()) {
                            "Mutualan (${uiState.mutuals.size})"
                        } else {
                            "Mutualan"
                        }
                        Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            when {
                uiState.isLoading -> {
                    KenalanLoadingState(message = "Memuat koneksi…")
                }

                !uiState.errorMessage.isNullOrBlank() &&
                    uiState.incoming.isEmpty() &&
                    uiState.mutuals.isEmpty() -> {
                    KenalanErrorState(
                        message = uiState.errorMessage.orEmpty(),
                        onRetry = { viewModel.load(onPendingCountChanged) }
                    )
                }

                uiState.segment == MutualanSegment.PINGS -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (pendingIncoming.isEmpty()) {
                            item(key = "empty_incoming") {
                                KenalanEmptyState(
                                    icon = Icons.Rounded.MarkEmailUnread,
                                    title = "Belum ada PING masuk",
                                    subtitle = "Kalau ada yang scan keychain NFC kamu atau mengirim PING, permintaannya muncul di sini."
                                )
                            }
                        } else {
                            items(pendingIncoming, key = { it.id }) { ping ->
                                IncomingPingCard(
                                    ping = ping,
                                    isBusy = uiState.respondingPingId == ping.id,
                                    onOpenProfile = { onOpenUserProfile(ping.senderId) },
                                    onAccept = {
                                        viewModel.respond(ping, PingStatus.ACCEPTED, onPendingCountChanged)
                                    },
                                    onDecline = {
                                        viewModel.respond(ping, PingStatus.DECLINED, onPendingCountChanged)
                                    }
                                )
                            }
                        }

                        if (pendingSent.isNotEmpty()) {
                            item(key = "sent_header") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "PING kamu yang menunggu",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }

                            items(pendingSent, key = { "sent_${it.id}" }) { ping ->
                                SentPingRow(
                                    ping = ping,
                                    onOpenProfile = { onOpenUserProfile(ping.receiverId) }
                                )
                            }
                        }
                    }
                }

                else -> {
                    if (uiState.mutuals.isEmpty()) {
                        KenalanEmptyState(
                            icon = Icons.Rounded.People,
                            title = "Belum ada mutualan",
                            subtitle = "Terima PING atau kirim PING ke teman kampus buat mulai koneksi pertamamu.",
                            actionLabel = "Cari orang di Explore",
                            onAction = onOpenExploreTab
                        )
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(uiState.mutuals, key = { it.profile.id }) { item ->
                                MutualRowCard(
                                    mutual = item,
                                    onOpenProfile = { onOpenUserProfile(item.profile.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
        }

        KenalanTopToastHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun IncomingPingCard(
    ping: PingItem,
    isBusy: Boolean,
    onOpenProfile: () -> Unit,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    val senderName = ping.sender?.fullName?.ifBlank { "Anonim" } ?: "Anonim"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                UserAvatar(
                    avatarUrl = ping.sender?.avatarUrl,
                    displayName = senderName,
                    size = 44.dp,
                    colorCode = ping.sender?.colorCode ?: ColorCode.DEFAULT,
                    modifier = Modifier.clickable(onClick = onOpenProfile)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(onClick = onOpenProfile)
                ) {
                    Text(
                        text = senderName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${ping.sender?.major?.ifBlank { "Mahasiswa" } ?: "Mahasiswa"} · ${TimeUtils.timeAgo(ping.createdAt)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                ColorCodeBadge(
                    code = ping.sender?.colorCode ?: ColorCode.DEFAULT,
                    compact = true
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            ) {
                Text(
                    text = "“${ping.message}”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAccept,
                    enabled = !isBusy,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Terima")
                }

                OutlinedButton(
                    onClick = onDecline,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tolak")
                }
            }
        }
    }
}

@Composable
private fun SentPingRow(
    ping: PingItem,
    onOpenProfile: () -> Unit
) {
    val sunnyTokens = KenalanThemeTokens.statusColors.forCode(ColorCode.YELLOW)
    val receiverName = ping.receiver?.fullName?.ifBlank { "Anonim" } ?: "Anonim"

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenProfile),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatar(
                avatarUrl = ping.receiver?.avatarUrl,
                displayName = receiverName,
                size = 40.dp,
                colorCode = ping.receiver?.colorCode ?: ColorCode.DEFAULT
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = receiverName,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "“${ping.message}”",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = sunnyTokens.container
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = sunnyTokens.onContainer,
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "Menunggu",
                        style = MaterialTheme.typography.labelMedium,
                        color = sunnyTokens.onContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun MutualRowCard(
    mutual: MutualProfile,
    onOpenProfile: () -> Unit
) {
    val person = mutual.profile

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenProfile),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            UserAvatar(
                avatarUrl = person.avatarUrl,
                displayName = person.fullName,
                size = 46.dp,
                colorCode = person.colorCode
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = person.fullName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = person.major.ifBlank { "Mahasiswa" },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                ColorCodeBadge(code = person.colorCode, compact = true)
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = "Buka profil",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

package com.kenalan.app.ui.screens.explore

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kenalan.app.domain.model.ColorCode
import com.kenalan.app.domain.model.UserProfile
import com.kenalan.app.ui.components.ColorCodeBadge
import com.kenalan.app.ui.components.KenalanEmptyState
import com.kenalan.app.ui.components.KenalanErrorState
import com.kenalan.app.ui.components.KenalanLoadingState
import com.kenalan.app.ui.components.KenalanTopToastHost
import com.kenalan.app.ui.components.SendPingSheet
import com.kenalan.app.ui.components.UserAvatar
import com.kenalan.app.ui.theme.KenalanThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExploreTabScreen(
    currentProfile: UserProfile?,
    viewModel: ExploreViewModel,
    onOpenUserProfile: (String) -> Unit,
    onProfileUpdated: (UserProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val isHidden = currentProfile?.isDiscoverable == false

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Explore",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = "Rekomendasi buat mutualan",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        IconButton(onClick = viewModel::load) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Muat ulang",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                )
            }
        }
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                KenalanLoadingState(
                    message = "Mencari rekomendasi…",
                    modifier = Modifier.padding(innerPadding)
                )
            }

            !uiState.errorMessage.isNullOrBlank() && uiState.people.isEmpty() -> {
                KenalanErrorState(
                    message = uiState.errorMessage.orEmpty(),
                    onRetry = viewModel::load,
                    modifier = Modifier.padding(innerPadding)
                )
            }

            else -> {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isHidden) {
                        item(span = { GridItemSpan(2) }, key = "hidden_nudge") {
                            DiscoveryHiddenNudge(
                                isLoading = uiState.isEnablingDiscovery,
                                onEnable = { viewModel.enableDiscovery(onProfileUpdated) }
                            )
                        }
                    }

                    if (uiState.people.isEmpty()) {
                        item(span = { GridItemSpan(2) }, key = "empty_all") {
                            KenalanEmptyState(
                                icon = Icons.Rounded.Explore,
                                title = "Belum ada rekomendasi",
                                subtitle = "Kamu sudah kenalan dengan semua orang yang bisa ditampilkan saat ini."
                            )
                        }
                    } else {
                        item(span = { GridItemSpan(2) }, key = "filter_chips") {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    item {
                                        ExplorePillChip(
                                            label = "Semua",
                                            selected = uiState.filter == ExploreFilter.All,
                                            onClick = { viewModel.setFilter(ExploreFilter.All) }
                                        )
                                    }
                                    items(uiState.availableStatuses) { code ->
                                        val token = KenalanThemeTokens.statusColors.forCode(code)
                                        ExplorePillChip(
                                            label = code.title,
                                            selected = uiState.filter == ExploreFilter.ByStatus(code),
                                            dotColor = token.dot,
                                            onClick = { viewModel.setFilter(ExploreFilter.ByStatus(code)) }
                                        )
                                    }
                                }

                                if (uiState.availableFaculties.size > 1) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(uiState.availableFaculties) { faculty ->
                                            ExplorePillChip(
                                                label = faculty,
                                                selected = uiState.filter == ExploreFilter.ByFaculty(faculty),
                                                softSelectedStyle = true,
                                                onClick = { viewModel.setFilter(ExploreFilter.ByFaculty(faculty)) }
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        val filtered = uiState.filteredPeople
                        if (filtered.isEmpty()) {
                            item(span = { GridItemSpan(2) }, key = "empty_filter") {
                                KenalanEmptyState(
                                    icon = Icons.Rounded.Explore,
                                    title = "Tidak ada yang cocok",
                                    subtitle = "Coba ubah atau reset filter kategorinya.",
                                    actionLabel = "Reset filter",
                                    onAction = { viewModel.setFilter(ExploreFilter.All) }
                                )
                            }
                        } else {
                            items(filtered, key = { it.id }) { person ->
                                ExploreProfileCard(
                                    person = person,
                                    onOpenProfile = { onOpenUserProfile(person.id) },
                                    onPing = { viewModel.openPingDialog(person) }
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

    val pingTarget = uiState.pingTarget
    if (pingTarget != null) {
        SendPingSheet(
            target = pingTarget,
            message = uiState.pingMessage,
            isSending = uiState.isSendingPing,
            onMessageChange = viewModel::onPingMessageChange,
            onSubmit = viewModel::submitPing,
            onDismiss = viewModel::dismissPingDialog
        )
    }
}

@Composable
private fun ExplorePillChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    dotColor: Color? = null,
    softSelectedStyle: Boolean = false
) {
    val bgColor = when {
        selected && softSelectedStyle -> MaterialTheme.colorScheme.primaryContainer
        selected -> MaterialTheme.colorScheme.primary
        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f)
    }
    val textColor = when {
        selected && softSelectedStyle -> MaterialTheme.colorScheme.primary
        selected -> MaterialTheme.colorScheme.onPrimary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(999.dp),
        color = bgColor
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (dotColor != null) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(dotColor)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = textColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun DiscoveryHiddenNudge(
    isLoading: Boolean,
    onEnable: () -> Unit
) {
    val sunnyTokens = KenalanThemeTokens.statusColors.forCode(ColorCode.YELLOW)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = sunnyTokens.container
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.VisibilityOff,
                contentDescription = null,
                tint = sunnyTokens.onContainer,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Kamu sedang disembunyikan",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = sunnyTokens.onContainer
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Profilmu tidak muncul di rekomendasi orang lain. Aktifkan biar lebih gampang ditemukan.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = sunnyTokens.onContainer.copy(alpha = 0.85f)
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onEnable,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                    Text("Munculkan aku di rekomendasi")
                }
            }
        }
    }
}

@Composable
private fun ExploreProfileCard(
    person: UserProfile,
    onOpenProfile: () -> Unit,
    onPing: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenProfile),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val statusToken = KenalanThemeTokens.statusColors.forCode(person.colorCode)
                UserAvatar(
                    avatarUrl = person.avatarUrl,
                    displayName = person.fullName,
                    size = 76.dp,
                    ringColor = MaterialTheme.colorScheme.surface,
                    statusRingColor = statusToken.dot,
                    colorCode = person.colorCode
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = person.fullName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = person.major.ifBlank { "Mahasiswa" },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                ColorCodeBadge(code = person.colorCode, compact = true)
            }

            if (person.bio.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = person.bio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Button(
                onClick = onPing,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(999.dp),
                contentPadding = PaddingValues(vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Send,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("PING", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

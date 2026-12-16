package com.kenalan.app.ui.screens.profile

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Domain
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HeartBroken
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kenalan.app.BuildConfig
import com.kenalan.app.domain.model.ColorCode
import com.kenalan.app.ui.components.ColorCodeBadge
import com.kenalan.app.ui.components.KenalanErrorState
import com.kenalan.app.ui.components.KenalanLoadingState
import com.kenalan.app.ui.components.SendPingSheet
import com.kenalan.app.ui.components.SocialLinksSection
import com.kenalan.app.ui.components.UserAvatar
import com.kenalan.app.ui.theme.KenalanThemeTokens

private val REPORT_REASONS = listOf(
    "Spam atau promosi",
    "Konten tidak pantas",
    "Akun palsu / peniruan",
    "Perilaku mengganggu"
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun UserProfileScreen(
    viewModel: UserProfileViewModel,
    onBack: () -> Unit,
    onOpenStampHistory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    val profile = uiState.profile

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = profile?.fullName ?: "Profil",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            if (profile != null && profile.username.isNotBlank()) {
                                Text(
                                    text = "@${profile.username}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(
                                imageVector = Icons.Rounded.ChevronLeft,
                                contentDescription = "Kembali",
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    },
                    actions = {
                        if (profile != null) {
                            IconButton(
                                onClick = {
                                    val base = BuildConfig.APP_URL.trim().trimEnd('/')
                                    val shareUrl = if (base.isNotEmpty()) {
                                        "$base/user/${profile.id}"
                                    } else {
                                        "@${profile.username}"
                                    }
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "Kenalan sama ${profile.fullName} di Kenalan: $shareUrl"
                                        )
                                    }
                                    runCatching {
                                        context.startActivity(
                                            Intent.createChooser(sendIntent, "Bagikan profil")
                                        )
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = "Bagikan profil",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Box {
                                IconButton(onClick = { menuExpanded = true }) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "Opsi lainnya",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                DropdownMenu(
                                    expanded = menuExpanded,
                                    onDismissRequest = { menuExpanded = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Laporkan") },
                                        leadingIcon = {
                                            Icon(imageVector = Icons.Rounded.Flag, contentDescription = null)
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            viewModel.setReportDialogVisible(true)
                                        }
                                    )
                                    if (uiState.isMutual) {
                                        DropdownMenuItem(
                                            text = { Text("Putuskan mutual") },
                                            leadingIcon = {
                                                Icon(imageVector = Icons.Rounded.HeartBroken, contentDescription = null)
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                viewModel.setRemoveMutualDialogVisible(true)
                                            }
                                        )
                                    }
                                    DropdownMenuItem(
                                        text = { Text("Blokir", color = MaterialTheme.colorScheme.error) },
                                        leadingIcon = {
                                            Icon(
                                                imageVector = Icons.Rounded.Block,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        },
                                        onClick = {
                                            menuExpanded = false
                                            viewModel.setBlockDialogVisible(true)
                                        }
                                    )
                                }
                            }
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
                    message = "Memuat profil…",
                    modifier = Modifier.padding(innerPadding)
                )
            }

            !uiState.errorMessage.isNullOrBlank() || profile == null -> {
                KenalanErrorState(
                    message = uiState.errorMessage ?: "Profil tidak ditemukan.",
                    onRetry = viewModel::load,
                    modifier = Modifier.padding(innerPadding)
                )
            }

            else -> {
                val mintTokens = KenalanThemeTokens.statusColors.forCode(ColorCode.MINT)
                val statusToken = KenalanThemeTokens.statusColors.forCode(profile.colorCode)
                val isLightSurface = MaterialTheme.colorScheme.surface.luminance() > 0.5f

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(bottom = 28.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.surface
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(102.dp)
                                    .background(visitorBannerGradient(profile.colorCode))
                            )

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 20.dp, end = 20.dp, top = 56.dp, bottom = 22.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    UserAvatar(
                                        avatarUrl = profile.avatarUrl,
                                        displayName = profile.fullName,
                                        size = 112.dp,
                                        ringColor = MaterialTheme.colorScheme.surface,
                                        statusRingColor = statusToken.dot,
                                        colorCode = profile.colorCode
                                    )

                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isLightSurface) Color(0xFFF8FAFC) else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text(
                                                text = uiState.mutualCount.toString(),
                                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                                            )
                                            Text(
                                                text = "MUTUALAN",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Text(
                                    text = profile.fullName,
                                    style = MaterialTheme.typography.headlineMedium
                                )
                                if (profile.username.isNotBlank()) {
                                    Text(
                                        text = "@${profile.username}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                if (profile.bio.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = profile.bio,
                                        style = MaterialTheme.typography.bodyLarge
                                    )
                                }

                                val academicItems = buildList {
                                    if (profile.major.isNotBlank()) add(Icons.AutoMirrored.Outlined.MenuBook to profile.major)
                                    if (profile.faculty.isNotBlank()) add(Icons.Outlined.Domain to profile.faculty)
                                    if (profile.batch.isNotBlank()) add(Icons.Outlined.CalendarToday to "Angkatan ${profile.batch}")
                                }

                                if (academicItems.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(14.dp))
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(18.dp),
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
                                    ) {
                                        Column {
                                            academicItems.forEachIndexed { index, (icon, label) ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = icon,
                                                        contentDescription = null,
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Text(
                                                        text = label,
                                                        style = MaterialTheme.typography.bodyMedium.copy(
                                                            fontWeight = FontWeight.SemiBold
                                                        )
                                                    )
                                                }
                                                if (index < academicItems.lastIndex) {
                                                    HorizontalDivider(
                                                        color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                if (profile.interests.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AutoAwesome,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "MINAT",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        profile.interests.forEach { interest ->
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                            ) {
                                                Text(
                                                    text = interest,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "STATUS SEKARANG",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                ColorCodeBadge(code = profile.colorCode, showLabel = false)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = profile.colorCode.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (uiState.isMutual) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                color = mintTokens.container,
                                border = BorderStroke(1.dp, mintTokens.dot.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DoneAll,
                                        contentDescription = null,
                                        tint = mintTokens.onContainer,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "Kamu dan ${profile.firstName} udah mutualan",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = mintTokens.onContainer
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = viewModel::openPingDialog,
                            enabled = !uiState.hasPendingPing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = Color.White,
                                disabledContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                                disabledContentColor = Color.White
                            )
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.Send,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = when {
                                    uiState.hasPendingPing -> "PING sudah terkirim — tunggu balasan"
                                    uiState.isMutual -> "Kirim PING lagi"
                                    else -> "Mutualan / Send PING!"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                textAlign = TextAlign.Center
                            )
                        }

                        if (profile.stampHistoryPublic) {
                            OutlinedButton(
                                onClick = { onOpenStampHistory(profile.id) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.History,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Lihat history stamp ${profile.firstName}")
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "SOSIAL MEDIA",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            SocialLinksSection(
                                profile = profile,
                                isSelf = false,
                                isMutual = uiState.isMutual
                            )
                        }
                    }
                }
            }
        }
    }

    if (uiState.showPingDialog && profile != null) {
        SendPingSheet(
            target = profile,
            message = uiState.pingMessage,
            isSending = uiState.isSendingPing,
            onMessageChange = viewModel::onPingMessageChange,
            onSubmit = viewModel::submitPing,
            onDismiss = viewModel::dismissPingDialog
        )
    }

    if (uiState.showReportDialog) {
        AlertDialog(
            onDismissRequest = { if (!uiState.isReporting) viewModel.setReportDialogVisible(false) },
            title = { Text("Laporkan ${profile?.firstName ?: "pengguna"}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        REPORT_REASONS.forEach { reason ->
                            SuggestionChip(
                                onClick = { viewModel.onReportReasonChange(reason) },
                                label = { Text(reason, style = MaterialTheme.typography.labelMedium) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = uiState.reportReason,
                        onValueChange = viewModel::onReportReasonChange,
                        placeholder = { Text("Jelaskan alasan laporan…") },
                        minLines = 2,
                        maxLines = 4,
                        enabled = !uiState.isReporting,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = viewModel::submitReport,
                    enabled = uiState.reportReason.trim().isNotEmpty() && !uiState.isReporting
                ) {
                    Text(if (uiState.isReporting) "Mengirim…" else "Kirim Laporan")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { viewModel.setReportDialogVisible(false) },
                    enabled = !uiState.isReporting
                ) {
                    Text("Batal")
                }
            }
        )
    }

    if (uiState.showRemoveMutualDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.setRemoveMutualDialogVisible(false) },
            title = { Text("Putuskan mutual?") },
            text = { Text("Kontak khusus mutual tidak akan saling terlihat lagi sampai kalian mutualan ulang.") },
            confirmButton = {
                Button(
                    onClick = viewModel::confirmRemoveMutual,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Putuskan")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setRemoveMutualDialogVisible(false) }) {
                    Text("Batal")
                }
            }
        )
    }

    if (uiState.showBlockDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.setBlockDialogVisible(false) },
            title = { Text("Blokir ${profile?.firstName ?: "pengguna"}?") },
            text = { Text("Kalian tidak akan saling melihat di Explore dan semua PING pending akan dibatalkan.") },
            confirmButton = {
                Button(
                    onClick = { viewModel.confirmBlock(onBlocked = onBack) },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text("Blokir")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setBlockDialogVisible(false) }) {
                    Text("Batal")
                }
            }
        )
    }
}

private fun visitorBannerGradient(code: ColorCode): Brush = when (code) {
    ColorCode.MINT -> Brush.linearGradient(listOf(Color(0xFF6EE7B7), Color(0xFF2DD4BF)))
    ColorCode.YELLOW -> Brush.linearGradient(listOf(Color(0xFFFCD34D), Color(0xFFFB923C)))
    ColorCode.GREY -> Brush.linearGradient(listOf(Color(0xFFCBD5E1), Color(0xFF94A3B8)))
    ColorCode.RED -> Brush.linearGradient(listOf(Color(0xFFFDA4AF), Color(0xFFF472B6)))
}

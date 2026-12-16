package com.kenalan.app.ui.screens.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.kenalan.app.domain.model.AvatarPresets
import com.kenalan.app.domain.model.ColorCode
import com.kenalan.app.domain.model.SocialNetwork
import com.kenalan.app.domain.model.SocialVisibility
import com.kenalan.app.domain.model.UserProfile
import com.kenalan.app.ui.components.ColorCodePickerList
import com.kenalan.app.ui.components.KenalanErrorState
import com.kenalan.app.ui.components.KenalanLoadingState
import com.kenalan.app.ui.components.KenalanTopToastHost
import com.kenalan.app.ui.components.UserAvatar
import com.kenalan.app.ui.theme.KenalanThemeTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditProfileScreen(
    viewModel: EditProfileViewModel,
    onBack: () -> Unit,
    onSaved: (UserProfile) -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var galleryExpanded by rememberSaveable { mutableStateOf(false) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) viewModel.uploadAvatar(context, uri)
    }

    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage
        if (!message.isNullOrBlank()) {
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    val presetUrls = remember { AvatarPresets.presets.map { it.url }.toSet() }
    val hasCustomPhoto = uiState.avatarUrl.isNotBlank() && uiState.avatarUrl !in presetUrls

    Box(modifier = modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .imePadding(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
            Column {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Edit Profil",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = "Atur identitas & status warna",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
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
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
                HorizontalDivider(
                    thickness = 1.dp,
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                )
            }
        },
        bottomBar = {
            if (!uiState.isLoading && uiState.loadError == null) {
                Surface(
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
                        )
                        Button(
                            onClick = { viewModel.save(onSaved) },
                            enabled = uiState.canSave,
                            modifier = Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                                .height(52.dp),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            if (uiState.isSaving) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Menyimpan…", style = MaterialTheme.typography.titleMedium)
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.Save,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Simpan perubahan",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        when {
            uiState.isLoading -> {
                KenalanLoadingState(
                    message = "Memuat data profil…",
                    modifier = Modifier.padding(innerPadding)
                )
            }

            !uiState.loadError.isNullOrBlank() -> {
                KenalanErrorState(
                    message = uiState.loadError.orEmpty(),
                    onRetry = viewModel::load,
                    modifier = Modifier.padding(innerPadding)
                )
            }

            else -> {
                val statusToken = KenalanThemeTokens.statusColors.forCode(uiState.colorCode)
                val dangerToken = KenalanThemeTokens.statusColors.forCode(ColorCode.RED)
                val isLight = MaterialTheme.colorScheme.surface.luminance() > 0.5f

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = statusToken.container,
                        border = BorderStroke(1.dp, statusToken.dot.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            UserAvatar(
                                avatarUrl = uiState.avatarUrl,
                                displayName = uiState.fullName.ifBlank { "K" },
                                size = 80.dp,
                                ringColor = MaterialTheme.colorScheme.surface,
                                statusRingColor = statusToken.dot
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = uiState.fullName.ifBlank { "Nama kamu" },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = if (isLight) MaterialTheme.colorScheme.onSurface else statusToken.onContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "@${uiState.username.ifBlank { "username" }}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isLight) MaterialTheme.colorScheme.onSurfaceVariant else statusToken.onContainer.copy(alpha = 0.8f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(statusToken.dot)
                                    )
                                    Text(
                                        text = uiState.colorCode.title,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = statusToken.onContainer
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        SectionHeading("IDENTITAS")

                        LabeledField(
                            label = "NAMA LENGKAP",
                            value = uiState.fullName,
                            onValueChange = viewModel::onFullNameChange,
                            placeholder = "Nama lengkap kamu"
                        )

                        LabeledField(
                            label = "USERNAME",
                            value = uiState.username,
                            onValueChange = viewModel::onUsernameChange,
                            placeholder = "username",
                            prefix = "@"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            LabeledField(
                                label = "FAKULTAS",
                                value = uiState.faculty,
                                onValueChange = viewModel::onFacultyChange,
                                placeholder = "Fakultas",
                                modifier = Modifier.weight(1f)
                            )
                            LabeledField(
                                label = "JURUSAN",
                                value = uiState.major,
                                onValueChange = viewModel::onMajorChange,
                                placeholder = "Jurusan",
                                modifier = Modifier.weight(1f)
                            )
                        }

                        LabeledField(
                            label = "ANGKATAN",
                            value = uiState.batch,
                            onValueChange = viewModel::onBatchChange,
                            placeholder = "2024"
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            FieldLabel("FOTO PROFIL")

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                UserAvatar(
                                    avatarUrl = uiState.avatarUrl,
                                    displayName = uiState.fullName.ifBlank { "K" },
                                    size = 80.dp,
                                    ringColor = MaterialTheme.colorScheme.surface,
                                    statusRingColor = statusToken.dot
                                )

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            photoPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        enabled = !uiState.isUploadingAvatar && !uiState.isSaving,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(44.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                                            contentColor = MaterialTheme.colorScheme.primary
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp)
                                    ) {
                                        if (uiState.isUploadingAvatar) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Mengunggah…", style = MaterialTheme.typography.labelLarge)
                                        } else {
                                            Icon(
                                                imageVector = Icons.Outlined.Upload,
                                                contentDescription = null,
                                                modifier = Modifier.size(17.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = if (hasCustomPhoto) "Ganti foto" else "Upload foto sendiri",
                                                style = MaterialTheme.typography.labelLarge
                                            )
                                        }
                                    }

                                    if (uiState.avatarUrl.isNotBlank() && !uiState.isUploadingAvatar) {
                                        OutlinedButton(
                                            onClick = viewModel::onClearAvatar,
                                            enabled = !uiState.isSaving,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(42.dp),
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                MaterialTheme.colorScheme.outline.copy(alpha = 0.65f)
                                            ),
                                            colors = ButtonDefaults.outlinedButtonColors(
                                                containerColor = MaterialTheme.colorScheme.surface,
                                                contentColor = dangerToken.onContainer
                                            ),
                                            contentPadding = PaddingValues(horizontal = 12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Close,
                                                contentDescription = null,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Hapus foto", style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                }
                            }

                            Text(
                                text = "Foto dikompres otomatis ke WebP (< 200KB) dan diunggah ke bucket storage profile.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
                        ) {
                            Column {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { galleryExpanded = !galleryExpanded }
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Atau pilih avatar",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Icon(
                                        imageVector = if (galleryExpanded) {
                                            Icons.Rounded.KeyboardArrowUp
                                        } else {
                                            Icons.Rounded.KeyboardArrowDown
                                        },
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                AnimatedVisibility(visible = galleryExpanded) {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            TextButton(
                                                onClick = viewModel::onShuffleAvatar,
                                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Shuffle,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Acak", style = MaterialTheme.typography.labelLarge)
                                            }
                                        }

                                        AvatarPresets.presets.chunked(4).forEach { rowPresets ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                rowPresets.forEach { preset ->
                                                    val selected = uiState.avatarUrl == preset.url
                                                    Box(
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .aspectRatio(1f)
                                                            .clip(RoundedCornerShape(16.dp))
                                                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                                            .border(
                                                                width = if (selected) 2.dp else 1.dp,
                                                                color = if (selected) {
                                                                    MaterialTheme.colorScheme.primary
                                                                } else {
                                                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                                                },
                                                                shape = RoundedCornerShape(16.dp)
                                                            )
                                                            .clickable {
                                                                viewModel.onSelectPresetAvatar(preset.url)
                                                            }
                                                    ) {
                                                        AsyncImage(
                                                            model = preset.url,
                                                            contentDescription = preset.id,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                        if (selected) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .align(Alignment.BottomEnd)
                                                                    .padding(4.dp)
                                                                    .size(18.dp)
                                                                    .clip(CircleShape)
                                                                    .background(MaterialTheme.colorScheme.primary),
                                                                contentAlignment = Alignment.Center
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Rounded.Check,
                                                                    contentDescription = null,
                                                                    tint = Color.White,
                                                                    modifier = Modifier.size(12.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            FieldLabel("BIO")
                            OutlinedTextField(
                                value = uiState.bio,
                                onValueChange = viewModel::onBioChange,
                                placeholder = { Text("Tulis bio singkat tentang kamu…") },
                                minLines = 3,
                                maxLines = 4,
                                shape = RoundedCornerShape(16.dp),
                                colors = cleanFieldColors(),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "${uiState.bio.length}/160",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        LabeledField(
                            label = "MINAT (PISAHKAN DENGAN KOMA)",
                            value = uiState.interestsText,
                            onValueChange = viewModel::onInterestsChange,
                            placeholder = "UI design, kopi, basket"
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeading("STATUS WARNA")
                        ColorCodePickerList(
                            selected = uiState.colorCode,
                            onSelect = viewModel::onColorCodeChange,
                            enabled = !uiState.isSaving
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeading("PRIVASI")
                        EditToggleRow(
                            title = "Muncul di rekomendasi Explore",
                            subtitle = "Kalau dimatikan, profilmu nggak ditampilkan di tab Explore orang lain. Orang tetap bisa buka profilmu lewat scan keychain.",
                            checked = uiState.isDiscoverable,
                            onCheckedChange = viewModel::onDiscoverableChange
                        )
                        EditToggleRow(
                            title = "Munculkan history untuk publik",
                            subtitle = "Kalau aktif, orang lain bisa lihat history stamp 30 harimu dari profilmu.",
                            checked = uiState.stampHistoryPublic,
                            onCheckedChange = viewModel::onHistoryPublicChange
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            SectionHeading("SOSIAL MEDIA & KONTAK")
                            Text(
                                text = "Atur siapa yang boleh lihat tiap kontak: publik, hanya yang sudah mutualan, atau sembunyikan.",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        SocialNetwork.entries.forEach { network ->
                            val value = uiState.socials[network].orEmpty()
                            val visibility = uiState.socialVisibility[network.key] ?: SocialVisibility.DEFAULT

                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    LabeledField(
                                        label = network.label.uppercase(),
                                        value = value,
                                        onValueChange = { viewModel.onSocialHandleChange(network, it) },
                                        placeholder = network.placeholder
                                    )

                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(4.dp),
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            SocialVisibility.entries.forEach { opt ->
                                                val active = visibility == opt
                                                Surface(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .clip(RoundedCornerShape(9.dp))
                                                        .clickable {
                                                            viewModel.onSocialVisibilityChange(network, opt)
                                                        },
                                                    shape = RoundedCornerShape(9.dp),
                                                    color = if (active) {
                                                        MaterialTheme.colorScheme.surface
                                                    } else {
                                                        Color.Transparent
                                                    },
                                                    shadowElevation = if (active) 1.dp else 0.dp
                                                ) {
                                                    Text(
                                                        text = opt.label,
                                                        style = MaterialTheme.typography.labelMedium.copy(
                                                            fontWeight = FontWeight.Bold
                                                        ),
                                                        color = if (active) {
                                                            MaterialTheme.colorScheme.primary
                                                        } else {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        },
                                                        textAlign = TextAlign.Center,
                                                        modifier = Modifier.padding(vertical = 8.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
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
private fun SectionHeading(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun FieldLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun LabeledField(
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    prefix: String? = null
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        FieldLabel(label)
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder) },
            prefix = prefix?.let { { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) } },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = cleanFieldColors(),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun cleanFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
    focusedBorderColor = MaterialTheme.colorScheme.primary
)

@Composable
private fun EditToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(checked = checked, onCheckedChange = onCheckedChange)
        }
    }
}

package com.kenalan.app.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Nfc
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.kenalan.app.domain.model.ColorCode
import com.kenalan.app.ui.theme.Kenalan400
import com.kenalan.app.ui.theme.Kenalan500
import com.kenalan.app.ui.theme.KenalanThemeTokens

private val FuchsiaAccent = Color(0xFFE879F9)

@Composable
fun ActivateNfcScreen(
    viewModel: ActivateNfcViewModel,
    onBack: () -> Unit,
    onGoToLogin: () -> Unit,
    onDirectSessionReady: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ActivateHeader(
                phase = uiState.phase,
                token = uiState.activeToken,
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .navigationBarsPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp)
            ) {
                when (uiState.phase) {
                    ActivatePhase.CHECKING -> CheckingContent()

                    ActivatePhase.NO_TOKEN -> ManualTokenContent(
                        manualToken = uiState.manualToken,
                        onTokenChange = viewModel::onManualTokenChange,
                        onSubmit = viewModel::submitManualToken,
                        onGoToLogin = onGoToLogin
                    )

                    ActivatePhase.INVALID -> InvalidTokenContent(
                        token = uiState.activeToken,
                        errorMessage = uiState.lookupError,
                        onRetry = { viewModel.checkToken() },
                        onEnterManual = viewModel::resetToManualEntry
                    )

                    ActivatePhase.CLAIMED -> ClaimedTokenContent(
                        onGoToLogin = onGoToLogin,
                        onEnterAnother = viewModel::resetToManualEntry
                    )

                    ActivatePhase.READY -> RegistrationFormContent(
                        uiState = uiState,
                        viewModel = viewModel
                    )

                    ActivatePhase.DONE -> RegistrationDoneContent(
                        email = uiState.registeredEmail.ifBlank { uiState.email },
                        token = uiState.activeToken,
                        hasDirectSession = uiState.hasDirectSession,
                        isResending = uiState.isResending,
                        resendCountdown = uiState.resendCountdown,
                        resendFeedback = uiState.resendFeedback,
                        onDirectSessionReady = onDirectSessionReady,
                        onGoToLogin = onGoToLogin,
                        onResendEmail = viewModel::resendConfirmationEmail
                    )
                }
            }
        }
    }
}

@Composable
private fun ActivateHeader(
    phase: ActivatePhase,
    token: String,
    onBack: () -> Unit
) {
    val headline = when (phase) {
        ActivatePhase.READY -> "Aktifkan keychain kamu"
        ActivatePhase.CLAIMED -> "Keychain ini sudah punya pemilik"
        ActivatePhase.DONE -> "Verifikasi email kamu"
        else -> "Aktivasi NFC Keychain"
    }
    val subtitle = when (phase) {
        ActivatePhase.READY -> "Satu langkah lagi buat jadi bagian dari jaringan kampus."
        ActivatePhase.CLAIMED -> "Keychain ini sudah terdaftar ke akun pengguna lain."
        ActivatePhase.DONE -> "Tautan aktivasi telah dikirimkan ke kotak masuk emailmu."
        ActivatePhase.CHECKING -> "Kami sedang mencocokkan tag NFC dengan database."
        else -> "Masukkan kode yang tercetak pada keychain Kenalan kamu."
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(
                    colors = listOf(Kenalan500, Kenalan400, FuchsiaAccent)
                )
            )
            .statusBarsPadding()
            .padding(start = 12.dp, end = 24.dp, top = 8.dp, bottom = 24.dp)
    ) {
        IconButton(onClick = onBack) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Kembali",
                tint = Color.White
            )
        }

        Column(modifier = Modifier.padding(start = 12.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Nfc,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "KENALAN KEYCHAIN",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White.copy(alpha = 0.85f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = headline,
                style = MaterialTheme.typography.headlineMedium,
                color = Color.White
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f)
            )

            if (token.isNotBlank()) {
                Spacer(modifier = Modifier.height(14.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color.White.copy(alpha = 0.18f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.QrCodeScanner,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = token,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.White
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckingContent() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 56.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CircularProgressIndicator(modifier = Modifier.size(32.dp))
        Text(
            text = "Memeriksa token NFC…",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ManualTokenContent(
    manualToken: String,
    onTokenChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onGoToLogin: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = "Masukkan kode keychain",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Ketik kode unik yang tercetak di keychain Kenalan kamu untuk memulai pendaftaran.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )
            }
        }

        Column {
            Text(
                text = "Kode keychain",
                style = MaterialTheme.typography.labelLarge
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
                value = manualToken,
                onValueChange = onTokenChange,
                placeholder = { Text("KNL-XXXX-00") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.SemiBold
                ),
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { onSubmit() }),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Button(
            onClick = onSubmit,
            enabled = manualToken.trim().isNotEmpty(),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Cek token", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
        }

        TextButton(
            onClick = onGoToLogin,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Udah punya akun? Masuk di sini", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun InvalidTokenContent(
    token: String,
    errorMessage: String?,
    onRetry: () -> Unit,
    onEnterManual: () -> Unit
) {
    val errorTokens = KenalanThemeTokens.statusColors.forCode(ColorCode.RED)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = errorTokens.container
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = errorTokens.onContainer,
                    modifier = Modifier.size(30.dp)
                )
                Text(
                    text = "Token tidak dikenali",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = errorTokens.onContainer
                )
                Text(
                    text = errorMessage
                        ?: "Token \"$token\" tidak ditemukan di database Kenalan. Pastikan kamu memakai keychain resmi.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = errorTokens.onContainer.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center
                )
            }
        }

        Button(
            onClick = onEnterManual,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Masukkan kode lain", style = MaterialTheme.typography.titleMedium)
        }

        OutlinedButton(
            onClick = onRetry,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Coba periksa lagi", style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun ClaimedTokenContent(
    onGoToLogin: () -> Unit,
    onEnterAnother: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(text = "👋", style = MaterialTheme.typography.headlineLarge)
        Text(
            text = "Keychain ini sudah diaktifkan",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        Text(
            text = "Jika ini keychain milikmu, silakan masuk menggunakan email dan password akunmu.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(
            onClick = onGoToLogin,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Masuk ke Akun", style = MaterialTheme.typography.titleMedium)
        }
        TextButton(onClick = onEnterAnother) {
            Text("Cek kode keychain lain")
        }
    }
}

@Composable
private fun RegistrationFormContent(
    uiState: ActivateNfcUiState,
    viewModel: ActivateNfcViewModel
) {
    val mintTokens = KenalanThemeTokens.statusColors.forCode(ColorCode.MINT)
    val errorTokens = KenalanThemeTokens.statusColors.forCode(ColorCode.RED)

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = mintTokens.container
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = mintTokens.onContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Token valid dan belum diklaim. Isi data di bawah buat mengikat keychain ini ke akunmu.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = mintTokens.onContainer
                )
            }
        }

        OutlinedTextField(
            value = uiState.activeToken,
            onValueChange = {},
            label = { Text("Token NFC (terkunci)") },
            readOnly = true,
            enabled = false,
            trailingIcon = {
                Icon(imageVector = Icons.Rounded.Lock, contentDescription = null)
            },
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))

        OutlinedTextField(
            value = uiState.fullName,
            onValueChange = viewModel::onFullNameChange,
            label = { Text("Nama lengkap") },
            placeholder = { Text("Raka Pratama") },
            leadingIcon = { Icon(imageVector = Icons.Rounded.Person, contentDescription = null) },
            singleLine = true,
            enabled = !uiState.isSubmitting,
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.Words,
                imeAction = ImeAction.Next
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = uiState.username,
            onValueChange = viewModel::onUsernameChange,
            label = { Text("Username") },
            placeholder = { Text("rakaprtm") },
            prefix = { Text("@") },
            singleLine = true,
            enabled = !uiState.isSubmitting,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = uiState.email,
            onValueChange = viewModel::onEmailChange,
            label = { Text("Email kampus") },
            placeholder = { Text("raka@kampus.ac.id") },
            leadingIcon = { Icon(imageVector = Icons.Rounded.Email, contentDescription = null) },
            singleLine = true,
            enabled = !uiState.isSubmitting,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = uiState.password,
            onValueChange = viewModel::onPasswordChange,
            label = { Text("Password") },
            placeholder = { Text("Minimal 6 karakter") },
            leadingIcon = { Icon(imageVector = Icons.Rounded.Lock, contentDescription = null) },
            trailingIcon = {
                IconButton(onClick = viewModel::togglePasswordVisibility) {
                    Icon(
                        imageVector = if (uiState.passwordVisible) {
                            Icons.Rounded.VisibilityOff
                        } else {
                            Icons.Rounded.Visibility
                        },
                        contentDescription = null
                    )
                }
            },
            visualTransformation = if (uiState.passwordVisible) {
                VisualTransformation.None
            } else {
                PasswordVisualTransformation()
            },
            singleLine = true,
            enabled = !uiState.isSubmitting,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = uiState.faculty,
                onValueChange = viewModel::onFacultyChange,
                label = { Text("Fakultas") },
                placeholder = { Text("SOCS") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.School,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                singleLine = true,
                enabled = !uiState.isSubmitting,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = uiState.major,
                onValueChange = viewModel::onMajorChange,
                label = { Text("Jurusan") },
                placeholder = { Text("Computer Science") },
                singleLine = true,
                enabled = !uiState.isSubmitting,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f)
            )
        }

        OutlinedTextField(
            value = uiState.bio,
            onValueChange = viewModel::onBioChange,
            label = { Text("Bio singkat") },
            placeholder = { Text("Satu kalimat yang bikin orang pengen nyapa kamu.") },
            supportingText = {
                Text(
                    text = "${uiState.bio.length}/160",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.End
                )
            },
            minLines = 2,
            maxLines = 4,
            enabled = !uiState.isSubmitting,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (!uiState.formError.isNullOrBlank()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = errorTokens.container
            ) {
                Text(
                    text = uiState.formError.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = errorTokens.onContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }
        }

        Button(
            onClick = viewModel::submitRegistration,
            enabled = uiState.canRegister,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            if (uiState.isSubmitting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text("Mengaktifkan…", style = MaterialTheme.typography.titleMedium)
            } else {
                Icon(
                    imageVector = Icons.Rounded.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Aktifkan & Buat Akun",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        Text(
            text = "Dengan lanjut, keychain ${uiState.activeToken} akan terikat permanen ke akun ini.",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun RegistrationDoneContent(
    email: String,
    token: String,
    hasDirectSession: Boolean,
    isResending: Boolean,
    resendCountdown: Int,
    resendFeedback: String?,
    onDirectSessionReady: () -> Unit,
    onGoToLogin: () -> Unit,
    onResendEmail: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Email,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(34.dp)
            )
        }

        Text(
            text = "Cek Kotak Masuk Email Kamu",
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )

        Surface(
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Text(
                text = email,
                style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "LANGKAH SELANJUTNYA",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                StepRow(number = "1", text = "Buka aplikasi email kamu dan cari pesan verifikasi dari Kenalan.")
                StepRow(number = "2", text = "Klik tautan konfirmasi email di dalam pesan tersebut.")
                StepRow(number = "3", text = "Keychain $token akan aktif dan kamu bisa langsung masuk.")
            }
        }

        if (!resendFeedback.isNullOrBlank()) {
            Text(
                text = resendFeedback,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )
        }

        if (hasDirectSession) {
            Button(
                onClick = onDirectSessionReady,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Lanjut ke Aplikasi", style = MaterialTheme.typography.titleMedium)
            }
        }

        Button(
            onClick = onGoToLogin,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text("Ke Halaman Login", style = MaterialTheme.typography.titleMedium)
        }

        OutlinedButton(
            onClick = onResendEmail,
            enabled = !isResending && resendCountdown == 0,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            if (isResending) {
                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
            } else {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = if (resendCountdown > 0) {
                    "Kirim ulang dalam ${resendCountdown}d"
                } else {
                    "Kirim ulang email verifikasi"
                },
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
private fun StepRow(number: String, text: String) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onPrimary
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

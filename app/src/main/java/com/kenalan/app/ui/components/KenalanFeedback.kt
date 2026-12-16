package com.kenalan.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kenalan.app.domain.model.ColorCode
import com.kenalan.app.ui.theme.KenalanThemeTokens

private enum class KenalanToastTone { INFO, SUCCESS, ERROR }

private fun resolveToastTone(message: String): KenalanToastTone {
    val lower = message.lowercase()
    return when {
        listOf("gagal", "tidak bisa", "ditolak", "kesalahan", "error", "belum bisa").any { it in lower } -> {
            KenalanToastTone.ERROR
        }

        listOf("berhasil", "terkirim", "tersimpan", "tayang", "siap", "disalin", "terhubung", "aktif").any { it in lower } -> {
            KenalanToastTone.SUCCESS
        }

        else -> KenalanToastTone.INFO
    }
}

@Composable
fun KenalanTopToastHost(
    hostState: SnackbarHostState,
    modifier: Modifier = Modifier
) {
    val isLight = MaterialTheme.colorScheme.background.luminance() > 0.5f

    SnackbarHost(
        hostState = hostState,
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) { data ->
        val tone = resolveToastTone(data.visuals.message)
        val (container, border, content, icon) = when (tone) {
            KenalanToastTone.SUCCESS -> {
                val tokens = KenalanThemeTokens.statusColors.forCode(ColorCode.MINT)
                ToastStyle(
                    container = tokens.container,
                    border = tokens.dot.copy(alpha = 0.45f),
                    content = tokens.onContainer,
                    icon = Icons.Outlined.CheckCircle
                )
            }

            KenalanToastTone.ERROR -> {
                val tokens = KenalanThemeTokens.statusColors.forCode(ColorCode.RED)
                ToastStyle(
                    container = tokens.container,
                    border = tokens.dot.copy(alpha = 0.45f),
                    content = tokens.onContainer,
                    icon = Icons.Outlined.ErrorOutline
                )
            }

            KenalanToastTone.INFO -> {
                ToastStyle(
                    container = if (isLight) Color(0xFFF5F3FF) else MaterialTheme.colorScheme.primaryContainer,
                    border = if (isLight) Color(0xFFDDD6FE) else MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                    content = if (isLight) Color(0xFF5B21B6) else MaterialTheme.colorScheme.onPrimaryContainer,
                    icon = Icons.Outlined.Info
                )
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable { data.dismiss() },
            shape = RoundedCornerShape(18.dp),
            color = container,
            border = BorderStroke(1.dp, border),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = content,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = data.visuals.message,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = content,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private data class ToastStyle(
    val container: Color,
    val border: Color,
    val content: Color,
    val icon: ImageVector
)

@Composable
fun KenalanConfirmDialog(
    title: String,
    message: String,
    confirmLabel: String,
    dismissLabel: String = "Batal",
    isDestructive: Boolean = true,
    icon: ImageVector = Icons.Outlined.DeleteOutline,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val redTokens = KenalanThemeTokens.statusColors.forCode(ColorCode.RED)
    val badgeBg = if (isDestructive) redTokens.container else MaterialTheme.colorScheme.primaryContainer
    val badgeTint = if (isDestructive) redTokens.onContainer else MaterialTheme.colorScheme.primary
    val confirmBg = if (isDestructive) Color(0xFFE11D48) else MaterialTheme.colorScheme.primary

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp),
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
            shadowElevation = 10.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = badgeTint,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = dismissLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    Button(
                        onClick = onConfirm,
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = confirmBg,
                            contentColor = Color.White
                        ),
                        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = confirmLabel,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

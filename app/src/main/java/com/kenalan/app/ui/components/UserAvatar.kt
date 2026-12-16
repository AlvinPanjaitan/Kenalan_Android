package com.kenalan.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.kenalan.app.domain.model.ColorCode

@Composable
fun UserAvatar(
    avatarUrl: String?,
    displayName: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    ringColor: Color? = null,
    ringWidth: Dp = 3.dp,
    statusRingColor: Color? = null,
    colorCode: ColorCode = ColorCode.DEFAULT
) {
    val initials = displayName.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
        .ifBlank { "?" }
    val fontSize = (size.value * (if (initials.length > 1) 0.28f else 0.36f)).sp
    val surfaceGapColor = ringColor ?: MaterialTheme.colorScheme.surface
    val fallbackBrush = avatarStatusGradient(colorCode)

    val outerModifier = when {
        statusRingColor != null -> {
            modifier
                .size(size)
                .clip(CircleShape)
                .border(3.5.dp, statusRingColor.copy(alpha = 0.45f), CircleShape)
                .padding(3.5.dp)
                .clip(CircleShape)
                .background(surfaceGapColor)
                .padding(2.5.dp)
                .clip(CircleShape)
        }

        ringColor != null -> {
            modifier
                .size(size)
                .clip(CircleShape)
                .border(ringWidth, ringColor, CircleShape)
                .padding(ringWidth)
                .clip(CircleShape)
        }

        else -> {
            modifier
                .size(size)
                .clip(CircleShape)
        }
    }

    Box(
        modifier = outerModifier.background(fallbackBrush),
        contentAlignment = Alignment.Center
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = avatarUrl,
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    AvatarFallbackText(initials = initials, fontSize = fontSize)
                },
                error = {
                    AvatarFallbackText(initials = initials, fontSize = fontSize)
                }
            )
        } else {
            AvatarFallbackText(initials = initials, fontSize = fontSize)
        }
    }
}

@Composable
private fun AvatarFallbackText(
    initials: String,
    fontSize: androidx.compose.ui.unit.TextUnit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

private fun avatarStatusGradient(code: ColorCode): Brush = when (code) {
    ColorCode.MINT -> Brush.linearGradient(listOf(Color(0xFF6EE7B7), Color(0xFF2DD4BF)))
    ColorCode.YELLOW -> Brush.linearGradient(listOf(Color(0xFFFCD34D), Color(0xFFFB923C)))
    ColorCode.GREY -> Brush.linearGradient(listOf(Color(0xFFCBD5E1), Color(0xFF94A3B8)))
    ColorCode.RED -> Brush.linearGradient(listOf(Color(0xFFFDA4AF), Color(0xFFF472B6)))
}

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage

@Composable
fun UserAvatar(
    avatarUrl: String?,
    displayName: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    ringColor: Color? = null,
    ringWidth: Dp = 3.dp
) {
    val initial = displayName.trim().firstOrNull()?.uppercase() ?: "K"
    val fontSize = (size.value * 0.38f).sp

    val containerModifier = if (ringColor != null) {
        modifier
            .size(size)
            .clip(CircleShape)
            .border(ringWidth, ringColor, CircleShape)
            .padding(ringWidth)
            .clip(CircleShape)
    } else {
        modifier
            .size(size)
            .clip(CircleShape)
    }

    Box(
        modifier = containerModifier.background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (!avatarUrl.isNullOrBlank()) {
            SubcomposeAsyncImage(
                model = avatarUrl,
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                loading = {
                    AvatarFallbackText(initial = initial, fontSize = fontSize)
                },
                error = {
                    AvatarFallbackText(initial = initial, fontSize = fontSize)
                }
            )
        } else {
            AvatarFallbackText(initial = initial, fontSize = fontSize)
        }
    }
}

@Composable
private fun AvatarFallbackText(
    initial: String,
    fontSize: androidx.compose.ui.unit.TextUnit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer
        )
    }
}

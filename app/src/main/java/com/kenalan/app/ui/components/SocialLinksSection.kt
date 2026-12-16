package com.kenalan.app.ui.components

import android.content.Intent
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.kenalan.app.R
import com.kenalan.app.domain.model.SocialNetwork
import com.kenalan.app.domain.model.SocialVisibility
import com.kenalan.app.domain.model.UserProfile

private data class VisibleSocialLink(
    val network: SocialNetwork,
    val handle: String,
    val url: String,
    val visibility: SocialVisibility
)

@Composable
fun SocialLinksSection(
    profile: UserProfile,
    isSelf: Boolean,
    isMutual: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val links = SocialNetwork.entries.mapNotNull { network ->
        val handle = profile.socialHandle(network).trim()
        val url = network.toExternalUrl(handle) ?: return@mapNotNull null
        val visibility = profile.socialVisibility[network.key] ?: SocialVisibility.DEFAULT
        val canView = when {
            isSelf -> true
            visibility == SocialVisibility.OFF -> false
            visibility == SocialVisibility.MUTUAL -> isMutual
            else -> true
        }
        if (!canView) return@mapNotNull null
        VisibleSocialLink(
            network = network,
            handle = handle,
            url = url,
            visibility = visibility
        )
    }

    if (links.isEmpty()) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        ) {
            Text(
                text = if (isSelf) {
                    "Belum ada link sosial media yang ditambahkan."
                } else {
                    "Belum ada kontak yang bisa ditampilkan."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(16.dp)
            )
        }
        return
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        links.forEach { link ->
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        runCatching {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(link.url))
                            context.startActivity(intent)
                        }
                    },
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(networkBrandBrush(link.network)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            painter = painterResource(id = networkIconRes(link.network)),
                            contentDescription = link.network.label,
                            tint = if (link.network == SocialNetwork.SPOTIFY) Color.Unspecified else Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = link.network.label,
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (isSelf && link.visibility != SocialVisibility.PUBLIC) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (link.visibility == SocialVisibility.MUTUAL) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    }
                                ) {
                                    Text(
                                        text = link.visibility.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (link.visibility == SocialVisibility.MUTUAL) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = link.handle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = "Buka tautan",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        if (!isSelf && isMutual) {
            Text(
                text = "Beberapa kontak hanya terlihat karena kalian sudah mutualan.",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

private fun networkBrandBrush(network: SocialNetwork): Brush = when (network) {
    SocialNetwork.INSTAGRAM -> Brush.linearGradient(
        listOf(Color(0xFFD946EF), Color(0xFFF43F5E), Color(0xFFFBBF24))
    )
    SocialNetwork.LINKEDIN -> Brush.linearGradient(listOf(Color(0xFF0A66C2), Color(0xFF0A66C2)))
    SocialNetwork.WHATSAPP -> Brush.linearGradient(listOf(Color(0xFF25D366), Color(0xFF25D366)))
    SocialNetwork.LINE -> Brush.linearGradient(listOf(Color(0xFF06C755), Color(0xFF06C755)))
    SocialNetwork.SPOTIFY -> Brush.linearGradient(listOf(Color(0xFF1DB954), Color(0xFF1DB954)))
}

@DrawableRes
private fun networkIconRes(network: SocialNetwork): Int = when (network) {
    SocialNetwork.INSTAGRAM -> R.drawable.ic_social_instagram
    SocialNetwork.LINKEDIN -> R.drawable.ic_social_linkedin
    SocialNetwork.WHATSAPP -> R.drawable.ic_social_whatsapp
    SocialNetwork.LINE -> R.drawable.ic_social_line
    SocialNetwork.SPOTIFY -> R.drawable.ic_social_spotify
}

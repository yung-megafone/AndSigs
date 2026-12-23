package io.github.yungmegafone.opensophia.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.yungmegafone.opensophia.model.Observation
import io.github.yungmegafone.opensophia.model.SignalKind
import io.github.yungmegafone.opensophia.ui.theme.TextMuted

@Composable
fun SignalCard(
    obs: Observation,
    onMute: () -> Unit,
    onWatch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = obs.category.color()
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Category accent stripe
            Box(
                Modifier
                    .width(4.dp)
                    .height(64.dp)
                    .background(accent)
            )
            Column(
                Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Text(
                    text = obs.name ?: "(no name)",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Text(
                    text = obs.address,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextMuted,
                    maxLines = 1
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    CategoryChip(label = obs.category.label, color = accent)
                    obs.vendor?.let {
                        Text(it, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1)
                    }
                    if (obs.randomizedMac) {
                        Text("RND", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    }
                }
            }
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(end = 4.dp)
            ) {
                Icon(
                    imageVector = if (obs.kind == SignalKind.WIFI) Icons.Filled.Wifi else Icons.Filled.Bluetooth,
                    contentDescription = obs.kind.name,
                    tint = accent,
                    modifier = Modifier.height(18.dp)
                )
                RssiBar(obs.rssi, accent)
                Text(
                    "${obs.rssi}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    fontFamily = FontFamily.Monospace
                )
            }
            IconButton(onClick = onWatch) {
                Icon(Icons.Filled.Star, "Add to watchlist", tint = TextMuted)
            }
            IconButton(onClick = onMute) {
                Icon(Icons.Filled.NotificationsOff, "Mute", tint = TextMuted)
            }
        }
    }
}

@Composable
private fun CategoryChip(label: String, color: Color) {
    Surface(color = color.copy(alpha = 0.15f), shape = RoundedCornerShape(3.dp)) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

/** Five-segment RSSI meter: -40dBm (strong) -> -100dBm (weak). */
@Composable
private fun RssiBar(rssi: Int, color: Color) {
    val bars = when {
        rssi >= -50 -> 5
        rssi >= -60 -> 4
        rssi >= -70 -> 3
        rssi >= -80 -> 2
        else -> 1
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.padding(vertical = 3.dp)
    ) {
        for (i in 1..5) {
            Box(
                Modifier
                    .width(3.dp)
                    .height((3 + i * 2).dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(if (i <= bars) color else color.copy(alpha = 0.18f))
            )
        }
    }
    Spacer(Modifier.height(0.dp))
}

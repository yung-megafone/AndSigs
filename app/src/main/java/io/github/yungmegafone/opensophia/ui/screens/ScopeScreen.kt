package io.github.yungmegafone.opensophia.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.yungmegafone.opensophia.model.Observation
import io.github.yungmegafone.opensophia.ui.ScanEnvironment
import io.github.yungmegafone.opensophia.ui.SortMode
import io.github.yungmegafone.opensophia.ui.components.SignalCard
import io.github.yungmegafone.opensophia.ui.theme.AlertRed
import io.github.yungmegafone.opensophia.ui.theme.Amber
import io.github.yungmegafone.opensophia.ui.theme.PhosphorGreen
import io.github.yungmegafone.opensophia.ui.theme.TextMuted

@Composable
fun ScopeScreen(
    observations: List<Observation>,
    scanning: Boolean,
    permissionsGranted: Boolean,
    environment: ScanEnvironment,
    sortMode: SortMode,
    onSortChange: (SortMode) -> Unit,
    onToggleScan: () -> Unit,
    onRequestPermissions: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onOpenBluetoothSettings: () -> Unit,
    onOpenWifiSettings: () -> Unit,
    onMute: (String) -> Unit,
    onWatch: (Observation) -> Unit,
    onShare: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize()) {
        StatusBar(
            count = observations.size,
            scanning = scanning,
            canScan = permissionsGranted,
            onToggleScan = onToggleScan,
            onRequestPermissions = onRequestPermissions,
            onShare = onShare
        )

        if (permissionsGranted) {
            EnvironmentBanners(
                env = environment,
                onFixLocation = onOpenLocationSettings,
                onFixPrecise = onRequestPermissions,
                onFixBluetooth = onOpenBluetoothSettings,
                onFixWifi = onOpenWifiSettings
            )
        }

        if (!permissionsGranted) {
            EmptyHint(
                "Location + Bluetooth permissions are required to scan.\n" +
                    "Tap GRANT to continue."
            )
        } else if (observations.isEmpty()) {
            EmptyHint(
                if (scanning) {
                    if (environment.allGood) "Listening\u2026 nearby signals will appear here."
                    else "Scanning, but something above is off — fix it to see signals."
                } else "Idle. Tap START to begin passive observation."
            )
        } else {
            Column(Modifier.fillMaxSize()) {
                SortBar(sortMode, onSortChange)
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    items(observations, key = { it.id }) { obs ->
                        SignalCard(
                            obs = obs,
                            onMute = { onMute(obs.id) },
                            onWatch = { onWatch(obs) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SortBar(sortMode: SortMode, onSortChange: (SortMode) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Text("SORT", style = MaterialTheme.typography.labelSmall, color = TextMuted)
        SortMode.entries.forEach { mode ->
            FilterChip(
                selected = sortMode == mode,
                onClick = { onSortChange(mode) },
                label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) }
            )
        }
    }
}

@Composable
private fun EnvironmentBanners(
    env: ScanEnvironment,
    onFixLocation: () -> Unit,
    onFixPrecise: () -> Unit,
    onFixBluetooth: () -> Unit,
    onFixWifi: () -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.padding(horizontal = 10.dp, vertical = if (env.allGood) 0.dp else 6.dp)
    ) {
        if (!env.locationServicesOn) {
            Banner(AlertRed, "Location services are OFF — scanning returns nothing.", "Turn on", onFixLocation)
        }
        if (!env.preciseLocation) {
            Banner(Amber, "Precise location not granted — results may be empty.", "Grant", onFixPrecise)
        }
        if (!env.bluetoothOn) {
            Banner(Amber, "Bluetooth is OFF — no BLE devices will show.", "Settings", onFixBluetooth)
        }
        if (!env.wifiOn) {
            Banner(Amber, "Wi-Fi is OFF — no networks will show.", "Settings", onFixWifi)
        }
    }
}

@Composable
private fun Banner(accent: Color, message: String, action: String, onAction: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(accent.copy(alpha = 0.12f), RoundedCornerShape(6.dp))
            .padding(start = 10.dp)
    ) {
        Icon(Icons.Filled.Warning, null, tint = accent, modifier = Modifier.padding(end = 8.dp))
        Text(
            message,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onAction) { Text(action, color = accent) }
    }
}

@Composable
private fun StatusBar(
    count: Int,
    scanning: Boolean,
    canScan: Boolean,
    onToggleScan: () -> Unit,
    onRequestPermissions: () -> Unit,
    onShare: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text("OPEN//SOPHIA", style = MaterialTheme.typography.titleLarge, color = PhosphorGreen)
            Text(
                "${if (scanning) "ACTIVE" else "IDLE"}  \u00b7  $count signals",
                style = MaterialTheme.typography.labelSmall,
                color = if (scanning) PhosphorGreen else TextMuted
            )
        }
        IconButton(onClick = onShare) { Icon(Icons.Filled.Share, "Export", tint = TextMuted) }
        if (!canScan) {
            Button(onClick = onRequestPermissions) { Text("GRANT") }
        } else {
            Button(
                onClick = onToggleScan,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (scanning) AlertRed else PhosphorGreen
                )
            ) {
                Icon(if (scanning) Icons.Filled.Stop else Icons.Filled.PlayArrow, contentDescription = null)
                Text(if (scanning) " STOP" else " START")
            }
        }
    }
}

@Composable
private fun EmptyHint(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text,
            style = MaterialTheme.typography.bodyMedium,
            color = TextMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(32.dp)
        )
    }
}

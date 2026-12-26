package io.github.yungmegafone.opensophia.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import io.github.yungmegafone.opensophia.model.Observation
import io.github.yungmegafone.opensophia.ui.RssiSample
import io.github.yungmegafone.opensophia.ui.theme.Amber
import io.github.yungmegafone.opensophia.ui.theme.PhosphorGreen
import io.github.yungmegafone.opensophia.ui.theme.TextMuted
import kotlin.math.roundToInt

private fun bandLabel(obs: Observation): String {
    val f = obs.frequencyMhz ?: return "BLE"
    return when {
        f in 2400..2500 -> "2.4G"
        f in 4900..5900 -> "5G"
        f in 5901..7125 -> "6G"
        else -> "${f}MHz"
    }
}

private const val DBM_TOP = -30f
private const val DBM_BOTTOM = -100f

@Composable
fun GraphScreen(
    observations: List<Observation>,
    targetId: String?,
    strongest: Boolean,
    trackingLabel: String?,
    trace: List<RssiSample>,
    baseline: Int?,
    onSelectTarget: (String?) -> Unit,
    onTrackStrongest: () -> Unit,
    onSetBaseline: (Long?) -> Unit,
    onClearBaseline: () -> Unit,
    onClearTrace: () -> Unit,
    onExport: () -> Unit,
    modifier: Modifier = Modifier
) {
    val target = observations.firstOrNull { it.id == targetId }

    Column(modifier.fillMaxSize().padding(14.dp)) {
        Text("ATTENUATION", style = MaterialTheme.typography.titleLarge, color = PhosphorGreen)
        Text(
            "Track one signal's RSSI over time. Set a baseline, then move the enclosure.",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            modifier = Modifier.padding(bottom = 10.dp)
        )

        TargetPicker(observations, target, strongest, onSelectTarget, onTrackStrongest)
        if (strongest) {
            Text(
                "Tracking strongest: " + (trackingLabel ?: "waiting\u2026"),
                style = MaterialTheme.typography.labelSmall,
                color = Amber,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        val current = trace.lastOrNull()?.rssi
        val min = trace.minOfOrNull { it.rssi }
        val max = trace.maxOfOrNull { it.rssi }
        val mean = if (trace.isNotEmpty()) trace.map { it.rssi }.average().roundToInt() else null

        // Chart: y-axis labels + plot
        Row(modifier = Modifier.padding(top = 12.dp)) {
            Column(
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.End,
                modifier = Modifier.width(40.dp).height(220.dp).padding(end = 6.dp)
            ) {
                listOf(-30, -50, -70, -90, -100).forEach {
                    Text("$it", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }
            TraceChart(
                trace = trace,
                baseline = baseline,
                modifier = Modifier.weight(1f).height(220.dp)
            )
        }
        Text(
            "dBm over time (older \u2190 \u2192 newer)",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            modifier = Modifier.padding(start = 46.dp, top = 2.dp)
        )

        // Stats
        Row(
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(top = 14.dp)
        ) {
            Stat("NOW", current?.let { "$it" } ?: "\u2014", PhosphorGreen)
            Stat("MIN", min?.let { "$it" } ?: "\u2014", TextMuted)
            Stat("MAX", max?.let { "$it" } ?: "\u2014", TextMuted)
            Stat("MEAN", mean?.let { "$it" } ?: "\u2014", TextMuted)
        }

        // Attenuation vs baseline
        val attenuation = if (baseline != null && current != null) baseline - current else null
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 12.dp)
                .background(Amber.copy(alpha = 0.10f), RoundedCornerShape(6.dp))
                .padding(12.dp)
        ) {
            Text(
                when {
                    baseline == null -> "No baseline set. Capture one outside the enclosure first."
                    attenuation == null -> "Baseline: $baseline dBm \u00b7 waiting for a live reading\u2026"
                    else -> "Baseline $baseline dBm \u2192 now ${current} dBm   =   $attenuation dB attenuation"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        var windowMode by remember { mutableStateOf(true) }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(top = 12.dp)
        ) {
            Text("BASELINE", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            FilterChip(selected = windowMode, onClick = { windowMode = true },
                label = { Text("last 10s", style = MaterialTheme.typography.labelSmall) })
            FilterChip(selected = !windowMode, onClick = { windowMode = false },
                label = { Text("all", style = MaterialTheme.typography.labelSmall) })
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 8.dp)
        ) {
            Button(
                onClick = { onSetBaseline(if (windowMode) 10_000L else null) },
                enabled = trace.isNotEmpty()
            ) { Text("Set") }
            OutlinedButton(onClick = onClearBaseline, enabled = baseline != null) { Text("Clear") }
            OutlinedButton(onClick = onClearTrace, enabled = trace.isNotEmpty()) { Text("Reset") }
            OutlinedButton(onClick = onExport, enabled = trace.isNotEmpty()) { Text("CSV") }
        }

        Text(
            "Note: Wi-Fi RSSI is OS-throttled, so a router updates ~every 30s — read the " +
                "settled value. BLE targets update continuously.",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            modifier = Modifier.padding(top = 14.dp)
        )
    }
}

@Composable
private fun TargetPicker(
    observations: List<Observation>,
    target: Observation?,
    strongest: Boolean,
    onSelect: (String?) -> Unit,
    onTrackStrongest: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    val label = when {
        strongest -> "\u26a1 Strongest signal (auto)"
        target != null -> target.name ?: target.address
        else -> "Select a signal to track"
    }
    Box(Modifier.fillMaxWidth()) {
        OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
            Text(label, color = if (strongest || target != null) PhosphorGreen else TextMuted)
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            DropdownMenuItem(
                text = { Text("\u26a1 Strongest signal (auto)", style = MaterialTheme.typography.bodyMedium) },
                onClick = {
                    onTrackStrongest()
                    expanded = false
                }
            )
            if (observations.isEmpty()) {
                DropdownMenuItem(text = { Text("No signals yet — start scanning") }, onClick = {})
            }
            observations.forEach { obs ->
                DropdownMenuItem(
                    text = {
                        Text(
                            "${obs.name ?: "(no name)"}  \u00b7  ${obs.address}  \u00b7  ${obs.rssi}dBm  \u00b7  ${bandLabel(obs)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    },
                    onClick = {
                        onSelect(obs.id)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, color: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextMuted)
    }
}

@Composable
private fun TraceChart(trace: List<RssiSample>, baseline: Int?, modifier: Modifier) {
    val gridColor = TextMuted.copy(alpha = 0.25f)
    Box(modifier.background(MaterialTheme.colorScheme.surface, RoundedCornerShape(6.dp))) {
        Canvas(Modifier.fillMaxSize().padding(6.dp)) {
            val range = DBM_TOP - DBM_BOTTOM
            fun yFor(rssi: Float): Float =
                size.height * (1f - ((rssi - DBM_BOTTOM) / range)).coerceIn(0f, 1f)

            // horizontal grid
            listOf(-50f, -70f, -90f).forEach { g ->
                val y = yFor(g)
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
            }

            // baseline marker
            baseline?.let { b ->
                val y = yFor(b.toFloat())
                drawLine(
                    color = Amber,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 2f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                )
            }

            // trace line
            if (trace.size >= 2) {
                val path = Path()
                trace.forEachIndexed { i, s ->
                    val x = size.width * i / (trace.size - 1).toFloat()
                    val y = yFor(s.rssi.toFloat())
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(path, PhosphorGreen, style = Stroke(width = 2.dp.toPx()))
            } else if (trace.size == 1) {
                val y = yFor(trace[0].rssi.toFloat())
                drawLine(PhosphorGreen, Offset(0f, y), Offset(size.width, y), strokeWidth = 2f)
            }
        }
    }
}

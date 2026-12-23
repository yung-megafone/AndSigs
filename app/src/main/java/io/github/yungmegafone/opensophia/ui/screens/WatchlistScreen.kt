package io.github.yungmegafone.opensophia.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.yungmegafone.opensophia.data.MatchType
import io.github.yungmegafone.opensophia.data.WatchEntity
import io.github.yungmegafone.opensophia.ui.theme.PhosphorGreen
import io.github.yungmegafone.opensophia.ui.theme.TextMuted

@Composable
fun WatchlistScreen(
    watches: List<WatchEntity>,
    onAdd: (String, MatchType, Boolean) -> Unit,
    onRemove: (WatchEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier.fillMaxSize().padding(14.dp)) {
        Text("WATCHLIST", style = MaterialTheme.typography.titleLarge, color = PhosphorGreen)
        Text(
            "Alert when a matching signal reappears.",
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        AddWatchForm(onAdd)

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.fillMaxSize().padding(top = 12.dp)
        ) {
            items(watches, key = { it.id }) { watch ->
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth().padding(start = 12.dp)
                    ) {
                        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                            Text(watch.pattern, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                "${watch.matchType.name}${if (watch.audioAlert) " \u00b7 audio" else ""}",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                        IconButton(onClick = { onRemove(watch) }) {
                            Icon(Icons.Filled.Delete, "Remove", tint = TextMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddWatchForm(onAdd: (String, MatchType, Boolean) -> Unit) {
    var pattern by remember { mutableStateOf("") }
    var matchType by remember { mutableStateOf(MatchType.KEYWORD) }
    var audio by remember { mutableStateOf(false) }

    Column {
        OutlinedTextField(
            value = pattern,
            onValueChange = { pattern = it },
            label = { Text("Address, name, or keyword") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(vertical = 6.dp)
        ) {
            MatchType.entries.forEach { type ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.selectable(
                        selected = matchType == type,
                        onClick = { matchType = type }
                    )
                ) {
                    Checkbox(checked = matchType == type, onCheckedChange = { matchType = type })
                    Text(type.name, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = audio, onCheckedChange = { audio = it })
            Text("Audio alert", style = MaterialTheme.typography.labelSmall)
            Button(
                onClick = {
                    if (pattern.isNotBlank()) {
                        onAdd(pattern, matchType, audio)
                        pattern = ""
                    }
                },
                modifier = Modifier.padding(start = 12.dp)
            ) { Text("ADD") }
        }
    }
}

package io.github.yungmegafone.opensophia.ui

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import io.github.yungmegafone.opensophia.OpenSophiaApp
import io.github.yungmegafone.opensophia.data.MatchType
import io.github.yungmegafone.opensophia.data.WatchEntity
import io.github.yungmegafone.opensophia.export.Exporter
import io.github.yungmegafone.opensophia.model.Observation
import io.github.yungmegafone.opensophia.scan.ScanService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as OpenSophiaApp).container
    private val coordinator = container.scanCoordinator
    private val repository = container.repository

    val scanning: StateFlow<Boolean> = coordinator.scanning

    private val muted = MutableStateFlow<Set<String>>(emptySet())

    val watches: StateFlow<List<WatchEntity>> =
        repository.watches.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Visible list: not-muted, newest/strongest first. */
    val observations: StateFlow<List<Observation>> =
        combine(coordinator.observations, muted) { map, mutedSet ->
            map.values
                .filter { it.id !in mutedSet }
                .sortedWith(
                    compareByDescending<Observation> { it.lastSeen }
                        .thenByDescending { it.rssi }
                )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val alertedKeys = mutableSetOf<String>()

    init {
        // Watch-match engine: when a live observation satisfies a watch, alert once.
        viewModelScope.launch {
            combine(coordinator.observations, repository.watches) { map, watchList ->
                map.values to watchList
            }.collect { (obs, watchList) ->
                if (watchList.isEmpty()) return@collect
                for (o in obs) {
                    for (w in watchList) {
                        val key = "${w.id}:${o.id}"
                        if (key in alertedKeys) continue
                        if (repository.matches(o, w)) {
                            alertedKeys += key
                            fireAlert(o, w)
                        }
                    }
                }
            }
        }
    }

    fun startScan() = ScanService.start(getApplication())
    fun stopScan() = ScanService.stop(getApplication())

    fun clear() {
        coordinator.clear()
        alertedKeys.clear()
    }

    fun toggleMute(id: String) {
        muted.update { if (id in it) it - id else it + id }
    }

    fun addWatch(pattern: String, matchType: MatchType, audioAlert: Boolean) {
        if (pattern.isBlank()) return
        viewModelScope.launch { repository.addWatch(pattern, matchType, audioAlert) }
    }

    fun removeWatch(watch: WatchEntity) {
        viewModelScope.launch { repository.removeWatch(watch) }
        alertedKeys.removeAll { it.startsWith("${watch.id}:") }
    }

    fun exportCsv(context: Context): Intent =
        Exporter.writeAndShare(
            context, Exporter.toCsv(observations.value), "opensophia.csv", "text/csv"
        )

    fun exportJson(context: Context): Intent =
        Exporter.writeAndShare(
            context, Exporter.toJson(observations.value), "opensophia.json", "application/json"
        )

    fun exportDebrief(context: Context): Intent =
        Exporter.writeAndShare(
            context, Exporter.toDebrief(observations.value), "opensophia_debrief.txt", "text/plain"
        )

    private fun fireAlert(obs: Observation, watch: WatchEntity) {
        val context = getApplication<OpenSophiaApp>()
        postNotification(context, obs, watch)
        if (watch.audioAlert) beep()
    }

    private fun postNotification(context: Context, obs: Observation, watch: WatchEntity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        val title = "Watchlist hit: ${watch.pattern}"
        val body = buildString {
            append(obs.name ?: obs.address)
            obs.vendor?.let { append(" · $it") }
            append(" · ${obs.rssi}dBm")
        }
        val notification = NotificationCompat.Builder(context, OpenSophiaApp.WATCHLIST_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle(title)
            .setContentText(body)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(obs.id.hashCode(), notification)
        }
    }

    private fun beep() {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 90)
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 200)
        }
    }
}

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
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** One timestamped RSSI reading for the attenuation graph. */
data class RssiSample(val t: Long, val rssi: Int)

enum class SortMode(val label: String) {
    RECENT("Recent"),
    STRONGEST("Strong\u2192Weak"),
    WEAKEST("Weak\u2192Strong")
}

private const val MAX_SAMPLES = 600
private const val MIN_SAMPLE_INTERVAL_MS = 500L

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as OpenSophiaApp).container
    private val coordinator = container.scanCoordinator
    private val repository = container.repository

    val scanning: StateFlow<Boolean> = coordinator.scanning

    private val muted = MutableStateFlow<Set<String>>(emptySet())
    private val _sortMode = MutableStateFlow(SortMode.RECENT)
    val sortMode: StateFlow<SortMode> = _sortMode
    fun setSortMode(mode: SortMode) { _sortMode.value = mode }

    val watches: StateFlow<List<WatchEntity>> =
        repository.watches.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Visible list: not-muted, newest/strongest first. */
    val observations: StateFlow<List<Observation>> =
        combine(coordinator.observations, muted, _sortMode) { map, mutedSet, sort ->
            val visible = map.values.filter { it.id !in mutedSet }
            when (sort) {
                SortMode.RECENT -> visible.sortedWith(
                    compareByDescending<Observation> { it.lastSeen }.thenByDescending { it.rssi }
                )
                SortMode.STRONGEST -> visible.sortedWith(
                    compareByDescending<Observation> { it.rssi }.thenByDescending { it.lastSeen }
                )
                SortMode.WEAKEST -> visible.sortedWith(
                    compareBy<Observation> { it.rssi }.thenByDescending { it.lastSeen }
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val alertedKeys = mutableSetOf<String>()

    // --- Attenuation graph state ---
    private val _targetId = MutableStateFlow<String?>(null)
    val targetId: StateFlow<String?> = _targetId
    private val _trace = MutableStateFlow<List<RssiSample>>(emptyList())
    val trace: StateFlow<List<RssiSample>> = _trace
    private val _baseline = MutableStateFlow<Int?>(null)
    val baseline: StateFlow<Int?> = _baseline
    private var lastSampledAt = 0L
    private var lastSampleWallMs = 0L
    private val _strongest = MutableStateFlow(false)
    val strongest: StateFlow<Boolean> = _strongest
    private val _trackingLabel = MutableStateFlow<String?>(null)
    val trackingLabel: StateFlow<String?> = _trackingLabel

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
        startTraceSampling()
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

    fun selectTarget(id: String?) {
        _strongest.value = false
        _targetId.value = id
        _trace.value = emptyList()
        _baseline.value = null
        _trackingLabel.value = null
        lastSampledAt = 0L
        lastSampleWallMs = 0L
    }

    /** Follow whichever signal currently has the highest RSSI. */
    fun trackStrongest() {
        _strongest.value = true
        _targetId.value = null
        _trace.value = emptyList()
        _baseline.value = null
        _trackingLabel.value = null
        lastSampledAt = 0L
        lastSampleWallMs = 0L
    }

    /** windowMs = null averages the whole trace; otherwise only the last windowMs. */
    fun setBaseline(windowMs: Long?) {
        val samples = _trace.value
        val chosen = if (windowMs == null) samples else {
            val cutoff = System.currentTimeMillis() - windowMs
            samples.filter { it.t >= cutoff }.ifEmpty { samples }
        }
        val values = chosen.map { it.rssi }
        if (values.isNotEmpty()) _baseline.value = values.average().roundToInt()
    }

    fun exportTrace(context: android.content.Context): android.content.Intent {
        val csv = buildString {
            append("epoch_ms,rssi_dbm\n")
            _trace.value.forEach { append(it.t).append(',').append(it.rssi).append('\n') }
        }
        return io.github.yungmegafone.opensophia.export.Exporter
            .writeAndShare(context, csv, "opensophia_trace.csv", "text/csv")
    }

    fun clearBaseline() { _baseline.value = null }

    fun clearTrace() {
        _trace.value = emptyList()
        lastSampledAt = 0L
        lastSampleWallMs = 0L
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private fun startTraceSampling() {
        viewModelScope.launch {
            combine(_targetId, _strongest) { id, strong -> Pair(id, strong) }
                .flatMapLatest { (id, strong) ->
                    when {
                        strong -> coordinator.observations.map { m -> m.values.maxByOrNull { it.rssi } }
                        id != null -> coordinator.observations.map { it[id] }
                        else -> emptyFlow<io.github.yungmegafone.opensophia.model.Observation?>()
                    }.filterNotNull()
                }
                .collect { obs ->
                    val now = System.currentTimeMillis()
                    // Strongest mode fires on every scan update (high rate), so throttle it;
                    // fixed mode is naturally paced by when that device is re-seen.
                    val accept = if (_strongest.value) {
                        now - lastSampleWallMs >= MIN_SAMPLE_INTERVAL_MS
                    } else {
                        obs.lastSeen != lastSampledAt
                    }
                    if (accept) {
                        lastSampledAt = obs.lastSeen
                        lastSampleWallMs = now
                        _trackingLabel.value = obs.name ?: obs.address
                        _trace.update { (it + RssiSample(now, obs.rssi)).takeLast(MAX_SAMPLES) }
                    }
                }
        }
    }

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

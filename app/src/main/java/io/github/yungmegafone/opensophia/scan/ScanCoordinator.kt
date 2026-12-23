package io.github.yungmegafone.opensophia.scan

import android.bluetooth.le.ScanRecord
import android.content.Context
import io.github.yungmegafone.opensophia.classify.Classifier
import io.github.yungmegafone.opensophia.model.Category
import io.github.yungmegafone.opensophia.model.Observation
import io.github.yungmegafone.opensophia.model.SignalKind
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Merges the Wi-Fi and BLE streams into one de-duplicated, classified map of live
 * observations. Each sighting upserts its row (updating RSSI / lastSeen) rather than
 * appending, so the UI shows "what's around me now", not a raw packet log.
 */
class ScanCoordinator(
    context: Context,
    private val classifier: Classifier
) {
    private val appContext = context.applicationContext
    private val wifiScanner = WifiScanner(appContext)
    private val bleScanner = BleScanner(appContext)

    private val store = MutableStateFlow<Map<String, Observation>>(emptyMap())
    val observations: StateFlow<Map<String, Observation>> = store.asStateFlow()

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private val jobs = mutableListOf<Job>()

    fun start(scope: CoroutineScope) {
        if (_scanning.value) return
        _scanning.value = true

        jobs += scope.launch {
            wifiScanner.results().collect { results -> results.forEach(::upsertWifi) }
        }
        jobs += scope.launch {
            bleScanner.results().collect(::upsertBle)
        }
    }

    fun stop() {
        jobs.forEach { it.cancel() }
        jobs.clear()
        _scanning.value = false
    }

    fun clear() {
        store.value = emptyMap()
    }

    private fun upsertWifi(r: android.net.wifi.ScanResult) {
        val bssid = r.BSSID ?: return
        val ssid = r.SSID?.ifBlank { null }
        val result = classifier.classify(bssid, ssid, null)
        val id = "WIFI:$bssid"
        upsert(id) { existing ->
            (existing ?: Observation(id = id, kind = SignalKind.WIFI, address = bssid)).copy(
                name = ssid ?: existing?.name,
                rssi = r.level,
                frequencyMhz = r.frequency,
                vendor = result.vendor ?: existing?.vendor,
                category = pickCategory(result.category, existing?.category),
                randomizedMac = result.randomizedMac,
                lastSeen = System.currentTimeMillis()
            )
        }
    }

    private fun upsertBle(r: android.bluetooth.le.ScanResult) {
        val address = r.device?.address ?: return
        val record = r.scanRecord
        val name = record?.deviceName
        val mfg = extractManufacturerData(record)
        val result = classifier.classify(address, name, mfg)
        val id = "BLE:$address"
        val hex = mfg?.joinToString("") { "%02X".format(it) }
        upsert(id) { existing ->
            (existing ?: Observation(id = id, kind = SignalKind.BLE, address = address)).copy(
                name = name ?: existing?.name,
                rssi = r.rssi,
                vendor = result.vendor ?: existing?.vendor,
                category = pickCategory(result.category, existing?.category),
                manufacturerData = hex ?: existing?.manufacturerData,
                randomizedMac = result.randomizedMac,
                lastSeen = System.currentTimeMillis()
            )
        }
    }

    /**
     * manufacturerSpecificData strips the company id into the SparseArray key, so we
     * rebuild the little-endian 2-byte prefix the classifier expects.
     */
    private fun extractManufacturerData(record: ScanRecord?): ByteArray? {
        val sparse = record?.manufacturerSpecificData ?: return null
        if (sparse.size() == 0) return null
        val companyId = sparse.keyAt(0)
        val payload = sparse.valueAt(0) ?: return null
        return byteArrayOf(
            (companyId and 0xFF).toByte(),
            ((companyId shr 8) and 0xFF).toByte(),
            *payload
        )
    }

    private fun pickCategory(fresh: Category, existing: Category?): Category =
        if (fresh != Category.UNKNOWN) fresh else existing ?: Category.UNKNOWN

    private inline fun upsert(id: String, transform: (Observation?) -> Observation) {
        store.update { current -> current + (id to transform(current[id])) }
    }
}

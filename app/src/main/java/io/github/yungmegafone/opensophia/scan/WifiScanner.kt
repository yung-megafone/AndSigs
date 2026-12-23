package io.github.yungmegafone.opensophia.scan

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.wifi.ScanResult
import android.net.wifi.WifiManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Emits the current Wi-Fi scan-result list whenever the system publishes fresh results.
 *
 * Reality check: since Android 9 the OS throttles foreground scans to ~4 per 2 minutes,
 * so this is a slow heartbeat, not a real-time feed. [startScan] is deprecated but remains
 * the only app-facing trigger.
 */
class WifiScanner(private val context: Context) {

    private val wifiManager =
        context.applicationContext.getSystemService(Context.WIFI_SERVICE) as WifiManager

    fun results(): Flow<List<ScanResult>> = callbackFlow {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                trySend(safeResults())
            }
        }
        context.registerReceiver(
            receiver,
            IntentFilter(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION)
        )
        trySend(safeResults()) // whatever is already cached

        val pump = launch {
            while (isActive) {
                @Suppress("DEPRECATION")
                runCatching { wifiManager.startScan() }
                delay(SCAN_INTERVAL_MS)
            }
        }

        awaitClose {
            pump.cancel()
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    private fun safeResults(): List<ScanResult> {
        if (!hasPermission()) return emptyList()
        return runCatching { wifiManager.scanResults }.getOrDefault(emptyList())
    }

    private fun hasPermission(): Boolean =
        context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    private companion object {
        const val SCAN_INTERVAL_MS = 30_000L
    }
}

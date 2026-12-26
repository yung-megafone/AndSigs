package io.github.yungmegafone.opensophia.ui

import android.Manifest
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.wifi.WifiManager
import android.os.Build
import androidx.core.location.LocationManagerCompat

/**
 * System-level prerequisites for scanning that are separate from the app's permission
 * grant. Any of these being off makes Android return zero results with no error — the
 * usual reason a scan looks empty.
 */
data class ScanEnvironment(
    val locationServicesOn: Boolean,
    val preciseLocation: Boolean,
    val bluetoothOn: Boolean,
    val wifiOn: Boolean
) {
    val allGood: Boolean
        get() = locationServicesOn && preciseLocation && bluetoothOn && wifiOn
}

fun readScanEnvironment(context: Context): ScanEnvironment {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    val locationOn = lm != null && LocationManagerCompat.isLocationEnabled(lm)

    val precise = context.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
        PackageManager.PERMISSION_GRANTED

    val btAdapter = (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter
    // Reading adapter state needs no runtime permission; isEnabled is safe here.
    val btOn = btAdapter?.isEnabled == true

    val wifi = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    val wifiOn = wifi?.isWifiEnabled == true

    @Suppress("UNUSED_VARIABLE") val sdk = Build.VERSION.SDK_INT // reserved for future per-version nuance
    return ScanEnvironment(locationOn, precise, btOn, wifiOn)
}

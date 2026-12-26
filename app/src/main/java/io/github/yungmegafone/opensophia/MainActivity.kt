package io.github.yungmegafone.opensophia

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.ShowChart
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.yungmegafone.opensophia.data.MatchType
import io.github.yungmegafone.opensophia.ui.MainViewModel
import io.github.yungmegafone.opensophia.ui.readScanEnvironment
import io.github.yungmegafone.opensophia.ui.screens.GraphScreen
import io.github.yungmegafone.opensophia.ui.screens.ScopeScreen
import io.github.yungmegafone.opensophia.ui.screens.WatchlistScreen
import io.github.yungmegafone.opensophia.ui.theme.OpenSophiaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { OpenSophiaTheme { AppRoot() } }
    }
}

private enum class Tab(val label: String) { SCOPE("Scope"), GRAPH("Graph"), WATCHLIST("Watchlist") }

@Composable
private fun AppRoot(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(Tab.SCOPE) }
    var granted by remember { mutableStateOf(hasScanPermissions(context)) }
    var environment by remember { mutableStateOf(readScanEnvironment(context)) }

    // Refresh permission + system-toggle state whenever we return to the app
    // (e.g. after the user flips a setting we pointed them to).
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                granted = hasScanPermissions(context)
                environment = readScanEnvironment(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        granted = hasScanPermissions(context)
        environment = readScanEnvironment(context)
    }

    val observations by vm.observations.collectAsState()
    val scanning by vm.scanning.collectAsState()
    val watches by vm.watches.collectAsState()
    val targetId by vm.targetId.collectAsState()
    val trace by vm.trace.collectAsState()
    val baseline by vm.baseline.collectAsState()
    val strongest by vm.strongest.collectAsState()
    val trackingLabel by vm.trackingLabel.collectAsState()
    val sortMode by vm.sortMode.collectAsState()

    Scaffold(
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == Tab.SCOPE,
                    onClick = { tab = Tab.SCOPE },
                    icon = { Icon(Icons.Filled.Radar, null) },
                    label = { Text(Tab.SCOPE.label) }
                )
                NavigationBarItem(
                    selected = tab == Tab.GRAPH,
                    onClick = { tab = Tab.GRAPH },
                    icon = { Icon(Icons.Filled.ShowChart, null) },
                    label = { Text(Tab.GRAPH.label) }
                )
                NavigationBarItem(
                    selected = tab == Tab.WATCHLIST,
                    onClick = { tab = Tab.WATCHLIST },
                    icon = { Icon(Icons.Filled.Star, null) },
                    label = { Text(Tab.WATCHLIST.label) }
                )
            }
        }
    ) { inner ->
        val content = Modifier.fillMaxSize().padding(inner)
        when (tab) {
            Tab.SCOPE -> ScopeScreen(
                observations = observations,
                scanning = scanning,
                permissionsGranted = granted,
                environment = environment,
                sortMode = sortMode,
                onSortChange = vm::setSortMode,
                onToggleScan = { if (scanning) vm.stopScan() else vm.startScan() },
                onRequestPermissions = { permissionLauncher.launch(requiredPermissions()) },
                onOpenLocationSettings = { openSetting(context, Settings.ACTION_LOCATION_SOURCE_SETTINGS) },
                onOpenBluetoothSettings = { openSetting(context, Settings.ACTION_BLUETOOTH_SETTINGS) },
                onOpenWifiSettings = { openSetting(context, Settings.ACTION_WIFI_SETTINGS) },
                onMute = vm::toggleMute,
                onWatch = { vm.addWatch(it.address, MatchType.ADDRESS, false) },
                onShare = { shareChooser(context, vm.exportCsv(context)) },
                modifier = content
            )
            Tab.GRAPH -> GraphScreen(
                observations = observations,
                targetId = targetId,
                strongest = strongest,
                trackingLabel = trackingLabel,
                trace = trace,
                baseline = baseline,
                onSelectTarget = vm::selectTarget,
                onTrackStrongest = vm::trackStrongest,
                onSetBaseline = vm::setBaseline,
                onClearBaseline = vm::clearBaseline,
                onClearTrace = vm::clearTrace,
                onExport = { shareChooser(context, vm.exportTrace(context)) },
                modifier = content
            )
            Tab.WATCHLIST -> WatchlistScreen(
                watches = watches,
                onAdd = vm::addWatch,
                onRemove = vm::removeWatch,
                modifier = content
            )
        }
    }
}

private fun requiredPermissions(): Array<String> = buildList {
    add(Manifest.permission.ACCESS_FINE_LOCATION)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        add(Manifest.permission.BLUETOOTH_SCAN)
        add(Manifest.permission.BLUETOOTH_CONNECT)
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(Manifest.permission.POST_NOTIFICATIONS)
    }
}.toTypedArray()

private fun hasScanPermissions(context: Context): Boolean {
    val needed = buildList {
        add(Manifest.permission.ACCESS_FINE_LOCATION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) add(Manifest.permission.BLUETOOTH_SCAN)
    }
    return needed.all { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }
}

private fun openSetting(context: Context, action: String) {
    context.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}

private fun shareChooser(context: Context, intent: Intent) {
    context.startActivity(Intent.createChooser(intent, "Export observations"))
}

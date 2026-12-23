package io.github.yungmegafone.opensophia

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.yungmegafone.opensophia.ui.MainViewModel
import io.github.yungmegafone.opensophia.ui.screens.ScopeScreen
import io.github.yungmegafone.opensophia.ui.screens.WatchlistScreen
import io.github.yungmegafone.opensophia.ui.theme.OpenSophiaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            OpenSophiaTheme { AppRoot() }
        }
    }
}

private enum class Tab(val label: String) { SCOPE("Scope"), WATCHLIST("Watchlist") }

@Composable
private fun AppRoot(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    var tab by remember { mutableStateOf(Tab.SCOPE) }
    var granted by remember { mutableStateOf(hasScanPermissions(context)) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        granted = result.filterKeys { it in requiredPermissions() }
            .values.all { it } || hasScanPermissions(context)
    }

    val observations by vm.observations.collectAsState()
    val scanning by vm.scanning.collectAsState()
    val watches by vm.watches.collectAsState()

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
                onToggleScan = { if (scanning) vm.stopScan() else vm.startScan() },
                onRequestPermissions = { permissionLauncher.launch(requiredPermissions()) },
                onMute = vm::toggleMute,
                onWatch = { vm.addWatch(it.address, io.github.yungmegafone.opensophia.data.MatchType.ADDRESS, false) },
                onShare = { shareChooser(context, vm.exportCsv(context)) },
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
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_SCAN)
        }
    }
    return needed.all {
        context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED
    }
}

private fun shareChooser(context: Context, intent: Intent) {
    context.startActivity(Intent.createChooser(intent, "Export observations"))
}

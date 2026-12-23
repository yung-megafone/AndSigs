package io.github.yungmegafone.opensophia.scan

import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import io.github.yungmegafone.opensophia.OpenSophiaApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/**
 * Keeps the shared [ScanCoordinator] running while the app is backgrounded, behind an
 * ongoing notification. The coordinator is a singleton in AppContainer, so the UI keeps
 * observing the same streams whether or not this service is up.
 */
class ScanService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val coordinator by lazy { (application as OpenSophiaApp).container.scanCoordinator }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopEverything()
            return START_NOT_STICKY
        }
        startForegroundNotification(0)
        coordinator.start(scope)
        coordinator.observations
            .onEach { updateNotification(it.size) }
            .launchIn(scope)
        return START_STICKY
    }

    private fun startForegroundNotification(count: Int) {
        ServiceCompat.startForeground(
            this,
            NOTIF_ID,
            buildNotification(count),
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q)
                ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION else 0
        )
    }

    private fun updateNotification(count: Int) {
        getSystemService(NotificationManager::class.java)
            .notify(NOTIF_ID, buildNotification(count))
    }

    private fun buildNotification(count: Int): Notification {
        val stopIntent = Intent(this, ScanService::class.java).setAction(ACTION_STOP)
        val stopPending = PendingIntent.getService(
            this, 1, stopIntent, PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, OpenSophiaApp.SCAN_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle("OpenSophia scanning")
            .setContentText(if (count == 0) "Listening for signals\u2026" else "$count signals in view")
            .setOngoing(true)
            .addAction(0, "Stop", stopPending)
            .build()
    }

    private fun stopEverything() {
        coordinator.stop()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val ACTION_START = "io.github.yungmegafone.opensophia.action.START"
        const val ACTION_STOP = "io.github.yungmegafone.opensophia.action.STOP"
        private const val NOTIF_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context, ScanService::class.java).setAction(ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.startService(Intent(context, ScanService::class.java).setAction(ACTION_STOP))
        }
    }
}

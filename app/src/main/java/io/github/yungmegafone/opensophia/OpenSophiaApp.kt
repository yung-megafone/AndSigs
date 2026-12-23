package io.github.yungmegafone.opensophia

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build
import io.github.yungmegafone.opensophia.data.AppContainer

class OpenSophiaApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        createChannels()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val mgr = getSystemService(NotificationManager::class.java)
        mgr.createNotificationChannel(
            NotificationChannel(
                WATCHLIST_CHANNEL_ID, "Watchlist alerts", NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Fires when a watched signal reappears" }
        )
        mgr.createNotificationChannel(
            NotificationChannel(
                SCAN_CHANNEL_ID, "Scanning", NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Ongoing while OpenSophia is scanning" }
        )
    }

    companion object {
        const val WATCHLIST_CHANNEL_ID = "watchlist"
        const val SCAN_CHANNEL_ID = "scanning"
    }
}

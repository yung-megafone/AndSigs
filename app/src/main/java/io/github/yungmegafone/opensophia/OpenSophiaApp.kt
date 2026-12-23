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
        createWatchlistChannel()
    }

    private fun createWatchlistChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                WATCHLIST_CHANNEL_ID,
                "Watchlist alerts",
                NotificationManager.IMPORTANCE_HIGH
            ).apply { description = "Fires when a watched signal reappears" }
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    companion object {
        const val WATCHLIST_CHANNEL_ID = "watchlist"
    }
}

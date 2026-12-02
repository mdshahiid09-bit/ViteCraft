package dev.vitecraft.ide

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.Build

class ViteCraftApp : Application() {
    override fun onCreate() {
        super.onCreate()
        createServerNotificationChannel()
    }

    private fun createServerNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                SERVER_CHANNEL_ID,
                "ViteCraft Localhost Server",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Keeps the ViteCraft localhost preview server running for Chrome and WebView."
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    companion object {
        const val SERVER_CHANNEL_ID = "vitecraft_localhost_channel"
    }
}

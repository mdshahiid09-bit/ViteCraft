package dev.vitecraft.ide.server

import android.app.Notification
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import dev.vitecraft.ide.MainActivity
import dev.vitecraft.ide.ViteCraftApp
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

data class ServerState(
    val isRunning: Boolean = false,
    val port: Int = 8080,
    val projectName: String = "",
    val error: String? = null
) {
    val url: String get() = "http://127.0.0.1:$port"
}

class ServerForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopServerInternal()
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            ACTION_START -> {
                val path = intent.getStringExtra(EXTRA_PROJECT_PATH) ?: return START_NOT_STICKY
                val port = intent.getIntExtra(EXTRA_PORT, 8080)
                val dir = File(path)
                startServerInternal(dir, port)
                startForeground(NOTIFICATION_ID, buildNotification(dir.name, port))
            }
        }
        return START_STICKY
    }

    private fun startServerInternal(dir: File, port: Int) {
        try {
            if (activeServer != null && _state.value.port == port && _state.value.isRunning) {
                activeServer?.projectRoot = dir
                activeServer?.bumpVersion()
                _state.value = ServerState(isRunning = true, port = port, projectName = dir.name)
                return
            }
            activeServer?.stop()
            val server = LocalHostServer(applicationContext, port, dir)
            server.start(5000, false)
            activeServer = server
            _state.value = ServerState(isRunning = true, port = port, projectName = dir.name)
        } catch (e: Exception) {
            _state.value = ServerState(isRunning = false, port = port, error = e.message ?: "Failed to start server")
        }
    }

    private fun stopServerInternal() {
        runCatching { activeServer?.stop() }
        activeServer = null
        _state.value = _state.value.copy(isRunning = false, error = null)
    }

    private fun buildNotification(projectName: String, port: Int): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, ServerForegroundService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, ViteCraftApp.SERVER_CHANNEL_ID)
            .setContentTitle("ViteCraft Localhost Active")
            .setContentText("$projectName • http://127.0.0.1:$port")
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(android.R.drawable.ic_media_pause, "Stop", stopIntent)
            .build()
    }

    override fun onDestroy() {
        stopServerInternal()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "dev.vitecraft.ide.START_SERVER"
        const val ACTION_STOP = "dev.vitecraft.ide.STOP_SERVER"
        const val EXTRA_PROJECT_PATH = "project_path"
        const val EXTRA_PORT = "port"
        private const val NOTIFICATION_ID = 1080

        @Volatile
        private var activeServer: LocalHostServer? = null

        private val _state = MutableStateFlow(ServerState())
        val state: StateFlow<ServerState> = _state.asStateFlow()

        fun notifyFileChanged() {
            activeServer?.bumpVersion()
        }

        fun start(context: Context, projectDir: File, port: Int) {
            val intent = Intent(context, ServerForegroundService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_PROJECT_PATH, projectDir.absolutePath)
                putExtra(EXTRA_PORT, port)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, ServerForegroundService::class.java).apply {
                action = ACTION_STOP
            }
            context.startService(intent)
        }
    }
}

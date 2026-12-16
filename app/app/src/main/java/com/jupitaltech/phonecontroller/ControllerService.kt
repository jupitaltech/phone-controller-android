package com.jupitaltech.phonecontroller

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat

/**
 * Polls the command channel and executes new commands. A command runs
 * exactly once: its id is remembered before execution, and only ids that
 * differ from the last executed one are acted on. Nothing here runs on a
 * schedule of its own — if no new command appears, the phone does nothing.
 */
class ControllerService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var settings: SettingsStore
    private lateinit var channel: GitHubChannel
    private lateinit var executor: CommandExecutor
    private var running = false
    private var fetching = false

    private val pollTask = object : Runnable {
        override fun run() {
            pollOnce()
            if (running) handler.postDelayed(this, settings.pollSeconds * 1000L)
        }
    }

    override fun onCreate() {
        super.onCreate()
        settings = SettingsStore(this)
        channel = GitHubChannel(settings)
        executor = CommandExecutor(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification())
        if (!running) {
            running = true
            handler.post(pollTask)
            LogStore.add(this, "controller started (poll ${settings.pollSeconds}s)")
        }
        return START_STICKY
    }

    override fun onDestroy() {
        running = false
        handler.removeCallbacks(pollTask)
        LogStore.add(this, "controller stopped")
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun pollOnce() {
        if (fetching || !settings.isConfigured) return
        fetching = true
        Thread {
            val result = channel.fetchRaw(settings.commandPath)
            handler.post { fetching = false }
            val text = result.text
            if (text == null) {
                if (result.error != null) LogStore.add(this, "poll: ${result.error}")
                return@Thread
            }
            val command = CommandParser.parse(text)
            if (command == null) {
                LogStore.add(this, "poll: channel content is not a valid command; ignored")
                return@Thread
            }
            if (command.id == settings.lastCommandId) return@Thread // already done
            settings.lastCommandId = command.id
            LogStore.add(this, "command ${command.id}: $command")
            handler.post {
                executor.execute(command) { execResult ->
                    val summary =
                        "${command.id} -> ${if (execResult.ok) "ok" else "ERROR"}: ${execResult.detail}"
                    LogStore.add(this, summary)
                    Thread {
                        val err = channel.writeStatus(
                            command.id,
                            if (execResult.ok) "ok" else "error",
                            execResult.detail
                        )
                        if (err != null) LogStore.add(this, "status write-back failed: $err")
                    }.start()
                }
            }
        }.start()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID,
                    "Phone Controller",
                    NotificationManager.IMPORTANCE_LOW
                )
            )
        }
    }

    private fun buildNotification(): Notification {
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Phone Controller")
            .setContentText("Watching your private command channel")
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "phone_controller"
        private const val NOTIFICATION_ID = 1001

        fun start(context: Context) {
            val intent = Intent(context, ControllerService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, ControllerService::class.java))
        }
    }
}

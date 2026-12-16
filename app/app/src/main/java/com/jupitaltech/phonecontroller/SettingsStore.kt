package com.jupitaltech.phonecontroller

import android.content.Context
import android.content.SharedPreferences

/**
 * On-device settings only. The GitHub token lives here, in the app's
 * private SharedPreferences — it is entered by Jon on the phone, never
 * appears in source code, and never leaves the device except as the
 * Authorization header on requests to his own private channel repo.
 */
class SettingsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("phone_controller_settings", Context.MODE_PRIVATE)

    var repo: String
        get() = prefs.getString(KEY_REPO, DEFAULT_REPO) ?: DEFAULT_REPO
        set(value) = prefs.edit().putString(KEY_REPO, value.trim()).apply()

    var commandPath: String
        get() = prefs.getString(KEY_COMMAND_PATH, DEFAULT_COMMAND_PATH) ?: DEFAULT_COMMAND_PATH
        set(value) = prefs.edit().putString(KEY_COMMAND_PATH, value.trim()).apply()

    var statusPath: String
        get() = prefs.getString(KEY_STATUS_PATH, DEFAULT_STATUS_PATH) ?: DEFAULT_STATUS_PATH
        set(value) = prefs.edit().putString(KEY_STATUS_PATH, value.trim()).apply()

    var token: String
        get() = prefs.getString(KEY_TOKEN, "") ?: ""
        set(value) = prefs.edit().putString(KEY_TOKEN, value.trim()).apply()

    var pollSeconds: Int
        get() = prefs.getInt(KEY_POLL_SECONDS, DEFAULT_POLL_SECONDS)
        set(value) = prefs.edit().putInt(KEY_POLL_SECONDS, value.coerceIn(2, 120)).apply()

    var lastCommandId: String
        get() = prefs.getString(KEY_LAST_ID, "") ?: ""
        set(value) = prefs.edit().putString(KEY_LAST_ID, value).apply()

    val isConfigured: Boolean
        get() = token.isNotEmpty() && repo.contains("/")

    companion object {
        const val DEFAULT_REPO = "jupitaltech/phone-controller-channel"
        const val DEFAULT_COMMAND_PATH = "phone-controller/command.json"
        const val DEFAULT_STATUS_PATH = "phone-controller/status.json"
        const val DEFAULT_POLL_SECONDS = 5

        private const val KEY_REPO = "repo"
        private const val KEY_COMMAND_PATH = "command_path"
        private const val KEY_STATUS_PATH = "status_path"
        private const val KEY_TOKEN = "token"
        private const val KEY_POLL_SECONDS = "poll_seconds"
        private const val KEY_LAST_ID = "last_command_id"
    }
}

/** Small ring-buffer log kept on-device and shown on the main screen. */
object LogStore {
    private const val PREFS = "phone_controller_log"
    private const val KEY = "entries"
    private const val MAX = 50

    fun add(context: Context, line: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val stamp = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US)
            .format(java.util.Date())
        val entries = entries(context).toMutableList()
        entries.add(0, "$stamp  $line")
        prefs.edit().putString(KEY, entries.take(MAX).joinToString("\n")).apply()
    }

    fun entries(context: Context): List<String> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY, "") ?: ""
        return if (raw.isEmpty()) emptyList() else raw.split("\n")
    }
}

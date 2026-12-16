package com.jupitaltech.phonecontroller

import org.json.JSONObject

/**
 * A single command from the channel file. Parsing is deliberately strict:
 * anything malformed, missing an id, or naming an unknown command is
 * rejected, so stray or corrupted channel content can never make the
 * phone act. This class is pure JVM (org.json only) so it is unit-testable.
 */
sealed class Command {
    abstract val id: String

    data class Volume(override val id: String, val dir: String?, val level: Int?) : Command()
    data class Launch(override val id: String, val app: String?, val pkg: String?) : Command()
    data class Global(override val id: String, val action: String) : Command()
    data class Bluetooth(override val id: String, val state: String) : Command()
    data class Navigate(override val id: String, val to: String) : Command()
}

object CommandParser {

    private val GLOBAL_ACTIONS = setOf("home", "back", "recents", "quick_settings", "notifications")
    private val BT_STATES = setOf("on", "off", "toggle")

    /** Returns the parsed command, or null if the JSON is not a valid command. */
    fun parse(jsonText: String): Command? {
        val obj = try {
            JSONObject(jsonText)
        } catch (e: Exception) {
            return null
        }
        val id = obj.optString("id", "").trim()
        if (id.isEmpty()) return null
        return when (obj.optString("cmd", "").trim().lowercase()) {
            "volume" -> {
                val dir = obj.optString("dir", "").trim().lowercase()
                    .takeIf { it == "up" || it == "down" }
                val level = if (obj.has("level")) obj.optInt("level", -1) else null
                if (dir == null && (level == null || level !in 0..100)) null
                else Command.Volume(id, dir, level)
            }
            "launch" -> {
                val app = obj.optString("app", "").trim().takeIf { it.isNotEmpty() }
                val pkg = obj.optString("package", "").trim().takeIf { it.isNotEmpty() }
                if (app == null && pkg == null) null else Command.Launch(id, app, pkg)
            }
            "global" -> {
                val action = obj.optString("action", "").trim().lowercase()
                if (action in GLOBAL_ACTIONS) Command.Global(id, action) else null
            }
            "bluetooth" -> {
                val state = obj.optString("state", "").trim().lowercase()
                if (state in BT_STATES) Command.Bluetooth(id, state) else null
            }
            "navigate" -> {
                val to = obj.optString("to", "").trim()
                if (to.isEmpty()) null else Command.Navigate(id, to)
            }
            else -> null
        }
    }
}

/** Pure volume math so it can be unit-tested without Android. */
object VolumeMath {
    /** Index into 0..maxIndex for a 0..100 percent request. */
    fun indexForPercent(percent: Int, maxIndex: Int): Int {
        val p = percent.coerceIn(0, 100)
        return Math.round(p / 100.0 * maxIndex).toInt().coerceIn(0, maxIndex)
    }

    /** Percent (0..100) for a current index, for status reporting. */
    fun percentForIndex(index: Int, maxIndex: Int): Int {
        if (maxIndex <= 0) return 0
        return Math.round(index.toDouble() / maxIndex * 100).toInt().coerceIn(0, 100)
    }
}

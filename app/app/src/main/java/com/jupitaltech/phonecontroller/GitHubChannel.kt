package com.jupitaltech.phonecontroller

import android.util.Base64
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * The command channel: two files in Jon's private GitHub repo, reached
 * through the GitHub Contents API with the token he entered on the phone.
 *
 *   command.json — written by Muse: {"id": "...", "cmd": "...", ...}
 *   status.json  — written by this app after executing:
 *                  {"last_id": "...", "result": "ok|error",
 *                   "detail": "...", "executed_at": "<ISO-8601>"}
 *
 * Muse only claims a command worked after reading the status write-back.
 */
class GitHubChannel(private val settings: SettingsStore) {

    data class FetchResult(val text: String?, val error: String?)

    private fun contentsUrl(path: String): String =
        "https://api.github.com/repos/${settings.repo}/contents/$path"

    private fun open(path: String, method: String): HttpURLConnection {
        val conn = URL(contentsUrl(path)).openConnection() as HttpURLConnection
        conn.requestMethod = method
        conn.setRequestProperty("Authorization", "Bearer ${settings.token}")
        conn.setRequestProperty("Accept", "application/vnd.github+json")
        conn.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
        conn.connectTimeout = 10_000
        conn.readTimeout = 10_000
        return conn
    }

    /** Raw text of a channel file, or an error string. HTTP 404 -> text=null, error=null (treated as "no command yet"). */
    fun fetchRaw(path: String): FetchResult {
        return try {
            val conn = open(path, "GET")
            conn.setRequestProperty("Accept", "application/vnd.github.raw+json")
            when (conn.responseCode) {
                HttpURLConnection.HTTP_OK -> {
                    val text = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8))
                        .use { it.readText() }
                    FetchResult(text, null)
                }
                HttpURLConnection.HTTP_NOT_FOUND -> FetchResult(null, null)
                else -> FetchResult(null, "HTTP ${conn.responseCode} fetching $path")
            }
        } catch (e: Exception) {
            FetchResult(null, "fetch $path failed: ${e.message}")
        }
    }

    /** Current blob SHA of a file (needed to overwrite it), or null if absent. */
    private fun fetchSha(path: String): String? {
        return try {
            val conn = open(path, "GET")
            if (conn.responseCode != HttpURLConnection.HTTP_OK) return null
            val text = BufferedReader(InputStreamReader(conn.inputStream, Charsets.UTF_8))
                .use { it.readText() }
            JSONObject(text).optString("sha", "").takeIf { it.isNotEmpty() }
        } catch (e: Exception) {
            null
        }
    }

    /** Create or overwrite a channel file. Returns null on success, else an error string. */
    fun putFile(path: String, content: String, message: String): String? {
        return try {
            val body = JSONObject()
            body.put("message", message)
            body.put(
                "content",
                Base64.encodeToString(content.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)
            )
            fetchSha(path)?.let { body.put("sha", it) }
            val conn = open(path, "PUT")
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            OutputStreamWriter(conn.outputStream, Charsets.UTF_8).use { it.write(body.toString()) }
            val code = conn.responseCode
            if (code == HttpURLConnection.HTTP_OK || code == HttpURLConnection.HTTP_CREATED) null
            else "HTTP $code writing $path"
        } catch (e: Exception) {
            "write $path failed: ${e.message}"
        }
    }

    /** Write the execution status for [commandId] back to the status file. */
    fun writeStatus(commandId: String, result: String, detail: String): String? {
        val status = JSONObject()
        status.put("last_id", commandId)
        status.put("result", result)
        status.put("detail", detail)
        status.put(
            "executed_at",
            java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ssXXX", java.util.Locale.US)
                .format(java.util.Date())
        )
        status.put("app", "Phone Controller for Android ${BuildConfig.VERSION_NAME}")
        return putFile(settings.statusPath, status.toString(2), "phone-controller: status for $commandId")
    }
}

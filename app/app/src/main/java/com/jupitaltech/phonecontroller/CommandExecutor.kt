package com.jupitaltech.phonecontroller

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri

/** Outcome of one command: what Muse reports back comes from here. */
data class ExecResult(val ok: Boolean, val detail: String)

/**
 * Carries out parsed commands. Every branch returns what it actually
 * observed (e.g. the volume level after setting it), never an assumption.
 */
class CommandExecutor(private val context: Context) {

    fun execute(command: Command, onAsyncDone: (ExecResult) -> Unit) {
        when (command) {
            is Command.Volume -> onAsyncDone(volume(command))
            is Command.Launch -> onAsyncDone(launch(command))
            is Command.Global -> onAsyncDone(global(command))
            is Command.Navigate -> onAsyncDone(navigate(command))
            is Command.Bluetooth -> bluetooth(command, onAsyncDone)
        }
    }

    private fun volume(command: Command.Volume): ExecResult {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val stream = AudioManager.STREAM_MUSIC
        val max = audio.getStreamMaxVolume(stream)
        var current = audio.getStreamVolume(stream)
        when {
            command.level != null -> {
                val target = VolumeMath.indexForPercent(command.level, max)
                audio.setStreamVolume(stream, target, 0)
            }
            command.dir == "up" -> {
                audio.setStreamVolume(stream, (current + 1).coerceAtMost(max), 0)
            }
            command.dir == "down" -> {
                audio.setStreamVolume(stream, (current - 1).coerceAtLeast(0), 0)
            }
            else -> return ExecResult(false, "volume command had neither dir nor level")
        }
        current = audio.getStreamVolume(stream)
        val pct = VolumeMath.percentForIndex(current, max)
        return ExecResult(true, "media volume now $pct% (step $current of $max)")
    }

    private fun launch(command: Command.Launch): ExecResult {
        val pkg = command.pkg ?: resolvePackage(command.app ?: "")
            ?: return ExecResult(false, "no installed app matches '${command.app}'")
        if (pkg == MAPS_PACKAGE && command.pkg == null &&
            (command.app ?: "").lowercase() in setOf("maps", "navigation", "google maps")
        ) {
            // plain Maps launch below is what "get back to navigation" needs
        }
        val intent = context.packageManager.getLaunchIntentForPackage(pkg)
            ?: return ExecResult(false, "app $pkg has no launchable screen")
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return try {
            context.startActivity(intent)
            ExecResult(true, "launched $pkg")
        } catch (e: Exception) {
            ExecResult(false, "launch of $pkg failed: ${e.message}")
        }
    }

    /** Resolve a spoken app name ("maps", "YouTube") to a package name. */
    private fun resolvePackage(name: String): String? {
        val wanted = name.trim().lowercase()
        if (wanted in setOf("maps", "navigation", "google maps", "google navigation")) {
            return MAPS_PACKAGE
        }
        val pm = context.packageManager
        val main = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = try {
            pm.queryIntentActivities(main, 0)
        } catch (e: Exception) {
            return null
        }
        // exact label match first, then substring
        var substringMatch: String? = null
        for (info in apps) {
            val label = info.loadLabel(pm).toString().lowercase()
            if (label == wanted) return info.activityInfo.packageName
            if (substringMatch == null && label.contains(wanted)) {
                substringMatch = info.activityInfo.packageName
            }
        }
        return substringMatch
    }

    private fun global(command: Command.Global): ExecResult {
        val service = PhoneAccessibilityService.instance
            ?: return ExecResult(false, "accessibility service is not enabled")
        val ok = service.doGlobalAction(command.action)
        return ExecResult(ok, "global action '${command.action}' ${if (ok) "performed" else "refused by system"}")
    }

    private fun bluetooth(command: Command.Bluetooth, onDone: (ExecResult) -> Unit) {
        val service = PhoneAccessibilityService.instance
        if (service == null) {
            onDone(ExecResult(false, "accessibility service is not enabled"))
            return
        }
        val current = service.bluetoothEnabled()
        val wantOn = when (command.state) {
            "on" -> true
            "off" -> false
            else -> !(current ?: false) // toggle
        }
        service.setBluetooth(wantOn) { ok, detail -> onDone(ExecResult(ok, detail)) }
    }

    private fun navigate(command: Command.Navigate): ExecResult {
        val uri = Uri.parse("google.navigation:q=${Uri.encode(command.to)}")
        val intent = Intent(Intent.ACTION_VIEW, uri).setPackage(MAPS_PACKAGE)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            ExecResult(true, "navigation started toward '${command.to}' in Google Maps")
        } catch (e: Exception) {
            // Fall back to a plain Maps search if the navigation intent is refused.
            try {
                val fallback = Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse("geo:0,0?q=${Uri.encode(command.to)}")
                ).setPackage(MAPS_PACKAGE)
                fallback.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(fallback)
                ExecResult(true, "opened Maps search for '${command.to}' (navigation intent refused)")
            } catch (e2: Exception) {
                ExecResult(false, "could not open Google Maps: ${e2.message}")
            }
        }
    }

    companion object {
        const val MAPS_PACKAGE = "com.google.android.apps.maps"
    }
}

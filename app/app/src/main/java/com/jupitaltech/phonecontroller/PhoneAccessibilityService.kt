package com.jupitaltech.phonecontroller

import android.accessibilityservice.AccessibilityService
import android.bluetooth.BluetoothManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * The hands of Phone Controller. Android blocks ordinary apps from
 * pressing Home/Back/Recents, opening Quick Settings, or toggling
 * Bluetooth directly, so those go through this accessibility service —
 * which Jon enables once, by hand, in Settings. The service does nothing
 * on its own: it only moves when CommandExecutor calls it in response to
 * a command from Jon's own channel.
 */
class PhoneAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        instance = this
    }

    override fun onUnbind(intent: android.content.Intent?): Boolean {
        if (instance === this) instance = null
        return super.onUnbind(intent)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Intentionally passive: no event monitoring is needed. The service
        // exists so the executor can perform global actions and tap the
        // Bluetooth tile on command.
    }

    override fun onInterrupt() {}

    fun doGlobalAction(action: String): Boolean {
        val code = when (action) {
            "home" -> GLOBAL_ACTION_HOME
            "back" -> GLOBAL_ACTION_BACK
            "recents" -> GLOBAL_ACTION_RECENTS
            "quick_settings" -> GLOBAL_ACTION_QUICK_SETTINGS
            "notifications" -> GLOBAL_ACTION_NOTIFICATIONS
            else -> return false
        }
        return performGlobalAction(code)
    }

    fun bluetoothEnabled(): Boolean? {
        return try {
            val manager = getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
            manager?.adapter?.isEnabled
        } catch (e: SecurityException) {
            null
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Open Quick Settings and tap the Bluetooth tile if it is not already
     * in the wanted state. [onDone] receives (success, observedDetail).
     * Tile layouts vary by manufacturer, so this is best-effort and the
     * reported detail always says what was actually observed afterwards.
     */
    fun setBluetooth(wantOn: Boolean, onDone: (Boolean, String) -> Unit) {
        val before = bluetoothEnabled()
        if (before == wantOn) {
            onDone(true, "bluetooth already ${if (wantOn) "on" else "off"}")
            return
        }
        if (!performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)) {
            onDone(false, "could not open Quick Settings")
            return
        }
        val handler = Handler(Looper.getMainLooper())
        handler.postDelayed({
            val tile = findBluetoothTile()
            if (tile == null) {
                performGlobalAction(GLOBAL_ACTION_BACK)
                onDone(false, "Bluetooth tile not found in Quick Settings")
                return@postDelayed
            }
            val clicked = clickNodeOrParent(tile)
            handler.postDelayed({
                performGlobalAction(GLOBAL_ACTION_BACK)
                val after = bluetoothEnabled()
                when {
                    !clicked -> onDone(false, "Bluetooth tile found but not clickable")
                    after == wantOn -> onDone(true, "bluetooth now ${if (wantOn) "on" else "off"}")
                    after == null -> onDone(
                        clicked,
                        "tile tapped; bluetooth state could not be read back"
                    )
                    else -> onDone(false, "tile tapped but bluetooth still ${if (after) "on" else "off"}")
                }
            }, 1200)
        }, 900)
    }

    private fun findBluetoothTile(): AccessibilityNodeInfo? {
        val root = rootInActiveWindow ?: return null
        val byText = root.findAccessibilityNodeInfosByText("Bluetooth")
        if (byText.isNotEmpty()) return byText[0]
        return findByDescription(root, "bluetooth")
    }

    private fun findByDescription(
        node: AccessibilityNodeInfo,
        needle: String
    ): AccessibilityNodeInfo? {
        val desc = node.contentDescription?.toString()?.lowercase()
        if (desc != null && desc.contains(needle)) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val found = findByDescription(child, needle)
            if (found != null) return found
        }
        return null
    }

    private fun clickNodeOrParent(node: AccessibilityNodeInfo): Boolean {
        var current: AccessibilityNodeInfo? = node
        var hops = 0
        while (current != null && hops < 6) {
            if (current.isClickable) {
                return current.performAction(AccessibilityNodeInfo.ACTION_CLICK)
            }
            current = current.parent
            hops++
        }
        return false
    }

    companion object {
        @Volatile
        var instance: PhoneAccessibilityService? = null
            private set

        val isEnabled: Boolean get() = instance != null
    }
}

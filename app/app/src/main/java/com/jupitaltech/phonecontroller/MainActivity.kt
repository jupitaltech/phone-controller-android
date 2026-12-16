package com.jupitaltech.phonecontroller

import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

/**
 * Phone Controller's one screen: channel settings (repo, file paths,
 * token, poll interval), accessibility + controller status, manual
 * volume test buttons, and the on-device command log. The token typed
 * here is stored only on this phone (see SettingsStore).
 */
class MainActivity : AppCompatActivity() {

    private lateinit var settings: SettingsStore
    private lateinit var statusView: TextView
    private lateinit var logView: TextView
    private lateinit var repoField: EditText
    private lateinit var commandPathField: EditText
    private lateinit var statusPathField: EditText
    private lateinit var tokenField: EditText
    private lateinit var pollField: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        settings = SettingsStore(this)
        buildUi()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
        }

        root.addView(TextView(this).apply {
            text = "Phone Controller for Android"
            textSize = 20f
        })
        root.addView(TextView(this).apply {
            text = "Hands-free control through your own private command channel. " +
                "This app only acts when a command arrives from that channel — never on its own."
            setPadding(0, dp(4), 0, dp(12))
        })

        statusView = TextView(this)
        root.addView(statusView)

        root.addView(Button(this).apply {
            text = "Open Accessibility Settings"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        })

        root.addView(sectionLabel("Command channel (private GitHub repo)"))
        repoField = field("Repository (owner/name)", settings.repo)
        root.addView(repoField)
        commandPathField = field("Command file path", settings.commandPath)
        root.addView(commandPathField)
        statusPathField = field("Status file path", settings.statusPath)
        root.addView(statusPathField)
        tokenField = field("GitHub token (stored only on this phone)", settings.token).apply {
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
        }
        root.addView(tokenField)
        pollField = field("Poll interval in seconds", settings.pollSeconds.toString()).apply {
            inputType = InputType.TYPE_CLASS_NUMBER
        }
        root.addView(pollField)

        root.addView(Button(this).apply {
            text = "Save Settings"
            setOnClickListener {
                settings.repo = repoField.text.toString()
                settings.commandPath = commandPathField.text.toString()
                settings.statusPath = statusPathField.text.toString()
                settings.token = tokenField.text.toString()
                settings.pollSeconds = pollField.text.toString().toIntOrNull()
                    ?: SettingsStore.DEFAULT_POLL_SECONDS
                LogStore.add(this@MainActivity, "settings saved")
                refreshStatus()
            }
        })

        val serviceRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_HORIZONTAL
        }
        serviceRow.addView(Button(this).apply {
            text = "Start Controller"
            setOnClickListener {
                ControllerService.start(this@MainActivity)
                LogStore.add(this@MainActivity, "start requested from main screen")
                refreshStatus()
            }
        })
        serviceRow.addView(Button(this).apply {
            text = "Stop Controller"
            setOnClickListener {
                ControllerService.stop(this@MainActivity)
                refreshStatus()
            }
        })
        root.addView(serviceRow)

        root.addView(sectionLabel("Manual test (works without the channel)"))
        val volumeRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val executor = CommandExecutor(this)
        volumeRow.addView(Button(this).apply {
            text = "Volume −"
            setOnClickListener {
                executor.execute(Command.Volume("manual-down", "down", null)) { r ->
                    LogStore.add(this@MainActivity, "manual volume down: ${r.detail}")
                    refreshStatus()
                }
            }
        })
        volumeRow.addView(Button(this).apply {
            text = "Volume +"
            setOnClickListener {
                executor.execute(Command.Volume("manual-up", "up", null)) { r ->
                    LogStore.add(this@MainActivity, "manual volume up: ${r.detail}")
                    refreshStatus()
                }
            }
        })
        root.addView(volumeRow)

        root.addView(sectionLabel("Command log"))
        logView = TextView(this).apply { textSize = 12f }
        root.addView(logView)

        setContentView(ScrollView(this).apply { addView(root) })
        refreshStatus()
    }

    private fun sectionLabel(text: String): TextView = TextView(this).apply {
        this.text = text
        textSize = 15f
        setPadding(0, dp(16), 0, dp(4))
    }

    private fun field(hintText: String, value: String): EditText = EditText(this).apply {
        hint = hintText
        setText(value)
        setSingleLine(true)
    }

    private fun refreshStatus() {
        if (!::statusView.isInitialized) return
        val a11y = PhoneAccessibilityService.isEnabled
        val configured = settings.isConfigured
        statusView.text = buildString {
            append("Accessibility service: ").append(if (a11y) "ON" else "OFF — enable it in Settings").append('\n')
            append("Channel: ").append(
                if (configured) "${settings.repo} / ${settings.commandPath}" else "not configured (token or repo missing)"
            ).append('\n')
            append("Last command id: ").append(settings.lastCommandId.ifEmpty { "(none yet)" })
        }
        logView.text = LogStore.entries(this).joinToString("\n")
            .ifEmpty { "(no commands yet)" }
    }
}

package com.projectbar.app

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.projectbar.app.data.ProjectBarStore
import com.projectbar.app.data.Tool
import com.projectbar.app.notification.ProjectBarNotifier

/** Control panel only. The calculator itself lives entirely in the notification. */
class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView
    private lateinit var permissionText: TextView
    private lateinit var toolText: TextView
    private lateinit var detailText: TextView
    private lateinit var enableButton: MaterialButton
    private lateinit var disableButton: MaterialButton

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                enableProjectBar()
            } else {
                refresh()
                showSettingsDialog(R.string.perm_denied_message, appNotificationSettings())
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.root_scroll)) { view, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        statusText = findViewById(R.id.status_text)
        permissionText = findViewById(R.id.permission_text)
        toolText = findViewById(R.id.tool_text)
        detailText = findViewById(R.id.detail_text)
        enableButton = findViewById(R.id.enable_button)
        disableButton = findViewById(R.id.disable_button)

        enableButton.setOnClickListener { onEnableClicked() }
        disableButton.setOnClickListener { disableProjectBar() }
    }

    override fun onResume() {
        super.onResume()
        refresh()
    }

    private fun onEnableClicked() {
        if (!ProjectBarNotifier.hasRuntimePermission(this)) {
            MaterialAlertDialogBuilder(this)
                .setTitle(R.string.perm_rationale_title)
                .setMessage(R.string.perm_rationale_message)
                .setPositiveButton(R.string.action_continue) { _, _ ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
                .setNegativeButton(R.string.action_cancel, null)
                .show()
            return
        }
        enableProjectBar()
    }

    private fun enableProjectBar() {
        ProjectBarNotifier.ensureChannel(this)
        when {
            !ProjectBarNotifier.areNotificationsEnabled(this) ->
                showSettingsDialog(R.string.notifications_disabled_message, appNotificationSettings())
            ProjectBarNotifier.isChannelBlocked(this) ->
                showSettingsDialog(R.string.channel_blocked_message, channelNotificationSettings())
            else -> {
                ProjectBarStore.setEnabled(this, true)
                if (!ProjectBarNotifier.post(this)) {
                    ProjectBarStore.setEnabled(this, false)
                    showSettingsDialog(R.string.notifications_disabled_message, appNotificationSettings())
                }
            }
        }
        refresh()
    }

    private fun disableProjectBar() {
        ProjectBarStore.setEnabled(this, false)
        ProjectBarStore.setActiveTool(this, Tool.NONE)
        ProjectBarNotifier.cancel(this)
        refresh()
    }

    private fun refresh() {
        val enabled = ProjectBarStore.isEnabled(this)
        val active = enabled && ProjectBarNotifier.isActive(this)

        statusText.text = when {
            active -> getString(R.string.status_enabled)
            enabled -> getString(R.string.status_enabled_missing)
            else -> getString(R.string.status_disabled)
        }

        val permissionLabel: Int
        val detail: Int?
        when {
            !ProjectBarNotifier.hasRuntimePermission(this) -> {
                permissionLabel = R.string.perm_not_granted
                detail = R.string.perm_detail_not_granted
            }
            !ProjectBarNotifier.areNotificationsEnabled(this) -> {
                permissionLabel = R.string.perm_disabled_in_settings
                detail = R.string.perm_detail_disabled
            }
            ProjectBarNotifier.isChannelBlocked(this) -> {
                permissionLabel = R.string.perm_channel_disabled
                detail = R.string.perm_detail_channel
            }
            else -> {
                permissionLabel = R.string.perm_granted
                detail = null
            }
        }
        permissionText.text = getString(R.string.permission_status, getString(permissionLabel))
        if (detail != null) {
            detailText.text = getString(detail)
            detailText.visibility = View.VISIBLE
        } else {
            detailText.visibility = View.GONE
        }

        val tool = if (active) ProjectBarStore.activeTool(this) else Tool.NONE
        toolText.text = getString(
            R.string.tool_status,
            if (tool == Tool.CALCULATOR) getString(R.string.tool_calculator) else getString(R.string.tool_none)
        )

        enableButton.text = getString(
            if (enabled && !active) R.string.action_restore else R.string.action_enable
        )
        enableButton.isEnabled = !active
        disableButton.isEnabled = enabled
    }

    private fun showSettingsDialog(messageRes: Int, intent: Intent) {
        MaterialAlertDialogBuilder(this)
            .setTitle(R.string.settings_dialog_title)
            .setMessage(messageRes)
            .setPositiveButton(R.string.action_open_settings) { _, _ ->
                runCatching { startActivity(intent) }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    private fun appNotificationSettings() =
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)

    private fun channelNotificationSettings() =
        Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            .putExtra(Settings.EXTRA_CHANNEL_ID, ProjectBarNotifier.CHANNEL_ID)
}

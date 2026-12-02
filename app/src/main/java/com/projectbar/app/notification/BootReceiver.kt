package com.projectbar.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.projectbar.app.data.ProjectBarStore

/** Restores the notification only if the user had Project Bar enabled. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> {
                if (ProjectBarStore.isEnabled(context)) {
                    ProjectBarNotifier.post(context)
                }
            }
        }
    }
}

package com.projectbar.app.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.projectbar.app.calculator.CalcKey
import com.projectbar.app.data.ProjectBarStore
import com.projectbar.app.data.Tool

/** Receives each individual notification button press, updates state, re-posts the same notification. */
class ProjectBarActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val app = context.applicationContext

        when (action) {
            ProjectBarIntents.ACTION_DISMISSED -> {
                // User swiped the notification away (possible on Android 14+). Respect it:
                // treat as disabled; the app offers a button to enable it again.
                ProjectBarStore.setEnabled(app, false)
                ProjectBarStore.setActiveTool(app, Tool.NONE)
                return
            }
            ProjectBarIntents.ACTION_TOOL_CALCULATOR -> {
                ProjectBarStore.setActiveTool(app, Tool.CALCULATOR)
            }
            else -> {
                val key = CalcKey.fromAction(action) ?: return
                ProjectBarStore.setActiveTool(app, Tool.CALCULATOR)
                val next = ProjectBarStore.loadCalculator(app).press(key)
                ProjectBarStore.saveCalculator(app, next)
            }
        }

        if (ProjectBarStore.isEnabled(app)) {
            ProjectBarNotifier.post(app)
        }
    }
}

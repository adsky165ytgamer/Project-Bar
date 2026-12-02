package com.projectbar.app.notification

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.projectbar.app.calculator.CalcKey

/** Builds explicit, immutable PendingIntents. Every control has a unique action / request code. */
object ProjectBarIntents {
    const val ACTION_TOOL_CALCULATOR = "com.projectbar.app.action.TOOL_CALCULATOR"

    // Reserved for future versions. Intentionally NOT attached to any view in Project Bar 1.
    const val ACTION_TOOL_SEARCH = "com.projectbar.app.action.TOOL_SEARCH"
    const val ACTION_TOOL_VOICE = "com.projectbar.app.action.TOOL_VOICE"

    const val ACTION_DISMISSED = "com.projectbar.app.action.DISMISSED"

    private const val REQ_TOOL_CALCULATOR = 1
    private const val REQ_DISMISSED = 2
    private const val REQ_KEY_BASE = 100

    fun toolCalculator(context: Context): PendingIntent =
        broadcast(context, ACTION_TOOL_CALCULATOR, REQ_TOOL_CALCULATOR)

    fun dismissed(context: Context): PendingIntent =
        broadcast(context, ACTION_DISMISSED, REQ_DISMISSED)

    fun key(context: Context, key: CalcKey): PendingIntent =
        broadcast(context, key.action, REQ_KEY_BASE + key.ordinal)

    private fun broadcast(context: Context, action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, ProjectBarActionReceiver::class.java)
            .setAction(action)
            .setPackage(context.packageName)
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
    }
}

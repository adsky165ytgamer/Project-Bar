package com.projectbar.app.notification

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.projectbar.app.R
import com.projectbar.app.data.ProjectBarStore

/** Creates, posts, updates and cancels the single persistent Project Bar notification. */
object ProjectBarNotifier {
    const val CHANNEL_ID = "project_bar_channel"
    const val NOTIFICATION_ID = 4101

    fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java)
        // Only create if missing: Android ignores importance changes on an existing channel
        // and we must respect whatever the user configured.
        if (manager.getNotificationChannel(CHANNEL_ID) == null) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = context.getString(R.string.channel_description)
                setShowBadge(false)
                enableVibration(false)
                enableLights(false)
                setSound(null, null)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun hasRuntimePermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun areNotificationsEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun isChannelBlocked(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        val channel = manager.getNotificationChannel(CHANNEL_ID)
        return channel != null && channel.importance == NotificationManager.IMPORTANCE_NONE
    }

    fun canPost(context: Context): Boolean =
        hasRuntimePermission(context) && areNotificationsEnabled(context) && !isChannelBlocked(context)

    fun isActive(context: Context): Boolean {
        val manager = context.getSystemService(NotificationManager::class.java)
        return manager.activeNotifications.any { it.id == NOTIFICATION_ID }
    }

    /** Posts or updates the notification (same ID every time). Returns false if it could not be shown. */
    @SuppressLint("MissingPermission")
    fun post(context: Context): Boolean {
        val app = context.applicationContext
        ensureChannel(app)
        if (!canPost(app)) return false
        return try {
            NotificationManagerCompat.from(app).notify(NOTIFICATION_ID, build(app))
            true
        } catch (e: SecurityException) {
            false
        }
    }

    fun cancel(context: Context) {
        NotificationManagerCompat.from(context.applicationContext).cancel(NOTIFICATION_ID)
    }

    private fun build(context: Context): Notification {
        val tool = ProjectBarStore.activeTool(context)
        val calc = ProjectBarStore.loadCalculator(context)
        return NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_project_bar)
            .setContentTitle(context.getString(R.string.app_name))
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(ProjectBarViews.collapsed(context, tool, calc))
            .setCustomBigContentView(ProjectBarViews.expanded(context, calc))
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setLocalOnly(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setDeleteIntent(ProjectBarIntents.dismissed(context))
            .build()
    }
}

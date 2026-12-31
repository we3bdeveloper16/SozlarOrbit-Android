package com.sozlarorbit.app

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings

/** Heads-up notification fallback when Android blocks a background overlay launch. */
object ReminderNotification {
    private const val CHANNEL_ID = "orbit_practice_fallback"
    fun show(context: Context, taskKey: String, groupId: Int, kind: String, reviewKind: String = kind): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return false
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(
            CHANNEL_ID, "Mashq eslatmalari", NotificationManager.IMPORTANCE_HIGH
        ).apply { description = "Navbatdagi So‘zlarOrbit mashqini ochish" })
        val intent = ReminderReceiver.popupIntent(context)
            .setData(android.net.Uri.parse("sozlarorbit://task/" + android.net.Uri.encode(taskKey)))
            .putExtra(PracticeOverlayActivity.EXTRA_GROUP_ID, groupId)
            .putExtra(PracticeOverlayActivity.EXTRA_REVIEW_KIND, reviewKind)
            .putExtra(PracticeOverlayActivity.EXTRA_TASK_KEY, taskKey)
        val pending = PendingIntent.getActivity(
            context, taskKey.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("So‘zlarOrbit — mashq vaqti")
            .setContentText(if (groupId > 0) "$groupId-guruh navbatda. Mashqni ochish uchun bosing." else "Takrorlash navbatda. Ochish uchun bosing.")
            .setCategory(Notification.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .setFullScreenIntent(pending, canUseFullScreen(manager, context))
            .build()
        manager.notify(taskKey.hashCode(), notification)
        return true
    }

    fun cancel(context: Context, taskKey: String) {
        context.getSystemService(NotificationManager::class.java).cancel(taskKey.hashCode())
    }

    private fun canUseFullScreen(manager: NotificationManager, context: Context): Boolean =
        Build.VERSION.SDK_INT < 34 || try { manager.canUseFullScreenIntent() } catch (_: Exception) { false }

    fun openFullScreenSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= 34) {
            try { context.startActivity(Intent(Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT)
                .setData(android.net.Uri.parse("package:${context.packageName}"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (_: Exception) { }
        }
    }
}

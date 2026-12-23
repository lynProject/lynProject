package com.example.lynproject.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.lynproject.MainActivity

/** Creates the notification channel and shows the practice reminder. */
object PracticeNotifications {

    private const val CHANNEL_ID = "practice_reminders"
    private const val NOTIFICATION_ID = 1001

    /**
     * Android 13 (API 33) and newer require the POST_NOTIFICATIONS permission at runtime.
     * Older versions allow notifications by default.
     */
    fun canPostNotifications(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * Since Android 8 every notification must belong to a channel.
     * Users can turn a channel off in the system settings. Creating it twice does nothing.
     */
    private fun createChannel(context: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Practice reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply { description = "A daily reminder to practice your songs" }
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    fun showPracticeReminder(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return // permission refused: never crash, just skip

        createChannel(context)

        // Tapping the notification opens the app.
        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_popup_reminder)
            .setContentTitle("Time to practice")
            .setContentText("You haven't logged any practice today. Even 10 minutes helps!")
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}

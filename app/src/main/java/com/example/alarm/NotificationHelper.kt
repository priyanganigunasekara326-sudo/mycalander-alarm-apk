package com.example.alarm

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.util.Log
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ReminderSound
import com.example.data.TaskEntity

object NotificationHelper {
    private const val TAG = "DayTaskNotifications"
    const val EXTRA_OPEN_TASK_ID = "extra_open_task_id"
    const val TEST_NOTIFICATION_ID = 900_999

    private val VIBRATION_PATTERN = longArrayOf(0, 250, 140, 250)

    fun createNotificationChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val audioAttributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        ReminderSound.entries.forEach { sound ->
            val soundUri = Uri.parse("android.resource://${context.packageName}/${sound.rawResId}")
            val channel = NotificationChannel(
                sound.channelId,
                context.getString(sound.channelNameRes),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(sound.channelDescRes)
                enableVibration(true)
                vibrationPattern = VIBRATION_PATTERN
                setSound(soundUri, audioAttributes)
                lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC
                setShowBadge(true)
                enableLights(true)
                lightColor = ContextCompat.getColor(context, R.color.daytask_blue_primary)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun canPostNotifications(context: Context): Boolean {
        val appEnabled = NotificationManagerCompat.from(context).areNotificationsEnabled()
        if (!appEnabled) return false
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun showTaskReminderNotification(
        context: Context,
        task: TaskEntity,
        is24HourClock: Boolean = false
    ) {
        if (!canPostNotifications(context)) {
            Log.w(TAG, "Cannot post notification: POST_NOTIFICATIONS permission not granted.")
            return
        }
        createNotificationChannels(context)

        val sound = task.sound
        val notificationId = notificationIdForTask(task.id)
        val viewTaskIntent = buildViewTaskPendingIntent(context, task.id, notificationId)
        val doneIntent = buildActionPendingIntent(context, task.id, NotificationActionReceiver.ACTION_MARK_COMPLETED, 1)
        val snooze5Intent = buildActionPendingIntent(context, task.id, NotificationActionReceiver.ACTION_SNOOZE_5, 2)
        val snooze10Intent = buildActionPendingIntent(context, task.id, NotificationActionReceiver.ACTION_SNOOZE_10, 3)
        val snooze15Intent = buildActionPendingIntent(context, task.id, NotificationActionReceiver.ACTION_SNOOZE_15, 4)

        val formattedTime = task.formattedTime(is24HourClock)
        val displayBody = task.description.ifBlank { "Scheduled for $formattedTime • Tap to view details" }

        // Expanded custom view exposes ALL 5 actions cleanly: View, Done, Snooze 5m/10m/15m
        val expandedView = RemoteViews(context.packageName, R.layout.notification_task_expanded).apply {
            setTextViewText(R.id.notif_time, formattedTime)
            setTextViewText(R.id.notif_title, task.title)
            setTextViewText(R.id.notif_desc, displayBody)
            setOnClickPendingIntent(R.id.btn_view_task, viewTaskIntent)
            setOnClickPendingIntent(R.id.btn_mark_done, doneIntent)
            setOnClickPendingIntent(R.id.btn_snooze_5, snooze5Intent)
            setOnClickPendingIntent(R.id.btn_snooze_10, snooze10Intent)
            setOnClickPendingIntent(R.id.btn_snooze_15, snooze15Intent)
        }

        val soundUri = Uri.parse("android.resource://${context.packageName}/${sound.rawResId}")

        val notification = NotificationCompat.Builder(context, sound.channelId)
            .setSmallIcon(R.drawable.ic_notification_daytask)
            .setColor(ContextCompat.getColor(context, R.color.daytask_blue_primary))
            .setContentTitle(task.title)
            .setContentText(displayBody)
            .setSubText(formattedTime)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setOnlyAlertOnce(false)
            .setSound(soundUri)
            .setVibrate(VIBRATION_PATTERN)
            .setContentIntent(viewTaskIntent)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomBigContentView(expandedView)
            // Collapsed tray quick actions (tap body opens View Task)
            .addAction(0, context.getString(R.string.action_mark_completed), doneIntent)
            .addAction(0, "Snooze 5m", snooze5Intent)
            .addAction(0, "Snooze 10m", snooze10Intent)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
        } catch (se: SecurityException) {
            Log.e(TAG, "SecurityException posting notification", se)
        }
    }

    fun showTestNotification(context: Context, soundId: String) {
        if (!canPostNotifications(context)) return
        createNotificationChannels(context)
        val sound = ReminderSound.fromId(soundId)
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            TEST_NOTIFICATION_ID,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, sound.channelId)
            .setSmallIcon(R.drawable.ic_notification_daytask)
            .setColor(ContextCompat.getColor(context, R.color.daytask_blue_primary))
            .setContentTitle("DayTask Reminder Test")
            .setContentText("Awesome! Your reminders and \"${sound.displayName}\" sound are working.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setVibrate(VIBRATION_PATTERN)
            .setContentIntent(contentPi)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(TEST_NOTIFICATION_ID, notification)
        } catch (se: SecurityException) {
            Log.e(TAG, "SecurityException posting test notification", se)
        }
    }

    fun cancelNotification(context: Context, taskId: Long) {
        if (taskId <= 0L) return
        NotificationManagerCompat.from(context).cancel(notificationIdForTask(taskId))
    }

    private fun buildViewTaskPendingIntent(
        context: Context,
        taskId: Long,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_TASK_ID, taskId)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildActionPendingIntent(
        context: Context,
        taskId: Long,
        action: String,
        salt: Int
    ): PendingIntent {
        val intent = Intent(context, NotificationActionReceiver::class.java).apply {
            this.action = action
            putExtra(AlarmScheduler.EXTRA_TASK_ID, taskId)
        }
        val reqCode = ((taskId.toInt() and 0x03FFFFFF) * 10 + salt).coerceAtLeast(1)
        return PendingIntent.getBroadcast(
            context,
            reqCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun notificationIdForTask(taskId: Long): Int =
        ((taskId xor (taskId ushr 32)).toInt() and 0x0FFFFFFF).coerceAtLeast(1)
}

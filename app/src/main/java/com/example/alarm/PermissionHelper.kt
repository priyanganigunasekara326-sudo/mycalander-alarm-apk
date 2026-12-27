package com.example.alarm

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat

data class PermissionStatusSnapshot(
    val notificationsGranted: Boolean,
    val exactAlarmsGranted: Boolean,
    val batteryUnrestricted: Boolean,
    val needsExactAlarmPermission: Boolean
) {
    val allCoreGranted: Boolean
        get() = notificationsGranted && exactAlarmsGranted

    val allRecommendedGranted: Boolean
        get() = notificationsGranted && exactAlarmsGranted && batteryUnrestricted
}

object PermissionHelper {
    fun getStatus(context: Context): PermissionStatusSnapshot {
        val notifGranted = NotificationHelper.canPostNotifications(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
        val needsExact = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
        val exactGranted = if (needsExact) {
            alarmManager?.canScheduleExactAlarms() == true
        } else {
            true
        }
        val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batteryUnrestricted = powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true

        return PermissionStatusSnapshot(
            notificationsGranted = notifGranted,
            exactAlarmsGranted = exactGranted,
            batteryUnrestricted = batteryUnrestricted,
            needsExactAlarmPermission = needsExact
        )
    }

    fun areSystemNotificationsEnabled(context: Context): Boolean =
        NotificationManagerCompat.from(context).areNotificationsEnabled()

    fun openNotificationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSafely(context, intent, fallbackAppDetailsIntent(context))
    }

    fun openExactAlarmSettings(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            startSafely(context, intent, fallbackAppDetailsIntent(context))
        } else {
            openAppDetailsSettings(context)
        }
    }

    fun openBatteryOptimizationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSafely(context, intent, fallbackAppDetailsIntent(context))
    }

    fun openAppDetailsSettings(context: Context) {
        startSafely(context, fallbackAppDetailsIntent(context), null)
    }

    private fun fallbackAppDetailsIntent(context: Context): Intent =
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    private fun startSafely(context: Context, primary: Intent, fallback: Intent?) {
        try {
            context.startActivity(primary)
        } catch (_: Exception) {
            if (fallback != null) {
                try {
                    context.startActivity(fallback)
                } catch (_: Exception) {
                    // Ignore if no settings activity exists
                }
            }
        }
    }
}

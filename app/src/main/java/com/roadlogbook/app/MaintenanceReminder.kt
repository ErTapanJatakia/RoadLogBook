package com.roadlogbook.app

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import java.time.LocalDate
import java.util.TimeZone

/** Device-local daily reminders; inexact alarms avoid special exact-alarm access. */
object MaintenanceReminderScheduler {
    private const val REQUEST_CODE = 7301
    private const val CHANNEL_ID = "maintenance_reminders"

    fun cancelNotification(context: Context, maintenanceId: Long) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancel(maintenanceId.toInt())
    }

    fun cancelAllNotifications(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.cancelAll()
    }

    fun schedule(context: Context) {
        val database = RoadDatabase(context)
        val hasActiveSchedules = try {
            database.maintenanceEntries().isNotEmpty()
        } finally {
            database.close()
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pending = PendingIntent.getBroadcast(
            context, REQUEST_CODE, Intent(context, MaintenanceReminderReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        if (!hasActiveSchedules) {
            // Do not wake the device every day when there is nothing to remind about.
            alarmManager.cancel(pending)
            pending.cancel()
            return
        }

        createChannel(context)
        val next = ReminderTiming.nextDailyReminderMillis(System.currentTimeMillis(), TimeZone.getDefault())
        // Re-arm after each delivery so the reminder remains at local 09:00 across DST changes.
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pending)
    }

    private fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(NotificationChannel(
                CHANNEL_ID, context.getString(R.string.notification_channel), NotificationManager.IMPORTANCE_DEFAULT
            ).apply { description = context.getString(R.string.notification_description) })
        }
    }

    internal fun notifyDueItems(context: Context) {
        if (Build.VERSION.SDK_INT >= 33 &&
            context.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return
        val db = RoadDatabase(context)
        try {
            val vehicle = db.vehicle()
            val records = db.records()
            val currentOdometer = maxOf(vehicle?.getOrNull(2)?.toLongOrNull() ?: 0L, records.maxOfOrNull { it.odometer } ?: 0L)
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            db.maintenanceEntries().forEach { entry ->
                val rule = runCatching {
                    MaintenanceRule(entry.title, LocalDate.parse(entry.lastCompletedDate), entry.lastCompletedOdometerKm, entry.intervalDays, entry.intervalKm)
                }.getOrNull() ?: return@forEach
                val assessment = runCatching { MaintenanceSchedule.assess(rule, LocalDate.now(), currentOdometer) }.getOrNull() ?: return@forEach
                if (assessment.status != MaintenanceStatus.UPCOMING) {
                    val openAppIntent = PendingIntent.getActivity(
                        context,
                        entry.id.toInt(),
                        Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                        },
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                    )
                    val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Notification.Builder(context, CHANNEL_ID) else Notification.Builder(context)
                    val notification = builder.setSmallIcon(android.R.drawable.ic_dialog_info)
                        .setContentTitle(context.getString(if (assessment.status == MaintenanceStatus.OVERDUE) R.string.notification_overdue else R.string.notification_due, entry.title))
                        .setContentText(context.getString(R.string.notification_body))
                        .setContentIntent(openAppIntent)
                        .setAutoCancel(true)
                        .build()
                    manager.notify(entry.id.toInt(), notification)
                }
            }
        } finally { db.close() }
    }
}

class MaintenanceReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        MaintenanceReminderScheduler.notifyDueItems(context)
        MaintenanceReminderScheduler.schedule(context)
    }
}

class MaintenanceBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        MaintenanceReminderScheduler.schedule(context)
    }
}

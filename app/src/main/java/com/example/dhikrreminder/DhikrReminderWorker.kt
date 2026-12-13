package com.example.dhikrreminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class DhikrReminderWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val repo = DhikrRepository(applicationContext)
        val (dhikr, _) = repo.consumeNextDhikr()

        if (dhikr != null) {
            showNotification(applicationContext, dhikr)
        }
        return Result.success()
    }

    companion object {
        private const val WORK_NAME = "dhikr_periodic_reminder"
        const val CHANNEL_ID = "dhikr_reminder_channel"

        fun showNotification(context: Context, dhikr: DhikrItem) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "تذكير الأذكار",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "إشعارات دورية للتذكير بالأذكار والآيات"
                }
                manager.createNotificationChannel(channel)
            }

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                dhikr.id,
                openIntent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_popup_reminder)
                .setContentTitle("${dhikr.category} (#${dhikr.id})")
                .setContentText(dhikr.text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(dhikr.text))
                .setContentIntent(pendingIntent)
                .setAutoCancel(true)
                .build()

            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                NotificationManagerCompat.from(context).notify(dhikr.id, notification)
            }
        }

        fun schedule(context: Context, interval: RepeatInterval) {
            val request = PeriodicWorkRequestBuilder<DhikrReminderWorker>(
                interval.hours,
                TimeUnit.HOURS
            ).build()

            WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request
            )
        }
    }
}

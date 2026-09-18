package com.coban.app.work

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.room.Room
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.coban.app.data.local.AppDatabase
import com.coban.app.data.repository.FocusSessionRepositoryImpl
import java.time.LocalDate
import java.time.ZoneId

class DailyReminderWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val db = Room.databaseBuilder(applicationContext, AppDatabase::class.java, "coban.db")
            .fallbackToDestructiveMigration(true)
            .build()
        try {
            val repository = FocusSessionRepositoryImpl(db.focusSessionDao())
            val startOfDay = LocalDate.now(ZoneId.systemDefault())
                .atStartOfDay(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
            if (!repository.hasSessionSince(startOfDay)) {
                notifyReminder()
            }
        } finally {
            db.close()
        }
        return Result.success()
    }

    private fun notifyReminder() {
        if (ActivityCompat.checkSelfPermission(applicationContext, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val channel = NotificationChannel(CHANNEL_ID, "Hatırlatmalar", NotificationManager.IMPORTANCE_DEFAULT)
        applicationContext.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        val notification = NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setContentTitle("Sürün seni bekliyor")
            .setContentText("Bugün henüz otlağa çıkmadın 🐑 Birkaç dakikanı ayır.")
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(applicationContext).notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val WORK_NAME = "daily_reminder"
        private const val CHANNEL_ID = "reminders"
        private const val NOTIFICATION_ID = 2001
    }
}

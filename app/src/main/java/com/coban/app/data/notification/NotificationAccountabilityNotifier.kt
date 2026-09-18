package com.coban.app.data.notification

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.coban.app.domain.notification.AccountabilityNotifier
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

// Şimdilik yerel bir hatırlatma bildirimi gönderir; Adım 6'da FCM ile gerçek bir
// hesap verebilirlik kişisine iletilecek şekilde genişletilecek.
class NotificationAccountabilityNotifier @Inject constructor(
    @ApplicationContext private val context: Context
) : AccountabilityNotifier {

    override suspend fun notifySessionBroken(sessionId: Long) {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS)
            != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        ensureChannel()
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setContentTitle("Taahhüdün bozuldu")
            .setContentText("Ağıl Modu oturumu erken bitirildi. Sürünü tekrar topla 🐑")
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        NotificationManagerCompat.from(context).notify(sessionId.toInt(), notification)
    }

    private fun ensureChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, "Hesap Verebilirlik", NotificationManager.IMPORTANCE_HIGH
        )
        context.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    companion object {
        private const val CHANNEL_ID = "accountability"
    }
}

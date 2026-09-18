package com.coban.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.coban.app.domain.model.FocusSession
import com.coban.app.domain.repository.FocusSessionRepository
import com.coban.app.domain.usecase.BreakFocusSessionUseCase
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.max

@AndroidEntryPoint
class FocusSessionService : Service() {

    @Inject
    lateinit var repository: FocusSessionRepository

    @Inject
    lateinit var breakFocusSessionUseCase: BreakFocusSessionUseCase

    private val job = Job()
    private val scope = CoroutineScope(Dispatchers.Default + job)
    private var currentSession: FocusSession? = null
    private var lastEventCheckMillis = System.currentTimeMillis()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification("Sürü otlaklarda…"))
        observeSession()
        runTicker()
        return START_NOT_STICKY
    }

    private fun observeSession() {
        scope.launch {
            repository.observeActiveSession().collect { session ->
                currentSession = session
                if (session == null) {
                    stopSelf()
                } else {
                    updateNotification(session)
                }
            }
        }
    }

    private fun runTicker() {
        scope.launch {
            lastEventCheckMillis = System.currentTimeMillis()
            while (isActive) {
                delay(TICK_INTERVAL_MS)
                val session = currentSession ?: continue
                checkForBreak(session)
                checkForCompletion(session)
            }
        }
    }

    private suspend fun checkForCompletion(session: FocusSession) {
        val elapsedMinutes = (System.currentTimeMillis() - session.startTime.toEpochMilli()) / 60000
        if (elapsedMinutes >= session.plannedDurationMinutes) {
            repository.completeSession(session.id)
        }
    }

    private suspend fun checkForBreak(session: FocusSession) {
        // Ağıl Modu'nda ayrılmayı Accessibility Service zaten engelliyor; burada otomatik bozmuyoruz.
        if (session.isDeepFocus) return

        val now = System.currentTimeMillis()
        val usageStatsManager = getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        val events = usageStatsManager.queryEvents(lastEventCheckMillis, now)
        lastEventCheckMillis = now
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND && event.packageName != packageName) {
                breakFocusSessionUseCase(session.id, event.packageName, session.isDeepFocus)
                return
            }
        }
    }

    private fun updateNotification(session: FocusSession) {
        val elapsedMinutes = (System.currentTimeMillis() - session.startTime.toEpochMilli()) / 60000
        val remainingMinutes = max(0L, session.plannedDurationMinutes - elapsedMinutes)
        val manager = getSystemService(NotificationManager::class.java)
        manager.notify(NOTIFICATION_ID, buildNotification("Sürü otlaklarda — $remainingMinutes dk kaldı"))
    }

    private fun buildNotification(text: String): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Çoban")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .build()

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID, "Odaklanma Oturumu", NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    override fun onDestroy() {
        job.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "focus_session"
        private const val NOTIFICATION_ID = 1001
        private const val TICK_INTERVAL_MS = 15_000L
    }
}

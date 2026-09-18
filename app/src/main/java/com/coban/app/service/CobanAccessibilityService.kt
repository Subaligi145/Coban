package com.coban.app.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.view.accessibility.AccessibilityEvent
import com.coban.app.domain.model.FocusSession
import com.coban.app.domain.repository.FocusSessionRepository
import com.coban.app.domain.repository.RiskyAppsRepository
import com.coban.app.ui.deepfocus.DeepFocusLockActivity
import com.coban.app.ui.wolf.WolfWarningActivity
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class CobanAccessibilityService : AccessibilityService() {

    @Inject
    lateinit var riskyAppsRepository: RiskyAppsRepository

    @Inject
    lateinit var focusSessionRepository: FocusSessionRepository

    private val job = Job()
    private val scope = CoroutineScope(Dispatchers.Default + job)
    private var riskyPackages: Set<String> = emptySet()
    private var activeSession: FocusSession? = null
    private var lastWarnedPackage: String? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        scope.launch {
            riskyAppsRepository.observeRiskyPackages().collect { riskyPackages = it }
        }
        scope.launch {
            focusSessionRepository.observeActiveSession().collect {
                activeSession = it
                lastWarnedPackage = null
            }
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val eventPackageName = event.packageName?.toString() ?: return

        if (eventPackageName == packageName) {
            lastWarnedPackage = null
            return
        }
        if (eventPackageName == lastWarnedPackage) return

        val session = activeSession
        if (session != null && session.isDeepFocus) {
            lastWarnedPackage = eventPackageName
            showDeepFocusLock(session.id)
            return
        }

        if (eventPackageName in riskyPackages) {
            lastWarnedPackage = eventPackageName
            showWolfWarning(eventPackageName)
        } else {
            lastWarnedPackage = null
        }
    }

    private fun showWolfWarning(targetPackageName: String) {
        val intent = Intent(this, WolfWarningActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(WolfWarningActivity.EXTRA_PACKAGE_NAME, targetPackageName)
        }
        startActivity(intent)
    }

    private fun showDeepFocusLock(sessionId: Long) {
        val intent = Intent(this, DeepFocusLockActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            putExtra(DeepFocusLockActivity.EXTRA_SESSION_ID, sessionId)
        }
        startActivity(intent)
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        job.cancel()
        super.onDestroy()
    }
}

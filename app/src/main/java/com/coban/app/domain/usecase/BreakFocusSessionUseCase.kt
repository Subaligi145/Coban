package com.coban.app.domain.usecase

import com.coban.app.domain.notification.AccountabilityNotifier
import com.coban.app.domain.repository.FocusSessionRepository
import javax.inject.Inject

class BreakFocusSessionUseCase @Inject constructor(
    private val sessionRepository: FocusSessionRepository,
    private val accountabilityNotifier: AccountabilityNotifier
) {
    suspend operator fun invoke(sessionId: Long, brokenByPackage: String, isDeepFocus: Boolean) {
        sessionRepository.breakSession(sessionId, brokenByPackage)
        if (isDeepFocus) {
            accountabilityNotifier.notifySessionBroken(sessionId)
        }
    }
}

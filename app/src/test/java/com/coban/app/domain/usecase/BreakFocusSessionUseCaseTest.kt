package com.coban.app.domain.usecase

import com.coban.app.domain.notification.AccountabilityNotifier
import com.coban.app.domain.repository.FocusSessionRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Test

class BreakFocusSessionUseCaseTest {

    private val sessionRepository = mockk<FocusSessionRepository>(relaxed = true)
    private val accountabilityNotifier = mockk<AccountabilityNotifier>(relaxed = true)
    private val useCase = BreakFocusSessionUseCase(sessionRepository, accountabilityNotifier)

    @Test
    fun `always marks the session as broken`() = runTest {
        useCase(sessionId = 1L, brokenByPackage = "com.instagram.android", isDeepFocus = false)

        coVerify { sessionRepository.breakSession(1L, "com.instagram.android") }
    }

    @Test
    fun `notifies accountability contact only for deep focus sessions`() = runTest {
        useCase(sessionId = 1L, brokenByPackage = "com.instagram.android", isDeepFocus = true)

        coVerify { accountabilityNotifier.notifySessionBroken(1L) }
    }

    @Test
    fun `does not notify for a regular session`() = runTest {
        useCase(sessionId = 2L, brokenByPackage = "com.instagram.android", isDeepFocus = false)

        coVerify(exactly = 0) { accountabilityNotifier.notifySessionBroken(any()) }
    }
}

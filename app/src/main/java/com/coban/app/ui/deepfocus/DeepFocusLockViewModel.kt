package com.coban.app.ui.deepfocus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coban.app.domain.repository.FocusSessionRepository
import com.coban.app.domain.usecase.BreakFocusSessionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.max

@HiltViewModel
class DeepFocusLockViewModel @Inject constructor(
    private val breakFocusSessionUseCase: BreakFocusSessionUseCase,
    focusSessionRepository: FocusSessionRepository
) : ViewModel() {

    private val ticker = flow {
        while (true) {
            emit(Unit)
            delay(1000)
        }
    }

    // Oturum tamamlanır ya da bozulursa (bkz. FocusSessionService) observeActiveSession null
    // döner; bu ekran o ana kadar geri kalan süreyi saymak, o andan itibaren de kendini
    // otomatik kapatmak için aynı akışı kullanır.
    private val activeSession = combine(focusSessionRepository.observeActiveSession(), ticker) { session, _ -> session }

    val remainingSeconds: StateFlow<Long?> = activeSession
        .map { session ->
            session?.let {
                val elapsedSeconds = (System.currentTimeMillis() - it.startTime.toEpochMilli()) / 1000
                max(0L, it.plannedDurationMinutes * 60L - elapsedSeconds)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val totalSeconds: StateFlow<Long?> = focusSessionRepository.observeActiveSession()
        .map { session -> session?.plannedDurationMinutes?.times(60L) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val sessionEnded: StateFlow<Boolean> = activeSession
        .map { it == null }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    fun breakPledge(sessionId: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            breakFocusSessionUseCase(sessionId, brokenByPackage = "manual_abandon", isDeepFocus = true)
            onDone()
        }
    }
}

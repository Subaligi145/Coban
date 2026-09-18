package com.coban.app.ui.session

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coban.app.domain.model.FocusSession
import com.coban.app.domain.model.Thought
import com.coban.app.domain.model.ThoughtCategory
import com.coban.app.domain.repository.CommitmentRepository
import com.coban.app.domain.repository.FocusSessionRepository
import com.coban.app.domain.repository.MindMapRepository
import com.coban.app.domain.repository.ThoughtRepository
import com.coban.app.domain.usecase.BreakFocusSessionUseCase
import com.coban.app.service.FocusSessionService
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SessionUiState(
    val activeSession: FocusSession? = null,
    val completedCount: Int = 0
)

@HiltViewModel
class SessionViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: FocusSessionRepository,
    private val commitmentRepository: CommitmentRepository,
    private val thoughtRepository: ThoughtRepository,
    private val mindMapRepository: MindMapRepository,
    private val breakFocusSessionUseCase: BreakFocusSessionUseCase
) : ViewModel() {

    val uiState = combine(
        repository.observeActiveSession(),
        repository.observeCompletedCount()
    ) { activeSession, completedCount ->
        SessionUiState(activeSession, completedCount)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), SessionUiState())

    val activePledge: StateFlow<String?> = combine(
        repository.observeActiveSession(),
        commitmentRepository.observePledgesBySessionId()
    ) { session, pledges -> session?.let { pledges[it.id] } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val thoughts: StateFlow<List<Thought>> = thoughtRepository.observeThoughts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addThought(text: String, category: ThoughtCategory) {
        if (text.isBlank()) return
        viewModelScope.launch {
            thoughtRepository.addThought(text.trim(), category)
            mindMapRepository.registerOccurrence(category)
        }
    }

    fun removeThought(id: Long) {
        viewModelScope.launch { thoughtRepository.removeThought(id) }
    }

    /** Bir düşünce sürüde koyun olarak fark edildiğinde (dokunulduğunda) zihin haritasındaki payını büyütür. */
    fun onThoughtObserved(thought: Thought) {
        viewModelScope.launch { mindMapRepository.registerOccurrence(thought.category) }
    }

    fun startSession(durationMinutes: Int, isDeepFocus: Boolean, pledgeText: String) {
        viewModelScope.launch {
            val sessionId = repository.startSession(durationMinutes, isDeepFocus)
            if (isDeepFocus && pledgeText.isNotBlank()) {
                commitmentRepository.savePledge(sessionId, pledgeText)
            }
            context.startForegroundService(Intent(context, FocusSessionService::class.java))
        }
    }

    fun cancelSession() {
        val session = uiState.value.activeSession ?: return
        viewModelScope.launch {
            breakFocusSessionUseCase(session.id, "manual_cancel", session.isDeepFocus)
        }
    }

    fun updatePledge(text: String) {
        val session = uiState.value.activeSession ?: return
        viewModelScope.launch { commitmentRepository.savePledge(session.id, text) }
    }
}

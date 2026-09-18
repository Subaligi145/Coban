package com.coban.app.ui.history

import android.content.Context
import android.content.pm.PackageManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coban.app.domain.model.FocusSession
import com.coban.app.domain.repository.CommitmentRepository
import com.coban.app.domain.repository.FocusSessionRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

data class HistoryItem(
    val session: FocusSession,
    val pledgeText: String?,
    val brokenByAppName: String?
)

@HiltViewModel
class HistoryViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    focusSessionRepository: FocusSessionRepository,
    commitmentRepository: CommitmentRepository
) : ViewModel() {

    val items: StateFlow<List<HistoryItem>> = combine(
        focusSessionRepository.observeHistory(),
        commitmentRepository.observePledgesBySessionId()
    ) { sessions, pledges ->
        sessions.map { session ->
            HistoryItem(
                session = session,
                pledgeText = pledges[session.id],
                brokenByAppName = session.brokenByPackage?.let(::resolveAppName)
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private fun resolveAppName(packageName: String): String =
        try {
            val packageManager = context.packageManager
            packageManager.getApplicationInfo(packageName, 0).loadLabel(packageManager).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            packageName
        }
}

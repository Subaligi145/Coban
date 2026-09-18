package com.coban.app.ui.deepfocus

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coban.app.domain.usecase.BreakFocusSessionUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DeepFocusLockViewModel @Inject constructor(
    private val breakFocusSessionUseCase: BreakFocusSessionUseCase
) : ViewModel() {

    fun breakPledge(sessionId: Long, onDone: () -> Unit) {
        viewModelScope.launch {
            breakFocusSessionUseCase(sessionId, brokenByPackage = "manual_abandon", isDeepFocus = true)
            onDone()
        }
    }
}

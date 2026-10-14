package com.coban.app.ui.mindmap

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coban.app.domain.model.MindMapRegion
import com.coban.app.domain.model.ThoughtCategory
import com.coban.app.domain.repository.MindMapRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class MindMapViewModel @Inject constructor(
    private val repository: MindMapRepository
) : ViewModel() {

    val regions: StateFlow<List<MindMapRegion>> = repository.observeRegions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun grow(category: ThoughtCategory) {
        viewModelScope.launch { repository.growManually(category, MindMapRegion.MANUAL_STEP) }
    }

    fun shrink(category: ThoughtCategory) {
        viewModelScope.launch { repository.growManually(category, -MindMapRegion.MANUAL_STEP) }
    }

    fun move(category: ThoughtCategory, x: Float, y: Float) {
        viewModelScope.launch { repository.setPosition(category, x, y) }
    }

    fun resetToDefault(category: ThoughtCategory) {
        viewModelScope.launch { repository.resetToDefault(category) }
    }
}

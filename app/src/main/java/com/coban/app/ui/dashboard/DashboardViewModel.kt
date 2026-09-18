package com.coban.app.ui.dashboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coban.app.domain.model.AppUsageStat
import com.coban.app.domain.repository.RiskyAppsRepository
import com.coban.app.domain.repository.UsageStatsRepository
import com.coban.app.domain.usecase.GetRecentUsageUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

sealed interface DashboardUiState {
    data object PermissionRequired : DashboardUiState
    data object Loading : DashboardUiState
    data class Loaded(val stats: List<AppUsageStat>) : DashboardUiState
}

@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val usageStatsRepository: UsageStatsRepository,
    private val riskyAppsRepository: RiskyAppsRepository,
    private val getRecentUsage: GetRecentUsageUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<DashboardUiState>(DashboardUiState.Loading)
    val uiState: StateFlow<DashboardUiState> = _uiState.asStateFlow()

    val riskyPackages: StateFlow<Set<String>> = riskyAppsRepository.observeRiskyPackages()
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptySet())

    fun refresh() {
        if (!usageStatsRepository.hasUsageAccess()) {
            _uiState.value = DashboardUiState.PermissionRequired
            return
        }
        _uiState.value = DashboardUiState.Loading
        viewModelScope.launch {
            _uiState.value = DashboardUiState.Loaded(getRecentUsage(days = 7))
        }
    }

    fun toggleRisky(packageName: String, isRisky: Boolean) {
        viewModelScope.launch { riskyAppsRepository.setRisky(packageName, isRisky) }
    }
}

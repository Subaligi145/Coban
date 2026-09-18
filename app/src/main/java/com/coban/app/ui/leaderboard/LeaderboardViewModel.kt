package com.coban.app.ui.leaderboard

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coban.app.domain.model.LeaderboardEntry
import com.coban.app.domain.model.Neighborhood
import com.coban.app.domain.model.Server
import com.coban.app.domain.repository.AuthRepository
import com.coban.app.domain.repository.LeaderboardRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class LeaderboardViewModel @Inject constructor(
    private val repository: LeaderboardRepository,
    private val authRepository: AuthRepository
) : ViewModel() {

    val currentUserId: String?
        get() = authRepository.currentUser?.uid

    val servers: StateFlow<List<Server>> = repository.observeServers()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedServerId = MutableStateFlow<String?>(null)
    val selectedServerId: StateFlow<String?> = _selectedServerId.asStateFlow()

    val neighborhoods: StateFlow<List<Neighborhood>> = _selectedServerId
        .filterNotNull()
        .flatMapLatest { repository.observeNeighborhoods(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val entries: StateFlow<List<LeaderboardEntry>> = _selectedServerId
        .filterNotNull()
        .flatMapLatest { repository.observeLeaderboard(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // "Total" dışında: bu sunucuda kaç kişi hangi konu için odaklandığını gösteren kırılım.
    val focusTopicCounts: StateFlow<Map<String, Int>> = entries
        .map { list ->
            list.mapNotNull { it.focusTopic }
                .groupingBy { it }
                .eachCount()
                .toList()
                .sortedByDescending { it.second }
                .toMap()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    private val _focusTopicError = MutableStateFlow<String?>(null)
    val focusTopicError: StateFlow<String?> = _focusTopicError.asStateFlow()

    init {
        viewModelScope.launch {
            servers.collect { list ->
                if (_selectedServerId.value == null && list.isNotEmpty()) {
                    _selectedServerId.value = list.first().id
                }
            }
        }
    }

    private val _locationPermissionGranted = MutableStateFlow(false)
    val locationPermissionGranted: StateFlow<Boolean> = _locationPermissionGranted.asStateFlow()

    fun selectServer(serverId: String) {
        _selectedServerId.value = serverId
    }

    fun onLocationPermissionResult(granted: Boolean) {
        _locationPermissionGranted.value = granted
        if (granted) {
            viewModelScope.launch {
                repository.syncCurrentUserLocation()
            }
        }
    }

    fun signOut() {
        authRepository.signOut()
    }

    fun setFocusTopic(topic: String) {
        viewModelScope.launch {
            val accepted = repository.setFocusTopic(topic)
            _focusTopicError.value = if (accepted) null else "Bu başlık uygun değil, başka bir tane dene."
        }
    }

    fun dismissFocusTopicError() {
        _focusTopicError.value = null
    }
}

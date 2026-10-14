package com.coban.app.ui.sofra

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coban.app.data.network.CampusNetworkChecker
import com.coban.app.data.sensor.PhoneDownDetector
import com.coban.app.domain.model.CampusNetworkStatus
import com.coban.app.domain.model.SofraMode
import com.coban.app.domain.model.SofraRoom
import com.coban.app.domain.model.SofraRules
import com.coban.app.domain.model.SofraStatus
import com.coban.app.domain.model.StudentStatus
import com.coban.app.domain.repository.AuthRepository
import com.coban.app.domain.repository.SofraRepository
import com.coban.app.domain.repository.StudentVerificationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject

private const val KEY_ROOM_CODE = "sofra_room_code"

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class SofraViewModel @Inject constructor(
    private val repository: SofraRepository,
    private val authRepository: AuthRepository,
    private val phoneDownDetector: PhoneDownDetector,
    private val studentVerificationRepository: StudentVerificationRepository,
    private val campusNetworkChecker: CampusNetworkChecker,
    private val savedStateHandle: SavedStateHandle
) : ViewModel() {

    val currentUserId: String?
        get() = authRepository.currentUser?.uid

    val sensorAvailable: Boolean
        get() = phoneDownDetector.isAvailable

    val roomCode: StateFlow<String?> = savedStateHandle.getStateFlow(KEY_ROOM_CODE, null)

    val room: StateFlow<SofraRoom?> = roomCode
        .flatMapLatest { code -> code?.let(repository::observeRoom) ?: flowOf(null) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _faceDown = MutableStateFlow(false)
    val faceDown: StateFlow<Boolean> = _faceDown.asStateFlow()

    private val _now = MutableStateFlow(System.currentTimeMillis())
    val now: StateFlow<Long> = _now.asStateFlow()

    private val _busy = MutableStateFlow(false)
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _studentStatus = MutableStateFlow<StudentStatus?>(null)
    val studentStatus: StateFlow<StudentStatus?> = _studentStatus.asStateFlow()

    private val _campusNetwork = MutableStateFlow<CampusNetworkStatus?>(null)
    val campusNetwork: StateFlow<CampusNetworkStatus?> = _campusNetwork.asStateFlow()

    // Doğrulama bağlantısının gönderildiği adres; kullanıcıya "gelen kutunu kontrol et" demek için.
    private val _verificationSentTo = MutableStateFlow<String?>(null)
    val verificationSentTo: StateFlow<String?> = _verificationSentTo.asStateFlow()

    private var sensorJob: Job? = null
    private var startCountdownJob: Job? = null

    init {
        refreshStudentStatus()
        viewModelScope.launch {
            while (isActive) {
                _now.value = System.currentTimeMillis()
                room.value?.let { current ->
                    if (SofraRules.shouldFinish(current, _now.value)) runCatching { repository.finishSession(current.code) }
                }
                delay(1_000)
            }
        }
        viewModelScope.launch {
            room.collect { current -> onRoomChanged(current) }
        }
    }

    fun createRoom(mode: SofraMode, stake: String, targetMinutes: Int, campusOnly: Boolean) = runBusy {
        if (campusOnly) {
            campusRequirementError()?.let {
                _error.value = it
                return@runBusy
            }
        }
        repository.createRoom(mode, stake, targetMinutes, campusOnly)
            .onSuccess { savedStateHandle[KEY_ROOM_CODE] = it }
            .onFailure { _error.value = it.message ?: "Sofra kurulamadı" }
    }

    fun joinRoom(rawCode: String) = runBusy {
        val code = SofraRules.normalizeCode(rawCode)
        if (code.length != SofraRules.CODE_LENGTH) {
            _error.value = "Kod ${SofraRules.CODE_LENGTH} karakter olmalı"
            return@runBusy
        }
        val campusOnly = runCatching { repository.isCampusOnly(code) }.getOrElse {
            _error.value = "Bağlantı hatası, tekrar dene"
            return@runBusy
        }
        if (campusOnly == null) {
            _error.value = "Bu kodla bir sofra bulunamadı"
            return@runBusy
        }
        if (campusOnly) {
            campusRequirementError()?.let {
                _error.value = "Bu bir kampüs sofrası. $it"
                return@runBusy
            }
        }
        repository.joinRoom(code)
            .onSuccess { savedStateHandle[KEY_ROOM_CODE] = code }
            .onFailure { _error.value = it.message ?: "Sofraya katılınamadı" }
    }

    fun leaveRoom() {
        val code = roomCode.value ?: return
        savedStateHandle[KEY_ROOM_CODE] = null
        viewModelScope.launch { runCatching { repository.leaveRoom(code) } }
    }

    // Aktif oturumda başka bir uygulamaya geçmek de telefonu kaldırmak sayılır.
    fun onAppBackgrounded() {
        val current = room.value ?: return
        if (current.status == SofraStatus.Active) {
            viewModelScope.launch { runCatching { repository.reportLift(current.code) } }
        }
    }

    fun refreshStudentStatus() {
        viewModelScope.launch {
            studentVerificationRepository.refresh()
                .onSuccess { _studentStatus.value = it }
                .onFailure { _error.value = it.message }
        }
    }

    fun sendStudentVerification(schoolEmail: String) = runBusy {
        studentVerificationRepository.sendVerification(schoolEmail)
            .onSuccess { _verificationSentTo.value = schoolEmail.trim().lowercase() }
            .onFailure { _error.value = it.message ?: "Doğrulama e-postası gönderilemedi" }
    }

    fun checkCampusNetwork() {
        viewModelScope.launch { _campusNetwork.value = campusNetworkChecker.check() }
    }

    // Kampüs sofrası şartlarından biri eksikse kullanıcıya gösterilecek mesaj; hepsi tamamsa null.
    private suspend fun campusRequirementError(): String? {
        val student = studentVerificationRepository.refresh().getOrElse { return it.message }
        _studentStatus.value = student
        if (!student.isVerifiedStudent) return "Önce okul e-postanı (.edu.tr) doğrula."
        val network = campusNetworkChecker.check()
        _campusNetwork.value = network
        return network.takeIf { it != CampusNetworkStatus.OnEduroam }?.message
    }

    fun dismissError() {
        _error.value = null
    }

    private fun onRoomChanged(current: SofraRoom?) {
        if (current == null) {
            stopSensor()
            // Kod kaydedilmiş ama oda artık yok: ev sahibi sofrayı dağıtmış.
            if (roomCode.value != null && !_busy.value) {
                savedStateHandle[KEY_ROOM_CODE] = null
                _error.value = "Sofra dağıtıldı"
            }
            return
        }
        if (current.status == SofraStatus.Finished) stopSensor() else startSensor(current.code)

        val isHost = current.hostId == currentUserId
        if (isHost && SofraRules.canStart(current)) {
            if (startCountdownJob?.isActive != true) {
                startCountdownJob = viewModelScope.launch {
                    delay(SofraRules.START_COUNTDOWN_MILLIS)
                    val latest = room.value
                    if (latest != null && SofraRules.canStart(latest)) {
                        runCatching { repository.startSession(latest.code) }
                    }
                }
            }
        } else {
            startCountdownJob?.cancel()
        }
    }

    private fun startSensor(code: String) {
        if (sensorJob?.isActive == true) return
        sensorJob = viewModelScope.launch {
            phoneDownDetector.observeFaceDown().collect { down ->
                _faceDown.value = down
                val status = room.value?.status
                runCatching {
                    if (status == SofraStatus.Active && !down) {
                        repository.reportLift(code)
                    } else {
                        repository.setPhoneDown(code, down)
                    }
                }
            }
        }
    }

    private fun stopSensor() {
        sensorJob?.cancel()
        sensorJob = null
        _faceDown.value = false
    }

    private fun runBusy(block: suspend () -> Unit) {
        if (_busy.value) return
        viewModelScope.launch {
            _busy.value = true
            try {
                block()
            } finally {
                _busy.value = false
            }
        }
    }
}

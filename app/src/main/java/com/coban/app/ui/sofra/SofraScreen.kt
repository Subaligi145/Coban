package com.coban.app.ui.sofra

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.coban.app.domain.model.SofraMember
import com.coban.app.domain.model.SofraMode
import com.coban.app.domain.model.SofraRoom
import com.coban.app.domain.model.SofraRules
import com.coban.app.domain.model.SofraStatus
import com.coban.app.ui.LocalBottomBarPadding
import com.coban.app.ui.components.GlassCard
import com.coban.app.ui.components.ScreenHeader

@Composable
fun SofraScreen(viewModel: SofraViewModel = hiltViewModel()) {
    val room by viewModel.room.collectAsState()
    val roomCode by viewModel.roomCode.collectAsState()
    val faceDown by viewModel.faceDown.collectAsState()
    val now by viewModel.now.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val error by viewModel.error.collectAsState()
    val studentStatus by viewModel.studentStatus.collectAsState()
    val campusNetwork by viewModel.campusNetwork.collectAsState()
    val verificationSentTo by viewModel.verificationSentTo.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(error) {
        error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.dismissError()
        }
    }

    // Masadayken ekran kararmasın: kararırsa sistem uygulamayı durdurur ve bu "kaldırdı" sayılırdı.
    val view = LocalView.current
    DisposableEffect(roomCode) {
        view.keepScreenOn = roomCode != null
        onDispose { view.keepScreenOn = false }
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val currentViewModel by rememberUpdatedState(viewModel)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) currentViewModel.onAppBackgrounded()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Telefonlar ekranı aşağı dönük dururken başlama ve bitişi titreşimle haber ver.
    val status = room?.status
    LaunchedEffect(status) {
        when (status) {
            SofraStatus.Active -> vibrate(context, longArrayOf(0, 120))
            SofraStatus.Finished -> vibrate(context, longArrayOf(0, 300, 150, 300))
            else -> Unit
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            ScreenHeader(eyebrow = "Telefonsuz sohbet", title = "Sofra")
            Column(
                modifier = Modifier.padding(
                    start = 20.dp,
                    end = 20.dp,
                    top = 8.dp,
                    bottom = LocalBottomBarPadding.current + 8.dp
                ),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
            val current = room
            when {
                roomCode == null -> LobbyContent(
                    busy = busy,
                    sensorAvailable = viewModel.sensorAvailable,
                    onCreate = viewModel::createRoom,
                    onJoin = viewModel::joinRoom,
                    campusCard = {
                        SofraCampusCard(
                            studentStatus = studentStatus,
                            campusNetwork = campusNetwork,
                            verificationSentTo = verificationSentTo,
                            busy = busy,
                            onSendVerification = viewModel::sendStudentVerification,
                            onRefreshStudent = viewModel::refreshStudentStatus,
                            onCheckNetwork = viewModel::checkCampusNetwork
                        )
                    }
                )
                current == null -> Text("Sofraya bağlanılıyor…")
                current.status == SofraStatus.Waiting -> WaitingContent(
                    room = current,
                    faceDown = faceDown,
                    isHost = current.hostId == viewModel.currentUserId,
                    onLeave = viewModel::leaveRoom
                )
                current.status == SofraStatus.Active -> ActiveContent(
                    room = current,
                    now = now,
                    currentUserId = viewModel.currentUserId
                )
                else -> FinishedContent(
                    room = current,
                    now = now,
                    onShare = { shareSummary(context, SofraRules.shareText(current, now)) },
                    onNewSofra = viewModel::leaveRoom
                )
            }
            }
        }
        SnackbarHost(
            snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = LocalBottomBarPadding.current)
        )
    }
}

@Composable
private fun LobbyContent(
    busy: Boolean,
    sensorAvailable: Boolean,
    onCreate: (SofraMode, String, Int, Boolean) -> Unit,
    onJoin: (String) -> Unit,
    campusCard: @Composable () -> Unit
) {
    var mode by rememberSaveable { mutableStateOf(SofraMode.Friends) }
    var stake by rememberSaveable { mutableStateOf("") }
    var targetMinutes by rememberSaveable { mutableStateOf(60) }
    var code by rememberSaveable { mutableStateOf("") }
    var campusOnly by rememberSaveable { mutableStateOf(false) }

    Text(
        "Telefonlar masaya, ekranı aşağı. İlk kaldıran hesabı öder.",
        style = MaterialTheme.typography.titleMedium
    )
    if (!sensorAvailable) {
        Text(
            "Bu cihazda hareket sensörü bulunamadı; Sofra telefonun masada olduğunu algılayamaz.",
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall
        )
    }

    SofraCard {
        Text("Sofra kur", style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(vertical = 4.dp)) {
            items(SofraMode.entries) { option ->
                FilterChip(
                    selected = option == mode,
                    onClick = { mode = option },
                    label = { Text("${option.emoji} ${option.displayName}") }
                )
            }
        }
        OutlinedTextField(
            value = stake,
            onValueChange = { stake = it.take(SofraRules.MAX_STAKE_LENGTH) },
            label = { Text("İlk kaldıran…") },
            placeholder = { Text(mode.defaultStake) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Text("Hedef süre", style = MaterialTheme.typography.labelMedium)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(SofraRules.TARGET_MINUTE_OPTIONS) { minutes ->
                FilterChip(
                    selected = minutes == targetMinutes,
                    onClick = { targetMinutes = minutes },
                    label = { Text(SofraRules.formatDuration(minutes * 60_000L)) }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text("🎓 Kampüs sofrası", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "Sadece eduroam'daki doğrulanmış öğrenciler katılabilir",
                    style = MaterialTheme.typography.bodySmall
                )
            }
            Switch(checked = campusOnly, onCheckedChange = { campusOnly = it })
        }
        Button(
            onClick = { onCreate(mode, stake, targetMinutes, campusOnly) },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Sofrayı kur")
        }
    }

    if (campusOnly) campusCard()

    SofraCard {
        Text("Sofraya katıl", style = MaterialTheme.typography.titleSmall)
        OutlinedTextField(
            value = code,
            onValueChange = { code = SofraRules.normalizeCode(it) },
            label = { Text("Masadaki kod") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = { onJoin(code) },
            enabled = !busy && code.length == SofraRules.CODE_LENGTH,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Katıl")
        }
        if (!campusOnly) {
            TextButton(onClick = { campusOnly = true }) { Text("🎓 Kampüs sofrasına mı katılıyorsun? Şartları gör") }
        }
    }
}

@Composable
private fun WaitingContent(room: SofraRoom, faceDown: Boolean, isHost: Boolean, onLeave: () -> Unit) {
    SofraCard {
        Text("${room.mode.emoji} ${room.mode.displayName}", style = MaterialTheme.typography.titleMedium)
        if (room.campusOnly) {
            Text("🎓 Kampüs sofrası · eduroam + .edu.tr", style = MaterialTheme.typography.labelMedium)
        }
        Text("Sofra kodu", style = MaterialTheme.typography.labelMedium)
        Text(
            room.code,
            fontSize = 44.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 8.sp,
            color = MaterialTheme.colorScheme.secondary
        )
        Text(
            "Hedef ${SofraRules.formatDuration(room.targetMinutes * 60_000L)} · İlk kaldıran: ${room.stake}",
            style = MaterialTheme.typography.bodyMedium
        )
    }

    val hint = when {
        room.members.size < SofraRules.MIN_MEMBERS -> "Masadakiler bu kodla katılsın."
        SofraRules.canStart(room) -> "Herkes hazır, sofra birazdan başlıyor…"
        faceDown -> "Senin telefonun masada. Diğerleri bekleniyor."
        else -> "Telefonunu ekranı aşağı bakacak şekilde masaya bırak."
    }
    Text(hint, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)

    MemberList(room.members, payerId = null, showLift = false)

    OutlinedButton(onClick = onLeave, modifier = Modifier.fillMaxWidth()) {
        Text(if (isHost) "Sofrayı dağıt" else "Sofradan kalk")
    }
}

@Composable
private fun ActiveContent(room: SofraRoom, now: Long, currentUserId: String?) {
    val remaining = ((room.endsAt ?: now) - now).coerceAtLeast(0L)
    SofraCard {
        Text("${room.mode.emoji} Sofra kuruldu", style = MaterialTheme.typography.titleMedium)
        Text(
            formatClock(room.durationMillis(now)),
            fontSize = 56.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
        Text(
            "Bitişe ${formatClock(remaining)} · Süre dolunca telefonlar titrer",
            style = MaterialTheme.typography.bodySmall,
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )
    }

    val payerText = when {
        room.payerId == null -> "Henüz kimse telefonuna dokunmadı. Hesap boşta!"
        room.payerId == currentUserId -> "Telefonu ilk sen kaldırdın: ${room.stake} 😅"
        else -> "${room.payerName} telefonu kaldırdı: ${room.stake} 😄"
    }
    Text(payerText, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.secondary)

    MemberList(room.members, payerId = room.payerId, showLift = true)
}

@Composable
private fun FinishedContent(room: SofraRoom, now: Long, onShare: () -> Unit, onNewSofra: () -> Unit) {
    SofraCard {
        Text("${room.mode.emoji} Sofra kalktı", style = MaterialTheme.typography.titleMedium)
        Text(
            SofraRules.formatDuration(room.durationMillis(now)),
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Text("${room.members.size} kişi telefonsuz sohbet etti", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(4.dp))
        Text(
            room.payerName?.let { "İlk kaldıran $it: ${room.stake}" } ?: "Kimse telefona dokunmadı, hesap yok! 🏆",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.secondary
        )
    }

    Text("Sıralama", style = MaterialTheme.typography.titleSmall)
    room.standings().forEachIndexed { index, member ->
        val result = member.liftedAt?.let { lifted ->
            "${SofraRules.formatDuration(lifted - (room.startedAt ?: lifted))} dayandı"
        } ?: "Sonuna kadar dayandı"
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("${index + 1}. ${member.name}", fontWeight = if (index == 0) FontWeight.Bold else null)
            Text(result, style = MaterialTheme.typography.bodySmall)
        }
        HorizontalDivider()
    }

    Button(onClick = onShare, modifier = Modifier.fillMaxWidth()) { Text("Paylaş") }
    OutlinedButton(onClick = onNewSofra, modifier = Modifier.fillMaxWidth()) { Text("Yeni sofra") }
}

@Composable
private fun MemberList(members: List<SofraMember>, payerId: String?, showLift: Boolean) {
    Column {
        members.forEach { member ->
            val state = when {
                member.uid == payerId -> "💸 Hesap onda"
                showLift && member.liftedAt != null -> "📱 Kaldırdı"
                member.phoneDown -> "🙃 Telefon masada"
                else -> "📱 Elinde"
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(member.name, style = MaterialTheme.typography.bodyLarge)
                    member.school?.let { Text("🎓 $it", style = MaterialTheme.typography.bodySmall) }
                }
                Text(state, style = MaterialTheme.typography.bodyMedium)
            }
            HorizontalDivider()
        }
    }
}

@Composable
internal fun SofraCard(content: @Composable () -> Unit) {
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            content()
        }
    }
}

private fun formatClock(millis: Long): String {
    val totalSeconds = millis / 1_000
    val hours = totalSeconds / 3_600
    val minutes = (totalSeconds % 3_600) / 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%02d:%02d".format(minutes, seconds)
}

private fun vibrate(context: Context, pattern: LongArray) {
    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
    } else {
        context.getSystemService(Vibrator::class.java)
    } ?: return
    vibrator.vibrate(VibrationEffect.createWaveform(pattern, -1))
}

private fun shareSummary(context: Context, text: String) {
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(intent, "Sofrayı paylaş"))
}

package com.coban.app.ui.sofra

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.coban.app.domain.model.CampusNetworkStatus
import com.coban.app.domain.model.SchoolEmail
import com.coban.app.domain.model.StudentStatus

/**
 * Kampüs sofrasının iki şartını (doğrulanmış .edu.tr hesabı + eduroam bağlantısı) gösterir ve
 * eksik olanı tamamlatır: doğrulama e-postası, konum izni ya da konumu açma.
 */
@Composable
fun SofraCampusCard(
    studentStatus: StudentStatus?,
    campusNetwork: CampusNetworkStatus?,
    verificationSentTo: String?,
    busy: Boolean,
    onSendVerification: (String) -> Unit,
    onRefreshStudent: () -> Unit,
    onCheckNetwork: () -> Unit
) {
    val context = LocalContext.current
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { onCheckNetwork() }

    LaunchedEffect(Unit) { onCheckNetwork() }

    SofraCard {
        Text("🎓 Kampüs sofrası şartları", style = MaterialTheme.typography.titleSmall)

        // 1) Kimlik: doğrulanmış okul e-postası
        if (studentStatus?.isVerifiedStudent == true) {
            Text(
                "✅ Öğrenci doğrulandı: ${studentStatus.school}",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium
            )
        } else {
            var email by rememberSaveable {
                mutableStateOf(studentStatus?.email?.takeIf { SchoolEmail.isSchoolEmail(it) } ?: "")
            }
            Text("❌ Okul e-postan (.edu.tr) doğrulanmamış", style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(
                value = email,
                onValueChange = { email = it.trim() },
                label = { Text("Okul e-postan") },
                placeholder = { Text("ad.soyad@ogr.okul.edu.tr") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                isError = email.isNotEmpty() && !SchoolEmail.isSchoolEmail(email),
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onSendVerification(email) },
                    enabled = !busy && SchoolEmail.isSchoolEmail(email)
                ) { Text("Bağlantı gönder") }
                OutlinedButton(onClick = onRefreshStudent, enabled = !busy) { Text("Doğruladım") }
            }
            verificationSentTo?.let {
                Text(
                    "$it adresine bağlantı gönderildi. Gelen kutunu (ve gereksiz klasörünü) kontrol et, " +
                        "bağlantıya tıkla, sonra \"Doğruladım\"a bas.",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }

        // 2) Konum: eduroam bağlantısı
        when (campusNetwork) {
            CampusNetworkStatus.OnEduroam -> Text(
                "✅ ${campusNetwork.message}",
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.bodyMedium
            )
            null -> Text("eduroam kontrol ediliyor…", style = MaterialTheme.typography.bodyMedium)
            else -> {
                Text("❌ ${campusNetwork.message}", style = MaterialTheme.typography.bodyMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (campusNetwork) {
                        CampusNetworkStatus.LocationPermissionMissing -> Button(onClick = {
                            permissionLauncher.launch(
                                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
                            )
                        }) { Text("Konum izni ver") }
                        CampusNetworkStatus.LocationOff -> Button(onClick = {
                            context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                        }) { Text("Konumu aç") }
                        else -> Unit
                    }
                    OutlinedButton(onClick = onCheckNetwork) { Text("Tekrar kontrol et") }
                }
            }
        }
    }
}

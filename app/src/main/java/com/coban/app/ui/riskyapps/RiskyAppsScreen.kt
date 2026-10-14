package com.coban.app.ui.riskyapps

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.coban.app.ui.components.CircleIconButton
import com.coban.app.ui.components.GlassCard
import com.coban.app.ui.components.ScreenHeader
import com.coban.app.ui.components.entrance
import com.coban.app.ui.theme.CobanColors

@Composable
fun RiskyAppsScreen(
    onBack: () -> Unit,
    viewModel: RiskyAppsViewModel = hiltViewModel()
) {
    val items by viewModel.items.collectAsState()
    val wolfCount = items.count { it.isRisky }

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            eyebrow = if (items.isEmpty()) "Yükleniyor" else "$wolfCount kurt işaretli",
            title = "Kurtlar",
            subtitle = "Ağıl Modu'ndayken bunlardan biri açılırsa kurt uyarısı devreye girer.",
            navigation = { CircleIconButton(Icons.AutoMirrored.Filled.ArrowBack, "Geri", onBack) }
        )
        if (items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CobanColors.Wolf, strokeWidth = 3.dp)
            }
            return@Column
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            itemsIndexed(items, key = { _, app -> app.packageName }) { index, app ->
                val fill by animateColorAsState(
                    if (app.isRisky) CobanColors.Wolf.copy(alpha = 0.10f) else CobanColors.GlassFill,
                    label = "wolfFill"
                )
                GlassCard(
                    modifier = Modifier.fillMaxWidth().animateItem().entrance(index),
                    fill = fill,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    onClick = { viewModel.toggleRisky(app.packageName, !app.isRisky) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(if (app.isRisky) "🐺" else "🐑", fontSize = 22.sp)
                        Spacer(Modifier.width(14.dp))
                        Text(
                            app.appName,
                            style = MaterialTheme.typography.titleSmall,
                            color = CobanColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = app.isRisky,
                            onCheckedChange = { checked -> viewModel.toggleRisky(app.packageName, checked) },
                            colors = androidx.compose.material3.SwitchDefaults.colors(
                                checkedThumbColor = CobanColors.Night,
                                checkedTrackColor = CobanColors.Wolf,
                                checkedBorderColor = CobanColors.Wolf,
                                uncheckedThumbColor = CobanColors.TextSecondary,
                                uncheckedTrackColor = CobanColors.GlassFill,
                                uncheckedBorderColor = CobanColors.GlassBorder
                            )
                        )
                    }
                }
            }
        }
    }
}

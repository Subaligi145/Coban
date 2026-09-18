package com.coban.app.ui.dashboard

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.coban.app.domain.model.AppUsageStat
import java.util.concurrent.TimeUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    onManageRiskyApps: () -> Unit = {},
    viewModel: DashboardViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val riskyPackages by viewModel.riskyPackages.collectAsState()
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(Unit) { viewModel.refresh() }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) viewModel.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Son 7 Gün") },
                actions = {
                    IconButton(onClick = onManageRiskyApps) {
                        Icon(Icons.Filled.Settings, contentDescription = "Kurt uygulamaları yönet")
                    }
                }
            )
        }
    ) { innerPadding ->
        when (val state = uiState) {
            is DashboardUiState.PermissionRequired -> PermissionRequiredContent(Modifier.padding(innerPadding))
            is DashboardUiState.Loading -> LoadingContent(Modifier.padding(innerPadding))
            is DashboardUiState.Loaded -> UsageListContent(
                stats = state.stats,
                riskyPackages = riskyPackages,
                onToggleRisky = viewModel::toggleRisky,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}

@Composable
private fun PermissionRequiredContent(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    Column(
        modifier = modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Çoban'ın sürünü görebilmesi için kullanım erişimi izni gerekiyor.")
        Button(onClick = { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }) {
            Text("İzin Ver")
        }
    }
}

@Composable
private fun LoadingContent(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun UsageListContent(
    stats: List<AppUsageStat>,
    riskyPackages: Set<String>,
    onToggleRisky: (String, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (stats.isEmpty()) {
        Column(
            modifier = modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text("Henüz veri yok.")
        }
        return
    }
    val context = LocalContext.current
    LazyColumn(modifier = modifier.fillMaxSize()) {
        item {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    "Kurt olarak işaretlediğin uygulamaları açtığında uyarı alman için Erişilebilirlik iznini açman gerekiyor.",
                    style = MaterialTheme.typography.bodySmall
                )
                Button(
                    onClick = { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Text("Erişilebilirlik İznini Aç")
                }
            }
            HorizontalDivider()
        }
        items(stats) { stat ->
            val isRisky = stat.packageName in riskyPackages
            ListItem(
                headlineContent = { Text(stat.appName) },
                trailingContent = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(formatDuration(stat.totalMillis))
                        FilterChip(
                            selected = isRisky,
                            onClick = { onToggleRisky(stat.packageName, !isRisky) },
                            label = { Text("🐺 Kurt") },
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                }
            )
            HorizontalDivider()
        }
    }
}

private fun formatDuration(millis: Long): String {
    val hours = TimeUnit.MILLISECONDS.toHours(millis)
    val minutes = TimeUnit.MILLISECONDS.toMinutes(millis) % 60
    return if (hours > 0) "$hours sa $minutes dk" else "$minutes dk"
}

package com.coban.app.ui.riskyapps

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.coban.app.domain.repository.RiskyAppsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

data class InstalledAppItem(
    val packageName: String,
    val appName: String,
    val isRisky: Boolean
)

@HiltViewModel
class RiskyAppsViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val riskyAppsRepository: RiskyAppsRepository
) : ViewModel() {

    private val installedApps = MutableStateFlow<List<Pair<String, String>>>(emptyList())

    val items: StateFlow<List<InstalledAppItem>> = combine(
        installedApps,
        riskyAppsRepository.observeRiskyPackages()
    ) { apps, risky ->
        apps
            .map { (packageName, appName) -> InstalledAppItem(packageName, appName, packageName in risky) }
            .sortedBy { it.appName.lowercase() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            installedApps.value = withContext(Dispatchers.IO) { loadLaunchableApps() }
        }
    }

    fun toggleRisky(packageName: String, isRisky: Boolean) {
        viewModelScope.launch { riskyAppsRepository.setRisky(packageName, isRisky) }
    }

    private fun loadLaunchableApps(): List<Pair<String, String>> {
        val packageManager = context.packageManager
        val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(launcherIntent, 0)
            .asSequence()
            .map { it.activityInfo.packageName }
            .filter { it != context.packageName }
            .distinct()
            .map { packageName ->
                val label = try {
                    packageManager.getApplicationInfo(packageName, 0).loadLabel(packageManager).toString()
                } catch (e: PackageManager.NameNotFoundException) {
                    packageName
                }
                packageName to label
            }
            .toList()
    }
}

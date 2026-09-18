package com.coban.app.data.repository

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Process
import com.coban.app.data.local.AppUsageDao
import com.coban.app.data.local.AppUsageEntity
import com.coban.app.domain.model.AppUsageStat
import com.coban.app.domain.repository.UsageStatsRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject

class UsageStatsRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val dao: AppUsageDao
) : UsageStatsRepository {

    override fun hasUsageAccess(): Boolean {
        val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            context.packageName
        )
        return mode == AppOpsManager.MODE_ALLOWED
    }

    override suspend fun getUsageForLastDays(days: Int): List<AppUsageStat> =
        withContext(Dispatchers.IO) {
            if (!hasUsageAccess()) return@withContext emptyList()

            val endTime = System.currentTimeMillis()
            val startTime = endTime - days * 24L * 60 * 60 * 1000

            val usageStatsManager =
                context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
            val stats = usageStatsManager.queryUsageStats(
                UsageStatsManager.INTERVAL_DAILY, startTime, endTime
            )

            val packageManager = context.packageManager
            val today = LocalDate.now(ZoneId.systemDefault()).format(DateTimeFormatter.ISO_LOCAL_DATE)

            val entities = stats
                .filter { it.totalTimeInForeground > 0 }
                .groupBy { it.packageName }
                .map { (packageName, entriesForPackage) ->
                    AppUsageEntity(
                        packageName = packageName,
                        appName = resolveAppName(packageManager, packageName),
                        date = today,
                        dailyMillis = entriesForPackage.sumOf { it.totalTimeInForeground }
                    )
                }

            dao.upsertAll(entities)

            entities.map { AppUsageStat(it.packageName, it.appName, it.dailyMillis) }
        }

    private fun resolveAppName(packageManager: PackageManager, packageName: String): String =
        try {
            packageManager.getApplicationInfo(packageName, 0).loadLabel(packageManager).toString()
        } catch (e: PackageManager.NameNotFoundException) {
            packageName
        }
}

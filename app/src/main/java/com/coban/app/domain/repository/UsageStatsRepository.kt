package com.coban.app.domain.repository

import com.coban.app.domain.model.AppUsageStat

interface UsageStatsRepository {
    fun hasUsageAccess(): Boolean
    suspend fun getUsageForLastDays(days: Int): List<AppUsageStat>
}

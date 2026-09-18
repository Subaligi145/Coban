package com.coban.app.domain.usecase

import com.coban.app.domain.model.AppUsageStat
import com.coban.app.domain.repository.UsageStatsRepository
import javax.inject.Inject

class GetRecentUsageUseCase @Inject constructor(
    private val repository: UsageStatsRepository
) {
    suspend operator fun invoke(days: Int = 7): List<AppUsageStat> =
        repository.getUsageForLastDays(days).sortedByDescending { it.totalMillis }
}

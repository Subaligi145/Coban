package com.coban.app.domain.usecase

import com.coban.app.domain.model.AppUsageStat
import com.coban.app.domain.repository.UsageStatsRepository
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class GetRecentUsageUseCaseTest {

    private val repository = mockk<UsageStatsRepository>()
    private val useCase = GetRecentUsageUseCase(repository)

    @Test
    fun `sorts stats by total time descending`() = runTest {
        coEvery { repository.getUsageForLastDays(7) } returns listOf(
            AppUsageStat("com.a", "A", totalMillis = 1000),
            AppUsageStat("com.b", "B", totalMillis = 5000),
            AppUsageStat("com.c", "C", totalMillis = 2000)
        )

        val result = useCase(days = 7)

        assertEquals(listOf("com.b", "com.c", "com.a"), result.map { it.packageName })
    }

    @Test
    fun `returns empty list when repository has no data`() = runTest {
        coEvery { repository.getUsageForLastDays(7) } returns emptyList()

        val result = useCase(days = 7)

        assertEquals(emptyList<AppUsageStat>(), result)
    }
}

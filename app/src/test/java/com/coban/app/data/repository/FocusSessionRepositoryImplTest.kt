package com.coban.app.data.repository

import com.coban.app.data.local.FocusSessionDao
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class FocusSessionRepositoryImplTest {

    private val dao = mockk<FocusSessionDao>()
    private val repository = FocusSessionRepositoryImpl(dao)

    private fun epochMillisAt(daysAgo: Long): Long =
        LocalDate.now(ZoneId.systemDefault())
            .minusDays(daysAgo)
            .atStartOfDay(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli() + 12 * 60 * 60 * 1000 // öğlen bir saat, gün sınırına yakın olmasın

    @Test
    fun `no completed sessions means zero streak`() = runTest {
        every { dao.observeCompletedStartTimes() } returns flowOf(emptyList())

        val streak = repository.observeCurrentStreakDays().first()

        assertEquals(0, streak)
    }

    @Test
    fun `three consecutive days ending today counts as three`() = runTest {
        every { dao.observeCompletedStartTimes() } returns flowOf(
            listOf(epochMillisAt(0), epochMillisAt(1), epochMillisAt(2))
        )

        val streak = repository.observeCurrentStreakDays().first()

        assertEquals(3, streak)
    }

    @Test
    fun `streak still counts if today has no session yet but yesterday does`() = runTest {
        every { dao.observeCompletedStartTimes() } returns flowOf(
            listOf(epochMillisAt(1), epochMillisAt(2))
        )

        val streak = repository.observeCurrentStreakDays().first()

        assertEquals(2, streak)
    }

    @Test
    fun `a gap breaks the streak`() = runTest {
        every { dao.observeCompletedStartTimes() } returns flowOf(
            listOf(epochMillisAt(0), epochMillisAt(1), epochMillisAt(5))
        )

        val streak = repository.observeCurrentStreakDays().first()

        assertEquals(2, streak)
    }

    @Test
    fun `two full days missed resets the streak to zero`() = runTest {
        every { dao.observeCompletedStartTimes() } returns flowOf(listOf(epochMillisAt(3)))

        val streak = repository.observeCurrentStreakDays().first()

        assertEquals(0, streak)
    }
}

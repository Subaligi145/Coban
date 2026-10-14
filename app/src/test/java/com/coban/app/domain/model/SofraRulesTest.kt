package com.coban.app.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SofraRulesTest {

    private fun member(uid: String, phoneDown: Boolean = true, liftedAt: Long? = null) =
        SofraMember(uid = uid, name = uid, phoneDown = phoneDown, liftedAt = liftedAt)

    private fun room(
        status: SofraStatus = SofraStatus.Waiting,
        members: List<SofraMember> = listOf(member("ali"), member("ayse")),
        startedAt: Long? = null,
        endedAt: Long? = null,
        payerName: String? = null
    ) = SofraRoom(
        code = "ABCDE",
        hostId = "ali",
        mode = SofraMode.Friends,
        stake = "Çayları ısmarlar",
        targetMinutes = 30,
        status = status,
        startedAt = startedAt,
        endedAt = endedAt,
        payerId = payerName,
        payerName = payerName,
        members = members
    )

    @Test
    fun `starts only when at least two people put their phones down`() {
        assertTrue(SofraRules.canStart(room()))
        assertFalse(SofraRules.canStart(room(members = listOf(member("ali")))))
        assertFalse(SofraRules.canStart(room(members = listOf(member("ali"), member("ayse", phoneDown = false)))))
        assertFalse(SofraRules.canStart(room(status = SofraStatus.Active)))
    }

    @Test
    fun `finishes once the target duration has passed`() {
        val active = room(status = SofraStatus.Active, startedAt = 0L)
        assertFalse(SofraRules.shouldFinish(active, now = 29 * 60_000L))
        assertTrue(SofraRules.shouldFinish(active, now = 30 * 60_000L))
        assertFalse(SofraRules.shouldFinish(room(status = SofraStatus.Waiting, startedAt = 0L), now = Long.MAX_VALUE))
    }

    @Test
    fun `detects a phone lying face down on the table`() {
        assertTrue(SofraRules.isFaceDown(0.2f, -0.3f, -9.7f))
        assertFalse(SofraRules.isFaceDown(0.2f, -0.3f, 9.7f))
        // Elde, ekranı yarı aşağı tutulan telefon masada sayılmaz.
        assertFalse(SofraRules.isFaceDown(0f, 6f, -7.8f))
    }

    @Test
    fun `normalizes spoken room codes`() {
        assertEquals("ABC23", SofraRules.normalizeCode(" abc-23 "))
        assertEquals("ABCDE", SofraRules.normalizeCode("abcdefgh"))
        // 0 ve 1 kod alfabesinde yok; O/I ile karışmasın diye atılır.
        assertEquals("AB", SofraRules.normalizeCode("A0B1"))
    }

    @Test
    fun `empty stake falls back to the mode default`() {
        assertEquals("Sofrayı toplar", SofraRules.sanitizeStake("   ", SofraMode.Dinner))
        assertEquals("Döner ısmarlar", SofraRules.sanitizeStake(" Döner ısmarlar ", SofraMode.Dinner))
    }

    @Test
    fun `standings put those who never lifted first, then the longest holders`() {
        val finished = room(
            status = SofraStatus.Finished,
            startedAt = 0L,
            endedAt = 60_000L,
            members = listOf(member("erken", liftedAt = 10L), member("hic"), member("gec", liftedAt = 50L))
        )
        assertEquals(listOf("hic", "gec", "erken"), finished.standings().map { it.uid })
    }

    @Test
    fun `share text names the payer or celebrates a clean table`() {
        val withPayer = room(status = SofraStatus.Finished, startedAt = 0L, endedAt = 75 * 60_000L, payerName = "Mehmet")
        val text = SofraRules.shareText(withPayer, now = 0L)
        assertTrue(text.contains("1 sa 15 dk"))
        assertTrue(text.contains("Mehmet: Çayları ısmarlar"))

        val clean = room(status = SofraStatus.Finished, startedAt = 0L, endedAt = 60_000L)
        assertTrue(SofraRules.shareText(clean, now = 0L).contains("Kimse telefonuna dokunmadı"))
    }
}

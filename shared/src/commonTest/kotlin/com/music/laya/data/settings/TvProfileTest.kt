package com.music.laya.data.settings

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class TvProfileTest {
    @AfterTest
    fun restore() {
        TvProfile.isTv = false
    }

    @Test
    fun phoneBudgetsAreUpstream() {
        TvProfile.isTv = false
        assertEquals(120_000L, TvProfile.resolveTimeoutMs)
        assertEquals(3, TvProfile.innerTubeAttempts)
        assertEquals(3, TvProfile.extractionAttempts)
        assertEquals(16L * 1024, TvProfile.probeReadBytes)
        assertEquals(20_000L, TvProfile.preloadWarmUpWaitMs)
        assertEquals(8_000L, TvProfile.poTokenTimeoutMs)
        assertTrue(TvProfile.useBotGuardPoToken)
    }

    @Test
    fun tvBudgetsAreBounded() {
        TvProfile.isTv = true
        assertTrue(TvProfile.resolveTimeoutMs in 20_000L..25_000L)
        assertEquals(2, TvProfile.innerTubeAttempts)
        assertEquals(2, TvProfile.extractionAttempts)
        assertTrue(TvProfile.probeReadBytes < 16L * 1024)
        assertEquals(0L, TvProfile.preloadWarmUpWaitMs)
        assertTrue(TvProfile.resolveWalkTimeoutMs < TvProfile.resolveTimeoutMs)
        assertEquals(3_000L, TvProfile.poTokenTimeoutMs)
        assertTrue(!TvProfile.useBotGuardPoToken)
    }
}

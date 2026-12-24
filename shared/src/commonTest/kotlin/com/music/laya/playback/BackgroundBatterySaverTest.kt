package com.music.laya.playback

import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BackgroundBatterySaverTest {

    @AfterTest
    fun reset() {
        BackgroundBatterySaver.setSaverEnabled(true)
        BackgroundBatterySaver.setAppForeground(true)
    }

    @Test
    fun `defaults on and foreground allows heavy work`() {
        reset()
        assertTrue(BackgroundBatterySaver.saverEnabled.value)
        assertFalse(BackgroundBatterySaver.active.value)
        assertTrue(BackgroundBatterySaver.effectiveKaraokeEnabled(true))
        assertTrue(BackgroundBatterySaver.effectiveWarm(true))
        assertEquals(3, BackgroundBatterySaver.effectiveTranspose(3))
    }

    @Test
    fun `background with saver on suspends karaoke warm and transpose`() {
        BackgroundBatterySaver.setSaverEnabled(true)
        BackgroundBatterySaver.setAppForeground(false)
        assertTrue(BackgroundBatterySaver.active.value)
        assertFalse(BackgroundBatterySaver.heavyWorkAllowed)
        assertFalse(BackgroundBatterySaver.effectiveKaraokeEnabled(true))
        assertFalse(BackgroundBatterySaver.effectiveWarm(true))
        assertEquals(0, BackgroundBatterySaver.effectiveTranspose(-4))
    }

    @Test
    fun `saver off deliberately allows background karaoke`() {
        BackgroundBatterySaver.setAppForeground(false)
        BackgroundBatterySaver.setSaverEnabled(false)
        assertFalse(BackgroundBatterySaver.active.value)
        assertTrue(BackgroundBatterySaver.effectiveKaraokeEnabled(true))
        assertTrue(BackgroundBatterySaver.effectiveWarm(true))
        assertEquals(-4, BackgroundBatterySaver.effectiveTranspose(-4))
    }

    @Test
    fun `returning to foreground resumes heavy work`() {
        BackgroundBatterySaver.setSaverEnabled(true)
        BackgroundBatterySaver.setAppForeground(false)
        assertTrue(BackgroundBatterySaver.active.value)
        BackgroundBatterySaver.setAppForeground(true)
        assertFalse(BackgroundBatterySaver.active.value)
        assertTrue(BackgroundBatterySaver.effectiveKaraokeEnabled(true))
    }
}

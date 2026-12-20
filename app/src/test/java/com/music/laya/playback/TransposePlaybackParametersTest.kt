package com.music.laya.playback

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.sqrt

class TransposePlaybackParametersTest {
    @Test
    fun pitchFactorMapsSemitones() {
        assertEquals(1f, transposePitchFactor(0), 0.0001f)
        assertEquals(sqrt(2f), transposePitchFactor(6), 0.0001f)
        assertEquals(1f / sqrt(2f), transposePitchFactor(-6), 0.0001f)
        assertEquals(transposePitchFactor(6), transposePitchFactor(12), 0.0001f)
        assertEquals(transposePitchFactor(-6), transposePitchFactor(-12), 0.0001f)
    }
}

package com.music.laya.playback

import kotlin.concurrent.Volatile
import kotlin.concurrent.atomics.AtomicBoolean
import kotlin.concurrent.atomics.AtomicInt
import kotlin.concurrent.atomics.decrementAndFetch
import kotlin.concurrent.atomics.incrementAndFetch
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The karaoke switch, shared by the lyrics page that flips it and the engine
 * whose [KaraokeProcessor]s act on it. Saved, switch and level both: turning
 * it on once means sing-along until it is turned off, across tracks and
 * restarts. (Local patch for Ryan; upstream resets per song.)
 */
object Karaoke {
    private val _enabled = MutableStateFlow(false)
    private val _unavailable = MutableStateFlow(false)
    private val _level = MutableStateFlow(1f)
    private val _transpose = MutableStateFlow(0)
    private val _neural = MutableStateFlow(false)

    /**
     * The neural vocal is what is coming out. While karaoke is on and this is
     * false, the vocal is being prepared — the mic shows a ring — and left whole.
     */
    val neural: StateFlow<Boolean> = _neural

    /** Hands a processor's [KaraokeProcessor.isUsingStems] to [neural]. From the audio thread. */
    fun reportNeural(value: Boolean) {
        _neural.value = value && BackgroundBatterySaver.effectiveKaraokeEnabled(_enabled.value)
    }

    @Volatile
    private var track: String? = null

    /** Persists (enabled, level); installed by AppSettings once prefs are open. */
    @Volatile
    private var persist: ((Boolean, Float) -> Unit)? = null

    /** Restores the saved switch and level at startup and wires persistence.
     * Transpose is per-song, never saved: it starts at 0 every launch. */
    fun restore(enabled: Boolean, level: Float, persist: (Boolean, Float) -> Unit) {
        this.persist = persist
        _level.value = level.coerceIn(0f, 1f)
        _transpose.value = 0
        _enabled.value = enabled
        if (!enabled) {
            _unavailable.value = false
            _neural.value = false
        }
        com.music.laya.playback.karaoke.KaraokeStems.wake()
    }

    /**
     * The song playing is now [id]. The switch and level stay as the user left
     * them; transpose is per-song (a correction for this track's key, and at a
     * party the next singer differs), so it resets to 0. The last song's
     * separated audio is let go.
     */
    fun trackChanged(id: String?) {
        if (id == track) return
        track = id
        _transpose.value = 0
        _neural.value = false
        _unavailable.value = false
        com.music.laya.playback.karaoke.KaraokeStems.retainOnly(id)
        com.music.laya.playback.karaoke.KaraokeStems.wake()
    }
    private val _warm = MutableStateFlow(false)
    private val showing = AtomicInt(0)

    /**
     * Get the neural vocal ready even while karaoke is off — the lyrics are on
     * screen, so the mic is a tap away — and switching on is then a crossfade
     * rather than seconds of separating from cold. Only once the model is here:
     * looking at lyrics never downloads it.
     */
    val warm: StateFlow<Boolean> = _warm

    /** The lyrics have come on screen; the returned call takes them off again. */
    fun lyricsShown(): () -> Unit {
        if (showing.incrementAndFetch() == 1) {
            _warm.value = true
            com.music.laya.playback.karaoke.KaraokeStems.wake()
        }
        val released = AtomicBoolean(false)
        return {
            if (released.compareAndSet(false, true) && showing.decrementAndFetch() == 0) {
                _warm.value = false
                com.music.laya.playback.karaoke.KaraokeStems.wake()
            }
        }
    }

    val enabled: StateFlow<Boolean> = _enabled

    /** How much of the vocal is taken out while on, 0..1 — the mic's slider. */
    val level: StateFlow<Float> = _level

    fun setLevel(value: Float) {
        _level.value = value.coerceIn(0f, 1f)
        persist?.invoke(_enabled.value, _level.value)
    }

    /** Transpose in semitones, -6..+6 — the capsule beside the vocal slider.
     * Per-song only: reset on track change, never persisted. */
    val transpose: StateFlow<Int> = _transpose

    fun setTranspose(value: Int) {
        _transpose.value = value.coerceIn(-6, 6)
    }

    /** The track playing can't have its vocal taken out (mono); see [KaraokeProcessor]. */
    val unavailable: StateFlow<Boolean> = _unavailable

    fun setEnabled(value: Boolean) {
        _enabled.value = value
        if (!value) {
            _unavailable.value = false
            _neural.value = false
        }
        persist?.invoke(_enabled.value, _level.value)
        com.music.laya.playback.karaoke.KaraokeStems.wake()
    }

    /** Hands a processor's verdict to [unavailable]. From the audio thread. */
    fun reportUnavailable(value: Boolean) {
        _unavailable.value = value && BackgroundBatterySaver.effectiveKaraokeEnabled(_enabled.value)
    }
}

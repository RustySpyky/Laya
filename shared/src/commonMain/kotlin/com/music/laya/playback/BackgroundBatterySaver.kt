package com.music.laya.playback

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Android background battery saver (fork patch for Ryan).
 *
 * The setting itself is persisted by AppSettings and defaults on. Android
 * reports process foreground/background here; other platforms leave
 * [appForeground] true, so desktop/iOS/TV behaviour is unchanged. While
 * [active], playback continues but optional heavy work is suspended:
 * neural karaoke separation/warm-up, vocal-removal/transpose DSP, other
 * per-sample effects, Automix analysis and background lyrics polling.
 * Turning the setting off deliberately restores background karaoke.
 */
object BackgroundBatterySaver {
    private val _saverEnabled = MutableStateFlow(true)
    private val _appForeground = MutableStateFlow(true)
    private val _active = MutableStateFlow(false)

    /** Persisted user setting; true by default. */
    val saverEnabled: StateFlow<Boolean> = _saverEnabled

    /** Android process visibility. Defaults true off Android and on TV. */
    val appForeground: StateFlow<Boolean> = _appForeground

    /** True only when the saver is on and Android is backgrounded. */
    val active: StateFlow<Boolean> = _active

    val heavyWorkAllowed: Boolean get() = !_active.value

    fun setSaverEnabled(value: Boolean) {
        _saverEnabled.value = value
        publish()
    }

    fun setAppForeground(value: Boolean) {
        _appForeground.value = value
        publish()
    }

    private fun publish() {
        val next = _saverEnabled.value && !_appForeground.value
        if (_active.value == next) return
        _active.value = next
        // Wake the separator either to abort promptly or to resume work
        // that was deferred while backgrounded.
        com.music.laya.playback.karaoke.KaraokeStems.wake()
    }

    fun effectiveKaraokeEnabled(enabled: Boolean): Boolean = enabled && heavyWorkAllowed

    fun effectiveWarm(warm: Boolean): Boolean = warm && heavyWorkAllowed

    fun effectiveTranspose(semitones: Int): Int = if (heavyWorkAllowed) semitones else 0
}

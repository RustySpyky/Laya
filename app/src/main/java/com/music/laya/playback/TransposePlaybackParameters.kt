package com.music.laya.playback

import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import kotlin.math.pow

/**
 * Android transpose rides Media3 playback parameters: the pitch factor for
 * [Karaoke.transpose] semitones. It is applied downstream of vocal removal —
 * [com.music.laya.playback.audio.PrecisionAudioSink] runs karaoke first in its
 * DSP chain, then hands PCM to DefaultAudioSink, where Sonic applies pitch on
 * the 16-bit branch and AudioTrack playback params apply it on float output.
 */
internal fun transposePitchFactor(semitones: Int): Float =
    2f.pow(semitones.coerceIn(-6, 6) / 12f)

/** [Player.setPlaybackSpeed] resets pitch to 1; speed writes must not drop transpose. */
internal fun Player.setSpeedPreservingTranspose(speed: Float) {
    playbackParameters = PlaybackParameters(speed, transposePitchFactor(BackgroundBatterySaver.effectiveTranspose(Karaoke.transpose.value)))
}

/** Apply the current transpose without disturbing this player's speed (crossfade rates differ). */
internal fun Player.applyTransposePreservingSpeed() {
    playbackParameters = PlaybackParameters(
        playbackParameters.speed,
        transposePitchFactor(BackgroundBatterySaver.effectiveTranspose(Karaoke.transpose.value)),
    )
}

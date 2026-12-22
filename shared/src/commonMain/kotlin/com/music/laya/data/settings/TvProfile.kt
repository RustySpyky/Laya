package com.music.laya.data.settings

import kotlin.concurrent.Volatile

/**
 * Fork patch: TV sing-first profile.
 *
 * The only reason this fork runs on a television is sing mode, so on TV
 * everything that is not karaoke yields: no lossless/source ladder, no
 * Automix/crossfade analysis, no spatial/reverb, no motion artwork or glass,
 * and a stream-resolve budget a TV SoC (and its slow WebView BotGuard mint)
 * can actually meet instead of a two-minute spinner.
 *
 * [isTv] is set once at process start by the TV startup initializer, before
 * settings, sources or the playback service read anything. Phone, desktop
 * and iOS never set it, so every budget below is the upstream value there.
 */
object TvProfile {

    /** True only in the TV build on a leanback/television device. */
    @Volatile
    var isTv: Boolean = false

    /** Total stream-resolve budget handed to ExoPlayer's loader thread. */
    val resolveTimeoutMs: Long get() = if (isTv) 25_000L else 120_000L

    /**
     * Hard deadline for the coalesced resolve walk itself on TV. Shorter than
     * [resolveTimeoutMs] so this fires first: the walk is parented to a
     * supervisor scope, so a caller timing out only abandons its await and
     * every ExoPlayer retry rejoins the same zombie walk. Cancelling the
     * walk and answering with a no-retry verdict ends the spinner instead.
     */
    val resolveWalkTimeoutMs: Long get() = if (isTv) 20_000L else 120_000L

    /** BotGuard mint budget. A TV WebView that cannot mint quickly will not. */
    val poTokenTimeoutMs: Long get() = if (isTv) 3_000L else 8_000L

    /**
     * Whether to offer InnerTubeX a BotGuard PoToken provider at all. Not on
     * TV: guest playback must not depend on a hidden WebView minting in a
     * slow, possibly wedged renderer. Without a provider the BotGuard
     * clients leave the catalog and guest clients/extraction serve instead.
     */
    val useBotGuardPoToken: Boolean get() = !isTv

    /** InnerTubeX client attempts before falling through to extraction. */
    val innerTubeAttempts: Int get() = if (isTv) 2 else 3

    /** NewPipe watch-page extraction attempts (Rhino JS is dear on 32-bit TV). */
    val extractionAttempts: Int get() = if (isTv) 2 else 3

    /**
     * Bytes a probe must actually receive. The range still starts past the
     * 1 MiB auth boundary; only the read shrinks, so a refused URL is still
     * caught before playback rather than ~50s into it.
     */
    val probeReadBytes: Long get() = if (isTv) 4L * 1024 else 16L * 1024

    /** How long a preload waits for read-ahead's lossless lookup. None on TV. */
    val preloadWarmUpWaitMs: Long get() = if (isTv) 0L else 20_000L
}

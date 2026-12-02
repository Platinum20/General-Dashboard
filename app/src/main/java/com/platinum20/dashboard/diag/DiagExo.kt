package com.platinum20.dashboard.diag

import androidx.annotation.OptIn
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DecoderCounters
import androidx.media3.exoplayer.DecoderReuseEvaluation
import androidx.media3.exoplayer.analytics.AnalyticsListener

/**
 * Il player unico nel registro: quale decoder usa (chip video o processore), che video decodifica
 * (risoluzione, fotogrammi al secondo, codec), su che superficie lo disegna, quanti fotogrammi perde.
 * È quello che più spesso spiega un telefono caldo mentre guardi YouTube.
 */
@OptIn(UnstableApi::class)
object DiagExo : AnalyticsListener {
    @Volatile var playing = false
        private set
    @Volatile private var decoder = ""
    @Volatile private var format: Format? = null
    @Volatile private var surface = ""
    @Volatile private var dropped = 0
    @Volatile private var counters: DecoderCounters? = null
    private var lastRendered = -1
    private var lastAt = 0L
    private var lastBandwidthAt = 0L

    /** Una riga per il campione: cosa si sta decodificando adesso, null se nessun video. */
    fun summary(): String? {
        val f = format ?: return if (playing) "solo audio" else null
        val now = android.os.SystemClock.elapsedRealtime()
        var fps = ""
        counters?.let { c ->
            c.ensureUpdated()
            val r = c.renderedOutputBufferCount
            if (lastRendered in 0..r && lastAt > 0) fps = " disegnati %.0f fps".format((r - lastRendered) * 1000.0 / (now - lastAt).coerceAtLeast(1))
            lastRendered = r
        }
        lastAt = now
        return "video ${describe(f)}$fps · decoder $decoder · superficie $surface · persi $dropped"
    }

    private fun describe(f: Format): String {
        val rate = if (f.frameRate > 0) " %.0ffps".format(f.frameRate) else ""
        val kbps = if (f.bitrate > 0) " ${f.bitrate / 1000}kbps" else ""
        return "${f.width}x${f.height}$rate ${f.codecs ?: f.sampleMimeType ?: "?"}$kbps"
    }

    override fun onIsPlayingChanged(eventTime: AnalyticsListener.EventTime, isPlaying: Boolean) {
        playing = isPlaying
        DiagLog.event("player", if (isPlaying) "suona" else "fermo")
    }

    override fun onPlaybackStateChanged(eventTime: AnalyticsListener.EventTime, state: Int) {
        DiagLog.event(
            "player",
            "stato " + when (state) {
                Player.STATE_IDLE -> "vuoto"
                Player.STATE_BUFFERING -> "carica"
                Player.STATE_READY -> "pronto"
                Player.STATE_ENDED -> "finito"
                else -> state.toString()
            },
        )
    }

    override fun onMediaItemTransition(eventTime: AnalyticsListener.EventTime, mediaItem: MediaItem?, reason: Int) {
        DiagLog.event("player", "nuovo elemento ${mediaItem?.mediaId.orEmpty()} (motivo $reason)")
        format = null
        dropped = 0
    }

    override fun onVideoEnabled(eventTime: AnalyticsListener.EventTime, decoderCounters: DecoderCounters) {
        counters = decoderCounters
        lastRendered = -1
    }

    override fun onVideoDisabled(eventTime: AnalyticsListener.EventTime, decoderCounters: DecoderCounters) {
        decoderCounters.ensureUpdated()
        DiagLog.event(
            "video",
            "spento: disegnati ${decoderCounters.renderedOutputBufferCount}, saltati ${decoderCounters.skippedOutputBufferCount}, " +
                "persi ${decoderCounters.droppedBufferCount}",
        )
        counters = null
        format = null
        decoder = ""
    }

    override fun onVideoDecoderInitialized(
        eventTime: AnalyticsListener.EventTime,
        decoderName: String,
        initializedTimestampMs: Long,
        initializationDurationMs: Long,
    ) {
        decoder = decoderName + if (DiagParse.isSoftwareDecoder(decoderName)) " (PROCESSORE)" else " (chip video)"
        DiagLog.event("video", "decoder $decoder in $initializationDurationMs ms")
    }

    override fun onAudioDecoderInitialized(
        eventTime: AnalyticsListener.EventTime,
        decoderName: String,
        initializedTimestampMs: Long,
        initializationDurationMs: Long,
    ) {
        DiagLog.event("audio", "decoder $decoderName")
    }

    override fun onVideoInputFormatChanged(eventTime: AnalyticsListener.EventTime, format: Format, decoderReuseEvaluation: DecoderReuseEvaluation?) {
        this.format = format
        DiagLog.event("video", "formato ${describe(format)}")
    }

    override fun onSurfaceSizeChanged(eventTime: AnalyticsListener.EventTime, width: Int, height: Int) {
        surface = "${width}x$height"
        DiagLog.event("video", "superficie $surface")
    }

    override fun onRenderedFirstFrame(eventTime: AnalyticsListener.EventTime, output: Any, renderTimeMs: Long) {
        DiagLog.event("video", "primo fotogramma su ${output.javaClass.simpleName}")
    }

    override fun onDroppedVideoFrames(eventTime: AnalyticsListener.EventTime, droppedFrames: Int, elapsedMs: Long) {
        dropped += droppedFrames
        DiagLog.event("video", "persi $droppedFrames fotogrammi in $elapsedMs ms")
    }

    override fun onBandwidthEstimate(eventTime: AnalyticsListener.EventTime, totalLoadTimeMs: Int, totalBytesLoaded: Long, bitrateEstimate: Long) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastBandwidthAt < 30_000) return
        lastBandwidthAt = now
        DiagLog.event("rete", "stima ${bitrateEstimate / 1000} kbps")
    }

    override fun onVideoCodecError(eventTime: AnalyticsListener.EventTime, videoCodecError: Exception) {
        DiagLog.event("errore", "decoder video: ${videoCodecError.message}")
    }

    override fun onPlayerError(eventTime: AnalyticsListener.EventTime, error: PlaybackException) {
        DiagLog.event("errore", "player ${error.errorCodeName}: ${error.message}")
    }
}

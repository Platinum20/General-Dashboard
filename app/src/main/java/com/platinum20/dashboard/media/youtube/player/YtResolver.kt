package com.platinum20.dashboard.media.youtube.player

import android.text.Html
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.Page
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.localization.ContentCountry
import org.schabi.newpipe.extractor.localization.Localization
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.ContentAvailability
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamType
import org.schabi.newpipe.extractor.stream.VideoStream
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.services.youtube.YoutubeParsingHelper
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.comments.CommentsInfo
import org.schabi.newpipe.extractor.comments.CommentsInfoItem
import com.platinum20.dashboard.media.youtube.YtVideo
import org.schabi.newpipe.extractor.InfoItem
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler

/** Un video di YouTube pronto per il player nativo: indirizzi dei flussi e dati da mostrare. */
data class YtStream(
    val id: String,
    val title: String,
    val channel: String,
    val thumbnail: String,
    /** Video senza audio (qualità alta) da unire a [audioUrl]; null se c'è solo [muxedUrl]. */
    val videoUrl: String?,
    val audioUrl: String?,
    /** Video con l'audio incluso (qualità più bassa): riserva se l'unione non va. */
    val muxedUrl: String?,
    /** Dirette: flusso HLS. */
    val hlsUrl: String?,
    val height: Int,
    /** Qualità disponibili (altezza → video senza audio), dalla più alta. */
    val qualities: List<YtQuality> = emptyList(),
    val durationSec: Long = 0,
    /** Capitoli del video (i "minutaggi" della descrizione). */
    val chapters: List<YtChapter> = emptyList(),
    val views: Long = -1,
    val uploaded: String = "",
    val channelAvatar: String = "",
    val subscribers: Long = -1,
    val likes: Long = -1,
    val description: String = "",
    /** Manifest DASH con tutte le qualità: il player sceglie da solo la migliore che la rete regge. */
    val dashManifest: String? = null,
    val subtitles: List<YtSubtitle> = emptyList(),
    /** Video correlati, come li propone YouTube sotto al video. */
    val related: List<YtVideo> = emptyList(),
    /** Indirizzo del canale su YouTube: serve per aprire la pagina del canale toccandolo. */
    val channelUrl: String = "",
    /** Le miniature dei fotogrammi di YouTube per l'anteprima mentre si scorre nel video; null se non ci sono. */
    val storyboard: YtStoryboard? = null,
)

/**
 * Lo "storyboard" di YouTube: fogli di immagini con i fotogrammi del video in griglia, uno ogni
 * [msPerFrame]. È quello che usa YouTube per l'anteprima sulla barra; pure, così si prova.
 */
data class YtStoryboard(
    val urls: List<String>,
    val frameWidth: Int,
    val frameHeight: Int,
    val perRow: Int,
    val perColumn: Int,
    val total: Int,
    val msPerFrame: Int,
) {
    /** Dove sta il fotogramma: foglio, colonna e riga nella griglia. */
    data class Spot(val url: String, val column: Int, val row: Int)

    fun frameAt(positionMs: Long): Spot? {
        val perPage = perRow * perColumn
        if (urls.isEmpty() || perPage <= 0 || total <= 0 || msPerFrame <= 0) return null
        val index = (positionMs.coerceAtLeast(0) / msPerFrame).coerceAtMost(total - 1L).toInt()
        val page = (index / perPage).coerceAtMost(urls.size - 1)
        val inPage = index - page * perPage
        return Spot(urls[page], inPage % perRow, inPage / perRow)
    }
}

/** Una pagina dei video di un canale, dal più recente; [next] è null quando sono finiti. */
class YtChannelPage(val videos: List<YtVideo>, val tab: ListLinkHandler, val next: Page?)

/**
 * La testata di un canale come su YouTube (1.481): copertina, foto, iscritti, descrizione e le schede che ha
 * (Video, Shorts, Live, Playlist), per filtro di NewPipe ([ChannelTabs]).
 */
class YtChannelInfo(
    val id: String,
    val name: String,
    val avatar: String,
    val banner: String,
    /** -1 se il canale li nasconde. */
    val subscribers: Long,
    val description: String,
    val verified: Boolean,
    val tabs: Map<String, ListLinkHandler>,
)

/** Il contenuto di una scheda del canale: video (Shorts, Live) oppure playlist. */
data class YtChannelTabItems(val videos: List<YtVideo>, val playlists: List<com.platinum20.dashboard.media.youtube.YtPlaylist>)

data class YtQuality(val height: Int, val url: String)

/** Cosa serve per scaricare un video: le qualità H.264 senza audio (dalla più alta), l'audio M4A e il file unico. */
data class YtDownload(
    val title: String,
    val channel: String,
    val durationSec: Long,
    val live: Boolean,
    val videos: List<YtQuality>,
    val audioUrl: String?,
    val muxedUrl: String?,
)

data class YtChapter(val title: String, val startSec: Int)

/** [original] = nella lingua originale del video (quelli da accendere di default). */
data class YtSubtitle(val language: String, val label: String, val url: String, val auto: Boolean, val original: Boolean = false)

data class YtComment(
    val author: String,
    val text: String,
    val likes: Int,
    val date: String,
    val avatar: String,
    val replies: Int,
    val id: String = "",
    /** Pagina delle risposte (null se non ce ne sono). */
    val repliesPage: Page? = null,
    val pinned: Boolean = false,
    val hearted: Boolean = false,
    /** Il segno della pagina di commenti da cui viene (null = la prima): serve a ritrovarlo per Mi piace e risposte. */
    val source: String? = null,
)

/** [disabled]: l'autore ha spento i commenti (diverso da "ancora nessuno"). */
data class YtCommentPage(val comments: List<YtComment>, val next: Page?, val disabled: Boolean = false)

/** Stato dei commenti sotto il video: un errore di rete non deve sembrare "nessun commento". */
sealed interface YtComments {
    data object Loading : YtComments
    data object Failed : YtComments
    data object Empty : YtComments
    data class Loaded(val list: List<YtComment>) : YtComments

    companion object {
        /** null = richiesta ancora in corso. */
        fun from(result: Result<List<YtComment>>?): YtComments = when {
            result == null -> Loading
            result.isFailure -> Failed
            result.getOrThrow().isEmpty() -> Empty
            else -> Loaded(result.getOrThrow())
        }
    }
}

/**
 * Ricava i flussi di un video con NewPipe Extractor (lo stesso di NewPipe): niente pagina web,
 * niente pubblicità, il video si riproduce con il player di Android.
 */
object YtResolver {
    private const val MAX_HEIGHT = 1080
    @Volatile private var ready = false

    /**
     * Lingua chiesta a YouTube: "it" e basta. Con Localization("it", "IT") NewPipe mandava hl=it-IT, che YouTube
     * non conosce: rispondeva in inglese e traduceva da solo titoli e testi italiani (canali compresi, 1.571).
     */
    internal val LANGUAGE = Localization("it")

    private fun init() {
        if (ready) return
        synchronized(this) {
            if (!ready) {
                NewPipe.init(NewPipeDownloader(), LANGUAGE, ContentCountry("IT"))
                ready = true
            }
        }
    }

    fun videoId(link: String): String? =
        Regex("""(?:v=|youtu\.be/|shorts/|embed/|live/)([A-Za-z0-9_-]{11})""").find(link)?.groupValues?.get(1)

    /** Secondo da cui partire scritto nel link (t=90, t=90s, t=1m30s, t=1h2m3s, start=90); 0 se non c'è. */
    fun startSeconds(link: String): Long {
        val raw = Regex("""[?&#](?:t|start)=([0-9hms]+)""").find(link)?.groupValues?.get(1) ?: return 0
        raw.toLongOrNull()?.let { return it }
        val parts = Regex("""(\d+)([hms])""").findAll(raw).toList()
        if (parts.isEmpty()) return 0
        return parts.sumOf { m ->
            val n = m.groupValues[1].toLong()
            when (m.groupValues[2]) { "h" -> n * 3600; "m" -> n * 60; else -> n }
        }
    }

    /** Ricerca dei video senza API e senza quota: stessi risultati della ricerca di YouTube. */
    suspend fun search(query: String): List<YtVideo> = withContext(Dispatchers.IO) {
        init()
        val service = ServiceList.YouTube
        val handler = service.searchQHFactory.fromQuery(query, listOf(YoutubeSearchQueryHandlerFactory.VIDEOS), "")
        SearchInfo.getInfo(service, handler).relatedItems
            .filterIsInstance<StreamInfoItem>()
            .mapNotNull(::video)
    }

    /**
     * I canali che rispondono alla ricerca, come la scheda Canali di YouTube: per mostrarli in Cerca accanto
     * agli artisti di Spotify. Con il numero di iscritti (0 se YouTube non lo dice).
     */
    suspend fun searchChannels(query: String): List<Pair<com.platinum20.dashboard.media.youtube.YtChannel, Long>> = withContext(Dispatchers.IO) {
        init()
        val service = ServiceList.YouTube
        val handler = service.searchQHFactory.fromQuery(query, listOf(YoutubeSearchQueryHandlerFactory.CHANNELS), "")
        SearchInfo.getInfo(service, handler).relatedItems
            .filterIsInstance<org.schabi.newpipe.extractor.channel.ChannelInfoItem>()
            .mapNotNull { c ->
                val id = channelId(c.url) ?: return@mapNotNull null
                val image = c.thumbnails.maxByOrNull { it.height }?.url.orEmpty().let { if (it.startsWith("//")) "https:$it" else it }
                com.platinum20.dashboard.media.youtube.YtChannel(id, c.name.orEmpty(), image) to c.subscriberCount.coerceAtLeast(0)
            }
    }

    /**
     * Commenti del video come li ordina YouTube: senza [page] la prima pagina, con [page] la successiva
     * oppure le risposte a un commento (la pagina presa da [YtComment.repliesPage]).
     */
    suspend fun comments(id: String, page: Page? = null): YtCommentPage = withContext(Dispatchers.IO) {
        init()
        val url = "https://www.youtube.com/watch?v=$id"
        if (page == null) {
            val info = CommentsInfo.getInfo(ServiceList.YouTube, url)
            // Lista vuota per un errore di estrazione: deve dire "non riesco", non "nessun commento".
            if (info.relatedItems.isEmpty() && !info.isCommentsDisabled) info.errors.firstOrNull()?.let { throw it }
            YtCommentPage(info.relatedItems.map(::comment), info.nextPage, info.isCommentsDisabled)
        } else {
            val more = CommentsInfo.getMoreItems(ServiceList.YouTube, url, page)
            YtCommentPage(more.items.map { comment(it).copy(source = page.id) }, more.nextPage)
        }
    }

    /** L'id del canale (UC…) da un indirizzo come youtube.com/channel/UC…; null se non c'è. */
    fun channelId(url: String): String? = Regex("""/channel/(UC[A-Za-z0-9_-]{22})""").find(url)?.groupValues?.get(1)

    /**
     * Tutti i video di un canale (scheda Video, come sul canale in YouTube), una pagina alla volta:
     * senza [more] la prima, poi la successiva passando la pagina avuta prima. Il feed RSS ne dà solo 15.
     */
    suspend fun channelVideos(channelId: String, more: YtChannelPage? = null): YtChannelPage = withContext(Dispatchers.IO) {
        init()
        val service = ServiceList.YouTube
        val items: List<InfoItem>
        val tab: ListLinkHandler
        val next: Page?
        if (more?.next != null) {
            tab = more.tab
            val page = ChannelTabInfo.getMoreItems(service, tab, more.next)
            items = page.items
            next = page.nextPage
        } else {
            val info = ChannelInfo.getInfo(service, "https://www.youtube.com/channel/$channelId")
            tab = info.tabs.firstOrNull { ChannelTabs.VIDEOS in it.contentFilters }
                ?: throw IllegalStateException("Questo canale non ha video")
            val first = ChannelTabInfo.getInfo(service, tab)
            items = first.relatedItems
            next = first.nextPage
        }
        val videos = items.filterIsInstance<StreamInfoItem>().mapNotNull { item ->
            video(item)?.copy(
                channelId = channelId,
                published = runCatching { item.uploadDate?.offsetDateTime()?.toInstant() }.getOrNull(),
            )
        }
        YtChannelPage(videos, tab, next?.takeIf { videos.isNotEmpty() })
    }

    /** La testata del canale e le sue schede. */
    suspend fun channelInfo(channelId: String): YtChannelInfo = withContext(Dispatchers.IO) {
        init()
        val info = ChannelInfo.getInfo(ServiceList.YouTube, "https://www.youtube.com/channel/$channelId")
        val wanted = listOf(ChannelTabs.VIDEOS, ChannelTabs.SHORTS, ChannelTabs.LIVESTREAMS, ChannelTabs.PLAYLISTS)
        YtChannelInfo(
            id = channelId,
            name = info.name.orEmpty(),
            avatar = info.avatars.maxByOrNull { it.height }?.url.orEmpty(),
            banner = info.banners.maxByOrNull { it.width }?.url.orEmpty(),
            subscribers = info.subscriberCount,
            description = info.description.orEmpty(),
            verified = runCatching { info.isVerified }.getOrDefault(false),
            tabs = wanted.mapNotNull { filter -> info.tabs.firstOrNull { filter in it.contentFilters }?.let { filter to it } }.toMap(),
        )
    }

    /** La prima pagina di una scheda del canale (Shorts, Live, Playlist). */
    suspend fun channelTab(channelId: String, tab: ListLinkHandler): YtChannelTabItems = withContext(Dispatchers.IO) {
        init()
        val items = ChannelTabInfo.getInfo(ServiceList.YouTube, tab).relatedItems
        YtChannelTabItems(
            videos = items.filterIsInstance<StreamInfoItem>().mapNotNull { item ->
                video(item)?.copy(
                    channelId = channelId,
                    published = runCatching { item.uploadDate?.offsetDateTime()?.toInstant() }.getOrNull(),
                )
            },
            playlists = items.filterIsInstance<org.schabi.newpipe.extractor.playlist.PlaylistInfoItem>().mapNotNull { p ->
                val id = p.url.substringAfter("list=", "").substringBefore('&').takeIf { it.isNotBlank() } ?: return@mapNotNull null
                com.platinum20.dashboard.media.youtube.YtPlaylist(
                    id, p.name.orEmpty(), p.thumbnails.maxByOrNull { it.height }?.url.orEmpty(), p.streamCount.toInt().coerceAtLeast(0),
                )
            },
        )
    }

    private fun comment(c: CommentsInfoItem): YtComment {
        val raw = c.commentText?.content.orEmpty()
        return YtComment(
            id = c.commentId.orEmpty(),
            author = c.uploaderName.orEmpty(),
            text = YtText.decodeEntities(if ('<' in raw) Html.fromHtml(raw, Html.FROM_HTML_MODE_COMPACT).toString().trim() else raw),
            likes = c.likeCount.coerceAtLeast(0),
            date = c.textualUploadDate.orEmpty(),
            avatar = c.uploaderAvatars.maxByOrNull { it.height }?.url.orEmpty(),
            replies = c.replyCount.coerceAtLeast(0),
            repliesPage = c.replies,
            pinned = c.isPinned,
            hearted = c.isHeartedByUploader,
        )
    }

    private fun video(item: StreamInfoItem): YtVideo? {
        val id = videoId(item.url) ?: return null
        return YtVideo(
            id = id,
            title = YtText.decodeEntities(item.name.orEmpty()),
            channel = item.uploaderName.orEmpty(),
            channelId = "",
            published = null,
            isShort = item.isShortFormContent,
            durationSec = item.duration.toInt().coerceAtLeast(0),
            live = item.streamType == StreamType.LIVE_STREAM,
            channelAvatar = item.uploaderAvatars.maxByOrNull { it.height }?.url.orEmpty(),
            views = item.viewCount,
            uploadedText = item.textualUploadDate.orEmpty(),
            membersOnly = item.contentAvailability == ContentAvailability.MEMBERSHIP,
            liveEnded = item.streamType == StreamType.POST_LIVE_STREAM || item.streamType == StreamType.POST_LIVE_AUDIO_STREAM ||
                (item.streamType != StreamType.LIVE_STREAM && com.platinum20.dashboard.media.youtube.YtLive.ended(item.textualUploadDate.orEmpty())),
        )
    }

    /** [maxHeight]: qualità massima scelta (0 = la più alta fino a 1080p). */
    suspend fun resolve(link: String, maxHeight: Int = 0): YtStream = withContext(Dispatchers.IO) {
        init()
        val id = videoId(link) ?: throw IllegalArgumentException("Link di YouTube non valido")
        val info = streamInfo(id)
        val live = info.streamType == StreamType.LIVE_STREAM || info.streamType == StreamType.AUDIO_LIVE_STREAM

        val audios = info.audioStreams.filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
        // Video con più lingue: la traccia originale, mai un doppiaggio (prima a volte partiva in tedesco).
        val original = audios.filter { it.audioTrackType == null || it.audioTrackType == AudioTrackType.ORIGINAL }.ifEmpty { audios }
        val audio = original
            // L'audio M4A (AAC) va ovunque; a parità, il bitrate più alto.
            .sortedWith(compareByDescending<AudioStream> { it.format == MediaFormat.M4A }.thenByDescending { it.averageBitrate })
            .firstOrNull()
        val videos = info.videoOnlyStreams
            .filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && height(it.resolution) in 1..MAX_HEIGHT }
            // MP4 (H.264) prima: lo decodificano tutti i telefoni in hardware.
            .sortedWith(compareByDescending<VideoStream> { height(it.resolution) }.thenByDescending { it.format == MediaFormat.MPEG_4 })
            .distinctBy { height(it.resolution) }
        val video = videos.firstOrNull { maxHeight <= 0 || height(it.resolution) <= maxHeight } ?: videos.lastOrNull()
        val muxed = info.videoStreams
            .filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
            .maxByOrNull { height(it.resolution) }
        val subtitles = YtText.pickSubtitles(
            info.subtitles.orEmpty()
                .filter { it.isUrl && it.content.isNotBlank() }
                .map { sub ->
                    YtSubtitle(
                        language = sub.languageTag,
                        label = sub.languageTag,
                        url = sub.content.replace(Regex("&(fmt|tlang)=[^&]*"), "") + "&fmt=vtt",
                        auto = sub.isAutoGenerated,
                    )
                },
            original = audio?.audioLocale?.language ?: runCatching { info.languageInfo?.language }.getOrNull(),
        )

        YtStream(
            id = id,
            title = YtText.decodeEntities(info.name.orEmpty()),
            channel = info.uploaderName.orEmpty(),
            thumbnail = "https://i.ytimg.com/vi/$id/hqdefault.jpg",
            videoUrl = video?.content,
            audioUrl = audio?.content,
            muxedUrl = muxed?.content,
            hlsUrl = info.hlsUrl?.takeIf { live && it.isNotBlank() },
            height = video?.let { height(it.resolution) } ?: muxed?.let { height(it.resolution) } ?: 0,
            qualities = videos.map { YtQuality(height(it.resolution), it.content) },
            durationSec = info.duration,
            chapters = info.streamSegments.orEmpty().map { YtChapter(it.title.orEmpty(), it.startTimeSeconds) },
            views = info.viewCount,
            uploaded = info.textualUploadDate.orEmpty(),
            channelAvatar = info.uploaderAvatars.maxByOrNull { it.height }?.url.orEmpty(),
            subscribers = info.uploaderSubscriberCount,
            likes = info.likeCount,
            description = info.description?.content.orEmpty().let { raw ->
                YtText.decodeEntities(if ('<' in raw) Html.fromHtml(YtText.descriptionHtml(raw), Html.FROM_HTML_MODE_COMPACT).toString().trim() else raw)
            },
            dashManifest = if (live) null else dashManifest(info.videoOnlyStreams, audio, info.duration),
            subtitles = subtitles,
            related = info.relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull(::video),
            channelUrl = info.uploaderUrl.orEmpty(),
            storyboard = if (live) null else storyboard(info),
        ).also {
            if (it.hlsUrl == null && it.muxedUrl == null && (it.videoUrl == null || it.audioUrl == null) && it.audioUrl == null) {
                throw IllegalStateException("Questo video non si può riprodurre")
            }
        }
    }

    /** Lo storyboard più nitido che non sia enorme (YouTube ne dà di più grandezze). */
    private fun storyboard(info: StreamInfo): YtStoryboard? = runCatching {
        info.previewFrames.orEmpty()
            .filter { it.urls.isNotEmpty() && it.frameWidth in 1..400 && it.durationPerFrame > 0 }
            .maxByOrNull { it.frameWidth }
            ?.let { YtStoryboard(it.urls, it.frameWidth, it.frameHeight, it.framesPerPageX, it.framesPerPageY, it.totalCount, it.durationPerFrame) }
    }.getOrNull()

    /**
     * Canali consigliati per un canale (Antonio 15 dic): YouTube non dà più i "canali in evidenza", quindi si prendono
     * i canali dei video proposti accanto a un suo video, tolto il canale stesso, nell'ordine in cui compaiono.
     */
    suspend fun relatedChannels(videoId: String, skip: String, max: Int = 12): List<com.platinum20.dashboard.media.youtube.YtChannel> = withContext(Dispatchers.IO) {
        init()
        streamInfo(videoId).relatedItems.filterIsInstance<StreamInfoItem>().mapNotNull { item ->
            val id = channelId(item.uploaderUrl.orEmpty()) ?: return@mapNotNull null
            com.platinum20.dashboard.media.youtube.YtChannel(id, item.uploaderName.orEmpty(), item.uploaderAvatars.maxByOrNull { it.height }?.url.orEmpty())
        }.filter { it.id != skip && it.title.isNotBlank() }.distinctBy { it.id }.take(max)
    }

    /** Il canale di un video, letto dalla sua pagina: per "Vai al canale" quando la tessera non lo conosce (1.518). */
    suspend fun channelOf(videoId: String): com.platinum20.dashboard.media.youtube.YtChannel? = withContext(Dispatchers.IO) {
        val info = streamInfo(videoId)
        val id = channelId(info.uploaderUrl.orEmpty()) ?: return@withContext null
        com.platinum20.dashboard.media.youtube.YtChannel(
            id, info.uploaderName.orEmpty(), info.uploaderAvatars.maxByOrNull { it.height }?.url.orEmpty(),
        )
    }

    /**
     * I flussi per scaricare un video salvato (1.557, Antonio: in Full HD): video H.264 senza audio per ogni qualità
     * e audio M4A originale, da unire sul telefono in un MP4; [YtDownload.muxedUrl] = il file unico a 360p di riserva.
     */
    suspend fun forDownload(link: String): YtDownload = withContext(Dispatchers.IO) {
        init()
        val id = videoId(link) ?: throw IllegalArgumentException("Link di YouTube non valido")
        val info = streamInfo(id)
        val live = info.streamType == StreamType.LIVE_STREAM || info.streamType == StreamType.AUDIO_LIVE_STREAM
        val audios = info.audioStreams.filter {
            it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && it.format == MediaFormat.M4A
        }
        val audio = audios.filter { it.audioTrackType == null || it.audioTrackType == AudioTrackType.ORIGINAL }.ifEmpty { audios }
            .maxByOrNull { it.averageBitrate }
        val videos = info.videoOnlyStreams
            .filter {
                it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && it.format == MediaFormat.MPEG_4 &&
                    it.codec?.startsWith("avc") != false && height(it.resolution) in 1..MAX_HEIGHT
            }
            .sortedByDescending { height(it.resolution) }
            .distinctBy { height(it.resolution) }
            .map { YtQuality(height(it.resolution), it.content) }
        val muxed = info.videoStreams
            .filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
            .maxByOrNull { height(it.resolution) }
        YtDownload(
            title = YtText.decodeEntities(info.name.orEmpty()),
            channel = info.uploaderName.orEmpty(),
            durationSec = info.duration,
            live = live,
            videos = videos,
            audioUrl = audio?.content,
            muxedUrl = muxed?.content,
        )
    }

    /**
     * Il controllo "non sei un bot" di YouTube su reti condivise (4G) spesso passa al secondo colpo:
     * un solo nuovo tentativo poco dopo, poi l'errore. Mai a raffica, se no il blocco si allunga.
     */
    private suspend fun streamInfo(id: String): StreamInfo {
        val url = "https://www.youtube.com/watch?v=$id"
        return try {
            StreamInfo.getInfo(ServiceList.YouTube, url)
        } catch (e: Exception) {
            if (!YtErrors.isBotCheck(e)) throw e
            delay(1_500)
            StreamInfo.getInfo(ServiceList.YouTube, url)
        }
    }

    /**
     * Manifest DASH costruito dai flussi MP4 (H.264) di ogni qualità più l'audio scelto: con questo
     * ExoPlayer parte dalla qualità più alta e scende solo se la rete non ce la fa (come l'app di YouTube).
     * Null se mancano gli indici dei file (servono per saltare nel video) o c'è una sola qualità.
     */
    private fun dashManifest(videoOnly: List<VideoStream>, audio: AudioStream?, durationSec: Long): String? {
        if (audio == null || durationSec <= 0 || audio.format != MediaFormat.M4A || !hasIndex(audio.initEnd, audio.indexEnd)) return null
        val videos = videoOnly
            .filter {
                it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && it.format == MediaFormat.MPEG_4 &&
                    height(it.resolution) in 1..MAX_HEIGHT && hasIndex(it.initEnd, it.indexEnd) && it.bitrate > 0
            }
            .sortedByDescending { height(it.resolution) }
            .distinctBy { height(it.resolution) }
        if (videos.size < 2) return null
        val out = StringBuilder()
        out.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>")
        out.append("<MPD xmlns=\"urn:mpeg:dash:schema:mpd:2011\" profiles=\"urn:mpeg:dash:profile:isoff-on-demand:2011\"")
        out.append(" type=\"static\" minBufferTime=\"PT1.5S\" mediaPresentationDuration=\"PT${durationSec}S\"><Period>")
        out.append("<AdaptationSet id=\"0\" contentType=\"video\" mimeType=\"video/mp4\" subsegmentAlignment=\"true\">")
        videos.forEach { v ->
            val h = height(v.resolution)
            val w = v.width.takeIf { it > 0 } ?: (h * 16 / 9)
            out.append("<Representation id=\"v${v.itag}\" codecs=\"${xml(v.codec ?: "avc1.4d401f")}\" bandwidth=\"${v.bitrate}\" width=\"$w\" height=\"$h\"")
            if (v.fps > 0) out.append(" frameRate=\"${v.fps}\"")
            out.append(">").append(segment(v.content, v.initStart, v.initEnd, v.indexStart, v.indexEnd)).append("</Representation>")
        }
        out.append("</AdaptationSet>")
        out.append("<AdaptationSet id=\"1\" contentType=\"audio\" mimeType=\"audio/mp4\" subsegmentAlignment=\"true\">")
        out.append("<Representation id=\"a${audio.itag}\" codecs=\"${xml(audio.codec ?: "mp4a.40.2")}\" bandwidth=\"${audio.bitrate.takeIf { it > 0 } ?: 128_000}\">")
        out.append(segment(audio.content, audio.initStart, audio.initEnd, audio.indexStart, audio.indexEnd)).append("</Representation>")
        out.append("</AdaptationSet></Period></MPD>")
        return out.toString()
    }

    private fun segment(url: String, initStart: Int, initEnd: Int, indexStart: Int, indexEnd: Int) =
        "<BaseURL>${xml(url)}</BaseURL><SegmentBase indexRange=\"$indexStart-$indexEnd\">" +
            "<Initialization range=\"$initStart-$initEnd\"/></SegmentBase>"

    private fun xml(s: String) = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;")

    private fun hasIndex(initEnd: Int, indexEnd: Int) = initEnd > 0 && indexEnd > initEnd

    /** I server dei video vogliono lo stesso "client" (parametro c=) con cui sono stati chiesti i flussi. */
    fun userAgentFor(url: String): String {
        val client = Regex("""[?&]c=([A-Za-z_]+)""").find(url)?.groupValues?.get(1).orEmpty().uppercase()
        return when {
            client.startsWith("ANDROID") -> "com.google.android.youtube/19.44.38 (Linux; U; Android 14) gzip"
            client.startsWith("IOS") -> "com.google.ios.youtube/19.45.4 (iPhone16,2; U; CPU iOS 18_1_0 like Mac OS X;)"
            // Dal 2026 i flussi arrivano dal client visionOS: si usa lo stesso user agent di NewPipe.
            client.startsWith("VISIONOS") -> YoutubeParsingHelper.getVisionOsUserAgent(null)
            else -> NewPipeDownloader.USER_AGENT
        }
    }

    private fun height(resolution: String?): Int = resolution?.takeWhile { it.isDigit() }?.toIntOrNull() ?: 0
}

package eu.kanade.tachiyomi.animesource.model

import com.mrboomdev.awery.core.utils.PlatformSdk
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject
import okhttp3.Headers
import kotlin.concurrent.Volatile

@Serializable
@PlatformSdk
data class Track(
    val url: String,
    val lang: String
) {
    var ffmpegStreamArgs: List<Pair<String, String>> = emptyList()

    constructor(
        url: String,
        lang: String,
        ffmpegStreamArgs: List<Pair<String, String>>
    ) : this(url, lang) {
        this.ffmpegStreamArgs = ffmpegStreamArgs
    }

    @Suppress("UNUSED_PARAMETER")
    constructor(
        url: String,
        lang: String,
        ffmpegStreamArgs: List<Pair<String, String>>?,
        mask: Int,
        marker: kotlin.jvm.internal.DefaultConstructorMarker?
    ) : this(url, lang, if(mask and 4 != 0) emptyList() else ffmpegStreamArgs ?: emptyList())
}

@Serializable
enum class ChapterType {
    Opening,
    Ending,
    Recap,
    MixedOp,
    Other
}

@Serializable
data class TimeStamp(
    val start: Double,
    val end: Double,
    val name: String,
    val type: ChapterType = ChapterType.Other
)

@PlatformSdk
data class Video(
    val videoUrl: String = "",
    val videoTitle: String = "",
    val resolution: Int? = null,
    val bitrate: Int? = null,
    val headers: Headers? = null,
    val preferred: Boolean = false,
    val subtitleTracks: List<Track> = emptyList(),
    val audioTracks: List<Track> = emptyList(),
    val timestamps: List<TimeStamp> = emptyList(),
    val mpvArgs: List<Pair<String, String>> = emptyList(),
    val ffmpegStreamArgs: List<Pair<String, String>> = emptyList(),
    val ffmpegVideoArgs: List<Pair<String, String>> = emptyList(),
    val internalData: String = "",
    val initialized: Boolean = false
) {
    var memo: JsonObject = JsonObject(emptyMap())

    @Deprecated("Deprecated library stuff")
    val quality: String
        get() = videoTitle

    @Deprecated("Deprecated library stuff")
    var url: String
        get() = videoPageUrl
        set(value) { videoPageUrl = value }

    @Transient
    var videoPageUrl: String = ""

    /** Constructor used by extensions-lib 17+ which adds [memo]. */
    constructor(
        videoUrl: String,
        videoTitle: String,
        resolution: Int?,
        bitrate: Int?,
        headers: Headers?,
        preferred: Boolean,
        subtitleTracks: List<Track>,
        audioTracks: List<Track>,
        timestamps: List<TimeStamp>,
        mpvArgs: List<Pair<String, String>>,
        ffmpegStreamArgs: List<Pair<String, String>>,
        ffmpegVideoArgs: List<Pair<String, String>>,
        internalData: String,
        initialized: Boolean,
        memo: JsonObject
    ) : this(
        videoUrl = videoUrl,
        videoTitle = videoTitle,
        resolution = resolution,
        bitrate = bitrate,
        headers = headers,
        preferred = preferred,
        subtitleTracks = subtitleTracks,
        audioTracks = audioTracks,
        timestamps = timestamps,
        mpvArgs = mpvArgs,
        ffmpegStreamArgs = ffmpegStreamArgs,
        ffmpegVideoArgs = ffmpegVideoArgs,
        internalData = internalData,
        initialized = initialized
    ) {
        this.memo = memo
    }

    @Suppress("UNUSED_PARAMETER")
    constructor(
        videoUrl: String,
        videoTitle: String,
        resolution: Int?,
        bitrate: Int?,
        headers: Headers?,
        preferred: Boolean,
        subtitleTracks: List<Track>?,
        audioTracks: List<Track>?,
        timestamps: List<TimeStamp>?,
        mpvArgs: List<Pair<String, String>>?,
        ffmpegStreamArgs: List<Pair<String, String>>?,
        ffmpegVideoArgs: List<Pair<String, String>>?,
        internalData: String?,
        initialized: Boolean,
        memo: JsonObject?,
        mask: Int,
        marker: kotlin.jvm.internal.DefaultConstructorMarker?
    ) : this(
        videoUrl = if(mask and 1 != 0) "" else videoUrl,
        videoTitle = if(mask and 2 != 0) "" else videoTitle,
        resolution = if(mask and 4 != 0) null else resolution,
        bitrate = if(mask and 8 != 0) null else bitrate,
        headers = if(mask and 16 != 0) null else headers,
        preferred = if(mask and 32 != 0) false else preferred,
        subtitleTracks = if(mask and 64 != 0) emptyList() else subtitleTracks ?: emptyList(),
        audioTracks = if(mask and 128 != 0) emptyList() else audioTracks ?: emptyList(),
        timestamps = if(mask and 256 != 0) emptyList() else timestamps ?: emptyList(),
        mpvArgs = if(mask and 512 != 0) emptyList() else mpvArgs ?: emptyList(),
        ffmpegStreamArgs = if(mask and 1024 != 0) emptyList() else ffmpegStreamArgs ?: emptyList(),
        ffmpegVideoArgs = if(mask and 2048 != 0) emptyList() else ffmpegVideoArgs ?: emptyList(),
        internalData = if(mask and 4096 != 0) "" else internalData ?: "",
        initialized = if(mask and 8192 != 0) false else initialized,
        memo = if(mask and 16384 != 0) JsonObject(emptyMap()) else memo ?: JsonObject(emptyMap())
    )

    constructor(
        url: String,
        quality: String,
        videoUrl: String?,
        headers: Headers? = null,
        subtitleTracks: List<Track> = emptyList(),
        audioTracks: List<Track> = emptyList()
    ): this(
        videoTitle = quality,
        videoUrl = videoUrl ?: "null",
        headers = headers,
        subtitleTracks = subtitleTracks,
        audioTracks = audioTracks
    ) {
        videoPageUrl = url
    }

    @Transient
    @Volatile
    var status: State = State.QUEUE

    enum class State {
        QUEUE,
        LOAD_VIDEO,
        READY,
        ERROR
    }
}

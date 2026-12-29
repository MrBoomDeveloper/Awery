package eu.kanade.tachiyomi.animesource.model

import kotlinx.serialization.json.JsonObject
import kotlin.concurrent.Volatile

open class Hoster(
    val hosterUrl: String = "",
    val hosterName: String = "",
    val videoList: List<Video>? = null,
    val internalData: String = "",
    val lazy: Boolean = false
) {
    var memo: JsonObject = JsonObject(emptyMap())

    /** Constructor used by extensions-lib 17+ which adds [memo]. */
    constructor(
        hosterUrl: String,
        hosterName: String,
        videoList: List<Video>?,
        internalData: String,
        lazy: Boolean,
        memo: JsonObject
    ) : this(hosterUrl, hosterName, videoList, internalData, lazy) {
        this.memo = memo
    }

    @Suppress("UNUSED_PARAMETER")
    constructor(
        hosterUrl: String?,
        hosterName: String?,
        videoList: List<Video>?,
        internalData: String?,
        lazy: Boolean,
        memo: JsonObject?,
        mask: Int,
        marker: kotlin.jvm.internal.DefaultConstructorMarker?
    ) : this(
        hosterUrl = if(mask and 1 != 0) "" else hosterUrl ?: "",
        hosterName = if(mask and 2 != 0) "" else hosterName ?: "",
        videoList = if(mask and 4 != 0) null else videoList,
        internalData = if(mask and 8 != 0) "" else internalData ?: "",
        lazy = if(mask and 16 != 0) false else lazy,
        memo = if(mask and 32 != 0) JsonObject(emptyMap()) else memo ?: JsonObject(emptyMap())
    )

    @Transient
    @Volatile
    var status: State = State.IDLE

    enum class State {
        IDLE,
        LOADING,
        READY,
        ERROR
    }

    fun copy(
        hosterUrl: String = this.hosterUrl,
        hosterName: String = this.hosterName,
        videoList: List<Video>? = this.videoList,
        internalData: String = this.internalData,
        lazy: Boolean = this.lazy
    ) = Hoster(hosterUrl, hosterName, videoList, internalData, lazy).also {
        it.memo = memo
    }

    companion object {
        const val NO_HOSTER_LIST = "no_hoster_list"

        fun List<Video>.toHosterList() = listOf(Hoster(
            hosterUrl = "",
            hosterName = NO_HOSTER_LIST,
            videoList = this
        ))
    }
}

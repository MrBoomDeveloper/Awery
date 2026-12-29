package eu.kanade.tachiyomi.animesource.model

import com.mrboomdev.awery.core.utils.PlatformSdk
import kotlinx.serialization.json.JsonObject
import java.io.Serializable

@PlatformSdk
interface SEpisode: Serializable {
    @PlatformSdk
    var url: String

    @PlatformSdk
    var name: String

    @Suppress("PropertyName")
    @PlatformSdk
    var date_upload: Long

    @Suppress("PropertyName")
    @PlatformSdk
    var episode_number: Float

    @PlatformSdk
    var fillermark: Boolean

    @PlatformSdk
    var scanlator: String?

    @PlatformSdk
    var summary: String?

    @Suppress("PropertyName")
    @PlatformSdk
    var preview_url: String?

    @PlatformSdk
    var memo: JsonObject

    companion object {
        @PlatformSdk
        fun create(): SEpisode = SEpisodeImpl()
    }
}

private class SEpisodeImpl: SEpisode {
    override lateinit var url: String
    override lateinit var name: String
    override var date_upload: Long = 0
    override var episode_number: Float = -1F
    override var fillermark: Boolean = false
    override var scanlator: String? = null
    override var summary: String? = null
    override var preview_url: String? = null
    override var memo: JsonObject = JsonObject(emptyMap())
}

@kotlinx.serialization.Serializable
data class SerializableSEpisode(
    val url: String,
    val name: String,
    val date_upload: Long = 0,
    val episode_number: Float = -1F,
    val fillermark: Boolean = false,
    val scanlator: String? = null,
    val summary: String? = null,
    val preview_url: String? = null,
    val memo: JsonObject = JsonObject(emptyMap())
)

fun SEpisode.toSerializable() = SerializableSEpisode(
    url = url,
    name = name,
    date_upload = date_upload,
    episode_number = episode_number,
    fillermark = fillermark,
    scanlator = scanlator,
    summary = summary,
    preview_url = preview_url,
    memo = memo
)

fun SerializableSEpisode.toSEpisode(): SEpisode = SEpisode.create().also { episode ->
    episode.url = url
    episode.name = name
    episode.date_upload = date_upload
    episode.episode_number = episode_number
    episode.fillermark = fillermark
    episode.scanlator = scanlator
    episode.summary = summary
    episode.preview_url = preview_url
    episode.memo = memo
}

package eu.kanade.tachiyomi.animesource

import com.mrboomdev.awery.core.utils.PlatformSdk
import eu.kanade.tachiyomi.animesource.model.AnimeFilterList
import eu.kanade.tachiyomi.animesource.model.AnimeRelation
import eu.kanade.tachiyomi.animesource.model.AnimesPage
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.model.SAnimeEpisodeUpdate
import eu.kanade.tachiyomi.animesource.model.SAnimeSeasonUpdate
import eu.kanade.tachiyomi.animesource.model.SEpisode
import eu.kanade.tachiyomi.animesource.model.Video
import eu.kanade.tachiyomi.util.awaitSingle
import rx.Observable

/**
 * A basic interface for creating a source. It could be an online source, a local source, etc.
 */
@PlatformSdk
interface AnimeSource {

    /**
     * ID for the source. Must be unique.
     */
    @PlatformSdk
    val id: Long

    /**
     * Name of the source.
     */
    @PlatformSdk
    val name: String

    val lang: String
        get() = ""

    /**
     * Whether the source has support for latest updates.
     */
    @PlatformSdk
    val supportsLatest: Boolean
        get() = false

    /**
     * Returns the list of filters for the source.
     */
    @PlatformSdk
    fun getFilterList(): AnimeFilterList = AnimeFilterList()

    /**
     * Get a page with a list of anime.
     *
     * @since extensions-lib 14
     */
    @PlatformSdk
    suspend fun getPopularAnime(page: Int): AnimesPage {
        throw UnsupportedOperationException("Not used")
    }

    /**
     * Get a page with a list of latest anime updates.
     *
     * @since extensions-lib 14
     */
    @PlatformSdk
    suspend fun getLatestUpdates(page: Int): AnimesPage {
        throw UnsupportedOperationException("Not used")
    }

    /**
     * Get a page with a list of anime.
     *
     * @since extensions-lib 14
     */
    @PlatformSdk
    suspend fun getSearchAnime(
        page: Int,
        query: String,
        filters: AnimeFilterList
    ): AnimesPage {
        throw UnsupportedOperationException("Not used")
    }

    /**
     * Fetches updated information for an anime.
     *
     * @since extensions-lib 17
     */
    @PlatformSdk
    suspend fun getAnimeEpisodeUpdate(
        anime: SAnime,
        episodes: List<SEpisode>,
        fetchDetails: Boolean,
        fetchEpisodes: Boolean
    ): SAnimeEpisodeUpdate {
        val updated = if(fetchDetails) getAnimeDetails(anime) else anime
        val newEpisodes = if(fetchEpisodes) getEpisodeList(updated) else episodes
        return SAnimeEpisodeUpdate(updated, newEpisodes)
    }

    /**
     * Fetches updated information for an anime.
     *
     * @since extensions-lib 17
     */
    @PlatformSdk
    suspend fun getAnimeSeasonUpdate(
        anime: SAnime,
        seasons: List<SAnime>,
        fetchDetails: Boolean,
        fetchSeasons: Boolean
    ): SAnimeSeasonUpdate {
        val updated = if(fetchDetails) getAnimeDetails(anime) else anime
        val newSeasons = if(fetchSeasons) getSeasonList(updated) else seasons
        return SAnimeSeasonUpdate(updated, newSeasons)
    }

    /**
     * Whether this source supports related anime list for an entry.
     *
     * @since extensions-lib 17
     */
    @PlatformSdk
    val supportsRelatedAnime: Boolean
        get() = false

    /**
     * Get anime related to [anime], grouped by relation label.
     *
     * @since extensions-lib 17
     */
    @PlatformSdk
    suspend fun getRelatedAnimeList(anime: SAnime): List<AnimeRelation> {
        val related = fetchRelatedAnimeList(anime)
        return if(related.isEmpty()) emptyList() else listOf(AnimeRelation("", related))
    }

    /**
     * Get the updated details for a anime.
     *
     * @since extensions-lib 1.5
     * @param anime the anime to update.
     * @return the updated anime.
     */
    @Suppress("DEPRECATION")
    @PlatformSdk
    suspend fun getAnimeDetails(anime: SAnime): SAnime {
        return fetchAnimeDetails(anime).awaitSingle()
    }

    /**
     * Get all the available episodes for a anime.
     *
     * @since extensions-lib 1.5
     * @param anime the anime to update.
     * @return the episodes for the anime.
     */
    @Suppress("DEPRECATION")
    @PlatformSdk
    suspend fun getEpisodeList(anime: SAnime): List<SEpisode> {
        return fetchEpisodeList(anime).awaitSingle()
    }

    /**
     * Get all the available seasons for an anime.
     *
     * @since extensions-lib 16
     */
    @PlatformSdk
    suspend fun getSeasonList(anime: SAnime): List<SAnime> = emptyList()

    /**
     * Get the list of hoster for an episode. The first hoster in the list should
     * be the preferred hoster.
     *
     * @since extensions-lib 16
     * @param episode the episode.
     * @return the hosters for the episode.
     */
    @PlatformSdk
    suspend fun getHosterList(episode: SEpisode): List<Hoster> = throw IllegalStateException("Not used")

    /**
     * Get the list of videos for a hoster.
     *
     * @since extensions-lib 16
     * @param hoster the hoster.
     * @return the videos for the hoster.
     */
    @PlatformSdk
    suspend fun getVideoList(hoster: Hoster): List<Video> = throw IllegalStateException("Not used")

    /**
     * Get the list of videos a episode has. Pages should be returned
     * in the expected order; the index is ignored.
     *
     * @since extensions-lib 1.5
     * @param episode the episode.
     * @return the videos for the episode.
     */
    @Suppress("DEPRECATION")
    @PlatformSdk
    suspend fun getVideoList(episode: SEpisode): List<Video> {
        return fetchVideoList(episode).awaitSingle()
    }

    @PlatformSdk
    suspend fun resolveVideo(video: Video): Video? = video

    @Deprecated(
        "Use the non-RxJava API instead",
        ReplaceWith("getAnimeDetails"),
    )
    @PlatformSdk
    fun fetchAnimeDetails(anime: SAnime): Observable<SAnime> =
        throw IllegalStateException("Not used")

    @Deprecated(
        "Use the non-RxJava API instead",
        ReplaceWith("getEpisodeList"),
    )
    @PlatformSdk
    fun fetchEpisodeList(anime: SAnime): Observable<List<SEpisode>> =
        throw IllegalStateException("Not used")

    @Deprecated(
        "Use the non-RxJava API instead",
        ReplaceWith("getVideoList"),
    )
    @PlatformSdk
    fun fetchVideoList(episode: SEpisode): Observable<List<Video>> =
        throw IllegalStateException("Not used")

    /**
     * Get all the available related animes for a anime.
     * Normally it's not needed to override this method.
     *
     * @since komikku/extensions-lib 1.6
     * @param anime the current anime to get related animes.
     * @return a list of <keyword, related animes>
     * @throws UnsupportedOperationException if a source doesn't support related animes.
     */
    @PlatformSdk
    suspend fun getRelatedAnimeList(
        anime: SAnime,
        exceptionHandler: (Throwable) -> Unit,
        pushResults: suspend (relatedAnime: Pair<String, List<SAnime>>, completed: Boolean) -> Unit,
    ): Unit = throw UnsupportedOperationException()

    @PlatformSdk
    suspend fun fetchRelatedAnimeList(anime: SAnime): List<SAnime> = emptyList()
}

package com.mrboomdev.awery.extension.loaders.yomi

import com.mrboomdev.awery.core.utils.deserialize
import com.mrboomdev.awery.core.utils.serialize
import com.mrboomdev.awery.extension.sdk.BooleanPreference
import com.mrboomdev.awery.extension.sdk.Either
import com.mrboomdev.awery.extension.sdk.Extension
import com.mrboomdev.awery.extension.sdk.ExtensionLoadException
import com.mrboomdev.awery.extension.sdk.Feed
import com.mrboomdev.awery.extension.sdk.Preference
import com.mrboomdev.awery.extension.sdk.Image
import com.mrboomdev.awery.extension.sdk.LabelPreference
import com.mrboomdev.awery.extension.sdk.Media
import com.mrboomdev.awery.extension.sdk.PreferenceGroup
import com.mrboomdev.awery.extension.sdk.Results
import com.mrboomdev.awery.extension.sdk.SelectPreference
import com.mrboomdev.awery.extension.sdk.StringPreference
import com.mrboomdev.awery.extension.sdk.TriStatePreference
import com.mrboomdev.awery.extension.sdk.Video
import com.mrboomdev.awery.extension.sdk.WatchVariant
import com.mrboomdev.awery.extension.sdk.modules.CatalogModule
import com.mrboomdev.awery.extension.sdk.modules.WatchModule
import eu.kanade.tachiyomi.animesource.AnimeCatalogueSource
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.model.AnimeFilter
import eu.kanade.tachiyomi.animesource.model.FetchType
import eu.kanade.tachiyomi.animesource.model.Hoster
import eu.kanade.tachiyomi.animesource.model.SAnime
import eu.kanade.tachiyomi.animesource.model.SerializableSAnime
import eu.kanade.tachiyomi.animesource.model.SerializableSEpisode
import eu.kanade.tachiyomi.animesource.model.SEpisode
import eu.kanade.tachiyomi.animesource.model.toSAnime
import eu.kanade.tachiyomi.animesource.model.toSEpisode
import eu.kanade.tachiyomi.animesource.model.toSerializable
import eu.kanade.tachiyomi.animesource.online.AnimeHttpSource
import kotlinx.serialization.json.Json
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

class AniyomiSource(
    private val extension: Extension,
    val source: AnimeSource,
    override val isNsfw: Boolean
): Extension {
    override val name: String
        get() = source.name
    
    override val id: String
        get() = "${extension.id}_${source.id}"

    override val version: String
        get() = extension.version

    override val lang: String?
        get() = source.lang.takeIf { it != "all" }

    override val webpage: String?
        get() = if(source is AnimeHttpSource) {
            source.baseUrl
        } else null
    
    override val icon: Image?
        get() = extension.icon

    override val loadException: ExtensionLoadException?
        get() = null

    @OptIn(ExperimentalEncodingApi::class)
    override fun createModules() = buildList {
        if(source is AnimeCatalogueSource) {
            add(object : CatalogModule {
                override suspend fun getDefaultFilters(): List<Preference<*>> {
                    return source.getFilterList().list.toAweryFilters() + 
                            StringPreference(
                                key = "ANIYOMI_QUERY", 
                                name = "Query", 
                                value = "",
                                role = Preference.Role.QUERY
                            )
                }

                override suspend fun search(
                    filters: List<Preference<*>>,
                    page: Int
                ): Results<Media> {
                    return source.getSearchAnime(
                        page = page,
                        query = filters.firstOrNull { it.role == Preference.Role.QUERY }?.value?.toString().orEmpty(),
                        filters = source.getFilterList().apply { 
                            applyAweryFilters(filters)
                        }
                    ).let { page ->
                        Results(page.animes.distinctBy { it.url }.map { anime -> 
                            anime.toMedia(source, isNsfw) 
                        }, page.hasNextPage)
                    }
                }

                override suspend fun updateMedia(media: Media): Media {
                    return media.toSAnime().let { anime ->
                        source.getAnimeDetails(anime).toMedia(source, isNsfw, anime)
                    }
                }

                override suspend fun getFeeds(page: Int): Results<Feed> {
                    return Results(buildList {
                        if(source.supportsLatest) {
                            add(Feed("latest", "Latest"))
                        }

                        add(Feed("popular", "Popular"))
                    }, false)
                }

                override suspend fun loadFeed(feed: Feed, page: Int): Results<Media> {
                    return when(feed.id) {
                        "latest" -> source.getLatestUpdates(page)
                        "popular" -> source.getPopularAnime(page)
                        else -> throw IllegalArgumentException("Unknown feed: ${feed.id}!")
                    }.let { page ->
                        Results(page.animes.distinctBy { it.url }.map { anime ->
                            anime.toMedia(source, isNsfw) 
                        }, page.hasNextPage)
                    }
                }
            })
        }

        add(object : WatchModule {
            val TYPE_SEASON = "__SEASON__"
            val TYPE_EPISODE = "__EPISODE__"
            val TYPE_VIDEO = "__VIDEO__"

            suspend fun buildEpisodeVariants(episodes: List<SEpisode>): Results<WatchVariant> {
                return Results(episodes.map { episode ->
                    WatchVariant(
                        id = TYPE_EPISODE + Base64.encode(Json.encodeToString(episode.toSerializable()).encodeToByteArray()),
                        releaseDate = episode.date_upload,
                        number = episode.episode_number,
                        title = episode.name,
                        type = WatchVariant.Type.EPISODE
                    )
                }, false)
            }

            override suspend fun watch(media: Media, page: Int): Either<Video, Results<WatchVariant>> {
                val anime = media.toSAnime()

                if(anime.fetch_type == FetchType.Seasons) {
                    val seasons = runCatching {
                        source.getSeasonList(anime)
                    }.getOrDefault(emptyList())

                    if(seasons.isNotEmpty()) {
                        return Either.second(Results(seasons.map { season ->
                            WatchVariant(
                                id = TYPE_SEASON + Base64.encode(Json.encodeToString(season.toSerializable()).encodeToByteArray()),
                                number = season.season_number.toFloat().takeIf { it >= 0f },
                                title = season.title,
                                type = WatchVariant.Type.SEASON
                            )
                        }, false))
                    }
                }

                return Either.second(buildEpisodeVariants(source.getEpisodeList(anime)))
            }

            @Suppress("DEPRECATION")
            override suspend fun watch(
                watchVariant: WatchVariant,
                page: Int
            ): Either<Video, Results<WatchVariant>> {
                return when {
                    watchVariant.id.startsWith(TYPE_SEASON) -> {
                        val encodedAnime = watchVariant.id.substringAfter(TYPE_SEASON)
                        val season = Json.decodeFromString<SerializableSAnime>(
                            Base64.decode(encodedAnime).decodeToString()
                        ).toSAnime()
                        Either.second(buildEpisodeVariants(source.getEpisodeList(season)))
                    }

                    watchVariant.id.startsWith(TYPE_EPISODE) -> {
                        val encodedEpisode = watchVariant.id.substringAfter(TYPE_EPISODE)
                        val episode = Json.decodeFromString<SerializableSEpisode>(
                            Base64.decode(encodedEpisode).decodeToString()
                        ).toSEpisode()

                        val hosters = runCatching {
                            source.getHosterList(episode)
                        }.getOrDefault(emptyList())

                        val videos = mutableListOf<Pair<String?, eu.kanade.tachiyomi.animesource.model.Video>>()

                        if(hosters.isNotEmpty()) {
                            for(hoster in hosters) {
                                val hosterVideos = hoster.videoList ?: runCatching {
                                    source.getVideoList(hoster)
                                }.getOrDefault(emptyList())

                                val prefix = hoster.hosterName.takeIf {
                                    it.isNotBlank() && it != Hoster.NO_HOSTER_LIST
                                }

                                hosterVideos.forEach { videos.add(prefix to it) }
                            }
                        }

                        if(videos.isEmpty()) {
                            runCatching {
                                source.getVideoList(episode)
                            }.getOrDefault(emptyList()).forEach { videos.add(null to it) }
                        }

                        val variants = videos.mapNotNull { (prefix, original) ->
                            val animeVideo = if(!original.initialized) {
                                runCatching {
                                    source.resolveVideo(original)
                                }.getOrNull() ?: original.takeIf { it.videoUrl.isNotBlank() }
                            } else original

                            animeVideo ?: return@mapNotNull null
                            val videoUrl = animeVideo.videoUrl.takeIf { it.isNotBlank() }
                                ?: animeVideo.videoPageUrl.takeIf { it.isNotBlank() }
                                ?: return@mapNotNull null

                            val aweryVideo = Video(
                                url = videoUrl,
                                title = animeVideo.videoTitle.takeIf { it.isNotBlank() },
                                headers = animeVideo.headers?.toMap() ?: emptyMap(),

                                subtitleTracks = animeVideo.subtitleTracks.map { track ->
                                    Video.Track(url = track.url, locale = track.lang)
                                },

                                audioTracks = animeVideo.audioTracks.map { track ->
                                    Video.Track(url = track.url, locale = track.lang)
                                },
                            )

                            WatchVariant(
                                id = TYPE_VIDEO + Json.encodeToString(aweryVideo),
                                title = listOfNotNull(prefix, animeVideo.videoTitle.takeIf { it.isNotBlank() })
                                    .joinToString(" - ")
                                    .ifBlank { "Video" },
                                type = WatchVariant.Type.QUALITY
                            )
                        }

                        Either.second(Results(variants, false))
                    }

                    watchVariant.id.startsWith(TYPE_VIDEO) -> {
                        Either.first(Json.decodeFromString(watchVariant.id.substringAfter(TYPE_VIDEO)))
                    }

                    else -> throw IllegalArgumentException("Unknown watch variant type! ${watchVariant.id}")
                }
            }
        })
    }
}

private fun Collection<AnimeFilter<*>>.toAweryFilters(): List<Preference<*>> = mapNotNull { filter ->
	when(filter) {
        is AnimeFilter.CheckBox -> BooleanPreference(
            key = filter.name,
            value = filter.state
        )
        
        is AnimeFilter.Text -> StringPreference(
            key = filter.name,
            value = filter.state
        )
        
        is AnimeFilter.TriState -> TriStatePreference(
            key = filter.name,
            value = when {
                filter.isIncluded() -> TriStatePreference.State.INCLUDED
                filter.isExcluded() -> TriStatePreference.State.EXCLUDED
                else -> TriStatePreference.State.NONE
            }
        )
        
        is AnimeFilter.Select<*> -> SelectPreference(
            key = filter.name,
            value = filter.state.toString(),
            values = filter.values.mapIndexed { index, value -> 
                SelectPreference.Item(
                    key = index.toString(),
                    name = value.toString()
                )
            }
        )
        
        is AnimeFilter.Sort -> SelectPreference(
            key = filter.name,
                
            value = filter.state?.let { selected ->
                buildString {
                    append(selected.index)
                    append(if(selected.ascending) "_asc_" else "_desc_")
                }
            } ?: "0_desc_",
                
            values = filter.values.flatMapIndexed { index, value ->
                listOf(
                    SelectPreference.Item(
                        key = index.toString() + "_desc_",
                        name = "$value descending"
                    ),

                    SelectPreference.Item(
                        key = index.toString() + "_asc_",
                        name = "$value ascending"
                    )
                )
            }
        )
        
        is AnimeFilter.Group<*> -> PreferenceGroup(
            key = filter.name,
            items = filter.state.let {
                @Suppress("UNCHECKED_CAST")
                it as Collection<AnimeFilter<*>>
            }.toAweryFilters()
        )
        
        is AnimeFilter.Header -> LabelPreference(filter.name)
        
        is AnimeFilter.Separator -> null
    }
}

private fun Collection<AnimeFilter<*>>.applyAweryFilters(filters: Collection<Preference<*>>) {
    val filtersByKey = filters.associateBy { it.key }

    forEach { filter ->
        when(filter) {
            is AnimeFilter.CheckBox -> {
                (filtersByKey[filter.name] as? BooleanPreference)?.let {
                    filter.state = it.value
                }
            }

            is AnimeFilter.Text -> {
                (filtersByKey[filter.name] as? StringPreference)?.let {
                    filter.state = it.value
                }
            }

            is AnimeFilter.Select<*> -> {
                (filtersByKey[filter.name] as? SelectPreference)?.value?.toIntOrNull()?.let {
                    filter.state = it
                }
            }
            
            is AnimeFilter.Sort -> {
                (filtersByKey[filter.name] as? SelectPreference)?.value?.let { value ->
                    val isAscending = value.endsWith("_asc_")
                    val index = value.substringBefore("_").toIntOrNull() ?: return@let
                    filter.state = AnimeFilter.Sort.Selection(index, isAscending)
                }
            }

            is AnimeFilter.TriState -> {
                (filtersByKey[filter.name] as? TriStatePreference)?.let {
                    filter.state = when(it.value) {
                        TriStatePreference.State.INCLUDED -> AnimeFilter.TriState.STATE_INCLUDE
                        TriStatePreference.State.EXCLUDED -> AnimeFilter.TriState.STATE_EXCLUDE
                        TriStatePreference.State.NONE -> AnimeFilter.TriState.STATE_IGNORE
                    }
                }
            }
            
            is AnimeFilter.Group<*> -> {
                val aweryFiltersGroup = (filtersByKey[filter.name] as? PreferenceGroup)?.items
                    ?: return@forEach
                
                val aniyomiFiltersGroup = filter.state.let {
                    @Suppress("UNCHECKED_CAST")
                    it as Collection<AnimeFilter<*>>
                }
                
                aniyomiFiltersGroup.applyAweryFilters(aweryFiltersGroup)
            }
            
            is AnimeFilter.Header, is AnimeFilter.Separator -> {}
        }
    }
}
package eu.kanade.tachiyomi.animesource.model

/**
 * A named group of anime related to a specific anime entry.
 */
class AnimeRelation(
    val name: String,
    val animes: List<SAnime>,
)

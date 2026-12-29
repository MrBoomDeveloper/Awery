package com.mrboomdev.awery.ui.screens.home

import androidx.compose.runtime.mutableStateListOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.mrboomdev.awery.core.Awery
import com.mrboomdev.awery.core.utils.NothingFoundException
import com.mrboomdev.awery.core.utils.collection.iterateMutable
import com.mrboomdev.awery.core.utils.collection.replace
import com.mrboomdev.awery.core.utils.launchTrying
import com.mrboomdev.awery.data.AgeRating
import com.mrboomdev.awery.data.database.database
import com.mrboomdev.awery.data.settings.AwerySettings
import com.mrboomdev.awery.extension.loaders.Extensions
import com.mrboomdev.awery.extension.loaders.Extensions.get
import com.mrboomdev.awery.extension.sdk.Extension
import com.mrboomdev.awery.extension.sdk.Feed
import com.mrboomdev.awery.extension.sdk.Media
import com.mrboomdev.awery.extension.sdk.Results
import com.mrboomdev.awery.extension.sdk.modules.CatalogModule
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

class HomeViewModel: ViewModel() {
	private val reloadJobs = mutableListOf<Job>()
	private var mainJob: Job? = null
	
	private val _isLoading = MutableStateFlow(true)
	val isLoading = _isLoading.asStateFlow()
	
	private val _isReloading = MutableStateFlow(false)
	val isReloading = _isReloading.asStateFlow()

	private val _loadedFeeds = mutableStateListOf<Triple<Extension, Feed, Results<Media>>>()
	val loadedFeeds: List<Triple<Extension, Feed, Results<Media>>> = _loadedFeeds

	private val _failedFeeds = mutableStateListOf<Triple<Extension, Feed, Throwable>>()
	val failedFeeds: List<Triple<Extension, Feed, Throwable>> = _failedFeeds
	
	init {
		mainJob = viewModelScope.launch(Dispatchers.Default) {
			load(useCache = true)
		}
	}
	
	/**
	 * Hide a media item in the given feed.
	 * @param feed the feed to hide the media item from
	 * @param media the media item to hide
	 * @return a pair containing the index of the feed and the index of the media item
	 */
	fun hideMedia(feed: Feed, media: Media): Pair<Int, Int>? {
		val feedIndex = _loadedFeeds.indexOfFirst {
			it.second == feed 
		}
		
		if(feedIndex == -1) return null
		
		_loadedFeeds[feedIndex].also { og ->
			val mediaIndex = og.third.items.indexOfFirst { 
				it == media 
			}
			
			_loadedFeeds[feedIndex] = og.copy(
				third = og.third.copy(
					items = og.third.items.filter { 
						it != media
					}.also { filtered ->
						if(filtered.isEmpty()) {
							_loadedFeeds.remove(og)
							return feedIndex to mediaIndex
						}
					}
				)
			)
			
			return feedIndex to mediaIndex
		}
	}
	
	fun addMedia(
		extension: Extension,
		feed: Feed,
		media: Media,
		feedIndex: Int,
		mediaIndex: Int
	) {
		val feedKey = _loadedFeeds.indexOfFirst {
			it.second == feed
		}.takeUnless { it == -1 }
		
		val safeFeedIndex = feedIndex.coerceIn(0, _loadedFeeds.size)

		if(feedKey == null) {
			_loadedFeeds.add(
				safeFeedIndex, Triple(
					extension, 
					feed, 
					Results(
						items = listOf(media), 
						hasNextPage = false
					)
				)
			)
			
			return
		}
		
		_loadedFeeds[feedKey].also { og ->
			_loadedFeeds[feedKey] = og.copy(
				third = og.third.copy(
					items = og.third.items.toMutableList().apply { 
						add(mediaIndex.coerceIn(0, size), media)
					}
				)
			)
		}
	}
	
	fun reload() {
		mainJob?.cancel()
		
		reloadJobs.iterateMutable { 
			it.cancel()
			remove()
		}

		mainJob = viewModelScope.launch(Dispatchers.Default) {
			_isReloading.emit(true)
			load(useCache = false)
		}
	}
	
	fun reloadFeed(
		extension: Extension, 
		feed: Feed,
		onResult: (feedIndex: Int?) -> Unit
	) {
		val key = _failedFeeds.first { it.first == extension && it.second == feed }
		
		viewModelScope.launchTrying(Dispatchers.Default, onCatch = {
			if(it is CancellationException) return@launchTrying
			_failedFeeds.replace(key, Triple(extension, feed, it))
			onResult(null)
		}) {
			val results = extension.get<CatalogModule>()!!.loadFeed(feed).apply {
				if(items.isEmpty()) throw NothingFoundException("Feed loaded with 0 results.")
			}

			val index = _loadedFeeds.size
			_loadedFeeds.add(index, Triple(extension, feed, results))
			_failedFeeds -= key
			onResult(index)
		}.apply { 
			reloadJobs += this

			invokeOnCompletion {
				viewModelScope.launch {
					reloadJobs.remove(this@apply)
				}
			}
		}
	}
	
	@OptIn(ExperimentalCoroutinesApi::class)
	private suspend fun load(useCache: Boolean) {
		_isLoading.emit(true)
		var didCleanup = false
		
		fun cleanupStuffIfNeeded() {
			if(didCleanup) return
			didCleanup = true
			
			_loadedFeeds.clear()
			_failedFeeds.clear()
		}
		
		try {
		Extensions.getAll<CatalogModule>(enabled = true)
			.filter { extension ->
				when(AwerySettings.adultContent.value) {
					AwerySettings.AdultContent.SHOW -> true
					AwerySettings.AdultContent.HIDE -> !extension.isNsfw
					AwerySettings.AdultContent.ONLY -> extension.isNsfw
				}
			}.map { extension ->
				extension.get<CatalogModule>()!!.let { feedsModule ->
					Triple(extension, feedsModule, feedsModule.getFeeds(0).items)
				}
			}.flatMapMerge { (extension, feedsModule, feeds) ->
				feeds.asFlow().map { feed ->
					try {
						suspend fun List<Media>.filterMedia() = filter { media ->
							when(AwerySettings.adultContent.value) {
								AwerySettings.AdultContent.SHOW -> true

								AwerySettings.AdultContent.HIDE ->
									media.ageRating?.let { AgeRating.of(it) } != AgeRating.NSFW

								AwerySettings.AdultContent.ONLY ->
									media.ageRating?.let { AgeRating.of(it) } == AgeRating.NSFW
							} && !Awery.database.mediaBlacklist.isBlacklisted(
								extensionId = extension.id,
								mediaId = media.id
							)
						}
						
						if(useCache) {
							FeedCache.get()["${extension.id}:${feed.id}"]?.also {
								cleanupStuffIfNeeded()
								
								_loadedFeeds += Triple(
									extension, 
									feed, 
									it.copy(items = it.items.filterMedia())
								)
								
								return@map
							}
						}

						val loadedMedia = feedsModule.loadFeed(feed).let { og ->
							og.copy(items = og.items.filterMedia())
						}.apply {
							if(items.isEmpty()) {
								throw NothingFoundException("Feed loaded with 0 results.")
							}
						}

						cleanupStuffIfNeeded()
						_loadedFeeds += Triple(extension, feed, loadedMedia)
						FeedCache.get()["${extension.id}:${feed.id}"] = loadedMedia
					} catch(t: Throwable) {
						if(t is CancellationException) throw t
						cleanupStuffIfNeeded()
						_failedFeeds += Triple(extension, feed, t)
					}
				}
			}.collect()
		} finally {
			_isReloading.value = false
			_isLoading.value = false
		}
	}
}
package com.mrboomdev.awery.ui.screens.home

import com.mrboomdev.awery.core.utils.CacheStorage
import com.mrboomdev.awery.extension.sdk.Media
import com.mrboomdev.awery.extension.sdk.Results
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.cacheDir
import io.github.vinceglb.filekit.div
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Shared cache for loaded home feeds.
 * It is used by both the home screen and the background feed update worker.
 */
object FeedCache {
	private val mutex = Mutex()
	private var instance: CacheStorage<Results<Media>>? = null

	suspend fun get(): CacheStorage<Results<Media>> = instance ?: mutex.withLock {
		instance ?: CacheStorage<Results<Media>>(
			directory = FileKit.cacheDir / "feeds",
			maxSize = 40L * 1024 * 1024, // 40 mb
			maxAge = 24 * 60 * 60 * 1000L // 1 day
		).also { instance = it }
	}
}

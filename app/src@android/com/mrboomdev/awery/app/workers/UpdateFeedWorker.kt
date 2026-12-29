package com.mrboomdev.awery.app.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.mrboomdev.awery.core.utils.Log
import com.mrboomdev.awery.extension.loaders.Extensions
import com.mrboomdev.awery.extension.loaders.Extensions.get
import com.mrboomdev.awery.extension.sdk.get
import com.mrboomdev.awery.extension.sdk.modules.CatalogModule
import com.mrboomdev.awery.ui.screens.home.FeedCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.toList

/**
 * Loads home feeds in background into the shared cache,
 * so the user gets fresh content without waiting.
 */
class UpdateFeedWorker(
	context: Context,
	params: WorkerParameters
): CoroutineWorker(context, params) {
	override suspend fun doWork(): Result {
		return try {
			Extensions.loadAll()

			val extensions = Extensions.getAll<CatalogModule>(enabled = true).toList()
			val cache = FeedCache.get()

			for(extension in extensions) {
				val catalog = extension.get<CatalogModule>() ?: continue

				val feeds = try {
					catalog.getFeeds(0).items
				} catch(t: Throwable) {
					if(t is CancellationException) throw t
					Log.e("UpdateFeedWorker", "Failed to load feeds of ${extension.id}", t)
					continue
				}

				for(feed in feeds) {
					try {
						cache["${extension.id}:${feed.id}"] = catalog.loadFeed(feed)
					} catch(t: Throwable) {
						if(t is CancellationException) throw t
						Log.e("UpdateFeedWorker", "Failed to update feed ${extension.id}:${feed.id}", t)
					}
				}
			}

			Result.success()
		} catch(t: Throwable) {
			if(t is CancellationException) throw t
			Log.e("UpdateFeedWorker", "Failed to update feeds!", t)
			Result.retry()
		}
	}
}

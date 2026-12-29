package com.mrboomdev.awery.app.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters

/**
 * Reserved for future library updates.
 * It is not scheduled yet because the update logic is not implemented.
 */
class UpdateLibraryWorker(
	context: Context,
	params: WorkerParameters
): CoroutineWorker(context, params) {
	override suspend fun doWork(): Result = Result.success()
}

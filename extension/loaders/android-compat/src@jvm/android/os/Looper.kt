package android.os

import com.mrboomdev.awery.core.utils.PlatformSdk
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

@PlatformSdk
class Looper private constructor() {
	companion object {
		private val mainLooper = Looper()

		@JvmStatic
		@PlatformSdk
		fun getMainLooper(): Looper = mainLooper
	}
}

@PlatformSdk
open class Handler(private val looper: Looper? = null) {
	@PlatformSdk
	open fun post(runnable: Runnable): Boolean {
		executor.execute(runnable)
		return true
	}

	@PlatformSdk
	open fun postDelayed(runnable: Runnable, delayMillis: Long): Boolean {
		executor.schedule(runnable, delayMillis.coerceAtLeast(0L), TimeUnit.MILLISECONDS)
		return true
	}

	@PlatformSdk
	open fun removeCallbacks(runnable: Runnable) {}

	@PlatformSdk
	open fun removeCallbacksAndMessages(token: Any?) {}

	companion object {
		private val executor = Executors.newSingleThreadScheduledExecutor { runnable ->
			Thread(runnable, "awery-android-handler").apply { isDaemon = true }
		}
	}
}

package android.os

import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
object SystemClock {
	@JvmStatic
	@PlatformSdk
	fun uptimeMillis(): Long = System.nanoTime() / 1_000_000

	@JvmStatic
	@PlatformSdk
	fun elapsedRealtime(): Long = System.nanoTime() / 1_000_000

	@JvmStatic
	@PlatformSdk
	fun elapsedRealtimeNanos(): Long = System.nanoTime()

	@JvmStatic
	@PlatformSdk
	fun currentThreadTimeMillis(): Long = System.nanoTime() / 1_000_000

	@JvmStatic
	@PlatformSdk
	fun sleep(millis: Long) {
		try {
			Thread.sleep(millis)
		} catch(t: InterruptedException) {
			Thread.currentThread().interrupt()
		}
	}
}

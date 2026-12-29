package android.util

import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
object Log {
	@JvmStatic
	@PlatformSdk
	fun v(tag: String?, msg: String?): Int = println("V/$tag: $msg").let { 0 }

	@JvmStatic
	@PlatformSdk
	fun d(tag: String?, msg: String?): Int = println("D/$tag: $msg").let { 0 }

	@JvmStatic
	@PlatformSdk
	fun i(tag: String?, msg: String?): Int = println("I/$tag: $msg").let { 0 }

	@JvmStatic
	@PlatformSdk
	fun w(tag: String?, msg: String?): Int = println("W/$tag: $msg").let { 0 }

	@JvmStatic
	@PlatformSdk
	fun e(tag: String?, msg: String?): Int = println("E/$tag: $msg").let { 0 }

	@JvmStatic
	@PlatformSdk
	fun e(tag: String?, msg: String?, tr: Throwable?): Int {
		println("E/$tag: $msg")
		tr?.printStackTrace()
		return 0
	}

	@JvmStatic
	@PlatformSdk
	fun w(tag: String?, msg: String?, tr: Throwable?): Int {
		println("W/$tag: $msg")
		tr?.printStackTrace()
		return 0
	}

	@JvmStatic
	@PlatformSdk
	fun d(tag: String?, msg: String?, tr: Throwable?): Int {
		println("D/$tag: $msg")
		tr?.printStackTrace()
		return 0
	}

	@JvmStatic
	@PlatformSdk
	fun i(tag: String?, msg: String?, tr: Throwable?): Int {
		println("I/$tag: $msg")
		tr?.printStackTrace()
		return 0
	}
}

package android.os

import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
object Build {
	@JvmField
	@PlatformSdk
	val MODEL: String = "Awery Desktop"

	@JvmField
	@PlatformSdk
	val MANUFACTURER: String = "Awery"

	@JvmField
	@PlatformSdk
	val BRAND: String = "Awery"

	@JvmField
	@PlatformSdk
	val DEVICE: String = "desktop"

	@PlatformSdk
	object VERSION {
		@JvmField
		@PlatformSdk
		val SDK_INT: Int = 34
	}

	@PlatformSdk
	object VERSION_CODES {
		const val BASE = 1
		const val GINGERBREAD = 9
		const val GINGERBREAD_MR1 = 10
		const val HONEYCOMB = 11
		const val HONEYCOMB_MR1 = 12
		const val HONEYCOMB_MR2 = 13
		const val ICE_CREAM_SANDWICH = 14
		const val ICE_CREAM_SANDWICH_MR1 = 15
		const val JELLY_BEAN = 16
		const val JELLY_BEAN_MR1 = 17
		const val JELLY_BEAN_MR2 = 18
		const val KITKAT = 19
		const val KITKAT_WATCH = 20
		const val LOLLIPOP = 21
		const val LOLLIPOP_MR1 = 22
		const val M = 23
		const val N = 24
		const val N_MR1 = 25
		const val O = 26
		const val O_MR1 = 27
		const val P = 28
		const val Q = 29
		const val R = 30
		const val S = 31
		const val S_V2 = 32
		const val TIRAMISU = 33
		const val UPSIDE_DOWN_CAKE = 34
	}
}

package android.os

import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
open class Bundle {
	private val values = mutableMapOf<String, Any?>()

	@PlatformSdk
	open fun putString(key: String, value: String?) {
		values[key] = value
	}

	@PlatformSdk
	open fun getString(key: String): String? = values[key] as? String

	@PlatformSdk
	open fun getString(key: String, defaultValue: String?): String? =
		values[key] as? String ?: defaultValue

	@PlatformSdk
	open fun putInt(key: String, value: Int) {
		values[key] = value
	}

	@PlatformSdk
	open fun getInt(key: String, defaultValue: Int = 0): Int =
		values[key] as? Int ?: defaultValue

	@PlatformSdk
	open fun putBoolean(key: String, value: Boolean) {
		values[key] = value
	}

	@PlatformSdk
	open fun getBoolean(key: String, defaultValue: Boolean = false): Boolean =
		values[key] as? Boolean ?: defaultValue
}

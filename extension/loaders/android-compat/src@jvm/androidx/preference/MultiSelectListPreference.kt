package androidx.preference

import android.content.Context
import android.text.TextUtils
import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
class MultiSelectListPreference(
	context: Context
): DialogPreference(context) {
	private var entries: Array<CharSequence>? = null
	private var entryValues: Array<CharSequence>? = null
	private var values: Set<String> = emptySet()

	@PlatformSdk
	fun setEntries(entries: Array<CharSequence>?) {
		this.entries = entries
	}

	@PlatformSdk
	fun getEntries(): Array<CharSequence>? {
		return entries
	}

	@PlatformSdk
	fun setEntryValues(entryValues: Array<CharSequence>?) {
		this.entryValues = entryValues
	}

	@PlatformSdk
	fun getEntryValues(): Array<CharSequence>? {
		return entryValues
	}

	@PlatformSdk
	fun setValues(values: Set<String>?) {
		this.values = values?.toSet() ?: emptySet()
	}

	@PlatformSdk
	fun getValues(): Set<String>? {
		return values
	}

	@PlatformSdk
	fun findIndexOfValue(value: String?): Int {
		val entryValues = entryValues ?: return -1
		for(i in entryValues.indices.reversed()) {
			if(TextUtils.equals(entryValues[i].toString(), value)) return i
		}
		return -1
	}
}
package androidx.preference

import android.content.Context
import android.text.TextUtils
import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
class ListPreference(context: Context): Preference(context) {
	private var entries: Array<CharSequence>? = null
	private var entryValues: Array<CharSequence>? = null
	private var value: String? = null

	@PlatformSdk
	fun getEntries(): Array<CharSequence>? {
		return entries
	}

	@PlatformSdk
	fun setEntries(entries: Array<CharSequence>?) {
		this.entries = entries
	}

	@PlatformSdk
	fun findIndexOfValue(value: String?): Int {
		if(value != null && entryValues != null) {
			for(i in entryValues!!.indices.reversed()) {
				if(TextUtils.equals(entryValues!![i].toString(), value)) {
					return i
				}
			}
		}
		return -1
	}

	@PlatformSdk
	fun getEntryValues(): Array<CharSequence>? {
		return entryValues
	}

	@PlatformSdk
	fun setEntryValues(entryValues: Array<CharSequence>?) {
		this.entryValues = entryValues
	}

	@PlatformSdk
	fun setValueIndex(index: Int) {
		val values = entryValues
		if(values != null && index in values.indices) {
			setValue(values[index].toString())
		}
	}

	@PlatformSdk
	fun getValue(): String? {
		return value
	}

	@PlatformSdk
	fun setValue(value: String?) {
		this.value = value
	}

	@PlatformSdk
	fun getValueIndex(): Int = findIndexOfValue(value)
}
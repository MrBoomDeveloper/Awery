package androidx.preference

import android.content.Context
import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
open class Preference(private val context: Context) {
	private var key: String? = null
	private var defaultValue: Any? = null
	private var title: CharSequence? = null
	private var summary: CharSequence? = null
	private var isVisible = true
	private var enabled = true
	private var onPreferenceChangeListener: OnPreferenceChangeListener? = null
	private var onPreferenceClickListener: OnPreferenceClickListener? = null

	@PlatformSdk
	fun getContext(): Context? {
		return context
	}

	@PlatformSdk
	fun setEnabled(enabled: Boolean) {
		this.enabled = enabled
	}

	@PlatformSdk
	fun isEnabled(): Boolean {
		return enabled
	}

	@PlatformSdk
	fun setKey(key: String) {
		this.key = key
	}

	@PlatformSdk
	fun getKey(): String? {
		return key
	}

	@PlatformSdk
	fun setTitle(title: CharSequence?) {
		this.title = title
	}

	@PlatformSdk
	fun getTitle(): CharSequence? {
		return title
	}

	@PlatformSdk
	fun setSummary(summary: CharSequence?) {
		this.summary = summary
	}

	@PlatformSdk
	open fun getSummary(): CharSequence? {
		return summary
	}

	@PlatformSdk
	fun setVisible(visible: Boolean) {
		isVisible = visible
	}
	
	fun isVisible(): Boolean {
		return isVisible
	}

	@PlatformSdk
	fun setDefaultValue(defaultValue: Any?) {
		this.defaultValue = defaultValue
	}
	
	@PlatformSdk
	fun callChangeListener(newValue: Any?): Boolean {
		return onPreferenceChangeListener?.onPreferenceChange(this, newValue) ?: true
	}

	@PlatformSdk
	fun setOnPreferenceChangeListener(onPreferenceChangeListener: OnPreferenceChangeListener?) {
		this.onPreferenceChangeListener = onPreferenceChangeListener
	}

	@PlatformSdk
	fun getOnPreferenceChangeListener(): OnPreferenceChangeListener? {
		return onPreferenceChangeListener
	}

	@PlatformSdk
	fun setOnPreferenceClickListener(onPreferenceClickListener: OnPreferenceClickListener?) {
		this.onPreferenceClickListener = onPreferenceClickListener
	}

	@PlatformSdk
	fun getOnPreferenceClickListener(): OnPreferenceClickListener? {
		return onPreferenceClickListener
	}

	@PlatformSdk
	fun performClick(): Boolean {
		return onPreferenceClickListener?.onPreferenceClick(this) ?: false
	}

	@PlatformSdk
	interface OnPreferenceClickListener {
		@PlatformSdk
		fun onPreferenceClick(preference: Preference?): Boolean
	}

	@PlatformSdk
	interface OnPreferenceChangeListener {
		@PlatformSdk
		fun onPreferenceChange(preference: Preference?, newValue: Any?): Boolean
	}
}
package android.content

import android.net.Uri
import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
open class Intent() {
	private var action: String? = null
	private var data: Uri? = null
	private val extras = mutableMapOf<String, Any?>()

	@PlatformSdk
	constructor(action: String) : this() {
		this.action = action
	}

	@PlatformSdk
	open fun getAction(): String? = action

	@PlatformSdk
	open fun setAction(action: String?): Intent = apply {
		this.action = action
	}

	@PlatformSdk
	open fun getData(): Uri? = data

	@PlatformSdk
	open fun setData(data: Uri?): Intent = apply {
		this.data = data
	}

	@PlatformSdk
	open fun putExtra(name: String, value: String?): Intent = apply {
		extras[name] = value
	}

	@PlatformSdk
	open fun putExtra(name: String, value: Int): Intent = apply {
		extras[name] = value
	}

	@PlatformSdk
	open fun putExtra(name: String, value: Boolean): Intent = apply {
		extras[name] = value
	}

	@PlatformSdk
	open fun getStringExtra(name: String): String? = extras[name] as? String
}

@PlatformSdk
class ActivityNotFoundException(message: String? = null) : RuntimeException(message)

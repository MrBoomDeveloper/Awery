package android.text

import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
interface Editable : CharSequence

@PlatformSdk
interface TextWatcher {
	@PlatformSdk
	fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int)

	@PlatformSdk
	fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int)

	@PlatformSdk
	fun afterTextChanged(s: Editable?)
}

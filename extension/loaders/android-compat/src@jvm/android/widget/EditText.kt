package android.widget

import android.content.Context
import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
open class EditText(context: Context) : TextView(context) {
	@PlatformSdk
	open fun selectAll() {}

	@PlatformSdk
	open fun setSelection(index: Int) {}

	@PlatformSdk
	open fun setSelection(start: Int, stop: Int) {}

	@PlatformSdk
	open fun getSelectionStart(): Int = 0

	@PlatformSdk
	open fun getSelectionEnd(): Int = 0
}

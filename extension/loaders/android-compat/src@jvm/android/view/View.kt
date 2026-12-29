package android.view

import android.content.Context
import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
open class View(context: Context?) {
	@PlatformSdk
	open fun post(action: Runnable): Boolean {
		action.run()
		return true
	}

	@PlatformSdk
	open fun setEnabled(enabled: Boolean) {}

	@PlatformSdk
	open fun isEnabled(): Boolean = true

	@PlatformSdk
	open fun findViewById(id: Int): View? = null

	@PlatformSdk
	open fun getRootView(): View = this

	@PlatformSdk
	open fun getContext(): Context? = null
}

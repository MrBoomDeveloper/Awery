package android.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
open class Activity : Context() {
	private var intent: Intent? = null

	@PlatformSdk
	open fun onCreate(savedInstanceState: Bundle?) {}

	@PlatformSdk
	open fun getIntent(): Intent = intent ?: Intent().also { intent = it }

	@PlatformSdk
	open fun setIntent(intent: Intent?) {
		this.intent = intent
	}

	@PlatformSdk
	open fun finish() {}
}

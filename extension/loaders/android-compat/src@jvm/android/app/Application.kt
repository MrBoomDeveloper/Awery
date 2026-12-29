package android.app

import android.content.Context
import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
open class Application : Context() {
    @PlatformSdk
    open override fun getApplicationContext(): Application = this
}

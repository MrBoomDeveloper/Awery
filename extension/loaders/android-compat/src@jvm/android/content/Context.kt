package android.content

import android.os.Bundle
import com.mrboomdev.awery.android.AndroidUtils
import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
abstract class Context {
    @PlatformSdk
    open fun getSharedPreferences(name: String?, mode: Int): SharedPreferences =
        AndroidUtils.getSharedPreferences(name.orEmpty())

    @PlatformSdk
    open fun getApplicationContext(): Context = this

    @PlatformSdk
    open fun getPackageName(): String = "com.mrboomdev.awery"

    @PlatformSdk
    open fun startActivity(intent: Intent) {}

    @PlatformSdk
    open fun startActivity(intent: Intent, options: Bundle?) {}

    companion object {
        @JvmStatic
        @PlatformSdk
        val MODE_PRIVATE = 0
    }
}
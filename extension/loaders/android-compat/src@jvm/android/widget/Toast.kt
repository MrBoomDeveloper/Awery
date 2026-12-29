package android.widget

import android.content.Context
import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
class Toast internal constructor(
    private val text: CharSequence?,
    private val duration: Int
) {
    @PlatformSdk
    fun show() {
        println("Toast: $text")
    }

    @PlatformSdk
    fun cancel() {}

    companion object {
        const val LENGTH_SHORT = 0
        const val LENGTH_LONG = 1

        @JvmStatic
        @PlatformSdk
        fun makeText(context: Context?, text: CharSequence?, duration: Int): Toast =
            Toast(text, duration)

        @JvmStatic
        @PlatformSdk
        fun makeText(context: Context?, resId: Int, duration: Int): Toast =
            Toast(null, duration)
    }
}

package android.graphics

import com.mrboomdev.awery.core.utils.PlatformSdk
import java.awt.image.BufferedImage

@PlatformSdk
class Bitmap internal constructor(
    internal val image: BufferedImage? = null
) {
    @PlatformSdk
    val width: Int get() = image?.width ?: 0

    @PlatformSdk
    val height: Int get() = image?.height ?: 0

    @PlatformSdk
    fun getPixel(x: Int, y: Int): Int = image?.getRGB(x, y) ?: 0

    @PlatformSdk
    fun recycle() {}
}

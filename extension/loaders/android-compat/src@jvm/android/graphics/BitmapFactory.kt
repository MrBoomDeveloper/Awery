package android.graphics

import com.mrboomdev.awery.core.utils.PlatformSdk
import java.io.InputStream
import javax.imageio.ImageIO

@PlatformSdk
object BitmapFactory {
    @JvmStatic
    @PlatformSdk
    fun decodeStream(input: InputStream): Bitmap? =
        runCatching { ImageIO.read(input)?.let(::Bitmap) }.getOrNull()
}

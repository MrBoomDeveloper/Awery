package android.util

import com.mrboomdev.awery.core.utils.PlatformSdk
import java.util.Base64 as JavaBase64

@PlatformSdk
object Base64 {
    const val DEFAULT = 0
    const val NO_PADDING = 1
    const val NO_WRAP = 2
    const val CRLF = 4
    const val URL_SAFE = 8

    @JvmStatic
    @PlatformSdk
    fun decode(str: String, flags: Int): ByteArray {
        val decoder = if(flags and URL_SAFE != 0) {
            JavaBase64.getUrlDecoder()
        } else {
            JavaBase64.getDecoder()
        }

        return decoder.decode(str)
    }

    @JvmStatic
    @PlatformSdk
    fun decode(input: ByteArray, flags: Int): ByteArray = decode(String(input, Charsets.US_ASCII), flags)

    @JvmStatic
    @PlatformSdk
    fun encode(input: ByteArray, flags: Int): ByteArray =
        encodeToString(input, flags).toByteArray(Charsets.US_ASCII)

    @JvmStatic
    @PlatformSdk
    fun encodeToString(input: ByteArray, flags: Int): String {
        val encoder = if(flags and URL_SAFE != 0) {
            JavaBase64.getUrlEncoder()
        } else {
            JavaBase64.getEncoder()
        }.let { if(flags and NO_PADDING != 0) it.withoutPadding() else it }

        return encoder.encodeToString(input)
    }
}

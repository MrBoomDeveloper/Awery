package android.net

import com.mrboomdev.awery.core.utils.PlatformSdk
import java.io.File
import java.net.URI
import java.net.URLDecoder

@PlatformSdk
abstract class Uri {
	@PlatformSdk
	abstract override fun toString(): String

	@PlatformSdk
	abstract fun getHost(): String?

	companion object {
		@JvmStatic
		@PlatformSdk
		fun decode(s: String?): String? {
			if(s == null) return null
			return runCatching { URLDecoder.decode(s, "UTF-8") }.getOrDefault(s)
		}

		@JvmStatic
		@PlatformSdk
		fun encode(s: String?): String? {
			if(s == null) return null
			return runCatching { java.net.URLEncoder.encode(s, "UTF-8") }.getOrDefault(s)
		}

		@JvmStatic
		@PlatformSdk
		fun parse(uri: String): Uri = StringUri(uri)

		@JvmStatic
		@PlatformSdk
		fun fromFile(file: File): Uri = StringUri(file.toURI().toString())

		@JvmStatic
		@PlatformSdk
		fun fromParts(scheme: String, ssp: String, fragment: String): Uri {
			return StringUri(buildString {
				append(scheme)
				if(ssp.isNotEmpty()) {
					append(':')
					if(scheme == "file" && !ssp.startsWith("/")) append("//")
					append(ssp)
				}
				if(fragment.isNotEmpty()) {
					append('#')
					append(fragment)
				}
			})
		}
	}
}

private class StringUri(private val value: String) : Uri() {
	override fun toString(): String = value

	override fun getHost(): String? = runCatching {
		URI(value).host
	}.getOrNull()
}

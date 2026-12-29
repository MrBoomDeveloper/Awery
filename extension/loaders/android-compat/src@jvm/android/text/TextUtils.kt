package android.text

import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
object TextUtils {
	@JvmStatic
	@PlatformSdk
	fun isEmpty(str: CharSequence?): Boolean = str == null || str.isEmpty()

	@JvmStatic
	@PlatformSdk
	fun equals(a: CharSequence?, b: CharSequence?): Boolean = a == b || (a != null && a.toString() == b?.toString())

	@JvmStatic
	@PlatformSdk
	fun join(delimiter: CharSequence, vararg tokens: Any?): String {
		val builder = StringBuilder()
		var first = true
		for(token in tokens) {
			if(token == null) continue
			if(!first) builder.append(delimiter)
			builder.append(token)
			first = false
		}
		return builder.toString()
	}

	@JvmStatic
	@PlatformSdk
	fun htmlEncode(s: String?): String {
		if(s == null) return ""
		return s.replace("&", "&amp;")
			.replace("<", "&lt;")
			.replace(">", "&gt;")
			.replace("\"", "&quot;")
			.replace("'", "&#39;")
	}

	@JvmStatic
	@PlatformSdk
	fun isDigitsOnly(str: CharSequence?): Boolean {
		if(str == null) return false
		return str.all { it in '0'..'9' }
	}
}

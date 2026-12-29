package android.webkit

import android.content.Context
import android.net.Uri
import com.mrboomdev.awery.core.utils.PlatformSdk

@Target(AnnotationTarget.FUNCTION, AnnotationTarget.FIELD)
@Retention(AnnotationRetention.RUNTIME)
@PlatformSdk
annotation class JavascriptInterface

@PlatformSdk
interface ValueCallback<T> {
	@PlatformSdk
	fun onReceiveValue(value: T?)
}

@PlatformSdk
interface WebResourceRequest {
	@PlatformSdk
	fun getUrl(): Uri

	@PlatformSdk
	fun isForMainFrame(): Boolean

	@PlatformSdk
	fun getMethod(): String = "GET"

	@PlatformSdk
	fun getRequestHeaders(): Map<String, String> = emptyMap()
}

@PlatformSdk
open class WebResourceResponse(
	private val mimeType: String? = null,
	private val encoding: String? = null,
	private val statusCode: Int = 200,
	private val reasonPhrase: String? = null,
	private val responseHeaders: Map<String, String>? = null,
	private val data: java.io.InputStream? = null
) {
	@PlatformSdk
	open fun getMimeType(): String? = mimeType

	@PlatformSdk
	open fun getEncoding(): String? = encoding

	@PlatformSdk
	open fun getStatusCode(): Int = statusCode

	@PlatformSdk
	open fun getReasonPhrase(): String? = reasonPhrase

	@PlatformSdk
	open fun getResponseHeaders(): Map<String, String> = responseHeaders.orEmpty()

	@PlatformSdk
	open fun getData(): java.io.InputStream? = data
}

@PlatformSdk
open class WebSettings {
	@PlatformSdk open fun setJavaScriptEnabled(enabled: Boolean) {}
	@PlatformSdk open fun setDomStorageEnabled(enabled: Boolean) {}
	@PlatformSdk open fun setDatabaseEnabled(enabled: Boolean) {}
	@PlatformSdk open fun setBlockNetworkImage(enabled: Boolean) {}
	@PlatformSdk open fun setLoadWithOverviewMode(enabled: Boolean) {}
	@PlatformSdk open fun setUseWideViewPort(enabled: Boolean) {}
	@PlatformSdk open fun setMediaPlaybackRequiresUserGesture(required: Boolean) {}
	@PlatformSdk open fun setUserAgentString(ua: String?) {}
	@PlatformSdk open fun getUserAgentString(): String? = null
}

@PlatformSdk
open class WebViewClient {
	@PlatformSdk
	open fun shouldInterceptRequest(
		view: WebView?,
		request: WebResourceRequest?
	): WebResourceResponse? = null

	@PlatformSdk
	open fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean = false

	@PlatformSdk
	open fun onPageFinished(view: WebView?, url: String?) {}
}

@PlatformSdk
open class WebView(context: Context?) {
	private val settings = WebSettings()

	@PlatformSdk
	open fun getSettings(): WebSettings = settings

	@PlatformSdk
	open fun setWebViewClient(client: WebViewClient?) {}

	@PlatformSdk
	open fun addJavascriptInterface(obj: Any?, name: String?) {}

	@PlatformSdk
	open fun loadUrl(url: String?) {}

	@PlatformSdk
	open fun loadUrl(url: String?, additionalHttpHeaders: Map<String, String>?) {}

	@PlatformSdk
	open fun loadDataWithBaseURL(
		baseUrl: String?,
		data: String?,
		mimeType: String?,
		encoding: String?,
		historyUrl: String?
	) {}

	@PlatformSdk
	open fun evaluateJavascript(script: String?, resultCallback: ValueCallback<String>?) {
		resultCallback?.onReceiveValue(null)
	}

	@PlatformSdk
	open fun stopLoading() {}

	@PlatformSdk
	open fun destroy() {}
}

@PlatformSdk
open class CookieManager private constructor() {
	@PlatformSdk
	open fun getCookie(url: String?): String? = null

	@PlatformSdk
	open fun setCookie(url: String?, value: String?) {}

	@PlatformSdk
	open fun setCookie(url: String?, value: String?, callback: ValueCallback<Boolean>?) {
		callback?.onReceiveValue(true)
	}

	@PlatformSdk
	open fun removeAllCookies(callback: ValueCallback<Boolean>?) {
		callback?.onReceiveValue(true)
	}

	@PlatformSdk
	open fun flush() {}

	companion object {
		private val instance = CookieManager()

		@JvmStatic
		@PlatformSdk
		fun getInstance(): CookieManager = instance
	}
}

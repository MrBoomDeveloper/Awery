package android.webkit

import android.util.Log
import com.sun.jna.Callback
import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Pointer
import com.sun.jna.ptr.PointerByReference
import java.lang.reflect.Method
import java.net.URLDecoder
import java.util.concurrent.CompletableFuture
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

private const val TAG = "WebView"

internal interface LibC : Library {
	fun setenv(name: String, value: String, overwrite: Int): Int
}

internal interface GtkLib : Library {
	fun gtk_init_check(argc: Pointer?, argv: Pointer?): Int
	fun gtk_offscreen_window_new(): Pointer
	fun gtk_container_add(container: Pointer, widget: Pointer)
	fun gtk_widget_show_all(widget: Pointer)
	fun gtk_widget_destroy(widget: Pointer)
}

internal interface GObjectLib : Library {
	fun g_object_unref(obj: Pointer?)

	fun g_signal_connect_data(
		instance: Pointer,
		signal: String,
		handler: LoadChangedCallback,
		data: Pointer?,
		destroyData: Pointer?,
		flags: Int
	): Long

	fun g_signal_connect_data(
		instance: Pointer,
		signal: String,
		handler: DecidePolicyCallback,
		data: Pointer?,
		destroyData: Pointer?,
		flags: Int
	): Long

	fun g_signal_connect_data(
		instance: Pointer,
		signal: String,
		handler: ScriptMessageCallback,
		data: Pointer?,
		destroyData: Pointer?,
		flags: Int
	): Long
}

internal interface GLibLib : Library {
	fun g_main_context_iteration(context: Pointer?, mayBlock: Int): Int
	fun g_free(ptr: Pointer?)
	fun g_error_free(ptr: Pointer?)
}

internal interface WebKitLib : Library {
	fun webkit_user_content_manager_new(): Pointer
	fun webkit_user_content_manager_register_script_message_handler(manager: Pointer, name: String): Int
	fun webkit_user_content_manager_add_script(manager: Pointer, script: Pointer)
	fun webkit_user_script_new(
		source: String,
		injectedFrames: Int,
		injectionTime: Int,
		allowList: Pointer?,
		blockList: Pointer?
	): Pointer
	fun webkit_user_script_unref(script: Pointer)

	fun webkit_web_view_new_with_user_content_manager(manager: Pointer): Pointer
	fun webkit_web_view_get_settings(webView: Pointer): Pointer
	fun webkit_web_view_get_uri(webView: Pointer): Pointer?
	fun webkit_web_view_load_uri(webView: Pointer, uri: String)
	fun webkit_web_view_load_html(webView: Pointer, content: String, baseUri: String?)
	fun webkit_web_view_stop_loading(webView: Pointer)
	fun webkit_web_view_evaluate_javascript(
		webView: Pointer,
		script: String,
		length: Long,
		worldName: String?,
		sourceUri: String?,
		cancellable: Pointer?,
		callback: AsyncReadyCallback?,
		userData: Pointer?
	): Unit
	fun webkit_web_view_evaluate_javascript_finish(
		webView: Pointer,
		result: Pointer,
		error: PointerByReference?
	): Pointer?

	fun webkit_settings_set_enable_javascript(settings: Pointer, enabled: Int)
	fun webkit_settings_set_enable_html5_local_storage(settings: Pointer, enabled: Int)
	fun webkit_settings_set_enable_html5_database(settings: Pointer, enabled: Int)
	fun webkit_settings_set_enable_media(settings: Pointer, enabled: Int)
	fun webkit_settings_set_media_playback_requires_user_gesture(settings: Pointer, required: Int)
	fun webkit_settings_set_user_agent(settings: Pointer, userAgent: String?)
	fun webkit_settings_get_user_agent(settings: Pointer): Pointer?

	fun webkit_javascript_result_get_js_value(jsResult: Pointer): Pointer
	fun webkit_navigation_policy_decision_get_navigation_action(decision: Pointer): Pointer?
	fun webkit_navigation_action_get_request(action: Pointer): Pointer?
	fun webkit_uri_request_get_uri(request: Pointer): Pointer?
	fun webkit_navigation_policy_decision_get_frame_name(decision: Pointer): Pointer?
	fun webkit_policy_decision_use(decision: Pointer)
	fun webkit_policy_decision_ignore(decision: Pointer)
}

internal interface JscLib : Library {
	fun jsc_value_to_string(value: Pointer): Pointer?
	fun jsc_value_to_json(value: Pointer, indent: Int): Pointer?
}

internal interface AsyncReadyCallback : Callback {
	fun invoke(sourceObject: Pointer?, result: Pointer?, userData: Pointer?)
}

internal interface LoadChangedCallback : Callback {
	fun invoke(webView: Pointer?, loadEvent: Int, userData: Pointer?)
}

internal interface DecidePolicyCallback : Callback {
	fun invoke(webView: Pointer?, decision: Pointer?, decisionType: Int, userData: Pointer?): Int
}

internal interface ScriptMessageCallback : Callback {
	fun invoke(manager: Pointer?, jsResult: Pointer?, userData: Pointer?)
}

internal object WebKitPlatform {
	private val queue = LinkedBlockingQueue<Runnable>()
	private val ready = CountDownLatch(1)
	private val gtkThread: Thread
	private val bridgeExecutor = Executors.newSingleThreadExecutor { runnable ->
		Thread(runnable, "awery-webview-bridge").apply { isDaemon = true }
	}

	@Volatile private var available = false

	@Volatile var gtk: GtkLib? = null
		private set
	@Volatile var gobject: GObjectLib? = null
		private set
	@Volatile var glib: GLibLib? = null
		private set
	@Volatile var webkit: WebKitLib? = null
		private set
	@Volatile var jsc: JscLib? = null
		private set

	init {
		val libc = load<LibC>("libc.so.6")
		runCatching { libc?.setenv("WEBKIT_DISABLE_DMABUF_RENDERER", "1", 0) }

		gtk = load("libgtk-3.so.0", GtkLib::class.java)
		gobject = load("libgobject-2.0.so.0", GObjectLib::class.java)
		glib = load("libglib-2.0.so.0", GLibLib::class.java)
		webkit = load("libwebkit2gtk-4.1.so.0", WebKitLib::class.java)
		jsc = load("libjavascriptcoregtk-4.1.so.0", JscLib::class.java)

		gtkThread = Thread({ loop() }, "awery-webkit-gtk").apply {
			isDaemon = true
			start()
		}
	}

	private fun loop() {
		try {
			val initialized = gtk?.gtk_init_check(null, null) == 1
			available = initialized && webkit != null && gobject != null && glib != null && jsc != null

			if(initialized) {
				Log.i(TAG, "WebKitGTK initialized")
			} else {
				Log.w(TAG, "GTK display is not available, WebView will be a no-op")
			}
		} catch(t: Throwable) {
			Log.e(TAG, "Failed to initialize GTK/WebKitGTK", t)
			available = false
		} finally {
			ready.countDown()
		}

		if(!available) {
			while(true) {
				Thread.sleep(60_000)
			}
		}

		while(true) {
			var executed = false
			while(true) {
				val runnable = queue.poll() ?: break
				executed = true
				runCatching { runnable.run() }.onFailure { t ->
					Log.e(TAG, "GTK task failed", t)
				}
			}

			runCatching { glib?.g_main_context_iteration(null, 0) }
			if(!executed) Thread.sleep(2)
		}
	}

	fun isReady(): Boolean {
		runCatching { ready.await(15, TimeUnit.SECONDS) }
		return available
	}

	fun post(block: () -> Unit) {
		if(!isReady()) return

		if(Thread.currentThread() === gtkThread) {
			runCatching { block() }.onFailure { t -> Log.e(TAG, "GTK task failed", t) }
			return
		}

		queue.put(Runnable {
			runCatching { block() }.onFailure { t -> Log.e(TAG, "GTK task failed", t) }
		})
	}

	fun <T> runSync(block: () -> T): T? {
		if(!isReady()) return null

		if(Thread.currentThread() === gtkThread) {
			return runCatching { block() }.onFailure { t -> Log.e(TAG, "GTK sync task failed", t) }.getOrNull()
		}

		val future = CompletableFuture<T>()
		queue.put(Runnable {
			try {
				future.complete(block())
			} catch(t: Throwable) {
				future.completeExceptionally(t)
			}
		})

		return try {
			future.get(15, TimeUnit.SECONDS)
		} catch(t: Throwable) {
			Log.e(TAG, "GTK sync task failed", t)
			null
		}
	}

	fun runBridge(block: () -> Unit) {
		bridgeExecutor.execute {
			runCatching { block() }.onFailure { t -> Log.e(TAG, "JS bridge call failed", t) }
		}
	}

	private fun <T : Library> load(name: String, type: Class<T>): T? {
		val candidates = listOf(
			name,
			"/usr/lib/$name",
			"/usr/lib64/$name",
			"/usr/lib/x86_64-linux-gnu/$name",
			"/lib/x86_64-linux-gnu/$name",
			"/usr/local/lib/$name"
		)

		for(candidate in candidates) {
			try {
				return Native.load(candidate, type)
			} catch(_: Throwable) {
			}
		}

		return null
	}
}

internal class WebKitDesktop(private val owner: WebView) {
	private var window: Pointer? = null
	private var webView: Pointer? = null
	private var userContentManager: Pointer? = null
	private var settings: Pointer? = null

	private val signalCallbacks = mutableListOf<Callback>()
	private val pendingEval = ConcurrentHashMap<Long, Pair<AsyncReadyCallback, Memory>>()
	private val evalIds = AtomicInteger()
	private val bridgeIds = AtomicInteger()

	@Volatile private var destroyed = false
	@Volatile private var suppressInitialPolicy = true
	private var currentUserAgent: String? = null

	init {
		WebKitPlatform.runSync { create() }
	}

	private fun create() {
		val gtk = WebKitPlatform.gtk ?: return
		val webkit = WebKitPlatform.webkit ?: return
		val gobject = WebKitPlatform.gobject ?: return

		val manager = webkit.webkit_user_content_manager_new()
		val view = webkit.webkit_web_view_new_with_user_content_manager(manager)
		val offscreen = gtk.gtk_offscreen_window_new()

		userContentManager = manager
		webView = view
		window = offscreen
		settings = webkit.webkit_web_view_get_settings(view)

		settings?.let { s ->
			webkit.webkit_settings_set_enable_javascript(s, 0)
			webkit.webkit_settings_set_enable_html5_local_storage(s, 0)
			webkit.webkit_settings_set_enable_html5_database(s, 0)
			webkit.webkit_settings_set_enable_media(s, 1)
		}

		gtk.gtk_container_add(offscreen, view)
		gtk.gtk_widget_show_all(offscreen)

		val loadCallback = object : LoadChangedCallback {
			override fun invoke(webView: Pointer?, loadEvent: Int, userData: Pointer?) {
				try {
					if(loadEvent == 2 || loadEvent == 3) {
						suppressInitialPolicy = false
					}

					if(loadEvent == 3) {
						val uri = webkit.webkit_web_view_get_uri(webView)?.getString(0, "UTF-8")
						owner.webViewClient?.onPageFinished(owner, uri)
					}
				} catch(t: Throwable) {
					Log.e(TAG, "onPageFinished callback failed", t)
				}
			}
		}

		val policyCallback = object : DecidePolicyCallback {
			override fun invoke(webView: Pointer?, decision: Pointer?, decisionType: Int, userData: Pointer?): Int {
				try {
					if(decisionType != 0 && decisionType != 1) return 0
					if(decision == null) return 0

					if(suppressInitialPolicy) {
						suppressInitialPolicy = false
						return 0
					}

					val client = owner.webViewClient ?: return 0
					val request = webkit.webkit_navigation_policy_decision_get_navigation_action(decision)
						?.let { webkit.webkit_navigation_action_get_request(it) }
					val url = request?.let { webkit.webkit_uri_request_get_uri(it) }?.getString(0, "UTF-8")
						?: return 0
					val frameName = webkit.webkit_navigation_policy_decision_get_frame_name(decision)
					val isMainFrame = frameName == null

					val resourceRequest = DesktopWebResourceRequest(url, isMainFrame)
					if(client.shouldOverrideUrlLoading(owner, resourceRequest)) {
						webkit.webkit_policy_decision_ignore(decision)
						return 1
					}
				} catch(t: Throwable) {
					Log.e(TAG, "shouldOverrideUrlLoading callback failed", t)
				}

				return 0
			}
		}

		signalCallbacks += loadCallback
		signalCallbacks += policyCallback
		gobject.g_signal_connect_data(view, "load-changed", loadCallback, null, null, 0)
		gobject.g_signal_connect_data(view, "decide-policy", policyCallback, null, null, 0)
	}

	fun setJavaScriptEnabled(enabled: Boolean) {
		post { settings?.let { WebKitPlatform.webkit?.webkit_settings_set_enable_javascript(it, if(enabled) 1 else 0) } }
	}

	fun setDomStorageEnabled(enabled: Boolean) {
		post {
			val webkit = WebKitPlatform.webkit ?: return@post
			val s = settings ?: return@post
			webkit.webkit_settings_set_enable_html5_local_storage(s, if(enabled) 1 else 0)
		}
	}

	fun setDatabaseEnabled(enabled: Boolean) {
		post {
			val webkit = WebKitPlatform.webkit ?: return@post
			val s = settings ?: return@post
			webkit.webkit_settings_set_enable_html5_database(s, if(enabled) 1 else 0)
		}
	}

	fun setMediaPlaybackRequiresUserGesture(required: Boolean) {
		post {
			val webkit = WebKitPlatform.webkit ?: return@post
			val s = settings ?: return@post
			webkit.webkit_settings_set_media_playback_requires_user_gesture(s, if(required) 1 else 0)
		}
	}

	fun setUserAgentString(userAgent: String?) {
		currentUserAgent = userAgent
		post { settings?.let { WebKitPlatform.webkit?.webkit_settings_set_user_agent(it, userAgent) } }
	}

	fun getUserAgentString(): String? {
		if(currentUserAgent != null) return currentUserAgent
		return WebKitPlatform.runSync {
			settings?.let { WebKitPlatform.webkit?.webkit_settings_get_user_agent(it)?.getString(0, "UTF-8") }
		}
	}

	fun loadUrl(url: String?) {
		if(url == null) return
		post {
			val webkit = WebKitPlatform.webkit ?: return@post
			val view = webView ?: return@post
			suppressInitialPolicy = true
			webkit.webkit_web_view_load_uri(view, url)
		}
	}

	fun loadDataWithBaseURL(
		baseUrl: String?,
		data: String?,
		mimeType: String?,
		encoding: String?,
		historyUrl: String?
	) {
		post {
			val webkit = WebKitPlatform.webkit ?: return@post
			val view = webView ?: return@post
			suppressInitialPolicy = true
			webkit.webkit_web_view_load_html(view, data.orEmpty(), baseUrl?.takeIf { it.isNotBlank() })
		}
	}

	fun stopLoading() {
		post {
			val webkit = WebKitPlatform.webkit ?: return@post
			val view = webView ?: return@post
			webkit.webkit_web_view_stop_loading(view)
		}
	}

	fun addJavascriptInterface(obj: Any?, name: String?) {
		if(obj == null || name.isNullOrBlank()) return

		post {
			val webkit = WebKitPlatform.webkit ?: return@post
			val gobject = WebKitPlatform.gobject ?: return@post
			val manager = userContentManager ?: return@post

			val methods = obj.javaClass.methods
				.filter { method ->
					method.declaringClass != Any::class.java &&
						!method.isSynthetic &&
						!method.name.startsWith("access$") &&
						runCatching { method.isAnnotationPresent(JavascriptInterface::class.java) }.getOrDefault(false)
				}
				.ifEmpty {
					obj.javaClass.methods.filter { method ->
						method.declaringClass != Any::class.java &&
							!method.isSynthetic &&
							method.parameterCount <= 4 &&
							!method.name.startsWith("get") &&
							!method.name.startsWith("set") &&
							!method.name.startsWith("access$")
					}
				}

			if(methods.isEmpty()) return@post

			val handler = "awery_bridge_${name.replace(Regex("[^A-Za-z0-9_]"), "_")}_${bridgeIds.incrementAndGet()}"
			if(webkit.webkit_user_content_manager_register_script_message_handler(manager, handler) == 0) {
				Log.e(TAG, "Failed to register JS message handler $handler")
				return@post
			}

			val callback = object : ScriptMessageCallback {
				override fun invoke(managerPtr: Pointer?, jsResult: Pointer?, userData: Pointer?) {
					try {
						if(jsResult == null) return
						val value = webkit.webkit_javascript_result_get_js_value(jsResult)
						val stringPtr = WebKitPlatform.jsc?.jsc_value_to_string(value) ?: return
						val payload = stringPtr.getString(0, "UTF-8")
						WebKitPlatform.glib?.g_free(stringPtr)
						WebKitPlatform.runBridge { invokeBridge(obj, methods, payload) }
					} catch(t: Throwable) {
						Log.e(TAG, "JS bridge message failed", t)
					}
				}
			}

			signalCallbacks += callback
			gobject.g_signal_connect_data(manager, "script-message-received::$handler", callback, null, null, 0)

			val js = buildBridgeScript(name, handler, methods)
			val script = webkit.webkit_user_script_new(js, 0, 0, null, null)
			webkit.webkit_user_content_manager_add_script(manager, script)
			webkit.webkit_user_script_unref(script)
		}
	}

	private fun invokeBridge(obj: Any, methods: List<Method>, payload: String) {
		val parts = payload.split('\u001f')
		if(parts.isEmpty()) return

		val methodName = parts.first()
		val args = parts.drop(1).map { raw ->
			runCatching { URLDecoder.decode(raw, "UTF-8") }.getOrDefault(raw)
		}

		val method = methods.firstOrNull { it.name == methodName }
			?: methods.firstOrNull { it.name == methodName && parameterCountMatches(it, args.size) }
			?: return

		val converted = Array<Any?>(method.parameterCount) { index ->
			convertArgument(args.getOrNull(index), method.parameterTypes[index])
		}

		runCatching { method.invoke(obj, *converted) }
			.onFailure { t -> Log.e(TAG, "Failed to invoke JS bridge method $methodName", t) }
	}

	private fun parameterCountMatches(method: Method, count: Int): Boolean {
		val params = method.parameterCount
		return count == params || (count == 1 && params == 0)
	}

	private fun convertArgument(raw: String?, type: Class<*>): Any? {
		val value = raw ?: ""
		return when(type) {
			String::class.java, CharSequence::class.java, Any::class.java -> value
			Int::class.javaPrimitiveType, Int::class.javaObjectType -> value.toIntOrNull() ?: 0
			Long::class.javaPrimitiveType, Long::class.javaObjectType -> value.toLongOrNull() ?: value.toDoubleOrNull()?.toLong() ?: 0L
			Float::class.javaPrimitiveType, Float::class.javaObjectType -> value.toFloatOrNull() ?: 0f
			Double::class.javaPrimitiveType, Double::class.javaObjectType -> value.toDoubleOrNull() ?: 0.0
			Boolean::class.javaPrimitiveType, Boolean::class.javaObjectType -> value.equals("true", ignoreCase = true) || value == "1"
			else -> value
		}
	}

	private fun buildBridgeScript(name: String, handler: String, methods: List<Method>): String {
		val builder = StringBuilder()
		builder.append("(function(){")
		builder.append("var target = window['").append(escapeJs(name)).append("'] = window['")
			.append(escapeJs(name)).append("'] || {};")
		for(method in methods) {
			val methodName = escapeJs(method.name)
			builder.append("target['").append(methodName).append("'] = function(){")
			builder.append("var parts = ['").append(methodName).append("'];")
			builder.append("for(var i = 0; i < arguments.length; i++){")
			builder.append("var v = arguments[i], s;")
			builder.append("if(typeof v === 'string'){ s = v; }")
			builder.append("else { try { s = JSON.stringify(v); } catch(e) { s = String(v); } if(typeof s === 'undefined') s = 'null'; }")
			builder.append("parts.push(encodeURIComponent(s));")
			builder.append("}")
			builder.append("window.webkit.messageHandlers['").append(escapeJs(handler))
				.append("'].postMessage(parts.join('\\u001f'));")
			builder.append("};")
		}
		builder.append("})();")
		return builder.toString()
	}

	private fun escapeJs(value: String): String = buildString {
		for(c in value) {
			when(c) {
				'\\' -> append("\\\\")
				'\'' -> append("\\'")
				'\n' -> append("\\n")
				'\r' -> append("\\r")
				'\u2028' -> append("\\u2028")
				'\u2029' -> append("\\u2029")
				else -> append(c)
			}
		}
	}

	fun evaluateJavascript(script: String?, resultCallback: ValueCallback<String>?) {
		if(destroyed) {
			resultCallback?.onReceiveValue(null)
			return
		}

		if(script == null) {
			resultCallback?.onReceiveValue(null)
			return
		}

		post {
			val webkit = WebKitPlatform.webkit ?: run {
				resultCallback?.onReceiveValue(null)
				return@post
			}
			val view = webView ?: run {
				resultCallback?.onReceiveValue(null)
				return@post
			}

			val id = evalIds.incrementAndGet().toLong()
			val idMemory = Memory(8).apply { setLong(0, id) }
			val callback = object : AsyncReadyCallback {
				override fun invoke(sourceObject: Pointer?, result: Pointer?, userData: Pointer?) {
					var value: String? = null
					try {
						val activeView = sourceObject ?: view
						val jsc = WebKitPlatform.jsc
						val glib = WebKitPlatform.glib
						val gobject = WebKitPlatform.gobject
						val evaluated = webkit.webkit_web_view_evaluate_javascript_finish(activeView, result, null)
						if(evaluated != null) {
							val jsonPtr = jsc?.jsc_value_to_json(evaluated, 0)
							val stringPtr = jsonPtr ?: jsc?.jsc_value_to_string(evaluated)
							if(stringPtr != null) {
								value = stringPtr.getString(0, "UTF-8")
								glib?.g_free(stringPtr)
							}
							gobject?.g_object_unref(evaluated)
						}
					} catch(t: Throwable) {
						Log.e(TAG, "evaluateJavascript failed", t)
					} finally {
						val key = runCatching { userData?.getLong(0) }.getOrNull() ?: id
						pendingEval.remove(key)
						resultCallback?.onReceiveValue(value)
					}
				}
			}

			pendingEval[id] = callback to idMemory
			webkit.webkit_web_view_evaluate_javascript(view, script, -1L, null, null, null, callback, idMemory)
		}
	}

	fun destroy() {
		if(destroyed) return
		destroyed = true

		post {
			val gtk = WebKitPlatform.gtk ?: return@post
			val gobject = WebKitPlatform.gobject ?: return@post
			webView = null
			settings = null

			window?.let { offscreen ->
				runCatching { gtk.gtk_widget_destroy(offscreen) }
				window = null
			}

			userContentManager?.let { manager ->
				runCatching { gobject.g_object_unref(manager) }
				userContentManager = null
			}

			signalCallbacks.clear()
			pendingEval.clear()
		}
	}
}

private class DesktopWebResourceRequest(
	private val url: String,
	private val mainFrame: Boolean
) : WebResourceRequest {
	override fun getUrl(): android.net.Uri = android.net.Uri.parse(url)
	override fun isForMainFrame(): Boolean = mainFrame
}

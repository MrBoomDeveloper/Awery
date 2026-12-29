package android.content

import com.mrboomdev.awery.core.utils.toJavaFile
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.filesDir
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.Properties

/**
 * Desktop implementation of [SharedPreferences]. Stores values in a properties file.
 */
internal class DesktopSharedPreferences(name: String): SharedPreferences {
	private val lock = Any()
	private val file: File
	private val data = mutableMapOf<String, Any>()
	private val listeners = mutableListOf<SharedPreferences.OnSharedPreferenceChangeListener>()

	init {
		val safeName = name.replace(Regex("[^A-Za-z0-9._-]"), "_")
		val dir = File(FileKit.filesDir.toJavaFile(), "extensions/settings/android_prefs")
		dir.mkdirs()
		file = File(dir, "$safeName.properties")
		load()
	}

	private fun load() {
		if(!file.isFile) return

		val props = Properties()
		FileInputStream(file).use { props.load(it) }

		for(key in props.stringPropertyNames()) {
			val raw = props.getProperty(key) ?: continue
			decode(raw)?.let { data[key] = it }
		}
	}

	private fun save() {
		val props = Properties()
		for((key, value) in data) {
			props.setProperty(key, encode(value))
		}

		file.parentFile?.mkdirs()
		FileOutputStream(file).use { props.store(it, null) }
	}

	private fun encode(value: Any): String = when(value) {
		is String -> "s$value"
		is Boolean -> "b$value"
		is Int -> "i$value"
		is Long -> "l$value"
		is Float -> "f$value"
		is Set<*> -> "S" + value.joinToString("\u001f")
		else -> "s$value"
	}

	private fun decode(raw: String): Any? {
		if(raw.isEmpty()) return null

		return when(raw[0]) {
			's' -> raw.substring(1)
			'b' -> raw.substring(1).toBoolean()
			'i' -> raw.substring(1).toIntOrNull()
			'l' -> raw.substring(1).toLongOrNull()
			'f' -> raw.substring(1).toFloatOrNull()
			'S' -> {
				val body = raw.substring(1)
				if(body.isEmpty()) emptySet() else body.split('\u001f').toSet()
			}
			else -> raw
		}
	}

	override fun getAll(): Map<String, *> = synchronized(lock) {
		data.mapValues { (_, value) ->
			if(value is Set<*>) value.toSet() else value
		}
	}

	override fun getString(key: String, defValue: String?): String? = synchronized(lock) {
		data[key] as? String ?: defValue
	}

	override fun getStringSet(key: String, defValues: Set<String>?): Set<String>? = synchronized(lock) {
		@Suppress("UNCHECKED_CAST")
		(data[key] as? Set<String>)?.toSet() ?: defValues
	}

	override fun getInt(key: String, defValue: Int): Int = synchronized(lock) {
		data[key] as? Int ?: defValue
	}

	override fun getLong(key: String, defValue: Long): Long = synchronized(lock) {
		data[key] as? Long ?: defValue
	}

	override fun getFloat(key: String, defValue: Float): Float = synchronized(lock) {
		data[key] as? Float ?: defValue
	}

	override fun getBoolean(key: String, defValue: Boolean): Boolean = synchronized(lock) {
		data[key] as? Boolean ?: defValue
	}

	override fun contains(key: String): Boolean = synchronized(lock) {
		key in data
	}

	override fun edit(): SharedPreferences.Editor = EditorImpl()

	override fun registerOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
		if(listener == null) return
		synchronized(lock) {
			if(listener !in listeners) listeners += listener
		}
	}

	override fun unregisterOnSharedPreferenceChangeListener(listener: SharedPreferences.OnSharedPreferenceChangeListener?) {
		if(listener == null) return
		synchronized(lock) {
			listeners.remove(listener)
		}
	}

	private inner class EditorImpl: SharedPreferences.Editor {
		private val changes = LinkedHashMap<String, Any?>()
		private var clear = false

		override fun putString(key: String, value: String?): SharedPreferences.Editor = apply {
			changes[key] = value
		}

		override fun putStringSet(key: String, values: Set<String>?): SharedPreferences.Editor = apply {
			changes[key] = values?.toSet()
		}

		override fun putInt(key: String, value: Int): SharedPreferences.Editor = apply {
			changes[key] = value
		}

		override fun putLong(key: String, value: Long): SharedPreferences.Editor = apply {
			changes[key] = value
		}

		override fun putFloat(key: String, value: Float): SharedPreferences.Editor = apply {
			changes[key] = value
		}

		override fun putBoolean(key: String, value: Boolean): SharedPreferences.Editor = apply {
			changes[key] = value
		}

		override fun remove(key: String): SharedPreferences.Editor = apply {
			changes[key] = null
		}

		override fun clear(): SharedPreferences.Editor = apply {
			clear = true
			changes.clear()
		}

		override fun commit(): Boolean {
			val changedKeys = mutableListOf<String>()

			synchronized(lock) {
				if(clear) {
					changedKeys += data.keys
					data.clear()
				}

				for((key, value) in changes) {
					val existed = key in data
					val hadValue = data[key]
					if(value == null) data.remove(key) else data[key] = value
					if(existed != (key in data) || hadValue != data[key]) {
						changedKeys += key
					}
				}

				try {
					save()
				} catch(_: Throwable) {
					return false
				}
			}

			val snapshot = synchronized(lock) { listeners.toList() }
			for(listener in snapshot) {
				for(key in changedKeys) {
					try {
						listener.onSharedPreferenceChanged(this@DesktopSharedPreferences, key)
					} catch(_: Throwable) {}
				}
			}

			return true
		}

		override fun apply() {
			commit()
		}
	}
}

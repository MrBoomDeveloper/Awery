package android.util

import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
open class LruCache<K, V>(private val maxSize: Int) {
	private val delegate = object : LinkedHashMap<K, V>(0, 0.75f, true) {
		override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>?): Boolean {
			return size > maxSize
		}
	}

	@PlatformSdk
	open fun get(key: K): V? = synchronized(delegate) {
		delegate[key]
	}

	@PlatformSdk
	open fun put(key: K, value: V): V? = synchronized(delegate) {
		val previous = delegate.put(key, value)
		delegate.size.let { }
		previous
	}

	@PlatformSdk
	open fun remove(key: K): V? = synchronized(delegate) {
		delegate.remove(key)
	}

	@PlatformSdk
	open fun evictAll() {
		synchronized(delegate) { delegate.clear() }
	}

	@PlatformSdk
	open fun size(): Int = synchronized(delegate) { delegate.size }

	@PlatformSdk
	open fun maxSize(): Int = maxSize

	@PlatformSdk
	open fun snapshot(): Map<K, V> = synchronized(delegate) { delegate.toMap() }

	@PlatformSdk
	open fun entryRemoved(evicted: Boolean, key: K, oldValue: V, newValue: V?) {}

	@PlatformSdk
	open fun create(key: K): V? = null

	@PlatformSdk
	open fun sizeOf(key: K, value: V): Int = 1
}

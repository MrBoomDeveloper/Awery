package com.mrboomdev.awery.extension.loaders.watch

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.mrboomdev.awery.data.settings.AwerySettings
import com.mrboomdev.awery.extension.loaders.Extensions
import com.mrboomdev.awery.extension.loaders.Extensions.get
import com.mrboomdev.awery.extension.sdk.Media
import com.mrboomdev.awery.extension.sdk.modules.WatchModule
import com.mrboomdev.awery.resources.Res
import com.mrboomdev.awery.resources.extensions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

class ExtensionsWatcher(
	private val ogExtension: String,
	val media: Media,
	private val coroutineScope: CoroutineScope
): WatcherNode.Variants {
	private val _children = mutableStateListOf<WatcherNode>()
	override val children: List<WatcherNode> = _children
	
	private val _isLoading = mutableStateOf(true)
	override val isLoading by _isLoading

	override val id = "extensions"
	
	private var resolvedTitle by mutableStateOf("")
	override val title get() = resolvedTitle.ifEmpty { "Extensions" }

	override suspend fun load() {
		_isLoading.value = true

		if(resolvedTitle.isEmpty()) {
			runCatching { getString(Res.string.extensions) }.getOrNull()?.also { resolvedTitle = it }
		}
		
		Extensions.getAll<WatchModule>(enabled = true).filter {
			when(AwerySettings.adultContent.value) {
				AwerySettings.AdultContent.SHOW -> true
				AwerySettings.AdultContent.HIDE -> !it.isNsfw
				AwerySettings.AdultContent.ONLY -> it.isNsfw
			}
		}.collect { watchModule ->
			_children += WatcherWatcher(
				ogExtension,
				watchModule, 
				watchModule.get<WatchModule>()!!, 
				media,
				coroutineScope
			).apply {
				coroutineScope.launch(Dispatchers.Default) { 
					load()
				}
			}
		}

		_isLoading.value = false
	}
}
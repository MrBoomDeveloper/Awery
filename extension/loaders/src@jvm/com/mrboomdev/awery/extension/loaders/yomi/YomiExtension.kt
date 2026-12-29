package com.mrboomdev.awery.extension.loaders.yomi

import com.mrboomdev.awery.extension.loaders.Extensions
import com.mrboomdev.awery.extension.sdk.Extension
import com.mrboomdev.awery.extension.sdk.ExtensionLoadException
import com.mrboomdev.awery.extension.sdk.Image
import com.mrboomdev.awery.extension.sdk.Preference
import com.mrboomdev.awery.extension.sdk.modules.ManageableModule
import com.mrboomdev.awery.extension.sdk.modules.ManagerModule
import kotlinx.coroutines.flow.asFlow

/**
 * Desktop representation of an Aniyomi/Tachiyomi extension loaded from an APK.
 */
open class YomiExtension(
	internal val packageInfo: YomiPackageInfo
): Extension {
	private val sources by lazy { YomiLoader.initAllSources(this) }
	override val loadException: ExtensionLoadException? = null

	private val lazyIcon by lazy {
		packageInfo.iconBytes?.let { Image(it) }
	}

	private val lazyIsNsfw by lazy {
		sources.filterIsInstance<AniyomiSource>().any { it.isNsfw }
	}

	override val name: String
		get() = packageInfo.label

	override val id: String
		get() = "yomi_${packageInfo.packageName}"

	override val version: String
		get() = packageInfo.versionName

	override val webpage: String?
		get() = null

	override val lang: String?
		get() = null

	override val isNsfw: Boolean
		get() = lazyIsNsfw

	override val icon: Image?
		get() = lazyIcon

	override fun createModules() = listOf(
		object : ManagerModule {
			override fun getAll() = sources.asFlow()
		},

		object : ManageableModule {
			// Android preferences UI is not supported on desktop yet.
			override fun getPreferences(): List<Preference<*>> = emptyList()
			override fun onSavePreferences(preferences: List<Preference<*>>) {}

			override suspend fun uninstall() {
				packageInfo.apkFile.parentFile?.let { directory ->
					directory.deleteRecursively()
				}
				Extensions.remove(this@YomiExtension)
			}
		}
	)
}

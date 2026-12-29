package com.mrboomdev.awery.extension.loaders.awery

import com.mrboomdev.awery.core.utils.Log
import com.mrboomdev.awery.core.utils.deleteRecursively
import com.mrboomdev.awery.core.utils.toJavaFile
import com.mrboomdev.awery.extension.loaders.Extensions
import com.mrboomdev.awery.extension.sdk.Extension
import com.mrboomdev.awery.extension.sdk.ExtensionLoadException
import com.mrboomdev.awery.extension.sdk.Image
import com.mrboomdev.awery.extension.sdk.Preference
import com.mrboomdev.awery.extension.sdk.modules.ManageableModule
import com.mrboomdev.awery.extension.sdk.modules.ManagerModule
import io.github.vinceglb.filekit.PlatformFile
import io.github.vinceglb.filekit.exists
import io.github.vinceglb.filekit.name
import io.github.vinceglb.filekit.resolve
import kotlinx.coroutines.flow.flow
import java.io.File
import java.nio.file.Files.exists

class ResolvedExtensionParent(
	private val directory: PlatformFile
): Extension {
	private var _loadException: ExtensionLoadException? = null

	private val manifest: AweryExtensionManifest by lazy {
		try {
			File(directory.toJavaFile(), AweryExtensionConstants.manifestPath).readText().let {
				AweryExtensionConstants.manifestJsonFormat.decodeFromString(it)
			}
		} catch(t: Throwable) {
			_loadException = ExtensionLoadException(cause = t)

			AweryExtensionManifest(
				main = "Cannot parse manifest.main field!",
				name = directory.name,
				id = directory.name,
				nsfw = false
			)
		}
	}

	private var children: Extension? = null

	override val icon by lazy {
		val iconPath = manifest.icon ?: return@lazy null

		try {
			Image(File(directory.toJavaFile(), iconPath).readBytes())
		} catch(_: Throwable) {
			Log.e("ResolvedExtensionParent", "Failed to load an icon from $iconPath")
			null
		}
	}

	override val loadException: ExtensionLoadException?
		get() {
			manifest
			return _loadException
		}

	override val name get() = manifest.name
	override val id get() = "${manifest.id}_parent"
	override val version get() = manifest.version
	override val isNsfw get() = manifest.nsfw
	override val webpage get() = manifest.webpage
	override val lang get() = manifest.lang

	private fun loadChildren() {
		children = try {
			loadMain(object : Extension by this {
				override val id = manifest.id
			}, directory.resolve(AweryExtensionConstants.platformBinary).apply {
				if(!exists()) {
					throw ExtensionLoadException.IllegalArchitecture(
						"Platform binary was not found at ${directory.resolve(
							AweryExtensionConstants.platformBinary)}!")
				}

				toJavaFile().setWritable(false)
			}, manifest.main)
		} catch(t: Throwable) {
			_loadException = ExtensionLoadException(cause = t)
			null
		}
	}

	override fun createModules() = listOf(
		object : ManagerModule {
			override fun getAll() = flow {
				if(children == null && loadException == null) {
					loadChildren()
				}

				if(children != null) {
					emit(children!!)
				}
			}
		},

		object : ManageableModule {
			override fun getPreferences(): List<Preference<*>> = emptyList()
			override fun onSavePreferences(preferences: List<Preference<*>>) {}

			override suspend fun uninstall() {
				AweryExtensionConstants.installedDirectory.resolve(manifest.id).deleteRecursively()
				Extensions.remove(this@ResolvedExtensionParent)
			}
		}
	)
}

internal expect fun loadMain(
	parent: Extension,
	binary: PlatformFile,
	main: String
): Extension

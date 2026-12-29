package com.mrboomdev.awery.extension.loaders.yomi

import com.mrboomdev.awery.core.utils.Log
import com.mrboomdev.awery.extension.loaders.FailedExtension
import com.mrboomdev.awery.extension.sdk.Extension
import com.mrboomdev.awery.extension.sdk.ExtensionLoadException
import eu.kanade.tachiyomi.animesource.AnimeSource
import eu.kanade.tachiyomi.animesource.AnimeSourceFactory
import java.net.URLClassLoader

object AniyomiLoader: YomiLoader {
	override val namePrefix = "Aniyomi: "
	override val nsfwMeta = "tachiyomi.animeextension.nsfw"
	override val mainClassMeta = "tachiyomi.animeextension.class"
	override val requiredFeature = "tachiyomi.animeextension"
	override val minVersion = 12.0
	override val maxVersion = 17.999

	override fun loadMain(
		parentExtension: Extension,
		classLoader: ClassLoader,
		main: String,
		isNsfw: Boolean
	): Collection<Extension> = buildList {
		try {
			when(val instance = Class.forName(main, true, classLoader).getConstructor().newInstance()) {
				is AnimeSource -> add(AniyomiSource(parentExtension, instance, isNsfw))

				is AnimeSourceFactory -> addAll(instance.createSources().map {
					AniyomiSource(parentExtension, it, isNsfw)
				})

				else -> throw ExtensionLoadException.IllegalArchitecture("Unknown main class type!")
			}
		} catch(t: Throwable) {
			Log.e("YomiLoader", "Failed to load extension main class $main!", t)
			add(FailedExtension(
				parentExtension = parentExtension,
				id = "${parentExtension.id}_$main",
				loadException = ExtensionLoadException("Failed to create an instance of the extension!", t)
			))
		}
	}
}

interface YomiLoader {
	val mainClassMeta: String?
	val nsfwMeta: String?
	val namePrefix: String
	val requiredFeature: String
	val minVersion: Double
	val maxVersion: Double

	fun loadMain(
		parentExtension: Extension,
		classLoader: ClassLoader,
		main: String,
		isNsfw: Boolean
	): Collection<Extension>

	companion object {
		private val loaders = listOf(AniyomiLoader)

		fun initAllSources(extension: YomiExtension) = buildList<Extension> {
			val info = extension.packageInfo
			if(info.libs.isEmpty()) return@buildList

			val classLoader = URLClassLoader(
				info.libs.map { it.toURI().toURL() }.toTypedArray(),
				YomiLoader::class.java.classLoader
			)

			for(loader in loaders) {
				if(loader.requiredFeature !in info.reqFeatures) continue

				val error = runCatching {
					checkSupportedVersionBounds(info.versionName, loader.minVersion, loader.maxVersion)
				}.exceptionOrNull() as ExtensionLoadException?

				if(error != null) {
					add(FailedExtension(
						parentExtension = extension,
						id = "${extension.id}_${loader::class.simpleName}",
						loadException = error
					))

					continue
				}

				val nsfwValue = info.metaData[loader.nsfwMeta]
				val isNsfw = nsfwValue == "1" || nsfwValue.equals("true", ignoreCase = true)

				info.metaData[loader.mainClassMeta]?.split(";")?.map { main ->
					if(main.startsWith(".")) info.packageName + main else main
				}?.forEach { main ->
					addAll(loader.loadMain(extension, classLoader, main, isNsfw))
				}
			}
		}
	}
}

@Suppress("DEPRECATION")
private fun checkSupportedVersionBounds(
	versionName: String?,
	minVersion: Double,
	maxVersion: Double
) {
	val rawVersion = versionName.orEmpty()
	val firstDotIndex = rawVersion.indexOf(".")
	val secondDotIndex = if(firstDotIndex != -1) rawVersion.indexOf(".", firstDotIndex + 1) else -1
	val normalizedVersion = if(secondDotIndex != -1) {
		rawVersion.substring(0, secondDotIndex)
	} else rawVersion

	val version = normalizedVersion.toDoubleOrNull()
		?: throw ExtensionLoadException.UnsupportedLibVersion(
			version = rawVersion,
			minVersion = minVersion.toString(),
			maxVersion = maxVersion.toString(),
			message = "Unknown library version!"
		)

	if(version < minVersion) {
		throw ExtensionLoadException.UnsupportedLibVersion(
			version = normalizedVersion,
			minVersion = minVersion.toString(),
			maxVersion = maxVersion.toString(),
			message = "Unsupported deprecated library version!"
		)
	}

	if(version > maxVersion) {
		throw ExtensionLoadException.UnsupportedLibVersion(
			version = normalizedVersion,
			minVersion = minVersion.toString(),
			maxVersion = maxVersion.toString(),
			message = "Unsupported new library version!"
		)
	}
}

package com.mrboomdev.awery.extension.loaders.yomi

import com.googlecode.d2j.dex.Dex2jar
import com.mrboomdev.awery.core.utils.Log
import com.mrboomdev.awery.core.utils.deleteRecursively
import com.mrboomdev.awery.core.utils.toJavaFile
import com.mrboomdev.awery.extension.loaders.ExtensionInstallException
import com.mrboomdev.awery.extension.loaders.Extensions
import com.mrboomdev.awery.extension.loaders.awery.AweryExtensionConstants
import com.mrboomdev.awery.extension.sdk.Extension
import io.github.vinceglb.filekit.PlatformFile
import java.io.File
import java.util.zip.ZipFile

/**
 * Installs Aniyomi/Tachiyomi APK extensions on desktop.
 *
 * An APK contains Android dex bytecode. It is converted to JVM jar files
 * using dex2jar and then loaded with a regular URLClassLoader.
 */
object YomiInstaller {
	private val packageNameRegex = Regex("[A-Za-z0-9._-]+")
	private val dexRegex = Regex("classes\\d*\\.dex")
	private const val FRAMES_MARKER = ".converted_v2"

	val installedDirectory: File
		get() = File(AweryExtensionConstants.installedDirectory.toJavaFile().parentFile, "yomi")

	suspend fun install(file: PlatformFile): Extension {
		val apkFile = file.toJavaFile()
		if(!apkFile.isFile) {
			throw ExtensionInstallException.Invalid("Extension file was not found!")
		}

		val parsed = try {
			YomiApkParser.parse(apkFile)
		} catch(t: Throwable) {
			throw ExtensionInstallException.Invalid("Failed to parse extension apk: ${t.message}")
		}

		if(!packageNameRegex.matches(parsed.packageName) || parsed.packageName == "." || parsed.packageName == "..") {
			throw ExtensionInstallException.Invalid("Invalid extension package name!")
		}

		if(AniyomiLoader.requiredFeature !in parsed.reqFeatures) {
			throw ExtensionInstallException.Invalid("This APK is not an Aniyomi extension!")
		}

		if(parsed.metaData[AniyomiLoader.mainClassMeta].isNullOrBlank()) {
			throw ExtensionInstallException.Invalid("Extension main class was not specified!")
		}

		val directory = File(installedDirectory, parsed.packageName).apply {
			if(exists()) deleteRecursively()
			mkdirs()
		}

		val installedApk = File(directory, "base.apk")
		apkFile.copyTo(installedApk, overwrite = true)

		val libs = try {
			convertDex(installedApk, File(directory, "libs"))
		} catch(t: Throwable) {
			directory.deleteRecursively()
			throw ExtensionInstallException.Invalid("Failed to convert extension bytecode: ${t.message}")
		}

		return YomiExtension(parsed.copy(
			apkFile = installedApk,
			libs = libs
		)).also { Extensions.add(it) }
	}

	fun loadInstalled(): List<YomiExtension> {
		val root = installedDirectory
		if(!root.isDirectory) return emptyList()

		return root.listFiles()
			.orEmpty()
			.filter { it.isDirectory && File(it, "base.apk").isFile }
			.mapNotNull { directory ->
				runCatching { loadFromDirectory(directory) }.onFailure { t ->
					Log.e("YomiInstaller", "Failed to load extension from ${directory.name}: ${t.message}")
					t.printStackTrace()
				}.getOrNull()
			}
	}

	private fun loadFromDirectory(directory: File): YomiExtension {
		val apk = File(directory, "base.apk")
		val parsed = YomiApkParser.parse(apk)
		val libsDir = File(directory, "libs")

		val needConvert = !libsDir.isDirectory || libsDir.listFiles().isNullOrEmpty() ||
			libsDir.listFiles().orEmpty().none { it.isFile && it.extension == "jar" } ||
			!File(libsDir, FRAMES_MARKER).isFile ||
			(libsDir.listFiles().orEmpty().minOfOrNull { it.lastModified() } ?: 0L) < apk.lastModified()

		val libs = if(needConvert) convertDex(apk, libsDir) else {
			libsDir.listFiles().orEmpty().filter { it.isFile && it.extension == "jar" }.sortedBy { it.name }
		}

		if(libs.isEmpty()) throw IllegalStateException("No bytecode libraries were found!")

		return YomiExtension(parsed.copy(apkFile = apk, libs = libs))
	}

	private fun convertDex(apk: File, libsDir: File): List<File> {
		if(libsDir.exists()) libsDir.deleteRecursively()
		libsDir.mkdirs()

		ZipFile(apk).use { zip ->
			val dexEntries = zip.entries().asSequence()
				.filter { !it.isDirectory && dexRegex.matches(it.name) }
				.sortedBy { it.name }
				.toList()

			if(dexEntries.isEmpty()) throw IllegalStateException("APK does not contain dex files!")

			return dexEntries.map { entry ->
				val out = File(libsDir, entry.name.removeSuffix(".dex") + ".jar")
				zip.getInputStream(entry).use { input ->
					Dex2jar.from(input)
						.computeFrames(true)
						.dontSanitizeNames(true)
						.to(out.toPath())
				}
				out
			}.also {
				File(libsDir, FRAMES_MARKER).createNewFile()
			}
		}
	}
}

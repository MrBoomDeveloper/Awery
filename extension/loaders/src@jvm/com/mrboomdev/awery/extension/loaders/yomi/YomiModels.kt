package com.mrboomdev.awery.extension.loaders.yomi

import net.dongliu.apk.parser.ApkFile
import java.io.File

data class YomiPackageInfo(
	val packageName: String,
	val versionName: String,
	val label: String,
	val iconBytes: ByteArray?,
	val metaData: Map<String, String>,
	val reqFeatures: List<String>,
	val apkFile: File,
	val libs: List<File>
)

internal object YomiApkParser {
	private val metaDataTagRegex = Regex("<meta-data\\b[^>]*>")
	private val nameAttrRegex = Regex("android:name\\s*=\\s*\"([^\"]*)\"")
	private val valueAttrRegex = Regex("android:value\\s*=\\s*\"([^\"]*)\"")
	private val usesFeatureTagRegex = Regex("<uses-feature\\b[^>]*>")

	fun parse(apk: File): YomiPackageInfo {
		if(!apk.isFile) throw IllegalArgumentException("APK file was not found!")

		ApkFile(apk).use { parser ->
			val meta = parser.getApkMeta()
			val manifest = runCatching { parser.getManifestXml() }.getOrDefault("")
			val metaData = parseMetaData(manifest)
			val features = buildSet {
				meta.usesFeatures?.forEach { feature -> feature.name?.let { add(it) } }
				usesFeatureTagRegex.findAll(manifest).forEach { match ->
					nameAttrRegex.find(match.value)?.groupValues?.getOrNull(1)?.let { add(it) }
				}
			}.toList()

			val packageName = meta.packageName?.takeIf { it.isNotBlank() }
				?: throw IllegalArgumentException("APK package name was not found!")

			val label = meta.label?.trim().orEmpty()
				.substringAfter("Aniyomi: ")
				.substringAfter("Tachiyomi: ")
				.ifBlank { packageName }

			val versionName = meta.versionName?.takeIf { it.isNotBlank() }
				?: meta.versionCode.toString()

			val iconBytes = runCatching { parser.allIcons.firstOrNull()?.data }.getOrNull()

			return YomiPackageInfo(
				packageName = packageName,
				versionName = versionName,
				label = label,
				iconBytes = iconBytes,
				metaData = metaData,
				reqFeatures = features,
				apkFile = apk,
				libs = emptyList()
			)
		}
	}

	private fun parseMetaData(manifest: String): Map<String, String> {
		val result = LinkedHashMap<String, String>()

		for(tag in metaDataTagRegex.findAll(manifest)) {
			val text = tag.value
			val name = nameAttrRegex.find(text)?.groupValues?.getOrNull(1) ?: continue
			val value = valueAttrRegex.find(text)?.groupValues?.getOrNull(1) ?: continue
			result[name] = value
		}

		return result
	}
}

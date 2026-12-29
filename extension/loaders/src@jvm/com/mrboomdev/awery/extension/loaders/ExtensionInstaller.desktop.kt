package com.mrboomdev.awery.extension.loaders

import com.mrboomdev.awery.extension.loaders.awery.AweryExtensionInstaller
import com.mrboomdev.awery.extension.loaders.yomi.YomiInstaller
import com.mrboomdev.awery.extension.sdk.Extension
import io.github.vinceglb.filekit.PlatformFile

internal actual suspend fun installImpl(
	managerId: String,
	file: PlatformFile
): Extension {
	if(managerId == "yomi") {
		return YomiInstaller.install(file)
	}

	return AweryExtensionInstaller.install(file)
}

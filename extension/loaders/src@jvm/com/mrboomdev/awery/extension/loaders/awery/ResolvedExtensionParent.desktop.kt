package com.mrboomdev.awery.extension.loaders.awery

import com.mrboomdev.awery.core.utils.toJavaFile
import com.mrboomdev.awery.extension.sdk.Extension
import io.github.vinceglb.filekit.PlatformFile
import java.net.URLClassLoader

internal actual fun loadMain(
	parent: Extension,
	binary: PlatformFile,
	main: String
): Extension {
	val classLoader = URLClassLoader(
		arrayOf(binary.toJavaFile().toURI().toURL()),
		ResolvedExtensionParent::class.java.classLoader
	)

	return classLoader.loadClass(main)
		.getConstructor(Extension::class.java)
		.newInstance(parent) as Extension
}

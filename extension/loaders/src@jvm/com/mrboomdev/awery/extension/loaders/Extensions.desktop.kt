package com.mrboomdev.awery.extension.loaders

import android.app.Application
import com.mrboomdev.awery.extension.loaders.awery.AweryExtensionConstants
import com.mrboomdev.awery.extension.loaders.awery.ResolvedExtensionParent
import com.mrboomdev.awery.extension.loaders.yomi.YomiInstaller
import com.mrboomdev.awery.extension.sdk.Extension
import io.github.vinceglb.filekit.exists
import io.github.vinceglb.filekit.isRegularFile
import io.github.vinceglb.filekit.list
import kotlinx.coroutines.channels.ProducerScope
import kotlinx.coroutines.launch
import uy.kohesive.injekt.Injekt
import uy.kohesive.injekt.api.addSingleton

actual suspend fun ProducerScope<Extension>.loadAllImpl() {
	Injekt.addSingleton<Application>(Application())

	AweryExtensionConstants.installedDirectory.let {
		if(it.exists()) it else null
	}?.list()?.forEach {
		if(it.isRegularFile()) {
			return@forEach
		}

		launch {
			send(ResolvedExtensionParent(it))
		}
	}

	YomiInstaller.loadInstalled().forEach { extension ->
		launch {
			send(extension)
		}
	}
}

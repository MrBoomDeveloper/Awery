package android.media

import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
open class MediaMetadataRetriever {
	@PlatformSdk
	open fun setDataSource(path: String) {}

	@PlatformSdk
	open fun setDataSource(path: String, headers: Map<String, String>?) {}

	@PlatformSdk
	open fun extractMetadata(keyCode: Int): String? = null

	@PlatformSdk
	open fun release() {}

	companion object {
		const val METADATA_KEY_DURATION = 9
		const val METADATA_KEY_VIDEO_WIDTH = 18
		const val METADATA_KEY_VIDEO_HEIGHT = 19
	}
}

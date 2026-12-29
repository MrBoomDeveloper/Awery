package eu.kanade.tachiyomi.animesource

import com.mrboomdev.awery.android.AndroidUtils
import com.mrboomdev.awery.android.PreferenceScreen
import com.mrboomdev.awery.android.SharedPreferences
import com.mrboomdev.awery.core.utils.PlatformSdk

@PlatformSdk
interface ConfigurableAnimeSource: AnimeSource {
    @PlatformSdk
    fun setupPreferenceScreen(screen: PreferenceScreen)

    fun getSourcePreferences(): SharedPreferences =
        AndroidUtils.getSharedPreferences(preferenceKey())
}

fun ConfigurableAnimeSource.preferenceKey(): String = "source_$id"

fun ConfigurableAnimeSource.sourcePreferences(): SharedPreferences =
    AndroidUtils.getSharedPreferences(preferenceKey())

fun sourcePreferences(key: String): SharedPreferences =
    AndroidUtils.getSharedPreferences(key)

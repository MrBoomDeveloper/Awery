package com.mrboomdev.awery.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import androidx.compose.ui.layout.ContentScale
import com.mrboomdev.awery.core.utils.Log
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ImageInfo
import uk.co.caprica.vlcj.player.base.MediaPlayer
import uk.co.caprica.vlcj.player.base.MediaPlayerEventAdapter
import uk.co.caprica.vlcj.player.component.CallbackMediaPlayerComponent
import uk.co.caprica.vlcj.player.component.InputEvents
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.BufferFormat
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.BufferFormatCallbackAdapter
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.RenderCallbackAdapter
import uk.co.caprica.vlcj.player.embedded.videosurface.callback.format.RV32BufferFormat
import javax.swing.SwingUtilities

@Composable
actual fun MediaPlayer(
    state: MediaPlayerState,
    modifier: Modifier,
    contentScale: ContentScale
) {
    LaunchedEffect(state) {
        state.onAttached()
    }

    val frame = state.frame
    val errorMessage = state.errorMessage

    Box(
        modifier = modifier.background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        if(frame != null) {
            Image(
                bitmap = frame,
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = contentScale
            )
        } else {
            Text(
                color = Color.White,
                text = errorMessage ?: "Preparing the player..."
            )
        }
    }
}

actual class MediaPlayerState actual constructor(
    internal val autoDispose: Boolean,
    private val onEnd: () -> Unit,
    private val onError: (Exception) -> Unit
) {
    private val restoredState = mutableMapOf<String, Any?>()
    private var vlcInitialized = false
    private var triedMpv = false
    private var mpvPlayer: MpvPlayer? = null
    private var mediaPlayer: MediaPlayer? = null
    private var pendingSeek: Long? = null

    internal var component: CallbackMediaPlayerComponent? = null
        private set

    internal var errorMessage by mutableStateOf<String?>(null)
        private set

    internal var frame by mutableStateOf<ImageBitmap?>(null)
        private set

    private val _url = mutableStateOf<String?>(null)
    actual val url by _url

    private val _isLoading = mutableStateOf(false)
    actual val isLoading by _isLoading

    private val _isPaused = mutableStateOf(false)
    actual val isPaused by _isPaused

    private val _position = mutableStateOf(0L)
    actual val position by _position

    private val _bufferedPosition = mutableStateOf(0L)
    actual val bufferedPosition by _bufferedPosition

    private val _duration = mutableStateOf(0L)
    actual val duration by _duration

    private val _aspectRatio = mutableStateOf(16 to 9)
    actual val aspectRatio by _aspectRatio

    private var _didRestoreState = false
    actual val didRestoreState get() = _didRestoreState

    private fun ensureMpv(): MpvPlayer? {
        mpvPlayer?.let { return it }
        if(component != null || triedMpv) return null
        triedMpv = true

        return MpvPlayer.create(
            onFrame = { newFrame -> frame = newFrame },
            onTime = { newTime -> _position.value = newTime },
            onDuration = { newDuration -> _duration.value = newDuration },
            onPaused = { paused -> _isPaused.value = paused },
            onLoading = { loading -> _isLoading.value = loading },
            onEnd = {
                _isPaused.value = true
                SwingUtilities.invokeLater { onEnd() }
            },
            onError = { error ->
                reportError(error.message ?: "Playback error!")
            }
        )?.also {
            mpvPlayer = it
        }
    }

    private fun ensurePlayer(): MediaPlayer? {
        if(vlcInitialized) return mediaPlayer
        vlcInitialized = true

        return try {
            val renderCallback = object : RenderCallbackAdapter() {
                private var width = 0
                private var height = 0
                private var pixels = ByteArray(0)

                fun resize(newWidth: Int, newHeight: Int) {
                    width = newWidth
                    height = newHeight
                    setBuffer(IntArray(newWidth * newHeight))
                    pixels = ByteArray(newWidth * newHeight * 4)
                }

                override fun onDisplay(player: MediaPlayer, buffer: IntArray) {
                    if(width <= 0 || height <= 0) return

                    try {
                        var offset = 0
                        for(value in buffer) {
                            pixels[offset++] = value.toByte()
                            pixels[offset++] = (value shr 8).toByte()
                            pixels[offset++] = (value shr 16).toByte()
                            pixels[offset++] = 0xFF.toByte()
                        }

                        val bitmap = Bitmap()
                        bitmap.allocPixels(ImageInfo.makeS32(width, height, ColorAlphaType.UNPREMUL))
                        bitmap.installPixels(pixels)
                        frame = bitmap.asComposeImageBitmap()
                    } catch(t: Throwable) {
                        Log.e("MediaPlayerDesktop", "Failed to render video frame!", t)
                    }
                }
            }

            val formatCallback = object : BufferFormatCallbackAdapter() {
                override fun getBufferFormat(sourceWidth: Int, sourceHeight: Int): BufferFormat {
                    return RV32BufferFormat(sourceWidth, sourceHeight)
                }

                override fun newFormatSize(bufferWidth: Int, bufferHeight: Int, displayWidth: Int, displayHeight: Int) {
                    renderCallback.resize(displayWidth, displayHeight)
                }
            }

            val newComponent = CallbackMediaPlayerComponent(
                null,
                null,
                InputEvents.NONE,
                false,
                renderCallback,
                formatCallback,
                null
            )
            val newMediaPlayer = newComponent.mediaPlayer()

            newMediaPlayer.events().addMediaPlayerEventListener(object : MediaPlayerEventAdapter() {
                override fun timeChanged(player: MediaPlayer, newTime: Long) {
                    _position.value = newTime
                }

                override fun lengthChanged(player: MediaPlayer, newLength: Long) {
                    _duration.value = newLength
                }

                override fun playing(player: MediaPlayer) {
                    _isPaused.value = false
                    _isLoading.value = false
                }

                override fun paused(player: MediaPlayer) {
                    _isPaused.value = true
                }

                override fun buffering(player: MediaPlayer, newCache: Float) {
                    _isLoading.value = newCache < 100f
                }

                override fun finished(player: MediaPlayer) {
                    _isPaused.value = true
                    SwingUtilities.invokeLater { onEnd() }
                }

                override fun error(player: MediaPlayer) {
                    _isPaused.value = true
                    _isLoading.value = false
                    reportError("Playback error!")
                }
            })

            component = newComponent
            mediaPlayer = newMediaPlayer
            newMediaPlayer
        } catch(t: Throwable) {
            Log.e("MediaPlayerDesktop", "Failed to initialize VLC!", t)
            reportError("VLC is not available on this computer. Install VLC to play video.")
            null
        }
    }

    private fun reportError(message: String) {
        errorMessage = message
        _isLoading.value = false
        SwingUtilities.invokeLater {
            onError(Exception(message))
        }
    }

    internal fun onAttached() {
        if(_url.value != null || restoredState.isEmpty()) return

        val restoredUrl = restoredState["url"] as? String ?: return
        val restoredPosition = restoredState["position"] as? Long ?: 0L
        val wasPaused = restoredState["isPaused"] as? Boolean == true
        restoredState.clear()

        pendingSeek = restoredPosition
        setUrl(restoredUrl)

        if(!wasPaused) {
            play()
        }
    }

    actual fun setUrl(url: String?, headers: Map<String, String>) {
        _url.value = url

        val mpv = mpvPlayer ?: if(url != null) ensureMpv() else null
        if(mpv != null) {
            if(url == null) {
                _isLoading.value = false
                frame = null
                mpv.setUrl(null, headers)
                return
            }

            _isLoading.value = true
            _position.value = 0
            _duration.value = 0
            frame = null
            mpv.setUrl(url, headers)

            pendingSeek?.also { position ->
                pendingSeek = null
                mpv.seekTo(position)
            }
            return
        }

        val player = ensurePlayer() ?: return

        if(url == null) {
            player.controls().stop()
            _isLoading.value = false
            frame = null
            return
        }

        _isLoading.value = true
        player.media().prepare(url)

        pendingSeek?.also { position ->
            pendingSeek = null
            player.controls().setTime(position)
        }
    }

    actual fun play() {
        val mpv = mpvPlayer ?: ensureMpv()
        if(mpv != null) {
            mpv.play()
            return
        }

        val player = ensurePlayer() ?: return
        if(player.status().isPlaying) return
        player.controls().play()
    }

    actual fun pause() {
        if(mpvPlayer != null) {
            mpvPlayer?.pause()
            return
        }
        mediaPlayer?.controls()?.setPause(true)
    }

    actual fun seekTo(position: Long) {
        _position.value = position
        if(mpvPlayer != null) {
            mpvPlayer?.seekTo(position)
            return
        }
        mediaPlayer?.controls()?.setTime(position)
    }

    actual fun dispose() {
        vlcInitialized = false
        triedMpv = false
        pendingSeek = null

        try {
            mpvPlayer?.dispose()
        } catch(t: Throwable) {
            Log.e("MediaPlayerDesktop", "Failed to release mpv player!", t)
        }
        mpvPlayer = null

        try {
            mediaPlayer?.controls()?.stop()
            component?.release()
        } catch(t: Throwable) {
            Log.e("MediaPlayerDesktop", "Failed to release player!", t)
        }

        mediaPlayer = null
        component = null
        frame = null
        errorMessage = null
        _isLoading.value = false
    }

    internal actual fun saveState(state: MutableMap<String, Any?>) {
        state["url"] = _url.value
        state["position"] = _position.value
        state["isPaused"] = _isPaused.value
    }

    internal actual fun restoreState(state: Map<String, Any?>) {
        _didRestoreState = true
        restoredState.putAll(state)
    }

    actual companion object {}
}

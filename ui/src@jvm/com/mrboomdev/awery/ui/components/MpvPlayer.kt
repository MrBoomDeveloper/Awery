package com.mrboomdev.awery.ui.components

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asComposeImageBitmap
import com.mrboomdev.awery.core.utils.Log
import com.sun.jna.Callback
import com.sun.jna.Library
import com.sun.jna.Memory
import com.sun.jna.Native
import com.sun.jna.Platform
import com.sun.jna.Pointer
import com.sun.jna.StringArray
import com.sun.jna.ptr.PointerByReference
import org.jetbrains.skia.Bitmap
import org.jetbrains.skia.ColorAlphaType
import org.jetbrains.skia.ImageInfo
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

private interface LibC : Library {
    fun setlocale(category: Int, locale: String): Pointer?
}

private interface LibMpv : Library {
    fun mpv_create(): Pointer?
    fun mpv_initialize(ctx: Pointer): Int
    fun mpv_terminate_destroy(ctx: Pointer)
    fun mpv_set_option_string(ctx: Pointer, name: String, data: String): Int
    fun mpv_set_property_string(ctx: Pointer, name: String, data: String): Int
    fun mpv_get_property(ctx: Pointer, name: String, format: Int, data: Pointer): Int
    fun mpv_command(ctx: Pointer, args: Pointer): Int
    fun mpv_render_context_create(res: PointerByReference, mpv: Pointer, params: Pointer): Int
    fun mpv_render_context_set_update_callback(ctx: Pointer, cb: UpdateCallback?, cbCtx: Pointer?)
    fun mpv_render_context_update(ctx: Pointer): Long
    fun mpv_render_context_render(ctx: Pointer, params: Pointer): Int
    fun mpv_render_context_free(ctx: Pointer)
    fun mpv_error_string(error: Int): String?
}

private interface UpdateCallback : Callback {
    fun invoke(ctx: Pointer?)
}

internal class MpvPlayer private constructor(
    private val lib: LibMpv,
    private val handle: Pointer,
    private val renderContext: Pointer,
    private val onFrame: (ImageBitmap?) -> Unit,
    private val onTime: (Long) -> Unit,
    private val onDuration: (Long) -> Unit,
    private val onPaused: (Boolean) -> Unit,
    private val onLoading: (Boolean) -> Unit,
    private val onEnd: () -> Unit,
    private val onError: (Exception) -> Unit
) {
    private val running = AtomicBoolean(true)
    private val dirty = AtomicBoolean(false)
    private val hasFrame = AtomicBoolean(false)
    private val ended = AtomicBoolean(false)
    private val loaded = AtomicBoolean(false)
    private val restarting = AtomicBoolean(false)
    private val pendingSeekMs = AtomicLong(-1L)

    private val updateCallback = object : UpdateCallback {
        override fun invoke(ctx: Pointer?) {
            dirty.set(true)
        }
    }

    private val renderThread = Thread({ renderLoop() }, "awery-mpv-render").apply {
        isDaemon = true
    }

    private val pollThread = Thread({ pollLoop() }, "awery-mpv-poll").apply {
        isDaemon = true
    }

    fun start() {
        renderThread.start()
        pollThread.start()
    }

    private data class Target(
        val width: Int,
        val height: Int,
        val stride: Int,
        val bytes: ByteArray,
        val buffer: Memory,
        val pointer: Pointer,
        val params: Memory,
        val helpers: List<Memory>
    )

    private fun createTarget(width: Int, height: Int): Target {
        val rowBytes = width * 4
        val stride = ((rowBytes + 63) / 64) * 64
        val buffer = Memory(stride.toLong() * height + 64)
        val alignOffset = ((64 - (Pointer.nativeValue(buffer) % 64)) % 64).toInt()
        val pointer = buffer.share(alignOffset.toLong())

        val sizeMem = Memory(8)
        sizeMem.setInt(0, width)
        sizeMem.setInt(4, height)

        val formatMem = Memory(8)
        formatMem.setString(0, "bgr0")

        val strideMem = Memory(8)
        strideMem.setLong(0, stride.toLong())

        val params = Memory(16L * 5)
        writeParam(params, 0, 17, sizeMem)
        writeParam(params, 1, 18, formatMem)
        writeParam(params, 2, 19, strideMem)
        writeParam(params, 3, 20, pointer)
        writeParam(params, 4, 0, null)

        return Target(
            width = width,
            height = height,
            stride = stride,
            bytes = ByteArray(rowBytes * height),
            buffer = buffer,
            pointer = pointer,
            params = params,
            helpers = listOf(sizeMem, formatMem, strideMem)
        )
    }

    private fun writeParam(memory: Memory, index: Int, type: Int, data: Pointer?) {
        val offset = index * 16
        memory.setInt(offset.toLong(), type)
        memory.setPointer((offset + 8).toLong(), data)
    }

    private fun renderLoop() {
        val propertyMem = Memory(8)
        var target: Target? = null
        var targetWidth = 0
        var targetHeight = 0

        try {
            while(running.get()) {
                val desiredWidth = getInt64(propertyMem, "dwidth")?.toInt()?.takeIf { it > 0 } ?: targetWidth.takeIf { it > 0 } ?: 1280
                val desiredHeight = getInt64(propertyMem, "dheight")?.toInt()?.takeIf { it > 0 } ?: targetHeight.takeIf { it > 0 } ?: 720

                if(target == null || desiredWidth != targetWidth || desiredHeight != targetHeight) {
                    targetWidth = desiredWidth
                    targetHeight = desiredHeight
                    target = createTarget(targetWidth, targetHeight)
                    dirty.set(true)
                }

                if(dirty.getAndSet(false)) {
                    val flags = lib.mpv_render_context_update(renderContext)
                    if((flags and 1L) != 0L) {
                        val rc = lib.mpv_render_context_render(renderContext, target.params)
                        if(rc < 0) {
                            Log.e("MpvPlayer", "Failed to render frame: ${lib.mpv_error_string(rc)}")
                            continue
                        }

                        val rowBytes = targetWidth * 4
                        if(target.stride == rowBytes) {
                            target.pointer.read(0, target.bytes, 0, target.bytes.size)
                        } else {
                            for(y in 0 until targetHeight) {
                                target.pointer.read(y.toLong() * target.stride, target.bytes, y * rowBytes, rowBytes)
                            }
                        }

                        var i = 3
                        while(i < target.bytes.size) {
                            target.bytes[i] = 0xFF.toByte()
                            i += 4
                        }

                        val bitmap = Bitmap()
                        bitmap.allocPixels(ImageInfo.makeS32(targetWidth, targetHeight, ColorAlphaType.UNPREMUL))
                        bitmap.installPixels(target.bytes)
                        onFrame(bitmap.asComposeImageBitmap())

                        if(hasFrame.compareAndSet(false, true)) {
                            onLoading(false)
                        }
                    }
                }

                Thread.sleep(5)
            }
        } catch(t: Throwable) {
            if(running.get()) {
                Log.e("MpvPlayer", "Render loop failed!", t)
                onError(Exception(t))
            }
        }
    }

    private fun pollLoop() {
        val doubleMem = Memory(8)
        val pauseMem = Memory(4)
        val cacheMem = Memory(4)
        val eofMem = Memory(4)

        try {
            while(running.get()) {
                val pendingSeek = pendingSeekMs.get()
                if(pendingSeek >= 0L) {
                    val rc = command("seek", formatSeconds(pendingSeek), "absolute")
                    if(rc >= 0) {
                        pendingSeekMs.compareAndSet(pendingSeek, -1L)
                    }
                }

                if(loaded.get()) {
                    if(lib.mpv_get_property(handle, "time-pos", 5, doubleMem) >= 0) {
                        onTime((doubleMem.getDouble(0) * 1000.0).toLong())
                    }

                    if(lib.mpv_get_property(handle, "duration", 5, doubleMem) >= 0) {
                        onDuration((doubleMem.getDouble(0) * 1000.0).toLong())
                    }
                }

                val isEof = loaded.get() &&
                    lib.mpv_get_property(handle, "eof-reached", 3, eofMem) >= 0 &&
                    eofMem.getInt(0) != 0

                if(isEof && !restarting.get()) {
                    if(ended.compareAndSet(false, true)) {
                        onPaused(true)
                        onEnd()
                    }
                } else if(!isEof) {
                    ended.set(false)
                    restarting.set(false)
                }

                if(loaded.get() && !isEof && lib.mpv_get_property(handle, "pause", 3, pauseMem) >= 0) {
                    val paused = pauseMem.getInt(0) != 0
                    onPaused(paused)
                    if(!paused) {
                        onLoading(false)
                    }
                }

                if(loaded.get() && lib.mpv_get_property(handle, "paused-for-cache", 3, cacheMem) >= 0) {
                    onLoading(cacheMem.getInt(0) != 0)
                }

                Thread.sleep(100)
            }
        } catch(t: Throwable) {
            if(running.get()) {
                Log.e("MpvPlayer", "Poll loop failed!", t)
                onError(Exception(t))
            }
        }
    }

    private fun getInt64(memory: Memory, name: String): Long? {
        return if(lib.mpv_get_property(handle, name, 4, memory) >= 0) memory.getLong(0) else null
    }

    private fun command(vararg args: String): Int {
        return lib.mpv_command(handle, StringArray(arrayOf(*args)))
    }

    private fun formatSeconds(milliseconds: Long): String {
        return (milliseconds / 1000.0).toString()
    }

    fun setUrl(url: String?, headers: Map<String, String>) {
        ended.set(false)
        loaded.set(false)
        restarting.set(false)
        hasFrame.set(false)
        pendingSeekMs.set(-1L)

        if(url == null) {
            command("stop")
            onFrame(null)
            onLoading(false)
            return
        }

        lib.mpv_set_property_string(handle, "pause", "yes")

        if(headers.isNotEmpty()) {
            val fields = headers.entries.joinToString(",") { "${it.key}: ${it.value}" }
            lib.mpv_set_property_string(handle, "http-header-fields", fields)
        } else {
            lib.mpv_set_property_string(handle, "http-header-fields", "")
        }

        val rc = command("loadfile", url, "replace")
        if(rc < 0) {
            onError(Exception("mpv failed to open the video: ${lib.mpv_error_string(rc)}"))
            return
        }

        loaded.set(true)
        onLoading(true)
        dirty.set(true)
    }

    fun play() {
        if(ended.getAndSet(false)) {
            restarting.set(true)
            command("seek", "0", "absolute")
        }
        lib.mpv_set_property_string(handle, "pause", "no")
        onPaused(false)
        dirty.set(true)
    }

    fun pause() {
        lib.mpv_set_property_string(handle, "pause", "yes")
        onPaused(true)
    }

    fun seekTo(positionMs: Long) {
        val target = positionMs.coerceAtLeast(0L)
        ended.set(false)
        restarting.set(false)
        pendingSeekMs.set(target)

        val rc = command("seek", formatSeconds(target), "absolute")
        if(rc >= 0) {
            pendingSeekMs.compareAndSet(target, -1L)
        }
        dirty.set(true)
    }

    fun dispose() {
        if(!running.compareAndSet(true, false)) return
        loaded.set(false)

        try {
            command("stop")
        } catch(_: Throwable) {}

        try {
            renderThread.join(1500)
            pollThread.join(500)
        } catch(_: InterruptedException) {}

        try {
            lib.mpv_render_context_free(renderContext)
        } catch(t: Throwable) {
            Log.e("MpvPlayer", "Failed to free render context!", t)
        }

        try {
            lib.mpv_terminate_destroy(handle)
        } catch(t: Throwable) {
            Log.e("MpvPlayer", "Failed to terminate mpv!", t)
        }
    }

    companion object {
        fun create(
            onFrame: (ImageBitmap?) -> Unit,
            onTime: (Long) -> Unit,
            onDuration: (Long) -> Unit,
            onPaused: (Boolean) -> Unit,
            onLoading: (Boolean) -> Unit,
            onEnd: () -> Unit,
            onError: (Exception) -> Unit
        ): MpvPlayer? {
            return try {
                ensureCNumericLocale()
                val lib = Native.load("mpv", LibMpv::class.java)
                val handle = lib.mpv_create() ?: return null

                val options = listOf(
                    "vo" to "libmpv",
                    "hwdec" to "no",
                    "audio-display" to "no",
                    "idle" to "yes",
                    "keep-open" to "yes",
                    "pause" to "yes",
                    "terminal" to "no",
                    "msg-level" to "all=no",
                    "osc" to "no",
                    "video-timing-offset" to "0"
                )

                for((name, value) in options) {
                    lib.mpv_set_option_string(handle, name, value)
                }

                val initResult = lib.mpv_initialize(handle)
                if(initResult < 0) {
                    Log.e("MpvPlayer", "mpv_initialize failed: ${lib.mpv_error_string(initResult)}")
                    lib.mpv_terminate_destroy(handle)
                    return null
                }

                val apiType = Memory(16)
                apiType.setString(0, "sw")

                val createParams = Memory(16L * 2)
                writeParamStatic(createParams, 0, 1, apiType)
                writeParamStatic(createParams, 1, 0, null)

                val renderRef = PointerByReference()
                val createResult = lib.mpv_render_context_create(renderRef, handle, createParams)
                if(createResult < 0) {
                    Log.e("MpvPlayer", "mpv_render_context_create failed: ${lib.mpv_error_string(createResult)}")
                    lib.mpv_terminate_destroy(handle)
                    return null
                }

                val renderContext = renderRef.value
                val player = MpvPlayer(
                    lib = lib,
                    handle = handle,
                    renderContext = renderContext,
                    onFrame = onFrame,
                    onTime = onTime,
                    onDuration = onDuration,
                    onPaused = onPaused,
                    onLoading = onLoading,
                    onEnd = onEnd,
                    onError = onError
                )
                lib.mpv_render_context_set_update_callback(renderContext, player.updateCallback, null)
                player.start()
                player
            } catch(t: Throwable) {
                Log.e("MpvPlayer", "libmpv is not available!", t)
                null
            }
        }

        private fun writeParamStatic(memory: Memory, index: Int, type: Int, data: Pointer?) {
            val offset = index * 16
            memory.setInt(offset.toLong(), type)
            memory.setPointer((offset + 8).toLong(), data)
        }

        private fun ensureCNumericLocale() {
            try {
                val libraryName = if(System.getProperty("os.name").lowercase().contains("win")) "msvcrt" else "c"
                val libc: LibC = Native.load(libraryName, LibC::class.java)
                libc.setlocale(1, "C")
            } catch(t: Throwable) {
                Log.e("MpvPlayer", "Failed to set C numeric locale!", t)
            }
        }
    }
}

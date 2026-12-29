package com.multicamstudio

import android.content.ContentValues
import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Rect
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.os.Build
import android.os.Environment
import android.os.SystemClock
import android.net.Uri
import android.provider.MediaStore
import android.view.Surface
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Encodes the currently selected camera preview frames into one MP4 program file. */
class ProgramRecorder(
    private val resolver: ContentResolver,
    private val fallbackDirectory: File,
    private val width: Int = 1280,
    private val height: Int = 720
) {
    private var codec: MediaCodec? = null
    private var inputSurface: Surface? = null
    private var muxer: MediaMuxer? = null
    private var muxerStarted = false
    private var trackIndex = -1
    private var outputFile: File? = null
    private var outputDescriptor: android.os.ParcelFileDescriptor? = null
    private var outputUri: Uri? = null
    private var started = false

    @Synchronized
    fun start() {
        check(!started) { "Program recording already active" }
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "MultiCam_Program_$stamp.mp4")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/MultiCam Studio")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    outputUri = uri
                    outputDescriptor = resolver.openFileDescriptor(uri, "w")
                }
            } catch (_: Exception) {
                outputDescriptor = null
            }
        }
        val pfd = outputDescriptor
        if (pfd != null) {
            muxer = MediaMuxer(pfd.fileDescriptor, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        } else {
            outputUri?.let { try { resolver.delete(it, null, null) } catch (_: Exception) { } }
            outputUri = null
            fallbackDirectory.mkdirs()
            outputFile = File(fallbackDirectory, "MultiCam_Program_$stamp.mp4")
            muxer = MediaMuxer(outputFile!!.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
        }

        val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 4_000_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, 15)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
        }
        val encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
        encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        inputSurface = encoder.createInputSurface()
        encoder.start()
        codec = encoder
        started = true
    }

    @Synchronized
    fun writeFrame(bitmap: Bitmap) {
        if (!started) return
        val surface = inputSurface ?: return
        val canvas: Canvas = try { surface.lockCanvas(null) } catch (_: Exception) { return }
        try {
            canvas.drawColor(android.graphics.Color.BLACK)
            val src = Rect(0, 0, bitmap.width, bitmap.height)
            val dst = fitRect(bitmap.width, bitmap.height, width, height)
            canvas.drawBitmap(bitmap, src, dst, null)
        } finally {
            surface.unlockCanvasAndPost(canvas)
        }
        drain(false)
    }

    private fun fitRect(sw: Int, sh: Int, dw: Int, dh: Int): Rect {
        val scale = minOf(dw.toFloat() / sw, dh.toFloat() / sh)
        val w = (sw * scale).toInt()
        val h = (sh * scale).toInt()
        val left = (dw - w) / 2
        val top = (dh - h) / 2
        return Rect(left, top, left + w, top + h)
    }

    private fun drain(endOfStream: Boolean) {
        val encoder = codec ?: return
        val info = MediaCodec.BufferInfo()
        var done = false
        val deadline = if (endOfStream) SystemClock.elapsedRealtime() + 15_000L else Long.MAX_VALUE
        while (!done) {
            if (endOfStream && SystemClock.elapsedRealtime() >= deadline) {
                throw IllegalStateException("ভিডিও encoder সময়মতো বন্ধ হয়নি")
            }
            val index = encoder.dequeueOutputBuffer(info, if (endOfStream) 10_000 else 0)
            when {
                index == MediaCodec.INFO_TRY_AGAIN_LATER -> done = !endOfStream
                index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    check(!muxerStarted) { "Encoder format changed twice" }
                    trackIndex = muxer!!.addTrack(encoder.outputFormat)
                    muxer!!.start()
                    muxerStarted = true
                }
                index >= 0 -> {
                    val buffer = encoder.getOutputBuffer(index)
                    val codecConfig = (info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) != 0
                    if (buffer != null && info.size > 0 && muxerStarted && !codecConfig) {
                        buffer.position(info.offset)
                        buffer.limit(info.offset + info.size)
                        muxer!!.writeSampleData(trackIndex, buffer, info)
                    }
                    val eos = (info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0
                    encoder.releaseOutputBuffer(index, false)
                    if (eos) done = true
                }
            }
        }
    }

    @Synchronized
    fun stop() {
        if (!started) return
        var eosDrained = false
        var muxerFinalized = false
        try {
            codec?.signalEndOfInputStream()
            drain(true)
            eosDrained = true
        } finally {
            try { codec?.stop() } catch (_: Exception) { }
            try { codec?.release() } catch (_: Exception) { }
            try { inputSurface?.release() } catch (_: Exception) { }
            try {
                if (muxerStarted) {
                    muxer?.stop()
                    muxerFinalized = eosDrained
                }
            } catch (_: Exception) { }
            try { muxer?.release() } catch (_: Exception) { }
            try { outputDescriptor?.close() } catch (_: Exception) { }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try {
                    outputUri?.let { uri ->
                        if (muxerFinalized) {
                            resolver.update(uri, ContentValues().apply {
                                put(MediaStore.Video.Media.IS_PENDING, 0)
                            }, null, null)
                        } else {
                            resolver.delete(uri, null, null)
                        }
                    }
                } catch (_: Exception) { }
            } else if (!muxerFinalized) {
                try { outputFile?.delete() } catch (_: Exception) { }
            }
            outputUri = null
            outputFile = null
            codec = null
            inputSurface = null
            muxer = null
            outputDescriptor = null
            muxerStarted = false
            started = false
        }
    }
}

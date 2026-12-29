package com.multicamstudio

import fi.iki.elonen.NanoHTTPD
import java.util.concurrent.atomic.AtomicReference

class CameraHttpServer(
    private val onStartRecording: () -> Unit,
    private val onStopRecording: () -> Unit
) : NanoHTTPD("0.0.0.0", 8765) {
    private val latestJpeg = AtomicReference<ByteArray?>(null)

    fun updateFrame(jpeg: ByteArray) {
        latestJpeg.set(jpeg)
    }

    override fun serve(session: IHTTPSession): Response {
        return when (session.uri) {
            "/status" -> newFixedLengthResponse(Response.Status.OK, "application/json", """{"role":"camera","ready":true}""")
            "/start" -> {
                onStartRecording()
                newFixedLengthResponse(Response.Status.OK, "text/plain", "START_REQUESTED")
            }
            "/stop" -> {
                onStopRecording()
                newFixedLengthResponse(Response.Status.OK, "text/plain", "STOP_REQUESTED")
            }
            "/frame" -> {
                val bytes = latestJpeg.get()
                if (bytes == null) newFixedLengthResponse(Response.Status.SERVICE_UNAVAILABLE, "text/plain", "Camera warming up")
                else newFixedLengthResponse(Response.Status.OK, "image/jpeg", bytes.inputStream(), bytes.size.toLong())
            }
            else -> newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not found")
        }
    }
}

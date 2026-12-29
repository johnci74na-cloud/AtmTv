package com.multicamstudio

import android.Manifest
import android.content.pm.PackageManager
import android.content.ContentValues
import android.provider.MediaStore
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.graphics.Rect
import android.graphics.YuvImage
import android.os.Bundle
import android.os.Environment
import android.webkit.WebView
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.io.ByteArrayOutputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors
import java.util.concurrent.ExecutorService
import fi.iki.elonen.NanoHTTPD
import kotlinx.coroutines.withContext

private enum class DeviceRole { CONTROLLER, CAMERA }

class MainActivity : ComponentActivity() {
    private var cameraRecording: Recording? = null
    private var cameraServer: CameraHttpServer? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MultiCamApp(
                onStartCameraServer = { startCameraServer() },
                onStopCameraServer = { stopCameraServer() }
            )
        }
    }

    private fun startCameraServer() {
        if (cameraServer != null) return
        val server = CameraHttpServer(
            onStartRecording = { runOnUiThread { startCameraRecording() } },
            onStopRecording = { runOnUiThread { stopCameraRecording() } }
        )
        try {
            server.start(NanoHTTPD.SOCKET_READ_TIMEOUT, false)
            cameraServer = server
            latestFrameSink = server::updateFrame
        } catch (_: Exception) {
            cameraServer = null
        }
    }

    private fun startCameraRecording() {
        val capture = activeVideoCapture ?: return
        if (cameraRecording != null) return
        val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val contentValues = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, "MultiCam_$stamp.mp4")
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/MultiCam Studio")
            }
        }
        val options = MediaStoreOutputOptions.Builder(
            contentResolver,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        ).setContentValues(contentValues).build()
        try {
            var pending = capture.output.prepareRecording(this, options)
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
                pending = pending.withAudioEnabled()
            }
            cameraRecording = pending.start(ContextCompat.getMainExecutor(this)) { event ->
                    if (event is VideoRecordEvent.Finalize) cameraRecording = null
                }
        } catch (_: Exception) {
            cameraRecording = null
        }
    }

    private fun stopCameraRecording() {
        try { cameraRecording?.stop() } catch (_: Exception) { }
        cameraRecording = null
    }

    private fun stopCameraServer() {
        stopCameraRecording()
        try { cameraServer?.stop() } catch (_: Exception) { }
        cameraServer = null
        latestFrameSink = null
    }

    override fun onDestroy() {
        stopCameraServer()
        super.onDestroy()
    }

    companion object {
        @Volatile var activeVideoCapture: VideoCapture<Recorder>? = null
    }
}

@Composable
private fun MultiCamApp(
    onStartCameraServer: () -> Unit,
    onStopCameraServer: () -> Unit
) {
    var role by remember { mutableStateOf<DeviceRole?>(null) }
    MaterialTheme {
        Surface(Modifier.fillMaxSize()) {
            when (role) {
                null -> RoleChooser(
                    onController = { role = DeviceRole.CONTROLLER },
                    onCamera = { role = DeviceRole.CAMERA }
                )
                DeviceRole.CAMERA -> CameraScreen(onStartCameraServer, onStopCameraServer) { role = null }
                DeviceRole.CONTROLLER -> ControllerScreen { role = null }
            }
        }
    }
}

@Composable
private fun RoleChooser(onController: () -> Unit, onCamera: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("MultiCam Studio", style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(8.dp))
        Text("একটি মোবাইল দিয়ে ২–৩টি ক্যামেরা নিয়ন্ত্রণ করুন")
        Spacer(Modifier.height(28.dp))
        Button(onClick = onController, modifier = Modifier.fillMaxWidth()) { Text("Master / Controller") }
        Spacer(Modifier.height(12.dp))
        Button(onClick = onCamera, modifier = Modifier.fillMaxWidth()) { Text("Camera Phone") }
    }
}

@Composable
private fun CameraScreen(
    onStartServer: () -> Unit,
    onStopServer: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var permissionGranted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var serverStarted by remember { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        permissionGranted = grants[Manifest.permission.CAMERA] == true
    }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var boundProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var analysisExecutor by remember { mutableStateOf<ExecutorService?>(null) }

    LaunchedEffect(permissionGranted, previewView) {
        val view = previewView ?: return@LaunchedEffect
        if (!permissionGranted) return@LaunchedEffect
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val provider = future.get()
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(view.surfaceProvider) }
                val recorder = Recorder.Builder().setQualitySelector(QualitySelector.from(Quality.HD)).build()
                val videoCapture = VideoCapture.withOutput(recorder)
                MainActivity.activeVideoCapture = videoCapture
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .setTargetResolution(android.util.Size(640, 360))
                    .build()
                val executor = Executors.newSingleThreadExecutor()
                analysisExecutor = executor
                analysis.setAnalyzer(executor) { image ->
                    try {
                        val nv21 = imageToNv21(image)
                        val yuv = YuvImage(nv21, ImageFormat.NV21, image.width, image.height, null)
                        val out = ByteArrayOutputStream()
                        yuv.compressToJpeg(Rect(0, 0, image.width, image.height), 60, out)
                        latestFrameSink?.invoke(out.toByteArray())
                    } catch (_: Exception) {
                    } finally {
                        image.close()
                    }
                }
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, videoCapture, analysis)
                boundProvider = provider
                onStartServer()
                serverStarted = true
            } catch (_: Exception) {
                serverStarted = false
            }
        }, ContextCompat.getMainExecutor(context))
    }

    DisposableEffect(Unit) {
        onDispose {
            onStopServer()
            try { boundProvider?.unbindAll() } catch (_: Exception) { }
            boundProvider = null
            analysisExecutor?.shutdown()
            analysisExecutor = null
            MainActivity.activeVideoCapture = null
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Camera Phone", style = MaterialTheme.typography.headlineMedium)
        Text(if (serverStarted) "Camera server active • Port 8765" else "Camera setup")
        Spacer(Modifier.height(12.dp))
        AndroidView(
            factory = { ctx -> PreviewView(ctx).also { previewView = it } },
            modifier = Modifier.fillMaxWidth().weight(1f)
        )
        Spacer(Modifier.height(12.dp))
        Button(
            onClick = {
                permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO))
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text(if (permissionGranted) "Camera permission ready" else "Allow camera and microphone") }
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back") }
    }
}


/** Converts CameraX YUV_420_888 planes to NV21 while respecting row and pixel strides. */
private fun imageToNv21(image: androidx.camera.core.ImageProxy): ByteArray {
    val width = image.width
    val height = image.height
    val ySize = width * height
    val chromaWidth = (width + 1) / 2
    val chromaHeight = (height + 1) / 2
    val output = ByteArray(ySize + 2 * chromaWidth * chromaHeight)
    val yPlane = image.planes[0]
    val uPlane = image.planes[1]
    val vPlane = image.planes[2]

    val yBuffer = yPlane.buffer.duplicate()
    var outIndex = 0
    for (row in 0 until height) {
        val rowStart = row * yPlane.rowStride
        for (col in 0 until width) {
            output[outIndex++] = yBuffer.get(rowStart + col * yPlane.pixelStride)
        }
    }

    val uBuffer = uPlane.buffer.duplicate()
    val vBuffer = vPlane.buffer.duplicate()
    val chromaStart = ySize
    for (row in 0 until chromaHeight) {
        for (col in 0 until chromaWidth) {
            val uIndex = row * uPlane.rowStride + col * uPlane.pixelStride
            val vIndex = row * vPlane.rowStride + col * vPlane.pixelStride
            output[chromaStart + (row * chromaWidth + col) * 2] = vBuffer.get(vIndex)
            output[chromaStart + (row * chromaWidth + col) * 2 + 1] = uBuffer.get(uIndex)
        }
    }
    return output
}

@Volatile
private var latestFrameSink: ((ByteArray) -> Unit)? = null

@Composable
private fun ControllerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var ipInput by remember { mutableStateOf("") }
    val cameras = remember { mutableStateListOf<String>() }
    var selected by remember { mutableIntStateOf(0) }
    var status by remember { mutableStateOf("একই Wi-Fi / Hotspot-এ Camera ফোন যুক্ত করুন") }
    var programRecording by remember { mutableStateOf(false) }
    var programRecorder by remember { mutableStateOf<ProgramRecorder?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(programRecording, selected, cameras.size, programRecorder) {
        while (isActive && programRecording) {
            val ip = cameras.getOrNull(selected)
            if (ip != null) {
                val bitmap = withContext(Dispatchers.IO) { fetchFrameBitmap(ip) }
                if (bitmap != null) {
                    withContext(Dispatchers.IO) { programRecorder?.writeFrame(bitmap) }
                    bitmap.recycle()
                }
            }
            delay(66)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            programRecorder?.stop()
            programRecorder = null
        }
    }

    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Text("Master Control", style = MaterialTheme.typography.headlineMedium)
        Text(status, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = ipInput,
            onValueChange = { ipInput = it },
            label = { Text("Camera IP (যেমন 192.168.1.12)") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true
        )
        Button(
            onClick = {
                val ip = ipInput.trim()
                if (ip.isNotEmpty() && ip !in cameras && cameras.size < 3) {
                    cameras.add(ip)
                    ipInput = ""
                    status = "Camera address যোগ হয়েছে: $ip"
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Add Camera") }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                scope.launch(Dispatchers.IO) {
                    val results = cameras.map { ip -> requestCamera(ip, "start") }
                    withContext(Dispatchers.Main) { status = if (results.all { it }) "সব Camera-তে রেকর্ডিং শুরু করার কমান্ড পাঠানো হয়েছে" else "কিছু Camera-তে সংযোগ হয়নি" }
                }
            }, modifier = Modifier.weight(1f)) { Text("সব REC") }
            Button(onClick = {
                scope.launch(Dispatchers.IO) {
                    val results = cameras.map { ip -> requestCamera(ip, "stop") }
                    withContext(Dispatchers.Main) { status = if (results.all { it }) "সব Camera-তে Stop কমান্ড পাঠানো হয়েছে" else "কিছু Camera-তে সংযোগ হয়নি" }
                }
            }, modifier = Modifier.weight(1f)) { Text("সব STOP") }
        }
        if (cameras.isNotEmpty()) {
            Text("Live camera previews")
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                itemsIndexed(cameras) { index, ip ->
                    Card(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Camera ${index + 1} • $ip", modifier = Modifier.weight(1f))
                                Button(onClick = { selected = index }) { Text(if (selected == index) "LIVE" else "Select") }
                            }
                            AndroidView(
                                factory = { ctx ->
                                    WebView(ctx).apply {
                                        settings.javaScriptEnabled = true
                                        loadDataWithBaseURL(
                                            "http://$ip:8765/",
                                            "<html><body style='margin:0;background:#111'><img id='f' style='width:100%;height:auto' src='http://$ip:8765/frame'><script>setInterval(()=>{document.getElementById('f').src='http://$ip:8765/frame?t='+Date.now()},500)</script></body></html>",
                                            "text/html", "UTF-8", null
                                        )
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(180.dp)
                            )
                        }
                    }
                }
            }
            Text("PROGRAM OUTPUT • Camera ${selected + 1}", style = MaterialTheme.typography.titleMedium)
            cameras.getOrNull(selected)?.let { activeIp ->
                key(activeIp) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                loadDataWithBaseURL(
                                    "http://$activeIp:8765/",
                                    "<html><body style='margin:0;background:#111'><img id='f' style='width:100%;height:auto' src='http://$activeIp:8765/frame'><script>setInterval(()=>{document.getElementById('f').src='http://$activeIp:8765/frame?t='+Date.now()},250)</script></body></html>",
                                    "text/html", "UTF-8", null
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(230.dp)
                    )
                }
            }
            Text("Selected program camera: Camera ${selected + 1}")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !programRecording,
                    onClick = {
                        scope.launch(Dispatchers.IO) {
                            try {
                                val recorder = ProgramRecorder(
                                    context.contentResolver,
                                    context.getExternalFilesDir(Environment.DIRECTORY_MOVIES) ?: context.filesDir
                                )
                                recorder.start()
                                withContext(Dispatchers.Main) {
                                    programRecorder = recorder
                                    programRecording = true
                                    status = "PROGRAM REC চলছে • ক্যামেরা বদলালে ভিডিওতেও বদলাবে"
                                }
                            } catch (e: Exception) {
                                withContext(Dispatchers.Main) { status = "Program recording শুরু হয়নি: ${e.message}" }
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("PROGRAM REC") }
                Button(
                    enabled = programRecording,
                    onClick = {
                        programRecording = false
                        scope.launch(Dispatchers.IO) {
                            programRecorder?.stop()
                            withContext(Dispatchers.Main) {
                                programRecorder = null
                                status = "Program video Movies / MultiCam Studio-তে সংরক্ষিত"
                            }
                        }
                    },
                    modifier = Modifier.weight(1f)
                ) { Text("STOP PROGRAM") }
            }
        } else {
            Spacer(Modifier.height(24.dp))
            Text("এখনো Camera যুক্ত হয়নি। Camera ফোনে MultiCam Studio খুলে Camera Phone নির্বাচন করুন।")
            Spacer(Modifier.weight(1f))
        }
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) { Text("Back") }
    }
}


private fun fetchFrameBitmap(ip: String): android.graphics.Bitmap? {
    return try {
        val connection = (URL("http://$ip:8765/frame").openConnection() as HttpURLConnection).apply {
            connectTimeout = 1800
            readTimeout = 1800
            requestMethod = "GET"
        }
        val bitmap = if (connection.responseCode == 200) {
            connection.inputStream.use { BitmapFactory.decodeStream(it) }
        } else null
        connection.disconnect()
        bitmap
    } catch (_: Exception) {
        null
    }
}

private fun requestCamera(ip: String, action: String): Boolean {
    return try {
        val connection = (URL("http://$ip:8765/$action").openConnection() as HttpURLConnection).apply {
            connectTimeout = 2500
            readTimeout = 2500
            requestMethod = "GET"
        }
        val ok = connection.responseCode == 200
        connection.disconnect()
        ok
    } catch (_: Exception) {
        false
    }
}

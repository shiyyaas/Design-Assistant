package com.fashyy.m0

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.concurrent.atomic.AtomicReference

@Composable
fun M0Screen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val device = remember { DeviceInfo.capture(context) }
    val garments = remember { GarmentRepository(context) }

    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var overlayView by remember { mutableStateOf<OverlayView?>(null) }
    val overlayRef = remember { AtomicReference<OverlayView?>(null) }
    val analyzer = remember { MirrorAnalyzer(context) { frame -> overlayRef.get()?.submit(frame) } }
    val camera = remember { CameraController(context, lifecycleOwner, analyzer) }

    var frontCamera by remember { mutableStateOf(true) }
    var garmentsReady by remember { mutableStateOf(false) }
    var garmentIndex by remember { mutableStateOf(0) }
    var garmentName by remember { mutableStateOf("loading") }
    var stats by remember { mutableStateOf(StatsSnapshot()) }
    var analyzerError by remember { mutableStateOf<String?>(null) }
    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var permissionRequested by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted -> hasPermission = granted }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { garments.load() }
        garmentsReady = garments.count > 0
        if (!garmentsReady) garmentName = "no garment"
    }

    LaunchedEffect(Unit) {
        if (!hasPermission && !permissionRequested) {
            permissionRequested = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    LaunchedEffect(hasPermission, previewView) {
        if (!hasPermission) return@LaunchedEffect
        val preview = previewView ?: return@LaunchedEffect
        withContext(Dispatchers.IO) { analyzer.start() }
        camera.start(preview)
    }

    LaunchedEffect(Unit) {
        while (true) {
            stats = analyzer.stats()
            analyzerError = analyzer.error
            delay(200)
        }
    }

    LaunchedEffect(camera) {
        camera.onLensChanged = { front ->
            frontCamera = front
            analyzer.setMirrorX(front)
        }
    }

    LaunchedEffect(overlayView, garmentsReady, garmentIndex) {
        val view = overlayView ?: return@LaunchedEffect
        if (!garmentsReady || garments.count == 0) return@LaunchedEffect
        val index = garmentIndex.mod(garments.count)
        val bitmap = garments.bitmap(index)
        garmentName = garments.name(index)
        analyzer.setGarment(bitmap, garmentName)
        view.setGarment(bitmap)
    }

    DisposableEffect(lifecycleOwner, overlayView) {
        val view = overlayView
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    view?.onResume()
                    hasPermission =
                        ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                            PackageManager.PERMISSION_GRANTED
                }
                Lifecycle.Event.ON_PAUSE -> view?.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
            view?.onResume()
        } else {
            view?.onPause()
        }
        onDispose {
            view?.onPause()
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            overlayRef.set(null)
            camera.close()
            analyzer.stop()
            garments.close()
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (hasPermission) {
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                    }
                },
                update = { previewView = it },
                modifier = Modifier.fillMaxSize(),
            )
            AndroidView(
                factory = { ctx ->
                    OverlayView(ctx).also { view ->
                        overlayRef.set(view)
                        overlayView = view
                        view.onFramePresented = { frame -> analyzer.onPresented(frame) }
                    }
                },
                update = { overlayView = it },
                modifier = Modifier.fillMaxSize(),
            )
            Column(
                modifier = Modifier.fillMaxSize().padding(12.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Hud(device, stats, garmentName, analyzerError, frontCamera)
                Controls(
                    onSwitch = {
                        if (garments.count > 0) {
                            garmentIndex = (garmentIndex + 1).mod(garments.count)
                        }
                    },
                    onCamera = { camera.switchLens() },
                    onExport = {
                        val file = analyzer.traceFile()
                        if (file != null && file.exists()) {
                            shareTrace(context, file)
                        } else {
                            Toast.makeText(context, "No trace yet", Toast.LENGTH_SHORT).show()
                        }
                    },
                )
            }
        } else {
            PermissionPanel(
                onRequest = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onSettings = {
                    val intent = Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.parse("package:${context.packageName}"),
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(intent)
                },
            )
        }
    }
}

@Composable
private fun Hud(
    device: DeviceInfo,
    stats: StatsSnapshot,
    garment: String,
    error: String?,
    frontCamera: Boolean,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color.Black.copy(alpha = 0.62f), RoundedCornerShape(12.dp))
            .padding(12.dp),
    ) {
        Text(device.banner, color = Color.White, style = MaterialTheme.typography.labelLarge)
        Text(
            "${device.abis} · heap ${device.memoryClassMb} MB",
            color = Color(0xFFB5BEB9),
            style = MaterialTheme.typography.labelSmall,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "delegate ${stats.delegate} · ${stats.analysisW}×${stats.analysisH} · " +
                "$garment · ${if (frontCamera) "front" else "back"} camera",
            color = Color.White,
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            "FPS ${"%.1f".format(Locale.US, stats.fps)} · p95 age ${stats.p95AgeMs} ms · " +
                "hold ${stats.maxHoldMs} ms",
            color = Color.White,
            style = MaterialTheme.typography.bodySmall,
        )
        Text(
            "pose ${if (stats.poseOk) "ok" else "lost"} · " +
                "mask ${if (stats.maskOk) "ok" else "lost"} · frames ${stats.frames}",
            color = Color(0xFF91E4C0),
            style = MaterialTheme.typography.bodySmall,
        )
        if (error != null) {
            Text(
                "error: $error",
                color = Color(0xFFFFAAA9),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
private fun Controls(
    onSwitch: () -> Unit,
    onCamera: () -> Unit,
    onExport: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Button(onClick = onSwitch, modifier = Modifier.weight(1f)) {
            Text("Garment")
        }
        Button(onClick = onCamera, modifier = Modifier.weight(1f)) {
            Text("Camera")
        }
        Button(onClick = onExport, modifier = Modifier.weight(1f)) {
            Text("Share")
        }
    }
}

@Composable
private fun PermissionPanel(onRequest: () -> Unit, onSettings: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            "Camera permission",
            color = Color.White,
            style = MaterialTheme.typography.headlineSmall,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            "M0 needs the front camera to measure pose, segmentation, warp and overlay latency.",
            color = Color(0xFFB5BEB9),
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = onRequest) { Text("Grant camera") }
        TextButton(onClick = onSettings) { Text("Open settings") }
    }
}

private fun shareTrace(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(
        context,
        "${context.packageName}.fileprovider",
        file,
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/csv"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, "Share M0 trace"))
}

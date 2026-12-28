package com.fashyy.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.*

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.hardware.Camera
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner

@Composable
fun Mirror(app: AppState) {
    val context = LocalContext.current
    val item = app.mirrorSelection
    when (app.page) {
        PageId.Mirror -> Column(Modifier.padding(horizontal = 16.dp),verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Header(app,"Mirror","Open mirror", refresh = true) {
                if (item?.eligible == true) app.open(PageId.Permission)
                else app.message = "Choose a verified top or outerwear piece."
            }
            if (item != null) Hint(app.data!!.name(item))
            Catalogue(app,true)
        }
        PageId.Permission -> Page("Mirror",app::back) {
            var denied by remember { mutableStateOf(false) }
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
                denied = !it
                if (it) app.replace(PageId.Live)
            }
            if (item != null) Photo(app,item,Modifier.fillMaxWidth().height(200.dp))
            Section("Allow camera for live Mirror") {
                Text("Use the front camera for a placement preview. Camera frames stay on this device and are never saved.")
                Text("Tracking is unavailable. The preview uses a fixed garment overlay.")
                val supported = context.packageManager.hasSystemFeature("android.hardware.camera.front")
                if (!supported) {
                    Text("Unsupported device · a front camera is required.")
                }
                ActionRow {
                    Action("Not now", Modifier.weight(1f)) { app.back() }
                    if (supported) Action("Continue",Modifier.weight(1f),true) { permission.launch(Manifest.permission.CAMERA) }
                }
                if (denied) {
                    Text("Camera permission denied.")
                    Action("Open settings") {
                        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,Uri.parse("package:"+context.packageName)))
                    }
                }
            }
        }
        else -> LiveMirror(app)
    }
}

@Suppress("DEPRECATION")
private class PreviewCamera(private val fail: () -> Unit) : SurfaceHolder.Callback {
    private var camera: Camera? = null
    override fun surfaceCreated(holder: SurfaceHolder) {
        try {
            val info = Camera.CameraInfo()
            val id = (0 until Camera.getNumberOfCameras()).first {
                Camera.getCameraInfo(it,info)
                info.facing == Camera.CameraInfo.CAMERA_FACING_FRONT
            }
            camera = Camera.open(id)
            camera?.setDisplayOrientation((360 - info.orientation) % 360)
            camera?.setPreviewDisplay(holder)
            camera?.setErrorCallback { _,_ -> close(); fail() }
            camera?.startPreview()
        } catch (e: Exception) { close(); fail() }
    }
    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit
    override fun surfaceDestroyed(holder: SurfaceHolder) = close()
    fun close() {
        camera?.release()
        camera = null
    }
}

@Composable
private fun LiveMirror(app: AppState) {
    var failed by remember { mutableStateOf(false) }
    val camera = remember { PreviewCamera { failed = true } }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _,event ->
            if (event == Lifecycle.Event.ON_PAUSE) {
                camera.close()
                if (app.page == PageId.Live) app.replace(PageId.Permission)
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            camera.close()
        }
    }
    if (failed) {
        Page("Camera unavailable",app::back) {
            Text("Close other camera apps and try again.")
            Action("Retry") { app.replace(PageId.Permission) }
        }
        return
    }
    Column(Modifier.fillMaxSize().background(Color.Black).padding(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Placement preview",Modifier.weight(1f),color = Color.White)
            Action("Stop") { app.back() }
        }
        Box(Modifier.weight(1f).fillMaxWidth(),contentAlignment = Alignment.Center) {
            AndroidView(factory = { SurfaceView(it).apply { holder.addCallback(camera) } },modifier = Modifier.fillMaxSize())
            app.mirrorSelection?.let { Photo(app,it,Modifier.fillMaxWidth(.66f).fillMaxHeight(.55f), background = Color.Transparent) }
        }
        Text("Keep shoulders and waist in frame. Fixed overlay · no tracking or fit estimate.",color = Color.White)
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            app.garments.filter { it.eligible }.forEach { item ->
                Action(app.data!!.name(item),filled = app.mirrorSelection?.id == item.id) { app.mirrorSelection = item }
            }
        }
    }
}

package com.fashyy.app

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.unit.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.*
import androidx.compose.ui.draw.clip
import kotlinx.coroutines.*

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
import java.io.File

val categories = listOf("Tops", "Bottoms", "Outerwear", "Dresses", "Shoes", "Other", "Uncategorized")
val captureModes = listOf("Flat-lay", "Worn upper body", "Worn lower body", "Dress")
val Garment.eligible get() = category in listOf("tops", "outerwear") && anchorsVerified

@Composable
fun Wardrobe(app: AppState) {
    when (app.page) {
        PageId.Clothes -> Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Header(app,"Wardrobe","Add garment", refresh = true) {
                app.input = null
                app.open(PageId.Import)
            }
            Tabs(app)
            Catalogue(app, false)
        }
        PageId.Detail -> Detail(app)
        PageId.Import -> Import(app)
        PageId.Processing -> Page("Preparing garment", app::back) {
            app.input?.let { Preview(it) }
            Hint(when {
                app.data!!.demo -> "Preparing sample garment"
                app.data!!.local -> "Saving original photo"
                else -> "Uploading · preparing cutout and anchors"
            })
            if (app.busy) Action("Cancel") { app.back() }
            else {
                ActionRow {
                    Action("Retry", Modifier.weight(1f), filled = true) { app.retry?.invoke() }
                    Action("Retake photo", Modifier.weight(1f)) { app.back() }
                }
            }
        }
        PageId.Edit, PageId.Confirm -> Edit(app)
        PageId.Anchors -> Anchors(app)
        else -> Unit
    }
}

@Composable
fun ColumnScope.Catalogue(app: AppState, mirror: Boolean) {
    Field(app.query,"Search wardrobe") { app.query = it }
    Choices(listOf("All") + categories + "Needs anchors", app.category) { app.category = it }
    val items = app.garments.filter {
        (app.category == "All" || it.category.equals(app.category, true) ||
            app.category == "Needs anchors" && !it.anchorsVerified) &&
            (app.data!!.name(it).contains(app.query,true) || it.category.contains(app.query,true))
    }
    if (items.isEmpty() && !app.busy) {
        Section(if (app.garments.isEmpty()) "Your wardrobe is empty" else "No matching pieces") {
            if (app.garments.isEmpty()) {
                Text("Photograph a garment on a plain background.")
            } else Action("Clear filters") { app.category = "All"; app.query = "" }
        }
        return
    }
    val compact = app.data!!.prefs.getBoolean("compact", false)
    val tile = if (compact) 94.dp else 106.dp
    val scale = androidx.compose.ui.platform.LocalDensity.current.fontScale
    LazyVerticalGrid(GridCells.Adaptive(tile * scale.coerceAtLeast(1f)), Modifier.weight(1f),
        state = if (mirror) app.mirrorGrid else app.grid,
        verticalArrangement = Arrangement.spacedBy(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (app.busy && items.isEmpty()) {
            items(9) { Box(Modifier.aspectRatio(.8f).background(Panel, Corner)) }
        }
        val groups = if (mirror) items.groupBy {
            when {
                it.eligible -> "Ready to preview"
                it.category in listOf("tops","outerwear") -> "Needs anchors"
                else -> "Not supported yet"
            }
        }.toSortedMap(compareBy { listOf("Ready to preview","Needs anchors","Not supported yet").indexOf(it) })
        else mapOf("" to items)
        groups.forEach { (group, pieces) ->
            if (mirror) item(span = { GridItemSpan(maxLineSpan) }) { Label("$group · ${pieces.size} pcs") }
            items(pieces,key = { it.id }) { garment ->
                val active = mirror && app.mirrorSelection?.id == garment.id
                Column(Modifier.clip(Corner).border(if (active) 2.dp else 1.dp, if (active) Ink else Line, Corner)
                    .clickable(enabled = !app.busy) {
                        if (mirror && garment.eligible) app.mirrorSelection = garment
                        else {
                            app.selected = garment
                            app.open(PageId.Detail)
                        }
                    }) {
                    Photo(app, garment, Modifier.fillMaxWidth().aspectRatio(.85f))
                    Text(app.data!!.name(garment), Modifier.padding(8.dp), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    if (!garment.anchorsVerified) Hint("Needs anchors",Modifier.padding(horizontal = 8.dp))
                }
            }
        }
    }
}

@Composable
fun Photo(app: AppState, item: Garment, modifier: Modifier, original: Boolean = false,
          background: Color = Panel, overlay: @Composable BoxScope.(android.graphics.Bitmap) -> Unit = {}) {
    var retry by remember { mutableIntStateOf(0) }
    var loading by remember(item.id, original, app.revision, retry) { mutableStateOf(true) }
    val bitmap by produceState<android.graphics.Bitmap?>(null, item.id, original, app.revision, retry) {
        value = null
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bytes = app.studio.photo(item.id, original)
                decodePhoto(bytes)
            }.getOrNull()
        }
        loading = false
    }
    Box(modifier.background(background, Corner).clip(Corner), contentAlignment = Alignment.Center) {
        val picture = bitmap
        if (picture != null) {
            Image(picture.asImageBitmap(), app.data!!.name(item), Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
            overlay(picture)
        } else if (loading) CircularProgressIndicator(Modifier.size(24.dp))
        else Action("Retry photo") { retry++ }
    }
}

fun decodePhoto(bytes: ByteArray): android.graphics.Bitmap {
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)
    require(options.outWidth >= 64 && options.outHeight >= 64 &&
        options.outWidth.toLong() * options.outHeight <= 40000000) { "Use a photo between 64 px and 40 megapixels." }
    require(options.outMimeType in listOf("image/jpeg","image/png","image/webp")) { "Choose JPEG, PNG or WebP." }
    options.inJustDecodeBounds = false
    while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize.coerceAtLeast(1) > 1400)
        options.inSampleSize = options.inSampleSize.coerceAtLeast(1) * 2
    return requireNotNull(BitmapFactory.decodeByteArray(bytes,0,bytes.size,options)) { "Photo could not be read." }
}

@Composable
fun Preview(file: File) {
    val bitmap = remember(file) { runCatching { decodePhoto(file.readBytes()) }.getOrNull() }
    if (bitmap != null) Image(bitmap.asImageBitmap(),"Selected photo",Modifier.fillMaxWidth().height(240.dp))
}

@Composable
fun PickMedia(app: AppState, video: Boolean = false) {
    val context = LocalContext.current
    val uri = remember { mutableStateOf<Uri?>(null) }
    fun select(source: Uri) {
        app.task({
            val target = File.createTempFile("draft-", if (video) ".mp4" else ".jpg", context.cacheDir)
            try {
                val limit = if (video) 200L * 1048576 else 20L * 1048576
                context.contentResolver.openInputStream(source)!!.use { input ->
                    target.outputStream().use { output ->
                        val bytes = ByteArray(65536)
                        var total = 0L
                        while (true) {
                            val size = input.read(bytes)
                            if (size < 0) break
                            total += size
                            require(total <= limit) { "File too large. Choose a smaller file." }
                            output.write(bytes, 0, size)
                        }
                    }
                }
                if (video) validateClip(target) else decodePhoto(target.readBytes())
                target
            } catch (e: Exception) {
                target.delete()
                throw e
            }
        }) { file -> app.input?.delete(); app.input = file }
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { it?.let(::select) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) {
        if (it) uri.value?.let(::select)
    }
    val record = rememberLauncherForActivityResult(ActivityResultContracts.CaptureVideo()) {
        if (it) uri.value?.let(::select)
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) {
            if (video) record.launch(uri.value!!) else camera.launch(uri.value!!)
        } else app.error = "Camera access denied. Enable it in Settings or choose a file."
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Action("Camera", Modifier.weight(1f), enabled = !app.busy) {
            val file = File.createTempFile("camera-", if (video) ".mp4" else ".jpg",File(context.cacheDir,"capture").apply { mkdirs() })
            uri.value = androidx.core.content.FileProvider.getUriForFile(context, context.packageName+".files", file)
            runCatching { permission.launch(android.Manifest.permission.CAMERA) }
                .onFailure { app.error = "Camera unavailable. Choose from the gallery." }
        }
        Action("Gallery", Modifier.weight(1f), enabled = !app.busy) { gallery.launch(if (video) "video/*" else "image/*") }
    }
}

@Composable
private fun Import(app: AppState) {
    Page("Add garment", app::back) {
        PickMedia(app)
        Label("Capture mode")
        Choices(captureModes,app.capture) { app.capture = it }
        app.input?.let { Preview(it) }
        Section("Photography guidance") {
            Text("Use even natural daylight. Keep all sleeves, hem and collar inside the frame.")
            Text("Use a plain surface that contrasts with the fabric.")
        }
        if (app.data!!.local) Text("Manual import · original photo only.")
        Action("Continue",Modifier.fillMaxWidth(),true,app.input != null && !app.busy) {
            val file = app.input!!
            val mode = listOf("flat","worn_upper","worn_lower","worn_full")[captureModes.indexOf(app.capture)]
            app.open(PageId.Processing)
            app.task({ app.studio.upload(file.readBytes(),mode) }) {
                app.upload = it
                app.item = it.garment.copy(category = it.suggestedCategory ?: it.garment.category)
                app.replace(PageId.Confirm)
            }
        }
    }
}

@Composable
private fun Detail(app: AppState) {
    val garment = app.selected ?: return
    var original by remember { mutableStateOf(false) }
    Page("Garment detail",app::back) {
        Photo(app,garment,Modifier.fillMaxWidth().height(320.dp),original)
        Action(if (original) "Cutout" else "Original") { original = !original }
        Heading(app.data!!.name(garment))
        Hint(garment.category + " · " + if (garment.anchorsVerified) "Verified anchors" else "Unverified anchors")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Action("Style this", Modifier.weight(1f),true) {
                app.draft = Look("", "", listOf(Piece(garment.id,slot(garment.category))))
                app.open(PageId.Builder)
            }
            Action("Preview", Modifier.weight(1f),enabled = garment.eligible) {
                app.mirrorSelection = garment
                app.open(PageId.Permission)
            }
        }
        if (!garment.eligible) Text(if (garment.category in listOf("tops","outerwear"))
            "Verify six anchors to preview this garment." else "Only tops and outerwear support Mirror.")
        ActionRow {
            Action("Edit garment",Modifier.weight(1f)) { app.item = garment; app.open(PageId.Edit) }
            Action("Edit anchors",Modifier.weight(1f)) { app.item = garment; app.open(PageId.Anchors) }
        }
        ActionRow {
            Action("Create 3D model",Modifier.weight(1f)) { app.model = DemoConfig(); app.open(PageId.Setup) }
            DeleteButton(app,garment,Modifier.weight(1f))
        }
    }
}

@Composable
fun DeleteButton(app: AppState, garment: Garment, modifier: Modifier = Modifier) {
    Action("Delete garment", modifier, enabled = !app.busy) {
        app.ask("Delete this garment?", "The original and cutout will be removed. Saved looks will show a missing piece.", "Delete") {
            app.task({ app.data!!.remove(garment) }) {
                app.root(PageId.Clothes)
                app.refresh()
            }
        }
    }
}

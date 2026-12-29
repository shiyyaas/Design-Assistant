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

import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectDragGestures
import org.json.JSONObject

@Composable
fun Edit(app: AppState) {
    val original = app.item ?: return
    val review = app.page == PageId.Confirm
    val name = app.editName ?: app.data!!.name(original)
    var dark by remember { mutableStateOf(false) }
    var photo by remember { mutableStateOf(false) }
    var erase by remember { mutableStateOf(false) }
    var replace by remember { mutableStateOf(false) }
    var eraseBounds by remember { mutableStateOf<Rect?>(null) }
    var rect by remember { mutableStateOf<Rect?>(null) }
    Page(if (review) "Import review" else "Edit garment", app::back) {
        Photo(app, original, Modifier.fillMaxWidth().height(270.dp), photo, if (dark) Color.Black else Color(0xfff5f5f5)) { bitmap ->
            if (erase) Canvas(Modifier.fillMaxSize().pointerInput(bitmap) {
                var start = Offset.Zero
                detectDragGestures(onDragStart = { start = it; rect = null }) { change, _ ->
                    val bounds = bounds(size.width.toFloat(), size.height.toFloat(),bitmap)
                    eraseBounds = bounds
                    rect = Rect(minOf(start.x, change.position.x), minOf(start.y, change.position.y), maxOf(start.x, change.position.x), maxOf(start.y, change.position.y)).intersect(bounds).takeUnless { it.isEmpty }
                    change.consume()
                }
            }) {
                rect?.let { drawRect(Color.Red, it.topLeft,it.size, style = Stroke(3f)) }
            }
        }
        if (review) {
            Action("Retake photo") { app.back() }
            Choices(listOf("Original","Light","Dark"), if (photo) "Original" else if (dark) "Dark" else "Light") {
                photo = it == "Original"; dark = it == "Dark"; erase = false
            }
            app.upload?.flags?.forEach {
                Text(when (it) {
                    "touches_edge", "mask_covers_frame" -> "Leave space around the garment on a plain background."
                    "subject_too_small" -> "Try a closer photo."
                    "skin_removed" -> "Check the removed areas against the original."
                    else -> it.replace('_',' ')
                })
            }
        } else {
            Action("Replace photo") { replace = !replace; app.input?.delete(); app.input = null }
            if (replace) {
                PickMedia(app)
                app.input?.let { Preview(it) }
                if (app.data!!.demo) Text("Replacing a demo photo affects the sample collection only.")
                else if (!app.data!!.local) Text("Hosted photo replacement requires server support. Import a new piece to retain the original.")
                else Action("Use replacement",enabled = app.input != null && !app.busy) {
                    app.ask("Replace original photo?", "This resets the six anchors and invalidates the previous 3D preview.", "Replace") {
                        app.task({
                            val target = java.io.File(app.data!!.files,original.id)
                            val file = java.io.File.createTempFile("replacement", ".tmp", target.parentFile)
                            app.input!!.copyTo(file,overwrite = true)
                            val reset = app.studio.update(original.copy(anchors = initialAnchors,anchorsVerified = false))
                            check(file.renameTo(target))
                            reset
                        }) {
                            app.item = it
                            app.selected = it
                            app.revision++
                            replace = false
                        }
                    }
                }
            }
        }
        Field(name,"Garment name") { app.editName = it; app.dirty = true }
        Label(if (review) "Suggested category" else "Category")
        Choices(categories,original.category.replaceFirstChar { it.uppercase() }) {
            app.item = original.copy(category = it.lowercase())
            app.dirty = true
        }
        if (!app.data!!.local && !app.data!!.demo && original.category == "shoes") Text("This server stores shoes under Other.")
        if (!app.data!!.local && !app.data!!.demo && !photo) {
            Action(if (erase) "Cancel erase" else "Erase unwanted background") { erase = !erase; rect = null }
            if (erase) {
                Text("Drag a rectangle over the area to remove. This resets anchor verification.")
                Action("Erase", enabled = rect != null && !app.busy) {
                    val area = rect ?: return@Action
                    val shape = eraseBounds ?: return@Action
                    val normalized = JSONObject().put("x", (area.left-shape.left)/shape.width)
                        .put("y",(area.top-shape.top)/shape.height)
                        .put("width",area.width/shape.width).put("height",area.height/shape.height)
                    app.ask("Erase selection?", "The texture will be recropped and anchors reset.", "Erase") {
                        app.task({ app.studio.erase(original.id, normalized) }) {
                            app.item = it
                            app.revision++
                            erase = false
                        }
                    }
                }
            }
        }
        ActionRow {
        Action("Edit anchors · " + if (original.anchorsVerified) "Verified" else "Review", Modifier.weight(1f)) {
            app.open(PageId.Anchors)
        }
        Action(if (review) "Save" else "Save changes",Modifier.weight(1f),true,name.isNotBlank() && !app.busy) {
            val saved = if (original.category == "shoes" && !app.data!!.local && !app.data!!.demo)
                original.copy(category = "other") else original
            app.task({ app.studio.update(saved) }) {
                app.data!!.prefs.edit().putString("name/"+it.id,name.trim()).apply()
                app.dirty = false
                app.selected = it
                app.input?.delete()
                app.input = null
                app.upload = null
                app.root(PageId.Clothes)
                app.open(PageId.Detail)
                app.refresh()
            }
        }
        }
        if (!review) DeleteButton(app, original)
    }
}

private fun bounds(width: Float, height: Float, bitmap: android.graphics.Bitmap): Rect {
    val scale = minOf(width/bitmap.width,height/bitmap.height)
    val w = bitmap.width*scale
    val h = bitmap.height*scale
    return Rect(Offset((width-w)/2,(height-h)/2),Size(w,h))
}

@Composable
fun Anchors(app: AppState) {
    val item = app.item ?: return
    val a = item.anchors ?: initialAnchors
    val initial = listOf(a.shoulderLeft,a.shoulderRight,a.waistLeft,a.waistRight,a.hemLeft,a.hemRight)
    val defaults = listOf(initialAnchors.shoulderLeft,initialAnchors.shoulderRight,initialAnchors.waistLeft,
        initialAnchors.waistRight,initialAnchors.hemLeft,initialAnchors.hemRight)
    var points by remember { mutableStateOf(initial.mapIndexed { i, p -> p ?: defaults[i]!! }) }
    var selected by remember { mutableIntStateOf(0) }
    val labels = listOf("Left shoulder","Right shoulder","Left waist","Right waist","Left hem","Right hem")
    fun move(x: Double, y: Double) {
        points = points.toMutableList().apply { set(selected,AnchorPoint(x.coerceIn(0.0,1.0),y.coerceIn(0.0,1.0))) }
    }
    Page("Anchor editor",app::back) {
        Text("Drag six points to match shoulders, waist and hem.")
        Photo(app,item,Modifier.fillMaxWidth().height(340.dp)) { bitmap ->
            Canvas(Modifier.fillMaxSize().pointerInput(bitmap) {
                val b = bounds(size.width.toFloat(), size.height.toFloat(),bitmap)
                detectDragGestures(onDragStart = { p ->
                    selected = points.indices.minBy { i ->
                        (p - Offset(b.left + points[i].x.toFloat()*b.width, b.top + points[i].y.toFloat()*b.height)).getDistance()
                    }
                }) { event, _ ->
                    move(((event.position.x-b.left)/b.width).toDouble(),((event.position.y-b.top)/b.height).toDouble())
                    event.consume()
                }
            }) {
                val b = bounds(size.width,size.height,bitmap)
                points.forEachIndexed { i, p ->
                    val center = Offset(b.left+p.x.toFloat()*b.width,b.top+p.y.toFloat()*b.height)
                    drawCircle(Color.White,14.dp.toPx(),center)
                    drawCircle(Color.Black,if (selected == i) 11.dp.toPx() else 7.dp.toPx(),center)
                }
            }
        }
        Choices(labels,labels[selected]) { selected = labels.indexOf(it) }
        val point = points[selected]
        Hint("${labels[selected]} · ${(point.x*100).toInt()}% from left · ${(point.y*100).toInt()}% from top")
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Action("Left") { move(point.x-.01,point.y) }
            Action("Right") { move(point.x+.01,point.y) }
            Action("Up") { move(point.x,point.y-.01) }
            Action("Down") { move(point.x,point.y+.01) }
        }
        ActionRow {
        Action("Reset",Modifier.weight(1f)) { points = defaults.filterNotNull() }
        Action("Save",Modifier.weight(1f),true,!app.busy) {
            val updated = item.copy(anchors = GarmentAnchors(points[0],points[1],points[2],points[3],points[4],points[5]),anchorsVerified = true)
            if (app.stack.getOrNull(app.stack.lastIndex-1) == PageId.Detail) {
                app.task({ app.studio.update(updated) }) { app.selected = it; app.back(); app.refresh() }
            } else {
                app.item = updated
                app.stack.removeAt(app.stack.lastIndex)
                app.dirty = true
            }
        }
        }
    }
}

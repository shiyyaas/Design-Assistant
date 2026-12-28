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

import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.*

data class DemoConfig(val template: String = "Jacket", val x: Float = 0f, val y: Float = 0f, val scale: Float = 1f)

@Composable
fun ModelScreen(app: AppState) {
    val item = app.selected ?: return
    val config = app.model
    val template = config.template
    val offsetX = config.x
    val offsetY = config.y
    val scale = config.scale
    var original by remember { mutableStateOf(false) }
    var angle by remember { mutableFloatStateOf(0f) }
    var zoom by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var progress by remember { mutableIntStateOf(0) }
    when(app.page) {
        PageId.Setup -> Page("3D garment setup",app::back) {
            Photo(app,item,Modifier.fillMaxWidth().height(240.dp),true)
            Text(app.data!!.name(item))
            if (item.category !in listOf("tops","outerwear","dresses")) {
                Text("Unsupported garment. Choose a top, outerwear or dress.")
            } else {
                Label("Compatible template")
                Choices(listOf("Blazer","Jacket","Coat"),template) { app.model = config.copy(template = it) }
                Label("Demo alignment")
                Hint("Horizontal offset · ${offsetX.toInt()} px")
                Slider(offsetX,{ app.model = config.copy(x = it) },valueRange = -50f..50f)
                Hint("Vertical offset · ${offsetY.toInt()} px")
                Slider(offsetY,{ app.model = config.copy(y = it) },valueRange = -50f..50f)
                Hint("Scale · ${(scale*100).toInt()}%")
                Slider(scale,{ app.model = config.copy(scale = it) },valueRange = .5f..1.5f)
                Text("Adjust the position and scale of the demo. Photo mapping and additional views require a preparation provider.")
                ActionRow {
                    Action("Reset",Modifier.weight(1f)) { app.model = DemoConfig(template) }
                    Action("Prepare demo",Modifier.weight(1f),true) { app.open(PageId.Preparing) }
                }
            }
        }
        PageId.Preparing -> Page("3D processing",app::back) {
            Hint("Preparing demonstration · $progress%")
            LinearProgressIndicator(progress = { progress / 100f },modifier = Modifier.fillMaxWidth())
            LaunchedEffect(Unit) {
                while (progress < 100) { delay(75); progress += 5 }
                app.replace(PageId.Viewer)
            }
            Action("Cancel generation") { app.ask("Cancel 3D generation?", "Discard the current preview?", "Cancel job") { app.back() } }
        }
        else -> Page("3D garment viewer",app::back) {
            Text(app.data!!.name(item) + " · $template demo")
            if (original) Photo(app,item,Modifier.fillMaxWidth().height(360.dp),true)
            else {
                Canvas(Modifier.fillMaxWidth().height(360.dp).background(Panel,Corner).pointerInput(Unit) {
                    detectTransformGestures { _, move, factor, rotation ->
                        zoom = (zoom*factor).coerceIn(.5f,3f)
                        angle += if (factor == 1f) move.x*.7f else rotation
                        pan += if (factor == 1f) Offset(0f,move.y) else move
                    }
                }) {
                    val radius = min(size.width,size.height)*.37f*zoom*scale
                    val radians = angle * PI.toFloat()/180
                    val center = this.center + pan + Offset(offsetX,offsetY)
                    val hem = when (template) { "Coat" -> 1.15f; "Blazer" -> .8f; else -> .62f }
                    val waist = if (template == "Blazer") .42f else .5f
                    val body = listOf(-.78f to .22f,-.64f to .65f,-.3f to .52f,.3f to waist,hem to .58f)
                    val sleeve = listOf(-.63f to .15f,-.43f to .19f,.12f to .16f,.58f to .13f)
                    val faces = mutableListOf<Pair<Float,Path>>()
                    for (part in -1..1) {
                        val ring = if (part == 0) body else sleeve
                        for (i in 0 until 32) {
                            val a = i*PI.toFloat()/16
                            val b = a+PI.toFloat()/16
                            for (row in 0 until ring.lastIndex) {
                                fun point(index: Int, theta: Float): Offset {
                                    val (y,w) = ring[index]
                                    val x = w*cos(theta) + part*(.61f + (y+.63f)*.16f)
                                    val z = (if (part == 0) .23f else w)*sin(theta)
                                    return center + Offset((x*cos(radians)+z*sin(radians))*radius,y*radius)
                                }
                                val path = Path()
                                val p = point(row,a)
                                path.moveTo(p.x,p.y)
                                listOf(point(row,b),point(row+1,b),point(row+1,a)).forEach { path.lineTo(it.x,it.y) }
                                path.close()
                                val depth = sin((a+b)/2-radians) - part*3f*sin(radians)
                                faces.add(depth to path)
                            }
                        }
                    }
                    faces.sortedBy { it.first }.forEach { (depth,path) ->
                        drawPath(path,Color(0xff818185).copy(alpha = .85f+depth.coerceIn(-1f,1f)*.12f))
                    }
                }
                Hint("Drag to rotate · pinch to zoom · ${angle.toInt()}° · ${"%.1f".format(zoom)}×")
                Choices(listOf("Front","Back","Side"),"") {
                    angle = when(it) { "Front" -> 0f; "Back" -> 180f; else -> 90f }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Action("−") { zoom = (zoom-.25f).coerceAtLeast(.5f) }
                    Action("+") { zoom = (zoom+.25f).coerceAtMost(3f) }
                    Action("Reset") { pan = Offset.Zero; zoom = 1f; angle = 0f }
                }
            }
            Action(if (original) "View demo" else "Original photo") { original = !original }
            Text("Approximate demo geometry. This model does not reproduce the garment, its fit or unseen surfaces.")
        }
    }
}

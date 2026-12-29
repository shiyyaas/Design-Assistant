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

import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.foundation.selection.selectable
import android.content.Context
import java.io.File

enum class PageId {
    Choose, Local, Download, Hosted, Mode, Settings, Clothes, Looks, Detail, Import, Processing,
    Confirm, Edit, Anchors, Builder, Repair, Mirror, Permission, Live, Runs, Upload, Analysis,
    Review, Setup, Preparing, Viewer
}

class AppState(val context: Context, val scope: CoroutineScope, val store: SettingsStore) {
    var theme by mutableStateOf(store.theme)
    var data by mutableStateOf(store.mode?.let { dataset(it) })
    val studio get() = data!!.studio
    val stack = mutableStateListOf(if (data == null) PageId.Choose else PageId.Clothes)
    val page get() = stack.last()
    var garments by mutableStateOf(emptyList<Garment>())
    var looks by mutableStateOf(emptyList<Look>())
    var selected by mutableStateOf<Garment?>(null)
    var query by mutableStateOf("")
    var category by mutableStateOf("All")
    var draft by mutableStateOf<Look?>(null)
    var item by mutableStateOf<Garment?>(null)
    var editName by mutableStateOf<String?>(null)
    var input by mutableStateOf<File?>(null)
    var capture by mutableStateOf("Flat-lay")
    var upload by mutableStateOf<UploadResult?>(null)
    var run by mutableStateOf<RunwayAnalysis?>(null)
    var busy by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var message by mutableStateOf<String?>(null)
    var dirty by mutableStateOf(false)
    var confirm by mutableStateOf<Confirmation?>(null)
    var job: Job? = null
    var revision by mutableIntStateOf(0)
    val grid = androidx.compose.foundation.lazy.grid.LazyGridState()
    val mirrorGrid = androidx.compose.foundation.lazy.grid.LazyGridState()
    var mirrorSelection by mutableStateOf<Garment?>(null)
    var packs by mutableIntStateOf(0)
    var model by mutableStateOf(DemoConfig())
    var retry: (() -> Unit)? = null

    fun dataset(mode: String) = Dataset(
        context,
        if (mode == "Local" || mode == DEMO_MODE) "" else store.apiUrl,
        store.token,
        mode == DEMO_MODE,
    )
    val demo get() = data?.demo == true
    fun enterDemo() {
        if (busy) return
        store.previousMode = demoPrevious(store.mode, store.previousMode)
        activate(DEMO_MODE)
    }
    fun exitDemo() {
        if (busy) return
        val previous = store.previousMode
        store.previousMode = null
        if (previous != null && previous != DEMO_MODE) activate(previous)
        else {
            data?.studio?.disconnect()
            store.mode = null
            data = null
            root(PageId.Choose)
        }
    }
    fun resetDemo() {
        if (busy) return
        data?.studio?.disconnect()
        task({ resetDemoData(context) }) {
            activate(DEMO_MODE)
            message = "Demo data reset"
        }
    }
    fun activate(mode: String) {
        if (busy) return
        store.mode = mode
        data = dataset(mode)
        garments = emptyList()
        looks = emptyList()
        selected = null
        mirrorSelection = null
        draft = null
        editName = null
        item = null
        upload = null
        run = null
        input?.delete()
        input = null
        model = DemoConfig()
        query = ""
        category = "All"
        error = null
        root(PageId.Clothes)
        refresh()
    }
    fun root(to: PageId) {
        stack.clear()
        stack.add(to)
        dirty = false
        error = null
    }
    fun open(to: PageId) {
        if (to == PageId.Edit || to == PageId.Confirm) editName = null
        if (page != to) stack.add(to)
        error = null
    }
    fun replace(to: PageId) {
        if (to == PageId.Confirm) editName = null
        stack[stack.lastIndex] = to
        error = null
    }
    fun back() {
        if (busy) {
            ask("Cancel job?", "The current operation will be interrupted.", "Cancel job") {
                job?.cancel()
                data?.studio?.disconnect()
                if (page == PageId.Processing || page == PageId.Analysis) stack.removeAt(stack.lastIndex)
            }
        } else if (dirty && page !in listOf(PageId.Anchors, PageId.Permission, PageId.Live)) {
            ask("Discard unsaved changes?", "Leaving now will discard your changes.", "Discard") {
                dirty = false
                back()
            }
        } else if (stack.size > 1) {
            if (page == PageId.Confirm) {
                ask("Discard import?", "The imported garment and photo will be removed.", "Discard") {
                    val imported = item ?: return@ask
                    task({ data!!.remove(imported) }) {
                        upload = null
                        item = null
                        stack.removeAt(stack.lastIndex)
                        refresh()
                    }
                }
            } else {
                stack.removeAt(stack.lastIndex)
                error = null
            }
        } else if (page != PageId.Clothes && data != null) root(PageId.Clothes)
    }
    fun ask(title: String, body: String, action: String, accept: () -> Unit) {
        confirm = Confirmation(title, body, action, accept)
    }
    fun <T> task(work: () -> T, done: (T) -> Unit) {
        if (busy) return
        busy = true
        error = null
        retry = { task(work, done) }
        job = scope.launch {
            try {
                val value = withContext(Dispatchers.IO) { work() }
                busy = false
                done(value)
            } catch (e: CancellationException) {
                busy = false
                throw e
            } catch (e: Exception) {
                busy = false
                error = e.message ?: "Operation failed."
            }
        }
    }
    fun refresh() {
        task({ studio.listGarments() to studio.looks() }) { (items, saved) ->
            garments = items
            looks = saved
            selected = items.find { it.id == selected?.id }
            mirrorSelection = items.find { it.id == mirrorSelection?.id && it.eligible }
            revision++
        }
    }
}
data class Confirmation(val title: String, val body: String, val action: String, val accept: () -> Unit)

@Composable
fun WardrobeApp() {
    val context = LocalContext.current.applicationContext
    val scope = rememberCoroutineScope()
    val app = remember { AppState(context, scope, SettingsStore(context)) }
    var starting by remember { mutableStateOf(true) }
    LaunchedEffect(app) { if (app.data != null) app.refresh() }
    BackHandler(app.stack.size > 1 || app.page !in listOf(PageId.Choose, PageId.Clothes)) { app.back() }
    FashyyTheme(app.theme) {
        val dark = Ink == Color.White
        val activity = LocalContext.current as android.app.Activity
        SideEffect {
            val bars = androidx.core.view.WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            bars.isAppearanceLightStatusBars = !dark
            bars.isAppearanceLightNavigationBars = !dark
        }
        if (starting) {
            StartupSplash { starting = false }
        } else Surface(Modifier.fillMaxSize()) {
            Column(Modifier.safeDrawingPadding().imePadding()) {
                if (app.demo && app.page != PageId.Live) {
                    Row(Modifier.fillMaxWidth().background(Panel).padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Demo Mode", fontWeight = FontWeight.SemiBold)
                        Text("Sample wardrobe, looks and clips · nothing is sent to a server", Modifier.weight(1f))
                    }
                }
                if (app.data?.studio?.simulated == true && app.page != PageId.Live) {
                    Hint("Development · local sample data and simulated setup", Modifier.padding(8.dp))
                }
                app.error?.let { error ->
                    Column(Modifier.fillMaxWidth().background(Panel).padding(12.dp)) {
                        Text(error)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            app.retry?.let { retry -> Action("Retry") { retry() } }
                            Action("Dismiss") { app.error = null }
                        }
                    }
                }
                if (app.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    key(app.page, app.data) {
                        when (app.page) {
                            PageId.Choose, PageId.Local, PageId.Download, PageId.Hosted, PageId.Mode, PageId.Settings -> Modes(app)
                            PageId.Mirror, PageId.Permission, PageId.Live -> Mirror(app)
                            PageId.Runs, PageId.Upload, PageId.Analysis, PageId.Review -> RunwayScreen(app)
                            PageId.Builder, PageId.Repair, PageId.Looks -> Looks(app)
                            PageId.Viewer, PageId.Setup, PageId.Preparing -> ModelScreen(app)
                            else -> Wardrobe(app)
                        }
                    }
                }
                if (app.page in listOf(PageId.Clothes, PageId.Looks, PageId.Mirror, PageId.Runs, PageId.Detail)) {
                    Navigation(app)
                }
            }
        }
        app.confirm?.let { dialog ->
            AlertDialog(onDismissRequest = { app.confirm = null }, title = { Text(dialog.title) },
                text = { Text(dialog.body) }, confirmButton = {
                    Action(dialog.action, filled = true) {
                        app.confirm = null
                        dialog.accept()
                    }
                }, dismissButton = { Action("Keep") { app.confirm = null } })
        }
        app.message?.let { message ->
            LaunchedEffect(message) {
                android.widget.Toast.makeText(context, message, android.widget.Toast.LENGTH_SHORT).show()
                app.message = null
            }
        }
    }
}

@Composable
private fun Navigation(app: AppState) {
    val active = when(app.page) {
        PageId.Mirror -> PageId.Mirror
        PageId.Runs -> PageId.Runs
        else -> PageId.Clothes
    }
    val buttons = listOf(
        Triple(PageId.Clothes, "Wardrobe", Icons.Outlined.Checkroom),
        Triple(PageId.Mirror, "Mirror", Icons.Outlined.PhotoCamera),
        Triple(PageId.Runs, "Runway", Icons.Outlined.DirectionsWalk)
    )
    Box(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 22.dp), contentAlignment = Alignment.Center) {
        Surface(Modifier.widthIn(max = 320.dp), shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh,
            border = BorderStroke(1.dp, Line), shadowElevation = 6.dp) {
            Row(Modifier.padding(4.dp)) {
                buttons.forEach { (page, title, icon) ->
                    val chosen = page == active
                    Column(Modifier.weight(1f).clip(CircleShape).background(if (chosen) Ink else Color.Transparent)
                        .selectable(chosen, enabled = !app.busy) { app.root(page) }.padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally) {
                        val color = if (chosen) MaterialTheme.colorScheme.onPrimary else Muted
                        Icon(icon, null, Modifier.size(18.dp), tint = color)
                        Label(title, color = color)
                    }
                }
            }
        }
    }
}

@Composable
fun Header(app: AppState, title: String, action: String, refresh: Boolean = false, click: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Heading(title, Modifier.weight(1f))
        IconButton({ app.open(PageId.Settings) }, enabled = !app.busy) {
            Icon(Icons.Outlined.Settings, "Settings")
        }
    }
    ActionRow {
        Action(action, Modifier.weight(1f), filled = true, enabled = !app.busy, click = click)
        if (refresh) Action("Refresh", Modifier.weight(1f), enabled = !app.busy) { app.refresh() }
    }
    HorizontalDivider(color = Line)
}

@Composable
fun Tabs(app: AppState) {
    Row(Modifier.fillMaxWidth().border(1.dp, Ink, Corner)) {
        Action("Clothes", Modifier.weight(1f), app.page == PageId.Clothes) { app.root(PageId.Clothes) }
        Action("Looks", Modifier.weight(1f), app.page == PageId.Looks) { app.root(PageId.Looks) }
    }
}

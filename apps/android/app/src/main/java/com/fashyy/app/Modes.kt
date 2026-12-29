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

import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*

private val models = listOf("Wardrobe Cutout & Anchors", "Mirror Pose & Overlay", "Runway Walk Analysis")
private val sizes = listOf(220, 240, 180)

@Composable
fun Modes(app: AppState) {
    val back = app::back
    when (app.page) {
        PageId.Choose -> {
            var local by remember { mutableStateOf(true) }
            Column(Modifier.verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Hint("No account needed")
                Heading("Choose operating mode")
                Text("Select how Fashyy processes your garments and runway clips. You can switch modes later in Settings.", color = Muted)
                listOf("Local","Hosted").forEachIndexed { index, name ->
                    val checked = local == (index == 0)
                    val shape = Corner
                    Column(Modifier.fillMaxWidth().clip(shape).background(if (checked) Panel else Paper)
                        .border(if (checked) 2.dp else 1.dp, if (checked) Ink else Line, shape)
                        .clickable { local = index == 0 }.semantics { selected = checked }.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (index == 0) Icons.Outlined.Smartphone else Icons.Outlined.Dns, null)
                            Text(name.uppercase(), Modifier.weight(1f).padding(start = 12.dp), style = MaterialTheme.typography.titleMedium)
                            Label(if (checked) "Selected" else "Select",
                                Modifier.background(if (checked) Ink else Panel, Corner).padding(8.dp),
                                if (checked) Paper else Muted)
                        }
                        Text(if (index == 0) "Keep your photos and clips on this device. Manual wardrobe features work offline."
                            else "Connect to a compatible server for processing and wardrobe storage.")
                        HorizontalDivider(color = Line)
                        Row {
                            Column(Modifier.weight(1f)) {
                                Hint("Privacy")
                                Label(if (index == 0) "On device" else "Your server")
                                Spacer(Modifier.height(12.dp))
                                Hint("Storage")
                                Label(if (index == 0) "Local device" else "Remote server")
                            }
                            Column(Modifier.weight(1f)) {
                                Hint("Internet")
                                Label(if (index == 0) "Setup only" else "Required")
                                Spacer(Modifier.height(12.dp))
                                Hint("Processing")
                                Label(if (index == 0) "On device" else "Server")
                            }
                        }
                    }
                }
                Action("Continue with " + if (local) "Local" else "Hosted", Modifier.fillMaxWidth(), true) {
                    app.open(if (local) PageId.Local else PageId.Hosted)
                }
                if (!app.demo) Action("Open Demo Mode", Modifier.fillMaxWidth()) { app.enterDemo() }
                Hint("Local and Hosted data are stored separately. Demo data stays separate from both.")
            }
        }
        PageId.Local -> Page("Local setup", back) {
            val free = app.context.filesDir.usableSpace / 1048576
            Section("Device readiness") {
                Hint("Free storage · $free MB")
                Text("Manual wardrobe and clip playback available.")
                Text("Live tracking and automatic processing require device validation.")
            }
            Label("AI model packs · 640 MB")
            models.forEachIndexed { i, title ->
                Section(title) {
                    Hint(if (i == 0) "Required for automatic cutouts" else "Optional")
                    Text("${sizes[i]} MB · " + if (app.packs >= sizes.take(i+1).sum()) "Simulated ready" else "Not installed")
                }
            }
            if (BuildConfig.DEBUG) {
                Action("Simulate model setup", Modifier.fillMaxWidth(), true, free >= 640) {
                    app.packs = 0
                    app.open(PageId.Download)
                }
            } else Text("Model downloads are unavailable in this build.")
            Action("Continue to wardrobe", Modifier.fillMaxWidth(), !BuildConfig.DEBUG) { app.activate("Local") }
        }
        PageId.Download -> Page("Setting up local", back) {
            var paused by remember { mutableStateOf(false) }
            LaunchedEffect(paused) {
                while (!paused && app.packs < 640) {
                    delay(100)
                    app.packs = (app.packs + 5).coerceAtMost(640)
                }
            }
            Hint("Development simulation · no models downloaded")
            Label("Downloading & verifying · ${app.packs * 100 / 640}%")
            LinearProgressIndicator(progress = { app.packs / 640f }, modifier = Modifier.fillMaxWidth())
            Text("${app.packs} MB downloaded · ${640 - app.packs} MB remaining")
            models.forEachIndexed { i, title ->
                val amount = (app.packs - sizes.take(i).sum()).coerceIn(0, sizes[i])
                Section(title) {
                    Hint("$amount / ${sizes[i]} MB · " + when (amount) {
                        0 -> "Queued"
                        sizes[i] -> "Simulated verified"
                        else -> if (paused) "Paused" else "In progress"
                    })
                }
            }
            if (app.packs < 640) {
                ActionRow {
                    Action(if (paused) "Resume" else "Pause",Modifier.weight(1f)) { paused = !paused }
                    Action("Cancel",Modifier.weight(1f)) { app.packs = 0; back() }
                }
            }
            Action("Continue to wardrobe", Modifier.fillMaxWidth(), true, app.packs == 640) { app.activate("Local") }
        }
        PageId.Hosted -> HostedForm(app)
        PageId.Mode -> Page("Operating mode", back) {
            if (app.demo) Section("Demo Mode") {
                Text("Sample wardrobe, saved looks and runway clips are active on this device.")
                Action("Exit Demo Mode", Modifier.fillMaxWidth(), true) { app.exitDemo() }
            }
            Section("Active mode") {
                Text(app.store.mode.orEmpty())
                if (app.demo) Hint("Sample data · no server connection")
                if (app.data!!.local) {
                    Hint("Manual wardrobe · ${app.packs} MB simulated")
                    Action("Manage local models") { app.open(PageId.Local) }
                }
            }
            if (!app.demo) {
                Section("Hosted server") {
                    Text(app.store.apiUrl)
                    Action("Test connection / edit server") { app.open(PageId.Hosted) }
                }
                val next = if (app.data!!.local) "Hosted" else "Local"
                Action("Switch to $next", Modifier.fillMaxWidth(), true, !app.busy) {
                    app.ask("Switch to $next?", "Local and Hosted data stay separate. Your garments and clips will remain in their current location.", "Switch mode") {
                        app.open(if (next == "Local") PageId.Local else PageId.Hosted)
                    }
                }
            }
        }
        else -> Settings(app)
    }
}

@Composable
private fun HostedForm(app: AppState) {
    var url by remember { mutableStateOf(app.store.apiUrl) }
    var token by remember { mutableStateOf(app.store.token.orEmpty()) }
    var show by remember { mutableStateOf(false) }
    var verified by remember { mutableStateOf<String?>(null) }
    var failure by remember { mutableStateOf<String?>(null) }
    Page("Hosted server", app::back) {
        OutlinedTextField(url, { url = it; verified = null; failure = null }, Modifier.fillMaxWidth(),
            label = { Text("Server URL") }, singleLine = true, enabled = !app.busy, shape = Corner)
        OutlinedTextField(token, { token = it; verified = null; failure = null }, Modifier.fillMaxWidth(),
            label = { Text("Access token · optional") }, singleLine = true, enabled = !app.busy, shape = Corner,
            visualTransformation = if (show) VisualTransformation.None else PasswordVisualTransformation(),
            trailingIcon = { IconButton({ show = !show }) { Icon(Icons.Outlined.Visibility, "Show or hide token") } })
        Action("Test connection", Modifier.fillMaxWidth(), enabled = !app.busy) {
            verified = null
            val address = runCatching { validateServer(url) }.getOrElse {
                failure = "Enter a valid HTTPS server address."
                return@Action
            }
            failure = null
            app.task({
                val start = System.nanoTime()
                Hosted(address, token).verify()
                (System.nanoTime() - start) / 1000000
            }) { verified = "Reachable · $it ms" }
        }
        failure?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        verified?.let {
            Section("Verification OK") {
                Hint(it)
                Text("Authentication verified")
                Text("Wardrobe and Looks compatible")
            }
        }
        Text("Only imports you initiate are sent to this server. Camera previews stay on this device.")
        ActionRow {
        Action("Use local", Modifier.weight(1f), enabled = !app.busy) { app.open(PageId.Local) }
        Action("Connect and continue", Modifier.weight(1f), true, verified != null && !app.busy) {
            runCatching { app.store.save(validateServer(url), token) }.onSuccess {
                app.activate("Hosted")
            }.onFailure { failure = it.message }
        }
        }
    }
}

@Composable
private fun Settings(app: AppState) {
    val data = app.data!!
    val context = LocalContext.current
    Page("Settings", app::back) {
        Section("Operating mode") {
            Action(app.store.mode.orEmpty() + " · Manage", Modifier.fillMaxWidth()) { app.open(PageId.Mode) }
        }
        Section("Demo Mode") {
            if (data.demo) {
                Text("Demo Mode is active. Sample garments, looks and runway clips are stored apart from Local and Hosted data.")
                ActionRow {
                    Action("Reset demo data", Modifier.weight(1f), enabled = !app.busy) {
                        app.ask("Reset demo data?", "Sample garments, looks and clips return to their original state. Local and Hosted data are not touched.", "Reset demo") {
                            app.resetDemo()
                        }
                    }
                    Action("Exit Demo Mode", Modifier.weight(1f), true, !app.busy) { app.exitDemo() }
                }
            } else {
                Text("Try the sample wardrobe, saved looks, 3D preview and runway review without a server or an account.")
                Action("Open Demo Mode", Modifier.fillMaxWidth()) { app.enterDemo() }
            }
        }
        Section("Appearance") {
            Choices(listOf("System", "Light", "Dark"), app.theme) { app.theme = it; app.store.theme = it }
            var compact by remember { mutableStateOf(data.prefs.getBoolean("compact", false)) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Compact wardrobe grid", Modifier.weight(1f))
                Switch(compact, { compact = it; data.prefs.edit().putBoolean("compact", it).apply() })
            }
        }
        Section("Camera & data privacy") {
            Text("Live Mirror frames stay on this device. They are never stored or uploaded.")
            val allowed = context.checkSelfPermission(android.Manifest.permission.CAMERA) == 0
            Action(if (allowed) "Camera allowed · Settings" else "Camera access · Settings") {
                context.startActivity(android.content.Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    android.net.Uri.parse("package:" + context.packageName)))
            }
            Text("Runway clips delete after 7 days.")
        }
        Section("Storage management") {
            Text("${app.garments.size} garments · ${app.looks.size} saved looks")
            Text("${data.files.listFiles()?.sumOf { it.length() }?.div(1024) ?: 0} KB on this device")
            ActionRow {
            Action("Delete all garments", Modifier.weight(1f), enabled = app.garments.isNotEmpty() && !app.busy) {
                app.ask("Delete all garments?", "This removes the original photos and cutouts. Saved looks will show missing garments.", "Delete all") {
                    app.task({ app.garments.forEach(data::remove) }) { app.refresh() }
                }
            }
            Action("Delete all runway clips", Modifier.weight(1f), enabled = !app.busy) {
                app.ask("Delete all clips?", "Remove all clips and analyses in this device’s history for this mode?", "Delete all") {
                    app.task({ history(data).forEach { removeRun(data, it) } }) { app.message = "Clips removed" }
                }
            }
            }
        }
        Section("About Fashyy") {
            Hint("Version ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            var licenses by remember { mutableStateOf(false) }
            Action("Open-source licenses") { licenses = !licenses }
            if (licenses) {
                Text("AndroidX, Kotlin and Media3 · Apache 2.0")
                listOf("inter","jetbrains").forEach {
                    Text(context.assets.open("${it}_license.txt").bufferedReader().use { input -> input.readText() })
                }
            }
        }
    }
}

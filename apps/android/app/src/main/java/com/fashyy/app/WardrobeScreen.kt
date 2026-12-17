@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.fashyy.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

private val Categories = listOf("tops", "bottoms", "outerwear", "dresses", "other", "uncategorized")

@Composable
fun WardrobeApp() {
    val context = LocalContext.current
    val store = remember { SettingsStore(context) }
    var apiUrl by rememberSaveable { mutableStateOf(store.apiUrl) }
    var token by remember { mutableStateOf(store.token.orEmpty()) }
    var settingsOpen by remember { mutableStateOf(false) }
    var tab by rememberSaveable { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Fashyy") },
                actions = {
                    TextButton(onClick = { settingsOpen = true }) { Text("Service") }
                },
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == 0,
                    onClick = { tab = 0 },
                    label = { Text("Wardrobe") },
                    icon = { Text("W") },
                )
                NavigationBarItem(
                    selected = tab == 1,
                    onClick = { tab = 1 },
                    label = { Text("Runway") },
                    icon = { Text("R") },
                )
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            if (tab == 0) {
                WardrobeScreen(apiUrl, token, onSettings = { settingsOpen = true })
            } else {
                RunwayScreen(apiUrl, token, onSettings = { settingsOpen = true })
            }
        }
    }

    if (settingsOpen) {
        SettingsDialog(
            apiUrl = apiUrl,
            token = token,
            onDismiss = { settingsOpen = false },
            onSave = { url, secret ->
                store.save(url, secret)
                apiUrl = url.trim()
                token = secret.orEmpty()
                settingsOpen = false
            },
        )
    }
}

@Composable
private fun RunwayScreen(apiUrl: String, token: String, onSettings: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var client by remember { mutableStateOf<WardrobeApi?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var analysis by remember { mutableStateOf<RunwayAnalysis?>(null) }
    var referenceUri by remember { mutableStateOf<Uri?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    val videoUrl = analysis?.videoUrl?.let { url ->
        if (url.startsWith("http")) url else apiUrl.trimEnd('/') + "/" + url.trimStart('/')
    }
    val player = remember(videoUrl, token) {
        videoUrl?.let { createRunwayPlayer(context, it, token) }
    }
    DisposableEffect(player) {
        onDispose { player?.release() }
    }

    val referencePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        referenceUri = uri
        status = if (uri == null) "Reference cleared." else "Reference selected."
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) {
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            loading = true
            error = null
            status = "Uploading and analysing the clip..."
            try {
                val api = WardrobeApi(apiUrl, token.ifBlank { null })
                client = api
                val result = withContext(Dispatchers.IO) {
                    val video = context.contentResolver.openInputStream(uri)
                        ?: throw IllegalStateException("Could not read the selected clip.")
                    val reference = referenceUri?.let { context.contentResolver.openInputStream(it) }
                    try {
                        api.analyzeRunway(
                            video = video,
                            fileName = uri.lastPathSegment?.substringAfterLast('/') ?: "walk.mp4",
                            contentType = context.contentResolver.getType(uri) ?: "video/mp4",
                            reference = reference,
                            referenceName = referenceUri?.lastPathSegment?.substringAfterLast('/'),
                        )
                    } finally {
                        video.close()
                        reference?.close()
                    }
                }
                analysis = result
                status = if (result.status == "ok") "Analysis ready." else "The clip could not be assessed."
            } catch (failure: Exception) {
                error = failure.message ?: "Runway analysis failed."
                status = null
            } finally {
                loading = false
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Runway", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Clips are kept for seven days, then deleted.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            TextButton(onClick = onSettings) { Text("Service") }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Use a full-body walking clip. A waist-up or feet-out clip is reported as abstained, not as a score.",
            style = MaterialTheme.typography.bodySmall,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { picker.launch("video/*") }, enabled = !loading) {
                Text("Choose walk clip")
            }
            OutlinedButton(
                onClick = { referencePicker.launch("video/*") },
                enabled = !loading,
            ) { Text(if (referenceUri == null) "Add reference" else "Change reference") }
            if (referenceUri != null) {
                TextButton(onClick = { referenceUri = null }) { Text("Clear") }
            }
        }
        status?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, style = MaterialTheme.typography.bodySmall)
        }
        error?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }
        Spacer(Modifier.height(12.dp))

        if (loading) {
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator()
                    Spacer(Modifier.height(8.dp))
                    Text("This can take a minute.", style = MaterialTheme.typography.bodySmall)
                }
            }
        } else {
            val result = analysis
            if (result == null) {
                Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                    Text("No analysis yet.", style = MaterialTheme.typography.bodyMedium)
                }
            } else {
                RunwayResult(
                    result = result,
                    player = player,
                    modifier = Modifier.weight(1f),
                    onSeek = { seconds ->
                        player?.seekTo((seconds * 1000).toLong())
                        player?.play()
                    },
                    onDelete = {
                        val api = client
                        val id = result.id
                        if (api == null || id == null) {
                            error = "This analysis cannot be deleted."
                        } else {
                            scope.launch {
                                loading = true
                                try {
                                    withContext(Dispatchers.IO) { api.deleteRunway(id) }
                                    analysis = null
                                    status = "Analysis deleted."
                                } catch (failure: Exception) {
                                    error = failure.message ?: "Could not delete the analysis."
                                } finally {
                                    loading = false
                                }
                            }
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun RunwayResult(
    result: RunwayAnalysis,
    player: ExoPlayer?,
    modifier: Modifier = Modifier,
    onSeek: (Double) -> Unit,
    onDelete: () -> Unit,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item {
            Text(
                if (result.status == "ok") "Result" else "No assessment",
                style = MaterialTheme.typography.titleMedium,
            )
            result.message?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium)
            }
            if (result.status == "ok") {
                Text(
                    "${result.mode ?: "self"} · ${String.format(Locale.US, "%.1f", result.duration)} s · " +
                        "${String.format(Locale.US, "%.0f", result.validFraction * 100)}% visible",
                    style = MaterialTheme.typography.bodySmall,
                )
            } else {
                result.reason?.let {
                    Text("Reason: ${it.replace('_', ' ')}", style = MaterialTheme.typography.bodySmall)
                }
            }
        }
        if (player != null) {
            item {
                AndroidView(
                    factory = { context ->
                        PlayerView(context).apply {
                            this.player = player
                            useController = true
                        }
                    },
                    update = { it.player = player },
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                )
            }
        }
        if (result.events.isNotEmpty()) {
            item {
                Text("Timeline", style = MaterialTheme.typography.titleSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(result.events) { event ->
                        FilterChip(
                            selected = false,
                            onClick = { onSeek(event.start) },
                            label = {
                                Text(String.format(Locale.US, "%.1f s", event.start))
                            },
                        )
                    }
                }
            }
        }
        item {
            Text("Summary", style = MaterialTheme.typography.titleSmall)
            result.summary.entries.take(7).forEach { (name, summary) ->
                Text(
                    "${name.replace('_', ' ')}: mean ${String.format(Locale.US, "%.3f", summary.mean)}, " +
                        "spread ${String.format(Locale.US, "%.3f", summary.spread)}",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        item {
            Text(
                if (result.events.isEmpty()) "Unseen: no moments crossed a threshold."
                else "Flagged moments",
                style = MaterialTheme.typography.titleSmall,
            )
        }
        items(result.events) { event ->
            Card(
                Modifier
                    .fillMaxWidth()
                    .clickable { onSeek(event.start) },
            ) {
                Column(Modifier.padding(10.dp)) {
                    Text(
                        event.metric.replace('_', ' '),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        "${String.format(Locale.US, "%.2f", event.start)}–" +
                            "${String.format(Locale.US, "%.2f", event.end)} s · " +
                            "${event.direction} · ${String.format(Locale.US, "%.0f", event.confidence * 100)}% confidence",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        item {
            OutlinedButton(onClick = onDelete) { Text("Delete analysis") }
        }
    }
}

private fun createRunwayPlayer(context: Context, videoUrl: String, token: String): ExoPlayer {
    val headers: Map<String, String> = if (token.isBlank()) {
        emptyMap()
    } else {
        mapOf("Authorization" to "Bearer ${token.trim()}")
    }
    val dataSource = DefaultHttpDataSource.Factory()
        .setDefaultRequestProperties(headers)
        .setAllowCrossProtocolRedirects(true)
    return ExoPlayer.Builder(context)
        .setMediaSourceFactory(DefaultMediaSourceFactory(dataSource))
        .build()
        .apply {
            setMediaItem(MediaItem.fromUri(videoUrl))
            prepare()
            playWhenReady = false
        }
}

@Composable
private fun SettingsDialog(
    apiUrl: String,
    token: String,
    onDismiss: () -> Unit,
    onSave: (String, String?) -> Unit,
) {
    var url by remember(apiUrl) { mutableStateOf(apiUrl) }
    var secret by remember(token) { mutableStateOf(token) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Service") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it },
                    label = { Text("API base URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = secret,
                    onValueChange = { secret = it },
                    label = { Text("Bearer token") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    "HTTPS is required. HTTP is allowed only for localhost or the Android emulator in debug builds.",
                    style = MaterialTheme.typography.bodySmall,
                )
                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val result = runCatching { WardrobeApi(url, secret.ifBlank { null }) }
                if (result.isSuccess) {
                    onSave(url, secret.ifBlank { null })
                } else {
                    error = result.exceptionOrNull()?.message ?: "Invalid service URL."
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun WardrobeScreen(apiUrl: String, token: String, onSettings: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var garments by remember { mutableStateOf<List<Garment>>(emptyList()) }
    var client by remember { mutableStateOf<WardrobeApi?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var status by remember { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf("All") }
    var selected by remember { mutableStateOf<Garment?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(apiUrl, token, reload) {
        loading = true
        error = null
        try {
            val api = WardrobeApi(apiUrl, token.ifBlank { null })
            val list = withContext(Dispatchers.IO) { api.listGarments() }
            client = api
            garments = list
        } catch (failure: Exception) {
            error = failure.message ?: "Could not load the wardrobe."
        } finally {
            loading = false
        }
    }

    val filtered = remember(garments, query, category) {
        garments.filter { garment ->
            (category == "All" || garment.category == category) &&
                (query.isBlank() ||
                    garment.category.contains(query, ignoreCase = true) ||
                    garment.id.contains(query, ignoreCase = true))
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) {
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            loading = true
            error = null
            try {
                val api = client ?: throw IllegalStateException("Connect to the service first.")
                val bytes = withContext(Dispatchers.IO) {
                    context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: throw IllegalStateException("Could not read the selected image.")
                }
                val name = uri.lastPathSegment?.substringAfterLast('/') ?: "garment.jpg"
                val type = context.contentResolver.getType(uri) ?: "image/jpeg"
                val result = withContext(Dispatchers.IO) {
                    api.uploadGarment(bytes, name, type, "flat")
                }
                status = result.suggestedCategory?.let {
                    "Added ${result.garment.id}. Suggested category: $it."
                } ?: "Added ${result.garment.id}."
                reload++
            } catch (failure: Exception) {
                error = failure.message ?: "Upload failed."
            } finally {
                loading = false
            }
        }
    }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("Search") },
                singleLine = true,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            TextButton(onClick = onSettings) { Text("Service") }
        }
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("All") + Categories) { item ->
                FilterChip(
                    selected = category == item,
                    onClick = { category = item },
                    label = { Text(item.replace('_', ' ')) },
                )
            }
        }
        status?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, style = MaterialTheme.typography.bodySmall)
        }
        error?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, color = MaterialTheme.colorScheme.error)
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            when {
                loading && garments.isEmpty() -> CircularProgressIndicator(
                    modifier = Modifier.align(Alignment.Center),
                )
                filtered.isEmpty() -> Column(
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("No garments yet", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(6.dp))
                    Text("Add one to start the wardrobe.", style = MaterialTheme.typography.bodyMedium)
                }
                else -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(150.dp),
                    contentPadding = PaddingValues(vertical = 12.dp, horizontal = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(filtered, key = { it.id }) { garment ->
                        GarmentTile(
                            garment = garment,
                            client = client,
                            onClick = { selected = garment },
                        )
                    }
                }
            }

            FloatingActionButton(
                onClick = { picker.launch("image/*") },
                modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            ) { Text("+") }
        }
    }

    selected?.let { garment ->
        GarmentDetailDialog(
            garment = garment,
            client = client,
            onDismiss = { selected = null },
            onUpdated = { updated ->
                garments = garments.map { if (it.id == updated.id) updated else it }
                selected = null
                status = "Saved ${updated.id}."
            },
            onDeleted = {
                garments = garments.filterNot { it.id == garment.id }
                selected = null
                status = "Deleted ${garment.id}."
            },
        )
    }
}

@Composable
private fun GarmentTile(garment: Garment, client: WardrobeApi?, onClick: () -> Unit) {
    var bitmap by remember(garment.id) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(garment.id, client) {
        val api = client ?: return@LaunchedEffect
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val bytes = api.getGarmentTexture(garment.id)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center,
            ) {
                val image = bitmap
                if (image != null) {
                    Image(
                        bitmap = image.asImageBitmap(),
                        contentDescription = garment.category,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop,
                    )
                } else {
                    Text("No image", style = MaterialTheme.typography.bodySmall)
                }
            }
            Column(Modifier.padding(10.dp)) {
                Text(
                    garment.category.replace('_', ' '),
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (garment.anchorsVerified) "Anchors verified" else "Needs anchors",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun GarmentDetailDialog(
    garment: Garment,
    client: WardrobeApi?,
    onDismiss: () -> Unit,
    onUpdated: (Garment) -> Unit,
    onDeleted: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var category by remember(garment.id) { mutableStateOf(garment.category) }
    var categoryMenu by remember { mutableStateOf(false) }
    var draft by remember(garment.id) { mutableStateOf(AnchorDraft.from(garment.anchors)) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }
    var bitmap by remember(garment.id) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(garment.id, client) {
        val api = client ?: return@LaunchedEffect
        bitmap = withContext(Dispatchers.IO) {
            runCatching {
                val bytes = api.getGarmentTexture(garment.id)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        }
    }

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(garment.category.replace('_', ' ')) },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 560.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val image = bitmap
                if (image != null) {
                    Image(
                        bitmap = image.asImageBitmap(),
                        contentDescription = garment.category,
                        modifier = Modifier.fillMaxWidth().height(180.dp),
                        contentScale = ContentScale.Fit,
                    )
                }
                Text(garment.id, style = MaterialTheme.typography.bodySmall)

                Box {
                    OutlinedButton(
                        onClick = { categoryMenu = true },
                        enabled = !busy,
                    ) { Text(category.replace('_', ' ')) }
                    DropdownMenu(expanded = categoryMenu, onDismissRequest = { categoryMenu = false }) {
                        Categories.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.replace('_', ' ')) },
                                onClick = {
                                    category = option
                                    categoryMenu = false
                                },
                            )
                        }
                    }
                }
                Button(
                    onClick = {
                        val api = client
                        if (api == null) {
                            error = "Connect to the service first."
                        } else {
                            scope.launch {
                                busy = true
                                error = null
                                try {
                                    val updated = withContext(Dispatchers.IO) {
                                        api.patchGarment(garment.id, category = category)
                                    }
                                    onUpdated(updated)
                                } catch (failure: Exception) {
                                    error = failure.message ?: "Could not save the category."
                                } finally {
                                    busy = false
                                }
                            }
                        }
                    },
                    enabled = !busy,
                ) { Text("Save category") }

                Text("Anchors (normalised 0-1)", style = MaterialTheme.typography.titleSmall)
                AnchorRow("Shoulder left", draft.shoulderLeftX, draft.shoulderLeftY,
                    { draft = draft.copy(shoulderLeftX = it) },
                    { draft = draft.copy(shoulderLeftY = it) })
                AnchorRow("Shoulder right", draft.shoulderRightX, draft.shoulderRightY,
                    { draft = draft.copy(shoulderRightX = it) },
                    { draft = draft.copy(shoulderRightY = it) })
                AnchorRow("Waist left", draft.waistLeftX, draft.waistLeftY,
                    { draft = draft.copy(waistLeftX = it) },
                    { draft = draft.copy(waistLeftY = it) })
                AnchorRow("Waist right", draft.waistRightX, draft.waistRightY,
                    { draft = draft.copy(waistRightX = it) },
                    { draft = draft.copy(waistRightY = it) })
                AnchorRow("Hem left", draft.hemLeftX, draft.hemLeftY,
                    { draft = draft.copy(hemLeftX = it) },
                    { draft = draft.copy(hemLeftY = it) })
                AnchorRow("Hem right", draft.hemRightX, draft.hemRightY,
                    { draft = draft.copy(hemRightX = it) },
                    { draft = draft.copy(hemRightY = it) })
                Button(
                    onClick = {
                        val api = client
                        if (api == null) {
                            error = "Connect to the service first."
                        } else {
                            val anchorsResult = runCatching { draft.toAnchors() }
                            val anchors = anchorsResult.getOrNull()
                            anchorsResult.exceptionOrNull()?.let { error = it.message }
                            if (anchors != null) {
                                scope.launch {
                                    busy = true
                                    error = null
                                    try {
                                        val updated = withContext(Dispatchers.IO) {
                                            api.patchGarment(
                                                garment.id,
                                                anchors = anchors,
                                                anchorsVerified = true,
                                            )
                                        }
                                        onUpdated(updated)
                                    } catch (failure: Exception) {
                                        error = failure.message ?: "Could not save the anchors."
                                    } finally {
                                        busy = false
                                    }
                                }
                            }
                        }
                    },
                    enabled = !busy,
                ) { Text("Save anchors") }

                OutlinedButton(
                    onClick = { confirmDelete = true },
                    enabled = !busy,
                ) { Text("Delete garment") }

                error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Close") }
        },
    )

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete garment?") },
            text = { Text("The garment leaves the wardrobe immediately. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    val api = client
                    if (api == null) {
                        error = "Connect to the service first."
                        confirmDelete = false
                    } else {
                        scope.launch {
                            busy = true
                            try {
                                withContext(Dispatchers.IO) { api.deleteGarment(garment.id) }
                                onDeleted()
                            } catch (failure: Exception) {
                                error = failure.message ?: "Could not delete the garment."
                            } finally {
                                busy = false
                                confirmDelete = false
                            }
                        }
                    }
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun AnchorRow(
    label: String,
    x: String,
    y: String,
    onX: (String) -> Unit,
    onY: (String) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        OutlinedTextField(
            value = x,
            onValueChange = onX,
            label = { Text("x") },
            singleLine = true,
            modifier = Modifier.width(82.dp),
        )
        Spacer(Modifier.width(6.dp))
        OutlinedTextField(
            value = y,
            onValueChange = onY,
            label = { Text("y") },
            singleLine = true,
            modifier = Modifier.width(82.dp),
        )
    }
}

private data class AnchorDraft(
    val shoulderLeftX: String = "",
    val shoulderLeftY: String = "",
    val shoulderRightX: String = "",
    val shoulderRightY: String = "",
    val waistLeftX: String = "",
    val waistLeftY: String = "",
    val waistRightX: String = "",
    val waistRightY: String = "",
    val hemLeftX: String = "",
    val hemLeftY: String = "",
    val hemRightX: String = "",
    val hemRightY: String = "",
) {
    fun toAnchors(): GarmentAnchors {
        val anchors = GarmentAnchors(
            shoulderLeft = point(shoulderLeftX, shoulderLeftY, "Shoulder left"),
            shoulderRight = point(shoulderRightX, shoulderRightY, "Shoulder right"),
            waistLeft = point(waistLeftX, waistLeftY, "Waist left"),
            waistRight = point(waistRightX, waistRightY, "Waist right"),
            hemLeft = point(hemLeftX, hemLeftY, "Hem left"),
            hemRight = point(hemRightX, hemRightY, "Hem right"),
        )
        if (listOf(
                anchors.shoulderLeft,
                anchors.shoulderRight,
                anchors.waistLeft,
                anchors.waistRight,
                anchors.hemLeft,
                anchors.hemRight,
            ).any { it == null }
        ) {
            throw IllegalArgumentException("Set all six anchors before verifying.")
        }
        return anchors
    }

    companion object {
        fun from(anchors: GarmentAnchors?): AnchorDraft =
            AnchorDraft(
                shoulderLeftX = format(anchors?.shoulderLeft?.x),
                shoulderLeftY = format(anchors?.shoulderLeft?.y),
                shoulderRightX = format(anchors?.shoulderRight?.x),
                shoulderRightY = format(anchors?.shoulderRight?.y),
                waistLeftX = format(anchors?.waistLeft?.x),
                waistLeftY = format(anchors?.waistLeft?.y),
                waistRightX = format(anchors?.waistRight?.x),
                waistRightY = format(anchors?.waistRight?.y),
                hemLeftX = format(anchors?.hemLeft?.x),
                hemLeftY = format(anchors?.hemLeft?.y),
                hemRightX = format(anchors?.hemRight?.x),
                hemRightY = format(anchors?.hemRight?.y),
            )

        private fun format(value: Double?): String =
            value?.let { String.format(Locale.US, "%.3f", it).trimEnd('0').trimEnd('.') } ?: ""

        private fun point(x: String, y: String, label: String): AnchorPoint? {
            val xs = x.trim()
            val ys = y.trim()
            if (xs.isEmpty() && ys.isEmpty()) {
                return null
            }
            val xv = xs.toDoubleOrNull()
            val yv = ys.toDoubleOrNull()
            if (xv == null || yv == null) {
                throw IllegalArgumentException("$label needs both x and y numbers.")
            }
            if (xv !in 0.0..1.0 || yv !in 0.0..1.0) {
                throw IllegalArgumentException("$label must be between 0 and 1.")
            }
            return AnchorPoint(xv, yv)
        }
    }
}

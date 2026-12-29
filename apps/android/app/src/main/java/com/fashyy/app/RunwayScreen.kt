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

import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import android.media.MediaMetadataRetriever
import java.io.File

fun validateClip(file: File) {
    val reader = MediaMetadataRetriever()
    try {
        reader.setDataSource(file.path)
        require(reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes" &&
            reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_MIMETYPE) in listOf("video/mp4","video/quicktime")) {
            "Choose an MP4 or MOV with a video track."
        }
        val length = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        require(length in 1..120000) { "Choose a clip up to two minutes long." }
    } finally { reader.release() }
}

private const val WEEK = 604800000L

fun history(data: Dataset): List<String> = data.prefs.all.keys.filter { it.startsWith("run/") }
    .sortedByDescending { data.prefs.getLong(it,0) }.map { it.substringAfter('/') }

fun removeRun(data: Dataset, id: String) {
    try { data.studio.deleteRunway(id) } catch (e: ApiException) {
        if (e.statusCode != 404) throw e
    }
    data.prefs.edit().remove("run/$id").remove("seen/$id").apply()
}

private fun time(seconds: Double): String = "%02d:%02d".format(seconds.toInt()/60,seconds.toInt()%60)

@Composable
fun RunwayScreen(app: AppState) {
    val data = app.data!!
    when (app.page) {
        PageId.Runs -> Column(Modifier.padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Header(app,"Runway","Upload") { app.input = null; app.open(PageId.Upload) }
            val runs = history(data)
            val now = System.currentTimeMillis()
            val expired = runs.filter { now - data.prefs.getLong("run/$it",0) >= WEEK }
            LaunchedEffect(expired) {
                if (expired.isNotEmpty()) app.task({ expired.forEach { removeRun(data,it) } }) { app.revision++ }
            }
            val active = runs - expired.toSet()
            if (active.isEmpty()) Section("No practice sessions yet") {
                Text("Upload a full-body runway walk clip to review your movement.")
            }
            active.forEachIndexed { index, id ->
                if (index < 2) Label(if (index == 0) "Latest analysis" else "Previous sessions")
                val date = data.prefs.getLong("run/$id",0)
                Section(java.text.DateFormat.getDateTimeInstance().format(java.util.Date(date))) {
                    Hint("Expires in ${(WEEK - now + date + 86399999) / 86400000} days")
                    ActionRow {
                    Action("Review",Modifier.weight(1f),true,!app.busy) {
                        app.task({ app.studio.result(id) }) { app.run = it; app.open(PageId.Review) }
                    }
                    DeleteRun(app,id,Modifier.weight(1f))
                    }
                }
            }
            Text("Clips delete after 7 days.")
        }
        PageId.Upload -> Page("Upload runway video",app::back) {
            PickMedia(app,true)
            app.input?.let { Hint("Selected clip · ${it.length()/1024} KB") }
            Section("Framing guide") {
                Text("Keep one person in frame from head to toe. Use a steady camera and keep feet visible through the turn.")
                Text("Avoid cropped feet and tilted angles.")
                Hint("MP4 or MOV · 200 MB · 120 seconds maximum")
            }
            if (data.demo) Text("Sample analysis · playback and movement notes come with the demo clip.")
            else if (data.local) Text("Local playback only. Movement analysis requires Hosted processing.")
            Action(if (data.local) "Save clip" else "Start analysis",Modifier.fillMaxWidth(),true,app.input != null && !app.busy) {
                val file = app.input!!
                app.open(PageId.Analysis)
                app.task({ app.studio.analyze(file) }) {
                    val id = requireNotNull(it.id)
                    data.prefs.edit().putLong("run/$id",System.currentTimeMillis()).apply()
                    app.input = null
                    file.delete()
                    app.run = it
                    app.root(PageId.Runs)
                    app.open(PageId.Review)
                }
            }
        }
        PageId.Analysis -> Page(if (data.local) "Saving clip" else "Analyzing walk",app::back) {
            if (app.busy) {
                Text(when {
                    data.demo -> "Analysing the sample clip on this device."
                    data.local -> "Copying video"
                    else -> "Uploading and analyzing this clip. Waiting for server results."
                })
                Action("Cancel") { app.back() }
            } else {
                ActionRow {
                    Action("Retry",Modifier.weight(1f),filled = true) { app.retry?.invoke() }
                    Action("Choose another video",Modifier.weight(1f)) { app.back() }
                }
            }
        }
        else -> Review(app)
    }
}

@Composable
private fun DeleteRun(app: AppState, id: String, modifier: Modifier = Modifier) {
    Action("Delete now",modifier,enabled = !app.busy) {
        app.ask("Delete clip?", "This removes the clip and its analysis.", "Delete") {
            app.task({ removeRun(app.data!!,id) }) {
                app.run = null
                app.root(PageId.Runs)
                app.revision++
            }
        }
    }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
@Composable
private fun Review(app: AppState) {
    val run = app.run ?: return
    val id = run.id ?: return
    val context = LocalContext.current
    val data = app.data!!
    val player = remember(id) {
        val uri = data.studio.video(id)
        val headers = data.studio.token?.let { mapOf("Authorization" to "Bearer $it") }.orEmpty()
        val factory: androidx.media3.datasource.DataSource.Factory =
            if (uri.scheme == "file") DefaultDataSource.Factory(context)
            else DefaultHttpDataSource.Factory().setDefaultRequestProperties(headers)
        ExoPlayer.Builder(context).setMediaSourceFactory(DefaultMediaSourceFactory(factory)).build().apply {
            setMediaItem(MediaItem.fromUri(uri))
            prepare()
        }
    }
    var position by remember { mutableLongStateOf(0) }
    var duration by remember { mutableLongStateOf(1) }
    var loop by remember { mutableStateOf<RunwayEvent?>(null) }
    var index by remember { mutableIntStateOf(0) }
    var unseen by remember { mutableStateOf(data.prefs.getStringSet("seen/$id",emptySet()).orEmpty()) }
    var failure by remember { mutableStateOf(false) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onPlayerError(error: androidx.media3.common.PlaybackException) { failure = true }
        }
        player.addListener(listener)
        onDispose { player.release() }
    }
    LaunchedEffect(player) {
        while (true) {
            position = player.currentPosition
            duration = player.duration.coerceAtLeast(1)
            loop?.let { if (position >= it.end * 1000 || player.playbackState == Player.STATE_ENDED) player.seekTo((it.start*1000).toLong()) }
            delay(100)
        }
    }
    Page("Runway review",app::back) {
        AndroidView(factory = { PlayerView(it).apply { this.player = player } },
            modifier = Modifier.fillMaxWidth().height(320.dp))
        if (failure) Action("Retry playback") { failure = false; player.prepare() }
        Hint("${time(position/1000.0)} / ${time(duration/1000.0)}")
        Slider(position.toFloat().coerceIn(0f,duration.toFloat()), { loop = null; player.seekTo(it.toLong()) },
            valueRange = 0f..duration.toFloat())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Action("−5s") { player.seekTo((position-5000).coerceAtLeast(0)) }
            Action("+5s") { player.seekTo((position+5000).coerceAtMost(duration)) }
            Action("0.75×",filled = player.playbackParameters.speed < 1f) {
                player.setPlaybackSpeed(if (player.playbackParameters.speed < 1f) 1f else .75f)
            }
        }
        if (run.status != "ok") Section("Analysis unavailable") {
            Text(run.message ?: "Try another clip with your full body visible.")
        } else if (run.events.isEmpty()) Text("No flagged moments in this clip.")
        else {
            val current = run.events[index]
            Section(current.metric.replace('_',' ')) {
                Hint(time(current.start) + " · " + if ("$index" in unseen) "Unseen" else if (run.validFraction < .8) "Uncertain" else "Clear")
                Text(current.direction.replace('_',' '))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Action(if (loop == null) "Replay" else "Stop replay") {
                        if (loop == null) {
                            player.seekTo((current.start*1000).toLong())
                            loop = current
                            player.play()
                        } else loop = null
                    }
                    Action(if ("$index" in unseen) "Undo unseen" else "Mark unseen") {
                        unseen = if ("$index" in unseen) unseen - "$index" else unseen + "$index"
                        data.prefs.edit().putStringSet("seen/$id",unseen).apply()
                    }
                }
            }
            Label("Timestamped observations")
            run.events.forEachIndexed { i, event ->
                Action(time(event.start) + "  " + event.metric.replace('_',' ') + if ("$i" in unseen) " · Unseen" else "",
                    Modifier.fillMaxWidth(),i == index) {
                    loop = null
                    index = i
                    player.seekTo((event.start*1000).toLong())
                }
            }
        }
        Text("Clips delete after 7 days.")
        DeleteRun(app,id)
    }
}

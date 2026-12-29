package com.fashyy.app

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.URI
import java.security.MessageDigest
import java.util.UUID

data class Piece(val id: String, val slot: String, val pinned: Boolean = false,
                 val position: JSONObject? = null)
data class Look(val id: String, val name: String, val items: List<Piece>)

fun Look.json() = JSONObject().put("name", name).put("id", id).put("items",
    JSONArray(items.map {
        JSONObject().put("garment_id", it.id).put("slot", it.slot)
            .put("pinned", it.pinned).put("position", it.position)
    }))

fun parseLook(json: JSONObject): Look {
    val items = json.getJSONArray("items")
    return Look(json.getString("id"), json.getString("name"), List(items.length()) {
        val item = items.getJSONObject(it)
        Piece(item.getString("garment_id"), item.getString("slot"), item.optBoolean("pinned"),
            item.optJSONObject("position"))
    })
}

fun validateServer(url: String): String {
    val uri = URI(url.trim())
    require(uri.scheme.equals("https", true) && !uri.host.isNullOrBlank() &&
        uri.userInfo == null && uri.query == null && uri.fragment == null &&
        uri.port in -1..65535 && uri.port != 0) { "Enter a valid HTTPS server address." }
    return uri.toASCIIString().trimEnd('/')
}

interface Garments {
    fun listGarments(): List<Garment>
    fun photo(id: String, original: Boolean): ByteArray
    fun upload(bytes: ByteArray, mode: String): UploadResult
    fun update(item: Garment): Garment
    fun deleteGarment(id: String)
    fun erase(id: String, rect: JSONObject): Garment
}

interface SavedLooks {
    fun looks(): List<Look>
    fun saveLook(look: Look): Look
    fun deleteLook(id: String)
}

interface Runway {
    fun analyze(file: File): RunwayAnalysis
    fun result(id: String): RunwayAnalysis
    fun video(id: String): Uri
    fun deleteRunway(id: String)
}

interface Studio : Garments, SavedLooks, Runway {
    val token: String? get() = null
    val simulated: Boolean get() = false
    fun disconnect() {}
}

class Hosted(private val base: String, override val token: String?) : Studio {
    private val api = WardrobeApi(base, token)
    fun verify() = api.verify()
    override fun disconnect() = api.cancel()
    override fun listGarments() = api.listGarments()
    override fun photo(id: String, original: Boolean) =
        if (original) api.original(id) else api.getGarmentTexture(id)
    override fun upload(bytes: ByteArray, mode: String) =
        api.uploadGarment(bytes, "garment.jpg", "application/octet-stream", mode)
    override fun update(item: Garment) = api.patchGarment(item.id, item.category, item.anchors, item.anchorsVerified)
    override fun deleteGarment(id: String) = api.deleteGarment(id)
    override fun erase(id: String, rect: JSONObject) = api.erase(id, rect)
    override fun looks() = api.looks()
    override fun saveLook(look: Look) = api.saveLook(look)
    override fun deleteLook(id: String) = api.deleteLook(id)
    override fun analyze(file: File) = file.inputStream().use { api.analyzeRunway(it, "walk.mp4", "video/mp4") }
    override fun result(id: String) = api.result(id)
    override fun video(id: String) = Uri.parse("$base/runway/$id/video")
    override fun deleteRunway(id: String) = api.deleteRunway(id)
}

val initialAnchors = GarmentAnchors(
    AnchorPoint(.3,.2), AnchorPoint(.7,.2), AnchorPoint(.34,.55),
    AnchorPoint(.66,.55), AnchorPoint(.3,.87), AnchorPoint(.7,.87)
)

fun Garment.json() = JSONObject().put("id", id).put("category", category)
    .put("anchors_verified", anchorsVerified).put("anchors", anchors?.let(GarmentJson::anchorsToJson))

class LocalStudio(private val context: Context, private val folder: File) : Studio {
    private val db = context.getSharedPreferences("local_catalogue", Context.MODE_PRIVATE)
    override val simulated get() = BuildConfig.DEBUG

    init {
        if (simulated && !db.contains("initialized")) {
            val samples = listOf("ivory", "blazer", "trousers", "tee", "sweater", "loafers", "jeans", "sage", "dress")
            val categories = listOf("tops", "outerwear", "bottoms", "tops", "tops", "shoes", "bottoms", "tops", "dresses")
            samples.forEachIndexed { i, key ->
                val asset = context.resources.getIdentifier(key, "drawable", context.packageName)
                if (asset != 0) {
                    context.resources.openRawResource(asset).use { File(folder, key).writeBytes(it.readBytes()) }
                    update(Garment(key, categories[i], "", initialAnchors, i != 1))
                }
            }
            saveLook(Look("", "Paris Casting", listOf(Piece("ivory","top",true), Piece("trousers","bottom"), Piece("loafers","shoes"))))
            db.edit().putBoolean("initialized", true).apply()
        }
    }

    override fun listGarments() = db.all.filterKeys { it.startsWith("g/") }.values.map {
        GarmentJson.parseGarment(JSONObject(it as String))
    }.sortedByDescending { db.getLong("time/"+it.id, 0) }

    override fun photo(id: String, original: Boolean) = File(folder, id).readBytes()
    override fun upload(bytes: ByteArray, mode: String): UploadResult {
        val id = UUID.randomUUID().toString()
        File(folder,id).writeBytes(bytes)
        val item = update(Garment(id, "uncategorized", "", initialAnchors, false))
        return UploadResult(item, emptyList(), 0.0, null, null)
    }
    override fun update(item: Garment): Garment {
        val editor = db.edit().putString("g/"+item.id, item.json().toString())
        if (!db.contains("time/"+item.id)) editor.putLong("time/"+item.id, System.currentTimeMillis())
        check(editor.commit())
        return item
    }
    override fun deleteGarment(id: String) {
        check(db.edit().remove("g/$id").remove("time/$id").commit())
        File(folder,id).delete()
    }
    override fun erase(id: String, rect: JSONObject): Garment = error("Cutout editing requires Hosted processing.")
    override fun looks() = db.all.filterKeys { it.startsWith("l/") }.values.map { parseLook(JSONObject(it as String)) }
    override fun saveLook(look: Look): Look {
        val saved = if (look.id.isEmpty()) look.copy(id = UUID.randomUUID().toString()) else look
        check(db.edit().putString("l/"+saved.id, saved.json().toString()).commit())
        return saved
    }
    override fun deleteLook(id: String) { db.edit().remove("l/$id").apply() }
    override fun analyze(file: File): RunwayAnalysis {
        val id = UUID.randomUUID().toString()
        file.copyTo(File(folder,id))
        return result(id)
    }
    override fun result(id: String) = RunwayAnalysis(id, "abstained", "self", "unavailable",
        "Local analysis is unavailable. Review the original clip.", 0, 0.0, 0.0, emptyMap(), emptyList(), null)
    override fun video(id: String) = Uri.fromFile(File(folder,id))
    override fun deleteRunway(id: String) { File(folder,id).delete() }
}

fun datasetKey(mode: String, url: String): String = when {
    mode == DEMO_MODE -> DEMO_KEY
    url.isEmpty() -> "local"
    else -> MessageDigest.getInstance("SHA-256").digest(url.toByteArray())
        .joinToString("") { "%02x".format(it) }
}

class Dataset(context: Context, val url: String, token: String?, val demo: Boolean = false) {
    val local = url.isEmpty() && !demo
    private val key = datasetKey(if (demo) DEMO_MODE else if (local) "Local" else "Hosted", url)
    val prefs = context.getSharedPreferences("studio_$key", Context.MODE_PRIVATE)
    val files = File(context.filesDir, key).apply { mkdirs() }
    val studio: Studio = when {
        demo -> DemoStudio(context, files)
        local -> LocalStudio(context, files)
        else -> Hosted(url, token)
    }
    fun name(item: Garment) = prefs.getString("name/"+item.id, null) ?: when(item.id) {
        "ivory" -> "Ivory Shirt"
        "blazer" -> "Black Blazer"
        "trousers" -> "Tailored Trousers"
        "tee" -> "White Tee"
        "sweater" -> "Tan Sweater"
        "loafers" -> "Loafers"
        "jeans" -> "Dark Jeans"
        "sage" -> "Sage Top"
        "dress" -> "Black Dress"
        else -> item.category.replaceFirstChar { it.uppercase() }
    }
    fun remove(item: Garment) {
        studio.deleteGarment(item.id)
        prefs.edit().remove("name/"+item.id).apply()
    }
}

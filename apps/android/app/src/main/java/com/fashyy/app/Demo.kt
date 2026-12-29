package com.fashyy.app

import android.content.Context
import android.net.Uri
import org.json.JSONObject
import java.io.File
import java.util.UUID

const val DEMO_MODE = "Demo"
const val DEMO_KEY = "demo"
private const val DAY = 86400000L

data class DemoSample(val id: String, val category: String, val verified: Boolean)

val demoSamples = listOf(
    DemoSample("ivory", "tops", true),
    DemoSample("blazer", "outerwear", false),
    DemoSample("trousers", "bottoms", true),
    DemoSample("tee", "tops", true),
    DemoSample("sweater", "tops", true),
    DemoSample("loafers", "shoes", true),
    DemoSample("jeans", "bottoms", true),
    DemoSample("sage", "tops", true),
    DemoSample("dress", "dresses", true),
)

val demoRunNames = listOf("Studio Walk — Morning Take", "Tailored Blazer Turn", "Heels Pace Check")

private val demoLookSeed = listOf(
    "Paris Casting" to listOf("ivory" to "top", "trousers" to "bottom", "missing" to "shoes"),
    "Show Package" to listOf("tee" to "top", "jeans" to "bottom", "loafers" to "shoes", "blazer" to "outerwear"),
    "Agency Drop" to listOf("sage" to "top", "trousers" to "bottom", "loafers" to "shoes"),
    "Editorial Test" to listOf("sweater" to "top", "jeans" to "bottom", "loafers" to "shoes"),
)

fun demoLooks(): List<Look> = demoLookSeed.mapIndexed { index, (name, items) ->
    Look("look$index", name, items.mapIndexed { n, (garment, slot) -> Piece(garment, slot, n == 0) })
}

fun demoRunId(index: Int) = "demo-" + (index + 1)

fun demoAnalysis(id: String) = RunwayAnalysis(
    id = id,
    status = "ok",
    mode = "demo",
    reason = null,
    message = "Sample walk analysed on this device.",
    frames = 96,
    duration = 18.0,
    validFraction = 0.94,
    summary = mapOf(
        "posture" to RunwaySummary(0.82, 0.05, 0.88),
        "arm_swing" to RunwaySummary(0.64, 0.12, 0.71),
        "foot_placement" to RunwaySummary(0.71, 0.09, 0.79),
    ),
    events = listOf(
        RunwayEvent("posture", 3.0, 5.0, "Vertical alignment steady at entry", 0.9, 0.86),
        RunwayEvent("arm_swing", 8.0, 10.0, "Left swing narrows mid-approach", 0.7, 0.74),
        RunwayEvent("foot_placement", 10.0, 12.0, "Wide pivot step entering turn", 0.8, 0.81),
        RunwayEvent("shoulder_rotation", 14.0, 16.0, "Return angle facing away from lens", 0.6, 0.7),
    ),
    videoUrl = null,
)

fun demoPrevious(current: String?, stored: String?): String? =
    if (current != null && current != DEMO_MODE) current else stored

fun demoPrefs(context: Context) = context.getSharedPreferences("studio_$DEMO_KEY", Context.MODE_PRIVATE)

fun demoFiles(context: Context) = File(context.filesDir, DEMO_KEY)

fun resetDemoData(context: Context) {
    demoPrefs(context).edit().clear().commit()
    demoFiles(context).deleteRecursively()
    demoFiles(context).mkdirs()
}

fun demoSeed(now: Long, read: (String) -> ByteArray, write: (String, ByteArray) -> Unit): Map<String, Any> {
    val values = LinkedHashMap<String, Any>()
    demoSamples.forEachIndexed { index, sample ->
        write(sample.id, read(sample.id + ".webp"))
        values["g/" + sample.id] =
            Garment(sample.id, sample.category, "", initialAnchors, sample.verified).json().toString()
        values["time/" + sample.id] = now - index * 60000L
    }
    demoLooks().forEach { values["l/" + it.id] = it.json().toString() }
    demoRunNames.forEachIndexed { index, _ ->
        val id = demoRunId(index)
        write(id, read("walk.mp4"))
        values["run/$id"] = now - (index * 2 + 1) * DAY
        if (index == 0) values["seen/$id"] = setOf("2")
    }
    return values
}

class DemoStudio(private val context: Context, private val folder: File) : Studio {
    private val db = demoPrefs(context)
    private var seeded = false

    @Synchronized
    private fun seed() {
        if (seeded) return
        seeded = true
        if (db.getBoolean("seeded", false)) return
        folder.mkdirs()
        val edit = db.edit()
        demoSeed(System.currentTimeMillis(),
            { name -> context.assets.open("$DEMO_KEY/$name").use { it.readBytes() } },
            { name, bytes -> folder.resolve(name).writeBytes(bytes) },
        ).forEach { (key, value) ->
            when (value) {
                is Long -> edit.putLong(key, value)
                is Set<*> -> edit.putStringSet(key, value.filterIsInstance<String>().toSet())
                else -> edit.putString(key, value as String)
            }
        }
        edit.putBoolean("seeded", true).commit()
    }

    override fun listGarments(): List<Garment> {
        seed()
        return db.all.filterKeys { it.startsWith("g/") }.values
            .map { GarmentJson.parseGarment(JSONObject(it as String)) }
            .sortedByDescending { db.getLong("time/" + it.id, 0) }
    }

    override fun photo(id: String, original: Boolean): ByteArray {
        seed()
        return File(folder, id).readBytes()
    }

    override fun upload(bytes: ByteArray, mode: String): UploadResult {
        seed()
        val id = UUID.randomUUID().toString()
        File(folder, id).writeBytes(bytes)
        val item = update(Garment(id, "uncategorized", "", initialAnchors, false))
        return UploadResult(item, emptyList(), 0.0, null, null)
    }

    override fun update(item: Garment): Garment {
        val editor = db.edit().putString("g/" + item.id, item.json().toString())
        if (!db.contains("time/" + item.id)) editor.putLong("time/" + item.id, System.currentTimeMillis())
        check(editor.commit())
        return item
    }

    override fun deleteGarment(id: String) {
        check(db.edit().remove("g/$id").remove("time/$id").remove("name/$id").commit())
        File(folder, id).delete()
    }

    override fun erase(id: String, rect: JSONObject): Garment =
        error("Cutout editing requires Hosted processing. Demo images are fixed samples.")

    override fun looks(): List<Look> {
        seed()
        return db.all.filterKeys { it.startsWith("l/") }.values.map { parseLook(JSONObject(it as String)) }
    }

    override fun saveLook(look: Look): Look {
        val saved = if (look.id.isEmpty()) look.copy(id = UUID.randomUUID().toString()) else look
        check(db.edit().putString("l/" + saved.id, saved.json().toString()).commit())
        return saved
    }

    override fun deleteLook(id: String) {
        db.edit().remove("l/$id").apply()
    }

    override fun analyze(file: File): RunwayAnalysis {
        seed()
        val id = UUID.randomUUID().toString()
        file.copyTo(File(folder, id), overwrite = true)
        return demoAnalysis(id)
    }

    override fun result(id: String) = demoAnalysis(id)

    override fun video(id: String) = Uri.fromFile(File(folder, id))

    override fun deleteRunway(id: String) {
        File(folder, id).delete()
    }
}

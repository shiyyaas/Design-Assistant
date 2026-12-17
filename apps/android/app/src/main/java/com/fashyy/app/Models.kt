package com.fashyy.app

import org.json.JSONArray
import org.json.JSONObject

data class AnchorPoint(val x: Double, val y: Double)

data class GarmentAnchors(
    val shoulderLeft: AnchorPoint? = null,
    val shoulderRight: AnchorPoint? = null,
    val waistLeft: AnchorPoint? = null,
    val waistRight: AnchorPoint? = null,
    val hemLeft: AnchorPoint? = null,
    val hemRight: AnchorPoint? = null,
)

data class Garment(
    val id: String,
    val category: String,
    val texturePath: String,
    val anchors: GarmentAnchors?,
    val anchorsVerified: Boolean,
)

data class UploadResult(
    val garment: Garment,
    val flags: List<String>,
    val removedSkinFraction: Double,
    val suggestedCategory: String?,
    val suggestedConfidence: Double?,
)

data class RunwayEvent(
    val metric: String,
    val start: Double,
    val end: Double,
    val direction: String,
    val magnitude: Double,
    val confidence: Double,
)

data class RunwaySummary(
    val mean: Double,
    val spread: Double,
    val tightest: Double?,
)

data class RunwayAnalysis(
    val id: String?,
    val status: String,
    val mode: String?,
    val reason: String?,
    val message: String?,
    val frames: Int,
    val duration: Double,
    val validFraction: Double,
    val summary: Map<String, RunwaySummary>,
    val events: List<RunwayEvent>,
    val videoUrl: String?,
)

object GarmentJson {
    fun parseGarment(value: JSONObject): Garment =
        Garment(
            id = value.getString("id"),
            category = value.optString("category", "uncategorized"),
            texturePath = value.optString("texture_path", ""),
            anchors = value.optJSONObject("anchors")?.let(::parseAnchors),
            anchorsVerified = value.optBoolean("anchors_verified", false),
        )

    fun parseGarments(value: JSONArray): List<Garment> =
        (0 until value.length()).map { parseGarment(value.getJSONObject(it)) }

    fun parseAnchors(value: JSONObject): GarmentAnchors =
        GarmentAnchors(
            shoulderLeft = point(value, "shoulder_left"),
            shoulderRight = point(value, "shoulder_right"),
            waistLeft = point(value, "waist_left"),
            waistRight = point(value, "waist_right"),
            hemLeft = point(value, "hem_left"),
            hemRight = point(value, "hem_right"),
        )

    fun anchorsToJson(anchors: GarmentAnchors): JSONObject =
        JSONObject().apply {
            putPoint("shoulder_left", anchors.shoulderLeft)
            putPoint("shoulder_right", anchors.shoulderRight)
            putPoint("waist_left", anchors.waistLeft)
            putPoint("waist_right", anchors.waistRight)
            putPoint("hem_left", anchors.hemLeft)
            putPoint("hem_right", anchors.hemRight)
        }

    private fun point(value: JSONObject, name: String): AnchorPoint? =
        value.optJSONObject(name)?.let {
            AnchorPoint(it.getDouble("x"), it.getDouble("y"))
        }

    private fun JSONObject.putPoint(name: String, point: AnchorPoint?) {
        if (point != null) {
            put(name, JSONObject().put("x", point.x).put("y", point.y))
        }
    }
}

class ApiException(
    val statusCode: Int,
    val code: String?,
    message: String,
) : Exception(message)

object RunwayJson {
    fun parse(value: JSONObject): RunwayAnalysis =
        RunwayAnalysis(
            id = value.optString("id").takeIf { it.isNotBlank() },
            status = value.optString("status", "unknown"),
            mode = value.optString("mode").takeIf { it.isNotBlank() },
            reason = value.optString("reason").takeIf { it.isNotBlank() },
            message = value.optString("message").takeIf { it.isNotBlank() },
            frames = value.optInt("frames", 0),
            duration = value.optDouble("duration", 0.0),
            validFraction = value.optDouble("valid_fraction", 0.0),
            summary = parseSummary(value.optJSONObject("summary")),
            events = parseEvents(value.optJSONArray("events")),
            videoUrl = value.optString("video_url").takeIf { it.isNotBlank() },
        )

    private fun parseSummary(value: JSONObject?): Map<String, RunwaySummary> {
        if (value == null) {
            return emptyMap()
        }
        return value.keys().asSequence().mapNotNull { name ->
            val item = value.optJSONObject(name) ?: return@mapNotNull null
            name to RunwaySummary(
                mean = item.optDouble("mean", 0.0),
                spread = item.optDouble("spread", 0.0),
                tightest = if (item.has("tightest")) item.optDouble("tightest") else null,
            )
        }.toMap()
    }

    private fun parseEvents(value: JSONArray?): List<RunwayEvent> {
        if (value == null) {
            return emptyList()
        }
        return (0 until value.length()).map { index ->
            val item = value.getJSONObject(index)
            RunwayEvent(
                metric = item.optString("metric"),
                start = item.optDouble("start", 0.0),
                end = item.optDouble("end", 0.0),
                direction = item.optString("direction"),
                magnitude = item.optDouble("magnitude", 0.0),
                confidence = item.optDouble("confidence", 0.0),
            )
        }
    }
}

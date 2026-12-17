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

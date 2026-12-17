package com.fashyy.app

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {
    @Test
    fun parsesGarmentAndAnchors() {
        val garment = GarmentJson.parseGarment(
            JSONObject(
                """
                {
                  "id":"g1",
                  "category":"tops",
                  "texture_path":"/garments/g1/texture",
                  "anchors":{"shoulder_left":{"x":0.25,"y":0.5}},
                  "anchors_verified":true
                }
                """.trimIndent(),
            ),
        )

        assertEquals("g1", garment.id)
        assertEquals(0.25, garment.anchors?.shoulderLeft?.x ?: 0.0, 0.0001)
        assertEquals(0.5, garment.anchors?.shoulderLeft?.y ?: 0.0, 0.0001)
        assertNull(garment.anchors?.waistLeft)
        assertTrue(garment.anchorsVerified)
    }

    @Test
    fun writesOnlyPresentAnchors() {
        val json = GarmentJson.anchorsToJson(
            GarmentAnchors(
                shoulderLeft = AnchorPoint(0.1, 0.2),
                hemRight = AnchorPoint(0.9, 0.8),
            ),
        )

        assertTrue(json.has("shoulder_left"))
        assertTrue(json.has("hem_right"))
        assertFalse(json.has("waist_left"))
        assertEquals(0.9, json.getJSONObject("hem_right").getDouble("x"), 0.0001)
    }

    @Test
    fun parsesGarmentList() {
        val list = GarmentJson.parseGarments(
            JSONArray(
                """
                [
                  {"id":"a","category":"tops","texture_path":"/a","anchors":null,"anchors_verified":false},
                  {"id":"b","category":"bottoms","texture_path":"/b","anchors":null,"anchors_verified":false}
                ]
                """.trimIndent(),
            ),
        )

        assertEquals(listOf("a", "b"), list.map { it.id })
    }

    @Test
    fun parsesRunwayEventsAndSummary() {
        val result = RunwayJson.parse(
            JSONObject(
                """
                {
                  "id":"r1",
                  "status":"ok",
                  "mode":"self",
                  "frames":90,
                  "duration":3.0,
                  "valid_fraction":0.9,
                  "video_url":"/runway/r1/video",
                  "summary":{"lean":{"mean":0.02,"spread":0.01}},
                  "events":[{"metric":"lean","start":1.2,"end":1.8,"direction":"above","magnitude":0.08,"confidence":0.7}]
                }
                """.trimIndent(),
            ),
        )

        assertEquals("r1", result.id)
        assertEquals("ok", result.status)
        assertEquals(0.9, result.validFraction, 0.0001)
        assertEquals("/runway/r1/video", result.videoUrl)
        assertEquals(1, result.events.size)
        assertEquals("lean", result.events.first().metric)
        assertEquals(0.7, result.events.first().confidence, 0.0001)
        assertEquals(0.02, result.summary["lean"]?.mean ?: 0.0, 0.0001)
    }

    @Test
    fun parsesRunwayAbstention() {
        val result = RunwayJson.parse(
            JSONObject(
                """
                {
                  "status":"abstained",
                  "reason":"insufficient_visibility",
                  "message":"Record the whole body.",
                  "frames":60,
                  "duration":2.0,
                  "valid_fraction":0.2
                }
                """.trimIndent(),
            ),
        )

        assertEquals("abstained", result.status)
        assertEquals("insufficient_visibility", result.reason)
        assertEquals("Record the whole body.", result.message)
        assertTrue(result.events.isEmpty())
    }
}

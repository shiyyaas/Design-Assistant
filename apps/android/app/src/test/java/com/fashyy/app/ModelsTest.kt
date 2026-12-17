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
}

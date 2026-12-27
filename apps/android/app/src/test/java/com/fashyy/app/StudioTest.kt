package com.fashyy.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StudioTest {
    @Test
    fun hostedAddressRequiresHttpsAndRejectsEmbeddedCredentials() {
        assertEquals("https://studio.example/api", validateServer(" https://studio.example/api/ "))
        for (address in listOf("http://localhost", "https://name@host", "https://host?query", "https://host/#part")) {
            assertTrue(runCatching { validateServer(address) }.isFailure)
        }
    }

    @Test
    fun savedLookPreservesUnavailablePiecesAndPinnedPositions() {
        val look = Look("a", "Casting", listOf(
            Piece("deleted", "top", true, JSONObject().put("x", 0.25)),
            Piece("live", "bottom")
        ))
        val restored = parseLook(look.json())
        assertEquals(look.items, restored.items)
        assertEquals(0.25, restored.items.first().position!!.getDouble("x"), 0.0)
    }
}

package com.fashyy.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DemoTest {
    @Test
    fun demoCollectionCoversEverySampleAndOneRepairLook() {
        assertEquals(9, demoSamples.size)
        assertEquals(9, demoSamples.map { it.id }.toSet().size)
        assertEquals(listOf("blazer"), demoSamples.filter { !it.verified }.map { it.id })

        val looks = demoLooks()
        assertEquals(4, looks.size)
        assertTrue(looks.first().items.first().pinned)
        assertTrue(looks.any { look -> look.items.any { piece -> demoSamples.none { it.id == piece.id } } })
    }

    @Test
    fun demoAnalysisIsAReviewableSample() {
        val run = demoAnalysis("demo-1")
        assertEquals("ok", run.status)
        assertTrue(run.frames > 0 && run.duration > 0)
        assertTrue(run.validFraction in 0.0..1.0)
        assertTrue(run.summary.isNotEmpty())
        assertTrue(run.events.size >= 3)
        run.events.forEach {
            assertTrue(it.start < it.end)
            assertTrue(it.magnitude in 0.0..1.0)
            assertTrue(it.confidence in 0.0..1.0)
        }
    }

    @Test
    fun demoDataIsStoredApartFromLocalAndHostedData() {
        assertEquals("demo", datasetKey(DEMO_MODE, ""))
        assertEquals("local", datasetKey("Local", ""))
        val hosted = datasetKey("Hosted", "https://studio.example/api")
        assertEquals(64, hosted.length)
        assertEquals(hosted, datasetKey("Hosted", "https://studio.example/api"))
        assertTrue(hosted != "demo" && hosted != "local")
    }

    @Test
    fun leavingDemoRestoresTheModeThatWasActiveBefore() {
        assertEquals("Hosted", demoPrevious("Hosted", null))
        assertEquals("Local", demoPrevious(DEMO_MODE, "Local"))
        assertNull(demoPrevious(null, null))
    }

    @Test
    fun demoSeedWritesOneCatalogueThreeSessionsAndTheirFiles() {
        val written = mutableMapOf<String, ByteArray>()
        val read = mutableSetOf<String>()
        val values = demoSeed(1_700_000_000_000L, { name -> read += name; name.toByteArray() },
            { name, bytes -> written[name] = bytes })

        assertEquals(9, values.keys.count { it.startsWith("g/") })
        assertEquals(9, values.keys.count { it.startsWith("time/") })
        assertEquals(demoLooks().size, values.keys.count { it.startsWith("l/") })
        assertEquals(demoRunNames.size, values.keys.count { it.startsWith("run/") })
        assertEquals(1, values.keys.count { it.startsWith("seen/") })

        val runs = demoRunNames.indices.map { demoRunId(it) }
        assertEquals(demoSamples.map { it.id }.toSet() + runs, written.keys)
        assertEquals(demoSamples.map { it.id + ".webp" }.toSet() + "walk.mp4", read)
        assertEquals(setOf("2"), values["seen/" + demoRunId(0)])
        val times = runs.map { values["run/$it"] as Long }
        assertEquals(times.sortedDescending(), times)
    }

    @Test
    fun demoRunsAreNamedAndDistinct() {
        assertEquals(demoRunNames.size, demoRunNames.toSet().size)
        assertEquals("demo-1", demoRunId(0))
        assertEquals("demo-" + demoRunNames.size, demoRunId(demoRunNames.size - 1))
    }
}

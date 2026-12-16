package com.fashyy.m0

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory

class GarmentRepository(private val context: Context) {
    private val entries = listOf(
        "garment_a.png" to "Garment A · teal tee",
        "garment_b.png" to "Garment B · striped tee",
    )
    private val loaded = mutableListOf<Pair<String, Bitmap>>()

    val count: Int
        get() = loaded.size

    @Synchronized
    fun load() {
        if (loaded.isNotEmpty()) return
        entries.forEach { (asset, label) ->
            context.assets.open(asset).use { stream ->
                BitmapFactory.decodeStream(stream)?.let { loaded.add(label to it) }
            }
        }
    }

    fun bitmap(index: Int): Bitmap = loaded[index.mod(loaded.size)].second

    fun name(index: Int): String = loaded[index.mod(loaded.size)].first

    @Synchronized
    fun close() {
        loaded.forEach { (_, bitmap) -> bitmap.recycle() }
        loaded.clear()
    }
}

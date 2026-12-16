package com.fashyy.m0

import android.graphics.Bitmap
import android.graphics.Color
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark

data class MeshGeometry(
    val positions: FloatArray,
    val texCoords: FloatArray,
    val alphas: FloatArray,
    val indices: ShortArray,
)

data class MeshFrame(
    val frameId: Long,
    val captureNs: Long,
    val poseMs: Double,
    val segMs: Double,
    val warpMs: Double,
    val drawMs: Double,
    val presentNs: Long,
    val poseOk: Boolean,
    val maskOk: Boolean,
    val analysisW: Int,
    val analysisH: Int,
    val delegate: String,
    val garmentName: String,
    val geometry: MeshGeometry?,
)

object MeshBuilder {
    const val COLS = 20
    const val ROWS = 28

    val GARMENT_ANCHORS = listOf(
        Point2(0.34f, 0.14f),
        Point2(0.66f, 0.14f),
        Point2(0.36f, 0.52f),
        Point2(0.64f, 0.52f),
        Point2(0.34f, 0.86f),
        Point2(0.66f, 0.86f),
    )

    fun personAnchors(landmarks: List<NormalizedLandmark>): List<Point2>? {
        fun visible(index: Int): Float =
            landmarks.getOrNull(index)?.visibility()?.orElse(1f) ?: 0f

        if (landmarks.size <= 24) return null
        if (visible(11) < 0.3f || visible(12) < 0.3f) return null
        if (visible(23) < 0.3f || visible(24) < 0.3f) return null

        val leftShoulder = landmarks[11]
        val rightShoulder = landmarks[12]
        val leftHip = landmarks[23]
        val rightHip = landmarks[24]
        val hemLeft = Point2(
            leftHip.x() + (leftHip.x() - leftShoulder.x()) * 0.35f,
            leftHip.y() + (leftHip.y() - leftShoulder.y()) * 0.35f,
        )
        val hemRight = Point2(
            rightHip.x() + (rightHip.x() - rightShoulder.x()) * 0.35f,
            rightHip.y() + (rightHip.y() - rightShoulder.y()) * 0.35f,
        )
        return listOf(
            Point2(leftShoulder.x(), leftShoulder.y()),
            Point2(rightShoulder.x(), rightShoulder.y()),
            Point2(leftHip.x(), leftHip.y()),
            Point2(rightHip.x(), rightHip.y()),
            hemLeft,
            hemRight,
        )
    }

    fun build(
        person: List<Point2>,
        garment: Bitmap,
        mask: ByteArray?,
        maskW: Int,
        maskH: Int,
        mirrorX: Boolean,
    ): MeshGeometry? {
        if (person.size != GARMENT_ANCHORS.size) return null
        val tps = runCatching { Tps(GARMENT_ANCHORS, person) }.getOrNull() ?: return null
        val vertices = (COLS + 1) * (ROWS + 1)
        val positions = FloatArray(vertices * 2)
        val texCoords = FloatArray(vertices * 2)
        val alphas = FloatArray(vertices)
        val indices = ShortArray(COLS * ROWS * 6)

        var vertex = 0
        for (row in 0..ROWS) {
            val v = row / ROWS.toFloat()
            for (col in 0..COLS) {
                val u = col / COLS.toFloat()
                val mapped = tps.map(Point2(u, v))
                val mx = mapped.x.coerceIn(-0.5f, 1.5f)
                val my = mapped.y.coerceIn(-0.5f, 1.5f)
                val x = if (mirrorX) 1f - mx else mx

                positions[vertex * 2] = x
                positions[vertex * 2 + 1] = my
                texCoords[vertex * 2] = u
                texCoords[vertex * 2 + 1] = v

                var alpha = garmentAlpha(garment, u, v)
                if (mask != null && maskW > 0 && maskH > 0) {
                    val px = (mx * maskW).toInt().coerceIn(0, maskW - 1)
                    val py = (my * maskH).toInt().coerceIn(0, maskH - 1)
                    if ((mask[py * maskW + px].toInt() and 0xFF) != 4) alpha = 0f
                }
                alphas[vertex] = alpha
                vertex++
            }
        }

        var index = 0
        for (row in 0 until ROWS) {
            for (col in 0 until COLS) {
                val a = row * (COLS + 1) + col
                val b = a + 1
                val c = a + COLS + 1
                val d = c + 1
                indices[index++] = a.toShort()
                indices[index++] = b.toShort()
                indices[index++] = c.toShort()
                indices[index++] = b.toShort()
                indices[index++] = d.toShort()
                indices[index++] = c.toShort()
            }
        }
        return MeshGeometry(positions, texCoords, alphas, indices)
    }

    private fun garmentAlpha(bitmap: Bitmap, u: Float, v: Float): Float {
        val x = (u * (bitmap.width - 1)).toInt().coerceIn(0, bitmap.width - 1)
        val y = (v * (bitmap.height - 1)).toInt().coerceIn(0, bitmap.height - 1)
        return Color.alpha(bitmap.getPixel(x, y)) / 255f
    }
}

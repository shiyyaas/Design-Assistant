package com.fashyy.m0

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Log
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.framework.image.ByteBufferExtractor
import com.google.mediapipe.framework.image.MPImage
import java.io.File
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong
import kotlin.math.roundToInt

class MirrorAnalyzer(
    private val context: Context,
    private val onFrame: (MeshFrame) -> Unit,
) : ImageAnalysis.Analyzer {
    private val started = AtomicBoolean(false)
    private val generation = AtomicLong(0)
    private val lifecycleLock = Any()
    private val frameIds = AtomicLong(0)
    private val stats = StatsTracker()
    private val trace = TraceLogger()
    private val smoother = AnchorSmoother()

    @Volatile
    private var models: Models? = null

    @Volatile
    private var garment: Bitmap? = null

    @Volatile
    private var garmentName: String = "garment_a"

    @Volatile
    private var mirrorX: Boolean = true

    @Volatile
    var error: String? = null
        private set

    fun start() {
        if (!started.compareAndSet(false, true)) return
        val myGeneration = generation.incrementAndGet()
        error = null
        var created: Models? = null
        try {
            val built = ModelFactory.create(context)
            created = built
            synchronized(lifecycleLock) {
                if (!started.get() || generation.get() != myGeneration) {
                    closeModels(built)
                    return
                }
                models = built
                stats.reset()
                stats.setDelegate(built.delegate)
                created = null
                trace.start(context, DeviceInfo.capture(context))
            }
        } catch (failure: Throwable) {
            error = failure.message ?: failure.javaClass.simpleName
            Log.e(TAG, "model start failed", failure)
            synchronized(lifecycleLock) {
                closeModels(created)
                if (generation.get() == myGeneration) {
                    closeModels(models)
                    models = null
                    started.set(false)
                    trace.stop()
                }
            }
        }
    }

    fun stop() {
        generation.incrementAndGet()
        synchronized(lifecycleLock) {
            started.set(false)
            closeModels(models)
            models = null
            trace.stop()
        }
    }

    private fun closeModels(target: Models?) {
        runCatching { target?.pose?.close() }
        runCatching { target?.segmentation?.close() }
    }

    fun setGarment(bitmap: Bitmap, name: String) {
        garment = bitmap
        garmentName = name
    }

    fun setMirrorX(frontCamera: Boolean) {
        mirrorX = frontCamera
    }

    fun stats(): StatsSnapshot = stats.snapshot()

    fun traceFile(): File? = trace.currentFile

    fun onPresented(frame: MeshFrame) {
        stats.record(frame)
        trace.log(frame)
    }

    override fun analyze(image: ImageProxy) {
        if (!started.get()) {
            image.close()
            return
        }
        val active = models ?: run {
            image.close()
            return
        }
        val frameId = frameIds.incrementAndGet()
        val captureNs = image.imageInfo.timestamp.takeIf { it > 0L } ?: System.nanoTime()

        var source: Bitmap? = null
        var scaled: Bitmap? = null
        var poseImage: MPImage? = null
        var segImage: MPImage? = null
        try {
            source = toBitmap(image)
            val rotation = image.imageInfo.rotationDegrees
            if (rotation != 0) {
                val rotated = rotate(source, rotation)
                if (rotated !== source) {
                    source.recycle()
                    source = rotated
                }
            }

            val analysisW = minOf(500, source.width)
            val analysisH = (source.height * analysisW / source.width.toFloat())
                .roundToInt()
                .coerceAtLeast(2)
            scaled = Bitmap.createScaledBitmap(source, analysisW, analysisH, true)

            val poseStart = System.nanoTime()
            poseImage = BitmapImageBuilder(scaled).build()
            val poseResult = active.pose.detect(poseImage)
            val poseMs = elapsedMs(poseStart)

            val segStart = System.nanoTime()
            segImage = BitmapImageBuilder(scaled).build()
            val segResult = active.segmentation.segment(segImage)
            val segMs = elapsedMs(segStart)

            val landmarks = poseResult.landmarks().firstOrNull()
            val person = landmarks?.let { MeshBuilder.personAnchors(it) }
            val smoothed = smoother.smooth(person)

            var mask: ByteArray? = null
            var maskW = 0
            var maskH = 0
            segResult.categoryMask().orElse(null)?.let { category ->
                try {
                    maskW = category.width
                    maskH = category.height
                    val buffer = ByteBufferExtractor.extract(category)
                    buffer.rewind()
                    val bytes = ByteArray(maskW * maskH)
                    buffer.get(bytes)
                    mask = bytes
                } finally {
                    category.close()
                }
            }

            val warpStart = System.nanoTime()
            val currentGarment = garment
            val geometry = if (smoothed != null && currentGarment != null) {
                MeshBuilder.build(
                    smoothed,
                    currentGarment,
                    mask,
                    maskW,
                    maskH,
                    mirrorX = mirrorX,
                )
            } else {
                null
            }
            val warpMs = elapsedMs(warpStart)

            onFrame(
                MeshFrame(
                    frameId = frameId,
                    captureNs = captureNs,
                    poseMs = poseMs,
                    segMs = segMs,
                    warpMs = warpMs,
                    drawMs = 0.0,
                    presentNs = 0L,
                    poseOk = smoothed != null,
                    maskOk = mask != null,
                    analysisW = analysisW,
                    analysisH = analysisH,
                    delegate = active.delegate,
                    garmentName = garmentName,
                    geometry = geometry,
                ),
            )
        } catch (failure: Throwable) {
            Log.e(TAG, "analysis failed for frame $frameId", failure)
        } finally {
            runCatching { poseImage?.close() }
            runCatching { segImage?.close() }
            if (scaled !== source) scaled?.recycle()
            source?.recycle()
            image.close()
        }
    }

    private fun toBitmap(image: ImageProxy): Bitmap {
        val plane = image.planes[0]
        val buffer = plane.buffer
        val width = image.width
        val height = image.height
        val rowStride = plane.rowStride
        val pixelStride = plane.pixelStride
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)

        if (rowStride == width * pixelStride) {
            buffer.rewind()
            bitmap.copyPixelsFromBuffer(buffer)
            return bitmap
        }

        val row = ByteArray(rowStride)
        val pixels = IntArray(width * height)
        buffer.rewind()
        for (y in 0 until height) {
            val count = minOf(rowStride, buffer.remaining())
            if (count <= 0) break
            buffer.get(row, 0, count)
            var source = 0
            for (x in 0 until width) {
                val r = row[source].toInt() and 0xFF
                val g = row[source + 1].toInt() and 0xFF
                val b = row[source + 2].toInt() and 0xFF
                val a = row[source + 3].toInt() and 0xFF
                pixels[y * width + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
                source += pixelStride
            }
        }
        bitmap.setPixels(pixels, 0, width, 0, 0, width, height)
        return bitmap
    }

    private fun rotate(bitmap: Bitmap, degrees: Int): Bitmap {
        val matrix = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun elapsedMs(startNs: Long): Double = (System.nanoTime() - startNs) / 1_000_000.0

    private companion object {
        const val TAG = "M0Analyzer"
    }
}

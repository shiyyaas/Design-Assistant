package com.fashyy.m0

import android.content.Context
import android.util.Log
import android.util.Size
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import java.util.concurrent.Executors

class CameraController(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val analyzer: ImageAnalysis.Analyzer,
) {
    private val executor = Executors.newSingleThreadExecutor()
    private var provider: ProcessCameraProvider? = null
    private var previewView: PreviewView? = null
    private var closed = false

    @Volatile
    var isFront: Boolean = true
        private set

    var onLensChanged: ((Boolean) -> Unit)? = null

    fun start(previewView: PreviewView) {
        if (closed) return
        this.previewView = previewView
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener(
            {
                try {
                    val cameraProvider = future.get()
                    if (!closed) {
                        provider = cameraProvider
                        bind()
                    }
                } catch (failure: Throwable) {
                    Log.e(TAG, "camera provider failed", failure)
                }
            },
            ContextCompat.getMainExecutor(context),
        )
    }

    fun switchLens() {
        if (closed) return
        isFront = !isFront
        onLensChanged?.invoke(isFront)
        bind()
    }

    private fun bind() {
        val cameraProvider = provider ?: return
        val preview = previewView ?: return
        try {
            val previewResolution = ResolutionSelector.Builder()
                .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                .build()
            val previewUseCase = Preview.Builder()
                .setResolutionSelector(previewResolution)
                .build()
                .also {
                    it.setSurfaceProvider(preview.surfaceProvider)
                }
            val resolution = ResolutionSelector.Builder()
                .setResolutionStrategy(
                    ResolutionStrategy(
                        Size(640, 480),
                        ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER,
                    ),
                )
                .build()
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .setResolutionSelector(resolution)
                .build()
            analysis.setAnalyzer(executor, analyzer)

            val selector = CameraSelector.Builder()
                .requireLensFacing(
                    if (isFront) CameraSelector.LENS_FACING_FRONT
                    else CameraSelector.LENS_FACING_BACK,
                )
                .build()
            cameraProvider.unbindAll()
            cameraProvider.bindToLifecycle(
                lifecycleOwner,
                selector,
                previewUseCase,
                analysis,
            )
        } catch (failure: Throwable) {
            Log.e(TAG, "camera bind failed", failure)
        }
    }

    fun close() {
        closed = true
        provider?.unbindAll()
        provider = null
        previewView = null
        executor.shutdown()
    }

    private companion object {
        const val TAG = "M0Camera"
    }
}

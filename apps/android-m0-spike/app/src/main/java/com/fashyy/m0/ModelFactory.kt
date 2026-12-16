package com.fashyy.m0

import android.content.Context
import android.util.Log
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.core.Delegate
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.imagesegmenter.ImageSegmenter
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker

data class Models(
    val pose: PoseLandmarker,
    val segmentation: ImageSegmenter,
    val delegate: String,
)

object ModelFactory {
    private const val TAG = "M0Models"
    private const val POSE_MODEL = "models/pose_landmarker_lite.task"
    private const val SEG_MODEL = "models/selfie_multiclass_256x256.tflite"

    fun create(context: Context): Models {
        return try {
            create(context, Delegate.GPU, "GPU")
        } catch (failure: Throwable) {
            Log.w(TAG, "GPU delegate failed; falling back to CPU", failure)
            create(context, Delegate.CPU, "CPU")
        }
    }

    private fun create(context: Context, delegate: Delegate, label: String): Models {
        var pose: PoseLandmarker? = null
        var segmentation: ImageSegmenter? = null
        try {
            pose = PoseLandmarker.createFromOptions(
                context,
                PoseLandmarker.PoseLandmarkerOptions.builder()
                    .setBaseOptions(
                        BaseOptions.builder()
                            .setModelAssetPath(POSE_MODEL)
                            .setDelegate(delegate)
                            .build(),
                    )
                    .setRunningMode(RunningMode.IMAGE)
                    .setNumPoses(1)
                    .setMinPoseDetectionConfidence(0.5f)
                    .setMinPosePresenceConfidence(0.5f)
                    .setMinTrackingConfidence(0.5f)
                    .build(),
            )
            segmentation = ImageSegmenter.createFromOptions(
                context,
                ImageSegmenter.ImageSegmenterOptions.builder()
                    .setBaseOptions(
                        BaseOptions.builder()
                            .setModelAssetPath(SEG_MODEL)
                            .setDelegate(delegate)
                            .build(),
                    )
                    .setRunningMode(RunningMode.IMAGE)
                    .setOutputCategoryMask(true)
                    .setOutputConfidenceMasks(false)
                    .build(),
            )
            return Models(pose, segmentation, label)
        } catch (failure: Throwable) {
            runCatching { pose?.close() }
            runCatching { segmentation?.close() }
            throw failure
        }
    }
}

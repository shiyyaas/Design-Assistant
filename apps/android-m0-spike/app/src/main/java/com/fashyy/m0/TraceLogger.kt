package com.fashyy.m0

import android.content.Context
import java.io.BufferedWriter
import java.io.File
import java.io.FileWriter
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class TraceLogger {
    @Volatile
    private var writer: BufferedWriter? = null

    @Volatile
    private var file: File? = null

    @Volatile
    private var executor: ExecutorService? = null

    val currentFile: File?
        get() = file

    @Synchronized
    fun start(context: Context, device: DeviceInfo): File {
        stop()
        val directory = context.getExternalFilesDir("traces") ?: File(context.filesDir, "traces")
        directory.mkdirs()
        val stamp = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.US).format(Date())
        val safeModel = device.model.replace(Regex("[^A-Za-z0-9._-]"), "_")
        val output = File(directory, "m0-$safeModel-$stamp.csv")
        val out = BufferedWriter(FileWriter(output, true))
        out.write(
            "frame_id,capture_t_ns,pose_t_ms,seg_t_ms,warp_t_ms,draw_t_ms," +
                "present_t_ns,age_ms,pose_ok,mask_ok,delegate,garment\n",
        )
        out.flush()
        writer = out
        file = output
        executor = Executors.newSingleThreadExecutor { runnable ->
            Thread(runnable, "m0-trace").apply { isDaemon = true }
        }
        return output
    }

    fun log(frame: MeshFrame) {
        val exec = executor ?: return
        runCatching {
            exec.execute {
                writer?.write(format(frame))
                writer?.flush()
            }
        }
    }

    @Synchronized
    fun stop(): File? {
        val exec = executor
        executor = null
        val result = file
        if (exec == null) {
            runCatching { writer?.close() }
            writer = null
        } else {
            runCatching {
                exec.execute {
                    runCatching { writer?.close() }
                    writer = null
                }
            }
            exec.shutdown()
            runCatching { exec.awaitTermination(500, TimeUnit.MILLISECONDS) }
        }
        return result
    }

    private fun format(frame: MeshFrame): String {
        val ageMs = ((frame.presentNs - frame.captureNs) / 1_000_000L).coerceAtLeast(0L)
        return String.format(
            Locale.US,
            "%d,%d,%.2f,%.2f,%.2f,%.2f,%d,%d,%s,%s,%s,%s\n",
            frame.frameId,
            frame.captureNs,
            frame.poseMs,
            frame.segMs,
            frame.warpMs,
            frame.drawMs,
            frame.presentNs,
            ageMs,
            frame.poseOk,
            frame.maskOk,
            frame.delegate,
            frame.garmentName,
        )
    }
}

package com.fashyy.m0

import kotlin.math.ceil

data class StatsSnapshot(
    val frames: Long = 0,
    val fps: Double = 0.0,
    val p50AgeMs: Long = 0,
    val p95AgeMs: Long = 0,
    val maxHoldMs: Long = 0,
    val delegate: String = "?",
    val analysisW: Int = 0,
    val analysisH: Int = 0,
    val poseOk: Boolean = false,
    val maskOk: Boolean = false,
)

class StatsTracker {
    private val ages = ArrayDeque<Long>()
    private val presentTimes = ArrayDeque<Long>()
    private var frames = 0L
    private var lastPresentNs = 0L
    private var maxHoldMs = 0L
    private var delegate = "?"
    private var analysisW = 0
    private var analysisH = 0
    private var poseOk = false
    private var maskOk = false

    @Synchronized
    fun setDelegate(name: String) {
        delegate = name
    }

    @Synchronized
    fun reset() {
        ages.clear()
        presentTimes.clear()
        frames = 0L
        lastPresentNs = 0L
        maxHoldMs = 0L
        analysisW = 0
        analysisH = 0
        poseOk = false
        maskOk = false
    }

    @Synchronized
    fun record(frame: MeshFrame) {
        frames++
        analysisW = frame.analysisW
        analysisH = frame.analysisH
        poseOk = frame.poseOk
        maskOk = frame.maskOk

        val age = ((frame.presentNs - frame.captureNs) / 1_000_000L).coerceAtLeast(0L)
        ages.addLast(age)
        while (ages.size > 120) ages.removeFirst()

        presentTimes.addLast(frame.presentNs)
        while (presentTimes.size > 60) presentTimes.removeFirst()

        if (lastPresentNs != 0L) {
            val gap = ((frame.presentNs - lastPresentNs) / 1_000_000L).coerceAtLeast(0L)
            if (gap > maxHoldMs) maxHoldMs = gap
        }
        lastPresentNs = frame.presentNs
    }

    @Synchronized
    fun snapshot(): StatsSnapshot {
        val sorted = ages.sorted()
        val fps = if (presentTimes.size >= 2) {
            val span = presentTimes.last() - presentTimes.first()
            if (span > 0) (presentTimes.size - 1) * 1_000_000_000.0 / span else 0.0
        } else {
            0.0
        }
        return StatsSnapshot(
            frames = frames,
            fps = fps,
            p50AgeMs = percentile(sorted, 0.50),
            p95AgeMs = percentile(sorted, 0.95),
            maxHoldMs = maxHoldMs,
            delegate = delegate,
            analysisW = analysisW,
            analysisH = analysisH,
            poseOk = poseOk,
            maskOk = maskOk,
        )
    }

    private fun percentile(sorted: List<Long>, fraction: Double): Long {
        if (sorted.isEmpty()) return 0
        val index = (ceil(fraction * sorted.size).toInt() - 1).coerceIn(0, sorted.size - 1)
        return sorted[index]
    }
}

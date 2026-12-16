package com.fashyy.m0

/** Exponential smoothing over the six person-space anchors. */
class AnchorSmoother(private val alpha: Float = 0.55f) {
    private var previous: List<Point2>? = null

    fun smooth(current: List<Point2>?): List<Point2>? {
        if (current == null) {
            previous = null
            return null
        }
        val last = previous
        val next = if (last == null || last.size != current.size) {
            current
        } else {
            current.mapIndexed { index, point ->
                val old = last[index]
                Point2(
                    old.x + alpha * (point.x - old.x),
                    old.y + alpha * (point.y - old.y),
                )
            }
        }
        previous = next
        return next
    }
}

package com.fashyy.m0

import kotlin.math.abs
import kotlin.math.ln

data class Point2(val x: Float, val y: Float)

/**
 * Thin-plate spline in two dimensions. Six control points are enough for the
 * garment anchor contract; the affine terms handle the global fit.
 */
class Tps(private val source: List<Point2>, private val target: List<Point2>) {
    private val count = source.size
    private val weightsX: DoubleArray
    private val weightsY: DoubleArray
    private val affineX: DoubleArray
    private val affineY: DoubleArray

    init {
        require(count == target.size && count >= 3) { "TPS needs matching control points" }
        val size = count + 3
        val matrix = Array(size) { DoubleArray(size) }
        val bx = DoubleArray(size)
        val by = DoubleArray(size)

        for (i in 0 until count) {
            for (j in 0 until count) {
                matrix[i][j] = if (i == j) 1e-6 else kernel(source[i], source[j])
            }
            matrix[i][count] = 1.0
            matrix[i][count + 1] = source[i].x.toDouble()
            matrix[i][count + 2] = source[i].y.toDouble()
            matrix[count][i] = 1.0
            matrix[count + 1][i] = source[i].x.toDouble()
            matrix[count + 2][i] = source[i].y.toDouble()
            bx[i] = target[i].x.toDouble()
            by[i] = target[i].y.toDouble()
        }

        val solvedX = solve(matrix, bx) ?: error("TPS is singular")
        val solvedY = solve(matrix, by) ?: error("TPS is singular")
        weightsX = solvedX.copyOfRange(0, count)
        weightsY = solvedY.copyOfRange(0, count)
        affineX = solvedX.copyOfRange(count, size)
        affineY = solvedY.copyOfRange(count, size)
    }

    fun map(point: Point2): Point2 {
        var x = affineX[0] + affineX[1] * point.x + affineX[2] * point.y
        var y = affineY[0] + affineY[1] * point.x + affineY[2] * point.y
        for (i in 0 until count) {
            val weight = kernel(point, source[i])
            x += weightsX[i] * weight
            y += weightsY[i] * weight
        }
        return Point2(x.toFloat(), y.toFloat())
    }

    private fun kernel(a: Point2, b: Point2): Double {
        val dx = a.x - b.x
        val dy = a.y - b.y
        val r2 = dx * dx + dy * dy
        return if (r2 < 1e-12) 0.0 else 0.5 * r2 * ln(r2)
    }

    private fun solve(matrix: Array<DoubleArray>, rhs: DoubleArray): DoubleArray? {
        val size = rhs.size
        val a = Array(size) { matrix[it].copyOf() }
        val b = rhs.copyOf()
        for (column in 0 until size) {
            var pivot = column
            for (row in column + 1 until size) {
                if (abs(a[row][column]) > abs(a[pivot][column])) pivot = row
            }
            if (abs(a[pivot][column]) < 1e-12) return null
            if (pivot != column) {
                val row = a[pivot]
                a[pivot] = a[column]
                a[column] = row
                val value = b[pivot]
                b[pivot] = b[column]
                b[column] = value
            }
            val divisor = a[column][column]
            for (j in column until size) a[column][j] /= divisor
            b[column] /= divisor
            for (row in 0 until size) {
                if (row == column) continue
                val factor = a[row][column]
                if (factor == 0.0) continue
                for (j in column until size) a[row][j] -= factor * a[column][j]
                b[row] -= factor * b[column]
            }
        }
        return b
    }
}

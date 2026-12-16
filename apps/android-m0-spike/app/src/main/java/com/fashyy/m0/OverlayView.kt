package com.fashyy.m0

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.opengl.GLSurfaceView

class OverlayView(context: Context) : GLSurfaceView(context) {
    private val renderer = OverlayRenderer()

    @Volatile
    var onFramePresented: ((MeshFrame) -> Unit)? = null

    init {
        setEGLContextClientVersion(3)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        setZOrderMediaOverlay(true)
        holder.setFormat(PixelFormat.TRANSLUCENT)
        preserveEGLContextOnPause = true
        renderer.onPresented = { frame -> onFramePresented?.invoke(frame) }
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    fun submit(frame: MeshFrame) {
        renderer.submit(frame)
    }

    fun setGarment(bitmap: Bitmap) {
        renderer.setGarment(bitmap)
    }
}

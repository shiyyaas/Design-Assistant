package com.fashyy.m0

import android.graphics.Bitmap
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.util.Log
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.max

class OverlayRenderer : GLSurfaceView.Renderer {
    private val pending = AtomicReference<MeshFrame?>(null)
    private var viewport = Viewport(1, 1)
    private var program = 0
    private var positionHandle = 0
    private var texCoordHandle = 0
    private var alphaHandle = 0
    private var textureHandle = 0
    private var viewportHandle = 0
    private var analysisHandle = 0
    private var scaleHandle = 0
    private var offsetHandle = 0
    private var textureId = 0
    private var vao = 0

    @Volatile
    private var garment: Bitmap? = null

    @Volatile
    private var garmentDirty = false

    var onPresented: ((MeshFrame) -> Unit)? = null

    fun submit(frame: MeshFrame) {
        pending.set(frame)
    }

    fun setGarment(bitmap: Bitmap) {
        garment = bitmap
        garmentDirty = true
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glClearColor(0f, 0f, 0f, 0f)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        program = buildProgram(VERTEX_SHADER, FRAGMENT_SHADER)
        positionHandle = GLES30.glGetAttribLocation(program, "aPosition")
        texCoordHandle = GLES30.glGetAttribLocation(program, "aTexCoord")
        alphaHandle = GLES30.glGetAttribLocation(program, "aAlpha")
        textureHandle = GLES30.glGetUniformLocation(program, "uTexture")
        viewportHandle = GLES30.glGetUniformLocation(program, "uViewport")
        analysisHandle = GLES30.glGetUniformLocation(program, "uAnalysis")
        scaleHandle = GLES30.glGetUniformLocation(program, "uScale")
        offsetHandle = GLES30.glGetUniformLocation(program, "uOffset")
        val vaos = IntArray(1)
        GLES30.glGenVertexArrays(1, vaos, 0)
        vao = vaos[0]
        uploadGarment()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewport = Viewport(max(1, width), max(1, height))
        GLES30.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT)
        if (garmentDirty) uploadGarment()

        val frame = pending.getAndSet(null) ?: return
        val start = System.nanoTime()
        val geometry = frame.geometry
        if (geometry != null && textureId != 0) {
            draw(geometry, frame.analysisW, frame.analysisH)
        }
        GLES30.glFinish()
        val presentNs = System.nanoTime()
        val drawMs = (presentNs - start) / 1_000_000.0
        onPresented?.invoke(frame.copy(drawMs = drawMs, presentNs = presentNs))
    }

    private fun draw(geometry: MeshGeometry, analysisW: Int, analysisH: Int) {
        GLES30.glUseProgram(program)

        val scale = max(
            viewport.width / analysisW.toFloat(),
            viewport.height / analysisH.toFloat(),
        )
        val offsetX = (viewport.width - analysisW * scale) / 2f
        val offsetY = (viewport.height - analysisH * scale) / 2f
        GLES30.glUniform2f(viewportHandle, viewport.width.toFloat(), viewport.height.toFloat())
        GLES30.glUniform2f(analysisHandle, analysisW.toFloat(), analysisH.toFloat())
        GLES30.glUniform1f(scaleHandle, scale)
        GLES30.glUniform2f(offsetHandle, offsetX, offsetY)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
        GLES30.glUniform1i(textureHandle, 0)

        val positions = floatBuffer(geometry.positions)
        val texCoords = floatBuffer(geometry.texCoords)
        val alphas = floatBuffer(geometry.alphas)
        val indices = shortBuffer(geometry.indices)

        GLES30.glBindVertexArray(vao)
        GLES30.glEnableVertexAttribArray(positionHandle)
        GLES30.glVertexAttribPointer(positionHandle, 2, GLES30.GL_FLOAT, false, 0, positions)
        GLES30.glEnableVertexAttribArray(texCoordHandle)
        GLES30.glVertexAttribPointer(texCoordHandle, 2, GLES30.GL_FLOAT, false, 0, texCoords)
        GLES30.glEnableVertexAttribArray(alphaHandle)
        GLES30.glVertexAttribPointer(alphaHandle, 1, GLES30.GL_FLOAT, false, 0, alphas)

        GLES30.glDrawElements(
            GLES30.GL_TRIANGLES,
            geometry.indices.size,
            GLES30.GL_UNSIGNED_SHORT,
            indices,
        )

        GLES30.glDisableVertexAttribArray(positionHandle)
        GLES30.glDisableVertexAttribArray(texCoordHandle)
        GLES30.glDisableVertexAttribArray(alphaHandle)
        GLES30.glBindVertexArray(0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
    }

    private fun uploadGarment() {
        garmentDirty = false
        val bitmap = garment ?: return
        try {
            if (textureId != 0) GLES30.glDeleteTextures(1, intArrayOf(textureId), 0)
            val ids = IntArray(1)
            GLES30.glGenTextures(1, ids, 0)
            textureId = ids[0]
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textureId)
            GLES30.glTexParameteri(
                GLES30.GL_TEXTURE_2D,
                GLES30.GL_TEXTURE_MIN_FILTER,
                GLES30.GL_LINEAR,
            )
            GLES30.glTexParameteri(
                GLES30.GL_TEXTURE_2D,
                GLES30.GL_TEXTURE_MAG_FILTER,
                GLES30.GL_LINEAR,
            )
            GLES30.glTexParameteri(
                GLES30.GL_TEXTURE_2D,
                GLES30.GL_TEXTURE_WRAP_S,
                GLES30.GL_CLAMP_TO_EDGE,
            )
            GLES30.glTexParameteri(
                GLES30.GL_TEXTURE_2D,
                GLES30.GL_TEXTURE_WRAP_T,
                GLES30.GL_CLAMP_TO_EDGE,
            )
            GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bitmap, 0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        } catch (failure: Throwable) {
            Log.e(TAG, "texture upload failed", failure)
        }
    }

    private fun buildProgram(vertexSource: String, fragmentSource: String): Int {
        val vertex = compile(GLES30.GL_VERTEX_SHADER, vertexSource)
        val fragment = compile(GLES30.GL_FRAGMENT_SHADER, fragmentSource)
        val id = GLES30.glCreateProgram()
        GLES30.glAttachShader(id, vertex)
        GLES30.glAttachShader(id, fragment)
        GLES30.glLinkProgram(id)
        val status = IntArray(1)
        GLES30.glGetProgramiv(id, GLES30.GL_LINK_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(TAG, "link failed: ${GLES30.glGetProgramInfoLog(id)}")
        }
        GLES30.glDeleteShader(vertex)
        GLES30.glDeleteShader(fragment)
        return id
    }

    private fun compile(type: Int, source: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, source)
        GLES30.glCompileShader(shader)
        val status = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(TAG, "compile failed: ${GLES30.glGetShaderInfoLog(shader)}")
        }
        return shader
    }

    private fun floatBuffer(values: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(values.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .put(values)
            .also { it.position(0) }

    private fun shortBuffer(values: ShortArray): ShortBuffer =
        ByteBuffer.allocateDirect(values.size * 2)
            .order(ByteOrder.nativeOrder())
            .asShortBuffer()
            .put(values)
            .also { it.position(0) }

    private companion object {
        const val TAG = "M0Overlay"

        val VERTEX_SHADER = """#version 300 es
            uniform vec2 uViewport;
            uniform vec2 uAnalysis;
            uniform float uScale;
            uniform vec2 uOffset;
            in vec2 aPosition;
            in vec2 aTexCoord;
            in float aAlpha;
            out vec2 vTexCoord;
            out float vAlpha;
            void main() {
                vec2 screen = aPosition * uAnalysis * uScale + uOffset;
                vec2 ndc = vec2(
                    screen.x / uViewport.x * 2.0 - 1.0,
                    1.0 - screen.y / uViewport.y * 2.0
                );
                gl_Position = vec4(ndc, 0.0, 1.0);
                vTexCoord = aTexCoord;
                vAlpha = aAlpha;
            }
        """.trimIndent()

        val FRAGMENT_SHADER = """#version 300 es
            precision mediump float;
            uniform sampler2D uTexture;
            in vec2 vTexCoord;
            in float vAlpha;
            out vec4 outColor;
            void main() {
                vec4 color = texture(uTexture, vTexCoord);
                outColor = vec4(color.rgb, color.a * vAlpha);
            }
        """.trimIndent()
    }
}

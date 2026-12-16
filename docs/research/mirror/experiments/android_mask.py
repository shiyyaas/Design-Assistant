"""Offscreen OpenGL ES smoke test. Synthetic labels, no camera or device required."""
import ctypes as c
from OpenGL import EGL as e, GL as g
from OpenGL.GL.shaders import compileShader, compileProgram

display = e.eglGetDisplay(e.EGL_DEFAULT_DISPLAY)
assert e.eglInitialize(display, None, None)
attrs = (e.EGLint * 13)(e.EGL_SURFACE_TYPE, e.EGL_PBUFFER_BIT,
    e.EGL_RENDERABLE_TYPE, 0x40, e.EGL_RED_SIZE, 8, e.EGL_GREEN_SIZE, 8,
    e.EGL_BLUE_SIZE, 8, e.EGL_ALPHA_SIZE, 8, e.EGL_NONE)
configs, count = (e.EGLConfig * 1)(), e.EGLint()
assert e.eglChooseConfig(display, attrs, configs, 1, count) and count.value
w, h = 7, 3
size = (e.EGLint * 5)(e.EGL_WIDTH, w, e.EGL_HEIGHT, h, e.EGL_NONE)
surface = e.eglCreatePbufferSurface(display, configs[0], size)
version = (e.EGLint * 3)(e.EGL_CONTEXT_CLIENT_VERSION, 3, e.EGL_NONE)
ctx = e.eglCreateContext(display, configs[0], e.EGL_NO_CONTEXT, version)
assert e.eglMakeCurrent(display, surface, surface, ctx)
print(g.glGetString(g.GL_VERSION), g.glGetString(g.GL_RENDERER))
assert b'OpenGL ES 3' in g.glGetString(g.GL_VERSION)
program = compileProgram(compileShader("""#version 300 es
void main(){
    vec2 p=vec2((gl_VertexID<<1)&2, gl_VertexID&2);
    gl_Position=vec4(2.0*p-1.0,0.0,1.0);
}""", g.GL_VERTEX_SHADER), compileShader("""#version 300 es
precision highp float;
uniform highp usampler2D labels;
out vec4 colour;
void main(){
    uint label=texelFetch(labels,ivec2(gl_FragCoord.xy),0).r;
    colour=label==4u ? vec4(1,0,0,1) : vec4(0,0,1,1);
}""", g.GL_FRAGMENT_SHADER))
g.glUseProgram(program)
g.glViewport(0, 0, w, h)
g.glBindTexture(g.GL_TEXTURE_2D, g.glGenTextures(1))
for param in (g.GL_TEXTURE_MIN_FILTER, g.GL_TEXTURE_MAG_FILTER):
    g.glTexParameteri(g.GL_TEXTURE_2D, param, g.GL_NEAREST)
# Row zero at the GL origin. Padding keeps even the incorrect alignment test in bounds.
data = bytes([0,1,2,3,4,5,0, 4,2,4,1,5,3,4, 1,4,2,4,3,4,5] + [0]*3)
for alignment in (4, 1):
    g.glPixelStorei(g.GL_UNPACK_ALIGNMENT, alignment)
    g.glTexImage2D(g.GL_TEXTURE_2D, 0, g.GL_R8UI, w, h, 0,
                   g.GL_RED_INTEGER, g.GL_UNSIGNED_BYTE, data)
    g.glDrawArrays(g.GL_TRIANGLES, 0, 3)
    pixels = (c.c_ubyte*(4*w*h))()
    g.glReadPixels(0, 0, w, h, g.GL_RGBA, g.GL_UNSIGNED_BYTE, pixels)
    errors = sum(tuple(pixels[4*i:4*i+4]) != ((255,0,0,255) if label==4
                 else (0,0,255,255)) for i,label in enumerate(data[:w*h]))
    print('unpack alignment', alignment, 'errors', errors)
    assert errors > 0 if alignment == 4 else errors == 0
e.eglMakeCurrent(display, e.EGL_NO_SURFACE, e.EGL_NO_SURFACE, e.EGL_NO_CONTEXT)
e.eglDestroyContext(display, ctx)
e.eglDestroySurface(display, surface)
e.eglTerminate(display)

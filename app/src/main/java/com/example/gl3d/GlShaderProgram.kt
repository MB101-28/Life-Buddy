package com.example.gl3d

import android.opengl.GLES20
import android.util.Log

/**
 * Compact ES 2.0 stylized Blinn-Phong + warm hemisphere ambient + soft rim highlight shader.
 */
class GlShaderProgram {

    private var programId: Int = 0

    private var aPositionLoc: Int = -1
    private var aNormalLoc: Int = -1
    private var uMvpMatrixLoc: Int = -1
    private var uModelMatrixLoc: Int = -1
    private var uNormalMatrixLoc: Int = -1
    private var uBaseColorLoc: Int = -1
    private var uEmissiveLoc: Int = -1
    private var uHighlightLoc: Int = -1
    private var uAlphaLoc: Int = -1
    private var uCameraPosLoc: Int = -1

    fun compile() {
        val vs = loadShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = loadShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        programId = GLES20.glCreateProgram().also { prog ->
            GLES20.glAttachShader(prog, vs)
            GLES20.glAttachShader(prog, fs)
            GLES20.glLinkProgram(prog)
            val linkStatus = IntArray(1)
            GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, linkStatus, 0)
            if (linkStatus[0] == 0) {
                Log.e("GlShaderProgram", "Link failed: ${GLES20.glGetProgramInfoLog(prog)}")
            }
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)

        aPositionLoc = GLES20.glGetAttribLocation(programId, "aPosition")
        aNormalLoc = GLES20.glGetAttribLocation(programId, "aNormal")
        uMvpMatrixLoc = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uModelMatrixLoc = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uNormalMatrixLoc = GLES20.glGetUniformLocation(programId, "uNormalMatrix")
        uBaseColorLoc = GLES20.glGetUniformLocation(programId, "uBaseColor")
        uEmissiveLoc = GLES20.glGetUniformLocation(programId, "uEmissive")
        uHighlightLoc = GLES20.glGetUniformLocation(programId, "uHighlight")
        uAlphaLoc = GLES20.glGetUniformLocation(programId, "uAlpha")
        uCameraPosLoc = GLES20.glGetUniformLocation(programId, "uCameraPos")
    }

    fun use(camX: Float, camY: Float, camZ: Float) {
        if (programId == 0) return
        GLES20.glUseProgram(programId)
        GLES20.glUniform3f(uCameraPosLoc, camX, camY, camZ)
    }

    fun drawPart(
        mesh: GlMesh,
        mvpMatrix: FloatArray,
        modelMatrix: FloatArray,
        normalMatrix: FloatArray,
        argb: Long,
        emissive: Float,
        highlight: Float,
        alpha: Float
    ) {
        if (programId == 0) return

        val r = ((argb ushr 16) and 0xFFL) / 255f
        val g = ((argb ushr 8) and 0xFFL) / 255f
        val b = (argb and 0xFFL) / 255f

        GLES20.glUniformMatrix4fv(uMvpMatrixLoc, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModelMatrixLoc, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uNormalMatrixLoc, 1, false, normalMatrix, 0)
        GLES20.glUniform3f(uBaseColorLoc, r, g, b)
        GLES20.glUniform1f(uEmissiveLoc, emissive)
        GLES20.glUniform1f(uHighlightLoc, highlight)
        GLES20.glUniform1f(uAlphaLoc, alpha)

        val vb = mesh.vertexBuffer
        vb.position(0)
        GLES20.glEnableVertexAttribArray(aPositionLoc)
        GLES20.glVertexAttribPointer(aPositionLoc, 3, GLES20.GL_FLOAT, false, GlMesh.STRIDE_BYTES, vb)

        vb.position(3)
        GLES20.glEnableVertexAttribArray(aNormalLoc)
        GLES20.glVertexAttribPointer(aNormalLoc, 3, GLES20.GL_FLOAT, false, GlMesh.STRIDE_BYTES, vb)

        mesh.indexBuffer.position(0)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.indexCount, GLES20.GL_UNSIGNED_SHORT, mesh.indexBuffer)
    }

    private fun loadShader(type: Int, code: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, code)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e("GlShaderProgram", "Shader compile error: ${GLES20.glGetShaderInfoLog(shader)}")
        }
        return shader
    }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 uMvpMatrix;
            uniform mat4 uModelMatrix;
            uniform mat4 uNormalMatrix;
            attribute vec3 aPosition;
            attribute vec3 aNormal;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vWorldNormal = normalize((uNormalMatrix * vec4(aNormal, 0.0)).xyz);
                gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec3 uBaseColor;
            uniform float uEmissive;
            uniform float uHighlight;
            uniform float uAlpha;
            uniform vec3 uCameraPos;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            void main() {
                vec3 n = normalize(vWorldNormal);
                vec3 v = normalize(uCameraPos - vWorldPos);
                vec3 keyDir = normalize(vec3(0.48, 0.85, 0.52));
                vec3 fillDir = normalize(vec3(-0.65, 0.35, -0.42));

                float keyDiff = max(dot(n, keyDir), 0.0);
                float fillDiff = max(dot(n, fillDir), 0.0) * 0.32;
                float hemi = n.y * 0.5 + 0.5;
                vec3 ambient = mix(vec3(0.46, 0.43, 0.50), vec3(0.74, 0.72, 0.70), hemi);

                vec3 h = normalize(keyDir + v);
                float spec = pow(max(dot(n, h), 0.0), 26.0) * 0.22;

                float fresnel = pow(1.0 - max(dot(n, v), 0.0), 2.5);
                vec3 rim = vec3(1.0, 0.92, 0.58) * (fresnel * uHighlight * 0.85);

                vec3 lit = uBaseColor * (ambient * 0.78 + keyDiff * 0.65 + fillDiff) + vec3(spec) + uBaseColor * uEmissive + rim;
                gl_FragColor = vec4(clamp(lit, 0.0, 1.0), uAlpha);
            }
        """
    }
}

package com.example.gl3d

import android.opengl.GLES20
import android.util.Log

/**
 * ES 2.0 PBR-lite studio shader supporting:
 * - Dual key + cool fill + sky/ground hemisphere bounce lighting
 * - Blinn-Phong + Fresnel rim + metallic reflectance
 * - Procedural material patterns (1=plush fur/knit, 2=wood grain, 3=crystal prism, 4=ceramic glaze, 5=soft radial contact shadow)
 * - Floor height ambient occlusion + optional 2D texture
 */
class GlShaderProgram {

    private var programId: Int = 0

    private var aPositionLoc: Int = -1
    private var aNormalLoc: Int = -1
    private var aTexCoordLoc: Int = -1
    private var uMvpMatrixLoc: Int = -1
    private var uModelMatrixLoc: Int = -1
    private var uNormalMatrixLoc: Int = -1
    private var uBaseColorLoc: Int = -1
    private var uEmissiveLoc: Int = -1
    private var uHighlightLoc: Int = -1
    private var uAlphaLoc: Int = -1
    private var uCameraPosLoc: Int = -1
    private var uRoughnessLoc: Int = -1
    private var uMetallicLoc: Int = -1
    private var uPatternModeLoc: Int = -1
    private var uHasTextureLoc: Int = -1
    private var uTextureLoc: Int = -1
    private var uTimeSecLoc: Int = -1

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
        aTexCoordLoc = GLES20.glGetAttribLocation(programId, "aTexCoord")
        uMvpMatrixLoc = GLES20.glGetUniformLocation(programId, "uMvpMatrix")
        uModelMatrixLoc = GLES20.glGetUniformLocation(programId, "uModelMatrix")
        uNormalMatrixLoc = GLES20.glGetUniformLocation(programId, "uNormalMatrix")
        uBaseColorLoc = GLES20.glGetUniformLocation(programId, "uBaseColor")
        uEmissiveLoc = GLES20.glGetUniformLocation(programId, "uEmissive")
        uHighlightLoc = GLES20.glGetUniformLocation(programId, "uHighlight")
        uAlphaLoc = GLES20.glGetUniformLocation(programId, "uAlpha")
        uCameraPosLoc = GLES20.glGetUniformLocation(programId, "uCameraPos")
        uRoughnessLoc = GLES20.glGetUniformLocation(programId, "uRoughness")
        uMetallicLoc = GLES20.glGetUniformLocation(programId, "uMetallic")
        uPatternModeLoc = GLES20.glGetUniformLocation(programId, "uPatternMode")
        uHasTextureLoc = GLES20.glGetUniformLocation(programId, "uHasTexture")
        uTextureLoc = GLES20.glGetUniformLocation(programId, "uTexture")
        uTimeSecLoc = GLES20.glGetUniformLocation(programId, "uTimeSec")
    }

    fun use(camX: Float, camY: Float, camZ: Float, timeSec: Float = 0f) {
        if (programId == 0) return
        GLES20.glUseProgram(programId)
        GLES20.glUniform3f(uCameraPosLoc, camX, camY, camZ)
        GLES20.glUniform1f(uTimeSecLoc, timeSec)
    }

    fun drawPart(
        mesh: GlMesh,
        mvpMatrix: FloatArray,
        modelMatrix: FloatArray,
        normalMatrix: FloatArray,
        argb: Long,
        emissive: Float,
        highlight: Float,
        alpha: Float,
        roughness: Float = 0.55f,
        metallic: Float = 0f,
        patternMode: Int = 0,
        hasTexture: Boolean = false,
        textureId: Int = 0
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
        GLES20.glUniform1f(uRoughnessLoc, roughness)
        GLES20.glUniform1f(uMetallicLoc, metallic)
        GLES20.glUniform1i(uPatternModeLoc, patternMode)

        val bindTex = hasTexture && textureId != 0
        GLES20.glUniform1i(uHasTextureLoc, if (bindTex) 1 else 0)
        if (bindTex) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
            GLES20.glUniform1i(uTextureLoc, 0)
        }

        val vb = mesh.vertexBuffer
        vb.position(0)
        GLES20.glEnableVertexAttribArray(aPositionLoc)
        GLES20.glVertexAttribPointer(aPositionLoc, 3, GLES20.GL_FLOAT, false, GlMesh.STRIDE_BYTES, vb)

        vb.position(3)
        GLES20.glEnableVertexAttribArray(aNormalLoc)
        GLES20.glVertexAttribPointer(aNormalLoc, 3, GLES20.GL_FLOAT, false, GlMesh.STRIDE_BYTES, vb)

        if (aTexCoordLoc >= 0) {
            vb.position(6)
            GLES20.glEnableVertexAttribArray(aTexCoordLoc)
            GLES20.glVertexAttribPointer(aTexCoordLoc, 2, GLES20.GL_FLOAT, false, GlMesh.STRIDE_BYTES, vb)
        }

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
            attribute vec2 aTexCoord;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec2 vTexCoord;
            void main() {
                vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vWorldNormal = normalize((uNormalMatrix * vec4(aNormal, 0.0)).xyz);
                vTexCoord = aTexCoord;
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
            uniform float uRoughness;
            uniform float uMetallic;
            uniform int uPatternMode;
            uniform int uHasTexture;
            uniform sampler2D uTexture;
            uniform float uTimeSec;
            varying vec3 vWorldPos;
            varying vec3 vWorldNormal;
            varying vec2 vTexCoord;
            void main() {
                // Pattern mode 5: soft radial contact shadow disc with natural studio falloff
                if (uPatternMode == 5) {
                    float d = clamp(length(vTexCoord - vec2(0.5, 0.5)) * 2.0, 0.0, 1.0);
                    float core = pow(1.0 - d, 1.9);
                    float penumbra = smoothstep(1.0, 0.15, d) * 0.45;
                    float falloff = clamp(core * 0.72 + penumbra * 0.28, 0.0, 1.0);
                    gl_FragColor = vec4(uBaseColor * 0.35, uAlpha * falloff);
                    return;
                }

                vec3 n = normalize(vWorldNormal);
                vec3 v = normalize(uCameraPos - vWorldPos);
                vec3 keyDir = normalize(vec3(0.46, 0.86, 0.54));
                vec3 fillDir = normalize(vec3(-0.68, 0.36, -0.38));
                vec3 backRimDir = normalize(vec3(-0.22, 0.65, -0.72));

                vec3 surfaceColor = uBaseColor;
                if (uHasTexture > 0) {
                    vec3 texRgb = texture2D(uTexture, vTexCoord).rgb;
                    surfaceColor = texRgb * mix(vec3(1.0), uBaseColor, 0.42);
                }

                float sheenBoost = 0.0;
                float glazeBoost = 0.0;
                if (uPatternMode == 1) {
                    // Plush fur & cozy knit micro-weave with soft velvet grazing sheen
                    float weave = sin(vWorldPos.x * 46.0) * sin(vWorldPos.y * 46.0) * sin(vWorldPos.z * 46.0);
                    float tuft = sin(vWorldPos.x * 19.0 + vWorldPos.z * 23.0);
                    surfaceColor *= (0.95 + 0.045 * weave + 0.025 * tuft);
                    sheenBoost = pow(1.0 - max(dot(n, v), 0.0), 1.9) * 0.20;
                } else if (uPatternMode == 2) {
                    // Warm hand-finished oak wood grain
                    float rings = sin((vWorldPos.x * 18.0 + sin(vWorldPos.y * 5.2 + vWorldPos.z * 3.1) * 1.6) * 2.2);
                    float fine = sin(vWorldPos.z * 42.0 + vWorldPos.x * 12.0) * 0.35;
                    surfaceColor *= (0.91 + 0.075 * rings + 0.025 * fine);
                } else if (uPatternMode == 3) {
                    // Starry crystal & shimmer prism iridescence
                    float glint = pow(max(sin(vWorldPos.x * 24.0 + uTimeSec * 2.2) * cos(vWorldPos.y * 24.0 - uTimeSec * 1.7), 0.0), 4.0);
                    vec3 prism = 0.5 + 0.5 * cos(vec3(0.0, 2.1, 4.2) + vWorldPos.y * 4.0 + dot(n, v) * 3.0);
                    surfaceColor = mix(surfaceColor, prism, 0.22) + vec3(0.26, 0.24, 0.32) * glint;
                } else if (uPatternMode == 4) {
                    // Satin ceramic / painted clay glaze
                    float band = sin(vWorldPos.y * 14.0) * 0.025;
                    surfaceColor *= (0.98 + band);
                    glazeBoost = pow(max(dot(n, normalize(keyDir + v)), 0.0), 64.0) * 0.22;
                }

                float keyDiff = max(dot(n, keyDir), 0.0);
                float fillDiff = max(dot(n, fillDir), 0.0) * 0.38;
                float rimDiff = max(dot(n, backRimDir), 0.0) * 0.22;
                float hemi = n.y * 0.5 + 0.5;
                vec3 ambient = mix(vec3(0.46, 0.43, 0.52), vec3(0.80, 0.77, 0.74), hemi);

                // Subtle height-based floor ambient occlusion for grounded realism
                float floorAo = mix(0.86, 1.0, clamp(vWorldPos.y * 1.35 + 0.12, 0.0, 1.0));
                if (uEmissive > 0.08) floorAo = 1.0;

                vec3 h = normalize(keyDir + v);
                float safeRough = clamp(uRoughness, 0.06, 1.0);
                float shininess = mix(96.0, 12.0, safeRough);
                float specStrength = mix(0.58, 0.10, safeRough) + uMetallic * 0.44;
                float specFactor = pow(max(dot(n, h), 0.0), shininess) * specStrength + glazeBoost;
                vec3 specColor = mix(vec3(1.0, 0.98, 0.95), surfaceColor, uMetallic);

                float fresnel = pow(1.0 - max(dot(n, v), 0.0), 2.5);
                vec3 metalEnv = mix(vec3(0.86, 0.91, 0.99), vec3(1.0, 0.92, 0.80), hemi) * (fresnel * uMetallic * 0.58);
                vec3 studioRim = vec3(0.95, 0.96, 1.0) * (fresnel * 0.12);
                vec3 highlightRim = vec3(1.0, 0.92, 0.58) * (fresnel * uHighlight * 0.85) + surfaceColor * sheenBoost;

                vec3 lit = surfaceColor * ((ambient * 0.78 * floorAo) + keyDiff * 0.68 + fillDiff + rimDiff) +
                    specColor * specFactor +
                    surfaceColor * uEmissive +
                    metalEnv +
                    studioRim +
                    highlightRim;
                gl_FragColor = vec4(clamp(lit, 0.0, 1.0), uAlpha);
            }
        """
    }
}

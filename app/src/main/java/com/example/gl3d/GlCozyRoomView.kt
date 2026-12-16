package com.example.gl3d

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.opengl.GLUtils
import android.opengl.Matrix
import android.view.TextureView
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.model.AiGenerated3dProp
import com.example.model.Mascot3dMaterialFinish
import com.example.model.Mascot3dQualityTier
import com.example.model.MascotConfig
import com.example.model.MascotMood
import com.example.model.PlacedRoomItem
import com.example.performance.BitmapMemoryHelper
import com.example.performance.PerformanceRuntime
import com.example.ui.theme.LucideIcons
import java.io.File
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

data class GlSceneSnapshot(
    val mascot: MascotConfig = MascotConfig(),
    val mascotMood: MascotMood = MascotMood.CHEERFUL,
    val wallpaperId: String = "CREAM_PASTEL",
    val placedItems: List<PlacedRoomItem> = emptyList(),
    val selectedInstanceId: String? = null,
    val roomOnlyMascotFocus: Boolean = false,
    val qualityTier: Mascot3dQualityTier = Mascot3dQualityTier.ULTRA_HD_CLOUD,
    val materialFinish: Mascot3dMaterialFinish = Mascot3dMaterialFinish.PLUSH_FUR,
    val aiProp: AiGenerated3dProp? = null
)

private class GlCozySceneRenderer {

    private val sceneRef = AtomicReference(GlSceneSnapshot())
    private val shader = GlShaderProgram()
    private var hdMeshes: Map<GlPrimitive, GlMesh> = emptyMap()
    private var aiTextureId: Int = 0
    private var loadedTexturePath: String = ""
    private var cachedWallpaperId: String? = null
    private var cachedShellParts: List<GlPart> = emptyList()
    private var lastPlacedItemsRef: List<PlacedRoomItem>? = null
    private var cachedSortedItems: List<PlacedRoomItem> = emptyList()

    // Camera orbit parameters (radians)
    @Volatile var targetYaw = 0.72f
    @Volatile var targetPitch = 0.56f
    @Volatile var cameraDistance = 6.2f

    private var currentYaw = 0.72f
    private var currentPitch = 0.56f
    private var petBounceAmplitude = 0f
    private var lastFrameNanos = System.nanoTime()
    private var animTimeSec = 0f

    // Pre-allocated matrices (zero per-frame allocations)
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val invVpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val itemMatrix = FloatArray(16)
    private val normalMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val tempInvert = FloatArray(16)
    private val snapshotInvVp = FloatArray(16)

    fun updateScene(snapshot: GlSceneSnapshot) {
        sceneRef.set(snapshot)
    }

    fun triggerPetBounce(strong: Boolean = false) {
        petBounceAmplitude = if (strong) 1.0f else 0.75f
    }

    fun resetCamera(mascotOnly: Boolean) {
        targetYaw = if (mascotOnly) 0.18f else 0.72f
        targetPitch = if (mascotOnly) 0.32f else 0.56f
        cameraDistance = if (mascotOnly) 3.1f else 6.2f
    }

    fun copyLatestInvVpMatrix(): FloatArray {
        val copy = FloatArray(16)
        synchronized(snapshotInvVp) {
            System.arraycopy(snapshotInvVp, 0, copy, 0, 16)
        }
        return copy
    }

    fun onSurfaceCreated() {
        GLES20.glClearColor(0f, 0f, 0f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        shader.compile()
        hdMeshes = GlMeshLibrary.createAll(highDetail = PerformanceRuntime.currentProfile.useHighDetail3d)
        aiTextureId = 0
        loadedTexturePath = ""
        cachedWallpaperId = null
        cachedShellParts = emptyList()
        lastPlacedItemsRef = null
        cachedSortedItems = emptyList()
        lastFrameNanos = System.nanoTime()
    }

    fun onSurfaceChanged(width: Int, height: Int) {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, safeW, safeH)
        val aspect = safeW.toFloat() / safeH.toFloat()
        GlMath.perspectiveM(projMatrix, 42f, aspect, 0.3f, 35f)
    }

    fun onDrawFrame() {
        val nowNanos = System.nanoTime()
        val dt = ((nowNanos - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNanos = nowNanos
        animTimeSec += dt

        val damp = 1f - exp(-10f * dt)
        currentYaw += (targetYaw - currentYaw) * damp
        currentPitch += (targetPitch - currentPitch) * damp
        if (petBounceAmplitude > 0.001f) {
            petBounceAmplitude *= exp(-3.4f * dt)
        } else {
            petBounceAmplitude = 0f
        }

        val scene = sceneRef.get()
        val focusY = if (scene.roomOnlyMascotFocus) 0.58f else 0.45f
        val dist = if (scene.roomOnlyMascotFocus) 3.1f else cameraDistance

        val horiz = dist * cos(currentPitch)
        val camX = sin(currentYaw) * horiz
        val camY = focusY + dist * sin(currentPitch)
        val camZ = cos(currentYaw) * horiz

        GlMath.lookAtM(viewMatrix, camX, camY, camZ, 0f, focusY, 0f, 0f, 1f, 0f)
        GlMath.multiplyMM(vpMatrix, projMatrix, viewMatrix)
        if (GlMath.invertM(invVpMatrix, vpMatrix)) {
            synchronized(snapshotInvVp) {
                System.arraycopy(invVpMatrix, 0, snapshotInvVp, 0, 16)
            }
        }

        val skyHex = scene.mascot.habitat.skyTopHex
        val sr = ((skyHex ushr 16) and 0xFFL) / 255f
        val sg = ((skyHex ushr 8) and 0xFFL) / 255f
        val sb = (skyHex and 0xFFL) / 255f
        GLES20.glClearColor(sr, sg, sb, 1f)
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        shader.use(camX, camY, camZ, animTimeSec)

        // Load AI prop texture whenever present (no connection gating)
        val desiredTexPath = if (scene.roomOnlyMascotFocus) scene.aiProp?.texturePath.orEmpty() else ""
        if (desiredTexPath != loadedTexturePath) {
            deleteAiTexture()
            loadedTexturePath = desiredTexPath
            if (desiredTexPath.isNotBlank()) {
                aiTextureId = loadGlTextureFromFile(desiredTexPath)
            }
        }

        val useHighDetail = PerformanceRuntime.currentProfile.useHighDetail3d
        if (!scene.roomOnlyMascotFocus) {
            // 1. Sculpted Room Shell (cached per wallpaperId to avoid per-frame allocations)
            if (cachedWallpaperId != scene.wallpaperId) {
                cachedWallpaperId = scene.wallpaperId
                cachedShellParts = GlCozyModels.buildRoomShellParts(scene.wallpaperId)
            }
            drawParts(cachedShellParts, hdMeshes, parentX = 0f, parentY = 0f, parentZ = 0f, highlight = 0f)

            // 2. Furniture Items with soft contact shadows
            if (lastPlacedItemsRef !== scene.placedItems) {
                lastPlacedItemsRef = scene.placedItems
                cachedSortedItems = scene.placedItems.sortedBy { it.zOrder }
            }
            for (item in cachedSortedItems) {
                val (wx, wz) = GlMath.fractionToWorldXZ(item.xFraction, item.yFraction)
                val isSelected = item.instanceId == scene.selectedInstanceId
                val liftY = if (isSelected) 0.045f + 0.025f * sin(animTimeSec * 4.5f) else 0f
                val pulseGlow = if (isSelected) (0.68f + 0.32f * sin(animTimeSec * 4.8f)) else 0f
                val parts = GlCozyModels.buildFurnitureParts(item.itemId, item.flipped, animTimeSec)
                drawParts(
                    parts = parts,
                    meshMap = hdMeshes,
                    parentX = wx,
                    parentY = liftY,
                    parentZ = wz,
                    highlight = pulseGlow
                )
            }
        } else {
            // Production-quality sculpted studio turntable pedestal
            drawParts(
                parts = GlCozyModels.buildMascotHdPedestalParts(
                    finish = scene.materialFinish,
                    hasTexture = aiTextureId != 0,
                    habitat = scene.mascot.habitat,
                    timeSec = animTimeSec
                ),
                meshMap = hdMeshes,
                parentX = 0f,
                parentY = 0f,
                parentZ = 0f,
                highlight = 0f
            )
        }

        // 3. Always render sculpted 3D Mascot (Adaptive Lite detail on 1GB devices) + Pet Pal + Soft Shadow
        val mascotBounce = kotlin.math.abs(sin((1f - petBounceAmplitude) * Math.PI.toFloat() * 2.2f)) * petBounceAmplitude
        val bounce01 = mascotBounce.coerceIn(0f, 1f)
        val mascotParts = GlCozyModels.buildMascotHdParts(
            config = scene.mascot,
            mood = scene.mascotMood,
            petBounce01 = bounce01,
            timeSec = animTimeSec,
            finish = scene.materialFinish,
            aiProp = if (scene.roomOnlyMascotFocus) scene.aiProp else null,
            ultraDetailed = useHighDetail
        )
        drawParts(
            parts = mascotParts,
            meshMap = hdMeshes,
            parentX = 0f,
            parentY = 0f,
            parentZ = if (scene.roomOnlyMascotFocus) 0f else 0.12f,
            highlight = 0f
        )
    }

    fun onReleaseResources() {
        deleteAiTexture()
        loadedTexturePath = ""
        cachedWallpaperId = null
        cachedShellParts = emptyList()
        lastPlacedItemsRef = null
        cachedSortedItems = emptyList()
    }

    private fun deleteAiTexture() {
        if (aiTextureId != 0) {
            val arr = intArrayOf(aiTextureId)
            GLES20.glDeleteTextures(1, arr, 0)
            aiTextureId = 0
        }
    }

    private fun loadGlTextureFromFile(path: String): Int {
        val file = File(path)
        if (!file.exists()) return 0
        var bmp: Bitmap? = null
        return try {
            val maxDim = PerformanceRuntime.currentProfile.maxMascotTextureDimPx
            bmp = BitmapMemoryHelper.decodeSampledBitmapFromFile(
                filePath = file.absolutePath,
                maxDimPx = maxDim,
                preferRgb565 = false
            ) ?: return 0
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            val texId = ids[0]
            if (texId == 0) return 0
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            texId
        } catch (_: Exception) {
            0
        } finally {
            if (bmp != null && !bmp.isRecycled) {
                runCatching { bmp.recycle() }
            }
        }
    }

    private fun drawParts(
        parts: List<GlPart>,
        meshMap: Map<GlPrimitive, GlMesh>,
        parentX: Float,
        parentY: Float,
        parentZ: Float,
        highlight: Float
    ) {
        for (part in parts) {
            val mesh = meshMap[part.primitive] ?: continue
            Matrix.setIdentityM(itemMatrix, 0)
            Matrix.translateM(itemMatrix, 0, parentX + part.tx, parentY + part.ty, parentZ + part.tz)
            if (part.ry != 0f) Matrix.rotateM(itemMatrix, 0, part.ry, 0f, 1f, 0f)
            if (part.rx != 0f) Matrix.rotateM(itemMatrix, 0, part.rx, 1f, 0f, 0f)
            if (part.rz != 0f) Matrix.rotateM(itemMatrix, 0, part.rz, 0f, 0f, 1f)
            Matrix.scaleM(itemMatrix, 0, part.sx, part.sy, part.sz)

            System.arraycopy(itemMatrix, 0, modelMatrix, 0, 16)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
            if (Matrix.invertM(tempInvert, 0, modelMatrix, 0)) {
                Matrix.transposeM(normalMatrix, 0, tempInvert, 0)
            } else {
                Matrix.setIdentityM(normalMatrix, 0)
            }

            shader.drawPart(
                mesh = mesh,
                mvpMatrix = mvpMatrix,
                modelMatrix = modelMatrix,
                normalMatrix = normalMatrix,
                argb = part.argb,
                emissive = part.emissive,
                highlight = highlight,
                alpha = part.alpha,
                roughness = part.roughness,
                metallic = part.metallic,
                patternMode = part.patternMode,
                hasTexture = part.useTexture,
                textureId = aiTextureId
            )
        }
    }
}

@SuppressLint("ViewConstructor")
private class GlCozyTextureView(
    context: Context,
    private val renderer: GlCozySceneRenderer
) : TextureView(context), TextureView.SurfaceTextureListener {

    private var renderThread: GlTextureRenderThread? = null
    private var isShutdown = false
    private var pendingPaused = false

    init {
        isOpaque = true
        surfaceTextureListener = this
        ensureThreadStarted()
    }

    private fun ensureThreadStarted(): GlTextureRenderThread {
        val current = renderThread
        if (current != null && !current.hasExited()) {
            return current
        }
        return GlTextureRenderThread(renderer).apply {
            setPaused(pendingPaused)
            start()
            renderThread = this
        }
    }

    fun setPaused(paused: Boolean) {
        pendingPaused = paused
        renderThread?.setPaused(paused)
    }

    fun shutdown() {
        isShutdown = true
        pendingPaused = true
        renderThread?.requestExitAndWait()
        renderThread = null
    }

    override fun onSurfaceTextureAvailable(surface: SurfaceTexture, width: Int, height: Int) {
        if (isShutdown) return
        ensureThreadStarted().onSurfaceAvailable(surface, width, height)
    }

    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) {
        if (isShutdown) return
        renderThread?.onSurfaceSizeChanged(surface, width, height)
    }

    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
        renderThread?.onSurfaceDestroyed(surface)
        return true
    }

    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit

    override fun onDetachedFromWindow() {
        setPaused(true)
        super.onDetachedFromWindow()
    }
}

private class GlTextureRenderThread(
    private val renderer: GlCozySceneRenderer
) : Thread("LifeBuddyGlThread") {

    private val lock = ReentrantLock()
    private val stateChanged = lock.newCondition()
    private var surfaceTexture: SurfaceTexture? = null
    private var width = 1
    private var height = 1
    private var sizeChanged = false
    private var paused = false
    private var shouldExit = false
    private var exited = false

    private var eglDisplay: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var eglContext: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var eglConfig: EGLConfig? = null
    private var hasEglContext = false
    private var hasEglSurface = false
    private var surfaceCreatedNotified = false

    fun hasExited(): Boolean = lock.withLock { exited }

    fun setPaused(isPaused: Boolean) {
        lock.withLock {
            if (paused != isPaused) {
                paused = isPaused
                stateChanged.signalAll()
            }
        }
    }

    fun onSurfaceAvailable(surface: SurfaceTexture, w: Int, h: Int) {
        lock.withLock {
            surfaceTexture = surface
            width = w.coerceAtLeast(1)
            height = h.coerceAtLeast(1)
            sizeChanged = true
            stateChanged.signalAll()
        }
    }

    fun onSurfaceSizeChanged(surface: SurfaceTexture, w: Int, h: Int) {
        lock.withLock {
            if (surfaceTexture === surface || surfaceTexture == null) {
                surfaceTexture = surface
                width = w.coerceAtLeast(1)
                height = h.coerceAtLeast(1)
                sizeChanged = true
                stateChanged.signalAll()
            }
        }
    }

    fun onSurfaceDestroyed(surface: SurfaceTexture) {
        lock.withLock {
            if (surfaceTexture === surface || surfaceTexture == null) {
                surfaceTexture = null
            }
            stateChanged.signalAll()
            val deadlineMs = System.currentTimeMillis() + 500L
            while (hasEglSurface && !exited && System.currentTimeMillis() < deadlineMs) {
                val remaining = deadlineMs - System.currentTimeMillis()
                if (remaining > 0L) {
                    try {
                        stateChanged.await(remaining, TimeUnit.MILLISECONDS)
                    } catch (_: InterruptedException) {
                        currentThread().interrupt()
                        break
                    }
                }
            }
        }
    }

    fun requestExitAndWait() {
        lock.withLock {
            shouldExit = true
            paused = true
            surfaceTexture = null
            stateChanged.signalAll()
        }
        try {
            join(800L)
        } catch (_: InterruptedException) {
            currentThread().interrupt()
        }
    }

    override fun run() {
        try {
            while (true) {
                var activeSurface: SurfaceTexture?
                var drawWidth: Int
                var drawHeight: Int
                var notifyCreated = false
                var notifySizeChanged = false

                lock.withLock {
                    while (true) {
                        if (shouldExit) {
                            destroyEglContextLocked()
                            exited = true
                            stateChanged.signalAll()
                            return
                        }

                        val st = surfaceTexture
                        if (hasEglSurface && (paused || st == null)) {
                            destroyEglSurfaceLocked()
                            stateChanged.signalAll()
                        }

                        if (!paused && st != null && width > 0 && height > 0) {
                            if (!hasEglContext && !initEglContextLocked()) {
                                stateChanged.await(32L, TimeUnit.MILLISECONDS)
                                continue
                            }
                            if (!hasEglSurface && !createEglSurfaceLocked(st)) {
                                stateChanged.await(32L, TimeUnit.MILLISECONDS)
                                continue
                            }
                            if (!surfaceCreatedNotified) {
                                surfaceCreatedNotified = true
                                notifyCreated = true
                                sizeChanged = true
                            }
                            activeSurface = st
                            drawWidth = width
                            drawHeight = height
                            notifySizeChanged = sizeChanged
                            sizeChanged = false
                            break
                        }

                        stateChanged.await()
                    }
                }

                val frameStartNs = System.nanoTime()
                if (notifyCreated) {
                    renderer.onSurfaceCreated()
                }
                if (notifySizeChanged) {
                    renderer.onSurfaceChanged(drawWidth, drawHeight)
                }

                // Guard against surface disappearing before draw/swap
                val stillValid = lock.withLock {
                    !shouldExit && !paused && surfaceTexture === activeSurface && hasEglSurface
                }
                if (!stillValid) continue

                renderer.onDrawFrame()
                val swapped = EGL14.eglSwapBuffers(eglDisplay, eglSurface)
                if (!swapped) {
                    val err = EGL14.eglGetError()
                    lock.withLock {
                        if (err == EGL14.EGL_CONTEXT_LOST) {
                            destroyEglContextLocked()
                        } else {
                            destroyEglSurfaceLocked()
                        }
                        stateChanged.signalAll()
                    }
                    continue
                }

                val targetFrameMs = PerformanceRuntime.currentProfile.glTargetFrameMs
                val elapsedMs = (System.nanoTime() - frameStartNs) / 1_000_000L
                val sleepMs = targetFrameMs - elapsedMs
                if (sleepMs > 1L) {
                    lock.withLock {
                        if (!shouldExit && !paused && surfaceTexture === activeSurface) {
                            stateChanged.await(sleepMs, TimeUnit.MILLISECONDS)
                        }
                    }
                }
            }
        } catch (_: InterruptedException) {
            currentThread().interrupt()
        } finally {
            lock.withLock {
                destroyEglContextLocked()
                exited = true
                stateChanged.signalAll()
            }
        }
    }

    private fun initEglContextLocked(): Boolean {
        val display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        if (display == EGL14.EGL_NO_DISPLAY) return false
        val version = IntArray(2)
        if (!EGL14.eglInitialize(display, version, 0, version, 1)) return false
        val config = chooseEglConfig(display) ?: run {
            EGL14.eglTerminate(display)
            return false
        }
        val ctxAttribs = intArrayOf(
            EGL14.EGL_CONTEXT_CLIENT_VERSION, 2,
            EGL14.EGL_NONE
        )
        val context = EGL14.eglCreateContext(display, config, EGL14.EGL_NO_CONTEXT, ctxAttribs, 0)
        if (context == EGL14.EGL_NO_CONTEXT) {
            EGL14.eglTerminate(display)
            return false
        }
        eglDisplay = display
        eglConfig = config
        eglContext = context
        hasEglContext = true
        surfaceCreatedNotified = false
        return true
    }

    private fun createEglSurfaceLocked(st: SurfaceTexture): Boolean {
        val config = eglConfig ?: return false
        val surfaceAttribs = intArrayOf(EGL14.EGL_NONE)
        val surface = EGL14.eglCreateWindowSurface(eglDisplay, config, st, surfaceAttribs, 0)
        if (surface == EGL14.EGL_NO_SURFACE) return false
        if (!EGL14.eglMakeCurrent(eglDisplay, surface, surface, eglContext)) {
            EGL14.eglDestroySurface(eglDisplay, surface)
            return false
        }
        EGL14.eglSwapInterval(eglDisplay, 1)
        eglSurface = surface
        hasEglSurface = true
        return true
    }

    private fun destroyEglSurfaceLocked() {
        if (eglDisplay != EGL14.EGL_NO_DISPLAY && eglSurface != EGL14.EGL_NO_SURFACE) {
            EGL14.eglMakeCurrent(
                eglDisplay,
                EGL14.EGL_NO_SURFACE,
                EGL14.EGL_NO_SURFACE,
                EGL14.EGL_NO_CONTEXT
            )
            EGL14.eglDestroySurface(eglDisplay, eglSurface)
        }
        eglSurface = EGL14.EGL_NO_SURFACE
        hasEglSurface = false
    }

    private fun destroyEglContextLocked() {
        if (hasEglContext && hasEglSurface) {
            runCatching { renderer.onReleaseResources() }
        }
        destroyEglSurfaceLocked()
        if (eglDisplay != EGL14.EGL_NO_DISPLAY && eglContext != EGL14.EGL_NO_CONTEXT) {
            EGL14.eglDestroyContext(eglDisplay, eglContext)
        }
        if (eglDisplay != EGL14.EGL_NO_DISPLAY) {
            EGL14.eglTerminate(eglDisplay)
        }
        eglContext = EGL14.EGL_NO_CONTEXT
        eglConfig = null
        eglDisplay = EGL14.EGL_NO_DISPLAY
        hasEglContext = false
        surfaceCreatedNotified = false
    }

    private fun chooseEglConfig(display: EGLDisplay): EGLConfig? {
        val configs = arrayOfNulls<EGLConfig>(1)
        val numConfigs = IntArray(1)
        val rgbaAttribs = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_DEPTH_SIZE, 16,
            EGL14.EGL_NONE
        )
        if (EGL14.eglChooseConfig(display, rgbaAttribs, 0, configs, 0, 1, numConfigs, 0) &&
            numConfigs[0] > 0 && configs[0] != null
        ) {
            return configs[0]
        }
        val rgbFallbackAttribs = intArrayOf(
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_DEPTH_SIZE, 16,
            EGL14.EGL_NONE
        )
        if (EGL14.eglChooseConfig(display, rgbFallbackAttribs, 0, configs, 0, 1, numConfigs, 0) &&
            numConfigs[0] > 0 && configs[0] != null
        ) {
            return configs[0]
        }
        return null
    }
}

@Composable
fun GlCozyRoomStage(
    mascot: MascotConfig,
    mascotMood: MascotMood,
    wallpaperId: String,
    placedItems: List<PlacedRoomItem>,
    selectedInstanceId: String?,
    onSelectInstance: (String?) -> Unit,
    onMoveItem: (String, Float, Float) -> Unit,
    onPetMascot: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val renderer = remember { GlCozySceneRenderer() }
    val glTextureView = remember {
        GlCozyTextureView(context, renderer)
    }

    var viewportSize by remember { mutableStateOf(IntSize(1, 1)) }
    var draggingItemId by remember { mutableStateOf<String?>(null) }

    val latestItems by rememberUpdatedState(placedItems)
    val latestOnSelect by rememberUpdatedState(onSelectInstance)
    val latestOnMove by rememberUpdatedState(onMoveItem)
    val latestOnPet by rememberUpdatedState(onPetMascot)

    SideEffect {
        renderer.updateScene(
            GlSceneSnapshot(
                mascot = mascot,
                mascotMood = mascotMood,
                wallpaperId = wallpaperId,
                placedItems = placedItems,
                selectedInstanceId = selectedInstanceId,
                roomOnlyMascotFocus = false
            )
        )
    }

    DisposableEffect(lifecycleOwner, glTextureView) {
        glTextureView.setPaused(!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glTextureView.setPaused(false)
                Lifecycle.Event.ON_PAUSE -> glTextureView.setPaused(true)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glTextureView.setPaused(true)
        }
    }

    Box(
        modifier = modifier
            .onSizeChanged { viewportSize = it }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = touchToFloorFraction(offset.x, offset.y, viewportSize, renderer)
                        ?: return@detectTapGestures
                    val (wx, wz) = GlMath.fractionToWorldXZ(frac.first, frac.second)
                    val mascotDist = sqrt(wx * wx + (wz - 0.12f) * (wz - 0.12f))
                    val hitItem = GlMath.pickPlacedItemAt(latestItems, frac.first, frac.second)
                    if (mascotDist < 0.65f && (hitItem == null || hitItem.itemId == "starter_cozy_rug")) {
                        renderer.triggerPetBounce(strong = false)
                        latestOnPet(false)
                    } else if (hitItem != null) {
                        latestOnSelect(hitItem.instanceId)
                    } else {
                        latestOnSelect(null)
                    }
                }
            }
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        val frac = touchToFloorFraction(start.x, start.y, viewportSize, renderer)
                        if (frac != null) {
                            val hitItem = GlMath.pickPlacedItemAt(latestItems, frac.first, frac.second)
                            if (hitItem != null) {
                                draggingItemId = hitItem.instanceId
                                latestOnSelect(hitItem.instanceId)
                            } else {
                                draggingItemId = null
                            }
                        } else {
                            draggingItemId = null
                        }
                    },
                    onDragEnd = { draggingItemId = null },
                    onDragCancel = { draggingItemId = null },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val itemId = draggingItemId
                        if (itemId != null) {
                            val frac = touchToFloorFraction(
                                change.position.x,
                                change.position.y,
                                viewportSize,
                                renderer
                            )
                            if (frac != null) {
                                latestOnMove(itemId, frac.first, frac.second)
                            }
                        } else {
                            renderer.targetYaw = (renderer.targetYaw - dragAmount.x * 0.0065f)
                                .coerceIn(-0.45f, 1.95f)
                            renderer.targetPitch = (renderer.targetPitch + dragAmount.y * 0.0055f)
                                .coerceIn(0.24f, 1.18f)
                        }
                    }
                )
            }
            .testTag("gl_cozy_room_stage")
    ) {
        AndroidView(
            factory = { glTextureView },
            onRelease = { view -> view.shutdown() },
            modifier = Modifier.fillMaxSize()
        )

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f)
            ) {
                Text(
                    text = "Drag to orbit • Tap ${mascot.name} or move furniture",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
            FilledTonalIconButton(
                onClick = { renderer.resetCamera(mascotOnly = false) },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("gl_room_reset_camera_btn")
            ) {
                Icon(LucideIcons.RotateCcw, contentDescription = "Reset 3D room camera")
            }
        }
    }
}

@Composable
fun GlMascotStage(
    mascot: MascotConfig,
    mascotMood: MascotMood,
    qualityTier: Mascot3dQualityTier = Mascot3dQualityTier.ULTRA_HD_CLOUD,
    materialFinish: Mascot3dMaterialFinish = Mascot3dMaterialFinish.PLUSH_FUR,
    aiProp: AiGenerated3dProp? = null,
    onPetMascot: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val renderer = remember {
        GlCozySceneRenderer().apply { resetCamera(mascotOnly = true) }
    }
    val glTextureView = remember {
        GlCozyTextureView(context, renderer)
    }
    val latestOnPet by rememberUpdatedState(onPetMascot)

    SideEffect {
        renderer.updateScene(
            GlSceneSnapshot(
                mascot = mascot,
                mascotMood = mascotMood,
                roomOnlyMascotFocus = true,
                qualityTier = qualityTier,
                materialFinish = materialFinish,
                aiProp = aiProp
            )
        )
    }

    DisposableEffect(lifecycleOwner, glTextureView) {
        glTextureView.setPaused(!lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glTextureView.setPaused(false)
                Lifecycle.Event.ON_PAUSE -> glTextureView.setPaused(true)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glTextureView.setPaused(true)
        }
    }

    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures {
                    renderer.triggerPetBounce(strong = false)
                    latestOnPet(false)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    renderer.targetYaw -= dragAmount.x * 0.01f
                    renderer.targetPitch = (renderer.targetPitch + dragAmount.y * 0.005f)
                        .coerceIn(0.12f, 0.95f)
                }
            }
            .testTag("gl_mascot_3d_stage")
    ) {
        AndroidView(
            factory = { glTextureView },
            onRelease = { view -> view.shutdown() },
            modifier = Modifier.fillMaxSize()
        )
        FilledTonalIconButton(
            onClick = {
                renderer.resetCamera(mascotOnly = true)
                renderer.triggerPetBounce(strong = true)
                latestOnPet(true)
            },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(48.dp)
                .testTag("gl_mascot_reset_btn")
        ) {
            Icon(LucideIcons.RotateCcw, contentDescription = "Center 3D mascot")
        }
    }
}

private fun touchToFloorFraction(
    px: Float,
    py: Float,
    size: IntSize,
    renderer: GlCozySceneRenderer
): Pair<Float, Float>? {
    if (size.width <= 1 || size.height <= 1) return null
    val ndcX = (2f * px / size.width.toFloat()) - 1f
    val ndcY = 1f - (2f * py / size.height.toFloat())
    val invVp = renderer.copyLatestInvVpMatrix()
    return GlMath.raycastFloorFraction(ndcX, ndcY, invVp)
}

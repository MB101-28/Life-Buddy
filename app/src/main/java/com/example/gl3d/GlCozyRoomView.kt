package com.example.gl3d

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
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
import com.example.model.MascotConfig
import com.example.model.MascotMood
import com.example.model.PlacedRoomItem
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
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
    val roomOnlyMascotFocus: Boolean = false
)

private class GlCozySceneRenderer : GLSurfaceView.Renderer {

    private val sceneRef = AtomicReference(GlSceneSnapshot())
    private val shader = GlShaderProgram()
    private var meshes: Map<GlPrimitive, GlMesh> = emptyMap()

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

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0f, 0f, 0f, 0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        shader.compile()
        meshes = GlMeshLibrary.createAll()
        lastFrameNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        val safeW = width.coerceAtLeast(1)
        val safeH = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, safeW, safeH)
        val aspect = safeW.toFloat() / safeH.toFloat()
        GlMath.perspectiveM(projMatrix, 42f, aspect, 0.3f, 35f)
    }

    override fun onDrawFrame(gl: GL10?) {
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
        shader.use(camX, camY, camZ)

        if (!scene.roomOnlyMascotFocus) {
            // 1. Room Shell
            val shellParts = GlCozyModels.buildRoomShellParts(scene.wallpaperId)
            drawParts(shellParts, parentX = 0f, parentY = 0f, parentZ = 0f, highlight = 0f)

            // 2. Furniture Items
            val sortedItems = scene.placedItems.sortedBy { it.zOrder }
            for (item in sortedItems) {
                val (wx, wz) = GlMath.fractionToWorldXZ(item.xFraction, item.yFraction)
                val isSelected = item.instanceId == scene.selectedInstanceId
                val liftY = if (isSelected) 0.04f + 0.02f * sin(animTimeSec * 4.5f) else 0f
                val parts = GlCozyModels.buildFurnitureParts(item.itemId, item.flipped, animTimeSec)
                drawParts(
                    parts = parts,
                    parentX = wx,
                    parentY = liftY,
                    parentZ = wz,
                    highlight = if (isSelected) 0.9f else 0f
                )
            }
        } else {
            // Soft floating turntable pedestal disc for Mascot Studio 3D mode
            drawParts(
                parts = listOf(
                    GlPart(GlPrimitive.CYLINDER, 0f, -0.05f, 0f, 1.85f, 0.10f, 1.85f, argb = 0xFFEAD9C4),
                    GlPart(GlPrimitive.DISC, 0f, 0.002f, 0f, 1.72f, 1f, 1.72f, argb = 0xFFFFF5E6)
                ),
                parentX = 0f,
                parentY = 0f,
                parentZ = 0f,
                highlight = 0f
            )
        }

        // 3. 3D Mascot + Pet Pal at center
        val mascotBounce = sin((1f - petBounceAmplitude) * Math.PI.toFloat()) * petBounceAmplitude
        val mascotParts = GlCozyModels.buildMascotParts(
            config = scene.mascot,
            mood = scene.mascotMood,
            petBounce01 = mascotBounce.coerceIn(0f, 1f),
            timeSec = animTimeSec,
            includePedestalShadow = true
        )
        drawParts(
            parts = mascotParts,
            parentX = 0f,
            parentY = 0f,
            parentZ = if (scene.roomOnlyMascotFocus) 0f else 0.12f,
            highlight = 0f
        )
    }

    private fun drawParts(
        parts: List<GlPart>,
        parentX: Float,
        parentY: Float,
        parentZ: Float,
        highlight: Float
    ) {
        for (part in parts) {
            val mesh = meshes[part.primitive] ?: continue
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
                alpha = part.alpha
            )
        }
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
    val glSurfaceView = remember {
        createTransparentGlSurfaceView(context, renderer)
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

    DisposableEffect(lifecycleOwner, glSurfaceView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glSurfaceView.onResume()
                Lifecycle.Event.ON_PAUSE -> glSurfaceView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glSurfaceView.onPause()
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
            factory = { glSurfaceView },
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
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
            ) {
                Text(
                    text = "🧊 Drag to orbit • Tap ${mascot.name} or move furniture",
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
            FilledTonalIconButton(
                onClick = { renderer.resetCamera(mascotOnly = false) },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("gl_room_reset_camera_btn")
            ) {
                Icon(Icons.Rounded.MyLocation, contentDescription = "Reset 3D room camera")
            }
        }
    }
}

@Composable
fun GlMascotStage(
    mascot: MascotConfig,
    mascotMood: MascotMood,
    onPetMascot: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val renderer = remember {
        GlCozySceneRenderer().apply { resetCamera(mascotOnly = true) }
    }
    val glSurfaceView = remember {
        createTransparentGlSurfaceView(context, renderer)
    }
    val latestOnPet by rememberUpdatedState(onPetMascot)

    SideEffect {
        renderer.updateScene(
            GlSceneSnapshot(
                mascot = mascot,
                mascotMood = mascotMood,
                roomOnlyMascotFocus = true
            )
        )
    }

    DisposableEffect(lifecycleOwner, glSurfaceView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glSurfaceView.onResume()
                Lifecycle.Event.ON_PAUSE -> glSurfaceView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glSurfaceView.onPause()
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
            factory = { glSurfaceView },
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
            Icon(Icons.Rounded.MyLocation, contentDescription = "Center 3D mascot")
        }
    }
}

private fun createTransparentGlSurfaceView(
    context: Context,
    renderer: GlCozySceneRenderer
): GLSurfaceView {
    return GLSurfaceView(context).apply {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 8, 16, 0)
        setRenderer(renderer)
        renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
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

package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LucideIcons
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.gl3d.GlCozyRoomStage
import com.example.model.CozyRoomState
import com.example.performance.PerformanceRuntime
import com.example.model.MascotBondState
import com.example.model.MascotConfig
import com.example.model.MascotMood
import com.example.model.PlacedRoomItem
import com.example.model.RoomFurnitureCategory
import com.example.model.RoomFurnitureItem
import com.example.model.RoomViewMode
import com.example.ui.motion.LocalMotionPolicy
import com.example.ui.motion.MotionSprings
import com.example.ui.motion.rememberHapticChoreographer
import com.example.ui.theme.LocalWellnessPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private enum class RoomWallpaperPreset(
    val id: String,
    val label: String,
    val emoji: String,
    val wallTopHex: Long,
    val wallBottomHex: Long,
    val floorTopHex: Long,
    val floorBottomHex: Long
) {
    CREAM_PASTEL("CREAM_PASTEL", "Warm Cream", "🍦", 0xFFFFF5E8, 0xFFFFE5D0, 0xFFEBC9A7, 0xFFD9AE84),
    SKY_MEADOW("SKY_MEADOW", "Sky Mint", "🌿", 0xFFE1F7EE, 0xFFCDEEE1, 0xFFD9B996, 0xFFC5A17A),
    STARRY_LAVENDER("STARRY_LAVENDER", "Dreamy Lavender", "🌙", 0xFFE9E2FF, 0xFFD6C9FF, 0xFFCEB7E0, 0xFFB89DCC),
    PEACH_MALLOW("PEACH_MALLOW", "Peach Mallow", "🍑", 0xFFFFE3DC, 0xFFFFCFC4, 0xFFE8C1A8, 0xFFD3A68B);

    companion object {
        fun fromId(id: String): RoomWallpaperPreset =
            entries.firstOrNull { it.id == id } ?: CREAM_PASTEL
    }
}

@Composable
fun CozyRoomDecoratorSection(
    mascot: MascotConfig,
    mood: MascotMood,
    bondState: MascotBondState,
    starBalance: Int,
    roomState: CozyRoomState,
    catalogItems: List<RoomFurnitureItem>,
    isOnline: Boolean,
    isSyncingCatalog: Boolean,
    onPetMascot: (Boolean) -> Unit,
    onBuyOrPlaceFurniture: (RoomFurnitureItem) -> Unit,
    onMoveFurniture: (instanceId: String, xFraction: Float, yFraction: Float) -> Unit,
    onBringFurnitureFront: (instanceId: String) -> Unit,
    onFlipFurniture: (instanceId: String) -> Unit,
    onStowFurniture: (instanceId: String) -> Unit,
    onChangeWallpaper: (String) -> Unit,
    onSetRoomViewMode: (RoomViewMode) -> Unit = {},
    onTidyRoom: () -> Unit,
    onSyncCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    var selectedCategory by remember { mutableStateOf<RoomFurnitureCategory?>(null) }
    var selectedPlacedInstanceId by remember(roomState.placedItems.size) {
        mutableStateOf<String?>(null)
    }
    val perfProfile by PerformanceRuntime.profileFlow.collectAsState()
    val force2dForOldHardware = perfProfile.use2dCozyMascotOnly
    val is3D = !force2dForOldHardware && roomState.viewMode == RoomViewMode.VIEW_3D

    val itemLookup = remember(catalogItems) { catalogItems.associateBy { it.id } }
    val filteredCatalog = remember(catalogItems, selectedCategory) {
        if (selectedCategory == null) catalogItems else catalogItems.filter { it.category == selectedCategory }
    }
    val selectedPlacedItem = remember(roomState.placedItems, selectedPlacedInstanceId) {
        roomState.placedItems.firstOrNull { it.instanceId == selectedPlacedInstanceId }
    }
    val wallpaper = remember(roomState.wallpaperId) {
        RoomWallpaperPreset.fromId(roomState.wallpaperId)
    }
    val sortedPlacedItems = remember(roomState.placedItems) {
        roomState.placedItems.sortedBy { it.zOrder }
    }

    LazyColumn(
        modifier = modifier.testTag("cozy_room_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${mascot.name}'s Cozy Room",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Drag furniture anywhere, unlock new pieces with Stars & pet ${mascot.name}!",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = palette.sunSoft,
                            modifier = Modifier.testTag("cozy_room_star_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Star,
                                    contentDescription = "Buddy Stars",
                                    tint = palette.sunAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "$starBalance",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilledTonalButton(
                            onClick = onSyncCatalog,
                            enabled = !isSyncingCatalog,
                            contentPadding = PaddingValues(horizontal = 12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("cozy_room_sync_button")
                        ) {
                            if (isSyncingCatalog) {
                                BuddyInlineLoadingSpinner(size = 16.dp)
                            } else {
                                Icon(LucideIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Spacer(Modifier.width(6.dp))
                            Text("Refresh Gear", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                selectedPlacedInstanceId = null
                                onTidyRoom()
                            },
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("cozy_room_tidy_button")
                        ) {
                            Icon(LucideIcons.Sparkles, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Tidy Room", maxLines = 1)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = !is3D,
                            onClick = { onSetRoomViewMode(RoomViewMode.VIEW_2D) },
                            leadingIcon = { Icon(LucideIcons.Armchair, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("2D Room") },
                            modifier = Modifier.testTag("cozy_room_mode_2d")
                        )
                        FilterChip(
                            selected = is3D,
                            enabled = !force2dForOldHardware,
                            onClick = { onSetRoomViewMode(RoomViewMode.VIEW_3D) },
                            leadingIcon = { Icon(LucideIcons.Cube, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(if (force2dForOldHardware) "3D (Lite 2D On)" else "3D OpenGL") },
                            modifier = Modifier.testTag("cozy_room_mode_3d")
                        )
                    }
                    if (force2dForOldHardware) {
                        Text(
                            text = "🌿 2D Cozy Mode is active for smooth speed and battery life on this device. Parents can change this in Settings → Old Hardware & Speed Mode.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.testTag("cozy_room_ultra_lite_note")
                        )
                    }
                }
            }
        }

        // Wallpaper strip
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(RoomWallpaperPreset.entries, key = { it.id }) { preset ->
                    FilterChip(
                        selected = roomState.wallpaperId == preset.id,
                        onClick = { onChangeWallpaper(preset.id) },
                        label = { Text("${preset.emoji} ${preset.label}") },
                        modifier = Modifier.testTag("room_wallpaper_${preset.id.lowercase()}")
                    )
                }
            }
        }

        // Interactive Cozy Room Stage
        item {
            Card(
                shape = RoundedCornerShape(26.dp),
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("cozy_room_stage_card")
            ) {
                Column {
                    if (is3D) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(344.dp)
                                .testTag("cozy_room_canvas")
                        ) {
                            GlCozyRoomStage(
                                mascot = mascot,
                                mascotMood = mood,
                                wallpaperId = roomState.wallpaperId,
                                placedItems = roomState.placedItems,
                                selectedInstanceId = selectedPlacedInstanceId,
                                onSelectInstance = { selectedPlacedInstanceId = it },
                                onMoveItem = onMoveFurniture,
                                onPetMascot = onPetMascot,
                                modifier = Modifier.fillMaxSize()
                            )

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                tonalElevation = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                                    .testTag("cozy_room_bond_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(LucideIcons.Heart, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "Bond Lv.${bondState.bondLevel} (${bondState.xpIntoLevel}/${bondState.xpPerLevel} XP)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    } else {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(332.dp)
                                .background(Color(wallpaper.wallTopHex))
                                .pointerInput(Unit) {
                                    detectTapGestures { selectedPlacedInstanceId = null }
                                }
                                .testTag("cozy_room_canvas")
                        ) {
                            val density = LocalDensity.current
                            val stageWidthPx = with(density) { maxWidth.toPx() }
                            val stageHeightPx = with(density) { maxHeight.toPx() }
                            val tileSizeDp = 64.dp
                            val tileSizePx = with(density) { tileSizeDp.toPx() }

                            val motionPolicy = LocalMotionPolicy.current
                            val motePhase = if (motionPolicy.enableInfiniteAmbient) {
                                val inf = rememberInfiniteTransition(label = "roomMotes")
                                inf.animateFloat(
                                    initialValue = 0f,
                                    targetValue = (2f * PI).toFloat(),
                                    animationSpec = infiniteRepeatable(tween(5200, easing = LinearEasing), RepeatMode.Restart),
                                    label = "moteAngle"
                                ).value
                            } else {
                                0f
                            }

                            Box(modifier = Modifier.fillMaxSize()) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val wallHeight = size.height * 0.62f
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            listOf(Color(wallpaper.wallTopHex), Color(wallpaper.wallBottomHex))
                                        ),
                                        size = Size(size.width, wallHeight)
                                    )
                                    drawRect(
                                        brush = Brush.verticalGradient(
                                            listOf(Color(wallpaper.floorTopHex), Color(wallpaper.floorBottomHex))
                                        ),
                                        topLeft = Offset(0f, wallHeight),
                                        size = Size(size.width, size.height - wallHeight)
                                    )
                                    drawLine(
                                        color = Color.White.copy(alpha = 0.55f),
                                        start = Offset(0f, wallHeight),
                                        end = Offset(size.width, wallHeight),
                                        strokeWidth = 3.dp.toPx()
                                    )
                                    for (i in 1..3) {
                                        val y = wallHeight + (size.height - wallHeight) * (i / 4f)
                                        drawLine(
                                            color = Color(0xFF8C5A3C).copy(alpha = 0.14f),
                                            start = Offset(0f, y),
                                            end = Offset(size.width, y),
                                            strokeWidth = 1.5.dp.toPx()
                                        )
                                    }
                                    if (!motionPolicy.isReduced) {
                                        val moteCount = if (motionPolicy.isFullAaa) 10 else 4
                                        for (m in 0 until moteCount) {
                                            val mx = size.width * (0.12f + ((m * 0.19f) % 0.78f)) + cos(motePhase + m) * 10.dp.toPx()
                                            val my = size.height * (0.14f + ((m * 0.23f) % 0.68f)) + sin(motePhase * 1.2f + m) * 8.dp.toPx()
                                            val alpha = 0.28f + 0.42f * ((sin(motePhase + m * 1.7f) + 1f) * 0.5f)
                                            drawCircle(
                                                color = Color(0xFFFFF3B0).copy(alpha = alpha),
                                                radius = (3.5f + (m % 3) * 1.5f).dp.toPx(),
                                                center = Offset(mx, my)
                                            )
                                        }
                                    }
                                }

                                sortedPlacedItems.filter { it.zOrder == 0 }.forEach { placed ->
                                    val itemMeta = itemLookup[placed.itemId]
                                    if (itemMeta != null) {
                                        DraggableRoomFurnitureTile(
                                            placed = placed,
                                            itemMeta = itemMeta,
                                            stageWidthPx = stageWidthPx,
                                            stageHeightPx = stageHeightPx,
                                            tileSizePx = tileSizePx,
                                            is3DMode = false,
                                            isSelected = selectedPlacedInstanceId == placed.instanceId,
                                            onSelect = { selectedPlacedInstanceId = placed.instanceId },
                                            onMoveFinished = { nx, ny ->
                                                onMoveFurniture(placed.instanceId, nx, ny)
                                            }
                                        )
                                    }
                                }

                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .offset(y = 22.dp)
                                ) {
                                    InteractiveMascot(
                                        mascot = mascot,
                                        mood = mood,
                                        bondState = bondState,
                                        portraitSizeDp = 128,
                                        showBondCounter = false,
                                        onPetMascot = onPetMascot
                                    )
                                }

                                sortedPlacedItems.filter { it.zOrder > 0 }.forEach { placed ->
                                    val itemMeta = itemLookup[placed.itemId]
                                    if (itemMeta != null) {
                                        DraggableRoomFurnitureTile(
                                            placed = placed,
                                            itemMeta = itemMeta,
                                            stageWidthPx = stageWidthPx,
                                            stageHeightPx = stageHeightPx,
                                            tileSizePx = tileSizePx,
                                            is3DMode = false,
                                            isSelected = selectedPlacedInstanceId == placed.instanceId,
                                            onSelect = { selectedPlacedInstanceId = placed.instanceId },
                                            onMoveFinished = { nx, ny ->
                                                onMoveFurniture(placed.instanceId, nx, ny)
                                            }
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                tonalElevation = 2.dp,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                                    .testTag("cozy_room_bond_pill")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(LucideIcons.Heart, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                    Text(
                                        text = "Bond Lv.${bondState.bondLevel} (${bondState.xpIntoLevel}/${bondState.xpPerLevel} XP)",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.90f),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = "2D • ${roomState.placedItems.size} items",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    // Selected item controls bar (Bring Front, Flip, Put Away, Done)
                    if (selectedPlacedItem != null) {
                        val selectedMeta = itemLookup[selectedPlacedItem.itemId]
                        Surface(
                            color = palette.sunSoft.copy(alpha = 0.72f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cozy_room_item_controls")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Editing: ${selectedMeta?.title ?: "Furniture"} — drag on room to move",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    FilledTonalButton(
                                        onClick = { onBringFurnitureFront(selectedPlacedItem.instanceId) },
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("room_action_front")
                                    ) {
                                        Icon(LucideIcons.ArrowUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Front", maxLines = 1)
                                    }
                                    FilledTonalButton(
                                        onClick = { onFlipFurniture(selectedPlacedItem.instanceId) },
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("room_action_flip")
                                    ) {
                                        Icon(LucideIcons.FlipHorizontal, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Flip", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val id = selectedPlacedItem.instanceId
                                            selectedPlacedInstanceId = null
                                            onStowFurniture(id)
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("room_action_stow")
                                    ) {
                                        Icon(LucideIcons.Trash2, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Stow", maxLines = 1)
                                    }
                                }
                            }
                        }
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Tip: Tap any furniture item to flip or layer it, drag it anywhere, or tap ${mascot.name} to pet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }
                    }
                }
            }
        }

        // Furniture Shop Category Filters
        item {
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All Cozy Gear") },
                        modifier = Modifier.testTag("room_cat_all")
                    )
                }
                items(RoomFurnitureCategory.entries, key = { it.name }) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text("${cat.emoji} ${cat.label}") },
                        modifier = Modifier.testTag("room_cat_${cat.name.lowercase()}")
                    )
                }
            }
        }

        // Furniture Catalog Cards (2 per row)
        items(filteredCatalog.chunked(2), key = { row -> row.joinToString("_") { it.id } }) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                pair.forEach { item ->
                    CozyRoomCatalogCard(
                        item = item,
                        isOwned = roomState.owns(item.id),
                        isPlaced = roomState.isPlaced(item.id),
                        starBalance = starBalance,
                        onBuyOrPlace = { onBuyOrPlaceFurniture(item) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun DraggableRoomFurnitureTile(
    placed: PlacedRoomItem,
    itemMeta: RoomFurnitureItem,
    stageWidthPx: Float,
    stageHeightPx: Float,
    tileSizePx: Float,
    is3DMode: Boolean,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onMoveFinished: (xFraction: Float, yFraction: Float) -> Unit
) {
    val motionPolicy = LocalMotionPolicy.current
    val haptics = rememberHapticChoreographer()
    val entryScale = remember(placed.instanceId) {
        Animatable(if (motionPolicy.isReduced) 1f else 0.55f)
    }
    LaunchedEffect(placed.instanceId, motionPolicy.isReduced) {
        if (!motionPolicy.isReduced) {
            entryScale.animateTo(1f, MotionSprings.PlayfulPop)
        } else {
            entryScale.snapTo(1f)
        }
    }
    val flipScaleX by animateFloatAsState(
        targetValue = if (placed.flipped) -1f else 1f,
        animationSpec = if (motionPolicy.isReduced) MotionSprings.ReducedFade else MotionSprings.PlayfulPop,
        label = "furnitureFlip_${placed.instanceId}"
    )

    var dragOffsetX by remember(placed.instanceId, placed.xFraction) {
        mutableFloatStateOf(placed.xFraction * stageWidthPx - tileSizePx / 2f)
    }
    var dragOffsetY by remember(placed.instanceId, placed.yFraction) {
        mutableFloatStateOf(placed.yFraction * stageHeightPx - tileSizePx / 2f)
    }

    val maxX = (stageWidthPx - tileSizePx).coerceAtLeast(1f)
    val maxY = (stageHeightPx - tileSizePx).coerceAtLeast(1f)
    val currentYFrac = ((dragOffsetY + tileSizePx / 2f) / stageHeightPx).coerceIn(0f, 1f)
    val depthScale = if (is3DMode) (0.86f + currentYFrac * 0.26f).coerceIn(0.86f, 1.14f) else 1f
    val totalScale = depthScale * entryScale.value * (if (isSelected && !motionPolicy.isReduced) 1.07f else 1f)

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .offset {
                IntOffset(
                    x = dragOffsetX.coerceIn(0f, maxX).roundToInt(),
                    y = dragOffsetY.coerceIn(0f, maxY).roundToInt()
                )
            }
            .size(64.dp)
            .graphicsLayer {
                scaleX = totalScale
                scaleY = totalScale
                shadowElevation = if (is3DMode || isSelected) 12f else 2f
                shape = RoundedCornerShape(18.dp)
            }
            .clip(RoundedCornerShape(18.dp))
            .background(
                Color(itemMeta.accentHex).copy(alpha = if (isSelected) 0.95f else 0.84f),
                RoundedCornerShape(18.dp)
            )
            .border(
                width = if (isSelected) 2.5.dp else 1.5.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.78f),
                shape = RoundedCornerShape(18.dp)
            )
            .pointerInput(placed.instanceId, stageWidthPx, stageHeightPx) {
                detectTapGestures {
                    haptics.tick()
                    onSelect()
                }
            }
            .pointerInput(placed.instanceId, stageWidthPx, stageHeightPx) {
                detectDragGestures(
                    onDragStart = {
                        haptics.tick()
                        onSelect()
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        dragOffsetX = (dragOffsetX + dragAmount.x).coerceIn(0f, maxX)
                        dragOffsetY = (dragOffsetY + dragAmount.y).coerceIn(0f, maxY)
                    },
                    onDragEnd = {
                        haptics.confirm()
                        val centerXFrac = ((dragOffsetX + tileSizePx / 2f) / stageWidthPx).coerceIn(0.08f, 0.92f)
                        val centerYFrac = ((dragOffsetY + tileSizePx / 2f) / stageHeightPx).coerceIn(0.14f, 0.88f)
                        onMoveFinished(centerXFrac, centerYFrac)
                    }
                )
            }
            .semantics {
                role = Role.Button
                contentDescription = "${itemMeta.title} placed in room. Drag to move or tap to customize."
            }
            .testTag("placed_room_item_${placed.itemId}")
    ) {
        if (is3DMode) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 4.dp)
                    .size(width = 40.dp, height = 8.dp)
                    .background(Color.Black.copy(alpha = 0.16f), CircleShape)
            )
        }
        Text(
            text = itemMeta.emoji,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.graphicsLayer {
                scaleX = flipScaleX
            }
        )
    }
}

@Composable
private fun CozyRoomCatalogCard(
    item: RoomFurnitureItem,
    isOwned: Boolean,
    isPlaced: Boolean,
    starBalance: Int,
    onBuyOrPlace: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val canAfford = isOwned || starBalance >= item.starCost

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPlaced) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (isPlaced) 2.dp else 1.dp,
            color = if (isPlaced) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
        ),
        modifier = modifier.testTag("room_catalog_card_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color(item.accentHex),
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(item.emoji, style = MaterialTheme.typography.headlineSmall)
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.tagline,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isPlaced) {
                FilledTonalButton(
                    onClick = onBuyOrPlace,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("room_catalog_action_${item.id}")
                ) {
                    Icon(LucideIcons.CircleCheck, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("In Room", maxLines = 1)
                }
            } else {
                Button(
                    onClick = onBuyOrPlace,
                    enabled = canAfford,
                    contentPadding = PaddingValues(horizontal = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("room_catalog_action_${item.id}")
                ) {
                    Icon(LucideIcons.ShoppingBag, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = when {
                            isOwned -> "Place"
                            canAfford -> "Buy ${item.starCost} Stars"
                            else -> "Need ${item.starCost - starBalance}"
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

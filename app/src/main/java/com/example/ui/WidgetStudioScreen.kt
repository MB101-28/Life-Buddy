package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.WidgetCornerStyle
import com.example.model.WidgetStyleConfig
import com.example.model.WidgetThemePreset

private val widgetBadgeEmojis = listOf("🌳", "🦊", "🐻", "🐰", "🦕", "🐥", "🐸", "🐱", "🌟")
private val cozyStickerEmojis = listOf("🌸", "🧸", "🫧", "🍓", "🍯", "☁️", "🦋", "🎀", "✨")
private val quickGreetings = listOf(
    "Sip water & stay cozy! 🌸",
    "You've got this, sunshine! ☀️",
    "Take a tiny stretch break 🐾",
    "Sweet dreams & soft clouds ☁️"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WidgetStudioScreen(
    childName: String,
    mascotName: String = "Sprout",
    petPalEmoji: String = "",
    streakDays: Int = 0,
    waterCount: Int,
    waterTarget: Int,
    starBalance: Int,
    nextAlarmText: String,
    sleepStatusText: String,
    isSleepLocked: Boolean,
    initialStyle: WidgetStyleConfig,
    onSaveStyle: (WidgetStyleConfig) -> Unit,
    onPinWidget: (WidgetStyleConfig) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    var draft by remember(initialStyle) { mutableStateOf(initialStyle) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cozy Home Widget Studio 🎨") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    LiveWidgetPreviewFrame(
                        childName = childName,
                        mascotName = mascotName,
                        petPalEmoji = petPalEmoji,
                        streakDays = streakDays,
                        waterCount = waterCount,
                        waterTarget = waterTarget,
                        starBalance = starBalance,
                        nextAlarmText = nextAlarmText,
                        sleepStatusText = sleepStatusText,
                        isSleepLocked = isSleepLocked,
                        style = draft
                    )
                }

                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("1. Cozy Pastel & Theme Gradients 🎨", style = MaterialTheme.typography.titleMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(WidgetThemePreset.entries) { preset ->
                                    val selected = draft.preset == preset
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        border = BorderStroke(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                        ),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(18.dp))
                                            .clickable { draft = draft.copy(preset = preset) }
                                            .testTag("widget_preset_${preset.name}")
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(Color(preset.startHex), Color(preset.endHex))
                                                    )
                                                )
                                                .padding(horizontal = 14.dp, vertical = 12.dp)
                                        ) {
                                            Text(
                                                text = "${preset.emoji} ${preset.title}",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.Bold,
                                                color = if (preset.isDarkBackground) Color.White else Color(0xFF422110)
                                            )
                                        }
                                    }
                                }
                            }

                            Text("2. Corner Shape ✨", style = MaterialTheme.typography.titleMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                WidgetCornerStyle.entries.forEach { corner ->
                                    FilterChip(
                                        selected = draft.cornerStyle == corner,
                                        onClick = { draft = draft.copy(cornerStyle = corner) },
                                        label = { Text(corner.label) }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text("3. Mascot Badge, Charm & Speech Bubble 💬", style = MaterialTheme.typography.titleMedium)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(widgetBadgeEmojis) { emoji ->
                                    FilterChip(
                                        selected = draft.mascotBadgeEmoji == emoji,
                                        onClick = { draft = draft.copy(mascotBadgeEmoji = emoji) },
                                        label = { Text(emoji, style = MaterialTheme.typography.titleMedium) }
                                    )
                                }
                            }
                            Text("Cozy Corner Charm 🌸", style = MaterialTheme.typography.labelLarge)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(cozyStickerEmojis) { sticker ->
                                    FilterChip(
                                        selected = draft.cozyStickerEmoji == sticker,
                                        onClick = { draft = draft.copy(cozyStickerEmoji = sticker) },
                                        label = { Text(sticker, style = MaterialTheme.typography.titleMedium) },
                                        modifier = Modifier.testTag("widget_sticker_${cozyStickerEmojis.indexOf(sticker)}")
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = draft.customGreeting,
                                onValueChange = { draft = draft.copy(customGreeting = it.take(48)) },
                                label = { Text("Cozy Speech Bubble Message") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("widget_greeting_input")
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(quickGreetings) { sample ->
                                    SuggestionChip(
                                        onClick = { draft = draft.copy(customGreeting = sample) },
                                        label = { Text(sample) }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("4. Choose Cozy Widget Details 🧩", style = MaterialTheme.typography.titleMedium)
                            WidgetToggleRow("🐾 Pet Pal & Cozy Streak", draft.showPetCompanion) {
                                draft = draft.copy(showPetCompanion = it)
                            }
                            WidgetToggleRow("💧 Hydration Droplets", draft.showWater) {
                                draft = draft.copy(showWater = it)
                            }
                            WidgetToggleRow("⭐ Star Shop Balance", draft.showStars) {
                                draft = draft.copy(showStars = it)
                            }
                            WidgetToggleRow("🌙 Night Sleep Lock Status", draft.showSleepStatus) {
                                draft = draft.copy(showSleepStatus = it)
                            }
                            WidgetToggleRow("⏰ Next Morning Alarm", draft.showNextAlarm) {
                                draft = draft.copy(showNextAlarm = it)
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onSaveStyle(draft) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("save_widget_style_button")
                        ) {
                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Save & Refresh Cozy Widget ✨")
                        }
                        FilledTonalButton(
                            onClick = { onPinWidget(draft) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("pin_widget_button")
                        ) {
                            Icon(Icons.Rounded.PushPin, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Pin Widget to Android Home Screen 📌")
                        }
                        Text(
                            text = "Tip: You can also long-press your phone's Home Screen → Widgets → LifeBuddy anytime to place or resize your cozy widget!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun LiveWidgetPreviewFrame(
    childName: String,
    mascotName: String,
    petPalEmoji: String,
    streakDays: Int,
    waterCount: Int,
    waterTarget: Int,
    starBalance: Int,
    nextAlarmText: String,
    sleepStatusText: String,
    isSleepLocked: Boolean,
    style: WidgetStyleConfig
) {
    val preset = style.preset
    val isDark = preset.isDarkBackground
    val primaryText = if (isDark) Color.White else Color(0xFF422110)
    val secondaryText = if (isDark) Color(0xEBF4FAF6) else Color(0xD95C3018)
    val glassBg = if (isDark) Color(0x38FFFFFF) else Color(0xA6FFFFFF)
    val glassBorder = if (isDark) Color(0x52FFFFFF) else Color(0xD6FFFFFF)
    val accentText = Color(preset.accentHex)

    val filledDrops = waterCount.coerceIn(0, waterTarget.coerceAtLeast(1))
    val targetDrops = waterTarget.coerceIn(1, 4)
    val dropDots = buildString {
        repeat(filledDrops.coerceAtMost(targetDrops)) { append("💧") }
        repeat((targetDrops - filledDrops).coerceAtLeast(0)) { append("🫧") }
    }
    val badgeText = buildString {
        append(style.mascotBadgeEmoji)
        if (style.showPetCompanion && petPalEmoji.isNotBlank()) {
            append(petPalEmoji)
        }
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "COZY LIVE HOME SCREEN PREVIEW",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(style.cornerStyle.radiusDp.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(Color(preset.startHex), Color(preset.endHex))
                        )
                    )
                    .padding(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = glassBg,
                            border = BorderStroke(1.5.dp, glassBorder)
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.titleLarge,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$childName & $mascotName ${style.cozyStickerEmoji}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = primaryText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (style.showPetCompanion && streakDays > 0) {
                                Text(
                                    text = "🔥 $streakDays-day cozy streak",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accentText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = glassBg,
                            border = BorderStroke(1.5.dp, glassBorder)
                        ) {
                            Text(
                                text = "🎨",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = glassBg,
                        border = BorderStroke(1.dp, glassBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "💬 ${style.customGreeting.ifBlank { "Sip water & stay cozy! 🌸" }}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = secondaryText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }

                    val pills = buildList {
                        if (style.showWater) add(Triple("💧", "Water Cups", "$dropDots $waterCount/$waterTarget"))
                        if (style.showStars) add(Triple("⭐", "Star Shop", "$starBalance ⭐"))
                        if (style.showSleepStatus) add(Triple(if (isSleepLocked) "🔒" else "🌙", if (isSleepLocked) "Sleep Lock" else "Bedtime", sleepStatusText))
                        if (style.showNextAlarm) add(Triple("⏰", "Morning", nextAlarmText))
                    }

                    if (pills.isNotEmpty()) {
                        val topRow = pills.take(2)
                        val bottomRow = pills.drop(2).take(2)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            topRow.forEach { (emoji, label, value) ->
                                PreviewPill(emoji, label, value, glassBg, glassBorder, accentText, primaryText, Modifier.weight(1f))
                            }
                        }
                        if (bottomRow.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                bottomRow.forEach { (emoji, label, value) ->
                                    PreviewPill(emoji, label, value, glassBg, glassBorder, accentText, primaryText, Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewPill(
    emoji: String,
    label: String,
    value: String,
    glassBg: Color,
    glassBorder: Color,
    accentColor: Color,
    primaryColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = glassBg,
        border = BorderStroke(1.dp, glassBorder),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(emoji, style = MaterialTheme.typography.titleMedium)
            Column {
                Text(label, style = MaterialTheme.typography.labelSmall, color = accentColor, maxLines = 1)
                Text(value, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = primaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

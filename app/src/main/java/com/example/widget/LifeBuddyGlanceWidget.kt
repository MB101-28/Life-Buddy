package com.example.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.example.MainActivity
import com.example.R
import com.example.data.LocalPreferencesStore
import com.example.model.WidgetSnapshotData
import com.example.model.WidgetThemePreset

class LifeBuddyWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = LifeBuddyGlanceWidget()
}

class LifeBuddyGlanceWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(
            COMPACT_SIZE,
            WIDE_SIZE,
            EXPANDED_SIZE
        )
    )

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snapshot = runCatching {
            LocalPreferencesStore(context.applicationContext).getWidgetSnapshot()
        }.getOrElse { WidgetSnapshotData() }

        provideContent {
            LifeBuddyGlanceContent(context = context, snapshot = snapshot)
        }
    }

    @Composable
    private fun LifeBuddyGlanceContent(
        context: Context,
        snapshot: WidgetSnapshotData
    ) {
        val size = LocalSize.current
        val style = snapshot.styleConfig
        val preset = style.preset
        val isDarkBg = preset.isDarkBackground

        val bgDrawableRes = when (preset) {
            WidgetThemePreset.PEACH_MALLOW -> R.drawable.widget_bg_peach_mallow
            WidgetThemePreset.PASTEL_BERRY -> R.drawable.widget_bg_pastel_berry
            WidgetThemePreset.WARM_TEAHOUSE -> R.drawable.widget_bg_warm_teahouse
            WidgetThemePreset.FOREST_GLADE -> R.drawable.widget_bg_forest_glade
            WidgetThemePreset.STARRY_NIGHT -> R.drawable.widget_bg_starry_night
            WidgetThemePreset.SUNSHINE_POP -> R.drawable.widget_bg_sunshine_pop
            WidgetThemePreset.OCEAN_BREEZE -> R.drawable.widget_bg_ocean_breeze
            WidgetThemePreset.LAVENDER_CLOUD -> R.drawable.widget_bg_lavender_cloud
        }
        val glassCardRes = if (isDarkBg) {
            R.drawable.widget_card_glass_dark
        } else {
            R.drawable.widget_card_glass_light
        }

        val primaryTextColor = ColorProvider(
            if (isDarkBg) Color(0xFFFFFFFF) else Color(0xFF422110)
        )
        val secondaryTextColor = ColorProvider(
            if (isDarkBg) Color(0xEBF4FAF6) else Color(0xD95C3018)
        )
        val accentTextColor = ColorProvider(Color(preset.accentHex))

        val isCompactWidth = size.width < 220.dp
        val isTall = size.height >= 170.dp

        val openHomeIntent = launchIntent(context, "home")
        val openWaterIntent = launchIntent(context, "water_checkin")
        val openBoutiqueIntent = launchIntent(context, "boutique")
        val openBedtimeIntent = launchIntent(context, if (snapshot.isSleepLocked) "sleep_lock" else "bedtime")
        val openStudioIntent = launchIntent(context, "widget_studio")

        val filledDrops = snapshot.waterCount.coerceIn(0, snapshot.waterTarget.coerceAtLeast(1))
        val targetDrops = snapshot.waterTarget.coerceIn(1, 4)
        val dropDots = buildString {
            repeat(filledDrops.coerceAtMost(targetDrops)) { append("💧") }
            repeat((targetDrops - filledDrops).coerceAtLeast(0)) { append("🫧") }
        }

        val enabledChips = buildList {
            if (style.showWater) {
                add(
                    WidgetChipModel(
                        emoji = "💧",
                        label = "Water Cups",
                        value = if (isCompactWidth) "${snapshot.waterCount}/${snapshot.waterTarget}" else "$dropDots ${snapshot.waterCount}/${snapshot.waterTarget}",
                        intent = openWaterIntent
                    )
                )
            }
            if (style.showStars) {
                add(
                    WidgetChipModel(
                        emoji = "⭐",
                        label = "Star Shop",
                        value = "${snapshot.starBalance} ⭐",
                        intent = openBoutiqueIntent
                    )
                )
            }
            if (style.showSleepStatus) {
                add(
                    WidgetChipModel(
                        emoji = if (snapshot.isSleepLocked) "🔒" else "🌙",
                        label = if (snapshot.isSleepLocked) "Sleep Lock" else "Bedtime",
                        value = snapshot.sleepStatusText,
                        intent = openBedtimeIntent
                    )
                )
            }
            if (style.showNextAlarm) {
                add(
                    WidgetChipModel(
                        emoji = "⏰",
                        label = "Morning",
                        value = snapshot.nextAlarmText,
                        intent = openBedtimeIntent
                    )
                )
            }
        }

        val badgeText = buildString {
            append(style.mascotBadgeEmoji)
            if (style.showPetCompanion && snapshot.petPalEmoji.isNotBlank()) {
                append(snapshot.petPalEmoji)
            }
        }

        Box(
            modifier = GlanceModifier
                .fillMaxSize()
                .background(ImageProvider(bgDrawableRes))
                .cornerRadius(style.cornerStyle.radiusDp.dp)
                .clickable(actionStartActivity(openHomeIntent))
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = GlanceModifier.fillMaxSize(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                // Cozy Header Row: Mascot + Pet Badge, Title + Sticker, Streak Pill & Studio Edit
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically
                ) {
                    Box(
                        modifier = GlanceModifier
                            .background(ImageProvider(glassCardRes))
                            .cornerRadius(16.dp)
                            .padding(horizontal = 9.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = badgeText,
                            style = TextStyle(fontSize = if (isCompactWidth) 17.sp else 20.sp)
                        )
                    }
                    Spacer(GlanceModifier.width(9.dp))
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = "${snapshot.childName} & ${snapshot.mascotName} ${style.cozyStickerEmoji}",
                            style = TextStyle(
                                color = primaryTextColor,
                                fontSize = if (isCompactWidth) 13.sp else 15.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1
                        )
                        if (isCompactWidth) {
                            Text(
                                text = style.customGreeting,
                                style = TextStyle(
                                    color = secondaryTextColor,
                                    fontSize = 11.sp
                                ),
                                maxLines = 1
                            )
                        } else if (style.showPetCompanion && snapshot.streakDays > 0) {
                            Text(
                                text = "🔥 ${snapshot.streakDays}-day cozy streak",
                                style = TextStyle(
                                    color = accentTextColor,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 1
                            )
                        }
                    }
                    Box(
                        modifier = GlanceModifier
                            .background(ImageProvider(glassCardRes))
                            .cornerRadius(14.dp)
                            .clickable(actionStartActivity(openStudioIntent))
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "🎨",
                            style = TextStyle(fontSize = 13.sp)
                        )
                    }
                }

                if (!isCompactWidth) {
                    Spacer(GlanceModifier.height(7.dp))
                    // Cute Mascot Speech Bubble
                    Box(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .background(ImageProvider(glassCardRes))
                            .cornerRadius(14.dp)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = "💬 ${style.customGreeting}",
                            style = TextStyle(
                                color = secondaryTextColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            maxLines = 1
                        )
                    }
                }

                if (enabledChips.isNotEmpty()) {
                    Spacer(GlanceModifier.height(if (isTall) 10.dp else 7.dp))

                    if (isCompactWidth) {
                        val compactPair = enabledChips.take(2)
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Vertical.CenterVertically
                        ) {
                            compactPair.forEachIndexed { idx, chip ->
                                WidgetStatPill(
                                    chip = chip,
                                    glassCardRes = glassCardRes,
                                    primaryColor = primaryTextColor,
                                    accentColor = accentTextColor,
                                    modifier = GlanceModifier.defaultWeight()
                                )
                                if (idx == 0 && compactPair.size > 1) {
                                    Spacer(GlanceModifier.width(8.dp))
                                }
                            }
                        }
                    } else {
                        val topRow = enabledChips.take(2)
                        val bottomRow = enabledChips.drop(2).take(2)
                        Row(
                            modifier = GlanceModifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Vertical.CenterVertically
                        ) {
                            topRow.forEachIndexed { idx, chip ->
                                WidgetStatPill(
                                    chip = chip,
                                    glassCardRes = glassCardRes,
                                    primaryColor = primaryTextColor,
                                    accentColor = accentTextColor,
                                    modifier = GlanceModifier.defaultWeight()
                                )
                                if (idx == 0 && topRow.size > 1) {
                                    Spacer(GlanceModifier.width(8.dp))
                                }
                            }
                        }
                        if (bottomRow.isNotEmpty()) {
                            Spacer(GlanceModifier.height(6.dp))
                            Row(
                                modifier = GlanceModifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Vertical.CenterVertically
                            ) {
                                bottomRow.forEachIndexed { idx, chip ->
                                    WidgetStatPill(
                                        chip = chip,
                                        glassCardRes = glassCardRes,
                                        primaryColor = primaryTextColor,
                                        accentColor = accentTextColor,
                                        modifier = GlanceModifier.defaultWeight()
                                    )
                                    if (idx == 0 && bottomRow.size > 1) {
                                        Spacer(GlanceModifier.width(8.dp))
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
    private fun WidgetStatPill(
        chip: WidgetChipModel,
        glassCardRes: Int,
        primaryColor: ColorProvider,
        accentColor: ColorProvider,
        modifier: GlanceModifier = GlanceModifier
    ) {
        Row(
            modifier = modifier
                .background(ImageProvider(glassCardRes))
                .cornerRadius(16.dp)
                .clickable(actionStartActivity(chip.intent))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically
        ) {
            Text(
                text = chip.emoji,
                style = TextStyle(fontSize = 15.sp)
            )
            Spacer(GlanceModifier.width(6.dp))
            Column(modifier = GlanceModifier.defaultWeight()) {
                Text(
                    text = chip.label,
                    style = TextStyle(
                        color = accentColor,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium
                    ),
                    maxLines = 1
                )
                Text(
                    text = chip.value,
                    style = TextStyle(
                        color = primaryColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    maxLines = 1
                )
            }
        }
    }

    private fun launchIntent(context: Context, route: String): Intent =
        Intent(context, MainActivity::class.java).apply {
            putExtra(MainActivity.EXTRA_NAV_ROUTE, route)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }

    private data class WidgetChipModel(
        val emoji: String,
        val label: String,
        val value: String,
        val intent: Intent
    )

    companion object {
        private val COMPACT_SIZE = DpSize(140.dp, 110.dp)
        private val WIDE_SIZE = DpSize(240.dp, 120.dp)
        private val EXPANDED_SIZE = DpSize(300.dp, 190.dp)
    }
}

object LifeBuddyWidgetUpdater {

    suspend fun refreshAll(context: Context) {
        runCatching {
            LifeBuddyGlanceWidget().updateAll(context.applicationContext)
        }
    }

    suspend fun requestPin(context: Context): Boolean {
        return runCatching {
            val manager = GlanceAppWidgetManager(context.applicationContext)
            manager.requestPinGlanceAppWidget(
                receiver = LifeBuddyWidgetReceiver::class.java,
                preview = LifeBuddyGlanceWidget(),
                previewState = DpSize(280.dp, 155.dp)
            )
        }.getOrDefault(false)
    }
}

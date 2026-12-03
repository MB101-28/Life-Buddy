package com.example.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.model.AgeGroup
import com.example.model.CheckInPhotoRecord
import com.example.model.DashboardCardId
import com.example.model.FontScaleLevel
import com.example.model.LayoutDensity
import com.example.model.SystemHealthSnapshot
import com.example.model.ThemeId
import com.example.model.ThemeMode
import com.example.model.UserProfile
import com.example.ui.theme.LocalWellnessPalette
import com.example.ui.theme.lightSchemeFor
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun GuardianCustomizationTab(
    profile: UserProfile,
    onLivePreview: (UserProfile?) -> Unit,
    onSaveProfile: (UserProfile) -> Unit,
    onResetCategory: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var draft by remember(profile) { mutableStateOf(profile) }
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
                // Some photo pickers do not support persistable URI permissions; keep URI
            }
            draft = draft.copy(avatarPhotoUri = uri.toString())
            onLivePreview(draft)
        }
    }

    val emojiOptions = listOf("🌿", "🦊", "🐼", "🐸", "🦁", "🌻", "🚀", "🐬")
    val orderedCards = remember(draft.cardOrder) {
        (draft.cardOrder + DashboardCardId.entries.map { it.name }).distinct()
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Child Profile & App Header 👤", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(
                        value = draft.dashboardTitle,
                        onValueChange = {
                            draft = draft.copy(dashboardTitle = it.take(40))
                            onLivePreview(draft)
                        },
                        label = { Text("App Display Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.childName,
                        onValueChange = {
                            draft = draft.copy(childName = it.take(40))
                            onLivePreview(draft)
                        },
                        label = { Text("Child Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = draft.greetingText,
                        onValueChange = {
                            draft = draft.copy(greetingText = it.take(80))
                            onLivePreview(draft)
                        },
                        label = { Text("Dashboard Greeting") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Age Group (Sleep Advisory)", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(AgeGroup.entries) { ag ->
                            FilterChip(
                                selected = draft.resolvedAgeGroup() == ag,
                                onClick = {
                                    draft = draft.copy(ageGroup = ag.name)
                                    onLivePreview(draft)
                                },
                                label = { Text(ag.label) }
                            )
                        }
                    }
                    Text("Avatar Emoji or Profile Picture", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(emojiOptions) { em ->
                            FilterChip(
                                selected = draft.avatarEmoji == em && draft.avatarPhotoUri.isBlank(),
                                onClick = {
                                    draft = draft.copy(avatarEmoji = em, avatarPhotoUri = "")
                                    onLivePreview(draft)
                                },
                                label = { Text(em) }
                            )
                        }
                    }
                    FilledTonalButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Pick Profile Photo")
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
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Live Preview Theme & Colors 🎨", style = MaterialTheme.typography.titleMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(ThemeId.entries) { tid ->
                            val previewScheme = lightSchemeFor(tid)
                            val selected = draft.resolvedThemeId() == tid
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = previewScheme.primaryContainer,
                                modifier = Modifier
                                    .size(width = 132.dp, height = 88.dp)
                                    .border(
                                        width = if (selected) 3.dp else 1.dp,
                                        color = if (selected) previewScheme.primary else previewScheme.outline,
                                        shape = RoundedCornerShape(18.dp)
                                    )
                                    .clip(RoundedCornerShape(18.dp))
                                    .clickable {
                                        draft = draft.copy(themeId = tid.name)
                                        onLivePreview(draft)
                                    }
                                    .testTag("theme_card_${tid.name}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(10.dp),
                                    verticalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(previewScheme.primary)
                                        )
                                        Box(
                                            modifier = Modifier
                                                .size(16.dp)
                                                .clip(CircleShape)
                                                .background(previewScheme.secondary)
                                        )
                                        Text(tid.emoji)
                                    }
                                    Text(
                                        text = tid.displayName,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = previewScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }

                    Text("Appearance Mode", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeMode.entries.forEach { mode ->
                            FilterChip(
                                selected = draft.resolvedThemeMode() == mode,
                                onClick = {
                                    draft = draft.copy(themeMode = mode.name)
                                    onLivePreview(draft)
                                },
                                label = { Text(mode.displayName) }
                            )
                        }
                    }

                    Text("Font Size", style = MaterialTheme.typography.labelMedium)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(FontScaleLevel.entries) { fsl ->
                            FilterChip(
                                selected = draft.resolvedFontScale() == fsl,
                                onClick = {
                                    draft = draft.copy(fontScaleLevel = fsl.name)
                                    onLivePreview(draft)
                                },
                                label = { Text(fsl.displayName) }
                            )
                        }
                    }

                    Text("Dashboard Layout Density", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LayoutDensity.entries.forEach { ld ->
                            FilterChip(
                                selected = draft.resolvedDensity() == ld,
                                onClick = {
                                    draft = draft.copy(layoutDensity = ld.name)
                                    onLivePreview(draft)
                                },
                                label = { Text(ld.displayName) }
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Dashboard Cards & Order 📋", style = MaterialTheme.typography.titleMedium)
                    orderedCards.forEachIndexed { index, cardIdStr ->
                        val cardEnum = DashboardCardId.entries.firstOrNull { it.name == cardIdStr } ?: return@forEachIndexed
                        val visible = cardIdStr !in draft.hiddenCards
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${cardEnum.emoji} ${cardEnum.title}", modifier = Modifier.weight(1f))
                            IconButton(
                                onClick = {
                                    if (index > 0) {
                                        val mutable = orderedCards.toMutableList()
                                        mutable[index] = mutable[index - 1]
                                        mutable[index - 1] = cardIdStr
                                        draft = draft.copy(cardOrder = mutable)
                                        onLivePreview(draft)
                                    }
                                },
                                enabled = index > 0
                            ) {
                                Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move card up")
                            }
                            IconButton(
                                onClick = {
                                    if (index < orderedCards.lastIndex) {
                                        val mutable = orderedCards.toMutableList()
                                        mutable[index] = mutable[index + 1]
                                        mutable[index + 1] = cardIdStr
                                        draft = draft.copy(cardOrder = mutable)
                                        onLivePreview(draft)
                                    }
                                },
                                enabled = index < orderedCards.lastIndex
                            ) {
                                Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move card down")
                            }
                            Switch(
                                checked = visible,
                                onCheckedChange = { show ->
                                    val newHidden = if (show) draft.hiddenCards - cardIdStr else (draft.hiddenCards + cardIdStr).distinct()
                                    draft = draft.copy(hiddenCards = newHidden)
                                    onLivePreview(draft)
                                }
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { onResetCategory("THEME") },
                    modifier = Modifier.weight(1f).height(50.dp)
                ) {
                    Text("Reset Theme")
                }
                Button(
                    onClick = { onSaveProfile(draft) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_customization_button")
                ) {
                    Text("Apply & Save ✨")
                }
            }
        }
    }
}

@Composable
fun GuardianPrivacyPhotosTab(
    profile: UserProfile,
    photos: List<CheckInPhotoRecord>,
    allowMobileDataForAi: Boolean = false,
    onSetAllowMobileDataForAi: (Boolean) -> Unit = {},
    onSaveProfile: (UserProfile) -> Unit,
    onApprovePhoto: (CheckInPhotoRecord) -> Unit,
    onDeletePhoto: (CheckInPhotoRecord) -> Unit,
    onDeleteAllPhotos: () -> Unit,
    onUpdatePin: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    var newPin by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Privacy & Child Permissions 🔒", style = MaterialTheme.typography.titleMedium)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Require cup/bottle photo for water check-in")
                            Text(
                                "Never requires child's face or video.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = profile.requireWaterPhoto,
                            onCheckedChange = { onSaveProfile(profile.copy(requireWaterPhoto = it)) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-delete photo after parent review")
                            Text(
                                "Keeps device storage clean and private.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = profile.autoDeleteApprovedPhotos,
                            onCheckedChange = { onSaveProfile(profile.copy(autoDeleteApprovedPhotos = it)) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Allow child to change theme & sounds")
                            Text(
                                "Child can personalize colors from Settings.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = profile.allowChildThemeChange,
                            onCheckedChange = { onSaveProfile(profile.copy(allowChildThemeChange = it)) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Allow mobile data for Cloud AI 📶")
                            Text(
                                "Keep OFF to save data—AI stories, artwork & doc help will wait for Wi-Fi.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = allowMobileDataForAi,
                            onCheckedChange = onSetAllowMobileDataForAi,
                            modifier = Modifier.testTag("guardian_allow_mobile_data_ai_switch")
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Change Guardian PIN 🔑", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newPin,
                            onValueChange = { if (it.length <= 4 && it.all { c -> c.isDigit() }) newPin = it },
                            label = { Text("New 4-Digit PIN") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                onUpdatePin(newPin)
                                newPin = ""
                            },
                            enabled = newPin.length == 4,
                            modifier = Modifier.height(52.dp)
                        ) {
                            Text("Save PIN")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Local Cup Photo Check-Ins (${photos.size})", style = MaterialTheme.typography.titleMedium)
                if (photos.isNotEmpty()) {
                    TextButton(onClick = onDeleteAllPhotos) { Text("Delete All") }
                }
            }
        }

        if (photos.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "No water-cup photos stored on this device. All check-in photos remain strictly local and are never uploaded.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(photos, key = { it.id }) { photo ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AsyncImage(
                            model = File(photo.filePath),
                            contentDescription = "Local cup check-in photo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp)
                                .clip(RoundedCornerShape(14.dp))
                        )
                        val dateText = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
                            .format(Date(photo.capturedAtMillis))
                        Text("Captured $dateText • Stored privately on device", style = MaterialTheme.typography.bodyMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onApprovePhoto(photo) },
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Text(if (profile.autoDeleteApprovedPhotos) "Approve & Delete" else "Approve")
                            }
                            OutlinedButton(
                                onClick = { onDeletePhoto(photo) },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete photo")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GuardianHealthAndBackupTab(
    health: SystemHealthSnapshot,
    isGuestMode: Boolean = false,
    onRefreshHealth: () -> Unit,
    onBuildBackupJson: () -> String,
    onImportBackupJson: (String) -> Unit,
    onResetCategory: (String) -> Unit,
    onDeleteAllData: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalWellnessPalette.current
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(onBuildBackupJson().toByteArray())
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            if (!text.isNullOrBlank()) {
                onImportBackupJson(text)
            }
        }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("system_health_card")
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
                        Text("Background Reliability Center 🩺", style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = onRefreshHealth) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Refresh status")
                        }
                    }

                    HealthRow("Notifications Permission", health.notificationsGranted)
                    HealthRow("Exact Alarm Permission", health.exactAlarmAllowed)
                    HealthRow("Battery Optimization Uncapped", health.batteryOptimizationIgnored)

                    Text("• Active scheduled reminders: ${health.activeSchedulesCount}", style = MaterialTheme.typography.bodyMedium)
                    val nextTimeStr = health.nextAlarmTimeMillis?.let {
                        SimpleDateFormat("EEE, MMM d h:mm a", Locale.getDefault()).format(Date(it))
                    } ?: "None queued"
                    Text("• Next alarm: ${health.nextAlarmLabel ?: "—"} ($nextTimeStr)", style = MaterialTheme.typography.bodyMedium)

                    val lastNotifStr = health.lastNotificationMillis?.let {
                        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(it))
                    } ?: "No notifications triggered yet"
                    Text("• Last successful notification: $lastNotifStr", style = MaterialTheme.typography.bodyMedium)

                    val lastBootStr = health.lastBootRecoveryMillis?.let {
                        SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(it))
                    } ?: "Pending first maintenance/boot"
                    Text("• Last recovery (${health.lastRecoveryReason ?: "READY"}): $lastBootStr", style = MaterialTheme.typography.bodyMedium)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        if (!health.notificationsGranted) {
                            FilledTonalButton(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                        putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                    }
                                    context.startActivity(intent)
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Notification Settings") }
                        }
                        if (!health.exactAlarmAllowed && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            FilledTonalButton(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = Uri.parse("package:${context.packageName}")
                                    }
                                    context.startActivity(intent)
                                },
                                modifier = Modifier.weight(1f)
                            ) { Text("Exact Alarm Settings") }
                        }
                    }

                    if (!health.batteryOptimizationIgnored) {
                        Text(
                            text = "Note: Some Android manufacturers aggressively pause apps under strict battery optimization. LifeBuddy uses lightweight AlarmManager events without running foreground services.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Backup, Reset & Account 💾", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FilledTonalButton(
                            onClick = { exportLauncher.launch("lifebuddy_backup.json") },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export JSON")
                        }
                        FilledTonalButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Import JSON")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { onResetCategory("SCHEDULES") },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Reset Schedules") }
                        OutlinedButton(
                            onClick = { onResetCategory("ALL") },
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) { Text("Restore Defaults") }
                    }

                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isGuestMode) "Exit Guest Mode to Welcome Screen" else "Sign Out of Google Account"
                        )
                    }

                    Button(
                        onClick = { showDeleteConfirm = true },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(if (isGuestMode) "Delete All Local Data" else "Delete All Local & Cloud Data")
                    }
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete All Data?") },
            text = {
                Text("This permanently removes all saved schedules, routines, habit logs, local cup photos, and customizations for this account.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAllData()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Delete Everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun HealthRow(label: String, ok: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(
                imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = if (ok) "Ready" else "Action Needed",
                style = MaterialTheme.typography.labelMedium,
                color = if (ok) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
        }
    }
}

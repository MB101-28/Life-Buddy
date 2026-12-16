package com.example.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.example.ui.theme.LucideIcons
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.LifeBuddyRepository
import com.example.model.DailyHabitLog
import com.example.model.ScheduleItem
import com.example.model.ScheduleType
import com.example.model.UserProfile
import com.example.ui.motion.LocalMotionPolicy
import com.example.ui.motion.MotionSprings
import com.example.ui.theme.LocalWellnessPalette
import com.example.viewmodel.WaterVideoVerificationState
import java.io.File
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

internal class CaptureWaterVideoContract : ActivityResultContract<Uri, Boolean>() {
    override fun createIntent(context: Context, input: Uri): Intent {
        return Intent(MediaStore.ACTION_VIDEO_CAPTURE).apply {
            putExtra(MediaStore.EXTRA_OUTPUT, input)
            putExtra(MediaStore.EXTRA_DURATION_LIMIT, 15)
            putExtra(MediaStore.EXTRA_VIDEO_QUALITY, 0)
            addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Boolean {
        return resultCode == Activity.RESULT_OK
    }
}

@Composable
fun HydrationHubScreen(
    profile: UserProfile,
    schedules: List<ScheduleItem>,
    habitLogs: List<DailyHabitLog>,
    treeBuddyPending: Boolean,
    earnedPasscode: String?,
    onStartCheckIn: () -> Unit,
    onOpenPasscodeGate: () -> Unit,
    onSummonTreeBuddy: () -> Unit,
    onSnoozeReminder: (ScheduleItem) -> Unit,
    onLogMissedGently: () -> Unit,
    onOpenGuardianSchedules: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val todayKey = remember { LifeBuddyRepository.todayDateKey() }
    val todayLog = remember(habitLogs, todayKey) {
        habitLogs.firstOrNull { it.dateKey == todayKey } ?: DailyHabitLog(dateKey = todayKey)
    }
    val hydrationList = remember(schedules) {
        schedules.filter { it.resolvedType() == ScheduleType.HYDRATION }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                TreeBuddyReminderBanner(
                    isPending = treeBuddyPending,
                    earnedPasscode = earnedPasscode,
                    onOpenPasscodeGate = onOpenPasscodeGate,
                    onOpenWaterCheckIn = onStartCheckIn,
                    onSummonBreak = onSummonTreeBuddy
                )
            }

            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.waterSoft),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hydration_hero),
                            contentDescription = "Water glass illustration",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp)
                                .clip(RoundedCornerShape(20.dp))
                        )
                        val waterTarget = remember(schedules) {
                            schedules.count { it.resolvedType() == ScheduleType.HYDRATION && it.enabled }.coerceAtLeast(2)
                        }
                        val hubFill = (todayLog.waterCompletedCount.toFloat() / waterTarget.toFloat()).coerceIn(0.18f, 0.95f)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            AnimatedWaterGlass(
                                fillFraction = hubFill,
                                isVerified = todayLog.waterCompletedCount >= waterTarget,
                                modifier = Modifier.size(64.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = LucideIcons.Droplet,
                                        contentDescription = null,
                                        tint = palette.waterAccent,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = "Hydration Check-Ins",
                                        style = MaterialTheme.typography.headlineSmall
                                    )
                                }
                                Text(
                                    text = "Completed today: ${todayLog.waterCompletedCount} of $waterTarget • Record a full-glass drink clip or cup check to verify your break.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Button(
                            onClick = onStartCheckIn,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.waterAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("open_water_checkin_button")
                        ) {
                            Icon(LucideIcons.Droplet, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Start Water Check-In")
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
                    Text("Scheduled Water Reminders", style = MaterialTheme.typography.titleLarge)
                    FilledTonalButton(
                        onClick = onOpenGuardianSchedules,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Edit in Parent")
                    }
                }
            }

            items(hydrationList, key = { it.id }) { item ->
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = LucideIcons.Droplet,
                                contentDescription = null,
                                tint = palette.waterAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = "${item.formattedTime()} — ${item.label}",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = item.message.ifBlank { "Time for a refreshing water break!" },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (item.enabled) {
                            IconButton(
                                onClick = { onSnoozeReminder(item) },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Clock,
                                    contentDescription = "Snooze reminder"
                                )
                            }
                        } else {
                            Text(
                                text = "Paused",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Need to skip a break?", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "It's always okay to miss a reminder. Logging it gently keeps your schedule helpful without any penalty.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onLogMissedGently,
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Log Missed Break Gently (${todayLog.waterMissedCount} today)")
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = LucideIcons.ShieldCheck,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (profile.requireWaterPhoto) {
                                    "Guardian verification active: AI clip or cup vision check is required before completing."
                                } else {
                                    "AI verification required: record a drink clip or run Cup Vision to mark a break done."
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WaterCheckInScreen(
    requireCupPhoto: Boolean,
    videoVerificationState: WaterVideoVerificationState,
    isOnline: Boolean = true,
    onCreatePhotoTarget: () -> Pair<File, Uri>,
    onCreateVideoTarget: () -> Pair<File, Uri>,
    onDeleteTempVideo: (String) -> Unit,
    onVerifyWaterVideo: (ByteArray, String) -> Unit = { _, _ -> },
    onVerifyWaterVideoFile: ((String) -> Unit)? = null,
    onVerifyCupPhotoOffline: (String) -> Unit = {},
    onResetVideoVerification: () -> Unit,
    onOpenPasscodeGate: () -> Unit,
    onPhotoCaptured: () -> Unit,
    onCompleteCheckIn: () -> Unit,
    onLogMissed: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val palette = LocalWellnessPalette.current
    var capturedFilePath by remember { mutableStateOf<String?>(null) }
    var pendingFile by remember { mutableStateOf<File?>(null) }
    var pendingVideoFile by remember { mutableStateOf<File?>(null) }
    var permissionMessage by remember { mutableStateOf<String?>(null) }
    var pendingCaptureMode by remember { mutableStateOf("PHOTO") }

    val takePictureLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        val file = pendingFile
        if (success && file != null && file.exists() && file.length() > 0L) {
            capturedFilePath = file.absolutePath
            onPhotoCaptured()
            // Raw photo capture alone never bypasses verification; immediately run Cup Vision check
            onVerifyCupPhotoOffline(file.absolutePath)
        } else {
            file?.delete()
        }
    }

    val recordVideoLauncher = rememberLauncherForActivityResult(
        CaptureWaterVideoContract()
    ) { success ->
        val file = pendingVideoFile
        if (success && file != null && file.exists() && file.length() > 0L) {
            if (onVerifyWaterVideoFile != null) {
                onVerifyWaterVideoFile(file.absolutePath)
            } else {
                val bytes = try {
                    file.readBytes()
                } catch (_: Exception) {
                    ByteArray(0)
                }
                onDeleteTempVideo(file.absolutePath)
                onVerifyWaterVideo(bytes, "video/mp4")
            }
        } else {
            file?.let { onDeleteTempVideo(it.absolutePath) }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionMessage = null
            if (pendingCaptureMode == "VIDEO") {
                val (file, uri) = onCreateVideoTarget()
                pendingVideoFile = file
                recordVideoLauncher.launch(uri)
            } else {
                val (file, uri) = onCreatePhotoTarget()
                pendingFile = file
                takePictureLauncher.launch(uri)
            }
        } else {
            permissionMessage = "Camera permission is needed to capture your water cup or glass clip."
        }
    }

    val launchLiveVideoCapture = {
        pendingCaptureMode = "VIDEO"
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        if (granted) {
            val (file, uri) = onCreateVideoTarget()
            pendingVideoFile = file
            recordVideoLauncher.launch(uri)
        } else {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val videoVerified = videoVerificationState is WaterVideoVerificationState.Verified

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Water Check-In") },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(LucideIcons.ArrowLeft, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(palette.waterSoft, MaterialTheme.colorScheme.background)
                    )
                )
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 540.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AnimatedWaterGlass(
                    fillFraction = if (videoVerified) 0.92f else 0.58f,
                    isVerified = videoVerified,
                    modifier = Modifier.size(152.dp)
                )

                Text(
                    text = "Time for a refreshing water break!",
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.primary
                )

                Text(
                    text = "Show a full glass of water and drink until it is empty, or verify your cup photo so AI confirms your break and unlocks your 4-digit Passcode.",
                    style = MaterialTheme.typography.bodyLarge,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_verification_card")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(LucideIcons.Video, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Text("Live Full-Glass Video Check (Passcode Reward)", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "Record a live clip (up to 15s) showing a full cup or glass at the start and finishing until empty. Automatically uses Smart AI or On-Device Cup Vision.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        when (videoVerificationState) {
                            is WaterVideoVerificationState.Analyzing -> {
                                BuddyLoadingVisual(
                                    kind = BuddyLoadingKind.HEALTH_SYNC,
                                    label = if (isOnline) {
                                        "Checking your cup clip..."
                                    } else {
                                        "Running on-device cup vision check..."
                                    },
                                    subtitle = "Making sure your glass is clear and verified",
                                    compact = true
                                )
                            }
                            is WaterVideoVerificationState.Verified -> {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = LucideIcons.CircleCheck,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = if (videoVerificationState.usedOfflineVision) {
                                                    "Full Glass Verified (On-Device Cup Vision)"
                                                } else {
                                                    "Full Glass Verified by AI"
                                                },
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Text(
                                            text = videoVerificationState.feedback,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                horizontalArrangement = Arrangement.Center,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    imageVector = LucideIcons.Key,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    text = "Tree Buddy Passcode: ${videoVerificationState.earnedPasscode}",
                                                    style = MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    textAlign = TextAlign.Center,
                                                    modifier = Modifier.testTag("earned_water_passcode_text")
                                                )
                                            }
                                        }
                                        Button(
                                            onClick = onOpenPasscodeGate,
                                            modifier = Modifier.fillMaxWidth().height(48.dp)
                                        ) {
                                            Icon(LucideIcons.TreePine, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Enter Passcode in Tree Buddy")
                                        }
                                    }
                                }
                            }
                            is WaterVideoVerificationState.NeedsRetry -> {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = palette.sunSoft,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Almost there! Let's re-check your glass",
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Text(
                                            text = "• Full glass at start: ${if (videoVerificationState.startedFull) "Yes" else "Show a fuller glass"}\n" +
                                                "• Finished until empty: ${if (videoVerificationState.finishedEmpty) "Yes" else "Finish the water inside"}",
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                        Text(
                                            text = videoVerificationState.feedback,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        OutlinedButton(
                                            onClick = onResetVideoVerification,
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("Try Another Clip")
                                        }
                                    }
                                }
                            }
                            is WaterVideoVerificationState.DuplicateClip -> {
                                AnimatedVisibility(
                                    visible = true,
                                    enter = fadeIn() + expandVertically()
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = palette.sunSoft,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("duplicate_water_video_card")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = "We already saw this water clip",
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = videoVerificationState.message,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface
                                            )
                                            Button(
                                                onClick = {
                                                    onResetVideoVerification()
                                                    launchLiveVideoCapture()
                                                },
                                                colors = ButtonDefaults.buttonColors(containerColor = palette.waterAccent),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("retry_fresh_water_video_button")
                                            ) {
                                                Icon(LucideIcons.Video, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Record Fresh Glass")
                                            }
                                        }
                                    }
                                }
                            }
                            is WaterVideoVerificationState.Error -> {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = videoVerificationState.message,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onErrorContainer
                                        )
                                        OutlinedButton(
                                            onClick = onResetVideoVerification,
                                            modifier = Modifier.height(48.dp)
                                        ) {
                                            Text("Dismiss")
                                        }
                                    }
                                }
                            }
                            WaterVideoVerificationState.Idle -> Unit
                        }

                        Button(
                            onClick = launchLiveVideoCapture,
                            colors = ButtonDefaults.buttonColors(containerColor = palette.waterAccent),
                            enabled = videoVerificationState !is WaterVideoVerificationState.Analyzing,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .testTag("record_water_video_button")
                        ) {
                            Icon(LucideIcons.Video, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Record Live Water Clip", style = MaterialTheme.typography.titleSmall)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = LucideIcons.ShieldCheck,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Live camera only • Repeat clips are blocked automatically",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                capturedFilePath?.let { photoPath ->
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AsyncImage(
                                model = File(photoPath),
                                contentDescription = "Captured water cup photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(160.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = LucideIcons.Lock,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Cup photo saved privately on this device",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (videoVerificationState !is WaterVideoVerificationState.Verified) {
                                FilledTonalButton(
                                    onClick = { onVerifyCupPhotoOffline(photoPath) },
                                    enabled = videoVerificationState !is WaterVideoVerificationState.Analyzing,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("verify_cup_photo_offline_button")
                                ) {
                                    Icon(LucideIcons.Camera, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Re-Run Cup Vision Verification")
                                }
                            }
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(LucideIcons.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                            Text("Privacy & Safety Promise", style = MaterialTheme.typography.titleMedium)
                        }
                        Text(
                            text = "• Live camera only: point the camera at your cup or glass when drinking—keep clips short (under 15s).\n" +
                                "• Water clips are deleted automatically right after checking—only an anonymous clip fingerprint stays on this device so the same clip isn't reused.\n" +
                                "• Cup photos stay inside private device storage only.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                permissionMessage?.takeIf { it.isNotBlank() }?.let { permMsg ->
                    Text(
                        text = permMsg,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }

                FilledTonalButton(
                    onClick = {
                        pendingCaptureMode = "PHOTO"
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.CAMERA
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            val (file, uri) = onCreatePhotoTarget()
                            pendingFile = file
                            takePictureLauncher.launch(uri)
                        } else {
                            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("take_cup_photo_button")
                ) {
                    Icon(LucideIcons.Camera, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (capturedFilePath == null) {
                            "Snap Cup Photo for AI Vision Check"
                        } else {
                            "Retake Cup Photo"
                        }
                    )
                }

                if (videoVerified) {
                    Button(
                        onClick = onCompleteCheckIn,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp)
                            .testTag("mark_water_done_button")
                    ) {
                        Icon(LucideIcons.Check, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Complete Verified Water Break",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("water_verification_required_notice")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = LucideIcons.ShieldCheck,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = "Water breaks unlock once AI verifies your live glass clip or cup photo above.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = onLogMissed,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("water_skip_gently_button")
                ) {
                    Text("Maybe Later (Log Gently)")
                }
            }
        }
    }
}

@Composable
private fun AnimatedWaterGlass(
    fillFraction: Float = 0.58f,
    isVerified: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val motionPolicy = LocalMotionPolicy.current
    val animatedFill by animateFloatAsState(
        targetValue = fillFraction.coerceIn(0.15f, 0.95f),
        animationSpec = if (motionPolicy.isReduced) MotionSprings.ReducedFade else MotionSprings.CharacterBounce,
        label = "waterFillHeight"
    )
    val phase = if (motionPolicy.enableParallaxWaves) {
        val transition = rememberInfiniteTransition(label = "waterWave")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(2200),
                repeatMode = RepeatMode.Restart
            ),
            label = "wavePhase"
        ).value
    } else {
        0f
    }

    val glassBorder = MaterialTheme.colorScheme.primary
    val waterColor = palette.waterAccent

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val insetX = w * 0.18f
        val topY = h * 0.14f
        val bottomY = h * 0.88f
        val glassSpanY = (bottomY - topY).coerceAtLeast(10f)
        val waterTop = bottomY - glassSpanY * animatedFill
        val span = (w - 2 * insetX - 8f).coerceAtLeast(8f)
        val steps = if (motionPolicy.enableParallaxWaves) 22 else 8

        if (motionPolicy.enableSecondaryGlows && isVerified) {
            drawCircle(
                color = waterColor.copy(alpha = 0.18f),
                radius = w * 0.46f,
                center = Offset(w * 0.5f, h * 0.52f)
            )
        }

        if (motionPolicy.enableParallaxWaves) {
            val backWave = Path().apply {
                moveTo(insetX + 4f, waterTop)
                for (i in 0..steps) {
                    val x = insetX + 4f + (span * i / steps)
                    val y = waterTop - 3f + sin(-phase * 1.1f + i * 0.4f + 1.4f) * (h * 0.032f)
                    lineTo(x, y)
                }
                lineTo(w - insetX - 4f, bottomY - 6f)
                lineTo(insetX + 4f, bottomY - 6f)
                close()
            }
            drawPath(path = backWave, color = waterColor.copy(alpha = 0.36f))
        }

        val wavePath = Path().apply {
            moveTo(insetX + 4f, waterTop)
            for (i in 0..steps) {
                val x = insetX + 4f + (span * i / steps)
                val amp = if (motionPolicy.enableParallaxWaves) h * 0.038f else 0f
                val y = waterTop + sin(phase + i * 0.46f) * amp
                lineTo(x, y)
            }
            lineTo(w - insetX - 4f, bottomY - 6f)
            lineTo(insetX + 4f, bottomY - 6f)
            close()
        }
        drawPath(path = wavePath, color = waterColor.copy(alpha = 0.78f))

        // Effervescent rising bubbles inside filled liquid
        if (motionPolicy.enableInfiniteAmbient && animatedFill > 0.2f) {
            val bubbleCount = if (motionPolicy.isFullAaa) 6 else 3
            for (b in 0 until bubbleCount) {
                val frac = ((phase / (2f * PI.toFloat())) + b * (1f / bubbleCount)) % 1f
                val bx = insetX + 12f + span * (0.18f + (b % 4) * 0.21f) + cos(phase + b) * 3f
                val by = bottomY - 10f - (bottomY - waterTop - 12f).coerceAtLeast(4f) * frac
                if (by > waterTop + 6f) {
                    drawCircle(
                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.65f * (1f - frac * 0.5f)),
                        radius = (w * 0.022f).coerceAtLeast(2.5f),
                        center = Offset(bx, by)
                    )
                }
            }
        }

        // Specular highlight bar inside left glass edge
        drawLine(
            color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.45f),
            start = Offset(insetX + w * 0.07f, topY + h * 0.08f),
            end = Offset(insetX + w * 0.07f, bottomY - h * 0.08f),
            strokeWidth = (w * 0.025f).coerceAtLeast(2f),
            cap = androidx.compose.ui.graphics.StrokeCap.Round
        )

        drawRoundRect(
            color = glassBorder,
            topLeft = Offset(insetX, topY),
            size = Size(w - 2 * insetX, bottomY - topY),
            cornerRadius = CornerRadius(24f, 24f),
            style = Stroke(width = (w * 0.042f).coerceIn(3f, 6.dp.toPx()))
        )
    }
}

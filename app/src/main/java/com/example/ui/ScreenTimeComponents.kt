package com.example.ui

import android.Manifest
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.ACTIVITY_RESET_REQUIRED_SECONDS
import com.example.model.DailyScreenTimeState
import com.example.model.MascotConfig
import com.example.model.MascotMood
import com.example.model.ScreenResetActivity
import com.example.model.formatMinutesAsHoursAndMinutes
import com.example.ui.theme.LocalWellnessPalette
import com.example.viewmodel.ActivityVideoVerificationState
import kotlinx.coroutines.delay
import java.io.File

@Composable
fun ScreenTimeDashboardCard(
    screenTime: DailyScreenTimeState,
    onAddOutsideMinutes: (Int) -> Unit,
    onOpenResetChallenge: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val animatedRatio by animateFloatAsState(
        targetValue = screenTime.usageFraction,
        animationSpec = spring(stiffness = 200f),
        label = "screenTimeRatio"
    )

    val containerColor = when {
        screenTime.isLimitReached -> MaterialTheme.colorScheme.errorContainer
        screenTime.usageFraction >= 0.75f -> palette.sunSoft
        else -> MaterialTheme.colorScheme.surface
    }

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("screen_time_dashboard_card")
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HourglassTop,
                        contentDescription = "Screen time budget",
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Text("Daily Screen Time ⏳", style = MaterialTheme.typography.titleMedium)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "${formatMinutesAsHoursAndMinutes(screenTime.usedMinutes)} / ${formatMinutesAsHoursAndMinutes(screenTime.clampedLimitMinutes)}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animatedRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(8.dp))
            )

            Text(
                text = if (screenTime.isLimitReached) {
                    "Daily limit reached! Film a 10-minute healthy activity challenge to remove screen time 🎬🌱"
                } else {
                    "${formatMinutesAsHoursAndMinutes(screenTime.remainingMinutes)} left today (max 5h cap) • ${screenTime.resetsEarnedToday} reset(s) earned"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = { onAddOutsideMinutes(15) },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("+15m")
                }
                OutlinedButton(
                    onClick = { onAddOutsideMinutes(30) },
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("+30m")
                }
                Button(
                    onClick = onOpenResetChallenge,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("open_screen_reset_button")
                ) {
                    Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("10m Reset 🎬")
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScreenTimeResetScreen(
    mascot: MascotConfig,
    screenTime: DailyScreenTimeState,
    verificationState: ActivityVideoVerificationState,
    isOnline: Boolean = true,
    onCreateVideoTarget: () -> Pair<File, Uri>,
    onDeleteTempVideo: (String) -> Unit,
    onVerifyActivityVideo: (ByteArray, String, ScreenResetActivity) -> Unit,
    onResetVerification: () -> Unit,
    onCompleteReset: (ScreenResetActivity) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val palette = LocalWellnessPalette.current

    var selectedActivity by remember { mutableStateOf(ScreenResetActivity.STRETCHING) }
    var remainingSeconds by remember { mutableIntStateOf(ACTIVITY_RESET_REQUIRED_SECONDS) }
    var isTimerRunning by remember { mutableStateOf(false) }
    var pendingVideoFile by remember { mutableStateOf<File?>(null) }
    var permissionMessage by remember { mutableStateOf<String?>(null) }

    val timerCompleted = remainingSeconds <= 0

    LaunchedEffect(isTimerRunning) {
        while (isTimerRunning && remainingSeconds > 0) {
            delay(1_000L)
            remainingSeconds = (remainingSeconds - 1).coerceAtLeast(0)
            if (remainingSeconds == 0) {
                isTimerRunning = false
            }
        }
    }

    val recordVideoLauncher = rememberLauncherForActivityResult(
        CaptureWaterVideoContract()
    ) { success ->
        val file = pendingVideoFile
        if (success && file != null && file.exists() && file.length() > 0L) {
            val bytes = try {
                file.readBytes()
            } catch (_: Exception) {
                ByteArray(0)
            }
            onDeleteTempVideo(file.absolutePath)
            onVerifyActivityVideo(bytes, "video/mp4", selectedActivity)
        } else {
            file?.let { onDeleteTempVideo(it.absolutePath) }
        }
    }

    val pickVideoLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri) ?: "video/mp4"
            val bytes = try {
                context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: ByteArray(0)
            } catch (_: Exception) {
                ByteArray(0)
            }
            onVerifyActivityVideo(bytes, mime, selectedActivity)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionMessage = null
            val (file, uri) = onCreateVideoTarget()
            pendingVideoFile = file
            recordVideoLauncher.launch(uri)
        } else {
            permissionMessage = "Camera permission is needed to film your short activity check-in clip."
        }
    }

    val videoVerified = verificationState is ActivityVideoVerificationState.Verified
    val mins = remainingSeconds / 60
    val secs = remainingSeconds % 60
    val timerRatio = 1f - (remainingSeconds.toFloat() / ACTIVITY_RESET_REQUIRED_SECONDS.toFloat())

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("10-Min Activity Reset 🎬") },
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
                .background(
                    Brush.verticalGradient(
                        listOf(palette.heroStart.copy(alpha = 0.25f), MaterialTheme.colorScheme.background)
                    )
                )
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                MascotPortraitView(
                    config = mascot,
                    mood = if (timerCompleted && videoVerified) MascotMood.THRIVING else MascotMood.CHEERFUL,
                    modifier = Modifier.size(116.dp)
                )

                Text(
                    text = "Earn a Fresh Screen Time Reset! 🌟",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Used today: ${formatMinutesAsHoursAndMinutes(screenTime.usedMinutes)} of ${formatMinutesAsHoursAndMinutes(screenTime.clampedLimitMinutes)}. Complete a 10-minute healthy activity timer AND film a short check-in clip for Gemini!",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Text("1. Pick Your 10-Minute Activity", style = MaterialTheme.typography.titleMedium)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ScreenResetActivity.entries) { act ->
                        FilterChip(
                            selected = selectedActivity == act,
                            onClick = { selectedActivity = act },
                            label = { Text("${act.emoji} ${act.title}") },
                            modifier = Modifier.testTag("reset_activity_${act.name}")
                        )
                    }
                }

                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ten_min_timer_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("2. 10-Minute Activity Timer ⏱️", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "%02d:%02d".format(mins, secs),
                            style = MaterialTheme.typography.displayMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (timerCompleted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.testTag("ten_min_timer_text")
                        )
                        LinearProgressIndicator(
                            progress = { timerRatio.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(10.dp)
                                .clip(RoundedCornerShape(8.dp))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { isTimerRunning = !isTimerRunning },
                                enabled = !timerCompleted,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("ten_min_timer_toggle")
                            ) {
                                Icon(
                                    imageVector = if (isTimerRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    when {
                                        timerCompleted -> "10m Complete ✅"
                                        isTimerRunning -> "Pause"
                                        remainingSeconds < ACTIVITY_RESET_REQUIRED_SECONDS -> "Resume"
                                        else -> "Start 10m Timer"
                                    }
                                )
                            }
                        }
                    }
                }

                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activity_clip_card")
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("3. Short Activity Check-In Clip 🎥", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Film up to 15 seconds showing ${selectedActivity.promptHint}. Works online with Gemini OR offline with On-Device Vision, and deletes right away for privacy.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        when (verificationState) {
                            is ActivityVideoVerificationState.Analyzing -> {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Text(
                                        if (isOnline) "Fast 4-frame Flash-Lite check with ${mascot.name}... ⚡🎬"
                                        else "On-Device Offline Vision is checking your activity clip... ✈️"
                                    )
                                }
                            }
                            is ActivityVideoVerificationState.Verified -> {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (verificationState.usedOfflineVision) {
                                            "✅ Activity Verified (On-Device Offline Vision ✈️)! ${verificationState.feedback}"
                                        } else {
                                            "✅ Activity Verified! ${verificationState.feedback}"
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }
                            is ActivityVideoVerificationState.NeedsRetry -> {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = palette.sunSoft,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(verificationState.feedback, style = MaterialTheme.typography.bodyMedium)
                                        OutlinedButton(onClick = onResetVerification) {
                                            Text("Try Another Clip")
                                        }
                                    }
                                }
                            }
                            is ActivityVideoVerificationState.DuplicateClip -> {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = palette.sunSoft,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("duplicate_activity_video_card")
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "Oops! We already saw that activity clip 🎬✨",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = verificationState.message,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        OutlinedButton(onClick = onResetVerification) {
                                            Text("Record Fresh Activity")
                                        }
                                    }
                                }
                            }
                            is ActivityVideoVerificationState.Error -> {
                                Text(
                                    text = verificationState.message,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            ActivityVideoVerificationState.Idle -> Unit
                        }

                        if (!permissionMessage.isNullOrBlank()) {
                            Text(
                                text = permissionMessage!!,
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilledTonalButton(
                                onClick = {
                                    cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                                },
                                enabled = verificationState !is ActivityVideoVerificationState.Analyzing,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("record_activity_clip_button")
                            ) {
                                Icon(Icons.Rounded.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Record Clip")
                            }
                            OutlinedButton(
                                onClick = {
                                    pickVideoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                    )
                                },
                                enabled = verificationState !is ActivityVideoVerificationState.Analyzing,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("pick_activity_clip_button")
                            ) {
                                Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pick Clip")
                            }
                        }
                    }
                }

                Button(
                    onClick = { onCompleteReset(selectedActivity) },
                    enabled = timerCompleted && videoVerified,
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("complete_screen_reset_button")
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        when {
                            timerCompleted && videoVerified -> "Remove Today's Screen Time 🎉"
                            !timerCompleted && !videoVerified -> "Finish 10m Timer + Activity Clip First"
                            !timerCompleted -> "Wait for 10m Timer to Finish ⏱️"
                            else -> "Verify Short Activity Clip First 🎥"
                        }
                    )
                }
            }
        }
    }
}

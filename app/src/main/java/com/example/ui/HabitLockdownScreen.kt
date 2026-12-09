package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.HabitLockdownConfig
import com.example.model.HabitLockdownState
import com.example.model.PasscodeVerifyResult
import com.example.model.RotatingPasscodeState
import com.example.model.formatChildPasscodeStatusBadge
import com.example.model.maskEmailAddress
import com.example.ui.theme.LocalWellnessPalette
import com.example.ui.theme.LucideIcons
import kotlinx.coroutines.delay

@Composable
fun HabitLockdownScreen(
    childName: String,
    lockdownConfig: HabitLockdownConfig,
    lockdownState: HabitLockdownState,
    rotatingPasscodeState: RotatingPasscodeState = RotatingPasscodeState(),
    onVerifyRotatingUnlock: (String) -> PasscodeVerifyResult = { PasscodeVerifyResult.Cooldown(15) },
    onResendEmail: () -> Unit,
    onEmergencyCall: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = true) {}

    val palette = LocalWellnessPalette.current
    var codeInput by remember { mutableStateOf("") }
    var codeError by remember { mutableStateOf<String?>(null) }
    var resendCooldownSec by remember { mutableIntStateOf(0) }

    val maskedEmail = maskEmailAddress(rotatingPasscodeState.resolvedRecipientEmail)

    LaunchedEffect(resendCooldownSec) {
        if (resendCooldownSec > 0) {
            delay(1_000L)
            resendCooldownSec -= 1
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                        palette.creamSurface,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("habit_lockdown_screen"),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.size(88.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = LucideIcons.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.size(40.dp)
                    )
                }
            }

            Text(
                text = "Habit Lockdown Active",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Hey $childName, LifeBuddy and protected apps are paused until your Parent enters today's rotating passcode (#${rotatingPasscodeState.rotationSequence}).",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Why it locked (${lockdownState.missedCountToday}/${lockdownConfig.clampedThreshold} missed today):",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = lockdownState.lockReason.ifBlank { "Missed required hydration or habit check-ins today." },
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = palette.waterSoft,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = LucideIcons.Mail,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = rotatingPasscodeState.lastEmailStatus.ifBlank {
                                    formatChildPasscodeStatusBadge(rotatingPasscodeState)
                                },
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Enter 6-Digit Parent Passcode",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (rotatingPasscodeState.isEmailDeliveredForCurrentCode) {
                            "Emailed to $maskedEmail. Codes expire automatically right after unlock."
                        } else {
                            "Target parent email: $maskedEmail. If email setup is still pending, check Parent Cloud Vault or Guardian Mode."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { raw ->
                            if (raw.length <= 6 && raw.all { it.isDigit() }) {
                                codeInput = raw
                                codeError = null
                            }
                        },
                        label = { Text("6-Digit Rotating Passcode") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lockdown_email_code_input")
                    )

                    if (!codeError.isNullOrBlank()) {
                        Text(
                            text = codeError!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Button(
                        onClick = {
                            when (val res = onVerifyRotatingUnlock(codeInput)) {
                                is PasscodeVerifyResult.Valid -> {
                                    codeInput = ""
                                    codeError = null
                                }
                                is PasscodeVerifyResult.Invalid -> {
                                    codeInput = ""
                                    codeError = "Wrong code (${res.attemptsRemaining} tries left before auto-rotation)."
                                }
                                is PasscodeVerifyResult.Cooldown -> {
                                    codeInput = ""
                                    codeError = "Cooldown active — wait ${res.remainingSeconds}s and check $maskedEmail."
                                }
                                is PasscodeVerifyResult.AutoRotatedAfterFailures -> {
                                    codeInput = ""
                                    codeError = "Auto-rotated & sent to $maskedEmail."
                                }
                            }
                        },
                        enabled = codeInput.length == 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("lockdown_unlock_code_button")
                    ) {
                        Icon(LucideIcons.Unlock, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Unlock with Parent Passcode")
                    }

                    FilledTonalButton(
                        onClick = {
                            onResendEmail()
                            resendCooldownSec = 30
                            codeError = "Requested fresh code #${rotatingPasscodeState.rotationSequence + 1} for $maskedEmail — check status above."
                        },
                        enabled = resendCooldownSec == 0,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("lockdown_resend_email_button")
                    ) {
                        Icon(LucideIcons.RefreshCw, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (resendCooldownSec > 0) {
                                "Rotate & Email in ${resendCooldownSec}s"
                            } else {
                                "Rotate & Email New Code"
                            }
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onEmergencyCall,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("lockdown_emergency_call_button")
            ) {
                Icon(LucideIcons.Phone, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Emergency Phone Call")
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = LucideIcons.Droplet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Tip: Finish water breaks & habits on time to protect your streak.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

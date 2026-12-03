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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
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
import com.example.model.isValidEmailFormat
import com.example.ui.theme.LocalWellnessPalette
import kotlinx.coroutines.delay

@Composable
fun HabitLockdownScreen(
    childName: String,
    lockdownConfig: HabitLockdownConfig,
    lockdownState: HabitLockdownState,
    onUnlockWithCode: (String) -> Boolean,
    onResendEmail: () -> Unit,
    onUnlockWithParentPin: (String) -> Boolean,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = true) {}

    val palette = LocalWellnessPalette.current
    var codeInput by remember { mutableStateOf("") }
    var codeError by remember { mutableStateOf<String?>(null) }
    var showParentPinDialog by remember { mutableStateOf(false) }
    var resendCooldownSec by remember { mutableIntStateOf(0) }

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
                    Text("🔐", style = MaterialTheme.typography.displayMedium)
                }
            }

            Text(
                text = "Habit Lockdown Active 🔐💧",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Hey $childName, LifeBuddy paused until a Parent / Guardian enters the unlock passcode.",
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
                                imageVector = Icons.Rounded.Email,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = lockdownState.lastEmailStatus.ifBlank {
                                    if (isValidEmailFormat(lockdownConfig.guardianEmail)) {
                                        "Check your guardian's inbox for the 6-digit unlock passcode."
                                    } else {
                                        "No guardian email set — unlock offline with your 4-Digit Parent PIN."
                                    }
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
                        text = "Enter 6-Digit Email Passcode 📧",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { raw ->
                            if (raw.length <= 6 && raw.all { it.isDigit() }) {
                                codeInput = raw
                                codeError = null
                            }
                        },
                        label = { Text("6-Digit Guardian Passcode") },
                        placeholder = { Text("123456") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                            val ok = onUnlockWithCode(codeInput)
                            if (!ok) {
                                codeError = "That 6-digit passcode didn't match. Check your email or ask a parent!"
                            }
                        },
                        enabled = codeInput.length == 6,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("lockdown_unlock_code_button")
                    ) {
                        Icon(Icons.Rounded.LockOpen, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Unlock with Email Passcode ✨")
                    }

                    if (isValidEmailFormat(lockdownConfig.guardianEmail)) {
                        FilledTonalButton(
                            onClick = {
                                onResendEmail()
                                resendCooldownSec = 30
                            },
                            enabled = resendCooldownSec == 0,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("lockdown_resend_email_button")
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (resendCooldownSec > 0) {
                                    "Resend Code in ${resendCooldownSec}s 📧"
                                } else {
                                    "Resend Unlock Code to Email 📧"
                                }
                            )
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { showParentPinDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("lockdown_parent_pin_button")
            ) {
                Icon(Icons.Rounded.Lock, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Unlock with Offline 4-Digit Parent PIN 🔐")
            }

            Text(
                text = "💧 Tip: Finish water breaks & habits on time to protect your streak!",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }

    if (showParentPinDialog) {
        var pin by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showParentPinDialog = false },
            title = { Text("Guardian Offline Unlock 🔐") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Enter your 4-digit Parent PIN to unlock LifeBuddy immediately without internet or email. (Default: 1234)",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { raw ->
                            if (raw.length <= 4 && raw.all { it.isDigit() }) {
                                pin = raw
                                pinError = null
                            }
                        },
                        label = { Text("4-Digit Parent PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("lockdown_pin_input")
                    )
                    if (!pinError.isNullOrBlank()) {
                        Text(
                            text = pinError!!,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (onUnlockWithParentPin(pin)) {
                            showParentPinDialog = false
                        } else {
                            pinError = "Incorrect 4-digit PIN."
                        }
                    },
                    enabled = pin.length == 4,
                    modifier = Modifier.testTag("lockdown_pin_confirm")
                ) {
                    Text("Unlock App 🔓")
                }
            },
            dismissButton = {
                TextButton(onClick = { showParentPinDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

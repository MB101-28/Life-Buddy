package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.isValidEmailFormat
import com.example.model.maskEmailAddress
import com.example.ui.motion.rememberHapticChoreographer
import com.example.ui.theme.LocalWellnessPalette
import com.example.ui.theme.LucideIcons

@Composable
fun ParentPasscodeEmailCard(
    currentEmail: String,
    isEmailDelivered: Boolean = false,
    lastEmailStatus: String = "",
    testTagPrefix: String = "parent_email",
    subtitle: String = "6-digit parent unlock passcodes and bedtime alerts are delivered here.",
    showSendCodeButton: Boolean = true,
    onSaveEmail: (String) -> Unit,
    onSaveAndSendCode: ((String) -> Unit)? = null,
    onSendTestEmail: ((String, (Boolean, String) -> Unit) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val haptics = rememberHapticChoreographer()
    var emailDraft by remember(currentEmail) { mutableStateOf(currentEmail) }
    var feedbackBanner by remember { mutableStateOf<String?>(null) }
    var isSendingTest by remember { mutableStateOf(false) }

    val trimmed = emailDraft.trim()
    val valid = isValidEmailFormat(trimmed)
    val hasChanges = trimmed.isNotBlank() && trimmed != currentEmail.trim()

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = palette.waterSoft.copy(alpha = 0.65f)),
        border = BorderStroke(
            width = 1.dp,
            color = if (isValidEmailFormat(currentEmail)) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
            } else {
                MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
            }
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card")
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
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = LucideIcons.Mail,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "Parent Passcode Email",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isValidEmailFormat(currentEmail)) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.errorContainer
                    }
                ) {
                    Text(
                        text = if (isValidEmailFormat(currentEmail)) "Saved" else "Setup Needed",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isValidEmailFormat(currentEmail)) {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        } else {
                            MaterialTheme.colorScheme.onErrorContainer
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = emailDraft,
                onValueChange = {
                    emailDraft = it.take(120)
                    feedbackBanner = null
                },
                label = { Text("Parent Email Address") },
                placeholder = { Text("parent@example.com") },
                singleLine = true,
                isError = trimmed.isNotBlank() && !valid,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        if (valid) {
                            haptics.confirm()
                            onSaveEmail(trimmed)
                            feedbackBanner = "Saved! Passcodes will go to ${maskEmailAddress(trimmed)}."
                        }
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("${testTagPrefix}_input")
            )

            if (trimmed.isNotBlank() && !valid) {
                Text(
                    text = "Enter a valid email address (for example: name@gmail.com)",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            } else if (!feedbackBanner.isNullOrBlank()) {
                Text(
                    text = feedbackBanner!!,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.testTag("${testTagPrefix}_feedback")
                )
            } else if (lastEmailStatus.isNotBlank()) {
                Text(
                    text = lastEmailStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isEmailDelivered) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        haptics.confirm()
                        onSaveEmail(trimmed)
                        feedbackBanner = "Saved! Passcodes will go to ${maskEmailAddress(trimmed)}."
                    },
                    enabled = valid,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("${testTagPrefix}_save_button")
                ) {
                    Icon(LucideIcons.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (hasChanges) "Save Email" else "Saved")
                }

                if (showSendCodeButton && onSaveAndSendCode != null) {
                    FilledTonalButton(
                        onClick = {
                            haptics.confirm()
                            onSaveAndSendCode(trimmed)
                            feedbackBanner = "Sending fresh 6-digit code to ${maskEmailAddress(trimmed)}…"
                        },
                        enabled = valid,
                        modifier = Modifier
                            .weight(1.1f)
                            .height(48.dp)
                            .testTag("${testTagPrefix}_send_code_button")
                    ) {
                        Icon(LucideIcons.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Save & Email Code")
                    }
                }
            }

            if (onSendTestEmail != null) {
                OutlinedButton(
                    onClick = {
                        haptics.tick()
                        isSendingTest = true
                        feedbackBanner = "Sending test email to ${maskEmailAddress(trimmed)}…"
                        onSendTestEmail(trimmed) { _, resultMsg ->
                            isSendingTest = false
                            feedbackBanner = resultMsg
                        }
                    },
                    enabled = valid && !isSendingTest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("${testTagPrefix}_test_button")
                ) {
                    Icon(LucideIcons.Sparkles, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSendingTest) "Sending Test Email…" else "Send Verification Test Email")
                }
            }
        }
    }
}

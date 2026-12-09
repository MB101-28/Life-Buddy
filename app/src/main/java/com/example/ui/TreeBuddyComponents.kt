package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import com.example.ui.theme.LucideIcons
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalWellnessPalette

@Composable
fun AnimatedTreeBuddyCharacter(
    isPending: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val transition = rememberInfiniteTransition(label = "treeBuddySway")
    val sway by transition.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "swayOffset"
    )

    val canopyColor = if (isPending) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
    val leafHighlight = if (isPending) palette.sunAccent else palette.waterAccent
    val potColor = Color(0xFFB56E4A)
    val trunkColor = Color(0xFF7B4F35)

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Cozy terracotta pot
        drawRoundRect(
            color = potColor,
            topLeft = Offset(w * 0.30f, h * 0.72f),
            size = Size(w * 0.40f, h * 0.24f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(14f, 14f)
        )
        drawRoundRect(
            color = potColor.copy(alpha = 0.85f),
            topLeft = Offset(w * 0.26f, h * 0.67f),
            size = Size(w * 0.48f, h * 0.08f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(10f, 10f)
        )

        // Trunk
        drawLine(
            color = trunkColor,
            start = Offset(w * 0.50f, h * 0.68f),
            end = Offset(w * 0.50f + sway * 0.5f, h * 0.42f),
            strokeWidth = w * 0.09f,
            cap = StrokeCap.Round
        )

        // Canopy leaves
        val cx = w * 0.50f + sway
        val cy = h * 0.36f
        drawCircle(color = canopyColor, radius = w * 0.24f, center = Offset(cx, cy))
        drawCircle(color = canopyColor.copy(alpha = 0.92f), radius = w * 0.17f, center = Offset(cx - w * 0.16f, cy + h * 0.05f))
        drawCircle(color = canopyColor.copy(alpha = 0.92f), radius = w * 0.17f, center = Offset(cx + w * 0.16f, cy + h * 0.05f))

        // Friendly eyes & smile
        drawCircle(color = Color.White, radius = w * 0.032f, center = Offset(cx - w * 0.07f, cy))
        drawCircle(color = Color.White, radius = w * 0.032f, center = Offset(cx + w * 0.07f, cy))
        drawCircle(color = Color(0xFF1F2A24), radius = w * 0.018f, center = Offset(cx - w * 0.07f, cy))
        drawCircle(color = Color(0xFF1F2A24), radius = w * 0.018f, center = Offset(cx + w * 0.07f, cy))

        drawArc(
            color = Color.White,
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx - w * 0.06f, cy + h * 0.02f),
            size = Size(w * 0.12f, h * 0.07f),
            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
        )

        // Water droplet / sparkle accent
        drawCircle(
            color = leafHighlight,
            radius = w * 0.055f,
            center = Offset(cx + w * 0.22f, cy - h * 0.15f)
        )
    }
}

@Composable
fun TreeBuddyReminderBanner(
    isPending: Boolean,
    earnedPasscode: String?,
    onOpenPasscodeGate: () -> Unit,
    onOpenWaterCheckIn: () -> Unit,
    onSummonBreak: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isPending) palette.sunSoft else MaterialTheme.colorScheme.secondaryContainer
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (isPending) 4.dp else 1.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("tree_buddy_banner")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AnimatedTreeBuddyCharacter(
                    isPending = isPending,
                    modifier = Modifier.size(64.dp)
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isPending) "Little Tree Buddy Needs Water" else "Little Tree Buddy Is Thriving",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isPending) {
                            "Pause other apps, drink a full glass of water until empty, then enter your Water Passcode."
                        } else {
                            "Water break complete. Little Tree Buddy is cheering you on today."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AnimatedVisibility(visible = isPending && !earnedPasscode.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = LucideIcons.Key,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Passcode ready from your full glass: $earnedPasscode",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            if (isPending) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onOpenWaterCheckIn,
                        colors = ButtonDefaults.buttonColors(containerColor = palette.waterAccent),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("tree_buddy_drink_button")
                    ) {
                        Icon(LucideIcons.Video, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Drink Cup")
                    }
                    FilledTonalButton(
                        onClick = onOpenPasscodeGate,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("tree_buddy_passcode_button")
                    ) {
                        Icon(LucideIcons.Key, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Passcode")
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onSummonBreak,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("summon_tree_buddy_button")
                ) {
                    Icon(LucideIcons.Bell, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Start Tree Buddy Water Break")
                }
            }
        }
    }
}

@Composable
fun TreeBuddyPasscodeDialog(
    earnedPasscode: String?,
    onSubmitPasscode: (String, (Boolean) -> Unit) -> Unit,
    onGoDrinkWater: () -> Unit,
    onDismiss: () -> Unit
) {
    var code by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Little Tree Buddy Focus Gate") },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedTreeBuddyCharacter(isPending = true, modifier = Modifier.size(72.dp))
                Text(
                    text = "Time to close distracting apps and finish a full glass of water! After Gemini checks your full-glass clip, enter your 4-digit Water Passcode below.",
                    style = MaterialTheme.typography.bodyMedium
                )
                if (!earnedPasscode.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = LucideIcons.Key,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "Earned Water Passcode: $earnedPasscode",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                } else {
                    FilledTonalButton(
                        onClick = onGoDrinkWater,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Icon(LucideIcons.Video, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Drink Full Glass Video to Get Passcode")
                    }
                }

                OutlinedTextField(
                    value = code,
                    onValueChange = { input ->
                        if (input.length <= 4 && input.all { it.isDigit() }) {
                            code = input
                            errorMsg = null
                        }
                    },
                    label = { Text("4-Digit Water Passcode (or Parent PIN)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tree_buddy_passcode_input")
                )
                if (!errorMsg.isNullOrBlank()) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmitPasscode(code) { unlocked ->
                        if (unlocked) {
                            onDismiss()
                        } else {
                            errorMsg = "Code didn't match. Drink a full cup video for your passcode or ask a parent!"
                        }
                    }
                },
                enabled = code.length == 4,
                modifier = Modifier.testTag("tree_buddy_passcode_submit")
            ) {
                Text("Unlock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

package com.example.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.example.ui.theme.LucideIcons
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.LifeBuddyRepository
import com.example.model.DailyHabitLog
import com.example.model.MuscleGroup
import com.example.model.RoutineCategory
import com.example.model.RoutineTask
import com.example.model.ScheduleItem
import com.example.model.ScheduleType
import com.example.ui.motion.LocalMotionPolicy
import com.example.ui.motion.MotionSprings
import com.example.ui.motion.rememberHapticChoreographer
import com.example.ui.theme.LocalWellnessPalette
import com.example.viewmodel.MuscleCoachState

private data class MovementSuggestion(
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val title: String,
    val detail: String
)

private val gentleMovementIdeas = listOf(
    MovementSuggestion(LucideIcons.Sun, "Stand Up & Stretch", "Reach both arms toward the sky like a tall tree for 20 seconds."),
    MovementSuggestion(LucideIcons.Activity, "Take a Short Walk", "Walk around your room, porch, or hallway to wake up your legs."),
    MovementSuggestion(LucideIcons.Eye, "Take a Screen Break", "Look out a window at something far away for 20 seconds to rest your eyes."),
    MovementSuggestion(LucideIcons.TreePine, "Time Outdoors", "Step outside for fresh air, sunshine, and a gentle nature look.")
)

@Composable
fun RoutinesAndMovementScreen(
    childName: String,
    routines: List<RoutineTask>,
    schedules: List<ScheduleItem>,
    habitLogs: List<DailyHabitLog>,
    muscleCoachState: MuscleCoachState,
    onToggleRoutine: (RoutineTask) -> Unit,
    onLogMovementBreak: () -> Unit,
    onAskMuscleCoach: (MuscleGroup, String) -> Unit,
    onOpenGuardianRoutines: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalWellnessPalette.current
    val motionPolicy = LocalMotionPolicy.current
    val haptics = rememberHapticChoreographer()
    val todayKey = remember { LifeBuddyRepository.todayDateKey() }
    val todayLog = remember(habitLogs, todayKey) {
        habitLogs.firstOrNull { it.dateKey == todayKey } ?: DailyHabitLog(dateKey = todayKey)
    }

    var selectedTab by remember { mutableStateOf("ALL") }
    val activeRoutines = remember(routines) { routines.filter { it.enabled }.sortedBy { it.sortOrder } }
    val filteredRoutines = remember(activeRoutines, selectedTab) {
        if (selectedTab == "ALL") activeRoutines
        else activeRoutines.filter { it.category == selectedTab }
    }
    val movementSchedules = remember(schedules) {
        schedules.filter { it.resolvedType() == ScheduleType.MOVEMENT }
    }

    val doneCount = filteredRoutines.count { it.isCompletedOn(todayKey) }
    val ratio = if (filteredRoutines.isEmpty()) 0f else doneCount.toFloat() / filteredRoutines.size.toFloat()

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 640.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Daily Routines", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            text = "$doneCount of ${filteredRoutines.size} steps checked off today",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenGuardianRoutines,
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("Customize")
                    }
                }
            }

            item {
                WellnessShimmerProgressBar(
                    progress = ratio,
                    height = 10.dp
                )
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedTab == "ALL",
                            onClick = { selectedTab = "ALL" },
                            leadingIcon = { Icon(LucideIcons.Sparkles, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("All") }
                        )
                    }
                    items(RoutineCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedTab == cat.name,
                            onClick = { selectedTab = cat.name },
                            label = { Text(cat.label) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedTab == "WORKOUTS",
                            onClick = { selectedTab = "WORKOUTS" },
                            leadingIcon = { Icon(LucideIcons.Dumbbell, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Muscles") },
                            modifier = Modifier.testTag("filter_muscles_tab")
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedTab == "MOVEMENT",
                            onClick = { selectedTab = "MOVEMENT" },
                            leadingIcon = { Icon(LucideIcons.Activity, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text("Move") }
                        )
                    }
                }
            }

            if (selectedTab != "MOVEMENT" && selectedTab != "WORKOUTS") {
                if (filteredRoutines.isEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "No routine items in this category yet. Parents can add custom tasks anytime!",
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(18.dp)
                            )
                        }
                    }
                } else {
                    items(filteredRoutines, key = { it.id }) { task ->
                        val completed = task.isCompletedOn(todayKey)
                        val containerColor by animateColorAsState(
                            targetValue = if (completed) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            animationSpec = tween(220),
                            label = "routineCardColor_${task.id}"
                        )
                        val checkScale by animateFloatAsState(
                            targetValue = if (completed && !motionPolicy.isReduced) 1.16f else 1f,
                            animationSpec = if (motionPolicy.isReduced) MotionSprings.ReducedFade else MotionSprings.PlayfulPop,
                            label = "routineCheckScale_${task.id}"
                        )
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = containerColor),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    if (!completed) haptics.confirm() else haptics.tick()
                                    onToggleRoutine(task)
                                }
                                .testTag("routine_task_${task.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .graphicsLayer {
                                            scaleX = if (completed && !motionPolicy.isReduced) 1.06f else 1f
                                            scaleY = if (completed && !motionPolicy.isReduced) 1.06f else 1f
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(task.emoji, style = MaterialTheme.typography.titleLarge)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(task.title, style = MaterialTheme.typography.titleMedium)
                                    val cat = task.resolvedCategory()
                                    val timeHint = if (task.reminderHour >= 0) {
                                        val h = task.reminderHour.toInt()
                                        val m = task.reminderMinute.toInt()
                                        val amPm = if (h < 12) "AM" else "PM"
                                        val dh = if (h == 0) 12 else if (h > 12) h - 12 else h
                                        " • %d:%02d %s".format(dh, m, amPm)
                                    } else ""
                                    Text(
                                        text = "${cat.label}$timeHint",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = if (completed) LucideIcons.CircleCheck else LucideIcons.Circle,
                                    contentDescription = if (completed) "Completed" else "Not completed",
                                    tint = if (completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier
                                        .size(28.dp)
                                        .graphicsLayer {
                                            scaleX = checkScale
                                            scaleY = checkScale
                                        }
                                )
                            }
                        }
                    }
                }
            }

            if (selectedTab == "ALL" || selectedTab == "WORKOUTS" || selectedTab == "MOVEMENT") {
                item {
                    Spacer(Modifier.height(4.dp))
                    MuscleWorkoutGuideSection(
                        childName = childName,
                        coachState = muscleCoachState,
                        onAskCoach = onAskMuscleCoach,
                        onLogMovementBreak = onLogMovementBreak
                    )
                }
            }

            if (selectedTab == "ALL" || selectedTab == "MOVEMENT") {
                item {
                    Spacer(Modifier.height(4.dp))
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = palette.creamSurface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Gentle Movement Breaks", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        text = "${todayLog.movementCount} break(s) logged today",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            gentleMovementIdeas.forEach { idea ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = idea.icon,
                                        contentDescription = idea.title,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp).padding(top = 2.dp)
                                    )
                                    Column {
                                        Text(idea.title, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            text = idea.detail,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            if (movementSchedules.isNotEmpty()) {
                                Text(
                                    text = "Scheduled breaks: " + movementSchedules.joinToString(", ") { it.formattedTime() },
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Button(
                                onClick = onLogMovementBreak,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("log_movement_break_button")
                            ) {
                                Icon(LucideIcons.Activity, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Log a Movement Break")
                            }
                        }
                    }
                }
            }
        }
    }
}

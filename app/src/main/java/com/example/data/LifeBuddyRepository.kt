package com.example.data

import android.content.Context
import com.example.R
import com.example.model.AchievementBadge
import com.example.model.CozyRoomState
import com.example.model.DEFAULT_PARENT_GUARDIAN_EMAIL
import com.example.model.DEFAULT_STARTER_RUG_ID
import com.example.model.DailyHabitLog
import com.example.model.GuardianPasscodeVaultRecord
import com.example.model.LockScope
import com.example.model.PasscodeRotationReason
import com.example.model.PlacedRoomItem
import com.example.model.RoomFurnitureCategory
import com.example.model.RoomFurnitureItem
import com.example.model.RoomViewMode
import com.example.model.RoutineTask
import com.example.model.ScheduleItem
import com.example.model.UserProfile
import com.example.model.onlineCloudRoomCatalogDefaults
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class LifeBuddyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        createConfiguredFirestore(context.applicationContext)
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid"
        emitAll(
            userDoc(uid).snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                }
        )
    }

    fun observeSchedules(userId: String): Flow<List<ScheduleItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/schedules"
        emitAll(
            userDoc(uid).collection("schedules").snapshots()
                .map { snap ->
                    snap.toObjects(ScheduleItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareBy({ it.hourInt() }, { it.minuteInt() }))
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeRoutines(userId: String): Flow<List<RoutineTask>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/routines"
        emitAll(
            userDoc(uid).collection("routines").snapshots()
                .map { snap ->
                    snap.toObjects(RoutineTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.sortOrder }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeHabitLogs(userId: String): Flow<List<DailyHabitLog>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/habitLogs"
        emitAll(
            userDoc(uid).collection("habitLogs").snapshots()
                .map { snap ->
                    snap.toObjects(DailyHabitLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.dateKey }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    fun observeAchievements(userId: String): Flow<List<AchievementBadge>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/achievements"
        emitAll(
            userDoc(uid).collection("achievements").snapshots()
                .map { snap ->
                    snap.toObjects(AchievementBadge::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.targetCount }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, uid)
                }
        )
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, uid: String): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
        throw error
    }

    suspend fun ensureSeededUser(userId: String, displayName: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val snap = userDoc(uid).get().await()
            if (!snap.exists()) {
                val firstName = displayName?.trim()?.substringBefore(" ")?.take(40)?.ifBlank { "Buddy" } ?: "Buddy"
                val profile = LocalPreferencesStore.defaultProfile(uid, firstName)
                userDoc(uid).set(profile.toCreateMap(uid)).await()

                val schedulesCol = userDoc(uid).collection("schedules")
                LocalPreferencesStore.defaultSchedules(uid).forEach { s ->
                    schedulesCol.document(s.id).set(s.toCreateMap(uid)).await()
                }

                val routinesCol = userDoc(uid).collection("routines")
                LocalPreferencesStore.defaultRoutines(uid).forEach { r ->
                    routinesCol.document(r.id).set(r.toCreateMap(uid)).await()
                }

                val badgesCol = userDoc(uid).collection("achievements")
                LocalPreferencesStore.defaultAchievements(uid).forEach { b ->
                    badgesCol.document(b.id).set(b.toCreateMap(uid)).await()
                }

                val today = todayDateKey()
                val log = DailyHabitLog(id = today, userId = uid, dateKey = today)
                userDoc(uid).collection("habitLogs").document(today).set(log.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(profile: UserProfile): Result<Unit> {
        val path = "users/${profile.userId}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(profile.toCreateMap(uid)).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "childName" to profile.childName.take(40).ifBlank { "Buddy" },
                    "ageGroup" to profile.resolvedAgeGroup().name,
                    "avatarEmoji" to profile.avatarEmoji.take(16).ifBlank { "🌿" },
                    "avatarPhotoUri" to profile.avatarPhotoUri.take(500),
                    "dashboardTitle" to profile.dashboardTitle.take(40).ifBlank { "LifeBuddy" },
                    "greetingText" to profile.greetingText.take(80).ifBlank { "Good Morning" },
                    "themeId" to profile.resolvedThemeId().name,
                    "themeMode" to profile.resolvedThemeMode().name,
                    "fontScaleLevel" to profile.resolvedFontScale().name,
                    "layoutDensity" to profile.resolvedDensity().name,
                    "cardOrder" to profile.cardOrder.take(12),
                    "hiddenCards" to profile.hiddenCards.take(12),
                    "visibleStats" to profile.visibleStats.take(10),
                    "guardianPinHash" to profile.guardianPinHash.ifBlank {
                        LocalPreferencesStore.hashPin(LocalPreferencesStore.DEFAULT_GUARDIAN_PIN)
                    },
                    "allowChildThemeChange" to profile.allowChildThemeChange,
                    "requireWaterPhoto" to profile.requireWaterPhoto,
                    "autoDeleteApprovedPhotos" to profile.autoDeleteApprovedPhotos,
                    "weeklyGoalDays" to profile.weeklyGoalDays.coerceIn(1L, 7L),
                    "soundEffectsEnabled" to profile.soundEffectsEnabled,
                    "positiveMessage" to profile.positiveMessage.take(160).ifBlank { "Keep shining! ✨" },
                    "familyRewardText" to profile.familyRewardText.take(160),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertSchedule(schedule: ScheduleItem): Result<Unit> {
        val safeId = sanitizeId(schedule.id.ifBlank { "sched_${System.currentTimeMillis()}" })
        val path = "users/${auth.currentUser?.uid}/schedules/$safeId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("schedules").document(safeId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(schedule.toCreateMap(uid)).await()
            } else {
                ref.update(
                    mapOf(
                        "type" to schedule.resolvedType().name,
                        "label" to schedule.label.take(60).ifBlank { schedule.resolvedType().label },
                        "message" to schedule.message.take(160),
                        "hour" to schedule.hourInt().toLong(),
                        "minute" to schedule.minuteInt().toLong(),
                        "weekdays" to schedule.weekdays.map { it.coerceIn(1L, 7L) }.distinct().take(7),
                        "enabled" to schedule.enabled,
                        "snoozeMinutes" to schedule.snoozeInt().toLong(),
                        "soundType" to schedule.resolvedSound().name,
                        "vibrate" to schedule.vibrate,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteSchedule(scheduleId: String): Result<Unit> {
        val safeId = sanitizeId(scheduleId)
        val path = "users/${auth.currentUser?.uid}/schedules/$safeId"
        return try {
            val uid = requireUserId()
            userDoc(uid).collection("schedules").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertRoutine(task: RoutineTask): Result<Unit> {
        val safeId = sanitizeId(task.id.ifBlank { "routine_${System.currentTimeMillis()}" })
        val path = "users/${auth.currentUser?.uid}/routines/$safeId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("routines").document(safeId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(task.toCreateMap(uid)).await()
            } else {
                ref.update(
                    mapOf(
                        "category" to task.resolvedCategory().name,
                        "title" to task.title.take(80).ifBlank { "Healthy Habit" },
                        "emoji" to task.emoji.take(16).ifBlank { "✨" },
                        "reminderHour" to task.reminderHour.coerceIn(-1L, 23L),
                        "reminderMinute" to task.reminderMinute.coerceIn(0L, 59L),
                        "sortOrder" to task.sortOrder.coerceIn(0L, 500L),
                        "enabled" to task.enabled,
                        "completedDateKey" to task.completedDateKey.take(20),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRoutine(routineId: String): Result<Unit> {
        val safeId = sanitizeId(routineId)
        val path = "users/${auth.currentUser?.uid}/routines/$safeId"
        return try {
            val uid = requireUserId()
            userDoc(uid).collection("routines").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun recordWaterCheckIn(missed: Boolean, bedtimeMinutes: Int, wakeMinutes: Int): Result<Unit> {
        val dateKey = todayDateKey()
        val path = "users/${auth.currentUser?.uid}/habitLogs/$dateKey"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("habitLogs").document(dateKey)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val initial = DailyHabitLog(
                    userId = uid,
                    dateKey = dateKey,
                    waterCompletedCount = if (missed) 0L else 1L,
                    waterMissedCount = if (missed) 1L else 0L,
                    plannedBedtimeMinutes = bedtimeMinutes.toLong().coerceIn(0L, 1439L),
                    plannedWakeMinutes = wakeMinutes.toLong().coerceIn(0L, 1439L)
                )
                ref.set(initial.toCreateMap(uid)).await()
            } else {
                val field = if (missed) "waterMissedCount" else "waterCompletedCount"
                val current = (snap.getLong(field) ?: 0L).coerceAtMost(49L)
                ref.update(
                    mapOf(
                        field to current + 1L,
                        "plannedBedtimeMinutes" to bedtimeMinutes.toLong().coerceIn(0L, 1439L),
                        "plannedWakeMinutes" to wakeMinutes.toLong().coerceIn(0L, 1439L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun recordMovementBreak(bedtimeMinutes: Int, wakeMinutes: Int): Result<Unit> {
        val dateKey = todayDateKey()
        val path = "users/${auth.currentUser?.uid}/habitLogs/$dateKey"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("habitLogs").document(dateKey)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val initial = DailyHabitLog(
                    userId = uid,
                    dateKey = dateKey,
                    movementCount = 1L,
                    plannedBedtimeMinutes = bedtimeMinutes.toLong().coerceIn(0L, 1439L),
                    plannedWakeMinutes = wakeMinutes.toLong().coerceIn(0L, 1439L)
                )
                ref.set(initial.toCreateMap(uid)).await()
            } else {
                val current = (snap.getLong("movementCount") ?: 0L).coerceAtMost(49L)
                ref.update(
                    mapOf(
                        "movementCount" to current + 1L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTodayRoutineStatus(
        morningDone: Boolean? = null,
        bedtimeDone: Boolean? = null,
        sleepChecklistIds: List<String>? = null,
        bedtimeMinutes: Int = 23 * 60,
        wakeMinutes: Int = 6 * 60
    ): Result<Unit> {
        val dateKey = todayDateKey()
        val path = "users/${auth.currentUser?.uid}/habitLogs/$dateKey"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("habitLogs").document(dateKey)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val initial = DailyHabitLog(
                    userId = uid,
                    dateKey = dateKey,
                    morningRoutineDone = morningDone ?: false,
                    bedtimeRoutineDone = bedtimeDone ?: false,
                    sleepChecklistIds = sleepChecklistIds?.take(30) ?: emptyList(),
                    plannedBedtimeMinutes = bedtimeMinutes.toLong().coerceIn(0L, 1439L),
                    plannedWakeMinutes = wakeMinutes.toLong().coerceIn(0L, 1439L)
                )
                ref.set(initial.toCreateMap(uid)).await()
            } else {
                val updates = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (morningDone != null) updates["morningRoutineDone"] = morningDone
                if (bedtimeDone != null) updates["bedtimeRoutineDone"] = bedtimeDone
                if (sleepChecklistIds != null) updates["sleepChecklistIds"] = sleepChecklistIds.take(30)
                ref.update(updates).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun upsertAchievement(badge: AchievementBadge): Result<Unit> {
        val safeId = sanitizeId(badge.id.ifBlank { "badge_${System.currentTimeMillis()}" })
        val path = "users/${auth.currentUser?.uid}/achievements/$safeId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("achievements").document(safeId)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(badge.toCreateMap(uid)).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to badge.title.take(60).ifBlank { "Wellness Star" },
                        "description" to badge.description.take(140).ifBlank { "Great job!" },
                        "emoji" to badge.emoji.take(16).ifBlank { "🌟" },
                        "targetCount" to badge.targetCount.coerceIn(1L, 365L),
                        "metricType" to badge.resolvedMetric().name,
                        "rewardNote" to badge.rewardNote.take(120),
                        "unlocked" to badge.unlocked,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAchievement(badgeId: String): Result<Unit> {
        val safeId = sanitizeId(badgeId)
        val path = "users/${auth.currentUser?.uid}/achievements/$safeId"
        return try {
            val uid = requireUserId()
            userDoc(uid).collection("achievements").document(safeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun resetAllDefaults(displayName: String?): Result<Unit> {
        val path = "users/${auth.currentUser?.uid}"
        return try {
            val uid = requireUserId()
            deleteSubcollection(uid, "schedules")
            deleteSubcollection(uid, "routines")
            deleteSubcollection(uid, "achievements")
            val firstName = displayName?.trim()?.substringBefore(" ")?.take(40)?.ifBlank { "Buddy" } ?: "Buddy"
            val freshProfile = LocalPreferencesStore.defaultProfile(uid, firstName)
            val existingSnap = userDoc(uid).get().await()
            if (existingSnap.exists()) {
                updateUserProfile(freshProfile)
            } else {
                userDoc(uid).set(freshProfile.toCreateMap(uid)).await()
            }
            LocalPreferencesStore.defaultSchedules(uid).forEach { s ->
                userDoc(uid).collection("schedules").document(s.id).set(s.toCreateMap(uid)).await()
            }
            LocalPreferencesStore.defaultRoutines(uid).forEach { r ->
                userDoc(uid).collection("routines").document(r.id).set(r.toCreateMap(uid)).await()
            }
            LocalPreferencesStore.defaultAchievements(uid).forEach { a ->
                userDoc(uid).collection("achievements").document(a.id).set(a.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(): Result<Unit> {
        val path = "users/${auth.currentUser?.uid}"
        return try {
            val uid = requireUserId()
            deleteSubcollection(uid, "schedules")
            deleteSubcollection(uid, "routines")
            deleteSubcollection(uid, "habitLogs")
            deleteSubcollection(uid, "achievements")
            deleteSubcollection(uid, "cozyRoom")
            deleteSubcollection(uid, "guardianVault")
            userDoc(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun fetchOnlineRoomCatalog(): Result<List<RoomFurnitureItem>> {
        val path = "roomCatalog"
        return try {
            requireUserId()
            val snap = db.collection("roomCatalog").get().await()
            val remoteItems = snap.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                val title = (data["title"] as? String)?.take(60)?.ifBlank { null } ?: return@mapNotNull null
                val emoji = (data["emoji"] as? String)?.take(16)?.ifBlank { "🛋️" } ?: "🛋️"
                val category = RoomFurnitureCategory.fromRaw(data["category"] as? String)
                val starCost = (data["starCost"] as? Number)?.toInt()?.coerceIn(0, 500) ?: 20
                val tagline = (data["tagline"] as? String)?.take(140) ?: "Cloud cozy item"
                val accentHex = (data["accentHex"] as? Number)?.toLong() ?: 0xFFFFE0B2
                val isStarter = (data["isOfflineStarter"] as? Boolean) ?: false
                val recX = (data["recommendedXFraction"] as? Number)?.toFloat()?.coerceIn(0.08f, 0.92f) ?: 0.28f
                val recY = (data["recommendedYFraction"] as? Number)?.toFloat()?.coerceIn(0.14f, 0.88f) ?: 0.70f
                RoomFurnitureItem(
                    id = sanitizeId(doc.id),
                    title = title,
                    emoji = emoji,
                    category = category,
                    starCost = starCost,
                    tagline = tagline,
                    accentHex = accentHex,
                    isOfflineStarter = isStarter,
                    recommendedXFraction = recX,
                    recommendedYFraction = recY
                )
            }
            val merged = (remoteItems + onlineCloudRoomCatalogDefaults).distinctBy { it.id }
            Result.success(merged)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeCozyRoom(userId: String): Flow<CozyRoomState?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/cozyRoom/main"
        emitAll(
            userDoc(uid).collection("cozyRoom").document("main").snapshots()
                .map { snap ->
                    if (!snap.exists()) return@map null
                    val ownedRaw = (snap.get("ownedItemIds") as? List<*>)
                        ?.mapNotNull { it as? String }
                        ?.filter { it.isNotBlank() }
                        ?.toSet()
                        ?: emptySet()
                    val placedRaw = (snap.get("placedItems") as? List<*>)
                        ?.mapIndexedNotNull { idx, raw ->
                            val map = raw as? Map<*, *> ?: return@mapIndexedNotNull null
                            val itemId = (map["itemId"] as? String)?.take(64)?.ifBlank { null } ?: return@mapIndexedNotNull null
                            PlacedRoomItem(
                                instanceId = (map["instanceId"] as? String)?.take(80)?.ifBlank { "placed_${itemId}_$idx" }
                                    ?: "placed_${itemId}_$idx",
                                itemId = itemId,
                                xFraction = (map["xFraction"] as? Number)?.toFloat() ?: 0.5f,
                                yFraction = (map["yFraction"] as? Number)?.toFloat() ?: 0.72f,
                                zOrder = (map["zOrder"] as? Number)?.toInt() ?: (idx + 1),
                                flipped = (map["flipped"] as? Boolean) ?: false
                            ).clamped()
                        }
                        ?: emptyList()
                    val wallpaper = (snap.getString("wallpaperId") ?: "CREAM_PASTEL").ifBlank { "CREAM_PASTEL" }
                    val viewMode = RoomViewMode.fromRaw(snap.getString("viewMode"))
                    val updatedMillis = snap.getTimestamp(
                        "updatedAt",
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )?.toDate()?.time ?: System.currentTimeMillis()
                    CozyRoomState(
                        ownedItemIds = ownedRaw + DEFAULT_STARTER_RUG_ID,
                        placedItems = placedRaw,
                        wallpaperId = wallpaper,
                        viewMode = viewMode,
                        lastSyncedAtMillis = updatedMillis
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                }
        )
    }

    suspend fun saveCozyRoomState(state: CozyRoomState): Result<Unit> {
        val path = "users/${auth.currentUser?.uid}/cozyRoom/main"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("cozyRoom").document("main")
            val snap = ref.get().await()
            val ownedList = (state.ownedItemIds + DEFAULT_STARTER_RUG_ID)
                .map { sanitizeId(it) }
                .distinct()
                .take(40)
            val placedList = state.placedItems.take(30).map { placed ->
                val safePlaced = placed.clamped()
                mapOf(
                    "instanceId" to sanitizeId(safePlaced.instanceId).take(80),
                    "itemId" to sanitizeId(safePlaced.itemId).take(64),
                    "xFraction" to safePlaced.xFraction.toDouble(),
                    "yFraction" to safePlaced.yFraction.toDouble(),
                    "zOrder" to safePlaced.zOrder.toLong(),
                    "flipped" to safePlaced.flipped
                )
            }
            val safeWallpaper = state.wallpaperId.take(40).ifBlank { "CREAM_PASTEL" }
            val safeViewMode = state.viewMode.name
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "ownedItemIds" to ownedList,
                        "placedItems" to placedList,
                        "wallpaperId" to safeWallpaper,
                        "viewMode" to safeViewMode,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "ownedItemIds" to ownedList,
                        "placedItems" to placedList,
                        "wallpaperId" to safeWallpaper,
                        "viewMode" to safeViewMode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeGuardianPasscodeVault(userId: String): Flow<GuardianPasscodeVaultRecord?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val path = "users/$uid/guardianVault/passcodeState"
        emitAll(
            userDoc(uid).collection("guardianVault").document("passcodeState").snapshots()
                .map { snap ->
                    if (!snap.exists()) return@map null
                    snap.toObject(
                        GuardianPasscodeVaultRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, uid)
                }
        )
    }

    suspend fun upsertGuardianPasscodeVault(
        recipientEmail: String,
        activeCode: String,
        activeCodeHash: String,
        rotationSequence: Int,
        reason: PasscodeRotationReason,
        lockScope: LockScope,
        emailDelivered: Boolean
    ): Result<Unit> {
        val path = "users/${auth.currentUser?.uid}/guardianVault/passcodeState"
        return try {
            val uid = requireUserId()
            val safeCode = activeCode.trim().take(6)
            if (safeCode.length != 6 || safeCode.any { !it.isDigit() } || activeCodeHash.length != 64) {
                return Result.failure(IllegalArgumentException("Invalid rotating passcode payload"))
            }
            val safeRecipient = recipientEmail.trim().take(120).ifBlank { DEFAULT_PARENT_GUARDIAN_EMAIL }
            val ref = userDoc(uid).collection("guardianVault").document("passcodeState")
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "recipientEmail" to safeRecipient,
                        "activeCode" to safeCode,
                        "activeCodeHash" to activeCodeHash.lowercase(Locale.US),
                        "rotationSequence" to rotationSequence.coerceIn(0, 1_000_000).toLong(),
                        "lastRotationReason" to reason.name,
                        "lockScope" to lockScope.name,
                        "emailDelivered" to emailDelivered,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "recipientEmail" to safeRecipient,
                        "activeCode" to safeCode,
                        "activeCodeHash" to activeCodeHash.lowercase(Locale.US),
                        "rotationSequence" to rotationSequence.coerceIn(0, 1_000_000).toLong(),
                        "lastRotationReason" to reason.name,
                        "lockScope" to lockScope.name,
                        "emailDelivered" to emailDelivered,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun deleteSubcollection(uid: String, subName: String) {
        val docs = userDoc(uid).collection(subName).get().await()
        docs.documents.forEach { it.reference.delete().await() }
    }

    private fun sanitizeId(raw: String): String {
        val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        return cleaned.take(120).ifBlank { "item_${System.currentTimeMillis()}" }
    }

    companion object {
        private fun createConfiguredFirestore(appContext: Context): FirebaseFirestore {
            val instance = FirebaseFirestore.getInstance(
                appContext.getString(R.string.firestore_database_id)
            )
            runCatching {
                instance.firestoreSettings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                    .build()
            }
            return instance
        }

        fun todayDateKey(): String =
            SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }
}

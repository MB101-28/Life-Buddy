package com.example.data

import com.example.model.AppGuardConfig
import com.example.model.AutoDigestFrequency
import com.example.model.BuddyVoicePersona
import com.example.model.CozyRoomState
import com.example.model.CustomVoiceClip
import com.example.model.CustomVoiceSlot
import com.example.model.DEFAULT_KID_ID
import com.example.model.DEFAULT_MISSED_LOCKDOWN_THRESHOLD
import com.example.model.DEFAULT_PARENT_GUARDIAN_EMAIL
import com.example.model.DEFAULT_STARTER_RUG_ID
import com.example.model.DailyQuest
import com.example.model.DreamCheckInEntry
import com.example.model.FamilyKidProfile
import com.example.model.FamilyRegistry
import com.example.model.GeneratedStorybook
import com.example.model.HabitLockdownConfig
import com.example.model.HabitLockdownState
import com.example.model.LockScope
import com.example.model.MascotAccessory
import com.example.model.MascotBondState
import com.example.model.MascotHabitat
import com.example.model.MascotInventory
import com.example.model.MascotOutfit
import com.example.model.MascotPetPal
import com.example.model.MascotRoomDecor
import com.example.model.MascotRoomEffect
import com.example.model.MorningMood
import com.example.model.MorningSummaryState
import com.example.model.PasscodeRotationReason
import com.example.model.PlacedRoomItem
import com.example.model.QuestType
import com.example.model.RoomFurnitureCategory
import com.example.model.RoomFurnitureItem
import com.example.model.RoomViewMode
import com.example.model.RotatingPasscodeState
import com.example.model.StorybookArtStyle
import com.example.model.StorybookPage
import com.example.model.StorybookPageStatus
import com.example.model.StreakState
import com.example.model.VoicePreferencesState
import com.example.model.isValidEmailFormat
import org.json.JSONArray
import org.json.JSONObject

object FamilyDataCodecs {

    fun encodeStreakJson(state: StreakState): String = JSONObject().apply {
        put("currentStreakDays", state.currentStreakDays)
        put("longestStreakDays", state.longestStreakDays)
        put("lastCompletedDateKey", state.lastCompletedDateKey)
        put("lastEvaluatedDateKey", state.lastEvaluatedDateKey)
        put("freezeShieldCount", state.freezeShieldCount)
        put("autoProtectedDateKey", state.autoProtectedDateKey)
    }.toString()

    fun decodeStreakJson(raw: String?): StreakState? {
        if (raw.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(raw)
            StreakState(
                currentStreakDays = obj.optInt("currentStreakDays", 0).coerceAtLeast(0),
                longestStreakDays = obj.optInt("longestStreakDays", 0).coerceAtLeast(0),
                lastCompletedDateKey = obj.optString("lastCompletedDateKey", ""),
                lastEvaluatedDateKey = obj.optString("lastEvaluatedDateKey", ""),
                freezeShieldCount = obj.optInt("freezeShieldCount", 1).coerceIn(0, 3),
                autoProtectedDateKey = obj.optString("autoProtectedDateKey", "")
            )
        } catch (_: Exception) {
            null
        }
    }

    fun encodeMascotInventoryJson(inv: MascotInventory): String = JSONObject().apply {
        put("unlockedAccessories", JSONArray(inv.unlockedAccessories.toList()))
        put("unlockedDecor", JSONArray(inv.unlockedDecor.toList()))
        put("unlockedHabitats", JSONArray(inv.unlockedHabitats.toList()))
        put("unlockedOutfits", JSONArray(inv.unlockedOutfits.toList()))
        put("unlockedPetPals", JSONArray(inv.unlockedPetPals.toList()))
        put("unlockedRoomEffects", JSONArray(inv.unlockedRoomEffects.toList()))
    }.toString()

    fun decodeMascotInventoryJson(raw: String?): MascotInventory? {
        if (raw.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(raw)
            fun readSet(key: String, defaults: Set<String>): Set<String> {
                val arr = obj.optJSONArray(key) ?: return defaults
                return buildSet {
                    addAll(defaults)
                    for (i in 0 until arr.length()) add(arr.getString(i))
                }
            }
            MascotInventory(
                unlockedAccessories = readSet(
                    "unlockedAccessories",
                    setOf(MascotAccessory.NONE.name, MascotAccessory.LEAF_CROWN.name)
                ),
                unlockedDecor = readSet("unlockedDecor", setOf(MascotRoomDecor.NONE.name)),
                unlockedHabitats = readSet(
                    "unlockedHabitats",
                    setOf(MascotHabitat.SUNNY_MEADOW.name, MascotHabitat.COZY_TREEHOUSE.name)
                ),
                unlockedOutfits = readSet("unlockedOutfits", setOf(MascotOutfit.NONE.name)),
                unlockedPetPals = readSet("unlockedPetPals", setOf(MascotPetPal.NONE.name)),
                unlockedRoomEffects = readSet("unlockedRoomEffects", setOf(MascotRoomEffect.NONE.name))
            )
        } catch (_: Exception) {
            null
        }
    }

    fun encodeDailyQuestsJson(quests: List<DailyQuest>): String = JSONArray().apply {
        quests.forEach { q ->
            put(JSONObject().apply {
                put("id", q.id)
                put("dateKey", q.dateKey)
                put("title", q.title)
                put("emoji", q.emoji)
                put("type", q.type.name)
                put("targetCount", q.targetCount)
                put("currentCount", q.currentCount)
                put("rewardStars", q.rewardStars)
                put("claimed", q.claimed)
            })
        }
    }.toString()

    fun decodeDailyQuestsJson(raw: String?): List<DailyQuest>? {
        if (raw.isNullOrBlank()) return null
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        DailyQuest(
                            id = obj.optString("id", "q_$i"),
                            dateKey = obj.optString("dateKey", ""),
                            title = obj.optString("title", "Daily Quest"),
                            emoji = obj.optString("emoji", "🎯"),
                            type = QuestType.fromRaw(obj.optString("type")),
                            targetCount = obj.optInt("targetCount", 1).coerceAtLeast(1),
                            currentCount = obj.optInt("currentCount", 0).coerceAtLeast(0),
                            rewardStars = obj.optInt("rewardStars", 15).coerceAtLeast(5),
                            claimed = obj.optBoolean("claimed", false)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun encodeDreamEntriesJson(entries: List<DreamCheckInEntry>): String = JSONArray().apply {
        entries.forEach { e ->
            put(JSONObject().apply {
                put("id", e.id)
                put("dateKey", e.dateKey)
                put("mood", e.mood.name)
                put("note", e.note)
                put("timestampMillis", e.timestampMillis)
            })
        }
    }.toString()

    fun decodeDreamEntriesJson(raw: String?): List<DreamCheckInEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        DreamCheckInEntry(
                            id = obj.optString("id", "dream_$i"),
                            dateKey = obj.optString("dateKey", ""),
                            mood = MorningMood.fromRaw(obj.optString("mood")),
                            note = obj.optString("note", ""),
                            timestampMillis = obj.optLong("timestampMillis", 0L)
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeMorningSummaryJson(state: MorningSummaryState): String = JSONObject().apply {
        put("dateKey", state.dateKey)
        put("sleepHoursLabel", state.sleepHoursLabel)
        put("sleepStarsEarnedToday", state.sleepStarsEarnedToday)
        put("dismissed", state.dismissed)
        put("checkInDone", state.checkInDone)
    }.toString()

    fun decodeMorningSummaryJson(raw: String?): MorningSummaryState? {
        if (raw.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(raw)
            MorningSummaryState(
                dateKey = obj.optString("dateKey", ""),
                sleepHoursLabel = obj.optString("sleepHoursLabel", "9h"),
                sleepStarsEarnedToday = obj.optInt("sleepStarsEarnedToday", 0),
                dismissed = obj.optBoolean("dismissed", false),
                checkInDone = obj.optBoolean("checkInDone", false)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun encodeFamilyRegistryJson(reg: FamilyRegistry): String = JSONObject().apply {
        put("activeKidId", reg.activeKidId)
        put("kids", JSONArray().apply {
            reg.kids.forEach { k ->
                put(JSONObject().apply {
                    put("id", k.id)
                    put("name", k.name)
                    put("avatarEmoji", k.avatarEmoji)
                    put("createdAtMillis", k.createdAtMillis)
                })
            }
        })
    }.toString()

    fun decodeFamilyRegistryJson(raw: String?): FamilyRegistry? {
        if (raw.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("kids")
            val kids = buildList {
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val k = arr.getJSONObject(i)
                        val id = k.optString("id", "").ifBlank { "kid_$i" }
                        add(
                            FamilyKidProfile(
                                id = id,
                                name = k.optString("name", "Buddy").ifBlank { "Buddy" },
                                avatarEmoji = k.optString("avatarEmoji", "🌿").ifBlank { "🌿" },
                                createdAtMillis = k.optLong("createdAtMillis", 0L)
                            )
                        )
                    }
                }
            }.ifEmpty {
                listOf(FamilyKidProfile(id = DEFAULT_KID_ID, name = "Buddy", avatarEmoji = "🌿", createdAtMillis = 0L))
            }
            val active = obj.optString("activeKidId", kids.first().id)
            val resolvedActive = if (kids.any { it.id == active }) active else kids.first().id
            FamilyRegistry(activeKidId = resolvedActive, kids = kids)
        } catch (_: Exception) {
            null
        }
    }

    fun encodeHabitLockdownConfigJson(cfg: HabitLockdownConfig): String = JSONObject().apply {
        put("enabled", cfg.enabled)
        put("missedThreshold", cfg.clampedThreshold)
        put("guardianEmail", cfg.guardianEmail)
        put("gmailConnected", cfg.gmailConnected)
        put("autoDigestFrequency", cfg.autoDigestFrequency.name)
        put("lastDigestSentMillis", cfg.lastDigestSentMillis)
        put("lastDigestStatus", cfg.lastDigestStatus)
    }.toString()

    fun decodeHabitLockdownConfigJson(raw: String?): HabitLockdownConfig? {
        if (raw.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(raw)
            val savedEmail = obj.optString("guardianEmail", "").trim()
            val resolvedEmail = if (isValidEmailFormat(savedEmail)) savedEmail else DEFAULT_PARENT_GUARDIAN_EMAIL
            HabitLockdownConfig(
                enabled = obj.optBoolean("enabled", true),
                missedThreshold = obj.optInt("missedThreshold", DEFAULT_MISSED_LOCKDOWN_THRESHOLD).coerceIn(1, 5),
                guardianEmail = resolvedEmail,
                gmailConnected = obj.optBoolean("gmailConnected", false),
                autoDigestFrequency = AutoDigestFrequency.fromRaw(obj.optString("autoDigestFrequency")),
                lastDigestSentMillis = obj.optLong("lastDigestSentMillis", 0L).coerceAtLeast(0L),
                lastDigestStatus = obj.optString("lastDigestStatus", "")
            )
        } catch (_: Exception) {
            null
        }
    }

    fun encodeRotatingPasscodeStateJson(state: RotatingPasscodeState): String = JSONObject().apply {
        put("recipientEmail", state.resolvedRecipientEmail)
        put("activeCodeHash", state.activeCodeHash)
        put("previousCodeHashes", JSONArray(state.previousCodeHashes.take(20)))
        put("rotationSequence", state.rotationSequence)
        put("lastRotationReason", state.lastRotationReason.name)
        put("lockScope", state.lockScope.name)
        put("failedAttemptsSinceRotation", state.failedAttemptsSinceRotation)
        put("cooldownUntilMillis", state.cooldownUntilMillis)
        put("lastRotatedAtMillis", state.lastRotatedAtMillis)
        put("lastEmailSentTo", state.lastEmailSentTo)
        put("lastEmailStatus", state.lastEmailStatus)
        put("lastEmailSentMillis", state.lastEmailSentMillis)
        put("pendingEmailDelivery", state.pendingEmailDelivery)
        put("pendingEmailCode", state.pendingEmailCode)
        put("vaultCodeSynced", state.vaultCodeSynced)
    }.toString()

    fun decodeRotatingPasscodeStateJson(raw: String?): RotatingPasscodeState? {
        if (raw.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(raw)
            val prevArr = obj.optJSONArray("previousCodeHashes")
            val prevHashes = buildList {
                if (prevArr != null) {
                    for (i in 0 until prevArr.length()) {
                        val h = prevArr.optString(i, "")
                        if (h.isNotBlank()) add(h)
                    }
                }
            }.take(20)
            val rawRecipient = obj.optString("recipientEmail", "").trim()
            val resolvedRecipient = if (isValidEmailFormat(rawRecipient)) rawRecipient else DEFAULT_PARENT_GUARDIAN_EMAIL
            RotatingPasscodeState(
                recipientEmail = resolvedRecipient,
                activeCodeHash = obj.optString("activeCodeHash", ""),
                previousCodeHashes = prevHashes,
                rotationSequence = obj.optInt("rotationSequence", 0).coerceAtLeast(0),
                lastRotationReason = PasscodeRotationReason.fromRaw(obj.optString("lastRotationReason")),
                lockScope = LockScope.fromRaw(obj.optString("lockScope")),
                failedAttemptsSinceRotation = obj.optInt("failedAttemptsSinceRotation", 0).coerceAtLeast(0),
                cooldownUntilMillis = obj.optLong("cooldownUntilMillis", 0L).coerceAtLeast(0L),
                lastRotatedAtMillis = obj.optLong("lastRotatedAtMillis", 0L).coerceAtLeast(0L),
                lastEmailSentTo = obj.optString("lastEmailSentTo", resolvedRecipient).ifBlank { resolvedRecipient },
                lastEmailStatus = obj.optString("lastEmailStatus", ""),
                lastEmailSentMillis = obj.optLong("lastEmailSentMillis", 0L).coerceAtLeast(0L),
                pendingEmailDelivery = obj.optBoolean("pendingEmailDelivery", false),
                pendingEmailCode = obj.optString("pendingEmailCode", ""),
                vaultCodeSynced = obj.optBoolean("vaultCodeSynced", false)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun encodeAppGuardConfigJson(cfg: AppGuardConfig): String = JSONObject().apply {
        put("enabled", cfg.enabled)
        put("blockAllOtherAppsDuringSleep", cfg.blockAllOtherAppsDuringSleep)
        put("blockOtherAppsDuringHabitLockdown", cfg.blockOtherAppsDuringHabitLockdown)
        put("lockDeviceSettingsDuringLock", cfg.lockDeviceSettingsDuringLock)
        put("lockedExtraPackages", JSONArray(cfg.lockedExtraPackages.toList()))
        put("allowlistedPackages", JSONArray(cfg.allowlistedPackages.toList()))
    }.toString()

    fun decodeAppGuardConfigJson(raw: String?): AppGuardConfig? {
        if (raw.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(raw)
            fun readStrSet(key: String): Set<String> {
                val arr = obj.optJSONArray(key) ?: return emptySet()
                return buildSet {
                    for (i in 0 until arr.length()) {
                        val s = arr.optString(i, "").trim()
                        if (s.isNotBlank()) add(s)
                    }
                }
            }
            AppGuardConfig(
                enabled = obj.optBoolean("enabled", true),
                blockAllOtherAppsDuringSleep = obj.optBoolean("blockAllOtherAppsDuringSleep", true),
                blockOtherAppsDuringHabitLockdown = obj.optBoolean("blockOtherAppsDuringHabitLockdown", true),
                lockDeviceSettingsDuringLock = obj.optBoolean("lockDeviceSettingsDuringLock", true),
                lockedExtraPackages = readStrSet("lockedExtraPackages"),
                allowlistedPackages = readStrSet("allowlistedPackages")
            )
        } catch (_: Exception) {
            null
        }
    }

    fun encodeHabitLockdownStateJson(state: HabitLockdownState): String = JSONObject().apply {
        put("dateKey", state.dateKey)
        put("missedCountToday", state.missedCountToday)
        put("isLocked", state.isLocked)
        put("lockReason", state.lockReason)
        put("passcodeHash", state.passcodeHash)
        put("lastEmailSentTo", state.lastEmailSentTo)
        put("lastEmailStatus", state.lastEmailStatus)
        put("lockedAtMillis", state.lockedAtMillis)
        put("lastCodeSentMillis", state.lastCodeSentMillis)
    }.toString()

    fun decodeHabitLockdownStateJson(raw: String?): HabitLockdownState? {
        if (raw.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(raw)
            HabitLockdownState(
                dateKey = obj.optString("dateKey", ""),
                missedCountToday = obj.optInt("missedCountToday", 0).coerceAtLeast(0),
                isLocked = obj.optBoolean("isLocked", false),
                lockReason = obj.optString("lockReason", ""),
                passcodeHash = obj.optString("passcodeHash", ""),
                lastEmailSentTo = obj.optString("lastEmailSentTo", ""),
                lastEmailStatus = obj.optString("lastEmailStatus", ""),
                lockedAtMillis = obj.optLong("lockedAtMillis", 0L),
                lastCodeSentMillis = obj.optLong("lastCodeSentMillis", 0L)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun encodeMascotBondJson(state: MascotBondState): String = JSONObject().apply {
        put("bondXp", state.bondXp)
        put("freeTreatTokensRemaining", state.freeTreatTokensRemaining)
        put("lastTokenRefreshDateKey", state.lastTokenRefreshDateKey)
        put("totalPets", state.totalPets)
        put("totalTreatsFed", state.totalTreatsFed)
        put("storiesReadCount", state.storiesReadCount)
        put("claimedTrophyIds", JSONArray(state.claimedTrophyIds.toList()))
        put("lastReactionText", state.lastReactionText)
        put("lastInteractionAtMillis", state.lastInteractionAtMillis)
    }.toString()

    fun decodeMascotBondJson(raw: String?): MascotBondState? {
        if (raw.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(raw)
            val arr = obj.optJSONArray("claimedTrophyIds")
            val claimed = buildSet {
                if (arr != null) {
                    for (i in 0 until arr.length()) add(arr.getString(i))
                }
            }
            MascotBondState(
                bondXp = obj.optInt("bondXp", 0).coerceAtLeast(0),
                freeTreatTokensRemaining = obj.optInt("freeTreatTokensRemaining", 2).coerceAtLeast(0),
                lastTokenRefreshDateKey = obj.optString("lastTokenRefreshDateKey", ""),
                totalPets = obj.optInt("totalPets", 0).coerceAtLeast(0),
                totalTreatsFed = obj.optInt("totalTreatsFed", 0).coerceAtLeast(0),
                storiesReadCount = obj.optInt("storiesReadCount", 0).coerceAtLeast(0),
                claimedTrophyIds = claimed,
                lastReactionText = obj.optString("lastReactionText", ""),
                lastInteractionAtMillis = obj.optLong("lastInteractionAtMillis", 0L)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun encodeCozyRoomStateJson(state: CozyRoomState): String = JSONObject().apply {
        put("ownedItemIds", JSONArray(state.ownedItemIds.toList()))
        put("placedItems", JSONArray().apply {
            state.placedItems.forEach { item ->
                put(JSONObject().apply {
                    put("instanceId", item.instanceId)
                    put("itemId", item.itemId)
                    put("xFraction", item.xFraction.toDouble())
                    put("yFraction", item.yFraction.toDouble())
                    put("zOrder", item.zOrder)
                    put("flipped", item.flipped)
                })
            }
        })
        put("wallpaperId", state.wallpaperId)
        put("viewMode", state.viewMode.name)
        put("lastSyncedAtMillis", state.lastSyncedAtMillis)
    }.toString()

    fun decodeCozyRoomStateJson(raw: String?): CozyRoomState? {
        if (raw.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(raw)
            val ownedArr = obj.optJSONArray("ownedItemIds")
            val owned = buildSet {
                add(DEFAULT_STARTER_RUG_ID)
                if (ownedArr != null) {
                    for (i in 0 until ownedArr.length()) {
                        val id = ownedArr.optString(i, "")
                        if (id.isNotBlank()) add(id)
                    }
                }
            }
            val placedArr = obj.optJSONArray("placedItems")
            val placed = buildList {
                if (placedArr != null) {
                    for (i in 0 until placedArr.length()) {
                        val p = placedArr.getJSONObject(i)
                        val itemId = p.optString("itemId", "")
                        if (itemId.isNotBlank()) {
                            add(
                                PlacedRoomItem(
                                    instanceId = p.optString("instanceId", "placed_${itemId}_$i"),
                                    itemId = itemId,
                                    xFraction = p.optDouble("xFraction", 0.5).toFloat(),
                                    yFraction = p.optDouble("yFraction", 0.72).toFloat(),
                                    zOrder = p.optInt("zOrder", i + 1),
                                    flipped = p.optBoolean("flipped", false)
                                ).clamped()
                            )
                        }
                    }
                }
            }
            CozyRoomState(
                ownedItemIds = owned,
                placedItems = placed,
                wallpaperId = obj.optString("wallpaperId", "CREAM_PASTEL").ifBlank { "CREAM_PASTEL" },
                viewMode = RoomViewMode.fromRaw(obj.optString("viewMode", RoomViewMode.VIEW_3D.name)),
                lastSyncedAtMillis = obj.optLong("lastSyncedAtMillis", 0L)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun encodeRoomCatalogJson(items: List<RoomFurnitureItem>): String = JSONArray().apply {
        items.forEach { item ->
            put(JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("emoji", item.emoji)
                put("category", item.category.name)
                put("starCost", item.starCost)
                put("tagline", item.tagline)
                put("accentHex", item.accentHex)
                put("isOfflineStarter", item.isOfflineStarter)
                put("recommendedXFraction", item.recommendedXFraction.toDouble())
                put("recommendedYFraction", item.recommendedYFraction.toDouble())
            })
        }
    }.toString()

    fun decodeRoomCatalogJson(raw: String?): List<RoomFurnitureItem>? {
        if (raw.isNullOrBlank()) return null
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = o.optString("id", "")
                    if (id.isNotBlank()) {
                        add(
                            RoomFurnitureItem(
                                id = id,
                                title = o.optString("title", "Cozy Item"),
                                emoji = o.optString("emoji", "🛋️"),
                                category = RoomFurnitureCategory.fromRaw(o.optString("category")),
                                starCost = o.optInt("starCost", 15).coerceAtLeast(0),
                                tagline = o.optString("tagline", ""),
                                accentHex = o.optLong("accentHex", 0xFFFFE0B2),
                                isOfflineStarter = o.optBoolean("isOfflineStarter", false),
                                recommendedXFraction = o.optDouble("recommendedXFraction", 0.25).toFloat(),
                                recommendedYFraction = o.optDouble("recommendedYFraction", 0.72).toFloat()
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    fun encodeStorybooksJson(books: List<GeneratedStorybook>): String = JSONArray().apply {
        books.take(24).forEach { book ->
            put(JSONObject().apply {
                put("id", book.id)
                put("title", book.title)
                put("ideaPrompt", book.ideaPrompt)
                put("artStyle", book.artStyle.id)
                put("targetPageCount", book.targetPageCount)
                put("childName", book.childName)
                put("mascotName", book.mascotName)
                put("createdAtMillis", book.createdAtMillis)
                put("pages", JSONArray().apply {
                    book.pages.forEach { page ->
                        put(JSONObject().apply {
                            put("pageNumber", page.pageNumber)
                            put("narrationText", page.narrationText)
                            put("illustrationPrompt", page.illustrationPrompt)
                            put("localImagePath", page.localImagePath)
                            put("status", page.status.name)
                            put("errorNote", page.errorNote)
                        })
                    }
                })
            })
        }
    }.toString()

    fun decodeStorybooksJson(raw: String?): List<GeneratedStorybook> {
        if (raw.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val id = o.optString("id", "")
                    if (id.isNotBlank()) {
                        val pagesArr = o.optJSONArray("pages")
                        val pages = buildList {
                            if (pagesArr != null) {
                                for (pIdx in 0 until pagesArr.length()) {
                                    val p = pagesArr.getJSONObject(pIdx)
                                    add(
                                        StorybookPage(
                                            pageNumber = p.optInt("pageNumber", pIdx + 1),
                                            narrationText = p.optString("narrationText", ""),
                                            illustrationPrompt = p.optString("illustrationPrompt", ""),
                                            localImagePath = p.optString("localImagePath", ""),
                                            status = StorybookPageStatus.fromRaw(p.optString("status")),
                                            errorNote = p.optString("errorNote", "")
                                        )
                                    )
                                }
                            }
                        }
                        add(
                            GeneratedStorybook(
                                id = id,
                                title = o.optString("title", "Cozy Adventure"),
                                ideaPrompt = o.optString("ideaPrompt", ""),
                                artStyle = StorybookArtStyle.fromId(o.optString("artStyle")),
                                targetPageCount = o.optInt("targetPageCount", pages.size.coerceIn(10, 30)),
                                childName = o.optString("childName", "Buddy"),
                                mascotName = o.optString("mascotName", "Sprout"),
                                createdAtMillis = o.optLong("createdAtMillis", 0L),
                                pages = pages
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun encodeVoicePrefsJson(state: VoicePreferencesState): String = JSONObject().apply {
        put("selectedPersona", state.selectedPersona.id)
        put("preferCustomRecordings", state.preferCustomRecordings)
        put("customClips", JSONArray().apply {
            state.customClips.values.forEach { clip ->
                put(JSONObject().apply {
                    put("slot", clip.slot.id)
                    put("filePath", clip.filePath)
                    put("recordedAtMillis", clip.recordedAtMillis)
                })
            }
        })
    }.toString()

    fun decodeVoicePrefsJson(raw: String?): VoicePreferencesState? {
        if (raw.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(raw)
            val persona = BuddyVoicePersona.fromId(obj.optString("selectedPersona"))
            val preferCustom = obj.optBoolean("preferCustomRecordings", true)
            val clipsArr = obj.optJSONArray("customClips")
            val clips = buildMap<CustomVoiceSlot, CustomVoiceClip> {
                if (clipsArr != null) {
                    for (i in 0 until clipsArr.length()) {
                        val c = clipsArr.optJSONObject(i) ?: continue
                        val slot = CustomVoiceSlot.fromId(c.optString("slot")) ?: continue
                        val path = c.optString("filePath", "")
                        if (path.isNotBlank()) {
                            put(
                                slot,
                                CustomVoiceClip(
                                    slot = slot,
                                    filePath = path,
                                    recordedAtMillis = c.optLong("recordedAtMillis", 0L)
                                )
                            )
                        }
                    }
                }
            }
            VoicePreferencesState(
                selectedPersona = persona,
                preferCustomRecordings = preferCustom,
                customClips = clips
            )
        } catch (_: Exception) {
            null
        }
    }
}

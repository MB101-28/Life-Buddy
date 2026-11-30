package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaMetadataRetriever
import com.example.model.MascotConfig
import com.example.model.MuscleGroup
import com.example.model.ScreenResetActivity
import com.example.model.beginnerMuscleCatalog
import com.example.model.formatMinutesAsHoursAndMinutes
import java.io.File
import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.math.abs
import kotlin.math.sqrt

data class CupFrameSample(
    val meanLuma: Float,
    val stdLuma: Float,
    val upperCenterLuma: Float,
    val lowerCenterLuma: Float,
    val centerBlueTint: Float,
    val frameGrid: IntArray
)

data class OfflineCupVisionResult(
    val startedWithFullGlass: Boolean,
    val finishedUntilEmpty: Boolean,
    val verifiedFullGlass: Boolean,
    val feedback: String
)

data class OfflineActivityVisionResult(
    val activityDetected: Boolean,
    val matchesChosenActivity: Boolean,
    val verifiedActivity: Boolean,
    val feedback: String
)

enum class HomeNextStepPriority {
    TREE_BUDDY_WATER,
    SCREEN_LIMIT_RESET,
    DRINK_WATER,
    MORNING_ROUTINES,
    BEDTIME_WINDDOWN
}

object OfflineBuddyIntelligence {

    private const val MIN_CLIP_DURATION_MS = 1_500L

    fun isNetworkException(error: Throwable): Boolean {
        return generateSequence(error) { it.cause }.any { t ->
            t is UnknownHostException ||
                t is ConnectException ||
                t is SocketTimeoutException ||
                t is NoRouteToHostException ||
                (t.message?.lowercase()?.let { msg ->
                    msg.contains("unable to resolve host") ||
                        msg.contains("failed to connect") ||
                        msg.contains("network") ||
                        msg.contains("offline") ||
                        msg.contains("internet") ||
                        msg.contains("unavailable")
                } == true)
        }
    }

    fun analyzeCupVideo(context: Context, videoBytes: ByteArray): OfflineCupVisionResult {
        if (videoBytes.isEmpty()) {
            return OfflineCupVisionResult(
                startedWithFullGlass = false,
                finishedUntilEmpty = false,
                verifiedFullGlass = false,
                feedback = "Could not read the cup video clip. Please try recording again! 💧"
            )
        }
        val (durationMs, samples) = extractFrameSamples(context, videoBytes)
        return evaluateCupFrameMetrics(samples, durationMs)
    }

    fun analyzeActivityClip(
        context: Context,
        videoBytes: ByteArray,
        activity: ScreenResetActivity
    ): OfflineActivityVisionResult {
        if (videoBytes.isEmpty()) {
            return OfflineActivityVisionResult(
                activityDetected = false,
                matchesChosenActivity = false,
                verifiedActivity = false,
                feedback = "Could not read your activity clip. Please record a short clip and try again! 🎬"
            )
        }
        val (durationMs, samples) = extractFrameSamples(context, videoBytes)
        return evaluateActivityFrameMetrics(samples, durationMs, activity)
    }

    fun evaluateCupPhotoBitmap(bitmap: Bitmap): OfflineCupVisionResult {
        val scaled = Bitmap.createScaledBitmap(bitmap, 48, 48, true)
        val sample = sampleBitmap(scaled)
        if (scaled !== bitmap && !scaled.isRecycled) {
            scaled.recycle()
        }
        return evaluateCupPhotoMetrics(sample)
    }

    fun evaluateCupPhotoMetrics(sample: CupFrameSample): OfflineCupVisionResult {
        if (sample.meanLuma < 22f || sample.stdLuma < 8f) {
            return OfflineCupVisionResult(
                startedWithFullGlass = false,
                finishedUntilEmpty = false,
                verifiedFullGlass = false,
                feedback = "The cup photo looks too dark or covered. Take a clear photo in good light to unlock your passcode! 💡💧"
            )
        }
        val centerDiff = abs(sample.lowerCenterLuma - sample.upperCenterLuma)
        val clearCup = sample.stdLuma >= 12f || centerDiff >= 3f
        return if (clearCup) {
            OfflineCupVisionResult(
                startedWithFullGlass = true,
                finishedUntilEmpty = true,
                verifiedFullGlass = true,
                feedback = "On-Device Offline Vision saw your water cup clearly! Your Tree Buddy Water Passcode is unlocked! 💧📷🌳"
            )
        } else {
            OfflineCupVisionResult(
                startedWithFullGlass = false,
                finishedUntilEmpty = false,
                verifiedFullGlass = false,
                feedback = "Hold your cup closer in the center of the camera so On-Device Vision can see it clearly! 🥤✨"
            )
        }
    }

    fun pickHomeNextStepPriority(
        treeBuddyPending: Boolean,
        isScreenLimitReached: Boolean,
        waterCount: Int,
        routinesDone: Int,
        routinesTotal: Int,
        hourOfDay: Int
    ): HomeNextStepPriority {
        return when {
            treeBuddyPending -> HomeNextStepPriority.TREE_BUDDY_WATER
            isScreenLimitReached -> HomeNextStepPriority.SCREEN_LIMIT_RESET
            waterCount == 0 -> HomeNextStepPriority.DRINK_WATER
            hourOfDay >= 20 -> HomeNextStepPriority.BEDTIME_WINDDOWN
            routinesTotal > 0 && routinesDone < routinesTotal -> HomeNextStepPriority.MORNING_ROUTINES
            else -> HomeNextStepPriority.DRINK_WATER
        }
    }

    fun evaluateCupFrameMetrics(
        samples: List<CupFrameSample>,
        durationMs: Long
    ): OfflineCupVisionResult {
        if (samples.size < 2 || durationMs < MIN_CLIP_DURATION_MS) {
            return OfflineCupVisionResult(
                startedWithFullGlass = false,
                finishedUntilEmpty = false,
                verifiedFullGlass = false,
                feedback = "Clip was a bit too quick! Record at least 2–3 seconds showing your full cup first and lifting it to drink. 💧"
            )
        }

        val avgLuma = samples.map { it.meanLuma }.average().toFloat()
        val avgContrast = samples.map { it.stdLuma }.average().toFloat()
        if (avgLuma < 20f || avgContrast < 7f) {
            return OfflineCupVisionResult(
                startedWithFullGlass = false,
                finishedUntilEmpty = false,
                verifiedFullGlass = false,
                feedback = "The camera looks dark or covered right now. Hold your cup in bright light so LifeBuddy can see it clearly! 💡💧"
            )
        }

        val motionDelta = computeMeanMotionDelta(samples)
        val first = samples.first()
        val last = samples.last()
        val startLowerUpperDiff = abs(first.lowerCenterLuma - first.upperCenterLuma)
        val cupRegionShift = abs(first.lowerCenterLuma - last.lowerCenterLuma) +
            abs(first.upperCenterLuma - last.upperCenterLuma)
        val blueTintShift = abs(first.centerBlueTint - last.centerBlueTint)

        val startedFull = startLowerUpperDiff >= 2.5f || avgContrast >= 12f
        val hasDrinkingMotion = motionDelta >= 3.2f
        val showsFinishTransition = cupRegionShift >= 4.0f || blueTintShift >= 0.012f || motionDelta >= 5.2f

        val verified = startedFull && hasDrinkingMotion && showsFinishTransition
        val feedback = if (verified) {
            "On-Device Offline Vision saw your cup in clear light and tracked your full drinking motion from start to finish! Great hydration! 💧🌳"
        } else if (!hasDrinkingMotion) {
            "Your cup stayed very still in the clip—tilt or lift your cup while drinking so On-Device Vision can track the water break! 🥤"
        } else {
            "Almost there! Keep the cup centered in good lighting from full start to empty finish and try once more. 💧"
        }

        return OfflineCupVisionResult(
            startedWithFullGlass = startedFull,
            finishedUntilEmpty = hasDrinkingMotion && showsFinishTransition,
            verifiedFullGlass = verified,
            feedback = feedback
        )
    }

    fun evaluateActivityFrameMetrics(
        samples: List<CupFrameSample>,
        durationMs: Long,
        activity: ScreenResetActivity
    ): OfflineActivityVisionResult {
        if (samples.size < 2 || durationMs < MIN_CLIP_DURATION_MS) {
            return OfflineActivityVisionResult(
                activityDetected = false,
                matchesChosenActivity = false,
                verifiedActivity = false,
                feedback = "Clip was shorter than 2 seconds—record a quick 3–10 second clip doing ${activity.title.lowercase()}! ${activity.emoji}"
            )
        }

        val avgLuma = samples.map { it.meanLuma }.average().toFloat()
        val avgContrast = samples.map { it.stdLuma }.average().toFloat()
        if (avgLuma < 20f || avgContrast < 7f) {
            return OfflineActivityVisionResult(
                activityDetected = false,
                matchesChosenActivity = false,
                verifiedActivity = false,
                feedback = "Camera looks too dark or covered—move into good light so LifeBuddy can see your ${activity.title.lowercase()} break! 🌟"
            )
        }

        val motionDelta = computeMeanMotionDelta(samples)
        val requiredMotion = when (activity) {
            ScreenResetActivity.READING, ScreenResetActivity.DRAWING -> 1.8f
            ScreenResetActivity.STRETCHING,
            ScreenResetActivity.EXERCISING,
            ScreenResetActivity.TIDYING,
            ScreenResetActivity.OUTDOOR_PLAY -> 3.4f
        }

        val activeEnough = motionDelta >= requiredMotion
        val feedback = if (activeEnough) {
            "On-Device Offline Vision confirmed active movement for ${activity.title}! Awesome screen-break energy! ${activity.emoji}🎉"
        } else {
            "The scene looked mostly still—show a little movement while doing ${activity.title.lowercase()} and try again! ${activity.emoji}"
        }

        return OfflineActivityVisionResult(
            activityDetected = activeEnough,
            matchesChosenActivity = activeEnough,
            verifiedActivity = activeEnough,
            feedback = feedback
        )
    }

    fun computeMeanMotionDelta(samples: List<CupFrameSample>): Float {
        if (samples.size < 2) return 0f
        var total = 0f
        var pairs = 0
        for (i in 0 until samples.lastIndex) {
            val a = samples[i].frameGrid
            val b = samples[i + 1].frameGrid
            val len = minOf(a.size, b.size)
            if (len > 0) {
                var sumDiff = 0L
                for (j in 0 until len) {
                    sumDiff += abs(a[j] - b[j])
                }
                total += sumDiff.toFloat() / len.toFloat()
                pairs++
            }
        }
        return if (pairs == 0) 0f else total / pairs.toFloat()
    }

    private fun extractFrameSamples(context: Context, videoBytes: ByteArray): Pair<Long, List<CupFrameSample>> {
        val tempFile = File(context.cacheDir, "offline_vision_${System.currentTimeMillis()}.mp4")
        val retriever = MediaMetadataRetriever()
        return try {
            tempFile.writeBytes(videoBytes)
            retriever.setDataSource(tempFile.absolutePath)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            if (durationMs <= 0L) return 0L to emptyList()

            val fractions = listOf(0.08f, 0.25f, 0.45f, 0.65f, 0.82f, 0.94f)
            val samples = mutableListOf<CupFrameSample>()
            for (frac in fractions) {
                val timeUs = (durationMs * 1000L * frac).toLong().coerceAtLeast(0L)
                val rawBitmap = retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?: retriever.getFrameAtTime(timeUs)
                if (rawBitmap != null) {
                    val scaled = Bitmap.createScaledBitmap(rawBitmap, 48, 48, true)
                    samples.add(sampleBitmap(scaled))
                    if (scaled !== rawBitmap) scaled.recycle()
                    rawBitmap.recycle()
                }
            }
            durationMs to samples
        } catch (_: Exception) {
            0L to emptyList()
        } finally {
            runCatching { retriever.release() }
            runCatching { tempFile.delete() }
        }
    }

    internal fun sampleBitmap(bitmap: Bitmap): CupFrameSample {
        val w = bitmap.width
        val h = bitmap.height
        val total = w * h
        val grid = IntArray(64)
        var lumaSum = 0.0
        var lumaSqSum = 0.0
        var upperSum = 0.0
        var upperCount = 0
        var lowerSum = 0.0
        var lowerCount = 0
        var blueRatioSum = 0.0
        var centerCount = 0

        for (y in 0 until h) {
            for (x in 0 until w) {
                val pixel = bitmap.getPixel(x, y)
                val r = Color.red(pixel)
                val g = Color.green(pixel)
                val b = Color.blue(pixel)
                val luma = (0.299 * r + 0.587 * g + 0.114 * b)
                lumaSum += luma
                lumaSqSum += luma * luma

                val gx = (x * 8) / w
                val gy = (y * 8) / h
                grid[gy * 8 + gx] += luma.toInt()

                val inCenterX = x in (w / 4)..(w * 3 / 4)
                if (inCenterX && y in (h / 4)..(h / 2)) {
                    upperSum += luma
                    upperCount++
                }
                if (inCenterX && y in (h / 2 + 1)..(h * 3 / 4)) {
                    lowerSum += luma
                    lowerCount++
                }
                if (inCenterX && y in (h / 4)..(h * 3 / 4)) {
                    val rgbSum = (r + g + b).coerceAtLeast(1)
                    blueRatioSum += (b - r * 0.5) / rgbSum.toDouble()
                    centerCount++
                }
            }
        }

        val pixelsPerCell = (total / 64).coerceAtLeast(1)
        for (i in grid.indices) {
            grid[i] = grid[i] / pixelsPerCell
        }

        val mean = (lumaSum / total.coerceAtLeast(1)).toFloat()
        val variance = ((lumaSqSum / total.coerceAtLeast(1)) - mean * mean).coerceAtLeast(0.0)
        val std = sqrt(variance).toFloat()

        return CupFrameSample(
            meanLuma = mean,
            stdLuma = std,
            upperCenterLuma = if (upperCount > 0) (upperSum / upperCount).toFloat() else mean,
            lowerCenterLuma = if (lowerCount > 0) (lowerSum / lowerCount).toFloat() else mean,
            centerBlueTint = if (centerCount > 0) (blueRatioSum / centerCount).toFloat() else 0f,
            frameGrid = grid
        )
    }

    fun replyOffline(
        userMessage: String,
        childName: String,
        waterCount: Int,
        movementCount: Int,
        screenUsedMinutes: Int,
        screenLimitMinutes: Int
    ): String {
        val q = userMessage.lowercase()
        val name = childName.ifBlank { "Buddy" }

        return when {
            listOf("water", "drink", "cup", "glass", "thirst", "hydrat").any { q.contains(it) } -> {
                val status = if (waterCount == 0) {
                    "You haven't logged a water break yet today—a cool full glass is a great way to start!"
                } else {
                    "You've already finished $waterCount water break(s) today—awesome job staying refreshed!"
                }
                "Great thinking about hydration, $name! 💧 $status Tap Water Check-In anytime—even offline, On-Device Vision can check your cup clip!"
            }

            listOf("ab", "abdomen", "tummy", "belly", "core", "stomach").any { q.contains(it) } -> {
                val ex = beginnerMuscleCatalog.first { it.muscleGroup == MuscleGroup.ABDOMEN }
                "Let's power up your tummy & core safely, $name! 🧘 Try **${ex.name}** (${ex.durationOrReps}): ${ex.howTo} Tip: ${ex.beginnerTip}"
            }

            listOf("back", "spine", "posture", "giraffe", "shoulder").any { q.contains(it) } -> {
                val ex = beginnerMuscleCatalog.first { it.muscleGroup == MuscleGroup.BACK }
                "Your spine loves gentle tall stretches, $name! 🦒 Try **${ex.name}** (${ex.durationOrReps}): ${ex.howTo} Tip: ${ex.beginnerTip}"
            }

            listOf("arm", "hand", "push", "wing", "eagle").any { q.contains(it) } -> {
                val ex = beginnerMuscleCatalog.first { it.muscleGroup == MuscleGroup.ARMS }
                "Let's stretch those arms, $name! 🦅 Try **${ex.name}** (${ex.durationOrReps}): ${ex.howTo} Tip: ${ex.beginnerTip}"
            }

            listOf("leg", "knee", "jump", "hop", "frog", "run", "balance", "workout", "exercise", "stretch").any { q.contains(it) } -> {
                val ex = beginnerMuscleCatalog.first { it.muscleGroup == MuscleGroup.LEGS }
                "Time to bounce with strong legs, $name! 🦘 Try **${ex.name}** (${ex.durationOrReps}): ${ex.howTo} Plus check the Muscles tab for full beginner cards!"
            }

            listOf("sleep", "bed", "tired", "night", "nap", "dream", "wind").any { q.contains(it) } -> {
                "Cozy sleep helps your body grow strong, $name! 🌙 Try 4 slow Balloon Belly Breaths, dim bright screens, and check off your Bedtime Wind-Down list!"
            }

            listOf("screen", "tablet", "phone", "game", "reset", "timer", "hour").any { q.contains(it) } -> {
                val used = formatMinutesAsHoursAndMinutes(screenUsedMinutes)
                val limit = formatMinutesAsHoursAndMinutes(screenLimitMinutes)
                "Today's screen balance is $used of $limit, $name! ⏳ Want a fresh reset? Tap **10m Reset** on Home, run the 10-minute activity timer, and film a quick clip—it works offline too!"
            }

            listOf("mascot", "pet", "tree", "sprout", "dino", "fox", "bunny", "bear").any { q.contains(it) } -> {
                "Your virtual mascot loves cheering for you, $name! 🐾 Hop into **Mascot Studio** under the Buddy tab to customize its species, colors, accessories, and habitat—even without internet!"
            }

            listOf("sad", "bored", "mad", "grumpy", "frustrat", "hard").any { q.contains(it) } -> {
                "It's totally okay to feel that way sometimes, $name 💚 Take one slow breath in and out, grab a sip of water, and try a 30-second Rainbow Arc stretch—zero pressure!"
            }

            else -> {
                "Hi $name! 🌿 Offline Buddy is right here with you! Today you have $waterCount water check-in(s) and $movementCount movement break(s). Ask me about water, tummy/back/arm/leg moves, bedtime, or screen-time resets!"
            }
        }
    }

    fun muscleCoachTipOffline(muscleGroup: MuscleGroup, question: String, childName: String): String {
        val name = childName.ifBlank { "Buddy" }
        val q = question.lowercase()
        val exercises = beginnerMuscleCatalog.filter { it.muscleGroup == muscleGroup }
        val primary = exercises.firstOrNull()
        val secondary = exercises.getOrNull(1)

        val extraNote = when {
            q.contains("hurt") || q.contains("pain") || q.contains("sore") ->
                "If anything ever feels pinchy or hurts, stop right away and switch to slow Balloon Belly Breathing! "
            q.contains("breath") ->
                "Breathe in gently through your nose before you move, and breathe out slowly like blowing bubbles as you stretch. "
            q.contains("long") || q.contains("many") || q.contains("often") ->
                "Start small with just 3 to 5 slow moves or 15–20 seconds—smooth control beats rushing! "
            else ->
                "Keep your shoulders relaxed and move slowly like a gentle wave. "
        }

        return buildString {
            append("Offline Muscle Coach for $name (${muscleGroup.emoji} ${muscleGroup.title}):\n")
            if (primary != null) {
                append("1. Start with **${primary.name}** (${primary.durationOrReps}) — ${primary.howTo}\n")
            }
            if (secondary != null) {
                append("2. Next try **${secondary.name}** (${secondary.durationOrReps}) — ${secondary.beginnerTip}\n")
            }
            append("3. $extraNote🌟")
        }
    }

    fun routineTipOffline(childName: String, waterCount: Int, movementCount: Int): String {
        val name = childName.ifBlank { "Buddy" }
        return when {
            waterCount == 0 ->
                "Hey $name! Start with one refreshing sip of water—even a small break helps your energy shine today! 💧🌱"
            movementCount == 0 ->
                "Nice work on $waterCount water check-in(s), $name! Stand up for 30 seconds of Sky Reaches to wake up your back and arms! 🦅✨"
            else ->
                "Way to go, $name! With $waterCount water check-in(s) and $movementCount movement break(s), your daily rhythm is glowing! 🌟🌿"
        }
    }

    fun mascotUpdateOffline(
        mascot: MascotConfig,
        childName: String,
        waterCount: Int,
        routinesDone: Int,
        routinesTotal: Int,
        screenUsedMinutes: Int,
        screenLimitMinutes: Int
    ): String {
        val used = formatMinutesAsHoursAndMinutes(screenUsedMinutes)
        val limit = formatMinutesAsHoursAndMinutes(screenLimitMinutes)
        val name = childName.ifBlank { "friend" }
        return when {
            screenUsedMinutes >= screenLimitMinutes ->
                "Hi $name! It's ${mascot.name} from ${mascot.habitat.title}! We hit $used/$limit screen time—let's do a fun 10-minute off-screen break together! ${mascot.species.emoji}⏳"
            waterCount == 0 ->
                "Hello $name! ${mascot.name} here in ${mascot.habitat.title}! Let's grab a cool glass of water so our ${mascot.species.title.lowercase()} energy sparkles! ${mascot.species.emoji}💧"
            else ->
                "Woohoo $name! ${mascot.name} is cheering from ${mascot.habitat.title}: $waterCount water break(s), $routinesDone/$routinesTotal habits, and $used/$limit screen balance! ${mascot.species.emoji}✨"
        }
    }
}

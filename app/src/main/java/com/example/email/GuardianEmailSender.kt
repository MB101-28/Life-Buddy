package com.example.email

import android.app.PendingIntent
import android.content.Context
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
import com.example.model.WeeklyWellnessReport
import com.example.model.isValidEmailFormat
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface EmailSendResult {
    data class Sent(
        val recipientEmail: String,
        val viaChannel: String = "Email"
    ) : EmailSendResult
    data class NeedsConsent(val pendingIntent: PendingIntent?, val message: String) : EmailSendResult
    data class Failed(val message: String, val isOfflineOrConfig: Boolean = true) : EmailSendResult
}

data class GuardianEmailSnapshot(
    val activeShieldsCount: Int = 0,
    val totalShieldsCount: Int = 3,
    val overlayReady: Boolean = false,
    val accessibilityReady: Boolean = false,
    val usageAccessReady: Boolean = false,
    val waterCompleted: Int = 0,
    val waterGoal: Int = 4,
    val routinesCompleted: Int = 0,
    val routinesTotal: Int = 4,
    val streakDays: Int = 0,
    val mascotEmoji: String = "🌿",
    val mascotName: String = "LifeBuddy",
    val unlockSummaryLabel: String = ""
) {
    val essentialShieldsReady: Boolean
        get() = overlayReady && accessibilityReady
}

data class PasscodeEmailContent(
    val subject: String,
    val textBody: String,
    val htmlBody: String
)

object GuardianEmailSender {
    const val GMAIL_SEND_SCOPE = "https://www.googleapis.com/auth/gmail.send"
    private const val GMAIL_SEND_ENDPOINT = "https://gmail.googleapis.com/gmail/v1/users/me/messages/send"
    private const val RESEND_SEND_ENDPOINT = "https://api.resend.com/emails"
    private const val DEFAULT_RESEND_FROM = "LifeBuddy Family <onboarding@resend.dev>"
    private const val TAG = "GuardianEmailSender"

    fun isEmailApiConfigured(): Boolean = isConfiguredEmailApiKey(BuildConfig.RESEND_API_KEY)

    internal fun isConfiguredEmailApiKey(rawKey: String?): Boolean {
        val clean = rawKey?.trim().orEmpty()
        if (clean.isBlank()) return false
        val upper = clean.uppercase(Locale.US)
        if (upper == "RESEND_API_KEY_DEFAULT_VALUE" ||
            upper.contains("DEFAULT_VALUE") ||
            upper.contains("YOUR_") ||
            upper.contains("PLACEHOLDER") ||
            upper == "NULL"
        ) {
            return false
        }
        return clean.length >= 8
    }

    internal fun resolveResendFromAddress(rawFrom: String?): String {
        val clean = rawFrom?.trim().orEmpty()
        if (clean.isBlank() || '@' !in clean) return DEFAULT_RESEND_FROM
        val upper = clean.uppercase(Locale.US)
        if (upper.contains("DEFAULT_VALUE") || upper.contains("PLACEHOLDER")) {
            return DEFAULT_RESEND_FROM
        }
        return if ('<' in clean && '>' in clean) {
            clean
        } else {
            "LifeBuddy Family <$clean>"
        }
    }

    internal fun escapeHtml(raw: String): String = buildString(raw.length + 12) {
        raw.forEach { ch ->
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                '\'' -> append("&#39;")
                else -> append(ch)
            }
        }
    }

    private fun sanitizeHeader(raw: String): String =
        raw.replace('\r', ' ').replace('\n', ' ').trim()

    internal fun buildPasscodeEmailSubjectAndBody(
        childName: String,
        passcode: String,
        reason: String,
        lockTitle: String = "Sleep Lock & App Guard",
        rotationSequence: Int = 1,
        timestampMillis: Long = System.currentTimeMillis(),
        snapshot: GuardianEmailSnapshot = GuardianEmailSnapshot()
    ): Pair<String, String> {
        val content = buildPasscodeEmailContent(
            childName = childName,
            passcode = passcode,
            reason = reason,
            lockTitle = lockTitle,
            rotationSequence = rotationSequence,
            timestampMillis = timestampMillis,
            snapshot = snapshot
        )
        return content.subject to content.textBody
    }

    internal fun buildPasscodeEmailContent(
        childName: String,
        passcode: String,
        reason: String,
        lockTitle: String = "Sleep Lock & App Guard",
        rotationSequence: Int = 1,
        timestampMillis: Long = System.currentTimeMillis(),
        snapshot: GuardianEmailSnapshot = GuardianEmailSnapshot()
    ): PasscodeEmailContent {
        val cleanChild = childName.trim().ifBlank { "Buddy" }
        val cleanLockTitle = lockTitle.trim().ifBlank { "Sleep Lock & App Guard" }
        val cleanReason = reason.trim().ifBlank { "Parent guardian security rotation." }
        val timeLabel = SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.getDefault()).format(Date(timestampMillis))
        val subject = sanitizeHeader("🌙 LifeBuddy Passcode #$rotationSequence ($cleanLockTitle) for $cleanChild")

        val shieldHeadline = when {
            snapshot.essentialShieldsReady && snapshot.usageAccessReady ->
                "🟢 ${snapshot.activeShieldsCount}/${snapshot.totalShieldsCount} Android Shields Active — Full Lockdown Ready"
            snapshot.essentialShieldsReady ->
                "🟢 ${snapshot.activeShieldsCount}/${snapshot.totalShieldsCount} Core Shields Active (Overlay + Accessibility ON)"
            else ->
                "⚠️ ${snapshot.activeShieldsCount}/${snapshot.totalShieldsCount} Shields Active — Enable Overlay & Accessibility"
        }

        val spacedDigits = passcode.trim().toCharArray().joinToString("  ")

        val textBody = buildString {
            appendLine("🌙 LIFEBUDDY GUARDIAN VAULT — CODE #$rotationSequence")
            appendLine("Child: $cleanChild • Mode: $cleanLockTitle")
            appendLine("Generated: $timeLabel")
            if (snapshot.unlockSummaryLabel.isNotBlank()) {
                appendLine("Lock Window: ${snapshot.unlockSummaryLabel}")
            }
            appendLine("Details: $cleanReason")
            appendLine()
            appendLine("Current One-Time 6-Digit Passcode (#$rotationSequence):")
            appendLine("    $passcode")
            appendLine()
            appendLine("Shield & Lock Status: $shieldHeadline")
            appendLine("- Display Over Apps: ${if (snapshot.overlayReady) "ON" else "OFF"}")
            appendLine("- App Guard Accessibility: ${if (snapshot.accessibilityReady) "ON" else "OFF"}")
            appendLine("- Usage Access Monitor: ${if (snapshot.usageAccessReady) "ON" else "OFF"}")
            appendLine()
            appendLine("How to Unlock:")
            appendLine("1. Open the LifeBuddy Sleep Screen or blocked-app shield.")
            appendLine("2. Enter the 6 digits above and tap Unlock.")
            appendLine("3. Previous codes retire immediately and LifeBuddy auto-rotates after unlock.")
            appendLine()
            appendLine("Today's Snapshot for $cleanChild:")
            appendLine("- 💧 Water: ${snapshot.waterCompleted} / ${snapshot.waterGoal.coerceAtLeast(1)} cups")
            appendLine("- ✅ Habits: ${snapshot.routinesCompleted} / ${snapshot.routinesTotal.coerceAtLeast(1)} routines")
            appendLine("- 🔥 Streak: ${snapshot.streakDays} days")
            appendLine()
            appendLine("Quick Tips:")
            appendLine("- Other apps still opening? Open Bedtime -> Shield Setup and turn on Display Over Apps + App Guard Accessibility.")
            appendLine("- Missed an email? Codes sync to your Parent Cloud Vault in Guardian Mode and queue for retry when offline.")
            appendLine()
            appendLine("- LifeBuddy Family Wellness")
        }

        val escChild = escapeHtml(cleanChild)
        val escLockTitle = escapeHtml(cleanLockTitle)
        val escReason = escapeHtml(cleanReason)
        val escTime = escapeHtml(timeLabel)
        val escPasscodeSpaced = escapeHtml(spacedDigits.ifBlank { passcode })
        val escMascot = escapeHtml("${snapshot.mascotEmoji.ifBlank { "🌿" }} ${snapshot.mascotName.ifBlank { "LifeBuddy" }}")
        val escWindow = escapeHtml(snapshot.unlockSummaryLabel.trim())
        val shieldPillBg = if (snapshot.essentialShieldsReady) "#13382F" else "#3B2912"
        val shieldPillBorder = if (snapshot.essentialShieldsReady) "#34D399" else "#FBBF24"
        val shieldPillText = if (snapshot.essentialShieldsReady) "#A7F3D0" else "#FDE68A"
        val escShieldHeadline = escapeHtml(shieldHeadline)

        fun shieldChip(label: String, enabled: Boolean): String {
            val bg = if (enabled) "#102E2C" else "#2B1E28"
            val fg = if (enabled) "#6EE7B7" else "#FCA5A5"
            val mark = if (enabled) "✅" else "⬜"
            return "<span style=\"display:inline-block;margin:3px 4px 3px 0;padding:5px 10px;border-radius:999px;background-color:$bg;color:$fg;font-size:12px;font-weight:600;border:1px solid ${if (enabled) "#1F5D4F" else "#5D2B3E"};\">$mark ${escapeHtml(label)}</span>"
        }

        val htmlBody = buildString {
            append("<!DOCTYPE html>\r\n")
            append("<html lang=\"en\">\r\n<head>\r\n")
            append("<meta charset=\"UTF-8\">\r\n")
            append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1.0\">\r\n")
            append("<title>${escapeHtml(subject)}</title>\r\n")
            append("</head>\r\n")
            append("<body style=\"margin:0;padding:0;background-color:#070B1A;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;color:#F8FAFC;\">\r\n")
            append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"background-color:#070B1A;padding:24px 12px;\">\r\n")
            append("<tr><td align=\"center\">\r\n")
            append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"max-width:600px;background-color:#111936;border-radius:24px;border:1px solid #2B3B75;overflow:hidden;\">\r\n")

            // Top Aurora Banner
            append("<tr><td style=\"padding:24px 24px 18px 24px;background-color:#16224A;background-image:linear-gradient(135deg,#0E1736 0%,#1A2959 60%,#23326B 100%);border-bottom:1px solid #2D3F7E;\">\r\n")
            append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\">\r\n<tr>\r\n")
            append("<td style=\"vertical-align:middle;\">\r\n")
            append("<div style=\"font-size:12px;letter-spacing:1.4px;text-transform:uppercase;color:#A5B4FC;font-weight:700;\">🌙 LIFEBUDDY GUARDIAN VAULT</div>\r\n")
            append("<div style=\"font-size:22px;font-weight:800;color:#FFFFFF;margin-top:6px;line-height:1.25;\">Unlock Code for $escChild</div>\r\n")
            append("<div style=\"font-size:13px;color:#CBD5E1;margin-top:4px;\">$escLockTitle • $escMascot</div>\r\n")
            append("</td>\r\n")
            append("<td align=\"right\" style=\"vertical-align:top;padding-left:10px;\">\r\n")
            append("<span style=\"display:inline-block;padding:6px 12px;border-radius:999px;background-color:#262E59;border:1px solid #F4C46B;color:#FDE68A;font-size:12px;font-weight:800;white-space:nowrap;\">✨ CODE #$rotationSequence</span>\r\n")
            append("</td>\r\n</tr></table>\r\n")
            append("</td></tr>\r\n")

            // Section 1: Glowing 6-Digit Code Vault Box & Lock Summary
            append("<tr><td style=\"padding:22px 24px 8px 24px;\">\r\n")
            append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"background-color:#090E23;border:2px solid #F4C46B;border-radius:18px;\">\r\n")
            append("<tr><td align=\"center\" style=\"padding:20px 16px;\">\r\n")
            append("<div style=\"font-size:11px;letter-spacing:1.5px;text-transform:uppercase;color:#FDE68A;font-weight:700;\">🔑 ONE-TIME 6-DIGIT PARENT PASSCODE</div>\r\n")
            append("<div style=\"margin:14px 0 10px 0;padding:14px 18px;background-color:#111A3D;border:1px dashed #7C6536;border-radius:14px;font-family:'Courier New',Courier,monospace;font-size:34px;line-height:1.1;font-weight:900;letter-spacing:6px;color:#F4C46B;\">$escPasscodeSpaced</div>\r\n")
            append("<div style=\"font-size:13px;color:#E2E8F0;line-height:1.5;\">$escReason</div>\r\n")
            if (escWindow.isNotBlank()) {
                append("<div style=\"font-size:12px;color:#93C5FD;margin-top:6px;font-weight:600;\">⏰ $escWindow</div>\r\n")
            }
            append("<div style=\"font-size:12px;color:#94A3B8;margin-top:6px;\">🕒 Generated $escTime</div>\r\n")
            append("</td></tr></table>\r\n")
            append("</td></tr>\r\n")

            // Section 2: Shield & Lock Status Badge + Unlock Instructions
            append("<tr><td style=\"padding:14px 24px 8px 24px;\">\r\n")
            append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"background-color:#0D1530;border:1px solid #263569;border-radius:16px;\">\r\n")
            append("<tr><td style=\"padding:16px 18px;\">\r\n")
            append("<div style=\"font-size:12px;letter-spacing:1px;text-transform:uppercase;color:#93C5FD;font-weight:700;margin-bottom:10px;\">🛡️ SHIELD &amp; LOCK STATUS</div>\r\n")
            append("<div style=\"display:inline-block;padding:7px 12px;border-radius:10px;background-color:$shieldPillBg;border:1px solid $shieldPillBorder;color:$shieldPillText;font-size:13px;font-weight:700;\">$escShieldHeadline</div>\r\n")
            append("<div style=\"margin-top:10px;\">")
            append(shieldChip("Display Over Apps", snapshot.overlayReady))
            append(shieldChip("Accessibility Guard", snapshot.accessibilityReady))
            append(shieldChip("Usage Monitor", snapshot.usageAccessReady))
            append("</div>\r\n")
            append("<div style=\"margin-top:14px;padding-top:12px;border-top:1px solid #1E2B57;font-size:13px;color:#E2E8F0;line-height:1.6;\">\r\n")
            append("<strong style=\"color:#FFFFFF;\">🔓 How to Unlock:</strong><br>\r\n")
            append("1. Open the LifeBuddy Sleep Screen or blocked-app shield.<br>\r\n")
            append("2. Type the 6-digit code above and tap <strong>Unlock</strong>.<br>\r\n")
            append("3. Previous codes retire right away and LifeBuddy rotates to a brand-new code after unlock.\r\n")
            append("</div>\r\n")
            append("</td></tr></table>\r\n")
            append("</td></tr>\r\n")

            // Section 3: Child Daily Water, Habits & Streak Snapshot
            val waterGoalSafe = snapshot.waterGoal.coerceAtLeast(1)
            val routinesGoalSafe = snapshot.routinesTotal.coerceAtLeast(1)
            append("<tr><td style=\"padding:14px 24px 8px 24px;\">\r\n")
            append("<div style=\"font-size:12px;letter-spacing:1px;text-transform:uppercase;color:#93C5FD;font-weight:700;margin-bottom:10px;\">🌿 TODAY'S SNAPSHOT FOR $escChild</div>\r\n")
            append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\">\r\n<tr>\r\n")
            append("<td width=\"32%\" style=\"background-color:#0D1C36;border:1px solid #1E4976;border-radius:14px;padding:12px 8px;text-align:center;vertical-align:top;\">\r\n")
            append("<div style=\"font-size:18px;\">💧</div>\r\n")
            append("<div style=\"font-size:11px;color:#93C5FD;font-weight:700;margin-top:2px;\">WATER</div>\r\n")
            append("<div style=\"font-size:17px;color:#FFFFFF;font-weight:800;margin-top:4px;\">${snapshot.waterCompleted} / $waterGoalSafe</div>\r\n")
            append("<div style=\"font-size:11px;color:#94A3B8;\">cups today</div>\r\n")
            append("</td>\r\n<td width=\"2%\"></td>\r\n")
            append("<td width=\"32%\" style=\"background-color:#0E2332;border:1px solid #1B5E4E;border-radius:14px;padding:12px 8px;text-align:center;vertical-align:top;\">\r\n")
            append("<div style=\"font-size:18px;\">✅</div>\r\n")
            append("<div style=\"font-size:11px;color:#6EE7B7;font-weight:700;margin-top:2px;\">HABITS</div>\r\n")
            append("<div style=\"font-size:17px;color:#FFFFFF;font-weight:800;margin-top:4px;\">${snapshot.routinesCompleted} / $routinesGoalSafe</div>\r\n")
            append("<div style=\"font-size:11px;color:#94A3B8;\">routines</div>\r\n")
            append("</td>\r\n<td width=\"2%\"></td>\r\n")
            append("<td width=\"32%\" style=\"background-color:#231838;border:1px solid #6D44B8;border-radius:14px;padding:12px 8px;text-align:center;vertical-align:top;\">\r\n")
            append("<div style=\"font-size:18px;\">🔥</div>\r\n")
            append("<div style=\"font-size:11px;color:#FDE68A;font-weight:700;margin-top:2px;\">STREAK</div>\r\n")
            append("<div style=\"font-size:17px;color:#FFFFFF;font-weight:800;margin-top:4px;\">${snapshot.streakDays}d</div>\r\n")
            append("<div style=\"font-size:11px;color:#94A3B8;\">active run</div>\r\n")
            append("</td>\r\n</tr></table>\r\n")
            append("</td></tr>\r\n")

            // Section 4: Quick Troubleshooting Tips Card
            append("<tr><td style=\"padding:14px 24px 22px 24px;\">\r\n")
            append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"background-color:#151F42;border:1px solid #2D3D75;border-radius:16px;\">\r\n")
            append("<tr><td style=\"padding:15px 18px;font-size:12.5px;color:#CBD5E1;line-height:1.6;\">\r\n")
            append("<div style=\"font-size:12px;letter-spacing:0.8px;text-transform:uppercase;color:#FDE68A;font-weight:700;margin-bottom:6px;\">💡 QUICK TROUBLESHOOTING TIPS</div>\r\n")
            append("• <strong style=\"color:#FFFFFF;\">Other apps still open?</strong> Open <em>Bedtime → Shield Setup</em> and enable both <strong>Display Over Apps</strong> and <strong>App Guard Accessibility</strong>.<br>\r\n")
            append("• <strong style=\"color:#FFFFFF;\">Need backup access?</strong> Every code syncs automatically to <em>Guardian Mode → Parent Cloud Vault</em> and retries when back online.\r\n")
            append("</td></tr></table>\r\n")
            append("<div style=\"text-align:center;font-size:11.5px;color:#64748B;margin-top:16px;\">Sent securely by LifeBuddy Family Wellness 🌿🌙</div>\r\n")
            append("</td></tr>\r\n")

            append("</table>\r\n</td></tr></table>\r\n</body>\r\n</html>\r\n")
        }

        return PasscodeEmailContent(
            subject = subject,
            textBody = textBody,
            htmlBody = htmlBody
        )
    }

    internal fun buildResendPayloadJson(
        fromAddress: String,
        recipientEmail: String,
        subject: String,
        textBody: String,
        htmlBody: String = ""
    ): String {
        val obj = JSONObject()
            .put("from", fromAddress)
            .put("to", JSONArray().put(recipientEmail))
            .put("subject", sanitizeHeader(subject))
            .put("text", textBody)
        if (htmlBody.isNotBlank()) {
            obj.put("html", htmlBody)
        }
        return obj.toString()
    }

    internal fun buildGmailMimeMessage(
        recipientEmail: String,
        subject: String,
        textBody: String,
        htmlBody: String
    ): String {
        val boundary = "lifebuddy_aurora_${System.currentTimeMillis()}"
        return buildString {
            append("To: ").append(sanitizeHeader(recipientEmail)).append("\r\n")
            append("Subject: ").append(sanitizeHeader(subject)).append("\r\n")
            append("MIME-Version: 1.0\r\n")
            append("Content-Type: multipart/alternative; boundary=\"").append(boundary).append("\"\r\n")
            append("\r\n")
            append("--").append(boundary).append("\r\n")
            append("Content-Type: text/plain; charset=\"UTF-8\"\r\n")
            append("Content-Transfer-Encoding: 8bit\r\n\r\n")
            append(textBody.replace("\r\n", "\n").replace("\n", "\r\n")).append("\r\n")
            append("--").append(boundary).append("\r\n")
            append("Content-Type: text/html; charset=\"UTF-8\"\r\n")
            append("Content-Transfer-Encoding: 8bit\r\n\r\n")
            append(htmlBody.replace("\r\n", "\n").replace("\n", "\r\n")).append("\r\n")
            append("--").append(boundary).append("--\r\n")
        }
    }

    internal fun extractApiErrorMessage(rawBody: String): String {
        val trimmed = rawBody.trim()
        if (trimmed.isBlank()) return ""
        return runCatching {
            val obj = JSONObject(trimmed)
            obj.optString("message").ifBlank { obj.optString("error") }
        }.getOrDefault("").ifBlank { trimmed.take(140) }
    }

    suspend fun requestGmailAuthorization(context: Context): EmailSendResult {
        return withContext(Dispatchers.IO) {
            try {
                val req = AuthorizationRequest.builder()
                    .setRequestedScopes(listOf(Scope(GMAIL_SEND_SCOPE)))
                    .build()
                val res = Identity.getAuthorizationClient(context).authorize(req).await()
                if (res.hasResolution()) {
                    EmailSendResult.NeedsConsent(
                        pendingIntent = res.pendingIntent,
                        message = "Confirm Gmail permission to automatically send rotating passcodes."
                    )
                } else if (!res.accessToken.isNullOrBlank()) {
                    EmailSendResult.Sent("", viaChannel = "Gmail")
                } else {
                    EmailSendResult.Failed("Could not obtain Gmail authorization token.")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Gmail auth request failed: ${e.message}")
                EmailSendResult.Failed(
                    message = "Gmail sign-in is unavailable on this device. Add RESEND_API_KEY in AI Studio Secrets for automatic emails without Google sign-in."
                )
            }
        }
    }

    suspend fun sendRotatingPasscodeEmail(
        context: Context,
        recipientEmail: String,
        childName: String,
        passcode: String,
        reason: String,
        lockTitle: String = "Sleep Lock & App Guard",
        rotationSequence: Int = 1,
        snapshot: GuardianEmailSnapshot = GuardianEmailSnapshot()
    ): EmailSendResult {
        val cleanRecipient = recipientEmail.trim()
        if (!isValidEmailFormat(cleanRecipient)) {
            return EmailSendResult.Failed("Set a valid Guardian Email in Guardian Mode first.")
        }

        return withContext(Dispatchers.IO) {
            val cleanChild = childName.ifBlank { "Buddy" }
            val apiKey = BuildConfig.RESEND_API_KEY.trim()
            if (isConfiguredEmailApiKey(apiKey)) {
                val resendResult = postResendEmail(
                    apiKey = apiKey,
                    fromAddress = resolveResendFromAddress(BuildConfig.RESEND_FROM_EMAIL),
                    recipientEmail = cleanRecipient,
                    childName = cleanChild,
                    passcode = passcode,
                    reason = reason,
                    lockTitle = lockTitle,
                    rotationSequence = rotationSequence,
                    snapshot = snapshot
                )
                if (resendResult is EmailSendResult.Sent) {
                    return@withContext resendResult
                }
                val silentGmail = trySendViaSilentGmail(
                    context = context,
                    recipientEmail = cleanRecipient,
                    childName = cleanChild,
                    passcode = passcode,
                    reason = reason,
                    lockTitle = lockTitle,
                    rotationSequence = rotationSequence,
                    snapshot = snapshot
                )
                if (silentGmail is EmailSendResult.Sent) {
                    return@withContext silentGmail
                }
                return@withContext resendResult
            }

            try {
                val req = AuthorizationRequest.builder()
                    .setRequestedScopes(listOf(Scope(GMAIL_SEND_SCOPE)))
                    .build()
                val authResult = Identity.getAuthorizationClient(context).authorize(req).await()
                if (authResult.hasResolution()) {
                    return@withContext EmailSendResult.NeedsConsent(
                        pendingIntent = authResult.pendingIntent,
                        message = "Add RESEND_API_KEY in AI Studio Secrets (no sign-in needed) or connect Gmail in Guardian Mode."
                    )
                }
                val token = authResult.accessToken
                if (token.isNullOrBlank()) {
                    return@withContext EmailSendResult.Failed(
                        "Email delivery not configured — add RESEND_API_KEY in AI Studio Secrets or connect Gmail in Guardian Mode."
                    )
                }
                postGmailMessage(
                    accessToken = token,
                    recipientEmail = cleanRecipient,
                    childName = cleanChild,
                    passcode = passcode,
                    reason = reason,
                    lockTitle = lockTitle,
                    rotationSequence = rotationSequence,
                    snapshot = snapshot
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed sending guardian email: ${e.message}")
                EmailSendResult.Failed(
                    message = "Email delivery needs setup — add RESEND_API_KEY in AI Studio Secrets (works without Gmail sign-in) or connect Gmail in Guardian Mode."
                )
            }
        }
    }

    private suspend fun trySendViaSilentGmail(
        context: Context,
        recipientEmail: String,
        childName: String,
        passcode: String,
        reason: String,
        lockTitle: String,
        rotationSequence: Int,
        snapshot: GuardianEmailSnapshot
    ): EmailSendResult? {
        return try {
            val req = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(GMAIL_SEND_SCOPE)))
                .build()
            val authResult = Identity.getAuthorizationClient(context).authorize(req).await()
            val token = if (!authResult.hasResolution()) authResult.accessToken else null
            if (token.isNullOrBlank()) {
                null
            } else {
                postGmailMessage(
                    accessToken = token,
                    recipientEmail = recipientEmail,
                    childName = childName,
                    passcode = passcode,
                    reason = reason,
                    lockTitle = lockTitle,
                    rotationSequence = rotationSequence,
                    snapshot = snapshot
                )
            }
        } catch (_: Exception) {
            null
        }
    }

    suspend fun sendLockdownPasscodeEmail(
        context: Context,
        recipientEmail: String,
        childName: String,
        passcode: String,
        reason: String,
        snapshot: GuardianEmailSnapshot = GuardianEmailSnapshot()
    ): EmailSendResult = sendRotatingPasscodeEmail(
        context = context,
        recipientEmail = recipientEmail,
        childName = childName,
        passcode = passcode,
        reason = reason,
        lockTitle = "Habit Lockdown & App Guard",
        rotationSequence = 1,
        snapshot = snapshot
    )

    suspend fun sendDiagnosticTestEmail(
        context: Context,
        recipientEmail: String,
        childName: String,
        snapshot: GuardianEmailSnapshot = GuardianEmailSnapshot()
    ): EmailSendResult {
        val cleanRecipient = recipientEmail.trim()
        if (!isValidEmailFormat(cleanRecipient)) {
            return EmailSendResult.Failed("Enter a valid parent email address first.")
        }
        val content = GuardianEmailTemplates.buildDiagnosticTestEmailContent(
            childName = childName,
            recipientEmail = cleanRecipient,
            snapshot = snapshot
        )
        return sendEmailContent(context = context, recipientEmail = cleanRecipient, content = content)
    }

    suspend fun sendWellnessDigestEmail(
        context: Context,
        recipientEmail: String,
        childName: String,
        digestPeriodLabel: String,
        report: WeeklyWellnessReport,
        snapshot: GuardianEmailSnapshot = GuardianEmailSnapshot(),
        screenUsedMinutesToday: Int = 0,
        screenLimitMinutes: Int = 300
    ): EmailSendResult {
        val cleanRecipient = recipientEmail.trim()
        if (!isValidEmailFormat(cleanRecipient)) {
            return EmailSendResult.Failed("Set a valid parent email in Guardian Mode first.")
        }
        val content = GuardianEmailTemplates.buildWellnessDigestEmailContent(
            childName = childName,
            digestPeriodLabel = digestPeriodLabel,
            report = report,
            snapshot = snapshot,
            screenUsedMinutesToday = screenUsedMinutesToday,
            screenLimitMinutes = screenLimitMinutes
        )
        return sendEmailContent(context = context, recipientEmail = cleanRecipient, content = content)
    }

    private suspend fun sendEmailContent(
        context: Context,
        recipientEmail: String,
        content: PasscodeEmailContent
    ): EmailSendResult = withContext(Dispatchers.IO) {
        val apiKey = BuildConfig.RESEND_API_KEY.trim()
        if (isConfiguredEmailApiKey(apiKey)) {
            val resendResult = postResendContent(
                apiKey = apiKey,
                fromAddress = resolveResendFromAddress(BuildConfig.RESEND_FROM_EMAIL),
                recipientEmail = recipientEmail,
                content = content
            )
            if (resendResult is EmailSendResult.Sent) {
                return@withContext resendResult
            }
            val silentGmail = trySendCustomContentViaSilentGmail(
                context = context,
                recipientEmail = recipientEmail,
                content = content
            )
            if (silentGmail is EmailSendResult.Sent) {
                return@withContext silentGmail
            }
            return@withContext resendResult
        }

        try {
            val req = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(GMAIL_SEND_SCOPE)))
                .build()
            val authResult = Identity.getAuthorizationClient(context).authorize(req).await()
            if (authResult.hasResolution()) {
                return@withContext EmailSendResult.NeedsConsent(
                    pendingIntent = authResult.pendingIntent,
                    message = "Add RESEND_API_KEY in AI Studio Secrets or connect Gmail in Guardian Mode."
                )
            }
            val token = authResult.accessToken
            if (token.isNullOrBlank()) {
                return@withContext EmailSendResult.Failed(
                    "Email delivery not configured — add RESEND_API_KEY in AI Studio Secrets or connect Gmail in Guardian Mode."
                )
            }
            postGmailContent(
                accessToken = token,
                recipientEmail = recipientEmail,
                content = content
            )
        } catch (e: Exception) {
            Log.w(TAG, "Failed sending custom guardian email: ${e.message}")
            EmailSendResult.Failed(
                message = "Email delivery needs setup — add RESEND_API_KEY in AI Studio Secrets or connect Gmail in Guardian Mode."
            )
        }
    }

    private suspend fun trySendCustomContentViaSilentGmail(
        context: Context,
        recipientEmail: String,
        content: PasscodeEmailContent
    ): EmailSendResult? {
        return try {
            val req = AuthorizationRequest.builder()
                .setRequestedScopes(listOf(Scope(GMAIL_SEND_SCOPE)))
                .build()
            val authResult = Identity.getAuthorizationClient(context).authorize(req).await()
            val token = if (!authResult.hasResolution()) authResult.accessToken else null
            if (token.isNullOrBlank()) {
                null
            } else {
                postGmailContent(accessToken = token, recipientEmail = recipientEmail, content = content)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun postResendContent(
        apiKey: String,
        fromAddress: String,
        recipientEmail: String,
        content: PasscodeEmailContent
    ): EmailSendResult {
        val payload = buildResendPayloadJson(
            fromAddress = fromAddress,
            recipientEmail = recipientEmail,
            subject = content.subject,
            textBody = content.textBody,
            htmlBody = content.htmlBody
        )
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(RESEND_SEND_ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 12_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }
            OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { writer ->
                writer.write(payload)
                writer.flush()
            }
            val code = conn.responseCode
            if (code in 200..299) {
                EmailSendResult.Sent(recipientEmail, viaChannel = "Email API")
            } else {
                val errText = runCatching { conn.errorStream?.bufferedReader()?.readText() }.getOrNull().orEmpty()
                val detail = extractApiErrorMessage(errText)
                val suffix = if (detail.isNotBlank()) ": $detail" else ""
                EmailSendResult.Failed("Email API error (HTTP $code)$suffix")
            }
        } catch (e: Exception) {
            EmailSendResult.Failed("Network error while emailing $recipientEmail: ${e.message ?: "offline"}")
        } finally {
            conn?.disconnect()
        }
    }

    private fun postGmailContent(
        accessToken: String,
        recipientEmail: String,
        content: PasscodeEmailContent
    ): EmailSendResult {
        val mime = buildGmailMimeMessage(
            recipientEmail = recipientEmail,
            subject = content.subject,
            textBody = content.textBody,
            htmlBody = content.htmlBody
        )
        val encodedRaw = Base64.encodeToString(
            mime.toByteArray(StandardCharsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP
        )
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(GMAIL_SEND_ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 12_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            val payload = JSONObject().put("raw", encodedRaw).toString()
            OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { writer ->
                writer.write(payload)
                writer.flush()
            }
            val code = conn.responseCode
            if (code in 200..299) {
                EmailSendResult.Sent(recipientEmail, viaChannel = "Gmail")
            } else {
                EmailSendResult.Failed("Gmail returned HTTP $code")
            }
        } catch (e: Exception) {
            EmailSendResult.Failed("Network error while emailing $recipientEmail: ${e.message ?: "offline"}")
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun sendWithAccessToken(
        accessToken: String,
        recipientEmail: String,
        childName: String,
        passcode: String,
        reason: String,
        lockTitle: String = "Sleep Lock & App Guard",
        rotationSequence: Int = 1,
        snapshot: GuardianEmailSnapshot = GuardianEmailSnapshot()
    ): EmailSendResult = withContext(Dispatchers.IO) {
        postGmailMessage(
            accessToken = accessToken,
            recipientEmail = recipientEmail.trim(),
            childName = childName.ifBlank { "Buddy" },
            passcode = passcode,
            reason = reason,
            lockTitle = lockTitle,
            rotationSequence = rotationSequence,
            snapshot = snapshot
        )
    }

    private fun postResendEmail(
        apiKey: String,
        fromAddress: String,
        recipientEmail: String,
        childName: String,
        passcode: String,
        reason: String,
        lockTitle: String,
        rotationSequence: Int,
        snapshot: GuardianEmailSnapshot
    ): EmailSendResult {
        val content = buildPasscodeEmailContent(
            childName = childName,
            passcode = passcode,
            reason = reason,
            lockTitle = lockTitle,
            rotationSequence = rotationSequence,
            snapshot = snapshot
        )
        val payload = buildResendPayloadJson(
            fromAddress = fromAddress,
            recipientEmail = recipientEmail,
            subject = content.subject,
            textBody = content.textBody,
            htmlBody = content.htmlBody
        )

        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(RESEND_SEND_ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 12_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $apiKey")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                setRequestProperty("Accept", "application/json")
            }
            OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { writer ->
                writer.write(payload)
                writer.flush()
            }
            val code = conn.responseCode
            if (code in 200..299) {
                EmailSendResult.Sent(recipientEmail, viaChannel = "Email API")
            } else {
                val errText = runCatching { conn.errorStream?.bufferedReader()?.readText() }.getOrNull().orEmpty()
                val detail = extractApiErrorMessage(errText)
                Log.w(TAG, "Resend API HTTP $code: $errText")
                val suffix = if (detail.isNotBlank()) ": $detail" else ""
                EmailSendResult.Failed("Email API error (HTTP $code)$suffix")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Resend API request exception: ${e.message}")
            EmailSendResult.Failed("Network error while emailing $recipientEmail via Email API — queued for retry.")
        } finally {
            conn?.disconnect()
        }
    }

    private fun postGmailMessage(
        accessToken: String,
        recipientEmail: String,
        childName: String,
        passcode: String,
        reason: String,
        lockTitle: String = "Sleep Lock & App Guard",
        rotationSequence: Int = 1,
        snapshot: GuardianEmailSnapshot = GuardianEmailSnapshot()
    ): EmailSendResult {
        val content = buildPasscodeEmailContent(
            childName = childName,
            passcode = passcode,
            reason = reason,
            lockTitle = lockTitle,
            rotationSequence = rotationSequence,
            snapshot = snapshot
        )

        val mime = buildGmailMimeMessage(
            recipientEmail = recipientEmail,
            subject = content.subject,
            textBody = content.textBody,
            htmlBody = content.htmlBody
        )

        val encodedRaw = Base64.encodeToString(
            mime.toByteArray(StandardCharsets.UTF_8),
            Base64.URL_SAFE or Base64.NO_WRAP
        )

        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(GMAIL_SEND_ENDPOINT).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                connectTimeout = 10_000
                readTimeout = 12_000
                doOutput = true
                setRequestProperty("Authorization", "Bearer $accessToken")
                setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            }
            val payload = JSONObject().put("raw", encodedRaw).toString()
            OutputStreamWriter(conn.outputStream, StandardCharsets.UTF_8).use { writer ->
                writer.write(payload)
                writer.flush()
            }
            val code = conn.responseCode
            if (code in 200..299) {
                EmailSendResult.Sent(recipientEmail, viaChannel = "Gmail")
            } else {
                val errText = runCatching { conn.errorStream?.bufferedReader()?.readText() }.getOrNull().orEmpty()
                Log.w(TAG, "Gmail send HTTP $code: $errText")
                EmailSendResult.Failed("Gmail returned HTTP $code — code queued & synced to Parent Cloud Vault.")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Gmail HTTP request exception: ${e.message}")
            EmailSendResult.Failed("Network error while emailing $recipientEmail — queued for automatic retry.")
        } finally {
            conn?.disconnect()
        }
    }
}


package com.example.email

import android.app.PendingIntent
import android.content.Context
import android.util.Base64
import android.util.Log
import com.example.BuildConfig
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

    internal fun buildPasscodeEmailSubjectAndBody(
        childName: String,
        passcode: String,
        reason: String,
        lockTitle: String = "Sleep Lock & App Guard",
        rotationSequence: Int = 1,
        timestampMillis: Long = System.currentTimeMillis()
    ): Pair<String, String> {
        val cleanChild = childName.ifBlank { "Buddy" }
        val timeLabel = SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.getDefault()).format(Date(timestampMillis))
        val subject = "LifeBuddy Rotating Passcode #$rotationSequence ($lockTitle) for $cleanChild"
        val body = buildString {
            appendLine("Hello Parent / Guardian,")
            appendLine()
            appendLine("LifeBuddy generated a fresh one-time 6-digit unlock passcode on $timeLabel.")
            appendLine("Mode: $lockTitle")
            appendLine("Details: $reason")
            appendLine()
            appendLine("Current One-Time 6-Digit Passcode (#$rotationSequence):")
            appendLine("    $passcode")
            appendLine()
            appendLine("Security Notice:")
            appendLine("- Previous codes are permanently retired.")
            appendLine("- As soon as this code is used to unlock Sleep Lock, App Guard, or Habit Lockdown, LifeBuddy automatically rotates to a brand-new code.")
            appendLine()
            appendLine("- LifeBuddy Family Wellness")
        }
        return subject to body
    }

    internal fun buildResendPayloadJson(
        fromAddress: String,
        recipientEmail: String,
        subject: String,
        textBody: String
    ): String {
        return JSONObject()
            .put("from", fromAddress)
            .put("to", JSONArray().put(recipientEmail))
            .put("subject", subject)
            .put("text", textBody)
            .toString()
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
        rotationSequence: Int = 1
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
                    rotationSequence = rotationSequence
                )
                if (resendResult is EmailSendResult.Sent) {
                    return@withContext resendResult
                }
                // Try silent Gmail fallback only if Gmail token is already authorized without UI prompt
                val silentGmail = trySendViaSilentGmail(
                    context = context,
                    recipientEmail = cleanRecipient,
                    childName = cleanChild,
                    passcode = passcode,
                    reason = reason,
                    lockTitle = lockTitle,
                    rotationSequence = rotationSequence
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
                    rotationSequence = rotationSequence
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
        rotationSequence: Int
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
                    rotationSequence = rotationSequence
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
        reason: String
    ): EmailSendResult = sendRotatingPasscodeEmail(
        context = context,
        recipientEmail = recipientEmail,
        childName = childName,
        passcode = passcode,
        reason = reason,
        lockTitle = "Habit Lockdown & App Guard",
        rotationSequence = 1
    )

    suspend fun sendWithAccessToken(
        accessToken: String,
        recipientEmail: String,
        childName: String,
        passcode: String,
        reason: String,
        lockTitle: String = "Sleep Lock & App Guard",
        rotationSequence: Int = 1
    ): EmailSendResult = withContext(Dispatchers.IO) {
        postGmailMessage(
            accessToken = accessToken,
            recipientEmail = recipientEmail.trim(),
            childName = childName.ifBlank { "Buddy" },
            passcode = passcode,
            reason = reason,
            lockTitle = lockTitle,
            rotationSequence = rotationSequence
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
        rotationSequence: Int
    ): EmailSendResult {
        val (subject, body) = buildPasscodeEmailSubjectAndBody(
            childName = childName,
            passcode = passcode,
            reason = reason,
            lockTitle = lockTitle,
            rotationSequence = rotationSequence
        )
        val payload = buildResendPayloadJson(
            fromAddress = fromAddress,
            recipientEmail = recipientEmail,
            subject = subject,
            textBody = body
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
        rotationSequence: Int = 1
    ): EmailSendResult {
        val (subject, body) = buildPasscodeEmailSubjectAndBody(
            childName = childName,
            passcode = passcode,
            reason = reason,
            lockTitle = lockTitle,
            rotationSequence = rotationSequence
        )

        val mime = buildString {
            append("To: ").append(recipientEmail).append("\r\n")
            append("Subject: ").append(subject).append("\r\n")
            append("Content-Type: text/plain; charset=\"UTF-8\"\r\n")
            append("MIME-Version: 1.0\r\n")
            append("\r\n")
            append(body)
        }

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


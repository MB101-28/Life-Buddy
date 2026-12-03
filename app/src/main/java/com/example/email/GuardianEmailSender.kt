package com.example.email

import android.app.PendingIntent
import android.content.Context
import android.util.Base64
import android.util.Log
import com.example.model.isValidEmailFormat
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface EmailSendResult {
    data class Sent(val recipientEmail: String) : EmailSendResult
    data class NeedsConsent(val pendingIntent: PendingIntent?, val message: String) : EmailSendResult
    data class Failed(val message: String, val isOfflineOrConfig: Boolean = true) : EmailSendResult
}

object GuardianEmailSender {
    const val GMAIL_SEND_SCOPE = "https://www.googleapis.com/auth/gmail.send"
    private const val GMAIL_SEND_ENDPOINT = "https://gmail.googleapis.com/gmail/v1/users/me/messages/send"
    private const val TAG = "GuardianEmailSender"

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
                        message = "Confirm Gmail permission to enable automatic guardian passcode emails."
                    )
                } else if (!res.accessToken.isNullOrBlank()) {
                    EmailSendResult.Sent("")
                } else {
                    EmailSendResult.Failed("Could not obtain Gmail authorization token.")
                }
            } catch (e: Exception) {
                Log.w(TAG, "Gmail auth request failed: ${e.message}")
                EmailSendResult.Failed(
                    message = e.localizedMessage ?: "Gmail authorization is unavailable on this device. Use Parent 4-Digit PIN anytime."
                )
            }
        }
    }

    suspend fun sendLockdownPasscodeEmail(
        context: Context,
        recipientEmail: String,
        childName: String,
        passcode: String,
        reason: String
    ): EmailSendResult {
        val cleanRecipient = recipientEmail.trim()
        if (!isValidEmailFormat(cleanRecipient)) {
            return EmailSendResult.Failed("Set a valid Guardian Email in Guardian Mode first.")
        }

        return withContext(Dispatchers.IO) {
            try {
                val req = AuthorizationRequest.builder()
                    .setRequestedScopes(listOf(Scope(GMAIL_SEND_SCOPE)))
                    .build()
                val authResult = Identity.getAuthorizationClient(context).authorize(req).await()
                if (authResult.hasResolution()) {
                    return@withContext EmailSendResult.NeedsConsent(
                        pendingIntent = authResult.pendingIntent,
                        message = "Gmail auto-send needs parent approval in Guardian Mode. Unlock with Parent 4-Digit PIN meanwhile."
                    )
                }
                val token = authResult.accessToken
                if (token.isNullOrBlank()) {
                    return@withContext EmailSendResult.Failed(
                        "Gmail token unavailable — unlock offline with Parent 4-Digit PIN."
                    )
                }
                postGmailMessage(
                    accessToken = token,
                    recipientEmail = cleanRecipient,
                    childName = childName.ifBlank { "Buddy" },
                    passcode = passcode,
                    reason = reason
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed sending guardian email: ${e.message}")
                EmailSendResult.Failed(
                    message = "Could not send email right now (${e.localizedMessage ?: "offline"}). Parent 4-Digit PIN works offline."
                )
            }
        }
    }

    suspend fun sendWithAccessToken(
        accessToken: String,
        recipientEmail: String,
        childName: String,
        passcode: String,
        reason: String
    ): EmailSendResult = withContext(Dispatchers.IO) {
        postGmailMessage(
            accessToken = accessToken,
            recipientEmail = recipientEmail.trim(),
            childName = childName.ifBlank { "Buddy" },
            passcode = passcode,
            reason = reason
        )
    }

    private fun postGmailMessage(
        accessToken: String,
        recipientEmail: String,
        childName: String,
        passcode: String,
        reason: String
    ): EmailSendResult {
        val timeLabel = SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.getDefault()).format(Date())
        val subject = "LifeBuddy Habit Lockdown Passcode for $childName"
        val body = buildString {
            appendLine("Hello Guardian,")
            appendLine()
            appendLine("LifeBuddy placed $childName's app into Habit Lockdown on $timeLabel.")
            appendLine("Reason: $reason")
            appendLine()
            appendLine("One-Time 6-Digit Unlock Passcode:")
            appendLine("    $passcode")
            appendLine()
            appendLine("Enter this 6-digit code (or your 4-digit Guardian PIN) on the Habit Lockdown screen to unlock LifeBuddy.")
            appendLine()
            appendLine("- LifeBuddy Family Wellness")
        }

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
                EmailSendResult.Sent(recipientEmail)
            } else {
                val errText = runCatching { conn.errorStream?.bufferedReader()?.readText() }.getOrNull().orEmpty()
                Log.w(TAG, "Gmail send HTTP $code: $errText")
                EmailSendResult.Failed("Gmail returned HTTP $code. Parent 4-Digit PIN still unlocks offline.")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Gmail HTTP request exception: ${e.message}")
            EmailSendResult.Failed("Network error while emailing $recipientEmail. Parent 4-Digit PIN works offline.")
        } finally {
            conn?.disconnect()
        }
    }
}

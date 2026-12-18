package com.example.email

import com.example.model.WeeklyWellnessReport
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

internal object GuardianEmailTemplates {

    fun buildDiagnosticTestEmailContent(
        childName: String,
        recipientEmail: String,
        snapshot: GuardianEmailSnapshot = GuardianEmailSnapshot(),
        timestampMillis: Long = System.currentTimeMillis()
    ): PasscodeEmailContent {
        val cleanChild = childName.trim().ifBlank { "Buddy" }
        val timeLabel = SimpleDateFormat("MMM d, yyyy 'at' h:mm a", Locale.getDefault()).format(Date(timestampMillis))
        val subject = "✅ LifeBuddy Parent Email Verified for $cleanChild"

        val textBody = buildString {
            appendLine("✅ LIFEBUDDY PARENT EMAIL VERIFIED")
            appendLine("Child Profile: $cleanChild")
            appendLine("Parent Inbox: ${recipientEmail.trim()}")
            appendLine("Verified: $timeLabel")
            appendLine()
            appendLine("Your Parent Guardian email is ready to receive:")
            appendLine("• 🔑 One-time 6-digit unlock passcodes for Sleep Lock & App Guard")
            appendLine("• 🚨 Security & missed-habit alerts")
            appendLine("• 📊 Daily/Weekly wellness summary digests")
            appendLine()
            appendLine("Android Shields Ready: ${snapshot.activeShieldsCount}/${snapshot.totalShieldsCount}")
            appendLine("• Display Over Apps: ${if (snapshot.overlayReady) "ON" else "OFF"}")
            appendLine("• App Guard Accessibility: ${if (snapshot.accessibilityReady) "ON" else "OFF"}")
            appendLine("• Usage Access Monitor: ${if (snapshot.usageAccessReady) "ON" else "OFF"}")
            appendLine()
            appendLine("— LifeBuddy Family Wellness 🌿")
        }

        val escChild = GuardianEmailSender.escapeHtml(cleanChild)
        val escEmail = GuardianEmailSender.escapeHtml(recipientEmail.trim())
        val escTime = GuardianEmailSender.escapeHtml(timeLabel)
        val escMascot = GuardianEmailSender.escapeHtml("${snapshot.mascotEmoji.ifBlank { "🌿" }} ${snapshot.mascotName.ifBlank { "LifeBuddy" }}")

        val htmlBody = buildString {
            append("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\">")
            append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1.0\"></head>")
            append("<body style=\"margin:0;padding:0;background-color:#070B1A;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;color:#F8FAFC;\">")
            append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"background-color:#070B1A;padding:24px 12px;\"><tr><td align=\"center\">")
            append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"max-width:600px;background-color:#111936;border-radius:24px;border:1px solid #2B3B75;overflow:hidden;\">")
            append("<tr><td style=\"padding:24px;background-color:#13382F;border-bottom:1px solid #1F5D4F;\">")
            append("<div style=\"font-size:12px;letter-spacing:1.3px;text-transform:uppercase;color:#6EE7B7;font-weight:700;\">✅ LIFEBUDDY GUARDIAN VERIFIED</div>")
            append("<div style=\"font-size:22px;font-weight:800;color:#FFFFFF;margin-top:6px;\">Parent Alerts Ready for $escChild</div>")
            append("<div style=\"font-size:13px;color:#CBD5E1;margin-top:4px;\">$escMascot • Verified $escTime</div>")
            append("</td></tr>")
            append("<tr><td style=\"padding:22px 24px;\">")
            append("<div style=\"background-color:#090E23;border:1px solid #2E427A;border-radius:16px;padding:18px;font-size:14px;line-height:1.6;color:#E2E8F0;\">")
            append("Emails from LifeBuddy are successfully delivering to <strong style=\"color:#FFFFFF;\">$escEmail</strong>.<br><br>")
            append("• 🔑 Rotating 6-digit unlock codes will land right here<br>")
            append("• 🛡️ Sleep Lock Shields ready: <strong>${snapshot.activeShieldsCount}/${snapshot.totalShieldsCount}</strong><br>")
            append("• 📊 Auto-Digests &amp; wellness highlights work automatically")
            append("</div>")
            append("<div style=\"text-align:center;font-size:11.5px;color:#64748B;margin-top:16px;\">LifeBuddy Family Wellness 🌿🌙</div>")
            append("</td></tr></table></td></tr></table></body></html>")
        }

        return PasscodeEmailContent(
            subject = subject,
            textBody = textBody,
            htmlBody = htmlBody
        )
    }

    fun buildWellnessDigestEmailContent(
        childName: String,
        digestPeriodLabel: String,
        report: WeeklyWellnessReport,
        snapshot: GuardianEmailSnapshot = GuardianEmailSnapshot(),
        screenUsedMinutesToday: Int = 0,
        screenLimitMinutes: Int = 300,
        timestampMillis: Long = System.currentTimeMillis()
    ): PasscodeEmailContent {
        val cleanChild = childName.trim().ifBlank { "Buddy" }
        val period = digestPeriodLabel.trim().ifBlank { "Weekly" }
        val dateLabel = SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(timestampMillis))
        val subject = "📊 LifeBuddy $period Wellness Digest for $cleanChild ($dateLabel)"

        val summaryText = "Logged ${report.daysLogged}/7 active days (${report.consistencyPercent}% consistency), ${report.totalWaterGlasses} water cups, ${report.totalMovementBreaks} movement breaks, ${report.sleepNightsCompleted} bedtime routines, and +${report.starsEarnedThisWeek} stars."

        val textBody = buildString {
            appendLine("📊 LIFEBUDDY $period WELLNESS DIGEST — $cleanChild")
            appendLine("Date: $dateLabel • Mascot: ${snapshot.mascotEmoji} ${snapshot.mascotName}")
            appendLine()
            appendLine("Weekly Highlights:")
            appendLine("• 💧 Water Cups (7d): ${report.totalWaterGlasses} (Today: ${snapshot.waterCompleted}/${snapshot.waterGoal.coerceAtLeast(1)})")
            appendLine("• 🏃 Movement Breaks (7d): ${report.totalMovementBreaks}")
            appendLine("• ✅ Routines Completed (7d): ${report.totalRoutinesDone} (Today: ${snapshot.routinesCompleted}/${snapshot.routinesTotal.coerceAtLeast(1)})")
            appendLine("• 🌙 Bedtime Nights (7d): ${report.sleepNightsCompleted}/7")
            appendLine("• 🔥 Active Streak: ${snapshot.streakDays} days (Active Days 7d: ${report.daysLogged}/7 • ${report.consistencyPercent}%)")
            appendLine("• ⭐ Stars Earned (7d): +${report.starsEarnedThisWeek}")
            appendLine("• 📱 Screen Balance Today: ${screenUsedMinutesToday}m / ${screenLimitMinutes}m")
            appendLine("• 🛡️ Sleep Lock Shields Active: ${snapshot.activeShieldsCount}/${snapshot.totalShieldsCount}")
            if (report.tamperAlertCount > 0) {
                appendLine("• ⚠️ Security Alerts Logged (7d): ${report.tamperAlertCount}")
            }
            appendLine()
            appendLine("Summary: $summaryText")
            appendLine()
            appendLine("— LifeBuddy Family Wellness 🌿")
        }

        val escChild = GuardianEmailSender.escapeHtml(cleanChild)
        val escPeriod = GuardianEmailSender.escapeHtml(period)
        val escDate = GuardianEmailSender.escapeHtml(dateLabel)
        val escSummary = GuardianEmailSender.escapeHtml(summaryText)
        val escMascot = GuardianEmailSender.escapeHtml("${snapshot.mascotEmoji.ifBlank { "🌿" }} ${snapshot.mascotName.ifBlank { "LifeBuddy" }}")

        val htmlBody = buildString {
            append("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"UTF-8\">")
            append("<meta name=\"viewport\" content=\"width=device-width,initial-scale=1.0\"></head>")
            append("<body style=\"margin:0;padding:0;background-color:#070B1A;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,Helvetica,Arial,sans-serif;color:#F8FAFC;\">")
            append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"background-color:#070B1A;padding:24px 12px;\"><tr><td align=\"center\">")
            append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\" style=\"max-width:600px;background-color:#111936;border-radius:24px;border:1px solid #2B3B75;overflow:hidden;\">")
            append("<tr><td style=\"padding:24px;background-color:#16224A;border-bottom:1px solid #2D3F7E;\">")
            append("<div style=\"font-size:12px;letter-spacing:1.3px;text-transform:uppercase;color:#A5B4FC;font-weight:700;\">📊 LIFEBUDDY $escPeriod DIGEST</div>")
            append("<div style=\"font-size:22px;font-weight:800;color:#FFFFFF;margin-top:6px;\">$escChild's Wellness Highlights</div>")
            append("<div style=\"font-size:13px;color:#CBD5E1;margin-top:4px;\">$escMascot • $escDate</div>")
            append("</td></tr>")
            append("<tr><td style=\"padding:20px 24px;\">")
            append("<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" border=\"0\"><tr>")
            append("<td width=\"32%\" style=\"background-color:#0D1C36;border:1px solid #1E4976;border-radius:14px;padding:12px 8px;text-align:center;\">")
            append("<div style=\"font-size:18px;\">💧</div><div style=\"font-size:11px;color:#93C5FD;font-weight:700;\">WATER 7D</div>")
            append("<div style=\"font-size:18px;color:#FFFFFF;font-weight:800;margin-top:4px;\">${report.totalWaterGlasses}</div></td>")
            append("<td width=\"2%\"></td>")
            append("<td width=\"32%\" style=\"background-color:#0E2332;border:1px solid #1B5E4E;border-radius:14px;padding:12px 8px;text-align:center;\">")
            append("<div style=\"font-size:18px;\">🏃</div><div style=\"font-size:11px;color:#6EE7B7;font-weight:700;\">MOVES 7D</div>")
            append("<div style=\"font-size:18px;color:#FFFFFF;font-weight:800;margin-top:4px;\">${report.totalMovementBreaks}</div></td>")
            append("<td width=\"2%\"></td>")
            append("<td width=\"32%\" style=\"background-color:#231838;border:1px solid #6D44B8;border-radius:14px;padding:12px 8px;text-align:center;\">")
            append("<div style=\"font-size:18px;\">⭐</div><div style=\"font-size:11px;color:#FDE68A;font-weight:700;\">STARS 7D</div>")
            append("<div style=\"font-size:18px;color:#FFFFFF;font-weight:800;margin-top:4px;\">+${report.starsEarnedThisWeek}</div></td>")
            append("</tr></table>")
            append("<div style=\"margin-top:16px;background-color:#0D1530;border:1px solid #263569;border-radius:16px;padding:16px;font-size:13px;line-height:1.6;color:#E2E8F0;\">")
            append("• 🔥 <strong>Active Streak:</strong> ${snapshot.streakDays} days (${report.daysLogged}/7 active • ${report.consistencyPercent}%)<br>")
            append("• 🌙 <strong>Bedtime Nights (7d):</strong> ${report.sleepNightsCompleted}/7<br>")
            append("• ✅ <strong>Today's Routines:</strong> ${snapshot.routinesCompleted}/${snapshot.routinesTotal.coerceAtLeast(1)}<br>")
            append("• 📱 <strong>Screen Balance Today:</strong> ${screenUsedMinutesToday}m / ${screenLimitMinutes}m<br>")
            append("• 🛡️ <strong>Sleep Lock Shields:</strong> ${snapshot.activeShieldsCount}/${snapshot.totalShieldsCount} active<br>")
            if (report.tamperAlertCount > 0) {
                append("• ⚠️ <strong>Security Alerts (7d):</strong> ${report.tamperAlertCount}<br>")
            }
            append("<div style=\"margin-top:10px;padding-top:10px;border-top:1px solid #1E2B57;color:#A5B4FC;\">$escSummary</div>")
            append("</div>")
            append("<div style=\"text-align:center;font-size:11.5px;color:#64748B;margin-top:16px;\">Sent automatically by LifeBuddy Family Wellness 🌿🌙</div>")
            append("</td></tr></table></td></tr></table></body></html>")
        }

        return PasscodeEmailContent(
            subject = subject,
            textBody = textBody,
            htmlBody = htmlBody
        )
    }
}

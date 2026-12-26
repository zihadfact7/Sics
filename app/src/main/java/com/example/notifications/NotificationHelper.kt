package com.example.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.LATE_FINE_FLAT_AMOUNT
import com.example.data.MemberPaymentSummary
import com.example.data.MonthlyPaymentStatus
import com.example.data.Poll
import com.example.data.formatMoney
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LanguagePreferences
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object NotificationHelper {
    private const val CHANNEL_ID = "sics_alerts_channel"
    private const val PREFS_NAME = "sics_notif_state"
    private const val KEY_LAST_PAYMENT_NOTIF_DAY = "last_payment_notif_day"
    private const val KEY_NOTIFIED_POLL_IDS = "notified_poll_ids"
    private const val KEY_NOTIFIED_REQUEST_IDS = "notified_request_ids"
    private const val KEY_PENDING_IS_PAID = "cached_month_paid"
    private const val KEY_PENDING_MONTH = "cached_month_key"
    private const val KEY_PENDING_BASE_DUE = "cached_base_due"

    private const val NOTIF_ID_PAYMENT = 1001
    private const val NOTIF_ID_POLL_BASE = 2000
    private const val NOTIF_ID_APPROVAL_BASE = 3000

    const val EXTRA_NAV_TARGET = "nav_target"
    const val NAV_TARGET_PAYMENT = "payment"
    const val NAV_TARGET_POLLS = "polls"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "SICS সঞ্চয় ও পোল বিজ্ঞপ্তি",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "মাসিক সঞ্চয়ের রিমাইন্ডার, সতর্কবার্তা, ১০০ টাকা জরিমানা এবং নতুন পোলের বিজ্ঞপ্তি"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    private fun canPost(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun showNotification(
        context: Context,
        id: Int,
        title: String,
        body: String,
        navTarget: String? = null
    ) {
        if (!canPost(context)) return
        ensureChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (!navTarget.isNullOrBlank()) {
                putExtra(EXTRA_NAV_TARGET, navTarget)
            }
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            id,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // Permission revoked concurrently; ignore safely
        }
    }

    /**
     * Caches current month payment state for the daily background AlarmManager check
     * and immediately posts today's reminder/warning/fine notification if unpaid (once per day).
     */
    fun checkAndNotifyPaymentStatus(
        context: Context,
        summary: MemberPaymentSummary,
        language: AppLanguage
    ) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val todayKey = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val monthKey = summary.monthKey
        val isPaid = summary.status == MonthlyPaymentStatus.PAID

        prefs.edit()
            .putBoolean(KEY_PENDING_IS_PAID, isPaid)
            .putString(KEY_PENDING_MONTH, monthKey)
            .putLong(KEY_PENDING_BASE_DUE, summary.baseMonthlyDue)
            .apply()

        if (isPaid || summary.baseMonthlyDue <= 0L) return

        val lastDay = prefs.getString(KEY_LAST_PAYMENT_NOTIF_DAY, null)
        if (lastDay == todayKey) return

        val isEn = language == AppLanguage.EN
        val (title, body) = when (summary.status) {
            MonthlyPaymentStatus.DUE_OPEN -> {
                if (isEn) {
                    "Monthly Savings Due" to
                        "Please pay ${formatMoney(summary.totalRemainingDue, language)} between the 1st and 15th to avoid a flat ৳ 100 late fine."
                } else {
                    "মাসিক সঞ্চয় পরিশোধ করুন" to
                        "এ মাসের প্রদেয় ${formatMoney(summary.totalRemainingDue, language)}। ১–১৫ তারিখের মধ্যে পরিশোধ না করলে ১৬ তারিখ থেকে ১০০ টাকা জরিমানা যুক্ত হবে।"
                }
            }
            MonthlyPaymentStatus.WARNING -> {
                if (isEn) {
                    "Payment Warning! Deadline Approaching" to
                        "Your monthly savings (${formatMoney(summary.totalRemainingDue, language)}) is unpaid. Pay by the 15th to avoid a ৳ 100 fine."
                } else {
                    "সতর্কতা! সঞ্চয় পরিশোধের শেষ সময়" to
                        "আপনার বকেয়া ${formatMoney(summary.totalRemainingDue, language)}। ১৫ তারিখের মধ্যে পরিশোধ না করলে ১৬ তারিখ থেকে ১০০ টাকা জরিমানা যুক্ত হবে।"
                }
            }
            MonthlyPaymentStatus.OVERDUE_FINE -> {
                if (isEn) {
                    "৳ 100 Late Fine Applied" to
                        "Total due with flat ৳ 100 fine: ${formatMoney(summary.totalRemainingDue, language)}."
                } else {
                    "১০০ টাকা জরিমানা যুক্ত হয়েছে!" to
                        "নির্দিষ্ট ১০০ টাকা জরিমানা (${formatMoney(summary.fineAmount, language)}) সহ মোট বকেয়া ${formatMoney(summary.totalRemainingDue, language)}।"
                }
            }
            MonthlyPaymentStatus.PAID -> return
        }

        showNotification(context, NOTIF_ID_PAYMENT, title, body, navTarget = NAV_TARGET_PAYMENT)
        prefs.edit().putString(KEY_LAST_PAYMENT_NOTIF_DAY, todayKey).apply()
    }

    /**
     * Triggers an immediate local notification on every newly published active poll
     * (deduplicated via SharedPreferences so each poll notifies once per device).
     */
    fun notifyNewActivePolls(
        context: Context,
        activePolls: List<Poll>,
        votedPollIds: Set<String> = emptySet(),
        language: AppLanguage
    ) {
        if (activePolls.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seenKeys = prefs.getStringSet(KEY_NOTIFIED_POLL_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        val isEn = language == AppLanguage.EN

        var changed = false
        activePolls.forEach { poll ->
            // Skip reminders if user has already voted in this poll!
            if (poll.id.isBlank() || poll.id in votedPollIds) return@forEach
            val key = "${poll.id}:${poll.lastReminderAtMillis}"
            if (key !in seenKeys) {
                val isReminder = poll.lastReminderAtMillis > 0L
                val title = when {
                    isReminder && isEn -> "Poll Reminder — Vote Required"
                    isReminder -> "পোল রিমাইন্ডার — ভোট দিন"
                    isEn -> "New Society Poll Published"
                    else -> "নতুন পোল প্রকাশিত হয়েছে"
                }
                val body = if (isEn) {
                    "Tap to cast your vote: ${poll.question}"
                } else {
                    "ভোট দিতে ট্যাপ করুন: ${poll.question}"
                }
                val notifId = NOTIF_ID_POLL_BASE + (poll.id.hashCode() and 0x0FFF)
                showNotification(context, notifId, title, body, navTarget = NAV_TARGET_POLLS)
                seenKeys.add(key)
                changed = true
            }
        }
        if (changed) {
            prefs.edit().putStringSet(KEY_NOTIFIED_POLL_IDS, seenKeys).apply()
        }
    }

    /**
     * Alerts the Admin whenever a new member login request or password reset awaits approval.
     */
    fun notifyPendingLoginRequests(
        context: Context,
        pendingRequests: List<com.example.data.LoginRequest>,
        language: AppLanguage
    ) {
        if (pendingRequests.isEmpty()) return
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val seenKeys = prefs.getStringSet(KEY_NOTIFIED_REQUEST_IDS, emptySet())?.toMutableSet() ?: mutableSetOf()
        val isEn = language == AppLanguage.EN

        var changed = false
        pendingRequests.forEach { req ->
            val key = "${req.uid}:${if (req.hasPendingReset) "reset" else req.status}:${req.updatedAt?.seconds ?: 0L}"
            if (key !in seenKeys) {
                val title = when {
                    req.hasPendingReset && isEn -> "Password Reset Request"
                    req.hasPendingReset -> "পাসওয়ার্ড রিসেটের আবেদন"
                    isEn -> "New Login Approval Request"
                    else -> "নতুন লগইন অনুমোদনের আবেদন"
                }
                val contact = req.email.ifBlank { req.phone }
                val body = if (isEn) {
                    "${req.memberName} ($contact) is waiting for your approval."
                } else {
                    "${req.memberName} ($contact) অনুমোদনের অপেক্ষায় আছেন।"
                }
                val notifId = NOTIF_ID_APPROVAL_BASE + (req.uid.hashCode() and 0x0FFF)
                showNotification(context, notifId, title, body)
                seenKeys.add(key)
                changed = true
            }
        }
        if (changed) {
            prefs.edit().putStringSet(KEY_NOTIFIED_REQUEST_IDS, seenKeys).apply()
        }
    }

    /**
     * Schedules an inexact daily AlarmManager check around 09:00 AM (zero restricted exact-alarm permission).
     */
    fun scheduleDailyPaymentCheck(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, PaymentReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            9001,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            if (timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        alarmManager.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            calendar.timeInMillis,
            AlarmManager.INTERVAL_DAY,
            pendingIntent
        )
    }

    internal fun handleDailyAlarm(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val currentMonth = SimpleDateFormat("yyyy-MM", Locale.US).format(Date())
        val cachedMonth = prefs.getString(KEY_PENDING_MONTH, "")
        val isPaid = if (cachedMonth == currentMonth) prefs.getBoolean(KEY_PENDING_IS_PAID, false) else false
        val baseDue = prefs.getLong(KEY_PENDING_BASE_DUE, 0L)
        if (isPaid || baseDue <= 0L) return

        val day = Calendar.getInstance().get(Calendar.DAY_OF_MONTH)
        val status = when {
            day in 1..9 -> MonthlyPaymentStatus.DUE_OPEN
            day in 10..15 -> MonthlyPaymentStatus.WARNING
            else -> MonthlyPaymentStatus.OVERDUE_FINE
        }
        val fine = if (status == MonthlyPaymentStatus.OVERDUE_FINE) LATE_FINE_FLAT_AMOUNT else 0L
        val summary = MemberPaymentSummary(
            monthKey = currentMonth,
            dayOfMonth = day,
            shareCount = (baseDue / 2000L).coerceAtLeast(1L),
            baseMonthlyDue = baseDue,
            paidThisMonth = 0L,
            fineAmount = fine,
            totalRemainingDue = baseDue + fine,
            status = status
        )
        val lang = LanguagePreferences(context).language.value
        checkAndNotifyPaymentStatus(context, summary, lang)
    }
}

class PaymentReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        NotificationHelper.handleDailyAlarm(context)
    }
}

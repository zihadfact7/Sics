package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import androidx.annotation.Keep
import com.example.ui.i18n.AppLanguage
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max

const val SHARE_UNIT_PRICE = 2000L
const val LATE_FINE_FLAT_AMOUNT = 100L
const val ADVANCE_BONUS_POINTS_PER_SHARE = 10
const val MONTHLY_RANK_MAX_POINTS = 100
const val MONTHLY_RANK_STEP_POINTS = 5
const val MONTHLY_RANK_MIN_POINTS = 10
const val DEVELOPER_WHATSAPP_NUMBER = "01650006474"

/**
 * Ranking fresh-start cutoff: 1 January 2027 00:00:00 Asia/Dhaka (GMT+6).
 * Existing Firestore rank_board records are preserved untouched — only entries
 * submitted on or after this timestamp count toward the new leaderboard cycle.
 */
val RANKING_FRESH_START_MILLIS: Long by lazy {
    Calendar.getInstance(TimeZone.getTimeZone("Asia/Dhaka")).apply {
        set(2027, Calendar.JANUARY, 1, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

/**
 * Strict per-member record matching so a blank email never leaks
 * unrelated/general transactions or other phone-only members' entries.
 */
fun isStrictMemberMatch(
    member: Member,
    txMemberId: String,
    txMemberEmail: String
): Boolean {
    val cleanId = member.id.trim()
    val cleanTxId = txMemberId.trim()
    if (cleanId.isNotEmpty() && cleanTxId == cleanId) return true
    val cleanMemberEmail = member.email.trim().lowercase()
    return cleanTxId.isEmpty() &&
        cleanMemberEmail.isNotEmpty() &&
        txMemberEmail.trim().lowercase() == cleanMemberEmail
}

fun pointsForMonthlyPosition(position: Int): Int =
    (MONTHLY_RANK_MAX_POINTS - (position.coerceAtLeast(1) - 1) * MONTHLY_RANK_STEP_POINTS)
        .coerceAtLeast(MONTHLY_RANK_MIN_POINTS)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class UserRole {
    CHECKING,
    ADMIN,
    MEMBER,
    PENDING
}

sealed interface AuthGateState {
    data object Checking : AuthGateState
    data object Admin : AuthGateState
    data class NeedsAccessRequest(val rejectedRequest: LoginRequest? = null) : AuthGateState
    data class PendingApproval(val request: LoginRequest) : AuthGateState
    data class NeedsPasswordUnlock(val request: LoginRequest) : AuthGateState
    data class ApprovedMember(val request: LoginRequest) : AuthGateState
}

enum class MonthlyPaymentStatus {
    PAID,
    DUE_OPEN,     // Day 1 - 9
    WARNING,      // Day 10 - 15
    OVERDUE_FINE  // Day 16+ (Flat ৳100 per unpaid member, regardless of share count!)
}

data class MemberPaymentSummary(
    val monthKey: String,
    val dayOfMonth: Int,
    val shareCount: Long,
    val baseMonthlyDue: Long,
    val paidThisMonth: Long,
    val fineAmount: Long,
    val totalRemainingDue: Long,
    val status: MonthlyPaymentStatus
)

@Keep
@IgnoreExtraProperties
data class Member(
    @DocumentId val id: String = "",
    val memberCode: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val phoneKey: String = "",
    val showPhonePublic: Boolean = true,
    val address: String = "",
    val linkedUid: String = "",
    val designation: String = "সদস্য",
    val shareCount: Long = 0L,
    val monthlyTarget: Long = SHARE_UNIT_PRICE,
    val totalDeposited: Long = 0L,
    val advanceBalance: Long = 0L,
    val loanToSocietyBalance: Long = 0L,
    val nidOrBirthReg: String = "",
    val idDocImageBase64: String = "",
    val photoBase64: String = "",
    val status: String = "active",
    val archived: Boolean = false,
    val note: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val activeStatus: Boolean get() = status == "active"

    val effectiveShareCount: Long
        get() = when {
            shareCount > 0L -> shareCount
            monthlyTarget >= SHARE_UNIT_PRICE -> (monthlyTarget / SHARE_UNIT_PRICE).coerceAtLeast(1L)
            else -> 1L
        }

    val effectiveMonthlyTarget: Long
        get() = effectiveShareCount * SHARE_UNIT_PRICE
}

/** Sanitized public member profile visible to approved members (NO NID, NO ID photo, NO email, NO verification details). */
@Keep
@IgnoreExtraProperties
data class PublicMemberProfile(
    @DocumentId val id: String = "",
    val memberId: String = "",
    val memberCode: String = "",
    val fullName: String = "",
    val photoBase64: String = "",
    val address: String = "",
    val publicPhone: String = "",
    val designation: String = "সদস্য",
    val shareCount: Long = 1L,
    val monthlyTarget: Long = SHARE_UNIT_PRICE,
    val totalDeposited: Long = 0L,
    val status: String = "active",
    val archived: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val type: String = "income", // "income" or "expense"
    val category: String = "",
    val title: String = "",
    val amount: Long = 0L,
    val fineAmount: Long = 0L,
    val dateMillis: Long = System.currentTimeMillis(),
    val submittedAtMillis: Long = 0L,
    val memberId: String = "",
    val memberName: String = "",
    val memberEmail: String = "",
    val paymentKind: String = "monthly", // "monthly", "advance", "loan", "loan_return", "general", "investment", "late_fine"
    val paymentMethod: String = "", // "", "hand_cash", "bank", "bkash", "nagad"
    val receivedBy: String = "", // Receiver name for Hand Cash
    val proofBase64: String = "", // Payment screenshot/document for Bank, bKash, Nagad
    val investmentId: String = "",
    val isReturnable: Boolean = false,
    val returnedAmount: Long = 0L,
    val archived: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val incomeType: Boolean get() = type == "income"
    val loanType: Boolean get() = paymentKind == "loan" || paymentKind == "loan_return"
    val investmentEntry: Boolean
        get() = !incomeType && (
            paymentKind == "investment" ||
                investmentId.isNotBlank() ||
                category.trim() == "বিনিয়োগ ব্যয়" ||
                category.trim().equals("Investment Expense", ignoreCase = true)
            )
    val lateFineType: Boolean
        get() = paymentKind == "late_fine" ||
            category == "জরিমানা আদায়" ||
            title.startsWith("Late Payment Fine", ignoreCase = true)
    val savingsOnlyAmount: Long
        get() = if (lateFineType || loanType) 0L else (amount - fineAmount).coerceAtLeast(0L)
}

@Keep
@IgnoreExtraProperties
data class Investment(
    @DocumentId val id: String = "",
    val investmentType: String = "land_lease", // land_lease, land_purchase, shop_purchase, house_purchase, other
    val title: String = "",
    val amount: Long = 0L,
    val sellerName: String = "",
    val details: String = "",
    val agreementDocBase64: String = "",
    val agreementDocName: String = "",
    val ownerPhotoBase64: String = "",
    val extraDocBase64: String = "",
    val extraDocName: String = "",
    val dateMillis: Long = System.currentTimeMillis(),
    val archived: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ProposedInvestment(
    @DocumentId val id: String = "",
    val location: String = "",
    val investmentType: String = "land_purchase",
    val proposedAmount: Long = 0L,
    val proposerName: String = "",
    val durationYears: Long = 1L,
    val expectedProfit: String = "",
    val details: String = "",
    val benefits: String = "",
    val risks: String = "",
    val imageBase64: String = "",
    val docBase64: String = "",
    val docName: String = "",
    val status: String = "proposed", // "proposed", "under_review", "approved", "rejected"
    val archived: Boolean = false,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

/** Sanitized automatic ranking event written on verification request submission (no sender phone or bank details!). */
@Keep
@IgnoreExtraProperties
data class RankBoardEntry(
    @DocumentId val id: String = "",
    val submissionId: String = "",
    val memberId: String = "",
    val memberCode: String = "",
    val memberName: String = "",
    val photoBase64: String = "",
    val monthKey: String = "",
    val year: Long = 2026L,
    val paymentKind: String = "monthly", // "monthly" or "advance" (LOANS NEVER ENTER RANKING!)
    val amount: Long = 0L,
    val submittedAtMillis: Long = 0L,
    val transactionId: String = "",
    val status: String = "pending", // "pending", "approved", "rejected"
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class MonthlyRankDetail(
    val month: Int, // 1..12
    val monthKey: String, // "YYYY-MM"
    val monthlyRank: Int, // 1-based position within that month
    val totalPaidInMonth: Int,
    val pointsEarned: Int,
    val submittedAtMillis: Long,
    val transactionId: String,
    val paymentKind: String
)

data class MemberRankStanding(
    val rank: Int,
    val memberId: String,
    val memberCode: String,
    val memberName: String,
    val photoBase64: String,
    val earliestSubmissionMillis: Long,
    val transactionId: String,
    val monthlySubmissionsCount: Int,
    val advanceSavingsTotal: Long,
    val baseScore: Int,
    val advanceBonusScore: Int,
    val totalScore: Int,
    val year: Int = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dhaka")).get(Calendar.YEAR),
    val monthsCounted: Int = 0,
    val monthlyBreakdown: List<MonthlyRankDetail> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class Poll(
    @DocumentId val id: String = "",
    val question: String = "",
    val options: List<String> = emptyList(),
    val status: String = "active", // "active" or "closed"
    val startAtMillis: Long = 0L,
    val endAtMillis: Long = 0L,
    val lastReminderAtMillis: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val activeStatus: Boolean
        get() {
            if (status != "active") return false
            val now = System.currentTimeMillis()
            if (endAtMillis > 0L && now > endAtMillis) return false
            return true
        }

    val expiredBySchedule: Boolean
        get() = endAtMillis > 0L && System.currentTimeMillis() > endAtMillis
}

@Keep
@IgnoreExtraProperties
data class PollVote(
    @DocumentId val id: String = "",
    val voterUid: String = "",
    val voterName: String = "",
    val optionIndex: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SocietySettings(
    @DocumentId val id: String = "",
    val societyName: String = "SICS",
    val tagline: String = "Savings and Investment Cooperative Society",
    val address: String = "",
    val logoBase64: String = "",
    val openingDeposit: Long = 0L,
    val openingExpense: Long = 0L,
    val monthlySnapshotKey: String = "",
    val monthlySnapshotDay: Long = 0L,
    val monthlySnapshotCollected: Long = 0L,
    val monthlySnapshotDue: Long = 0L,
    val monthlySnapshotExpense: Long = 0L,
    val monthlySnapshotTxCount: Long = 0L,
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class FundSummary(
    val totalIncome: Long = 0L,
    val totalExpense: Long = 0L,
    val totalInvestment: Long = 0L,
    val currentBalance: Long = 0L,
    val incomeCount: Int = 0,
    val expenseCount: Int = 0,
    val investmentCount: Int = 0,
    val totalTransactionsCount: Int = 0,
    val openingDeposit: Long = 0L,
    val openingExpense: Long = 0L,
    val txIncome: Long = 0L,
    val txExpense: Long = 0L,
    val thisMonthCollected: Long = 0L,
    val thisMonthDue: Long = 0L,
    val thisMonthExpense: Long = 0L,
    val thisMonthInvestment: Long = 0L,
    val totalLoansReturnable: Long = 0L,
    val isDueSocietyWide: Boolean = true
)

@Keep
@IgnoreExtraProperties
data class SocietyRule(
    @DocumentId val id: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "",
    val orderIndex: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LoginRequest(
    @DocumentId val id: String = "",
    val uid: String = "",
    val googleEmail: String = "",
    val memberName: String = "",
    val memberCode: String = "",
    val email: String = "",
    val phone: String = "",
    val phoneKey: String = "",
    val linkedMemberId: String = "",
    val passwordSalt: String = "",
    val passwordHash: String = "",
    val hashIterations: Long = 120_000L,
    val status: String = "pending", // "pending", "approved", "rejected"
    val rejectReason: String = "",
    val hasPendingReset: Boolean = false,
    val pendingResetSalt: String = "",
    val pendingResetHash: String = "",
    val pendingResetIterations: Long = 0L,
    val reviewedBy: String = "",
    @ServerTimestamp val requestedAt: Timestamp? = null,
    @ServerTimestamp val resetRequestedAt: Timestamp? = null,
    @ServerTimestamp val reviewedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val pendingStatus: Boolean get() = status == "pending"
    val approvedStatus: Boolean get() = status == "approved"
    val rejectedStatus: Boolean get() = status == "rejected"
}

@Keep
@IgnoreExtraProperties
data class AuthAuditLog(
    @DocumentId val id: String = "",
    val action: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val targetUid: String = "",
    val targetMemberId: String = "",
    val targetName: String = "",
    val identifier: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

object AuthAuditActions {
    const val REQUEST_SUBMITTED = "REQUEST_SUBMITTED"
    const val LOGIN_SUCCESS = "LOGIN_SUCCESS"
    const val LOGIN_FAILED = "LOGIN_FAILED"
    const val APPROVED = "APPROVED"
    const val REJECTED = "REJECTED"
    const val RESET_REQUESTED = "RESET_REQUESTED"
    const val RESET_APPROVED = "RESET_APPROVED"
    const val RESET_REJECTED = "RESET_REJECTED"
    const val PASSWORD_CHANGED = "PASSWORD_CHANGED"
    const val ACCESS_REVOKED = "ACCESS_REVOKED"
    const val LOGOUT = "LOGOUT"
}

@Keep
@IgnoreExtraProperties
data class SocietyContact(
    @DocumentId val id: String = "",
    val name: String = "",
    val designation: String = "",
    val phone: String = "",
    val whatsappPhone: String = "",
    val photoBase64: String = "",
    val orderIndex: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PaymentMethod(
    @DocumentId val id: String = "",
    val methodType: String = "bkash", // "bank", "bkash", "nagad", "rocket", "other"
    val label: String = "",
    val accountName: String = "",
    val accountNumber: String = "",
    val branchName: String = "",
    val instruction: String = "",
    val orderIndex: Long = 0L,
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val bankType: Boolean get() = methodType == "bank"
}

@Keep
@IgnoreExtraProperties
data class PaymentSubmission(
    @DocumentId val id: String = "",
    val memberId: String = "",
    val memberCode: String = "",
    val memberName: String = "",
    val memberEmail: String = "",
    val submittedByUid: String = "",
    val methodId: String = "",
    val methodLabel: String = "",
    val paymentKind: String = "monthly", // "monthly", "advance", "loan"
    val amount: Long = 0L,
    val fineAmount: Long = 0L,
    val transactionId: String = "",
    val senderNumber: String = "",
    val note: String = "",
    val screenshotBase64: String = "",
    val submittedAtMillis: Long = System.currentTimeMillis(),
    val status: String = "pending", // "pending", "approved", "rejected"
    val rejectReason: String = "",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val reviewedAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val pendingStatus: Boolean get() = status == "pending"
    val approvedStatus: Boolean get() = status == "approved"
    val rejectedStatus: Boolean get() = status == "rejected"
}

object InvestmentTypes {
    const val LAND_LEASE = "land_lease"
    const val LAND_PURCHASE = "land_purchase"
    const val SHOP_PURCHASE = "shop_purchase"
    const val HOUSE_PURCHASE = "house_purchase"
    const val OTHER = "other"

    val all = listOf(LAND_LEASE, LAND_PURCHASE, SHOP_PURCHASE, HOUSE_PURCHASE, OTHER)

    fun label(type: String, language: AppLanguage): String = when (type) {
        LAND_LEASE -> if (language == AppLanguage.EN) "Land Lease" else "জমি ইজারা"
        LAND_PURCHASE -> if (language == AppLanguage.EN) "Land Purchase" else "জমি ক্রয়"
        SHOP_PURCHASE -> if (language == AppLanguage.EN) "Shop Purchase" else "দোকান ক্রয়"
        HOUSE_PURCHASE -> if (language == AppLanguage.EN) "House Purchase" else "বাড়ি ক্রয়"
        else -> if (language == AppLanguage.EN) "Other Investment" else "অন্যান্য বিনিয়োগ"
    }
}

object IncomeExpenseCategories {
    val incomeCategories = listOf(
        "মাসিক শেয়ার সঞ্চয়",
        "অগ্রিম সঞ্চয়",
        "সমিতিকে ধার",
        "ভর্তি ফি",
        "জরিমানা আদায়",
        "বিশেষ অনুদান",
        "মুনাফা / লাভ",
        "অন্যান্য আয়"
    )
    val expenseCategories = listOf(
        "প্রকল্প ব্যয়",
        "বিনিয়োগ ব্যয়",
        "ধার পরিশোধ",
        "অফিস ভাড়া",
        "সভা ও আপ্যায়ন",
        "সাহায্য ও অনুদান",
        "প্রচার ও স্টেশনারি",
        "অন্যান্য ব্যয়"
    )
    val designations = listOf(
        "সদস্য",
        "সভাপতি",
        "সহ-সভাপতি",
        "সাধারণ সম্পাদক",
        "কোষাধ্যক্ষ",
        "যুগ্ম সম্পাদক"
    )
    val ruleCategories = listOf(
        "সাধারণ নিয়ম",
        "সদস্যপদ",
        "সঞ্চয় ও জরিমানা",
        "শেয়ার ও হিসাব",
        "সভা ও ভোটিং",
        "প্রকল্প ও বিনিয়োগ"
    )
}

/**
 * Computes member monthly savings payment status under the NEW rule:
 * - Days 1..15: No late fine
 * - Day 16+: FLAT ৳ 100 fine per unpaid member, regardless of share count (1 share or 5 shares = ৳ 100!)
 */
fun calculateMemberPaymentSummary(
    member: Member,
    transactions: List<LedgerTransaction>,
    nowMillis: Long = System.currentTimeMillis()
): MemberPaymentSummary {
    val bdTz = TimeZone.getTimeZone("Asia/Dhaka")
    val cal = Calendar.getInstance(bdTz).apply { timeInMillis = nowMillis }
    val currentYear = cal.get(Calendar.YEAR)
    val currentMonth = cal.get(Calendar.MONTH)
    val dayOfMonth = cal.get(Calendar.DAY_OF_MONTH)
    val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).apply { timeZone = bdTz }.format(Date(nowMillis))

    val shareCount = member.effectiveShareCount
    val baseMonthlyDue = shareCount * SHARE_UNIT_PRICE

    val txCal = Calendar.getInstance(bdTz)
    val paidThisMonth = transactions
        .filter { tx ->
            !tx.archived &&
                tx.incomeType &&
                !tx.loanType &&
                !tx.lateFineType &&
                isStrictMemberMatch(member, tx.memberId, tx.memberEmail) &&
                run {
                    txCal.timeInMillis = tx.dateMillis
                    txCal.get(Calendar.YEAR) == currentYear &&
                        txCal.get(Calendar.MONTH) == currentMonth
                }
        }
        .sumOf { it.savingsOnlyAmount }

    val remainingBase = (baseMonthlyDue - paidThisMonth).coerceAtLeast(0L)
    if (remainingBase == 0L) {
        return MemberPaymentSummary(
            monthKey = monthKey,
            dayOfMonth = dayOfMonth,
            shareCount = shareCount,
            baseMonthlyDue = baseMonthlyDue,
            paidThisMonth = paidThisMonth,
            fineAmount = 0L,
            totalRemainingDue = 0L,
            status = MonthlyPaymentStatus.PAID
        )
    }

    return when {
        dayOfMonth in 1..9 -> MemberPaymentSummary(
            monthKey = monthKey,
            dayOfMonth = dayOfMonth,
            shareCount = shareCount,
            baseMonthlyDue = baseMonthlyDue,
            paidThisMonth = paidThisMonth,
            fineAmount = 0L,
            totalRemainingDue = remainingBase,
            status = MonthlyPaymentStatus.DUE_OPEN
        )
        dayOfMonth in 10..15 -> MemberPaymentSummary(
            monthKey = monthKey,
            dayOfMonth = dayOfMonth,
            shareCount = shareCount,
            baseMonthlyDue = baseMonthlyDue,
            paidThisMonth = paidThisMonth,
            fineAmount = 0L,
            totalRemainingDue = remainingBase,
            status = MonthlyPaymentStatus.WARNING
        )
        else -> {
            val fine = LATE_FINE_FLAT_AMOUNT
            val totalDue = (baseMonthlyDue + fine - paidThisMonth).coerceAtLeast(0L)
            MemberPaymentSummary(
                monthKey = monthKey,
                dayOfMonth = dayOfMonth,
                shareCount = shareCount,
                baseMonthlyDue = baseMonthlyDue,
                paidThisMonth = paidThisMonth,
                fineAmount = fine,
                totalRemainingDue = totalDue,
                status = if (totalDue == 0L) MonthlyPaymentStatus.PAID else MonthlyPaymentStatus.OVERDUE_FINE
            )
        }
    }
}

/**
 * Automatic, tamper-proof Member Ranking helpers.
 */
fun currentBangladeshYear(): Int =
    Calendar.getInstance(TimeZone.getTimeZone("Asia/Dhaka")).get(Calendar.YEAR)

private fun resolveRankEntryYearMonth(entry: RankBoardEntry): Pair<Int, Int>? {
    if (entry.submittedAtMillis > 0L) {
        val bdCal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dhaka")).apply {
            timeInMillis = entry.submittedAtMillis
        }
        return bdCal.get(Calendar.YEAR) to (bdCal.get(Calendar.MONTH) + 1)
    }
    if (entry.monthKey.length >= 7) {
        val parts = entry.monthKey.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull()
        val m = parts.getOrNull(1)?.toIntOrNull()
        if (y != null && m != null && m in 1..12) return y to m
    }
    return null
}

fun extractAvailableRankingYears(
    entries: List<RankBoardEntry>,
    currentYear: Int = currentBangladeshYear()
): List<Int> {
    val years = mutableSetOf(currentYear)
    entries.forEach { e ->
        if (e.paymentKind != "loan" &&
            e.memberId.isNotBlank() &&
            e.status == "approved" &&
            e.submittedAtMillis >= RANKING_FRESH_START_MILLIS
        ) {
            resolveRankEntryYearMonth(e)?.first?.let { y ->
                if (y in 2020..2100) years.add(y)
            }
        }
    }
    return years.sortedDescending()
}

fun countPendingRankingEntriesForYear(
    entries: List<RankBoardEntry>,
    year: Int
): Int = entries.count { e ->
    e.status == "pending" &&
        e.paymentKind != "loan" &&
        e.memberId.isNotBlank() &&
        e.submittedAtMillis >= RANKING_FRESH_START_MILLIS &&
        resolveRankEntryYearMonth(e)?.first == year
}

fun localizedMonthName(month: Int, language: AppLanguage): String {
    val bn = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )
    val en = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )
    val idx = (month - 1).coerceIn(0, 11)
    return if (language == AppLanguage.EN) en[idx] else bn[idx]
}

/**
 * Normalizes Bengali precomposed/decomposed character pairs (য়/য়, ড়/ড়, ঢ়/ঢ়)
 * so category matching never fails across different Android keyboards or Firestore docs.
 */
internal fun normalizeBengaliForMatch(raw: String): String =
    raw.trim()
        .replace('\u09DF', 'য')
        .replace("য\u09BC", "য")
        .replace('\u09DC', 'ড')
        .replace("ড\u09BC", "ড")
        .replace('\u09DD', 'ঢ')
        .replace("ঢ\u09BC", "ঢ")
        .lowercase(Locale.US)

private fun classifySavingsPaymentKind(
    category: String,
    paymentKind: String = "",
    paymentMethod: String = "",
    title: String = ""
): String? {
    val normCat = normalizeBengaliForMatch(category)
    val normTitle = normalizeBengaliForMatch(title)
    if (paymentKind in setOf("loan", "loan_return", "late_fine", "investment")) return null

    // Strictly exclude non-savings income categories
    val excludedKeywords = listOf(
        "ধার", "loan",
        "জরিমানা", "fine",
        "ভর্তি ফি", "admission fee", "registration fee",
        "অনুদান", "donation",
        "মুনাফা", "লাভ", "profit",
        "বিনিয", "investment",
        "অন্যান্য", "other"
    )
    if (excludedKeywords.any { normCat.contains(it) }) return null

    val isAdvance = paymentKind == "advance" ||
        normCat.contains("অগ্রিম") ||
        normCat.contains("advance")
    if (isAdvance) return "advance"

    val savingsKeywords = listOf(
        "সঞ্চয", "শেযার", "মাসিক", "কিস্তি", "জমা", "চাঁদা",
        "saving", "share", "monthly", "deposit", "installment"
    )
    val matchesSavings = savingsKeywords.any { normCat.contains(it) || normTitle.contains(it) }
    return when {
        matchesSavings -> "monthly"
        paymentMethod == "hand_cash" -> "monthly"
        paymentKind == "monthly" && normCat.isEmpty() -> "monthly"
        else -> null
    }
}

/**
 * Merges official online `rank_board` entries with admin-confirmed member savings
 * from the society ledger (`transactions`) so hand-cash/manual deposits count immediately
 * in the Ranking Board without duplicating online payment records or including loans/fines.
 */
fun mergeRankEntriesWithLedgerTransactions(
    rankBoardEntries: List<RankBoardEntry>,
    transactions: List<LedgerTransaction>
): List<RankBoardEntry> {
    if (transactions.isEmpty()) return rankBoardEntries

    val bdTz = TimeZone.getTimeZone("Asia/Dhaka")
    val monthFmt = SimpleDateFormat("yyyy-MM", Locale.US).apply { timeZone = bdTz }

    val boardKeysByTime = rankBoardEntries
        .filter { it.memberId.isNotBlank() && it.submittedAtMillis > 0L }
        .map { it.memberId to it.submittedAtMillis }
        .toSet()

    val boardTxTokensByMember = rankBoardEntries
        .filter { it.memberId.isNotBlank() && it.transactionId.trim().length >= 2 }
        .groupBy { it.memberId }
        .mapValues { (_, list) ->
            list.map { it.transactionId.trim().take(20) }.toSet()
        }

    val syntheticEntries = transactions.mapNotNull { tx ->
        if (tx.archived || !tx.incomeType || tx.memberId.isBlank()) return@mapNotNull null
        if (tx.loanType || tx.lateFineType) return@mapNotNull null
        val savingsAmount = tx.savingsOnlyAmount
        if (savingsAmount <= 0L) return@mapNotNull null

        val classifiedKind = classifySavingsPaymentKind(
            category = tx.category,
            paymentKind = tx.paymentKind,
            paymentMethod = tx.paymentMethod,
            title = tx.title
        ) ?: return@mapNotNull null

        val effectiveTs = when {
            tx.submittedAtMillis > 0L -> tx.submittedAtMillis
            tx.dateMillis > 0L -> tx.dateMillis
            else -> tx.createdAt?.toDate()?.time ?: 0L
        }
        if (effectiveTs <= 0L) return@mapNotNull null

        // Dedupe against online payment submissions already present in rank_board
        if ((tx.memberId to effectiveTs) in boardKeysByTime) return@mapNotNull null
        val existingTokens = boardTxTokensByMember[tx.memberId].orEmpty()
        if (existingTokens.any { token -> tx.title.contains("• $token") }) return@mapNotNull null

        val cal = Calendar.getInstance(bdTz).apply { timeInMillis = effectiveTs }
        val prefix = when (tx.paymentMethod) {
            "hand_cash" -> "CASH"
            "bank" -> "BANK"
            "bkash" -> "BKASH"
            "nagad" -> "NAGAD"
            else -> "ENTRY"
        }
        val refId = "$prefix-${tx.id.takeLast(6).uppercase(Locale.US)}"

        RankBoardEntry(
            id = "tx_${tx.id}",
            submissionId = tx.id,
            memberId = tx.memberId,
            memberCode = "",
            memberName = tx.memberName,
            photoBase64 = "",
            monthKey = monthFmt.format(Date(effectiveTs)),
            year = cal.get(Calendar.YEAR).toLong(),
            paymentKind = classifiedKind,
            amount = savingsAmount,
            submittedAtMillis = effectiveTs,
            transactionId = refId,
            status = "approved"
        )
    }

    return rankBoardEntries + syntheticEntries
}

/**
 * Annual Combined Ranking (1-year cycle, Jan–Dec, GMT+6 Asia/Dhaka):
 * - ONLY Admin Confirmed (status == "approved") non-loan payments count.
 * - Uses ACTUAL payment submission time (submittedAtMillis), never approval time.
 * - Each month (1..12) ranks members independently by earliest submission time:
 *   1st = 100 pts, 2nd = 95 pts, 3rd = 90 pts, ... down to min 10 pts.
 * - All 12 months accumulate into totalScore (never reset mid-year).
 * - New year starts a fresh cycle while past years remain preserved as history.
 */
fun calculateMemberRankings(
    entries: List<RankBoardEntry>,
    publicMembers: List<PublicMemberProfile>,
    year: Int = currentBangladeshYear()
): List<MemberRankStanding> {
    data class NormalizedEntry(val entry: RankBoardEntry, val month: Int)

    val confirmedForYear = entries.mapNotNull { e ->
        if (e.status != "approved" ||
            e.paymentKind == "loan" ||
            e.memberId.isBlank() ||
            e.submittedAtMillis < RANKING_FRESH_START_MILLIS
        ) {
            return@mapNotNull null
        }
        val ym = resolveRankEntryYearMonth(e) ?: return@mapNotNull null
        if (ym.first != year) return@mapNotNull null
        NormalizedEntry(entry = e, month = ym.second)
    }
    if (confirmedForYear.isEmpty()) return emptyList()

    val memberLookup = publicMembers.associateBy { it.memberId.ifBlank { it.id } }

    // Accumulate monthly breakdown per member across all 12 months
    val breakdownByMember = mutableMapOf<String, MutableList<MonthlyRankDetail>>()
    val latestEntryByMember = mutableMapOf<String, RankBoardEntry>()
    val earliestMillisByMember = mutableMapOf<String, Long>()
    val earliestTxByMember = mutableMapOf<String, String>()
    val advanceTotalByMember = mutableMapOf<String, Long>()

    // Track advance totals for optional informational reference
    confirmedForYear.forEach { (e, _) ->
        if (e.paymentKind == "advance") {
            advanceTotalByMember[e.memberId] = (advanceTotalByMember[e.memberId] ?: 0L) + e.amount
        }
    }

    // Score each month independently (1..12)
    val byMonth = confirmedForYear.groupBy { it.month }
    for (month in 1..12) {
        val monthEntries = byMonth[month] ?: continue
        // One counted entry per member per month: prefer earliest regular "monthly", else earliest "advance"
        val pickedPerMember = monthEntries
            .groupBy { it.entry.memberId }
            .values
            .mapNotNull { list ->
                val monthly = list.filter { it.entry.paymentKind != "advance" }
                val pool = if (monthly.isNotEmpty()) monthly else list
                pool.minWithOrNull(
                    compareBy<NormalizedEntry> { it.entry.submittedAtMillis }
                        .thenBy { it.entry.transactionId }
                        .thenBy { it.entry.id }
                )?.entry
            }
            .sortedWith(
                compareBy<RankBoardEntry> { it.submittedAtMillis }
                    .thenBy { it.transactionId }
                    .thenBy { it.memberId }
            )

        val monthKey = String.format(Locale.US, "%04d-%02d", year, month)
        val totalInMonth = pickedPerMember.size
        pickedPerMember.forEachIndexed { idx, entry ->
            val position = idx + 1
            val pts = pointsForMonthlyPosition(position)
            breakdownByMember.getOrPut(entry.memberId) { mutableListOf() }.add(
                MonthlyRankDetail(
                    month = month,
                    monthKey = monthKey,
                    monthlyRank = position,
                    totalPaidInMonth = totalInMonth,
                    pointsEarned = pts,
                    submittedAtMillis = entry.submittedAtMillis,
                    transactionId = entry.transactionId,
                    paymentKind = entry.paymentKind
                )
            )
            val prevEarliest = earliestMillisByMember[entry.memberId]
            if (prevEarliest == null || entry.submittedAtMillis < prevEarliest ||
                (entry.submittedAtMillis == prevEarliest && entry.transactionId < (earliestTxByMember[entry.memberId] ?: ""))
            ) {
                earliestMillisByMember[entry.memberId] = entry.submittedAtMillis
                earliestTxByMember[entry.memberId] = entry.transactionId
            }
            latestEntryByMember[entry.memberId] = entry
        }
    }

    val standings = breakdownByMember.map { (memberId, details) ->
        val sortedDetails = details.sortedBy { it.month }
        val totalAnnualPts = sortedDetails.sumOf { it.pointsEarned }
        val fallbackEntry = latestEntryByMember[memberId]
        val profile = memberLookup[memberId]
        MemberRankStanding(
            rank = 0, // assigned after annual sort
            memberId = memberId,
            memberCode = profile?.memberCode?.ifBlank { fallbackEntry?.memberCode.orEmpty() }
                ?: fallbackEntry?.memberCode.orEmpty(),
            memberName = profile?.fullName?.ifBlank { fallbackEntry?.memberName.orEmpty() }
                ?: fallbackEntry?.memberName.orEmpty(),
            photoBase64 = profile?.photoBase64?.ifBlank { fallbackEntry?.photoBase64.orEmpty() }
                ?: fallbackEntry?.photoBase64.orEmpty(),
            earliestSubmissionMillis = earliestMillisByMember[memberId] ?: Long.MAX_VALUE,
            transactionId = earliestTxByMember[memberId].orEmpty(),
            monthlySubmissionsCount = sortedDetails.size,
            advanceSavingsTotal = advanceTotalByMember[memberId] ?: 0L,
            baseScore = totalAnnualPts,
            advanceBonusScore = 0,
            totalScore = totalAnnualPts,
            year = year,
            monthsCounted = sortedDetails.size,
            monthlyBreakdown = sortedDetails
        )
    }.sortedWith(
        compareByDescending<MemberRankStanding> { it.totalScore }
            .thenByDescending { it.monthsCounted }
            .thenBy { it.earliestSubmissionMillis }
            .thenBy { it.transactionId }
    )

    return standings.mapIndexed { idx, standing -> standing.copy(rank = idx + 1) }
}

fun toBengaliDigits(input: String): String {
    val map = mapOf(
        '0' to '০', '1' to '১', '2' to '২', '3' to '৩', '4' to '৪',
        '5' to '৫', '6' to '৬', '7' to '৭', '8' to '৮', '9' to '৯'
    )
    return buildString(input.length) {
        input.forEach { ch -> append(map[ch] ?: ch) }
    }
}

fun formatDigits(input: String, language: AppLanguage): String =
    if (language == AppLanguage.EN) input else toBengaliDigits(input)

fun formatTaka(amount: Long, showSign: Boolean = false, isExpense: Boolean = false): String =
    formatMoney(amount, AppLanguage.BN, showSign, isExpense)

private val BANGLADESH_TZ: TimeZone = TimeZone.getTimeZone("Asia/Dhaka")

private val inrNumberFormatThreadLocal = object : ThreadLocal<NumberFormat>() {
    override fun initialValue(): NumberFormat =
        NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN"))
}

private val dateEnFormatThreadLocal = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat =
        SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH).apply { timeZone = BANGLADESH_TZ }
}

private val dateBnFormatThreadLocal = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat =
        SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("bn-BD")).apply { timeZone = BANGLADESH_TZ }
}

private val fullDateEnFormatThreadLocal = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat =
        SimpleDateFormat("dd MMMM yyyy", Locale.ENGLISH).apply { timeZone = BANGLADESH_TZ }
}

private val fullDateBnFormatThreadLocal = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat =
        SimpleDateFormat("dd MMMM yyyy", Locale.forLanguageTag("bn-BD")).apply { timeZone = BANGLADESH_TZ }
}

private val timeFormatThreadLocal = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat =
        SimpleDateFormat("h:mm a", Locale.ENGLISH).apply { timeZone = BANGLADESH_TZ }
}

private val timeWithSecondsFormatThreadLocal = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat =
        SimpleDateFormat("h:mm:ss a", Locale.ENGLISH).apply { timeZone = BANGLADESH_TZ }
}

private val monthYearEnFormatThreadLocal = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat =
        SimpleDateFormat("MMMM yyyy", Locale.ENGLISH).apply { timeZone = BANGLADESH_TZ }
}

private val monthYearBnFormatThreadLocal = object : ThreadLocal<SimpleDateFormat>() {
    override fun initialValue(): SimpleDateFormat =
        SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("bn-BD")).apply { timeZone = BANGLADESH_TZ }
}

private val decodedBitmapCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
}

private fun bitmapCacheKey(base64: String): String =
    "${base64.length}_${base64.hashCode()}_${base64.take(12)}_${base64.takeLast(12)}"

fun formatMoney(
    amount: Long,
    language: AppLanguage,
    showSign: Boolean = false,
    isExpense: Boolean = false
): String {
    val absValue = kotlin.math.abs(amount)
    val formatted = inrNumberFormatThreadLocal.get()!!.format(absValue)
    val digits = formatDigits(formatted, language)
    return when {
        showSign && isExpense -> "-৳ $digits"
        showSign -> "+৳ $digits"
        amount < 0 -> "-৳ $digits"
        else -> "৳ $digits"
    }
}

fun formatBengaliDate(millis: Long): String = formatLocalizedDate(millis, AppLanguage.BN)

fun formatLocalizedDate(millis: Long, language: AppLanguage): String {
    val sdf = if (language == AppLanguage.EN) dateEnFormatThreadLocal.get()!! else dateBnFormatThreadLocal.get()!!
    val formatted = sdf.format(Date(millis))
    return if (language == AppLanguage.EN) formatted else toBengaliDigits(formatted)
}

/** Formats exact Bangladesh Time (GMT+6): e.g. "25 December 2026 • 7:10 PM" */
fun formatBangladeshDateTime(millis: Long, language: AppLanguage): String {
    if (millis <= 0L) return "—"
    val date = Date(millis)
    val datePart = (if (language == AppLanguage.EN) fullDateEnFormatThreadLocal.get()!! else fullDateBnFormatThreadLocal.get()!!).format(date)
    val timePart = timeFormatThreadLocal.get()!!.format(date)
    return if (language == AppLanguage.EN) {
        "$datePart • $timePart"
    } else {
        "${toBengaliDigits(datePart)} • ${toBengaliDigits(timePart)}"
    }
}

/**
 * Resolves the best date + exact time-of-day (HH:mm:ss) for a [LedgerTransaction].
 * If [LedgerTransaction.dateMillis] is midnight (from a date picker), borrows exact HH:mm:ss
 * from [LedgerTransaction.submittedAtMillis] or [LedgerTransaction.createdAt].
 */
fun effectiveTransactionDateTimeMillis(tx: LedgerTransaction): Long {
    val dateMillis = tx.dateMillis
    val cal = Calendar.getInstance(BANGLADESH_TZ)
    fun hasNonZeroTime(ms: Long): Boolean {
        if (ms <= 0L) return false
        cal.timeInMillis = ms
        return cal.get(Calendar.HOUR_OF_DAY) != 0 ||
            cal.get(Calendar.MINUTE) != 0 ||
            cal.get(Calendar.SECOND) != 0
    }

    val createdMs = tx.createdAt?.toDate()?.time ?: 0L
    if (dateMillis <= 0L) {
        return when {
            tx.submittedAtMillis > 0L -> tx.submittedAtMillis
            createdMs > 0L -> createdMs
            else -> 0L
        }
    }
    if (hasNonZeroTime(dateMillis)) return dateMillis

    val timeSourceMs = when {
        hasNonZeroTime(tx.submittedAtMillis) -> tx.submittedAtMillis
        hasNonZeroTime(createdMs) -> createdMs
        else -> return dateMillis
    }

    val dateCal = Calendar.getInstance(BANGLADESH_TZ).apply { timeInMillis = dateMillis }
    val timeCal = Calendar.getInstance(BANGLADESH_TZ).apply { timeInMillis = timeSourceMs }
    dateCal.set(Calendar.HOUR_OF_DAY, timeCal.get(Calendar.HOUR_OF_DAY))
    dateCal.set(Calendar.MINUTE, timeCal.get(Calendar.MINUTE))
    dateCal.set(Calendar.SECOND, timeCal.get(Calendar.SECOND))
    return dateCal.timeInMillis
}

/** Formats exact Bangladesh date & time including hours, minutes, and seconds (GMT+6). */
fun formatBangladeshDateTimeWithSeconds(millis: Long, language: AppLanguage): String {
    if (millis <= 0L) return "—"
    val date = Date(millis)
    val datePart = (if (language == AppLanguage.EN) dateEnFormatThreadLocal.get()!! else dateBnFormatThreadLocal.get()!!).format(date)
    val timePart = timeWithSecondsFormatThreadLocal.get()!!.format(date)
    return if (language == AppLanguage.EN) {
        "$datePart • $timePart"
    } else {
        "${toBengaliDigits(datePart)} • ${toBengaliDigits(timePart)}"
    }
}

fun formatBangladeshTimeOnly(millis: Long, language: AppLanguage): String {
    if (millis <= 0L) return "—"
    val timePart = timeFormatThreadLocal.get()!!.format(Date(millis))
    return if (language == AppLanguage.EN) timePart else toBengaliDigits(timePart)
}

fun formatLocalizedMonthYear(millis: Long, language: AppLanguage): String {
    val sdf = if (language == AppLanguage.EN) monthYearEnFormatThreadLocal.get()!! else monthYearBnFormatThreadLocal.get()!!
    val formatted = sdf.format(Date(millis))
    return if (language == AppLanguage.EN) formatted else toBengaliDigits(formatted)
}

fun decodeBase64ToBitmap(base64: String): Bitmap? {
    if (base64.isBlank()) return null
    val key = bitmapCacheKey(base64)
    decodedBitmapCache.get(key)?.let { cached ->
        if (!cached.isRecycled) return cached
    }
    return try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        if (decoded != null) {
            decodedBitmapCache.put(key, decoded)
        }
        decoded
    } catch (_: Exception) {
        null
    }
}

fun encodeLogoUriToBase64(context: Context, uri: Uri, maxDim: Int = 256): Result<String> =
    encodeImageUriToBase64(context, uri, maxDim = maxDim, maxBytes = 180_000, maxBase64Len = 290_000)

fun encodeImageUriToBase64(
    context: Context,
    uri: Uri,
    maxDim: Int,
    maxBytes: Int,
    maxBase64Len: Int
): Result<String> = try {
    val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    val boundsStream = context.contentResolver.openInputStream(uri)
        ?: return Result.failure(IllegalStateException("ছবিটি পড়া সম্ভব হয়নি।"))
    boundsStream.use { BitmapFactory.decodeStream(it, null, boundsOpts) }
    if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
        return Result.failure(IllegalStateException("বৈধ ছবি ফাইল নির্বাচন করুন।"))
    }

    var sampleSize = 1
    val srcMax = max(boundsOpts.outWidth, boundsOpts.outHeight)
    while (srcMax / (sampleSize * 2) >= maxDim && srcMax > 0) {
        sampleSize *= 2
    }

    val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val input = context.contentResolver.openInputStream(uri)
        ?: return Result.failure(IllegalStateException("ছবিটি পড়া সম্ভব হয়নি।"))
    val decoded = input.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        ?: return Result.failure(IllegalStateException("বৈধ ছবি ফাইল নির্বাচন করুন।"))

    val rotationDegrees = try {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val exif = ExifInterface(stream)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
    } catch (_: Exception) {
        0f
    }

    val original = if (rotationDegrees != 0f) {
        val m = Matrix().apply { postRotate(rotationDegrees) }
        val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, m, true)
        if (rotated != decoded) decoded.recycle()
        rotated
    } else {
        decoded
    }

    val maxSide = max(original.width, original.height)
    val scaled = if (maxSide > maxDim) {
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        Bitmap.createScaledBitmap(
            original,
            (original.width * ratio).toInt().coerceAtLeast(1),
            (original.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    } else {
        original
    }

    var quality = 82
    var bytes: ByteArray
    do {
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        bytes = baos.toByteArray()
        quality -= 12
    } while (bytes.size > maxBytes && quality >= 28)

    if (scaled != original) scaled.recycle()
    original.recycle()

    val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
    if (encoded.length > maxBase64Len) {
        Result.failure(IllegalArgumentException("ছবিটি অনেক বড়, অনুগ্রহ করে ছোট ছবি নির্বাচন করুন।"))
    } else {
        Result.success(encoded)
    }
} catch (e: Exception) {
    Result.failure(e)
}

fun encodeBitmapToBase64(
    bitmap: Bitmap,
    maxDim: Int = 800,
    maxBytes: Int = 210_000,
    maxBase64Len: Int = 290_000
): Result<String> = try {
    val maxSide = max(bitmap.width, bitmap.height)
    val scaled = if (maxSide > maxDim) {
        val ratio = maxDim.toFloat() / maxSide.toFloat()
        Bitmap.createScaledBitmap(
            bitmap,
            (bitmap.width * ratio).toInt().coerceAtLeast(1),
            (bitmap.height * ratio).toInt().coerceAtLeast(1),
            true
        )
    } else {
        bitmap
    }

    var quality = 84
    var bytes: ByteArray
    do {
        val baos = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, baos)
        bytes = baos.toByteArray()
        quality -= 12
    } while (bytes.size > maxBytes && quality >= 28)

    if (scaled != bitmap) scaled.recycle()

    val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
    if (encoded.length > maxBase64Len) {
        Result.failure(IllegalArgumentException("ছবিটি অনেক বড়, অনুগ্রহ করে ছোট ছবি ব্যবহার করুন।"))
    } else {
        Result.success(encoded)
    }
} catch (e: Exception) {
    Result.failure(e)
}

/** Tracks one-time celebration overlays per approved payment submission ID so animation plays exactly once. */
object CelebrationPreferences {
    private const val PREFS_NAME = "sics_celebrations"
    private const val KEY_SEEN_IDS = "seen_approved_submission_ids"

    fun hasSeen(context: Context, submissionId: String): Boolean {
        val set = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getStringSet(KEY_SEEN_IDS, emptySet())
            .orEmpty()
        return submissionId in set
    }

    fun markSeen(context: Context, submissionId: String) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updated = prefs.getStringSet(KEY_SEEN_IDS, emptySet()).orEmpty().toMutableSet()
        updated.add(submissionId)
        prefs.edit().putStringSet(KEY_SEEN_IDS, updated).apply()
    }
}

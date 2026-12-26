package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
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
const val DEVELOPER_WHATSAPP_NUMBER = "01650006474"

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
    val paymentKind: String = "monthly", // "monthly", "advance", "loan", "loan_return", "general", "investment"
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
    val totalScore: Int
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
    val totalTransactionsCount: Int = 0,
    val openingDeposit: Long = 0L,
    val openingExpense: Long = 0L,
    val txIncome: Long = 0L,
    val txExpense: Long = 0L,
    val thisMonthCollected: Long = 0L,
    val thisMonthDue: Long = 0L,
    val thisMonthExpense: Long = 0L,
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
                tx.paymentKind != "loan" &&
                (tx.memberId == member.id ||
                    (member.email.isNotBlank() && tx.memberEmail.equals(member.email, ignoreCase = true))) &&
                run {
                    txCal.timeInMillis = tx.dateMillis
                    txCal.get(Calendar.YEAR) == currentYear &&
                        txCal.get(Calendar.MONTH) == currentMonth
                }
        }
        .sumOf { it.amount }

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
 * Automatic, tamper-proof Member Ranking Engine starting from January 1 of the target year.
 * - Monthly savings submissions determine chronological order by earliest Verification Request timestamp (tie-break: transactionId).
 * - Advance savings add bonus score (+10 per ৳ 2,000 advance).
 * - LOANS TO SOCIETY are strictly EXCLUDED from ranking!
 */
fun calculateMemberRankings(
    entries: List<RankBoardEntry>,
    publicMembers: List<PublicMemberProfile>,
    year: Int = Calendar.getInstance(TimeZone.getTimeZone("Asia/Dhaka")).get(Calendar.YEAR)
): List<MemberRankStanding> {
    val bdTz = TimeZone.getTimeZone("Asia/Dhaka")
    val jan1Millis = Calendar.getInstance(bdTz).apply {
        set(year, Calendar.JANUARY, 1, 0, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val eligible = entries.filter { e ->
        e.status != "rejected" &&
            e.paymentKind != "loan" &&
            e.submittedAtMillis >= jan1Millis &&
            e.memberId.isNotBlank()
    }
    if (eligible.isEmpty()) return emptyList()

    val memberLookup = publicMembers.associateBy { it.memberId.ifBlank { it.id } }

    data class Acc(
        val memberId: String,
        val memberCode: String,
        val memberName: String,
        val photoBase64: String,
        val earliestMillis: Long,
        val earliestTxId: String,
        val monthlyCount: Int,
        val advanceTotal: Long
    )

    val grouped = eligible.groupBy { it.memberId }.map { (memberId, list) ->
        val monthly = list.filter { it.paymentKind != "advance" }
        val advance = list.filter { it.paymentKind == "advance" }
        val earliestEntry = (if (monthly.isNotEmpty()) monthly else list)
            .minWithOrNull(compareBy<RankBoardEntry> { it.submittedAtMillis }.thenBy { it.transactionId })
        val profile = memberLookup[memberId]
        Acc(
            memberId = memberId,
            memberCode = profile?.memberCode?.ifBlank { earliestEntry?.memberCode.orEmpty() }
                ?: earliestEntry?.memberCode.orEmpty(),
            memberName = profile?.fullName?.ifBlank { earliestEntry?.memberName.orEmpty() }
                ?: earliestEntry?.memberName.orEmpty(),
            photoBase64 = profile?.photoBase64?.ifBlank { earliestEntry?.photoBase64.orEmpty() }
                ?: earliestEntry?.photoBase64.orEmpty(),
            earliestMillis = earliestEntry?.submittedAtMillis ?: Long.MAX_VALUE,
            earliestTxId = earliestEntry?.transactionId.orEmpty(),
            monthlyCount = monthly.size,
            advanceTotal = advance.sumOf { it.amount }
        )
    }

    // Sort: earliest submission first (ties broken by transactionId); advance savings give bonus points
    val scored = grouped.map { acc ->
        val baseScore = acc.monthlyCount * 100
        val advanceBonus = ((acc.advanceTotal / SHARE_UNIT_PRICE) * ADVANCE_BONUS_POINTS_PER_SHARE).toInt()
        acc to (baseScore + advanceBonus)
    }.sortedWith(
        compareByDescending<Pair<Acc, Int>> { it.second }
            .thenBy { it.first.earliestMillis }
            .thenBy { it.first.earliestTxId }
    )

    return scored.mapIndexed { idx, (acc, totalScore) ->
        MemberRankStanding(
            rank = idx + 1,
            memberId = acc.memberId,
            memberCode = acc.memberCode,
            memberName = acc.memberName,
            photoBase64 = acc.photoBase64,
            earliestSubmissionMillis = acc.earliestMillis,
            transactionId = acc.earliestTxId,
            monthlySubmissionsCount = acc.monthlyCount,
            advanceSavingsTotal = acc.advanceTotal,
            baseScore = acc.monthlyCount * 100,
            advanceBonusScore = ((acc.advanceTotal / SHARE_UNIT_PRICE) * ADVANCE_BONUS_POINTS_PER_SHARE).toInt(),
            totalScore = totalScore
        )
    }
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

fun formatMoney(
    amount: Long,
    language: AppLanguage,
    showSign: Boolean = false,
    isExpense: Boolean = false
): String {
    val absValue = kotlin.math.abs(amount)
    val formatted = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN")).format(absValue)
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
    val locale = if (language == AppLanguage.EN) Locale.ENGLISH else Locale.forLanguageTag("bn-BD")
    val sdf = SimpleDateFormat("dd MMM yyyy", locale).apply {
        timeZone = TimeZone.getTimeZone("Asia/Dhaka")
    }
    val formatted = sdf.format(Date(millis))
    return if (language == AppLanguage.EN) formatted else toBengaliDigits(formatted)
}

/** Formats exact Bangladesh Time (GMT+6): e.g. "25 December 2026 • 7:10 PM" */
fun formatBangladeshDateTime(millis: Long, language: AppLanguage): String {
    if (millis <= 0L) return "—"
    val tz = TimeZone.getTimeZone("Asia/Dhaka")
    val locale = if (language == AppLanguage.EN) Locale.ENGLISH else Locale.forLanguageTag("bn-BD")
    val datePart = SimpleDateFormat("dd MMMM yyyy", locale).apply { timeZone = tz }.format(Date(millis))
    val timePart = SimpleDateFormat("h:mm a", Locale.ENGLISH).apply { timeZone = tz }.format(Date(millis))
    return if (language == AppLanguage.EN) {
        "$datePart • $timePart"
    } else {
        "${toBengaliDigits(datePart)} • ${toBengaliDigits(timePart)}"
    }
}

fun formatBangladeshTimeOnly(millis: Long, language: AppLanguage): String {
    if (millis <= 0L) return "—"
    val tz = TimeZone.getTimeZone("Asia/Dhaka")
    val timePart = SimpleDateFormat("h:mm a", Locale.ENGLISH).apply { timeZone = tz }.format(Date(millis))
    return if (language == AppLanguage.EN) timePart else toBengaliDigits(timePart)
}

fun formatLocalizedMonthYear(millis: Long, language: AppLanguage): String {
    val locale = if (language == AppLanguage.EN) Locale.ENGLISH else Locale.forLanguageTag("bn-BD")
    val sdf = SimpleDateFormat("MMMM yyyy", locale).apply {
        timeZone = TimeZone.getTimeZone("Asia/Dhaka")
    }
    val formatted = sdf.format(Date(millis))
    return if (language == AppLanguage.EN) formatted else toBengaliDigits(formatted)
}

fun decodeBase64ToBitmap(base64: String): Bitmap? {
    if (base64.isBlank()) return null
    return try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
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
    val input = context.contentResolver.openInputStream(uri)
        ?: return Result.failure(IllegalStateException("ছবিটি পড়া সম্ভব হয়নি।"))
    val original = input.use { BitmapFactory.decodeStream(it) }
        ?: return Result.failure(IllegalStateException("বৈধ ছবি ফাইল নির্বাচন করুন।"))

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

package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.io.ByteArrayOutputStream
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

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

@Keep
@IgnoreExtraProperties
data class Member(
    @DocumentId val id: String = "",
    val memberCode: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val designation: String = "সদস্য",
    val monthlyTarget: Long = 0L,
    val totalDeposited: Long = 0L,
    val status: String = "active",
    val note: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val activeStatus: Boolean get() = status == "active"
}

@Keep
@IgnoreExtraProperties
data class LedgerTransaction(
    @DocumentId val id: String = "",
    val type: String = "income", // "income" or "expense"
    val category: String = "",
    val title: String = "",
    val amount: Long = 0L,
    val dateMillis: Long = System.currentTimeMillis(),
    val memberId: String = "",
    val memberName: String = "",
    val memberEmail: String = "",
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val incomeType: Boolean get() = type == "income"
}

@Keep
@IgnoreExtraProperties
data class Poll(
    @DocumentId val id: String = "",
    val question: String = "",
    val options: List<String> = emptyList(),
    val status: String = "active", // "active" or "closed"
    val createdBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val activeStatus: Boolean get() = status == "active"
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
    val updatedBy: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class FundSummary(
    val totalIncome: Long = 0L,
    val totalExpense: Long = 0L,
    val currentBalance: Long = 0L,
    val incomeCount: Int = 0,
    val expenseCount: Int = 0
)

object IncomeExpenseCategories {
    val incomeCategories = listOf(
        "মাসিক চাঁদা",
        "ভর্তি ফি",
        "বিশেষ অনুদান",
        "মুনাফা / লাভ",
        "জরিমানা",
        "অন্যান্য আয়"
    )
    val expenseCategories = listOf(
        "অফিস ভাড়া",
        "সভা ও আপ্যায়ন",
        "সাহায্য ও অনুদান",
        "প্রচার ও স্টেশনারি",
        "বিনিয়োগ",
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

fun formatTaka(amount: Long, showSign: Boolean = false, isExpense: Boolean = false): String {
    val absValue = kotlin.math.abs(amount)
    val formatted = NumberFormat.getNumberInstance(Locale.forLanguageTag("en-IN")).format(absValue)
    val banglaDigits = toBengaliDigits(formatted)
    return when {
        showSign && isExpense -> "-৳ $banglaDigits"
        showSign -> "+৳ $banglaDigits"
        amount < 0 -> "-৳ $banglaDigits"
        else -> "৳ $banglaDigits"
    }
}

fun formatBengaliDate(millis: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.forLanguageTag("bn-BD"))
    return toBengaliDigits(sdf.format(Date(millis)))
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

fun encodeLogoUriToBase64(context: Context, uri: Uri, maxDim: Int = 256): Result<String> = try {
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
    } while (bytes.size > 180_000 && quality >= 30)

    if (scaled != original) scaled.recycle()
    original.recycle()

    val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
    if (encoded.length > 290_000) {
        Result.failure(IllegalArgumentException("ছবিটি অনেক বড়, অনুগ্রহ করে ছোট লোগো দিন।"))
    } else {
        Result.success(encoded)
    }
} catch (e: Exception) {
    Result.failure(e)
}

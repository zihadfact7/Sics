package com.example.data

import android.util.Log
import com.example.security.PasswordHasher
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

/**
 * Clean companion repository handling newly added collections and operations:
 * - Current Investments (with soft-delete / archive & auto-linked expense transaction)
 * - Proposed Investments (separate from actual investments)
 * - Sanitized Public Member Directory (strict privacy: no NID, ID photo, email, or verification proofs)
 * - Automatic Tamper-Proof Member Ranking Board (starts Jan 1, loans strictly excluded!)
 * - Soft-delete / Restore (Undo) helpers
 * - Member self Change Password (verified against current PBKDF2 hash)
 * - Poll schedule & non-voter reminder updates
 */
class SomitiExtensionsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("লগইন করা ছাড়া তথ্য সংরক্ষণ করা যাবে না।")

    private fun <T> Flow<T>.retryTransient(maxAttempts: Long = 5L): Flow<T> =
        retryWhen { cause, attempt ->
            val fsErr = cause.findFirestoreError()
            val retryable = fsErr != null &&
                fsErr.code != FirebaseFirestoreException.Code.PERMISSION_DENIED &&
                fsErr.code != FirebaseFirestoreException.Code.UNAUTHENTICATED
            if (attempt < maxAttempts && auth.currentUser != null && retryable) {
                delay(1500L * (attempt + 1L).coerceAtMost(4L))
                true
            } else {
                false
            }
        }

    // --- 1. Public Member Profiles (sanitized sync from Member) ---
    fun observePublicMembers(): Flow<List<PublicMemberProfile>> = flow {
        emitAll(
            db.collection(COL_PUBLIC_MEMBERS)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(
                            PublicMemberProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.copy(id = doc.id)
                    }.filter { !it.archived }
                        .sortedBy { it.memberCode }
                }
                .retryTransient()
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    suspend fun syncPublicMemberProfiles(
        members: List<Member>,
        allActiveIds: Set<String> = members.filter { it.id.isNotBlank() && it.fullName.trim().length >= 2 }.map { it.id }.toSet(),
        checkOrphans: Boolean = true
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val ops = members.filter { it.id.isNotBlank() && it.fullName.trim().length >= 2 }
            if (ops.isEmpty() && !checkOrphans) return@withContext Result.success(Unit)
            ops.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { m ->
                    val payload = mapOf(
                        "memberId" to m.id,
                        "memberCode" to m.memberCode.trim().ifBlank { "SM-001" }.take(30),
                        "fullName" to m.fullName.trim().take(80),
                        "photoBase64" to m.photoBase64.take(140_000),
                        "address" to m.address.trim().take(200),
                        "publicPhone" to if (m.showPhonePublic) m.phone.trim().take(30) else "",
                        "designation" to m.designation.trim().ifBlank { "সদস্য" }.take(40),
                        "shareCount" to m.effectiveShareCount.coerceIn(1L, 500L),
                        "monthlyTarget" to m.effectiveMonthlyTarget.coerceIn(0L, 10_000_000L),
                        "totalDeposited" to m.totalDeposited.coerceIn(0L, 1_000_000_000L),
                        "status" to if (m.status == "inactive") "inactive" else "active",
                        "archived" to m.archived,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(db.collection(COL_PUBLIC_MEMBERS).document(m.id), payload)
                }
                batch.commit().await()
            }
            if (checkOrphans) {
                // Archive any stale orphan public_members doc no longer present in active /members
                val existingPubSnap = db.collection(COL_PUBLIC_MEMBERS).get().await()
                val orphanDocs = existingPubSnap.documents.filter { doc ->
                    doc.id !in allActiveIds && doc.getBoolean("archived") != true
                }
                if (orphanDocs.isNotEmpty()) {
                    orphanDocs.chunked(400).forEach { chunk ->
                        val batch = db.batch()
                        chunk.forEach { doc ->
                            batch.update(
                                doc.reference,
                                mapOf(
                                    "archived" to true,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                        batch.commit().await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun syncSinglePublicMember(
        memberId: String,
        memberCode: String,
        fullName: String,
        photoBase64: String,
        address: String,
        phone: String,
        showPhonePublic: Boolean,
        designation: String,
        shareCount: Long,
        totalDeposited: Long,
        status: String,
        archived: Boolean = false
    ): Result<Unit> = runCatching {
        val payload = mapOf(
            "memberId" to memberId,
            "memberCode" to memberCode.trim().ifBlank { "SM-001" }.take(30),
            "fullName" to fullName.trim().take(80),
            "photoBase64" to photoBase64.take(140_000),
            "address" to address.trim().take(200),
            "publicPhone" to if (showPhonePublic) phone.trim().take(30) else "",
            "designation" to designation.trim().ifBlank { "সদস্য" }.take(40),
            "shareCount" to shareCount.coerceIn(1L, 500L),
            "monthlyTarget" to (shareCount.coerceIn(1L, 500L) * SHARE_UNIT_PRICE),
            "totalDeposited" to totalDeposited.coerceIn(0L, 1_000_000_000L),
            "status" to if (status == "inactive") "inactive" else "active",
            "archived" to archived,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        db.collection(COL_PUBLIC_MEMBERS).document(memberId).set(payload).await()
        Unit
    }

    // --- 2. Current Investments (admin CRUD + soft delete; automatically links expense tx) ---
    fun observeInvestments(): Flow<List<Investment>> = flow {
        emitAll(
            db.collection(COL_INVESTMENTS)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(
                            Investment::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.copy(id = doc.id)
                    }.filter { !it.archived }
                        .sortedByDescending { it.dateMillis }
                }
                .retryTransient()
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    suspend fun saveInvestment(
        existing: Investment?,
        investmentType: String,
        title: String,
        amount: Long,
        sellerName: String,
        details: String,
        agreementDocBase64: String,
        agreementDocName: String,
        ownerPhotoBase64: String,
        extraDocBase64: String,
        extraDocName: String,
        dateMillis: Long
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val adminUid = requireUserId()
            val cleanTitle = title.trim().take(120)
            val cleanSeller = sellerName.trim().take(100)
            require(cleanTitle.length >= 2) { "বিনিয়োগের শিরোনাম লিখুন।" }
            require(cleanSeller.isNotEmpty()) { "মালিক বা ব্যক্তির নাম লিখুন।" }
            require(amount in 1L..1_000_000_000L) { "সঠিক টাকার পরিমাণ দিন।" }
            val safeType = if (investmentType in InvestmentTypes.all) investmentType else InvestmentTypes.OTHER
            require(agreementDocBase64.length <= 450_000) { "চুক্তিপত্রের ছবির আকার বেশি বড়। অনুগ্রহ করে ছোট ছবি নির্বাচন করুন।" }
            require(ownerPhotoBase64.length <= 180_000) { "মালিকের ছবির আকার বেশি বড়। অনুগ্রহ করে ছোট ছবি নির্বাচন করুন।" }
            require(extraDocBase64.length <= 350_000) { "অতিরিক্ত দলিলের ছবির আকার বেশি বড়। অনুগ্রহ করে ছোট ছবি নির্বাচন করুন।" }
            require(agreementDocBase64.length + ownerPhotoBase64.length + extraDocBase64.length <= 940_000) {
                "তিনটি ছবির সম্মিলিত আকার ১ MB সীমার কাছাকাছি হয়ে গেছে। অনুগ্রহ করে একটি ছবি ছোট বা কমিয়ে দিন।"
            }

            val ref = if (existing == null || existing.id.isBlank()) {
                db.collection(COL_INVESTMENTS).document()
            } else {
                db.collection(COL_INVESTMENTS).document(existing.id)
            }

            val batch = db.batch()
            if (existing == null || existing.id.isBlank()) {
                val payload = mapOf(
                    "investmentType" to safeType,
                    "title" to cleanTitle,
                    "amount" to amount,
                    "sellerName" to cleanSeller,
                    "details" to details.trim().take(2000),
                    "agreementDocBase64" to agreementDocBase64,
                    "agreementDocName" to agreementDocName.trim().take(120),
                    "ownerPhotoBase64" to ownerPhotoBase64,
                    "extraDocBase64" to extraDocBase64,
                    "extraDocName" to extraDocName.trim().take(120),
                    "dateMillis" to dateMillis.coerceAtLeast(1L),
                    "archived" to false,
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(ref, payload)

                // Automatically record linked investment expense transaction so Total Expense & Current Fund stay exact!
                val txRef = db.collection("transactions").document()
                batch.set(
                    txRef,
                    mapOf(
                        "type" to "expense",
                        "category" to "বিনিয়োগ ব্যয়",
                        "title" to cleanTitle,
                        "amount" to amount,
                        "dateMillis" to dateMillis.coerceAtLeast(1L),
                        "paymentKind" to "investment",
                        "investmentId" to ref.id,
                        "archived" to false,
                        "createdBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    ref,
                    mapOf(
                        "investmentType" to safeType,
                        "title" to cleanTitle,
                        "amount" to amount,
                        "sellerName" to cleanSeller,
                        "details" to details.trim().take(2000),
                        "agreementDocBase64" to agreementDocBase64,
                        "agreementDocName" to agreementDocName.trim().take(120),
                        "ownerPhotoBase64" to ownerPhotoBase64,
                        "extraDocBase64" to extraDocBase64,
                        "extraDocName" to extraDocName.trim().take(120),
                        "dateMillis" to dateMillis.coerceAtLeast(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                // Keep linked investment transaction(s) in sync with edited title, amount & date
                val linkedTxs = db.collection("transactions")
                    .whereEqualTo("investmentId", ref.id)
                    .get().await()
                linkedTxs.documents.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "type" to "expense",
                            "category" to "বিনিয়োগ ব্যয়",
                            "title" to cleanTitle,
                            "amount" to amount,
                            "dateMillis" to dateMillis.coerceAtLeast(1L),
                            "paymentKind" to "investment",
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setInvestmentArchived(investmentId: String, archived: Boolean): Result<Unit> = runCatching {
        db.collection(COL_INVESTMENTS).document(investmentId).update(
            mapOf(
                "archived" to archived,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        // Sync linked investment transactions too so fund balance stays accurate on soft-delete / undo!
        val linkedTxs = db.collection("transactions")
            .whereEqualTo("investmentId", investmentId)
            .get().await()
        if (!linkedTxs.isEmpty) {
            val batch = db.batch()
            linkedTxs.documents.forEach { doc ->
                batch.update(
                    doc.reference,
                    mapOf("archived" to archived, "updatedAt" to FieldValue.serverTimestamp())
                )
            }
            batch.commit().await()
        }
        Unit
    }

    // --- 3. Proposed Investments (separate collection from completed investments) ---
    fun observeProposedInvestments(): Flow<List<ProposedInvestment>> = flow {
        emitAll(
            db.collection(COL_PROPOSED_INVESTMENTS)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(
                            ProposedInvestment::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.copy(id = doc.id)
                    }.filter { !it.archived }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .retryTransient()
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    suspend fun saveProposedInvestment(
        existing: ProposedInvestment?,
        location: String,
        investmentType: String,
        proposedAmount: Long,
        proposerName: String,
        durationYears: Long,
        expectedProfit: String,
        details: String,
        benefits: String,
        risks: String,
        imageBase64: String,
        docBase64: String,
        docName: String,
        status: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val adminUid = requireUserId()
            require(location.trim().length >= 2) { "বিনিয়োগের স্থান লিখুন।" }
            require(proposedAmount in 1L..1_000_000_000L) { "সঠিক প্রস্তাবিত টাকার পরিমাণ দিন।" }
            require(proposerName.trim().isNotEmpty()) { "প্রস্তাবকারীর নাম লিখুন।" }
            val safeType = if (investmentType in InvestmentTypes.all) investmentType else InvestmentTypes.OTHER
            val safeStatus = if (status in setOf("proposed", "under_review", "approved", "rejected")) status else "proposed"

            val ref = if (existing == null || existing.id.isBlank()) {
                db.collection(COL_PROPOSED_INVESTMENTS).document()
            } else {
                db.collection(COL_PROPOSED_INVESTMENTS).document(existing.id)
            }

            val cleanImg = imageBase64.trim()
            val cleanDoc = docBase64.trim()
            require(cleanImg.length <= 950_000) { "ছবিটি ১ এমবি-এর বেশি বড়, অনুগ্রহ করে ছোট ছবি নির্বাচন করুন।" }
            require(cleanDoc.length <= 950_000) { "ডকুমেন্টটি ১ এমবি-এর বেশি বড়, অনুগ্রহ করে ছোট ফাইল নির্বাচন করুন।" }
            require(cleanImg.length + cleanDoc.length <= 980_000) {
                "ছবি ও ডকুমেন্ট মিলিয়ে মোট আকার ১ এমবি-এর বেশি হয়ে গেছে। ছোট ছবি ব্যবহার করুন।"
            }

            if (existing == null || existing.id.isBlank()) {
                ref.set(
                    mapOf(
                        "location" to location.trim().take(160),
                        "investmentType" to safeType,
                        "proposedAmount" to proposedAmount,
                        "proposerName" to proposerName.trim().take(100),
                        "durationYears" to durationYears.coerceIn(1L, 50L),
                        "expectedProfit" to expectedProfit.trim().take(120),
                        "details" to details.trim().take(2000),
                        "benefits" to benefits.trim().take(1000),
                        "risks" to risks.trim().take(1000),
                        "imageBase64" to cleanImg,
                        "docBase64" to cleanDoc,
                        "docName" to docName.trim().take(120),
                        "status" to safeStatus,
                        "archived" to false,
                        "createdBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "location" to location.trim().take(160),
                        "investmentType" to safeType,
                        "proposedAmount" to proposedAmount,
                        "proposerName" to proposerName.trim().take(100),
                        "durationYears" to durationYears.coerceIn(1L, 50L),
                        "expectedProfit" to expectedProfit.trim().take(120),
                        "details" to details.trim().take(2000),
                        "benefits" to benefits.trim().take(1000),
                        "risks" to risks.trim().take(1000),
                        "imageBase64" to cleanImg,
                        "docBase64" to cleanDoc,
                        "docName" to docName.trim().take(120),
                        "status" to safeStatus,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun setProposedInvestmentArchived(proposalId: String, archived: Boolean): Result<Unit> = runCatching {
        db.collection(COL_PROPOSED_INVESTMENTS).document(proposalId).update(
            mapOf("archived" to archived, "updatedAt" to FieldValue.serverTimestamp())
        ).await()
        Unit
    }

    // --- 4. Automatic Tamper-Proof Ranking Board (Loans NEVER enter!) ---
    fun observeRankBoard(): Flow<List<RankBoardEntry>> = flow {
        emitAll(
            db.collection(COL_RANK_BOARD)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { doc ->
                        doc.toObject(
                            RankBoardEntry::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )?.copy(id = doc.id)
                    }
                }
                .retryTransient()
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    emit(emptyList())
                }
        )
    }

    suspend fun recordRankEntryIfEligible(
        submissionId: String,
        memberId: String,
        memberCode: String,
        memberName: String,
        photoBase64: String,
        paymentKind: String,
        amount: Long,
        submittedAtMillis: Long,
        transactionId: String
    ): Result<Unit> = runCatching {
        // Loans to society NEVER enter ranking!
        if (paymentKind !in setOf("monthly", "advance")) return@runCatching
        if (memberId.isBlank() || transactionId.isBlank() || amount <= 0L) return@runCatching
        val bdTz = TimeZone.getTimeZone("Asia/Dhaka")
        val cal = Calendar.getInstance(bdTz).apply { timeInMillis = submittedAtMillis }
        val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).apply { timeZone = bdTz }
            .format(Date(submittedAtMillis))
        db.collection(COL_RANK_BOARD).document(submissionId).set(
            mapOf(
                "submissionId" to submissionId,
                "memberId" to memberId,
                "memberCode" to memberCode.take(30),
                "memberName" to memberName.trim().take(80),
                "photoBase64" to photoBase64.take(140_000),
                "monthKey" to monthKey,
                "year" to cal.get(Calendar.YEAR).toLong(),
                "paymentKind" to paymentKind,
                "amount" to amount,
                "submittedAtMillis" to submittedAtMillis,
                "transactionId" to transactionId.trim().take(80),
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }

    suspend fun updateRankEntryStatus(submissionId: String, newStatus: String): Result<Unit> = runCatching {
        if (newStatus !in setOf("pending", "approved", "rejected")) return@runCatching
        val ref = db.collection(COL_RANK_BOARD).document(submissionId)
        val snap = ref.get().await()
        if (snap.exists()) {
            ref.update("status", newStatus).await()
        }
    }

    // --- 5. Soft Delete / Undo Archive helpers for Members & Transactions ---
    suspend fun setMemberArchived(memberId: String, archived: Boolean): Result<Unit> = runCatching {
        val batch = db.batch()
        batch.update(
            db.collection("members").document(memberId),
            mapOf("archived" to archived, "updatedAt" to FieldValue.serverTimestamp())
        )
        val pubSnap = db.collection(COL_PUBLIC_MEMBERS).document(memberId).get().await()
        if (pubSnap.exists()) {
            batch.update(
                db.collection(COL_PUBLIC_MEMBERS).document(memberId),
                mapOf("archived" to archived, "updatedAt" to FieldValue.serverTimestamp())
            )
        }
        batch.commit().await()
        Unit
    }

    suspend fun setTransactionArchived(tx: LedgerTransaction, archived: Boolean): Result<Unit> = runCatching {
        val batch = db.batch()
        batch.update(
            db.collection("transactions").document(tx.id),
            mapOf("archived" to archived, "updatedAt" to FieldValue.serverTimestamp())
        )
        val savingsAmount = tx.savingsOnlyAmount
        if (tx.incomeType && tx.memberId.isNotBlank() && !tx.loanType && !tx.lateFineType && savingsAmount > 0L) {
            val delta = if (archived) -savingsAmount else savingsAmount
            val memberRef = db.collection("members").document(tx.memberId)
            val memberSnap = memberRef.get().await()
            if (memberSnap.exists()) {
                val safeMemberTotal = ((memberSnap.getLong("totalDeposited") ?: 0L) + delta).coerceAtLeast(0L)
                batch.update(
                    memberRef,
                    mapOf(
                        "totalDeposited" to safeMemberTotal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val pubRef = db.collection(COL_PUBLIC_MEMBERS).document(tx.memberId)
            val pubSnap = pubRef.get().await()
            if (pubSnap.exists()) {
                val safeTotal = ((pubSnap.getLong("totalDeposited") ?: 0L) + delta).coerceAtLeast(0L)
                batch.update(
                    pubRef,
                    mapOf(
                        "totalDeposited" to safeTotal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        }
        batch.commit().await()
        Unit
    }

    suspend fun recordLoanReturn(loanTx: LedgerTransaction, returnAmount: Long): Result<Unit> = runCatching {
        val adminUid = requireUserId()
        require(returnAmount > 0L) { "সঠিক ফেরতের পরিমাণ দিন।" }
        val newReturned = (loanTx.returnedAmount + returnAmount).coerceAtMost(loanTx.amount)
        val batch = db.batch()
        batch.update(
            db.collection("transactions").document(loanTx.id),
            mapOf(
                "returnedAmount" to newReturned,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        val retRef = db.collection("transactions").document()
        batch.set(
            retRef,
            mapOf(
                "type" to "expense",
                "category" to "ধার পরিশোধ",
                "title" to "ধার ফেরত: ${loanTx.memberName.ifBlank { loanTx.title }}".take(120),
                "amount" to returnAmount,
                "dateMillis" to System.currentTimeMillis(),
                "memberId" to loanTx.memberId,
                "memberName" to loanTx.memberName,
                "memberEmail" to loanTx.memberEmail,
                "paymentKind" to "loan_return",
                "isReturnable" to false,
                "archived" to false,
                "createdBy" to adminUid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Unit
    }

    // --- 6. Scheduled Poll & Mandatory Non-Voter Reminder ---
    suspend fun updatePollSchedule(
        pollId: String,
        startAtMillis: Long,
        endAtMillis: Long
    ): Result<Unit> = runCatching {
        db.collection("polls").document(pollId).update(
            mapOf(
                "startAtMillis" to startAtMillis,
                "endAtMillis" to endAtMillis,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }

    suspend fun triggerPollReminder(pollId: String): Result<Unit> = runCatching {
        db.collection("polls").document(pollId).update(
            mapOf(
                "lastReminderAtMillis" to System.currentTimeMillis(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        Unit
    }

    // --- 7. Member Self Change Password (verifies current PBKDF2 hash before updating!) ---
    suspend fun changeOwnPassword(
        uid: String,
        currentPassword: String,
        newPassword: String
    ): Result<Unit> = withContext(Dispatchers.Default) {
        try {
            require(newPassword.length >= 8) { "নতুন পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের হতে হবে।" }
            val reqRef = db.collection("login_requests").document(uid)
            val snap = reqRef.get().await()
            val req = snap.toObject(LoginRequest::class.java)
                ?: return@withContext Result.failure(IllegalStateException("অ্যাকাউন্ট তথ্য পাওয়া যায়নি।"))

            val verified = PasswordHasher.verify(
                password = currentPassword,
                saltBase64 = req.passwordSalt,
                expectedHashBase64 = req.passwordHash,
                iterations = req.hashIterations.toInt().coerceAtLeast(10_000)
            )
            if (!verified) {
                return@withContext Result.failure(IllegalArgumentException("বর্তমান পাসওয়ার্ড সঠিক নয়।"))
            }

            val hashed = PasswordHasher.hash(newPassword)
            reqRef.update(
                mapOf(
                    "passwordSalt" to hashed.saltBase64,
                    "passwordHash" to hashed.hashBase64,
                    "hashIterations" to hashed.iterations.toLong(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            // Append immutable audit event
            db.collection("auth_audit_logs").document().set(
                mapOf(
                    "action" to AuthAuditActions.PASSWORD_CHANGED,
                    "actorUid" to uid,
                    "actorEmail" to req.googleEmail,
                    "targetUid" to uid,
                    "targetName" to req.memberName,
                    "identifier" to req.email.ifBlank { req.phone },
                    "note" to "Password changed by member",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    // --- 8. Member / Admin Profile Picture Update ONLY (photoBase64 + updatedAt) ---
    suspend fun updateOwnProfilePhoto(
        memberId: String,
        photoBase64: String
    ): Result<Unit> = try {
        requireUserId()
        require(memberId.isNotBlank()) { "সদস্যের তথ্য পাওয়া যায়নি।" }
        val cleanPhoto = photoBase64.trim()
        require(cleanPhoto.isNotBlank()) { "একটি বৈধ ছবি নির্বাচন করুন।" }
        require(cleanPhoto.length <= 140_000) { "ছবিটি অনেক বড়, অনুগ্রহ করে আবার ক্রপ করে চেষ্টা করুন।" }
        val memberRef = db.collection("members").document(memberId)
        memberRef.update(
            mapOf(
                "photoBase64" to cleanPhoto,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        ).await()
        // Sync sanitized public directory photo if the doc exists (best-effort)
        runCatching {
            val pubRef = db.collection(COL_PUBLIC_MEMBERS).document(memberId)
            val snap = pubRef.get().await()
            if (snap.exists()) {
                pubRef.update(
                    mapOf(
                        "photoBase64" to cleanPhoto,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
        }.onFailure { pubErr ->
            Log.w("SomitiExtRepo", "public_members photo sync warning for $memberId", pubErr)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        val fsErr = e.findFirestoreError()
        val friendly = when (fsErr?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                IllegalStateException("ছবি পরিবর্তনের অনুমতি নেই। অনুগ্রহ করে অ্যাডমিনের সাথে যোগাযোগ করুন।", e)
            FirebaseFirestoreException.Code.NOT_FOUND ->
                IllegalStateException("সদস্য প্রোফাইল সার্ভারে পাওয়া যায়নি।", e)
            FirebaseFirestoreException.Code.UNAVAILABLE ->
                IllegalStateException("ইন্টারনেট সংযোগ পাওয়া যায়নি। আবার চেষ্টা করুন।", e)
            else -> e
        }
        Log.w("SomitiExtRepo", "updateOwnProfilePhoto failed for $memberId", fsErr ?: e)
        Result.failure(friendly)
    }

    private companion object {
        const val COL_PUBLIC_MEMBERS = "public_members"
        const val COL_INVESTMENTS = "investments"
        const val COL_PROPOSED_INVESTMENTS = "proposed_investments"
        const val COL_RANK_BOARD = "rank_board"
    }
}

package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

private const val BOOTSTRAPPED_ADMIN_EMAIL = "mdashik904626@gmail.com"
private const val COLLECTION_ADMINS = "admins"
private const val COLLECTION_AUTHORIZED_EMAILS = "authorized_emails"
private const val COLLECTION_MEMBERS = "members"
private const val COLLECTION_TRANSACTIONS = "transactions"
private const val COLLECTION_POLLS = "polls"
private const val COLLECTION_VOTES = "votes"
private const val COLLECTION_SETTINGS = "settings"
private const val DOC_SOCIETY_SETTINGS = "society"

class SomitiRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        FirebaseAuth.getInstance()
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("লগইন করা ছাড়া তথ্য সংরক্ষণ করা যাবে না।")

    private fun normalizedEmail(raw: String): String = raw.trim().lowercase()

    private fun isEmailValid(email: String): Boolean =
        email.length in 5..128 &&
            Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$").matches(email)

    // --- Role Resolution ---
    suspend fun resolveUserRole(uid: String, email: String?, emailVerified: Boolean): UserRole {
        val cleanEmail = normalizedEmail(email.orEmpty())
        if (uid.isBlank()) return UserRole.PENDING

        if (emailVerified && cleanEmail == BOOTSTRAPPED_ADMIN_EMAIL) {
            return UserRole.ADMIN
        }

        // Check /admins/{uid}
        try {
            val adminDoc = db.collection(COLLECTION_ADMINS).document(uid).get().await()
            if (adminDoc.exists()) return UserRole.ADMIN
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "$COLLECTION_ADMINS/$uid")
        }

        // Check /authorized_emails/{email}
        if (emailVerified && isEmailValid(cleanEmail)) {
            try {
                val authEmailDoc = db.collection(COLLECTION_AUTHORIZED_EMAILS)
                    .document(cleanEmail).get().await()
                if (authEmailDoc.exists() && authEmailDoc.getBoolean("active") == true) {
                    return UserRole.MEMBER
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.GET, "$COLLECTION_AUTHORIZED_EMAILS/$cleanEmail")
            }
        }
        return UserRole.PENDING
    }

    // --- Settings / Logo ---
    fun observeSocietySettings(): Flow<SocietySettings> = flow {
        val path = "$COLLECTION_SETTINGS/$DOC_SOCIETY_SETTINGS"
        emitAll(
            db.collection(COLLECTION_SETTINGS).document(DOC_SOCIETY_SETTINGS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        SocietySettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: SocietySettings()
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser != null) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateSocietySettings(
        societyName: String,
        tagline: String,
        address: String,
        logoBase64: String?
    ): Result<Unit> {
        val path = "$COLLECTION_SETTINGS/$DOC_SOCIETY_SETTINGS"
        return try {
            val uid = requireUserId()
            val cleanName = societyName.trim()
            require(cleanName.length in 2..80) { "সমিতির নাম ২ থেকে ৮০ অক্ষরের মধ্যে হতে হবে।" }
            val cleanTagline = tagline.trim().take(120)
            val cleanAddress = address.trim().take(160)

            val docRef = db.collection(COLLECTION_SETTINGS).document(DOC_SOCIETY_SETTINGS)
            val existing = docRef.get().await()
            val payload = mutableMapOf<String, Any>(
                "societyName" to cleanName,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanTagline.isNotEmpty() || existing.exists()) {
                payload["tagline"] = cleanTagline
            }
            if (cleanAddress.isNotEmpty() || existing.exists()) {
                payload["address"] = cleanAddress
            }
            if (logoBase64 != null) {
                require(logoBase64.length <= 300_000) { "লোগো ফাইলটি অনেক বড়।" }
                payload["logoBase64"] = logoBase64
            }

            if (existing.exists()) {
                docRef.update(payload).await()
            } else {
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Members ---
    fun observeAllMembers(): Flow<List<Member>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_MEMBERS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Member::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.memberCode.ifBlank { it.fullName } }
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, COLLECTION_MEMBERS)
                    }
                    throw error
                }
        )
    }

    fun observeOwnMemberByEmail(email: String): Flow<Member?> = flow {
        val uid = requireUserId()
        val cleanEmail = normalizedEmail(email)
        emitAll(
            db.collection(COLLECTION_MEMBERS)
                .whereEqualTo("email", cleanEmail)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Member::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).firstOrNull()
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, COLLECTION_MEMBERS)
                    }
                    throw error
                }
        )
    }

    suspend fun saveMember(
        existingMember: Member?,
        memberCode: String,
        fullName: String,
        email: String,
        phone: String,
        designation: String,
        monthlyTarget: Long,
        totalDeposited: Long,
        status: String,
        note: String
    ): Result<Unit> {
        var path = COLLECTION_MEMBERS
        return try {
            val uid = requireUserId()
            val cleanCode = memberCode.trim().take(30)
            val cleanName = fullName.trim()
            val cleanEmail = normalizedEmail(email)
            val cleanPhone = phone.trim().take(30)
            val cleanDesignation = designation.trim().ifBlank { "সদস্য" }.take(40)
            val cleanStatus = if (status == "inactive") "inactive" else "active"
            val cleanNote = note.trim().take(300)

            require(cleanCode.isNotEmpty()) { "সদস্য কোড দিন।" }
            require(cleanName.length in 2..80) { "নাম ২ থেকে ৮০ অক্ষরের মধ্যে দিন।" }
            require(isEmailValid(cleanEmail)) { "সঠিক Google ইমেইল ঠিকানা দিন।" }
            require(monthlyTarget in 0..10_000_000) { "সঠিক মাসিক চাঁদার পরিমাণ দিন।" }
            require(totalDeposited in 0..1_000_000_000) { "সঠিক জমার পরিমাণ দিন।" }

            val batch = db.batch()
            val isCreate = existingMember == null || existingMember.id.isBlank()
            val memberRef = if (isCreate) {
                db.collection(COLLECTION_MEMBERS).document()
            } else {
                db.collection(COLLECTION_MEMBERS).document(existingMember.id)
            }
            path = memberRef.path

            if (isCreate) {
                val payload = mutableMapOf<String, Any>(
                    "memberCode" to cleanCode,
                    "fullName" to cleanName,
                    "email" to cleanEmail,
                    "designation" to cleanDesignation,
                    "monthlyTarget" to monthlyTarget,
                    "totalDeposited" to totalDeposited,
                    "status" to cleanStatus,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanPhone.isNotEmpty()) payload["phone"] = cleanPhone
                if (cleanNote.isNotEmpty()) payload["note"] = cleanNote
                batch.set(memberRef, payload)
            } else {
                val payload = mapOf<String, Any>(
                    "memberCode" to cleanCode,
                    "fullName" to cleanName,
                    "email" to cleanEmail,
                    "phone" to cleanPhone,
                    "designation" to cleanDesignation,
                    "monthlyTarget" to monthlyTarget,
                    "totalDeposited" to totalDeposited,
                    "status" to cleanStatus,
                    "note" to cleanNote,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.update(memberRef, payload)

                val oldEmail = normalizedEmail(existingMember.email)
                if (oldEmail.isNotEmpty() && oldEmail != cleanEmail && isEmailValid(oldEmail)) {
                    batch.delete(db.collection(COLLECTION_AUTHORIZED_EMAILS).document(oldEmail))
                }
            }

            // Keep /authorized_emails synced atomically
            val authEmailRef = db.collection(COLLECTION_AUTHORIZED_EMAILS).document(cleanEmail)
            if (cleanStatus == "active") {
                val existingAuth = authEmailRef.get().await()
                if (existingAuth.exists()) {
                    batch.update(
                        authEmailRef,
                        mapOf(
                            "memberId" to memberRef.id,
                            "active" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                } else {
                    batch.set(
                        authEmailRef,
                        mapOf(
                            "email" to cleanEmail,
                            "memberId" to memberRef.id,
                            "active" to true,
                            "addedBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else {
                batch.delete(authEmailRef)
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteMember(member: Member): Result<Unit> {
        val path = "$COLLECTION_MEMBERS/${member.id}"
        return try {
            requireUserId()
            require(member.id.isNotBlank()) { "সদস্য আইডি পাওয়া যায়নি।" }
            val batch = db.batch()
            batch.delete(db.collection(COLLECTION_MEMBERS).document(member.id))
            val cleanEmail = normalizedEmail(member.email)
            if (isEmailValid(cleanEmail)) {
                batch.delete(db.collection(COLLECTION_AUTHORIZED_EMAILS).document(cleanEmail))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Transactions (Income / Expense / Member Deposits) ---
    fun observeTransactions(): Flow<List<LedgerTransaction>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_TRANSACTIONS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LedgerTransaction::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<LedgerTransaction> { it.dateMillis }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, COLLECTION_TRANSACTIONS)
                    }
                    throw error
                }
        )
    }

    suspend fun saveTransaction(
        existingTx: LedgerTransaction?,
        type: String,
        category: String,
        title: String,
        amount: Long,
        dateMillis: Long,
        linkedMember: Member?
    ): Result<Unit> {
        var path = COLLECTION_TRANSACTIONS
        return try {
            val uid = requireUserId()
            val cleanType = if (type == "expense") "expense" else "income"
            val cleanCategory = category.trim()
            val cleanTitle = title.trim()

            require(cleanCategory.length in 1..60) { "খাতের নাম নির্বাচন করুন বা লিখুন।" }
            require(cleanTitle.length in 1..120) { "বিবরণ ১ থেকে ১২০ অক্ষরের মধ্যে দিন।" }
            require(amount in 1..1_000_000_000) { "টাকার পরিমাণ ০-এর বেশি হতে হবে।" }
            require(dateMillis > 0L) { "সঠিক তারিখ নির্বাচন করুন।" }

            val batch = db.batch()
            val isCreate = existingTx == null || existingTx.id.isBlank()
            val txRef = if (isCreate) {
                db.collection(COLLECTION_TRANSACTIONS).document()
            } else {
                db.collection(COLLECTION_TRANSACTIONS).document(existingTx.id)
            }
            path = txRef.path

            val memberId = if (cleanType == "income") linkedMember?.id.orEmpty() else ""
            val memberName = if (cleanType == "income") linkedMember?.fullName.orEmpty() else ""
            val memberEmail = if (cleanType == "income") normalizedEmail(linkedMember?.email.orEmpty()) else ""

            if (isCreate) {
                val payload = mutableMapOf<String, Any>(
                    "type" to cleanType,
                    "category" to cleanCategory,
                    "title" to cleanTitle,
                    "amount" to amount,
                    "dateMillis" to dateMillis,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (memberId.isNotEmpty()) {
                    payload["memberId"] = memberId
                    payload["memberName"] = memberName
                    payload["memberEmail"] = memberEmail
                }
                batch.set(txRef, payload)

                if (memberId.isNotEmpty()) {
                    val mRef = db.collection(COLLECTION_MEMBERS).document(memberId)
                    batch.update(
                        mRef,
                        mapOf(
                            "totalDeposited" to FieldValue.increment(amount),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            } else {
                val payload = mapOf<String, Any>(
                    "type" to cleanType,
                    "category" to cleanCategory,
                    "title" to cleanTitle,
                    "amount" to amount,
                    "dateMillis" to dateMillis,
                    "memberId" to memberId,
                    "memberName" to memberName,
                    "memberEmail" to memberEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.update(txRef, payload)

                // Reconcile member deposit totals cleanly if linked member or amount changed
                val oldMemberId = if (existingTx.type == "income") existingTx.memberId else ""
                val oldAmount = if (oldMemberId.isNotEmpty()) existingTx.amount else 0L
                val newAmount = if (memberId.isNotEmpty()) amount else 0L

                if (oldMemberId == memberId && memberId.isNotEmpty()) {
                    val delta = newAmount - oldAmount
                    if (delta != 0L) {
                        val existingMemberSnap = db.collection(COLLECTION_MEMBERS).document(memberId).get().await()
                        val currentTotal = existingMemberSnap.getLong("totalDeposited") ?: 0L
                        val safeTotal = (currentTotal + delta).coerceAtLeast(0L)
                        batch.update(
                            db.collection(COLLECTION_MEMBERS).document(memberId),
                            mapOf(
                                "totalDeposited" to safeTotal,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                } else {
                    if (oldMemberId.isNotEmpty() && oldAmount > 0L) {
                        val oldSnap = db.collection(COLLECTION_MEMBERS).document(oldMemberId).get().await()
                        if (oldSnap.exists()) {
                            val safeOld = ((oldSnap.getLong("totalDeposited") ?: 0L) - oldAmount).coerceAtLeast(0L)
                            batch.update(
                                db.collection(COLLECTION_MEMBERS).document(oldMemberId),
                                mapOf(
                                    "totalDeposited" to safeOld,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                    if (memberId.isNotEmpty() && newAmount > 0L) {
                        batch.update(
                            db.collection(COLLECTION_MEMBERS).document(memberId),
                            mapOf(
                                "totalDeposited" to FieldValue.increment(newAmount),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTransaction(tx: LedgerTransaction): Result<Unit> {
        val path = "$COLLECTION_TRANSACTIONS/${tx.id}"
        return try {
            requireUserId()
            require(tx.id.isNotBlank()) { "লেনদেন আইডি পাওয়া যায়নি।" }
            val batch = db.batch()
            batch.delete(db.collection(COLLECTION_TRANSACTIONS).document(tx.id))
            if (tx.type == "income" && tx.memberId.isNotBlank() && tx.amount > 0L) {
                val memberRef = db.collection(COLLECTION_MEMBERS).document(tx.memberId)
                val memberSnap = memberRef.get().await()
                if (memberSnap.exists()) {
                    val safeTotal = ((memberSnap.getLong("totalDeposited") ?: 0L) - tx.amount).coerceAtLeast(0L)
                    batch.update(
                        memberRef,
                        mapOf(
                            "totalDeposited" to safeTotal,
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
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Polls & Votes ---
    fun observePolls(): Flow<List<Poll>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_POLLS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Poll::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, COLLECTION_POLLS)
                    }
                    throw error
                }
        )
    }

    fun observePollVotes(pollId: String): Flow<List<PollVote>> = flow {
        val uid = requireUserId()
        val path = "$COLLECTION_POLLS/$pollId/$COLLECTION_VOTES"
        emitAll(
            db.collection(COLLECTION_POLLS).document(pollId).collection(COLLECTION_VOTES)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PollVote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun createPoll(question: String, options: List<String>): Result<Unit> {
        var path = COLLECTION_POLLS
        return try {
            val uid = requireUserId()
            val cleanQuestion = question.trim()
            val cleanOptions = options.map { it.trim() }.filter { it.isNotEmpty() }.take(6)

            require(cleanQuestion.length in 3..200) { "প্রশ্ন ৩ থেকে ২০০ অক্ষরের মধ্যে দিন।" }
            require(cleanOptions.size in 2..6) { "কমপক্ষে ২টি এবং সর্বোচ্চ ৬টি অপশন দিন।" }
            require(cleanOptions.all { it.length <= 80 }) { "প্রতিটি অপশন সর্বোচ্চ ৮০ অক্ষরের হতে হবে।" }

            val docRef = db.collection(COLLECTION_POLLS).document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "question" to cleanQuestion,
                    "options" to cleanOptions,
                    "status" to "active",
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun togglePollStatus(poll: Poll): Result<Unit> {
        val path = "$COLLECTION_POLLS/${poll.id}"
        return try {
            requireUserId()
            val nextStatus = if (poll.activeStatus) "closed" else "active"
            db.collection(COLLECTION_POLLS).document(poll.id).update(
                mapOf(
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePoll(pollId: String): Result<Unit> {
        val path = "$COLLECTION_POLLS/$pollId"
        return try {
            requireUserId()
            db.collection(COLLECTION_POLLS).document(pollId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun castVote(pollId: String, optionIndex: Int, voterName: String): Result<Unit> {
        var path = "$COLLECTION_POLLS/$pollId/$COLLECTION_VOTES"
        return try {
            val uid = requireUserId()
            val cleanVoterName = voterName.trim().ifBlank { "সদস্য" }.take(80)
            require(optionIndex in 0..5) { "বৈধ অপশন নির্বাচন করুন।" }

            val voteRef = db.collection(COLLECTION_POLLS).document(pollId)
                .collection(COLLECTION_VOTES).document(uid)
            path = voteRef.path
            voteRef.set(
                mapOf(
                    "voterUid" to uid,
                    "voterName" to cleanVoterName,
                    "optionIndex" to optionIndex.toLong(),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}

fun Throwable.findFirestoreError(): FirebaseFirestoreException? =
    generateSequence(this) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()

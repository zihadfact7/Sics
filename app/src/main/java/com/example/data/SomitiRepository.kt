package com.example.data

import android.content.Context
import com.example.R
import com.example.security.ContactNormalizer
import com.example.security.PasswordHasher
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

private val BOOTSTRAPPED_ADMIN_EMAILS = setOf(
    "mdashik904626@gmail.com",
    "sinbadmd22@gmail.com"
)
private const val COLLECTION_ADMINS = "admins"
private const val COLLECTION_AUTHORIZED_EMAILS = "authorized_emails"
private const val COLLECTION_MEMBER_PHONES = "member_phones"
private const val COLLECTION_APPROVED_USERS = "approved_users"
private const val COLLECTION_LOGIN_REQUESTS = "login_requests"
private const val COLLECTION_AUDIT_LOGS = "auth_audit_logs"
private const val COLLECTION_MEMBERS = "members"
private const val COLLECTION_TRANSACTIONS = "transactions"
private const val COLLECTION_POLLS = "polls"
private const val COLLECTION_VOTES = "votes"
private const val COLLECTION_SETTINGS = "settings"
private const val DOC_SOCIETY_SETTINGS = "society"
private const val COLLECTION_RULES = "rules"
private const val COLLECTION_CONTACTS = "contacts"
private const val COLLECTION_PAYMENT_METHODS = "payment_methods"
private const val COLLECTION_PAYMENT_SUBMISSIONS = "payment_submissions"
private const val COLLECTION_PUBLIC_MEMBERS = "public_members"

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

    private fun isTransientFirestoreError(error: Throwable): Boolean {
        if (error is CancellationException && error.findFirestoreError() == null) return false
        val fsErr = error.findFirestoreError() ?: return false
        return fsErr.code != FirebaseFirestoreException.Code.PERMISSION_DENIED &&
            fsErr.code != FirebaseFirestoreException.Code.UNAUTHENTICATED
    }

    private fun <T> Flow<T>.retryTransient(maxAttempts: Long = 5L): Flow<T> =
        retryWhen { cause, attempt ->
            if (attempt < maxAttempts && auth.currentUser != null && isTransientFirestoreError(cause)) {
                delay(1500L * (attempt + 1L).coerceAtMost(4L))
                true
            } else {
                false
            }
        }

    private suspend fun syncPublicMemberDepositDelta(
        batch: com.google.firebase.firestore.WriteBatch,
        memberId: String,
        delta: Long
    ) {
        if (memberId.isBlank() || delta == 0L) return
        val pubRef = db.collection(COLLECTION_PUBLIC_MEMBERS).document(memberId)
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

    // --- Role Resolution (Admin vs Admin-Approved Member vs Pending) ---
    suspend fun resolveIsAdmin(uid: String, email: String?, emailVerified: Boolean): Boolean {
        val cleanEmail = normalizedEmail(email.orEmpty())
        if (uid.isBlank()) return false
        if (emailVerified && cleanEmail in BOOTSTRAPPED_ADMIN_EMAILS) return true
        return try {
            val adminDoc = db.collection(COLLECTION_ADMINS).document(uid).get().await()
            adminDoc.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "$COLLECTION_ADMINS/$uid")
            false
        }
    }

    suspend fun resolveUserRole(uid: String, email: String?, emailVerified: Boolean): UserRole {
        if (uid.isBlank()) return UserRole.PENDING
        if (resolveIsAdmin(uid, email, emailVerified)) return UserRole.ADMIN

        // Strict Admin-approval gate: MUST exist in /approved_users/{uid}
        return try {
            val approvedDoc = db.collection(COLLECTION_APPROVED_USERS).document(uid).get().await()
            if (approvedDoc.exists()) UserRole.MEMBER else UserRole.PENDING
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "$COLLECTION_APPROVED_USERS/$uid")
            UserRole.PENDING
        }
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
                .retryTransient()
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

    suspend fun updateFundAdjustments(
        openingDeposit: Long,
        openingExpense: Long,
        fallbackSocietyName: String = "SICS"
    ): Result<Unit> {
        val path = "$COLLECTION_SETTINGS/$DOC_SOCIETY_SETTINGS"
        return try {
            val uid = requireUserId()
            val safeDeposit = openingDeposit.coerceIn(0L, 1_000_000_000L)
            val safeExpense = openingExpense.coerceIn(0L, 1_000_000_000L)
            val docRef = db.collection(COLLECTION_SETTINGS).document(DOC_SOCIETY_SETTINGS)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "openingDeposit" to safeDeposit,
                        "openingExpense" to safeExpense,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val safeName = fallbackSocietyName.trim().ifBlank { "SICS" }.take(80)
                docRef.set(
                    mapOf(
                        "societyName" to safeName,
                        "openingDeposit" to safeDeposit,
                        "openingExpense" to safeExpense,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMonthlySnapshot(
        monthKey: String,
        dayOfMonth: Long,
        collected: Long,
        due: Long,
        expense: Long,
        txCount: Long,
        fallbackSocietyName: String = "SICS"
    ): Result<Unit> {
        val path = "$COLLECTION_SETTINGS/$DOC_SOCIETY_SETTINGS"
        return try {
            val uid = requireUserId()
            val safeKey = monthKey.trim().take(7)
            val safeDay = dayOfMonth.coerceIn(0L, 31L)
            val safeCollected = collected.coerceIn(0L, 1_000_000_000L)
            val safeDue = due.coerceIn(0L, 1_000_000_000L)
            val safeExpense = expense.coerceIn(0L, 1_000_000_000L)
            val safeTxCount = txCount.coerceIn(0L, 1_000_000L)
            val docRef = db.collection(COLLECTION_SETTINGS).document(DOC_SOCIETY_SETTINGS)
            val existing = docRef.get().await()
            val fields = mapOf(
                "monthlySnapshotKey" to safeKey,
                "monthlySnapshotDay" to safeDay,
                "monthlySnapshotCollected" to safeCollected,
                "monthlySnapshotDue" to safeDue,
                "monthlySnapshotExpense" to safeExpense,
                "monthlySnapshotTxCount" to safeTxCount,
                "updatedBy" to uid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (existing.exists()) {
                docRef.update(fields).await()
            } else {
                val safeName = fallbackSocietyName.trim().ifBlank { "SICS" }.take(80)
                docRef.set(fields + mapOf("societyName" to safeName)).await()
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
                    ).filter { !it.archived }
                        .sortedBy { it.memberCode.ifBlank { it.fullName } }
                }
                .retryTransient()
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

    fun observeOwnMemberByUid(uid: String): Flow<Member?> = flow {
        val authedUid = requireUserId()
        emitAll(
            db.collection(COLLECTION_MEMBERS)
                .whereEqualTo("linkedUid", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        Member::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).firstOrNull { !it.archived }
                }
                .retryTransient()
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == authedUid) {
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
                    ).firstOrNull { !it.archived }
                }
                .retryTransient()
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
        shareCount: Long,
        totalDeposited: Long,
        nidOrBirthReg: String,
        idDocImageBase64: String,
        photoBase64: String,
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
            val cleanPhoneKey = ContactNormalizer.normalizePhoneKey(cleanPhone)
            val cleanDesignation = designation.trim().ifBlank { "সদস্য" }.take(40)
            val cleanShares = shareCount.coerceIn(1L, 500L)
            val computedMonthlyTarget = cleanShares * SHARE_UNIT_PRICE
            val cleanNid = nidOrBirthReg.trim().take(40)
            val cleanIdDoc = idDocImageBase64.take(280_000)
            val cleanPhoto = photoBase64.take(140_000)
            val cleanStatus = if (status == "inactive") "inactive" else "active"
            val cleanNote = note.trim().take(300)

            require(cleanCode.isNotEmpty()) { "সদস্য কোড দিন।" }
            require(cleanName.length in 2..80) { "নাম ২ থেকে ৮০ অক্ষরের মধ্যে দিন।" }
            require(cleanEmail.isNotEmpty() || cleanPhoneKey.isNotEmpty()) {
                "Gmail অথবা মোবাইল নম্বর — অন্তত একটি অবশ্যই দিতে হবে।"
            }
            if (cleanEmail.isNotEmpty()) {
                require(isEmailValid(cleanEmail)) { "সঠিক Gmail ঠিকানা দিন।" }
            }
            if (cleanPhoneKey.isNotEmpty()) {
                require(ContactNormalizer.isValidPhoneKey(cleanPhoneKey)) {
                    "সঠিক মোবাইল নম্বর দিন (১০–১৫ ডিজিট)।"
                }
            }
            require(cleanShares in 1..500) { "সঠিক শেয়ার সংখ্যা নির্বাচন করুন।" }
            require(totalDeposited in 0..1_000_000_000) { "সঠিক জমার পরিমাণ দিন।" }

            val isCreate = existingMember == null || existingMember.id.isBlank()
            val memberRef = if (isCreate) {
                db.collection(COLLECTION_MEMBERS).document()
            } else {
                db.collection(COLLECTION_MEMBERS).document(existingMember.id)
            }
            path = memberRef.path

            val oldEmail = if (!isCreate) normalizedEmail(existingMember.email) else ""
            val oldPhoneKey = if (!isCreate) {
                existingMember.phoneKey.ifBlank { ContactNormalizer.normalizePhoneKey(existingMember.phone) }
            } else ""

            val authEmailRef = if (cleanEmail.isNotEmpty()) {
                db.collection(COLLECTION_AUTHORIZED_EMAILS).document(cleanEmail)
            } else null
            val phoneRef = if (cleanPhoneKey.isNotEmpty()) {
                db.collection(COLLECTION_MEMBER_PHONES).document(cleanPhoneKey)
            } else null

            // Single parallel round-trip for uniqueness checks + existence (reused in batch below)
            val (existingAuthSnap, existingPhoneSnap) = coroutineScope {
                val authDeferred = async { authEmailRef?.get()?.await() }
                val phoneDeferred = async { phoneRef?.get()?.await() }
                authDeferred.await() to phoneDeferred.await()
            }

            if (existingAuthSnap != null) {
                val ownerMemberId = existingAuthSnap.getString("memberId").orEmpty()
                if (existingAuthSnap.exists() && ownerMemberId.isNotEmpty() && ownerMemberId != memberRef.id) {
                    return Result.failure(
                        IllegalArgumentException("এই Gmail ঠিকানা ইতোমধ্যে অন্য একজন সদস্যের অ্যাকাউন্টে ব্যবহৃত হয়েছে।")
                    )
                }
            }
            if (existingPhoneSnap != null) {
                val ownerMemberId = existingPhoneSnap.getString("memberId").orEmpty()
                if (existingPhoneSnap.exists() && ownerMemberId.isNotEmpty() && ownerMemberId != memberRef.id) {
                    return Result.failure(
                        IllegalArgumentException("এই মোবাইল নম্বর ইতোমধ্যে অন্য একজন সদস্যের অ্যাকাউন্টে ব্যবহৃত হয়েছে।")
                    )
                }
            }

            val batch = db.batch()
            var publicFieldsChanged = isCreate
            if (isCreate) {
                val payload = mutableMapOf<String, Any>(
                    "memberCode" to cleanCode,
                    "fullName" to cleanName,
                    "designation" to cleanDesignation,
                    "shareCount" to cleanShares,
                    "monthlyTarget" to computedMonthlyTarget,
                    "totalDeposited" to totalDeposited,
                    "status" to cleanStatus,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanEmail.isNotEmpty()) payload["email"] = cleanEmail
                if (cleanPhone.isNotEmpty()) {
                    payload["phone"] = cleanPhone
                    payload["phoneKey"] = cleanPhoneKey
                }
                if (cleanNid.isNotEmpty()) payload["nidOrBirthReg"] = cleanNid
                if (cleanIdDoc.isNotEmpty()) payload["idDocImageBase64"] = cleanIdDoc
                if (cleanPhoto.isNotEmpty()) payload["photoBase64"] = cleanPhoto
                if (cleanNote.isNotEmpty()) payload["note"] = cleanNote
                batch.set(memberRef, payload)
            } else {
                // Only send fields that actually changed (avoids re-uploading unchanged 140KB–280KB base64 photos!)
                val payload = mutableMapOf<String, Any>(
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanCode != existingMember.memberCode) {
                    payload["memberCode"] = cleanCode
                    publicFieldsChanged = true
                }
                if (cleanName != existingMember.fullName) {
                    payload["fullName"] = cleanName
                    publicFieldsChanged = true
                }
                if (cleanEmail != existingMember.email) payload["email"] = cleanEmail
                if (cleanPhone != existingMember.phone) {
                    payload["phone"] = cleanPhone
                    if (existingMember.showPhonePublic) publicFieldsChanged = true
                }
                if (cleanPhoneKey != existingMember.phoneKey) payload["phoneKey"] = cleanPhoneKey
                if (cleanDesignation != existingMember.designation) {
                    payload["designation"] = cleanDesignation
                    publicFieldsChanged = true
                }
                if (cleanShares != existingMember.effectiveShareCount) {
                    payload["shareCount"] = cleanShares
                    publicFieldsChanged = true
                }
                if (computedMonthlyTarget != existingMember.monthlyTarget) {
                    payload["monthlyTarget"] = computedMonthlyTarget
                    publicFieldsChanged = true
                }
                if (totalDeposited != existingMember.totalDeposited) {
                    payload["totalDeposited"] = totalDeposited
                    publicFieldsChanged = true
                }
                if (cleanNid != existingMember.nidOrBirthReg) payload["nidOrBirthReg"] = cleanNid
                if (cleanIdDoc != existingMember.idDocImageBase64) payload["idDocImageBase64"] = cleanIdDoc
                if (cleanPhoto != existingMember.photoBase64) {
                    payload["photoBase64"] = cleanPhoto
                    publicFieldsChanged = true
                }
                if (cleanStatus != existingMember.status) {
                    payload["status"] = cleanStatus
                    publicFieldsChanged = true
                }
                if (cleanNote != existingMember.note) payload["note"] = cleanNote

                if (payload.size > 1) {
                    batch.update(memberRef, payload)
                }

                if (oldEmail.isNotEmpty() && oldEmail != cleanEmail && isEmailValid(oldEmail)) {
                    batch.delete(db.collection(COLLECTION_AUTHORIZED_EMAILS).document(oldEmail))
                }
                if (oldPhoneKey.isNotEmpty() && oldPhoneKey != cleanPhoneKey && ContactNormalizer.isValidPhoneKey(oldPhoneKey)) {
                    batch.delete(db.collection(COLLECTION_MEMBER_PHONES).document(oldPhoneKey))
                }
            }

            // Mirror public directory entry atomically in the same batch when created or public fields changed
            if (publicFieldsChanged && cleanName.length >= 2) {
                val publicRef = db.collection(COLLECTION_PUBLIC_MEMBERS).document(memberRef.id)
                val showPhonePublic = existingMember?.showPhonePublic ?: false
                val publicPayload = mapOf(
                    "memberId" to memberRef.id,
                    "memberCode" to cleanCode.ifBlank { "SM-001" }.take(30),
                    "fullName" to cleanName.take(80),
                    "photoBase64" to cleanPhoto,
                    "address" to (existingMember?.address?.trim().orEmpty().take(200)),
                    "publicPhone" to if (showPhonePublic) cleanPhone.take(30) else "",
                    "designation" to cleanDesignation.ifBlank { "সদস্য" }.take(40),
                    "shareCount" to cleanShares,
                    "monthlyTarget" to computedMonthlyTarget.coerceIn(0L, 10_000_000L),
                    "totalDeposited" to totalDeposited.coerceIn(0L, 1_000_000_000L),
                    "status" to cleanStatus,
                    "archived" to (existingMember?.archived ?: false),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(publicRef, publicPayload)
            }

            // Keep /authorized_emails synced atomically (reusing snapshot from parallel check above)
            if (authEmailRef != null && existingAuthSnap != null) {
                val shouldWriteAuth = isCreate ||
                    !existingAuthSnap.exists() ||
                    cleanEmail != oldEmail ||
                    existingAuthSnap.getString("memberId").orEmpty() != memberRef.id ||
                    existingAuthSnap.getBoolean("active") != (cleanStatus == "active")
                if (shouldWriteAuth) {
                    if (existingAuthSnap.exists()) {
                        batch.update(
                            authEmailRef,
                            mapOf(
                                "memberId" to memberRef.id,
                                "active" to (cleanStatus == "active"),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        batch.set(
                            authEmailRef,
                            mapOf(
                                "email" to cleanEmail,
                                "memberId" to memberRef.id,
                                "active" to (cleanStatus == "active"),
                                "addedBy" to uid,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            }

            // Keep /member_phones synced atomically (reusing snapshot from parallel check above)
            if (phoneRef != null && existingPhoneSnap != null) {
                val shouldWritePhone = isCreate ||
                    !existingPhoneSnap.exists() ||
                    cleanPhoneKey != oldPhoneKey ||
                    existingPhoneSnap.getString("memberId").orEmpty() != memberRef.id ||
                    existingPhoneSnap.getBoolean("active") != (cleanStatus == "active")
                if (shouldWritePhone) {
                    if (existingPhoneSnap.exists()) {
                        batch.update(
                            phoneRef,
                            mapOf(
                                "memberId" to memberRef.id,
                                "active" to (cleanStatus == "active"),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        batch.set(
                            phoneRef,
                            mapOf(
                                "phoneKey" to cleanPhoneKey,
                                "memberId" to memberRef.id,
                                "active" to (cleanStatus == "active"),
                                "addedBy" to uid,
                                "createdAt" to FieldValue.serverTimestamp(),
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

    suspend fun deleteMember(member: Member): Result<Unit> {
        val path = "$COLLECTION_MEMBERS/${member.id}"
        return try {
            requireUserId()
            require(member.id.isNotBlank()) { "সদস্য আইডি পাওয়া যায়নি।" }
            val batch = db.batch()
            batch.delete(db.collection(COLLECTION_MEMBERS).document(member.id))
            batch.delete(db.collection(COLLECTION_PUBLIC_MEMBERS).document(member.id))
            val cleanEmail = normalizedEmail(member.email)
            if (isEmailValid(cleanEmail)) {
                batch.delete(db.collection(COLLECTION_AUTHORIZED_EMAILS).document(cleanEmail))
            }
            val cleanPhoneKey = member.phoneKey.ifBlank { ContactNormalizer.normalizePhoneKey(member.phone) }
            if (ContactNormalizer.isValidPhoneKey(cleanPhoneKey)) {
                batch.delete(db.collection(COLLECTION_MEMBER_PHONES).document(cleanPhoneKey))
            }
            if (member.linkedUid.isNotBlank()) {
                batch.delete(db.collection(COLLECTION_APPROVED_USERS).document(member.linkedUid))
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
                    ).filter { !it.archived }
                        .sortedWith(
                            compareByDescending<LedgerTransaction> { it.dateMillis }
                                .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                        )
                }
                .retryTransient()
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
        fineAmount: Long = 0L,
        dateMillis: Long,
        linkedMember: Member?,
        paymentMethod: String = "",
        receivedBy: String = "",
        proofBase64: String = ""
    ): Result<Unit> {
        var path = COLLECTION_TRANSACTIONS
        return try {
            val uid = requireUserId()
            val cleanType = if (type == "expense") "expense" else "income"
            val cleanCategory = category.trim()
            val cleanTitle = title.trim()
            val cleanFine = if (cleanType == "income") fineAmount.coerceAtLeast(0L) else 0L

            require(cleanCategory.length in 1..60) { "খাতের নাম নির্বাচন করুন বা লিখুন।" }
            require(cleanTitle.length in 1..120) { "বিবরণ ১ থেকে ১২০ অক্ষরের মধ্যে দিন।" }
            require(amount in 1..1_000_000_000) { "টাকার পরিমাণ ০-এর বেশি হতে হবে।" }
            require(cleanFine in 0..100_000_000 && cleanFine <= amount) { "জরিমানার পরিমাণ সঠিক নয়।" }
            require(dateMillis > 0L) { "সঠিক তারিখ নির্বাচন করুন।" }

            val batch = db.batch()
            val isCreate = existingTx == null || existingTx.id.isBlank()
            val txRef = if (isCreate) {
                db.collection(COLLECTION_TRANSACTIONS).document()
            } else {
                db.collection(COLLECTION_TRANSACTIONS).document(existingTx.id)
            }
            path = txRef.path

            val isFineCategory = cleanType == "income" && (
                cleanCategory == "জরিমানা আদায়" ||
                    cleanTitle.startsWith("Late Payment Fine", ignoreCase = true)
                )
            val isLinkedInvestment = !isCreate && existingTx.investmentId.isNotBlank()
            val isInvestmentEntry = (cleanType == "expense" || isLinkedInvestment) && (
                isLinkedInvestment ||
                    cleanCategory == "বিনিয়োগ ব্যয়" ||
                    cleanCategory.equals("Investment Expense", ignoreCase = true)
                )
            val safeMethod = if (cleanType == "income" && !isFineCategory &&
                paymentMethod in setOf("", "hand_cash", "bank", "bkash", "nagad")
            ) paymentMethod else ""
            val safeReceivedBy = if (safeMethod == "hand_cash") receivedBy.trim().take(80) else ""
            val safeProofBase64 = if (safeMethod in setOf("bank", "bkash", "nagad")) proofBase64.take(280_000) else ""

            val memberId = if (cleanType == "income" && !isFineCategory) linkedMember?.id.orEmpty() else ""
            val memberName = if (cleanType == "income" && !isFineCategory) linkedMember?.fullName.orEmpty() else ""
            val memberEmail = if (cleanType == "income" && !isFineCategory) normalizedEmail(linkedMember?.email.orEmpty()) else ""

            if (isCreate) {
                if (isFineCategory) {
                    val fineTitle = if (cleanTitle.equals("জরিমানা আদায়", ignoreCase = true) ||
                        cleanTitle.equals("জরিমানা", ignoreCase = true) ||
                        cleanTitle.startsWith("Late Payment Fine", ignoreCase = true)
                    ) {
                        "Late Payment Fine – $amount BDT"
                    } else cleanTitle
                    val payload = mutableMapOf<String, Any>(
                        "type" to "income",
                        "category" to "জরিমানা আদায়",
                        "title" to fineTitle.take(120),
                        "amount" to amount,
                        "dateMillis" to dateMillis,
                        "paymentKind" to "late_fine",
                        "isReturnable" to false,
                        "returnedAmount" to 0L,
                        "archived" to false,
                        "createdBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    // Fine goes DIRECTLY to society fund balance — never added to member savings!
                    batch.set(txRef, payload)
                } else {
                    val netSavings = (amount - cleanFine).coerceAtLeast(0L)
                    if (netSavings > 0L) {
                        val payload = mutableMapOf<String, Any>(
                            "type" to cleanType,
                            "category" to cleanCategory,
                            "title" to cleanTitle,
                            "amount" to netSavings,
                            "dateMillis" to dateMillis,
                            "submittedAtMillis" to dateMillis,
                            "archived" to false,
                            "createdBy" to uid,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                        val createPaymentKind = if (cleanType == "expense") {
                            if (isInvestmentEntry) "investment" else "general"
                        } else {
                            val normCat = normalizeBengaliForMatch(cleanCategory)
                            when {
                                normCat.contains("ধার") || normCat.contains("loan") -> "loan"
                                normCat.contains("অগ্রিম") || normCat.contains("advance") -> "advance"
                                normCat.contains("সঞ্চয") ||
                                    normCat.contains("শেযার") ||
                                    normCat.contains("মাসিক") ||
                                    normCat.contains("কিস্তি") ||
                                    normCat.contains("saving") ||
                                    normCat.contains("share") ||
                                    safeMethod == "hand_cash" -> "monthly"
                                else -> "general"
                            }
                        }
                        payload["paymentKind"] = createPaymentKind
                        if (safeMethod.isNotEmpty()) payload["paymentMethod"] = safeMethod
                        if (safeReceivedBy.isNotEmpty()) payload["receivedBy"] = safeReceivedBy
                        if (safeProofBase64.isNotEmpty()) payload["proofBase64"] = safeProofBase64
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
                                    "totalDeposited" to FieldValue.increment(netSavings),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                            syncPublicMemberDepositDelta(batch, memberId, netSavings)
                        }
                    }

                    // Separate society-fund income transaction for the fine portion!
                    if (cleanFine > 0L) {
                        val fineRef = if (netSavings > 0L) {
                            db.collection(COLLECTION_TRANSACTIONS).document()
                        } else {
                            txRef
                        }
                        batch.set(
                            fineRef,
                            mapOf(
                                "type" to "income",
                                "category" to "জরিমানা আদায়",
                                "title" to "Late Payment Fine – $cleanFine BDT",
                                "amount" to cleanFine,
                                "dateMillis" to dateMillis,
                                "paymentKind" to "late_fine",
                                "isReturnable" to false,
                                "returnedAmount" to 0L,
                                "archived" to false,
                                "createdBy" to uid,
                                "createdAt" to FieldValue.serverTimestamp(),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
            } else {
                val effectiveType = if (isLinkedInvestment) "expense" else cleanType
                val effectivePaymentKind = when {
                    isFineCategory && !isLinkedInvestment -> "late_fine"
                    isLinkedInvestment || isInvestmentEntry -> "investment"
                    effectiveType == "expense" -> "general"
                    existingTx.paymentKind == "investment" || existingTx.paymentKind == "general" -> "monthly"
                    else -> existingTx.paymentKind
                }
                val payload = mapOf<String, Any>(
                    "type" to effectiveType,
                    "category" to if (isLinkedInvestment) "বিনিয়োগ ব্যয়" else cleanCategory,
                    "title" to if (isFineCategory && !isLinkedInvestment) "Late Payment Fine – $amount BDT" else cleanTitle,
                    "amount" to amount,
                    "fineAmount" to (if (isFineCategory || effectiveType == "expense") 0L else cleanFine),
                    "paymentKind" to effectivePaymentKind,
                    "paymentMethod" to (if (effectiveType == "income") safeMethod else ""),
                    "receivedBy" to (if (effectiveType == "income") safeReceivedBy else ""),
                    "proofBase64" to (if (effectiveType == "income") safeProofBase64 else ""),
                    "dateMillis" to dateMillis,
                    "memberId" to (if (effectiveType == "income") memberId else ""),
                    "memberName" to (if (effectiveType == "income") memberName else ""),
                    "memberEmail" to (if (effectiveType == "income") memberEmail else ""),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.update(txRef, payload)

                // Reconcile member deposit totals strictly on savings-only portion (fines excluded!)
                val oldMemberId = if (existingTx.type == "income" && !existingTx.lateFineType && !existingTx.loanType) {
                    existingTx.memberId
                } else ""
                val oldAmount = if (oldMemberId.isNotEmpty()) existingTx.savingsOnlyAmount else 0L
                val newAmount = if (memberId.isNotEmpty() && !isFineCategory) (amount - cleanFine).coerceAtLeast(0L) else 0L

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
                        syncPublicMemberDepositDelta(batch, memberId, delta)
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
                            syncPublicMemberDepositDelta(batch, oldMemberId, -oldAmount)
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
                        syncPublicMemberDepositDelta(batch, memberId, newAmount)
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
            val savingsToSubtract = tx.savingsOnlyAmount
            if (tx.type == "income" && tx.memberId.isNotBlank() && savingsToSubtract > 0L) {
                val memberRef = db.collection(COLLECTION_MEMBERS).document(tx.memberId)
                val memberSnap = memberRef.get().await()
                if (memberSnap.exists()) {
                    val safeTotal = ((memberSnap.getLong("totalDeposited") ?: 0L) - savingsToSubtract).coerceAtLeast(0L)
                    batch.update(
                        memberRef,
                        mapOf(
                            "totalDeposited" to safeTotal,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    syncPublicMemberDepositDelta(batch, tx.memberId, -savingsToSubtract)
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
                .retryTransient()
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

    suspend fun createPoll(
        question: String,
        options: List<String>,
        startAtMillis: Long = 0L,
        endAtMillis: Long = 0L
    ): Result<Unit> {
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
            val payload = mutableMapOf<String, Any>(
                "question" to cleanQuestion,
                "options" to cleanOptions,
                "status" to "active",
                "createdBy" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (startAtMillis > 0L) payload["startAtMillis"] = startAtMillis
            if (endAtMillis > 0L) payload["endAtMillis"] = endAtMillis
            docRef.set(payload).await()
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

    // --- Society Rules & Bylaws ---
    fun observeRules(): Flow<List<SocietyRule>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_RULES)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SocietyRule::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<SocietyRule> { it.orderIndex }.thenBy { it.createdAt ?: Timestamp(0, 0) })
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, COLLECTION_RULES)
                    }
                    throw error
                }
        )
    }

    suspend fun saveRule(
        existingRule: SocietyRule?,
        title: String,
        body: String,
        category: String,
        orderIndex: Long
    ): Result<Unit> {
        var path = COLLECTION_RULES
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            val cleanBody = body.trim()
            val cleanCategory = category.trim().take(40)
            val cleanOrder = orderIndex.coerceIn(0L, 10_000L)

            require(cleanTitle.length in 2..120) { "নিয়মের শিরোনাম ২ থেকে ১২০ অক্ষরের মধ্যে দিন।" }
            require(cleanBody.length in 2..2000) { "নিয়মের বিস্তারিত ২ থেকে ২০০০ অক্ষরের মধ্যে দিন।" }

            val isCreate = existingRule == null || existingRule.id.isBlank()
            val docRef = if (isCreate) {
                db.collection(COLLECTION_RULES).document()
            } else {
                db.collection(COLLECTION_RULES).document(existingRule.id)
            }
            path = docRef.path

            if (isCreate) {
                val payload = mutableMapOf<String, Any>(
                    "title" to cleanTitle,
                    "body" to cleanBody,
                    "orderIndex" to cleanOrder,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanCategory.isNotEmpty()) payload["category"] = cleanCategory
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "body" to cleanBody,
                        "category" to cleanCategory,
                        "orderIndex" to cleanOrder,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRule(ruleId: String): Result<Unit> {
        val path = "$COLLECTION_RULES/$ruleId"
        return try {
            requireUserId()
            require(ruleId.isNotBlank()) { "নিয়ম আইডি পাওয়া যায়নি।" }
            db.collection(COLLECTION_RULES).document(ruleId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Login Request, Admin Approval Gate, Password Reset & Immutable Audit Logs ---

    fun observeOwnApprovalStatus(uid: String): Flow<Boolean> = flow {
        requireUserId()
        val path = "$COLLECTION_APPROVED_USERS/$uid"
        emitAll(
            db.collection(COLLECTION_APPROVED_USERS).document(uid)
                .snapshots()
                .map { it.exists() }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    emit(false)
                }
        )
    }

    fun observeOwnApprovedMemberId(uid: String): Flow<String> = flow {
        requireUserId()
        val path = "$COLLECTION_APPROVED_USERS/$uid"
        emitAll(
            db.collection(COLLECTION_APPROVED_USERS).document(uid)
                .snapshots()
                .map { it.getString("memberId").orEmpty().trim() }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    emit("")
                }
        )
    }

    fun observeOwnMemberById(memberId: String): Flow<Member?> = flow {
        val authedUid = requireUserId()
        val cleanId = memberId.trim()
        if (cleanId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "$COLLECTION_MEMBERS/$cleanId"
        emitAll(
            db.collection(COLLECTION_MEMBERS).document(cleanId)
                .snapshots()
                .map { snapshot ->
                    val m = snapshot.toObject(
                        Member::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                    if (m != null && !m.archived) m else null
                }
                .retryTransient()
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == authedUid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    emit(null)
                }
        )
    }

    fun observeOwnLoginRequest(uid: String): Flow<LoginRequest?> = flow {
        requireUserId()
        val path = "$COLLECTION_LOGIN_REQUESTS/$uid"
        emitAll(
            db.collection(COLLECTION_LOGIN_REQUESTS).document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        LoginRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    emit(null)
                }
        )
    }

    fun observeAllLoginRequests(): Flow<List<LoginRequest>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_LOGIN_REQUESTS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LoginRequest::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<LoginRequest> {
                            when {
                                it.pendingStatus -> 0
                                it.hasPendingReset -> 1
                                it.approvedStatus -> 2
                                else -> 3
                            }
                        }.thenByDescending { it.updatedAt ?: it.requestedAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, COLLECTION_LOGIN_REQUESTS)
                    }
                    throw error
                }
        )
    }

    fun observeAuthAuditLogs(): Flow<List<AuthAuditLog>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_AUDIT_LOGS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AuthAuditLog::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, COLLECTION_AUDIT_LOGS)
                    }
                    throw error
                }
        )
    }

    suspend fun submitLoginRequest(
        isResubmit: Boolean,
        googleEmail: String,
        googleEmailVerified: Boolean,
        memberName: String,
        memberCode: String,
        emailInput: String,
        phoneInput: String,
        password: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "$COLLECTION_LOGIN_REQUESTS/$uid"
        return try {
            val cleanName = memberName.trim()
            val cleanCode = memberCode.trim().take(30)
            val cleanEmail = ContactNormalizer.normalizeEmail(emailInput)
            val cleanPhone = phoneInput.trim().take(30)
            val cleanPhoneKey = ContactNormalizer.normalizePhoneKey(cleanPhone)
            val verifiedGoogleEmail = if (googleEmailVerified) ContactNormalizer.normalizeEmail(googleEmail) else ""

            require(cleanName.length in 2..80) { "আপনার পুরো নাম লিখুন (২–৮০ অক্ষর)।" }
            require(cleanEmail.isNotEmpty() || cleanPhoneKey.isNotEmpty()) {
                "Gmail অথবা মোবাইল নম্বর — অন্তত একটি অবশ্যই দিন।"
            }
            if (cleanEmail.isNotEmpty()) {
                require(ContactNormalizer.isValidEmail(cleanEmail)) { "সঠিক Gmail ঠিকানা দিন।" }
            }
            if (cleanPhoneKey.isNotEmpty()) {
                require(ContactNormalizer.isValidPhoneKey(cleanPhoneKey)) { "সঠিক মোবাইল নম্বর দিন।" }
            }
            val secretForHash = if (password.isBlank()) {
                val randomBytes = ByteArray(24)
                java.security.SecureRandom().nextBytes(randomBytes)
                android.util.Base64.encodeToString(randomBytes, android.util.Base64.NO_WRAP)
            } else {
                require(password.length >= 8) { "পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের হতে হবে।" }
                password
            }

            val hashed = withContext(Dispatchers.Default) { PasswordHasher.hash(secretForHash) }
            val docRef = db.collection(COLLECTION_LOGIN_REQUESTS).document(uid)
            val batch = db.batch()

            if (isResubmit) {
                batch.update(
                    docRef,
                    mapOf(
                        "memberName" to cleanName,
                        "memberCode" to cleanCode,
                        "email" to cleanEmail,
                        "phone" to cleanPhone,
                        "phoneKey" to cleanPhoneKey,
                        "passwordSalt" to hashed.saltBase64,
                        "passwordHash" to hashed.hashBase64,
                        "hashIterations" to hashed.iterations.toLong(),
                        "status" to "pending",
                        "rejectReason" to "",
                        "requestedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                val payload = mutableMapOf<String, Any>(
                    "uid" to uid,
                    "googleEmail" to verifiedGoogleEmail,
                    "memberName" to cleanName,
                    "passwordSalt" to hashed.saltBase64,
                    "passwordHash" to hashed.hashBase64,
                    "hashIterations" to hashed.iterations.toLong(),
                    "status" to "pending",
                    "hasPendingReset" to false,
                    "requestedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanCode.isNotEmpty()) payload["memberCode"] = cleanCode
                if (cleanEmail.isNotEmpty()) payload["email"] = cleanEmail
                if (cleanPhone.isNotEmpty()) {
                    payload["phone"] = cleanPhone
                    payload["phoneKey"] = cleanPhoneKey
                }
                batch.set(docRef, payload)
            }

            val logRef = db.collection(COLLECTION_AUDIT_LOGS).document()
            batch.set(
                logRef,
                buildAuditPayload(
                    action = AuthAuditActions.REQUEST_SUBMITTED,
                    actorUid = uid,
                    actorEmail = verifiedGoogleEmail,
                    targetUid = uid,
                    targetMemberId = cleanCode,
                    targetName = cleanName,
                    identifier = cleanEmail.ifBlank { cleanPhoneKey },
                    note = if (isResubmit) "Resubmitted after rejection" else "New member login request"
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyMemberPasswordAndUnlock(
        request: LoginRequest,
        identifierInput: String,
        password: String
    ): Result<Boolean> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        return try {
            val cleanId = identifierInput.trim()
            val asEmail = ContactNormalizer.normalizeEmail(cleanId)
            val asPhoneKey = ContactNormalizer.normalizePhoneKey(cleanId)

            val emailMatches = request.email.isNotBlank() && asEmail == request.email.lowercase()
            val phoneMatches = request.phoneKey.isNotBlank() && asPhoneKey == request.phoneKey
            val googleMatches = request.googleEmail.isNotBlank() && asEmail == request.googleEmail.lowercase()
            val identifierOk = emailMatches || phoneMatches || googleMatches

            val passwordOk = if (identifierOk && password.isNotEmpty()) {
                withContext(Dispatchers.Default) {
                    PasswordHasher.verify(
                        password = password,
                        saltBase64 = request.passwordSalt,
                        expectedHashBase64 = request.passwordHash,
                        iterations = request.hashIterations.toInt()
                    )
                }
            } else {
                false
            }

            val action = if (passwordOk) AuthAuditActions.LOGIN_SUCCESS else AuthAuditActions.LOGIN_FAILED
            logAuthEvent(
                action = action,
                actorUid = uid,
                actorEmail = request.googleEmail,
                targetUid = uid,
                targetMemberId = request.linkedMemberId.ifBlank { request.memberCode },
                targetName = request.memberName,
                identifier = asEmail.ifBlank { asPhoneKey }.take(128),
                note = if (passwordOk) "Password verified" else "Invalid identifier or password"
            )
            Result.success(passwordOk)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun submitPasswordResetRequest(
        request: LoginRequest,
        identifierInput: String,
        newPassword: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "$COLLECTION_LOGIN_REQUESTS/$uid"
        return try {
            val cleanId = identifierInput.trim()
            val asEmail = ContactNormalizer.normalizeEmail(cleanId)
            val asPhoneKey = ContactNormalizer.normalizePhoneKey(cleanId)
            val identifierOk = (request.email.isNotBlank() && asEmail == request.email.lowercase()) ||
                (request.phoneKey.isNotBlank() && asPhoneKey == request.phoneKey) ||
                (request.googleEmail.isNotBlank() && asEmail == request.googleEmail.lowercase())

            require(identifierOk) { "প্রোফাইলের সাথে যুক্ত সঠিক Gmail বা মোবাইল নম্বর লিখুন।" }
            require(newPassword.length >= 8) { "নতুন পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের হতে হবে।" }

            val hashed = withContext(Dispatchers.Default) { PasswordHasher.hash(newPassword) }
            val batch = db.batch()
            batch.update(
                db.collection(COLLECTION_LOGIN_REQUESTS).document(uid),
                mapOf(
                    "hasPendingReset" to true,
                    "pendingResetSalt" to hashed.saltBase64,
                    "pendingResetHash" to hashed.hashBase64,
                    "pendingResetIterations" to hashed.iterations.toLong(),
                    "resetRequestedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection(COLLECTION_AUDIT_LOGS).document(),
                buildAuditPayload(
                    action = AuthAuditActions.RESET_REQUESTED,
                    actorUid = uid,
                    actorEmail = request.googleEmail,
                    targetUid = uid,
                    targetMemberId = request.linkedMemberId.ifBlank { request.memberCode },
                    targetName = request.memberName,
                    identifier = asEmail.ifBlank { asPhoneKey }.take(128),
                    note = "Password reset requested (awaiting admin approval)"
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun approveLoginRequest(request: LoginRequest, linkedMember: Member?): Result<Unit> {
        val adminUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val adminEmail = normalizedEmail(auth.currentUser?.email.orEmpty())
        val path = "$COLLECTION_LOGIN_REQUESTS/${request.uid}"
        return try {
            val batch = db.batch()
            val reqRef = db.collection(COLLECTION_LOGIN_REQUESTS).document(request.uid)
            val resolvedMemberId = linkedMember?.id ?: request.linkedMemberId

            batch.update(
                reqRef,
                mapOf(
                    "status" to "approved",
                    "rejectReason" to "",
                    "linkedMemberId" to resolvedMemberId,
                    "reviewedBy" to adminUid,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val approvedRef = db.collection(COLLECTION_APPROVED_USERS).document(request.uid)
            val approvedSnap = approvedRef.get().await()
            if (approvedSnap.exists()) {
                batch.update(
                    approvedRef,
                    mapOf(
                        "memberId" to resolvedMemberId,
                        "email" to request.email,
                        "phoneKey" to request.phoneKey,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    approvedRef,
                    mapOf(
                        "uid" to request.uid,
                        "memberId" to resolvedMemberId,
                        "email" to request.email,
                        "phoneKey" to request.phoneKey,
                        "approvedBy" to adminUid,
                        "approvedAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (resolvedMemberId.isNotBlank()) {
                batch.update(
                    db.collection(COLLECTION_MEMBERS).document(resolvedMemberId),
                    mapOf(
                        "linkedUid" to request.uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.set(
                db.collection(COLLECTION_AUDIT_LOGS).document(),
                buildAuditPayload(
                    action = AuthAuditActions.APPROVED,
                    actorUid = adminUid,
                    actorEmail = adminEmail,
                    targetUid = request.uid,
                    targetMemberId = resolvedMemberId,
                    targetName = request.memberName,
                    identifier = request.email.ifBlank { request.phone },
                    note = if (resolvedMemberId.isNotBlank()) "Approved & linked to member" else "Approved"
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectLoginRequest(request: LoginRequest, reason: String): Result<Unit> {
        val adminUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val adminEmail = normalizedEmail(auth.currentUser?.email.orEmpty())
        val path = "$COLLECTION_LOGIN_REQUESTS/${request.uid}"
        return try {
            val cleanReason = reason.trim().take(240)
            val batch = db.batch()
            batch.update(
                db.collection(COLLECTION_LOGIN_REQUESTS).document(request.uid),
                mapOf(
                    "status" to "rejected",
                    "rejectReason" to cleanReason,
                    "reviewedBy" to adminUid,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.delete(db.collection(COLLECTION_APPROVED_USERS).document(request.uid))
            batch.set(
                db.collection(COLLECTION_AUDIT_LOGS).document(),
                buildAuditPayload(
                    action = AuthAuditActions.REJECTED,
                    actorUid = adminUid,
                    actorEmail = adminEmail,
                    targetUid = request.uid,
                    targetMemberId = request.linkedMemberId,
                    targetName = request.memberName,
                    identifier = request.email.ifBlank { request.phone },
                    note = cleanReason.ifBlank { "Rejected by admin" }
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun approvePasswordReset(request: LoginRequest): Result<Unit> {
        val adminUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val adminEmail = normalizedEmail(auth.currentUser?.email.orEmpty())
        val path = "$COLLECTION_LOGIN_REQUESTS/${request.uid}"
        return try {
            require(request.hasPendingReset && request.pendingResetHash.isNotBlank()) {
                "কোনো পেন্ডিং পাসওয়ার্ড রিসেট আবেদন নেই।"
            }
            val batch = db.batch()
            batch.update(
                db.collection(COLLECTION_LOGIN_REQUESTS).document(request.uid),
                mapOf(
                    "passwordSalt" to request.pendingResetSalt,
                    "passwordHash" to request.pendingResetHash,
                    "hashIterations" to request.pendingResetIterations,
                    "hasPendingReset" to false,
                    "pendingResetSalt" to "",
                    "pendingResetHash" to "",
                    "pendingResetIterations" to 0L,
                    "reviewedBy" to adminUid,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection(COLLECTION_AUDIT_LOGS).document(),
                buildAuditPayload(
                    action = AuthAuditActions.RESET_APPROVED,
                    actorUid = adminUid,
                    actorEmail = adminEmail,
                    targetUid = request.uid,
                    targetMemberId = request.linkedMemberId,
                    targetName = request.memberName,
                    identifier = request.email.ifBlank { request.phone },
                    note = "Password reset approved"
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun rejectPasswordReset(request: LoginRequest, reason: String): Result<Unit> {
        val adminUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val adminEmail = normalizedEmail(auth.currentUser?.email.orEmpty())
        val path = "$COLLECTION_LOGIN_REQUESTS/${request.uid}"
        return try {
            val cleanReason = reason.trim().take(240)
            val batch = db.batch()
            batch.update(
                db.collection(COLLECTION_LOGIN_REQUESTS).document(request.uid),
                mapOf(
                    "hasPendingReset" to false,
                    "pendingResetSalt" to "",
                    "pendingResetHash" to "",
                    "pendingResetIterations" to 0L,
                    "reviewedBy" to adminUid,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection(COLLECTION_AUDIT_LOGS).document(),
                buildAuditPayload(
                    action = AuthAuditActions.RESET_REJECTED,
                    actorUid = adminUid,
                    actorEmail = adminEmail,
                    targetUid = request.uid,
                    targetMemberId = request.linkedMemberId,
                    targetName = request.memberName,
                    identifier = request.email.ifBlank { request.phone },
                    note = cleanReason.ifBlank { "Password reset rejected" }
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun revokeApprovedUser(request: LoginRequest): Result<Unit> {
        val adminUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val adminEmail = normalizedEmail(auth.currentUser?.email.orEmpty())
        val path = "$COLLECTION_APPROVED_USERS/${request.uid}"
        return try {
            val batch = db.batch()
            batch.delete(db.collection(COLLECTION_APPROVED_USERS).document(request.uid))
            batch.update(
                db.collection(COLLECTION_LOGIN_REQUESTS).document(request.uid),
                mapOf(
                    "status" to "rejected",
                    "rejectReason" to "অ্যাডমিন কর্তৃক প্রবেশাধিকার বাতিল করা হয়েছে।",
                    "reviewedBy" to adminUid,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                db.collection(COLLECTION_AUDIT_LOGS).document(),
                buildAuditPayload(
                    action = AuthAuditActions.ACCESS_REVOKED,
                    actorUid = adminUid,
                    actorEmail = adminEmail,
                    targetUid = request.uid,
                    targetMemberId = request.linkedMemberId,
                    targetName = request.memberName,
                    identifier = request.email.ifBlank { request.phone },
                    note = "Access revoked by admin"
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun logAuthEvent(
        action: String,
        actorUid: String,
        actorEmail: String = "",
        targetUid: String = "",
        targetMemberId: String = "",
        targetName: String = "",
        identifier: String = "",
        note: String = ""
    ) {
        if (actorUid.isBlank()) return
        try {
            db.collection(COLLECTION_AUDIT_LOGS).document()
                .set(
                    buildAuditPayload(
                        action = action,
                        actorUid = actorUid,
                        actorEmail = actorEmail,
                        targetUid = targetUid,
                        targetMemberId = targetMemberId,
                        targetName = targetName,
                        identifier = identifier,
                        note = note
                    )
                ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Audit failure must never crash auth UI flow
        }
    }

    private fun buildAuditPayload(
        action: String,
        actorUid: String,
        actorEmail: String,
        targetUid: String,
        targetMemberId: String,
        targetName: String,
        identifier: String,
        note: String
    ): Map<String, Any> {
        val map = mutableMapOf<String, Any>(
            "action" to action,
            "actorUid" to actorUid,
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (actorEmail.isNotBlank()) map["actorEmail"] = actorEmail.take(128)
        if (targetUid.isNotBlank()) map["targetUid"] = targetUid.take(128)
        if (targetMemberId.isNotBlank()) map["targetMemberId"] = targetMemberId.take(128)
        if (targetName.isNotBlank()) map["targetName"] = targetName.take(80)
        if (identifier.isNotBlank()) map["identifier"] = identifier.take(128)
        if (note.isNotBlank()) map["note"] = note.take(240)
        return map
    }

    // --- Contacts Directory (Feature #10) ---
    fun observeContacts(): Flow<List<SocietyContact>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_CONTACTS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SocietyContact::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<SocietyContact> { it.orderIndex }.thenBy { it.name })
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, COLLECTION_CONTACTS)
                    }
                    throw error
                }
        )
    }

    suspend fun saveContact(
        existing: SocietyContact?,
        name: String,
        designation: String,
        phone: String,
        whatsappPhone: String,
        orderIndex: Long,
        photoBase64: String = ""
    ): Result<Unit> {
        var path = COLLECTION_CONTACTS
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            val cleanDesig = designation.trim()
            val cleanPhone = phone.trim().take(30)
            val cleanWa = whatsappPhone.trim().take(30)
            val cleanPhoto = photoBase64.trim()
            val cleanOrder = orderIndex.coerceIn(0L, 10_000L)

            require(cleanName.length in 2..80) { "ব্যক্তির নাম ২ থেকে ৮০ অক্ষরের মধ্যে দিন।" }
            require(cleanDesig.length in 1..60) { "পদবি লিখুন।" }
            require(cleanPhone.length in 6..30) { "সঠিক মোবাইল নম্বর দিন।" }
            require(cleanPhoto.length <= 140_000) { "ছবির আকার বেশি বড় হয়ে গেছে। ছোট ছবি নির্বাচন করুন।" }

            val isCreate = existing == null || existing.id.isBlank()
            val docRef = if (isCreate) {
                db.collection(COLLECTION_CONTACTS).document()
            } else {
                db.collection(COLLECTION_CONTACTS).document(existing.id)
            }
            path = docRef.path

            if (isCreate) {
                val payload = mutableMapOf<String, Any>(
                    "name" to cleanName,
                    "designation" to cleanDesig,
                    "phone" to cleanPhone,
                    "orderIndex" to cleanOrder,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanWa.isNotEmpty()) payload["whatsappPhone"] = cleanWa
                if (cleanPhoto.isNotEmpty()) payload["photoBase64"] = cleanPhoto
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "designation" to cleanDesig,
                        "phone" to cleanPhone,
                        "whatsappPhone" to cleanWa,
                        "photoBase64" to cleanPhoto,
                        "orderIndex" to cleanOrder,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteContact(contactId: String): Result<Unit> {
        val path = "$COLLECTION_CONTACTS/$contactId"
        return try {
            requireUserId()
            require(contactId.isNotBlank()) { "আইডি পাওয়া যায়নি।" }
            db.collection(COLLECTION_CONTACTS).document(contactId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Payment Methods (Feature #11A-C) ---
    fun observePaymentMethods(): Flow<List<PaymentMethod>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_PAYMENT_METHODS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PaymentMethod::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(compareBy<PaymentMethod> { it.orderIndex }.thenBy { it.methodType }.thenBy { it.label })
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, COLLECTION_PAYMENT_METHODS)
                    }
                    throw error
                }
        )
    }

    suspend fun savePaymentMethod(
        existing: PaymentMethod?,
        methodType: String,
        label: String,
        accountName: String,
        accountNumber: String,
        branchName: String,
        instruction: String,
        orderIndex: Long
    ): Result<Unit> {
        var path = COLLECTION_PAYMENT_METHODS
        return try {
            val uid = requireUserId()
            val cleanType = methodType.trim().lowercase().let {
                if (it in setOf("bank", "bkash", "nagad", "rocket", "other")) it else "other"
            }
            val cleanLabel = label.trim().take(60)
            val cleanAccName = accountName.trim().take(80)
            val cleanAccNumber = accountNumber.trim().take(60)
            val cleanBranch = branchName.trim().take(80)
            val cleanInstruction = instruction.trim().take(200)
            val cleanOrder = orderIndex.coerceIn(0L, 10_000L)

            require(cleanLabel.isNotEmpty()) { "ব্যাংক বা পেমেন্ট মাধ্যমের নাম দিন।" }
            require(cleanAccNumber.length in 3..60) { "সঠিক অ্যাকাউন্ট বা মোবাইল নম্বর দিন।" }

            val isCreate = existing == null || existing.id.isBlank()
            val docRef = if (isCreate) {
                db.collection(COLLECTION_PAYMENT_METHODS).document()
            } else {
                db.collection(COLLECTION_PAYMENT_METHODS).document(existing.id)
            }
            path = docRef.path

            if (isCreate) {
                val payload = mutableMapOf<String, Any>(
                    "methodType" to cleanType,
                    "label" to cleanLabel,
                    "accountNumber" to cleanAccNumber,
                    "orderIndex" to cleanOrder,
                    "createdBy" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanAccName.isNotEmpty()) payload["accountName"] = cleanAccName
                if (cleanBranch.isNotEmpty()) payload["branchName"] = cleanBranch
                if (cleanInstruction.isNotEmpty()) payload["instruction"] = cleanInstruction
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "methodType" to cleanType,
                        "label" to cleanLabel,
                        "accountName" to cleanAccName,
                        "accountNumber" to cleanAccNumber,
                        "branchName" to cleanBranch,
                        "instruction" to cleanInstruction,
                        "orderIndex" to cleanOrder,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePaymentMethod(methodId: String): Result<Unit> {
        val path = "$COLLECTION_PAYMENT_METHODS/$methodId"
        return try {
            requireUserId()
            require(methodId.isNotBlank()) { "আইডি পাওয়া যায়নি।" }
            db.collection(COLLECTION_PAYMENT_METHODS).document(methodId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- Payment Proof Submissions (Feature #11D) ---
    fun observeAllPaymentSubmissions(): Flow<List<PaymentSubmission>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(COLLECTION_PAYMENT_SUBMISSIONS)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PaymentSubmission::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<PaymentSubmission> { if (it.pendingStatus) 0 else 1 }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, COLLECTION_PAYMENT_SUBMISSIONS)
                    }
                    throw error
                }
        )
    }

    fun observeOwnPaymentSubmissions(uid: String): Flow<List<PaymentSubmission>> = flow {
        val authedUid = requireUserId()
        emitAll(
            db.collection(COLLECTION_PAYMENT_SUBMISSIONS)
                .whereEqualTo("submittedByUid", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PaymentSubmission::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val fsErr = error.findFirestoreError()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == authedUid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, COLLECTION_PAYMENT_SUBMISSIONS)
                    }
                    throw error
                }
        )
    }

    suspend fun submitPaymentProof(
        member: Member?,
        fallbackName: String,
        fallbackEmail: String,
        method: PaymentMethod?,
        customMethodLabel: String,
        paymentKind: String = "monthly",
        amount: Long,
        fineAmount: Long,
        transactionId: String,
        senderNumber: String,
        note: String,
        screenshotBase64: String = ""
    ): Result<Pair<String, Long>> {
        var path = COLLECTION_PAYMENT_SUBMISSIONS
        return try {
            val uid = requireUserId()
            val cleanName = (member?.fullName ?: fallbackName).trim().ifBlank { "সদস্য" }.take(80)
            val cleanLabel = (method?.let { "${it.label} (${it.accountNumber})" } ?: customMethodLabel)
                .trim().take(80)
            val cleanTxId = transactionId.trim().take(80)
            val cleanSender = senderNumber.trim().take(40)
            val cleanNote = note.trim().take(240)
            val cleanScreenshot = screenshotBase64.trim()
            val cleanFine = fineAmount.coerceIn(0L, amount.coerceAtLeast(0L))
            val safeKind = if (paymentKind in setOf("monthly", "advance", "loan")) paymentKind else "monthly"
            val submittedAtMillis = System.currentTimeMillis()

            require(cleanLabel.isNotEmpty()) { "পেমেন্ট মাধ্যম নির্বাচন করুন।" }
            require(amount in 1..1_000_000_000) { "সঠিক টাকার পরিমাণ দিন।" }
            require(cleanTxId.length in 2..80) { "Transaction ID / রেফারেন্স নম্বর দিন।" }
            require(cleanScreenshot.length <= 295_000) { "স্ক্রিনশটটি অনেক বড়, অনুগ্রহ করে ছোট ছবি নির্বাচন করুন।" }

            val docRef = db.collection(COLLECTION_PAYMENT_SUBMISSIONS).document()
            path = docRef.path
            val payload = mutableMapOf<String, Any>(
                "memberName" to cleanName,
                "submittedByUid" to uid,
                "methodLabel" to cleanLabel,
                "paymentKind" to safeKind,
                "amount" to amount,
                "fineAmount" to cleanFine,
                "transactionId" to cleanTxId,
                "submittedAtMillis" to submittedAtMillis,
                "status" to "pending",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            member?.id?.takeIf { it.isNotBlank() }?.let { payload["memberId"] = it }
            member?.memberCode?.takeIf { it.isNotBlank() }?.let { payload["memberCode"] = it }
            val emailVal = normalizedEmail(member?.email?.ifBlank { fallbackEmail }.orEmpty())
            if (emailVal.isNotEmpty()) payload["memberEmail"] = emailVal
            method?.id?.takeIf { it.isNotBlank() }?.let { payload["methodId"] = it }
            if (cleanSender.isNotEmpty()) payload["senderNumber"] = cleanSender
            if (cleanNote.isNotEmpty()) payload["note"] = cleanNote
            if (cleanScreenshot.isNotEmpty()) payload["screenshotBase64"] = cleanScreenshot

            docRef.set(payload).await()
            Result.success(docRef.id to submittedAtMillis)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Atomically approves a member's payment proof, posts an income LedgerTransaction,
     * and updates member balances (monthly/advance vs loan kept separate!).
     */
    suspend fun approvePaymentSubmission(sub: PaymentSubmission): Result<Unit> {
        val path = "$COLLECTION_PAYMENT_SUBMISSIONS/${sub.id}"
        return try {
            val adminUid = requireUserId()
            require(sub.id.isNotBlank()) { "পেমেন্ট আইডি পাওয়া যায়নি।" }
            val safeKind = if (sub.paymentKind in setOf("monthly", "advance", "loan")) sub.paymentKind else "monthly"
            val batch = db.batch()
            val subRef = db.collection(COLLECTION_PAYMENT_SUBMISSIONS).document(sub.id)
            batch.update(
                subRef,
                mapOf(
                    "status" to "approved",
                    "rejectReason" to "",
                    "reviewedBy" to adminUid,
                    "reviewedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val fineAmt = sub.fineAmount.coerceIn(0L, sub.amount.coerceAtLeast(0L))
            val netSavings = (sub.amount - fineAmt).coerceAtLeast(0L)
            val nowMs = System.currentTimeMillis()
            val submittedMs = sub.submittedAtMillis.takeIf { it > 0L } ?: nowMs

            // 1. Member savings/advance/loan transaction (STRICTLY excludes any Late Payment Fine!)
            if (netSavings > 0L) {
                val txCategory = when (safeKind) {
                    "advance" -> "অগ্রিম সঞ্চয়"
                    "loan" -> "সমিতিকে ধার"
                    else -> "মাসিক শেয়ার সঞ্চয়"
                }
                val txTitle = when (safeKind) {
                    "advance" -> "অগ্রিম সঞ্চয় (${sub.methodLabel.take(30)} • ${sub.transactionId.take(20)})"
                    "loan" -> "সমিতিকে ধার (${sub.methodLabel.take(30)} • ${sub.transactionId.take(20)})"
                    else -> "অনলাইন সঞ্চয় (${sub.methodLabel.take(30)} • ${sub.transactionId.take(20)})"
                }.take(120)

                val txRef = db.collection(COLLECTION_TRANSACTIONS).document()
                val txPayload = mutableMapOf<String, Any>(
                    "type" to "income",
                    "category" to txCategory,
                    "title" to txTitle,
                    "amount" to netSavings,
                    "dateMillis" to nowMs,
                    "submittedAtMillis" to submittedMs,
                    "paymentKind" to safeKind,
                    "isReturnable" to (safeKind == "loan"),
                    "returnedAmount" to 0L,
                    "archived" to false,
                    "createdBy" to adminUid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (sub.memberId.isNotBlank()) {
                    txPayload["memberId"] = sub.memberId
                    txPayload["memberName"] = sub.memberName
                    txPayload["memberEmail"] = normalizedEmail(sub.memberEmail)
                    val memberUpdates = mutableMapOf<String, Any>(
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    when (safeKind) {
                        "loan" -> memberUpdates["loanToSocietyBalance"] = FieldValue.increment(netSavings)
                        "advance" -> {
                            memberUpdates["totalDeposited"] = FieldValue.increment(netSavings)
                            memberUpdates["advanceBalance"] = FieldValue.increment(netSavings)
                        }
                        else -> memberUpdates["totalDeposited"] = FieldValue.increment(netSavings)
                    }
                    batch.update(db.collection(COLLECTION_MEMBERS).document(sub.memberId), memberUpdates)
                    if (safeKind != "loan") {
                        syncPublicMemberDepositDelta(batch, sub.memberId, netSavings)
                    }
                }
                batch.set(txRef, txPayload)
            }

            // 2. Separate Society Fund transaction for Late Payment Fine (NEVER mixed with member balance/shares!)
            if (fineAmt > 0L) {
                val fineRef = db.collection(COLLECTION_TRANSACTIONS).document()
                batch.set(
                    fineRef,
                    mapOf(
                        "type" to "income",
                        "category" to "জরিমানা আদায়",
                        "title" to "Late Payment Fine – $fineAmt BDT",
                        "amount" to fineAmt,
                        "dateMillis" to nowMs,
                        "submittedAtMillis" to submittedMs,
                        "paymentKind" to "late_fine",
                        "isReturnable" to false,
                        "returnedAmount" to 0L,
                        "archived" to false,
                        "createdBy" to adminUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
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

    suspend fun rejectPaymentSubmission(sub: PaymentSubmission, reason: String): Result<Unit> {
        val path = "$COLLECTION_PAYMENT_SUBMISSIONS/${sub.id}"
        return try {
            val adminUid = requireUserId()
            require(sub.id.isNotBlank()) { "পেমেন্ট আইডি পাওয়া যায়নি।" }
            db.collection(COLLECTION_PAYMENT_SUBMISSIONS).document(sub.id).update(
                mapOf(
                    "status" to "rejected",
                    "rejectReason" to reason.trim().take(240),
                    "reviewedBy" to adminUid,
                    "reviewedAt" to FieldValue.serverTimestamp(),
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

    // --- Backup & Restore (Admin only; preserves existing createdBy/createdAt per firestore.rules) ---
    suspend fun restoreFromBackup(parsed: ParsedBackup): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val adminUid = requireUserId()
            val idRegex = Regex("^[a-zA-Z0-9_\\-]+$")
            fun resolveId(raw: String, col: String): String =
                if (raw.length in 1..128 && idRegex.matches(raw)) raw
                else db.collection(col).document().id

            // Collect existing doc IDs so updates satisfy immutable createdBy/createdAt rules
            suspend fun existingIds(col: String): Set<String> =
                db.collection(col).get().await().documents.mapTo(mutableSetOf()) { it.id }

            val ops = mutableListOf<(com.google.firebase.firestore.WriteBatch) -> Unit>()
            var restoredCount = 0

            // 1. Settings
            parsed.settings?.let { s ->
                val ref = db.collection(COLLECTION_SETTINGS).document(DOC_SOCIETY_SETTINGS)
                val data = mapOf(
                    "societyName" to s.societyName.trim().ifBlank { "SICS" }.take(80),
                    "tagline" to s.tagline.trim().take(120),
                    "address" to s.address.trim().take(160),
                    "logoBase64" to s.logoBase64.take(300_000),
                    "openingDeposit" to s.openingDeposit.coerceIn(0L, 1_000_000_000L),
                    "openingExpense" to s.openingExpense.coerceIn(0L, 1_000_000_000L),
                    "updatedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                ops.add { batch -> batch.set(ref, data) }
                restoredCount++
            }

            // 2. Members (+ unique email / phone indexes)
            val existingMembers = existingIds(COLLECTION_MEMBERS)
            val existingEmails = existingIds(COLLECTION_AUTHORIZED_EMAILS)
            val existingPhones = existingIds(COLLECTION_MEMBER_PHONES)
            parsed.members.forEach { m ->
                val cleanName = m.fullName.trim().take(80)
                val cleanEmail = normalizedEmail(m.email)
                val validEmail = cleanEmail.takeIf { isEmailValid(it) }.orEmpty()
                val phoneKey = ContactNormalizer.normalizePhoneKey(m.phoneKey.ifBlank { m.phone })
                    .takeIf { ContactNormalizer.isValidPhoneKey(it) }.orEmpty()
                if (cleanName.length < 2 || (validEmail.isEmpty() && phoneKey.isEmpty())) return@forEach

                val id = resolveId(m.id, COLLECTION_MEMBERS)
                val ref = db.collection(COLLECTION_MEMBERS).document(id)
                val shareCount = m.effectiveShareCount.coerceIn(1L, 500L)
                val mutableFields = mutableMapOf<String, Any>(
                    "memberCode" to m.memberCode.trim().ifBlank { "SM-001" }.take(30),
                    "fullName" to cleanName,
                    "email" to validEmail,
                    "phone" to m.phone.trim().take(30),
                    "phoneKey" to phoneKey,
                    "designation" to m.designation.trim().ifBlank { "সদস্য" }.take(40),
                    "shareCount" to shareCount,
                    "monthlyTarget" to (shareCount * SHARE_UNIT_PRICE).coerceIn(0L, 10_000_000L),
                    "totalDeposited" to m.totalDeposited.coerceIn(0L, 1_000_000_000L),
                    "nidOrBirthReg" to m.nidOrBirthReg.trim().take(40),
                    "idDocImageBase64" to m.idDocImageBase64.take(280_000),
                    "photoBase64" to m.photoBase64.take(140_000),
                    "status" to if (m.status == "inactive") "inactive" else "active",
                    "note" to m.note.trim().take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (id in existingMembers) {
                    ops.add { batch -> batch.update(ref, mutableFields) }
                } else {
                    mutableFields["createdBy"] = adminUid
                    mutableFields["createdAt"] = FieldValue.serverTimestamp()
                    ops.add { batch -> batch.set(ref, mutableFields) }
                }

                if (validEmail.isNotEmpty()) {
                    val eRef = db.collection(COLLECTION_AUTHORIZED_EMAILS).document(validEmail)
                    if (validEmail in existingEmails) {
                        ops.add { batch ->
                            batch.update(
                                eRef,
                                mapOf(
                                    "memberId" to id,
                                    "active" to (m.status != "inactive"),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    } else {
                        ops.add { batch ->
                            batch.set(
                                eRef,
                                mapOf(
                                    "email" to validEmail,
                                    "memberId" to id,
                                    "active" to (m.status != "inactive"),
                                    "addedBy" to adminUid,
                                    "createdAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                }
                if (phoneKey.isNotEmpty()) {
                    val pRef = db.collection(COLLECTION_MEMBER_PHONES).document(phoneKey)
                    if (phoneKey in existingPhones) {
                        ops.add { batch ->
                            batch.update(
                                pRef,
                                mapOf(
                                    "memberId" to id,
                                    "active" to (m.status != "inactive"),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    } else {
                        ops.add { batch ->
                            batch.set(
                                pRef,
                                mapOf(
                                    "phoneKey" to phoneKey,
                                    "memberId" to id,
                                    "active" to (m.status != "inactive"),
                                    "addedBy" to adminUid,
                                    "createdAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            )
                        }
                    }
                }
                restoredCount++
            }

            // 3. Transactions
            val existingTxs = existingIds(COLLECTION_TRANSACTIONS)
            parsed.transactions.forEach { tx ->
                if (tx.amount <= 0L || tx.title.isBlank()) return@forEach
                val id = resolveId(tx.id, COLLECTION_TRANSACTIONS)
                val ref = db.collection(COLLECTION_TRANSACTIONS).document(id)
                val txType = if (tx.type == "expense") "expense" else "income"
                val safeKind = if (tx.paymentKind in setOf("monthly", "advance", "loan", "loan_return", "general", "investment", "late_fine")) {
                    tx.paymentKind
                } else if (txType == "expense") "general" else "monthly"
                val safeMethod = if (tx.paymentMethod in setOf("", "hand_cash", "bank", "bkash", "nagad")) {
                    tx.paymentMethod
                } else ""
                val mutableFields = mutableMapOf<String, Any>(
                    "type" to txType,
                    "category" to tx.category.trim().ifBlank { "অন্যান্য" }.take(60),
                    "title" to tx.title.trim().take(120),
                    "amount" to tx.amount.coerceIn(1L, 1_000_000_000L),
                    "fineAmount" to tx.fineAmount.coerceIn(0L, 100_000_000L),
                    "dateMillis" to tx.dateMillis.coerceAtLeast(1L),
                    "submittedAtMillis" to tx.submittedAtMillis.coerceAtLeast(0L),
                    "memberId" to tx.memberId.take(128),
                    "memberName" to tx.memberName.take(80),
                    "memberEmail" to normalizedEmail(tx.memberEmail).take(128),
                    "paymentKind" to safeKind,
                    "paymentMethod" to safeMethod,
                    "receivedBy" to tx.receivedBy.trim().take(80),
                    "investmentId" to tx.investmentId.trim().take(128),
                    "isReturnable" to tx.isReturnable,
                    "returnedAmount" to tx.returnedAmount.coerceIn(0L, 1_000_000_000L),
                    "archived" to tx.archived,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (id in existingTxs) {
                    ops.add { batch -> batch.update(ref, mutableFields) }
                } else {
                    mutableFields["createdBy"] = adminUid
                    mutableFields["createdAt"] = FieldValue.serverTimestamp()
                    ops.add { batch -> batch.set(ref, mutableFields) }
                }
                restoredCount++
            }

            // 4. Polls
            val existingPolls = existingIds(COLLECTION_POLLS)
            parsed.polls.forEach { p ->
                val cleanOpts = p.options.map { it.trim().take(80) }.filter { it.isNotEmpty() }.take(6)
                if (p.question.trim().length < 3 || cleanOpts.size < 2) return@forEach
                val id = resolveId(p.id, COLLECTION_POLLS)
                val ref = db.collection(COLLECTION_POLLS).document(id)
                val mutableFields = mutableMapOf<String, Any>(
                    "question" to p.question.trim().take(200),
                    "options" to cleanOpts,
                    "status" to if (p.status == "closed") "closed" else "active",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (id in existingPolls) {
                    ops.add { batch -> batch.update(ref, mutableFields) }
                } else {
                    mutableFields["createdBy"] = adminUid
                    mutableFields["createdAt"] = FieldValue.serverTimestamp()
                    ops.add { batch -> batch.set(ref, mutableFields) }
                }
                restoredCount++
            }

            // 5. Rules
            val existingRules = existingIds(COLLECTION_RULES)
            parsed.rules.forEachIndexed { idx, r ->
                if (r.title.trim().length < 2 || r.body.trim().length < 2) return@forEachIndexed
                val id = resolveId(r.id, COLLECTION_RULES)
                val ref = db.collection(COLLECTION_RULES).document(id)
                val mutableFields = mutableMapOf<String, Any>(
                    "title" to r.title.trim().take(120),
                    "body" to r.body.trim().take(2000),
                    "category" to r.category.trim().take(40),
                    "orderIndex" to r.orderIndex.coerceIn(0L, 10_000L).let { if (it == 0L) idx.toLong() else it },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (id in existingRules) {
                    ops.add { batch -> batch.update(ref, mutableFields) }
                } else {
                    mutableFields["createdBy"] = adminUid
                    mutableFields["createdAt"] = FieldValue.serverTimestamp()
                    ops.add { batch -> batch.set(ref, mutableFields) }
                }
                restoredCount++
            }

            // 6. Contacts
            val existingContacts = existingIds(COLLECTION_CONTACTS)
            parsed.contacts.forEachIndexed { idx, c ->
                if (c.name.trim().length < 2 || c.phone.trim().length < 6) return@forEachIndexed
                val id = resolveId(c.id, COLLECTION_CONTACTS)
                val ref = db.collection(COLLECTION_CONTACTS).document(id)
                val mutableFields = mutableMapOf<String, Any>(
                    "name" to c.name.trim().take(80),
                    "designation" to c.designation.trim().ifBlank { "সদস্য" }.take(60),
                    "phone" to c.phone.trim().take(30),
                    "whatsappPhone" to c.whatsappPhone.trim().take(30),
                    "orderIndex" to c.orderIndex.coerceIn(0L, 10_000L).let { if (it == 0L) idx.toLong() else it },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (id in existingContacts) {
                    ops.add { batch -> batch.update(ref, mutableFields) }
                } else {
                    mutableFields["createdBy"] = adminUid
                    mutableFields["createdAt"] = FieldValue.serverTimestamp()
                    ops.add { batch -> batch.set(ref, mutableFields) }
                }
                restoredCount++
            }

            // 7. Payment Methods
            val existingMethods = existingIds(COLLECTION_PAYMENT_METHODS)
            parsed.paymentMethods.forEachIndexed { idx, pm ->
                if (pm.label.isBlank() || pm.accountNumber.trim().length < 3) return@forEachIndexed
                val id = resolveId(pm.id, COLLECTION_PAYMENT_METHODS)
                val ref = db.collection(COLLECTION_PAYMENT_METHODS).document(id)
                val safeType = if (pm.methodType in setOf("bank", "bkash", "nagad", "rocket", "other")) pm.methodType else "other"
                val mutableFields = mutableMapOf<String, Any>(
                    "methodType" to safeType,
                    "label" to pm.label.trim().take(60),
                    "accountName" to pm.accountName.trim().take(80),
                    "accountNumber" to pm.accountNumber.trim().take(60),
                    "branchName" to pm.branchName.trim().take(80),
                    "instruction" to pm.instruction.trim().take(200),
                    "orderIndex" to pm.orderIndex.coerceIn(0L, 10_000L).let { if (it == 0L) idx.toLong() else it },
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (id in existingMethods) {
                    ops.add { batch -> batch.update(ref, mutableFields) }
                } else {
                    mutableFields["createdBy"] = adminUid
                    mutableFields["createdAt"] = FieldValue.serverTimestamp()
                    ops.add { batch -> batch.set(ref, mutableFields) }
                }
                restoredCount++
            }

            // Commit in safe chunks of 400 (Firestore hard limit is 500 per batch)
            ops.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { apply -> apply(batch) }
                batch.commit().await()
            }

            Result.success(restoredCount)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "backup_restore")
            Result.failure(e)
        }
    }
}

fun Throwable.findFirestoreError(): FirebaseFirestoreException? =
    generateSequence(this) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()

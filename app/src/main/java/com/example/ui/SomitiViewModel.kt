package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthAuditActions
import com.example.data.AuthAuditLog
import com.example.data.AuthGateState
import com.example.data.BackupStats
import com.example.data.FundSummary
import com.example.data.LedgerTransaction
import com.example.data.LoginRequest
import com.example.data.Member
import com.example.data.MemberPaymentSummary
import com.example.data.MonthlyPaymentStatus
import com.example.data.ParsedBackup
import com.example.data.PaymentMethod
import com.example.data.PaymentSubmission
import com.example.data.Poll
import com.example.data.PollVote
import com.example.data.SocietyContact
import com.example.data.SocietyRule
import com.example.data.SocietySettings
import com.example.data.SomitiBackupSerializer
import com.example.data.SomitiRepository
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.calculateMemberPaymentSummary
import com.example.data.findFirestoreError
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

import com.example.data.Investment
import com.example.data.MemberRankStanding
import com.example.data.ProposedInvestment
import com.example.data.PublicMemberProfile
import com.example.data.RankBoardEntry
import com.example.data.SomitiExtensionsRepository
import com.example.data.calculateMemberRankings
import com.example.data.mergeRankEntriesWithLedgerTransactions

private sealed interface SnapshotStatus<out T> {
    data object Loading : SnapshotStatus<Nothing>
    data class Ready<T>(val value: T) : SnapshotStatus<T>
}

sealed class UndoAction(val labelBn: String, val labelEn: String) {
    data class RestoreMember(val member: Member) :
        UndoAction("সদস্য মুছে ফেলা হয়েছে", "Member archived")
    data class RestoreTransaction(val tx: LedgerTransaction) :
        UndoAction("হিসাবটি মুছে ফেলা হয়েছে", "Entry archived")
    data class RestoreInvestment(val investment: Investment) :
        UndoAction("বিনিয়োগটি মুছে ফেলা হয়েছে", "Investment archived")
    data class RestoreProposedInvestment(val proposal: ProposedInvestment) :
        UndoAction("প্রস্তাবটি মুছে ফেলা হয়েছে", "Proposal archived")
}

/**
 * Persists per-UID unlocked login sessions across app restarts so users
 * are NOT asked for their password again until they explicitly log out.
 */
class SessionPreferences(context: android.content.Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, android.content.Context.MODE_PRIVATE)

    fun isUnlocked(uid: String): Boolean {
        if (uid.isBlank()) return false
        val set = prefs.getStringSet(KEY_UNLOCKED_UIDS, emptySet()).orEmpty()
        return uid in set
    }

    fun markUnlocked(uid: String) {
        if (uid.isBlank()) return
        val updated = prefs.getStringSet(KEY_UNLOCKED_UIDS, emptySet()).orEmpty().toMutableSet()
        updated.add(uid)
        prefs.edit().putStringSet(KEY_UNLOCKED_UIDS, updated).apply()
    }

    fun clearUnlocked(uid: String) {
        if (uid.isBlank()) return
        val updated = prefs.getStringSet(KEY_UNLOCKED_UIDS, emptySet()).orEmpty().toMutableSet()
        updated.remove(uid)
        prefs.edit().putStringSet(KEY_UNLOCKED_UIDS, updated).apply()
    }

    companion object {
        private const val PREFS_NAME = "sics_session_prefs"
        private const val KEY_UNLOCKED_UIDS = "unlocked_uids"
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class SomitiViewModel(
    private val repository: SomitiRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserEmailVerified: Boolean,
    val currentUserDisplayName: String,
    private val extensionsRepository: SomitiExtensionsRepository? = null,
    private val sessionPreferences: SessionPreferences? = null
) : ViewModel() {

    private val _isAdmin = MutableStateFlow<Boolean?>(null)
    private val _passwordUnlocked = MutableStateFlow(sessionPreferences?.isUnlocked(currentUserId) == true)

    private val _isRefreshingRole = MutableStateFlow(false)
    val isRefreshingRole: StateFlow<Boolean> = _isRefreshingRole.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private val _undoEvents = MutableSharedFlow<UndoAction>(extraBufferCapacity = 4)
    val undoEvents: SharedFlow<UndoAction> = _undoEvents.asSharedFlow()

    // Live approval status (strictly checks /approved_users/{uid})
    private val ownApprovalStatus: StateFlow<SnapshotStatus<Boolean>> = _isAdmin
        .flatMapLatest { admin ->
            when (admin) {
                null -> flowOf(SnapshotStatus.Loading)
                true -> flowOf(SnapshotStatus.Ready(true))
                false -> repository.observeOwnApprovalStatus(currentUserId)
                    .map<Boolean, SnapshotStatus<Boolean>> { SnapshotStatus.Ready(it) }
                    .catch { error ->
                        val fsErr = error.findFirestoreError()
                        if (fsErr == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing approval status", fsErr ?: error)
                        emit(SnapshotStatus.Ready(false))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = SnapshotStatus.Loading
        )

    // Live login/access request doc for current user
    private val ownLoginRequestStatus: StateFlow<SnapshotStatus<LoginRequest?>> = _isAdmin
        .flatMapLatest { admin ->
            when (admin) {
                null -> flowOf(SnapshotStatus.Loading)
                true -> flowOf(SnapshotStatus.Ready(null))
                false -> repository.observeOwnLoginRequest(currentUserId)
                    .map<LoginRequest?, SnapshotStatus<LoginRequest?>> { SnapshotStatus.Ready(it) }
                    .catch { error ->
                        val fsErr = error.findFirestoreError()
                        if (fsErr == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing own login request", fsErr ?: error)
                        emit(SnapshotStatus.Ready(null))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = SnapshotStatus.Loading
        )

    // Unified auth gate state driving MainActivity routing
    val authGateState: StateFlow<AuthGateState> = combine(
        _isAdmin,
        ownApprovalStatus,
        ownLoginRequestStatus,
        _passwordUnlocked
    ) { isAdmin, approvalStatus, requestStatus, unlocked ->
        when {
            isAdmin == null -> AuthGateState.Checking
            isAdmin -> AuthGateState.Admin
            approvalStatus is SnapshotStatus.Loading || requestStatus is SnapshotStatus.Loading ->
                AuthGateState.Checking
            else -> {
                val approved = (approvalStatus as SnapshotStatus.Ready).value
                val req = (requestStatus as SnapshotStatus.Ready).value
                when {
                    req == null -> AuthGateState.NeedsAccessRequest(null)
                    req.rejectedStatus -> AuthGateState.NeedsAccessRequest(req)
                    req.pendingStatus || !approved -> AuthGateState.PendingApproval(req)
                    else -> AuthGateState.ApprovedMember(req)
                }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = AuthGateState.Checking
    )

    val userRole: StateFlow<UserRole> = authGateState
        .map { gate ->
            when (gate) {
                is AuthGateState.Checking -> UserRole.CHECKING
                is AuthGateState.Admin -> UserRole.ADMIN
                is AuthGateState.ApprovedMember -> UserRole.MEMBER
                else -> UserRole.PENDING
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserRole.CHECKING
        )

    // Society Branding & Logo (available to any signed-in user)
    val settingsState: StateFlow<SocietySettings> = repository.observeSocietySettings()
        .catch { error ->
            val fsErr = error.findFirestoreError()
            if (fsErr == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing settings", fsErr ?: error)
            emit(SocietySettings())
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = SocietySettings()
        )

    // Admin observes all members; Approved Member observes ONLY their linked/email-matched record
    val membersState: StateFlow<UiState<List<Member>>> = userRole
        .flatMapLatest { role ->
            when (role) {
                UserRole.ADMIN -> repository.observeAllMembers()
                    .map<List<Member>, UiState<List<Member>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsErr = error.findFirestoreError()
                        if (fsErr == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing all members", fsErr ?: error)
                        emit(UiState.Error(fsErr?.localizedMessage ?: "সদস্য তালিকা লোড করা যায়নি।"))
                    }
                UserRole.MEMBER -> {
                    val byUid = repository.observeOwnMemberByUid(currentUserId)
                        .catch { error ->
                            val fsErr = error.findFirestoreError()
                            if (fsErr == null && error is CancellationException) throw error
                            Log.w(TAG, "Error observing own member by UID", fsErr ?: error)
                            emit(null)
                        }
                    val byEmail = if (currentUserEmailVerified && currentUserEmail.isNotBlank()) {
                        repository.observeOwnMemberByEmail(currentUserEmail)
                            .catch { error ->
                                val fsErr = error.findFirestoreError()
                                if (fsErr == null && error is CancellationException) throw error
                                Log.w(TAG, "Error observing own member by email", fsErr ?: error)
                                emit(null)
                            }
                    } else {
                        flowOf(null)
                    }
                    val byApprovedId = repository.observeOwnApprovedMemberId(currentUserId)
                        .flatMapLatest { memberId ->
                            if (memberId.isNotBlank()) repository.observeOwnMemberById(memberId)
                            else flowOf(null)
                        }
                        .catch { error ->
                            val fsErr = error.findFirestoreError()
                            if (fsErr == null && error is CancellationException) throw error
                            Log.w(TAG, "Error observing own member by approved ID", fsErr ?: error)
                            emit(null)
                        }
                    combine(byUid, byEmail, byApprovedId) { uidMember, emailMember, approvedMember ->
                        val resolved = uidMember ?: emailMember ?: approvedMember
                        UiState.Success(if (resolved != null) listOf(resolved) else emptyList()) as UiState<List<Member>>
                    }
                }
                else -> flowOf(UiState.Success(emptyList()))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val ownMemberProfile: StateFlow<Member?> = combine(userRole, membersState) { role, state ->
        if (state is UiState.Success) {
            state.data.firstOrNull { it.linkedUid == currentUserId }
                ?: state.data.firstOrNull {
                    currentUserEmail.isNotBlank() &&
                        it.email.equals(currentUserEmail, ignoreCase = true)
                }
                ?: if (role == UserRole.MEMBER) state.data.firstOrNull() else null
        } else {
            null
        }
    }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null
        )

    // Transactions (Admin & Approved Member read society ledger; Admin edits)
    val transactionsState: StateFlow<UiState<List<LedgerTransaction>>> = userRole
        .flatMapLatest { role ->
            if (role == UserRole.ADMIN || role == UserRole.MEMBER) {
                repository.observeTransactions()
                    .map<List<LedgerTransaction>, UiState<List<LedgerTransaction>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsErr = error.findFirestoreError()
                        if (fsErr == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing transactions", fsErr ?: error)
                        emit(UiState.Error(fsErr?.localizedMessage ?: "আয়-ব্যয় হিসাব লোড করা যায়নি।"))
                    }
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    // Real-time monthly payment & 5% fine summaries keyed by member.id
    val memberPaymentSummaries: StateFlow<Map<String, MemberPaymentSummary>> = combine(
        membersState,
        transactionsState
    ) { mState, tState ->
        val members = if (mState is UiState.Success) mState.data else emptyList()
        val transactions = if (tState is UiState.Success) tState.data else emptyList()
        val now = System.currentTimeMillis()
        members.associate { member ->
            member.id to calculateMemberPaymentSummary(member, transactions, now)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyMap()
    )

    val ownPaymentSummary: StateFlow<MemberPaymentSummary?> = combine(
        ownMemberProfile,
        transactionsState
    ) { profile, tState ->
        if (profile == null) {
            null
        } else {
            val transactions = if (tState is UiState.Success) tState.data else emptyList()
            calculateMemberPaymentSummary(profile, transactions)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = null
    )

    // --- New Extension Streams: Public Members (moved before fundSummary so Member & Admin match 100%) ---
    val publicMembersState: StateFlow<List<PublicMemberProfile>> = userRole
        .flatMapLatest { role ->
            val ext = extensionsRepository
            if (ext != null && (role == UserRole.ADMIN || role == UserRole.MEMBER)) {
                ext.observePublicMembers()
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val fundSummary: StateFlow<FundSummary> = combine(
        settingsState,
        transactionsState,
        membersState,
        publicMembersState,
        combine(memberPaymentSummaries, userRole) { summaries, role -> summaries to role }
    ) { settings, tState, mState, publicMembers, (summaries, role) ->
        val transactions = if (tState is UiState.Success) tState.data else emptyList()
        val members = if (mState is UiState.Success) mState.data else emptyList()

        val bdTz = TimeZone.getTimeZone("Asia/Dhaka")
        val nowMillis = System.currentTimeMillis()
        val nowCal = Calendar.getInstance(bdTz).apply { timeInMillis = nowMillis }
        val curYear = nowCal.get(Calendar.YEAR)
        val curMonth = nowCal.get(Calendar.MONTH)
        val curDay = nowCal.get(Calendar.DAY_OF_MONTH).toLong()
        val curMonthKey = SimpleDateFormat("yyyy-MM", Locale.US).apply { timeZone = bdTz }.format(Date(nowMillis))
        val txCal = Calendar.getInstance(bdTz)

        var txIncome = 0L
        var txExpense = 0L
        var txInvestment = 0L
        var loansGiven = 0L
        var loansReturned = 0L
        var incomeCount = 0
        var expenseCount = 0
        var investmentCount = 0
        var computedMonthCollected = 0L
        var computedMonthExpense = 0L
        var computedMonthInvestment = 0L
        var activeTxCount = 0

        transactions.forEach { tx ->
            if (tx.archived) return@forEach
            activeTxCount++
            txCal.timeInMillis = tx.dateMillis
            val inCurrentMonth = txCal.get(Calendar.YEAR) == curYear &&
                txCal.get(Calendar.MONTH) == curMonth
            if (tx.incomeType) {
                txIncome += tx.amount // Full fine IS society fund income!
                incomeCount++
                if (tx.paymentKind == "loan") {
                    loansGiven += tx.amount
                    loansReturned += tx.returnedAmount
                } else if (inCurrentMonth && !tx.lateFineType) {
                    computedMonthCollected += tx.savingsOnlyAmount
                }
            } else if (tx.investmentEntry) {
                // Strictly separate Current Investment from Project Expense
                txInvestment += tx.amount
                investmentCount++
                if (inCurrentMonth) computedMonthInvestment += tx.amount
            } else {
                // Strictly Project / General Expense only
                txExpense += tx.amount
                expenseCount++
                if (inCurrentMonth) computedMonthExpense += tx.amount
            }
        }

        val openingDeposit = settings.openingDeposit.coerceAtLeast(0L)
        val openingExpense = settings.openingExpense.coerceAtLeast(0L)
        val totalIncome = openingDeposit + txIncome
        val totalExpense = openingExpense + txExpense

        // Check if Admin's published monthly snapshot matches the current Asia/Dhaka date & live tx count
        val isMemberSnapshotFresh = role == UserRole.MEMBER &&
            settings.monthlySnapshotKey == curMonthKey &&
            settings.monthlySnapshotDay == curDay &&
            settings.monthlySnapshotTxCount == activeTxCount.toLong()

        val thisMonthCollected = if (isMemberSnapshotFresh) {
            settings.monthlySnapshotCollected
        } else {
            computedMonthCollected
        }
        val thisMonthExpense = if (isMemberSnapshotFresh) {
            settings.monthlySnapshotExpense
        } else {
            computedMonthExpense
        }

        // Society-wide monthly due MUST match identically on BOTH Admin and Member Home!
        val societyMonthlyDue = when {
            isMemberSnapshotFresh -> settings.monthlySnapshotDue
            role == UserRole.ADMIN -> {
                members.filter { it.activeStatus && !it.archived }
                    .sumOf {
                        summaries[it.id]?.totalRemainingDue
                            ?: calculateMemberPaymentSummary(it, transactions, nowMillis).totalRemainingDue
                    }
            }
            publicMembers.isNotEmpty() -> {
                val ownById = members.associateBy { it.id }
                publicMembers.filter { it.status == "active" && !it.archived }
                    .sumOf { pm ->
                        val resolvedId = pm.memberId.ifBlank { pm.id }
                        val sourceMember = ownById[resolvedId] ?: Member(
                            id = resolvedId,
                            memberCode = pm.memberCode,
                            fullName = pm.fullName,
                            shareCount = pm.shareCount,
                            monthlyTarget = pm.monthlyTarget,
                            status = pm.status,
                            archived = pm.archived
                        )
                        calculateMemberPaymentSummary(sourceMember, transactions, nowMillis).totalRemainingDue
                    }
            }
            else -> {
                members.filter { it.activeStatus && !it.archived }
                    .sumOf { summaries[it.id]?.totalRemainingDue ?: 0L }
            }
        }

        FundSummary(
            totalIncome = totalIncome,
            totalExpense = totalExpense,
            totalInvestment = txInvestment,
            currentBalance = totalIncome - totalExpense - txInvestment,
            incomeCount = incomeCount,
            expenseCount = expenseCount,
            investmentCount = investmentCount,
            totalTransactionsCount = activeTxCount,
            openingDeposit = openingDeposit,
            openingExpense = openingExpense,
            txIncome = txIncome,
            txExpense = txExpense,
            thisMonthCollected = thisMonthCollected,
            thisMonthDue = societyMonthlyDue,
            thisMonthExpense = thisMonthExpense,
            thisMonthInvestment = computedMonthInvestment,
            totalLoansReturnable = (loansGiven - loansReturned).coerceAtLeast(0L),
            isDueSocietyWide = true
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = FundSummary()
    )

    val investmentsState: StateFlow<List<Investment>> = userRole
        .flatMapLatest { role ->
            val ext = extensionsRepository
            if (ext != null && (role == UserRole.ADMIN || role == UserRole.MEMBER)) {
                ext.observeInvestments()
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val proposedInvestmentsState: StateFlow<List<ProposedInvestment>> = userRole
        .flatMapLatest { role ->
            val ext = extensionsRepository
            if (ext != null && (role == UserRole.ADMIN || role == UserRole.MEMBER)) {
                ext.observeProposedInvestments()
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    private val rawRankBoardEntries: StateFlow<List<RankBoardEntry>> = userRole
        .flatMapLatest { role ->
            val ext = extensionsRepository
            if (ext != null && (role == UserRole.ADMIN || role == UserRole.MEMBER)) {
                ext.observeRankBoard()
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    // Combined official online rank_board entries + admin-entered hand-cash/ledger savings
    val rankBoardEntries: StateFlow<List<RankBoardEntry>> = combine(
        rawRankBoardEntries,
        transactionsState
    ) { entries, txState ->
        val txs = if (txState is UiState.Success) txState.data else emptyList()
        mergeRankEntriesWithLedgerTransactions(entries, txs)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList()
    )

    val memberRankings: StateFlow<List<MemberRankStanding>> = combine(
        rankBoardEntries,
        publicMembersState
    ) { entries, pubMembers ->
        calculateMemberRankings(entries = entries, publicMembers = pubMembers)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList()
    )

    val loanTransactions: StateFlow<List<LedgerTransaction>> = transactionsState
        .map { state ->
            if (state is UiState.Success) state.data.filter { !it.archived && it.loanType }
            else emptyList()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    // Society-wide active & overdue member counts shared identically across Admin & Member Home
    val societyMemberCounts: StateFlow<Pair<Int, Int>> = combine(
        userRole,
        membersState,
        publicMembersState,
        transactionsState,
        memberPaymentSummaries
    ) { role, mState, publicMembers, tState, summaries ->
        val transactions = if (tState is UiState.Success) tState.data else emptyList()
        val nowMillis = System.currentTimeMillis()
        when {
            role == UserRole.ADMIN && mState is UiState.Success -> {
                val activeMembers = mState.data.filter { it.activeStatus && !it.archived }
                val overdue = activeMembers.count { m ->
                    (summaries[m.id]?.status ?: calculateMemberPaymentSummary(m, transactions, nowMillis).status) ==
                        MonthlyPaymentStatus.OVERDUE_FINE
                }
                activeMembers.size to overdue
            }
            publicMembers.isNotEmpty() -> {
                val activePublic = publicMembers.filter { it.status == "active" && !it.archived }
                val ownById = if (mState is UiState.Success) mState.data.associateBy { it.id } else emptyMap()
                val overdue = activePublic.count { pm ->
                    val resolvedId = pm.memberId.ifBlank { pm.id }
                    val sourceMember = ownById[resolvedId] ?: Member(
                        id = resolvedId,
                        memberCode = pm.memberCode,
                        fullName = pm.fullName,
                        shareCount = pm.shareCount,
                        monthlyTarget = pm.monthlyTarget,
                        status = pm.status,
                        archived = pm.archived
                    )
                    calculateMemberPaymentSummary(sourceMember, transactions, nowMillis).status ==
                        MonthlyPaymentStatus.OVERDUE_FINE
                }
                activePublic.size to overdue
            }
            mState is UiState.Success -> {
                val activeMembers = mState.data.filter { it.activeStatus && !it.archived }
                val overdue = activeMembers.count { m ->
                    (summaries[m.id]?.status ?: calculateMemberPaymentSummary(m, transactions, nowMillis).status) ==
                        MonthlyPaymentStatus.OVERDUE_FINE
                }
                activeMembers.size to overdue
            }
            else -> 0 to 0
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = 0 to 0
    )

    // Auto-sync sanitized public member directory incrementally so editing 1 member never re-uploads all photos
    private val _publicSyncInit = run {
        val lastSyncedSignatures = mutableMapOf<String, String>()
        var lastSyncedIdSet: Set<String>? = null
        viewModelScope.launch {
            combine(userRole, membersState, publicMembersState) { role, mState, pubList ->
                Triple(role, mState, pubList)
            }.collect { (role, mState, pubList) ->
                if (role == UserRole.ADMIN && mState is UiState.Success && mState.data.isNotEmpty()) {
                    val activeMembers = mState.data.filter { it.id.isNotBlank() && it.fullName.trim().length >= 2 }
                    val activeIds = activeMembers.map { it.id }.toSet()
                    val pubLookup = pubList.associateBy { it.memberId.ifBlank { it.id } }

                    fun sigOf(m: Member): String = buildString {
                        append(m.memberCode.trim()).append('|')
                        append(m.fullName.trim()).append('|')
                        append(m.photoBase64.length).append(':').append(m.photoBase64.hashCode()).append('|')
                        append(m.address.trim()).append('|')
                        append(if (m.showPhonePublic) m.phone.trim() else "").append('|')
                        append(m.designation.trim()).append('|')
                        append(m.effectiveShareCount).append('|')
                        append(m.effectiveMonthlyTarget).append('|')
                        append(m.totalDeposited).append('|')
                        append(m.status).append('|')
                        append(m.archived)
                    }

                    fun pubSigOf(p: PublicMemberProfile): String = buildString {
                        append(p.memberCode.trim()).append('|')
                        append(p.fullName.trim()).append('|')
                        append(p.photoBase64.length).append(':').append(p.photoBase64.hashCode()).append('|')
                        append(p.address.trim()).append('|')
                        append(p.publicPhone.trim()).append('|')
                        append(p.designation.trim()).append('|')
                        append(p.shareCount.coerceIn(1L, 500L)).append('|')
                        append(p.monthlyTarget.coerceIn(0L, 10_000_000L)).append('|')
                        append(p.totalDeposited.coerceIn(0L, 1_000_000_000L)).append('|')
                        append(if (p.status == "inactive") "inactive" else "active").append('|')
                        append(p.archived)
                    }

                    val changed = activeMembers.filter { m ->
                        val sig = sigOf(m)
                        val alreadySynced = lastSyncedSignatures[m.id] == sig
                        val pubMatches = pubLookup[m.id]?.let { pubSigOf(it) == sig } ?: false
                        !alreadySynced && !pubMatches
                    }
                    val needsOrphanCheck = lastSyncedIdSet == null || lastSyncedIdSet != activeIds

                    if (changed.isNotEmpty() || needsOrphanCheck) {
                        val res = extensionsRepository?.syncPublicMemberProfiles(
                            members = changed,
                            allActiveIds = activeIds,
                            checkOrphans = needsOrphanCheck
                        )
                        if (res == null || res.isSuccess) {
                            activeMembers.forEach { m -> lastSyncedSignatures[m.id] = sigOf(m) }
                            lastSyncedIdSet = activeIds
                        }
                    } else {
                        activeMembers.forEach { m -> lastSyncedSignatures[m.id] = sigOf(m) }
                    }
                }
            }
        }
        Unit
    }

    private data class MonthlySnapshotPayload(
        val monthKey: String,
        val dayOfMonth: Long,
        val collected: Long,
        val due: Long,
        val expense: Long,
        val txCount: Long,
        val fallbackSocietyName: String
    ) {
        val signature: String
            get() = "$monthKey|$dayOfMonth|$collected|$due|$expense|$txCount"
    }

    // Auto-sync non-PII monthly snapshot into /settings/society whenever Admin's live totals change
    private val _monthlySnapshotSyncInit = run {
        var lastSyncedKey: String? = null
        viewModelScope.launch {
            combine(
                userRole,
                membersState,
                transactionsState,
                settingsState,
                fundSummary
            ) { role, mState, tState, settings, summary ->
                if (role == UserRole.ADMIN && mState is UiState.Success && tState is UiState.Success) {
                    val bdTz = TimeZone.getTimeZone("Asia/Dhaka")
                    val nowMillis = System.currentTimeMillis()
                    val nowCal = Calendar.getInstance(bdTz).apply { timeInMillis = nowMillis }
                    val monthKey = SimpleDateFormat("yyyy-MM", Locale.US).apply { timeZone = bdTz }.format(Date(nowMillis))
                    val day = nowCal.get(Calendar.DAY_OF_MONTH).toLong()
                    val payload = MonthlySnapshotPayload(
                        monthKey = monthKey,
                        dayOfMonth = day,
                        collected = summary.thisMonthCollected,
                        due = summary.thisMonthDue,
                        expense = summary.thisMonthExpense,
                        txCount = summary.totalTransactionsCount.toLong(),
                        fallbackSocietyName = settings.societyName.ifBlank { "SICS" }
                    )
                    val alreadyMatches = settings.monthlySnapshotKey == monthKey &&
                        settings.monthlySnapshotDay == day &&
                        settings.monthlySnapshotCollected == summary.thisMonthCollected &&
                        settings.monthlySnapshotDue == summary.thisMonthDue &&
                        settings.monthlySnapshotExpense == summary.thisMonthExpense &&
                        settings.monthlySnapshotTxCount == summary.totalTransactionsCount.toLong()
                    if (!alreadyMatches && payload.signature != lastSyncedKey) payload else null
                } else null
            }.collect { payload ->
                if (payload != null) {
                    lastSyncedKey = payload.signature
                    val result = repository.updateMonthlySnapshot(
                        monthKey = payload.monthKey,
                        dayOfMonth = payload.dayOfMonth,
                        collected = payload.collected,
                        due = payload.due,
                        expense = payload.expense,
                        txCount = payload.txCount,
                        fallbackSocietyName = payload.fallbackSocietyName
                    )
                    if (result.isFailure) {
                        lastSyncedKey = null
                    }
                }
            }
        }
        Unit
    }

    // Polls
    val pollsState: StateFlow<UiState<List<Poll>>> = userRole
        .flatMapLatest { role ->
            if (role == UserRole.ADMIN || role == UserRole.MEMBER) {
                repository.observePolls()
                    .map<List<Poll>, UiState<List<Poll>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsErr = error.findFirestoreError()
                        if (fsErr == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing polls", fsErr ?: error)
                        emit(UiState.Error(fsErr?.localizedMessage ?: "পোল তালিকা লোড করা যায়নি।"))
                    }
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val activePolls: StateFlow<List<Poll>> = pollsState
        .map { state ->
            if (state is UiState.Success) state.data.filter { it.activeStatus } else emptyList()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    // Live vote streams mapped by pollId
    val pollVotesMap: StateFlow<Map<String, List<PollVote>>> = pollsState
        .flatMapLatest { state ->
            val polls = if (state is UiState.Success) state.data else emptyList()
            if (polls.isEmpty()) {
                flowOf(emptyMap())
            } else {
                val voteFlows = polls.map { poll ->
                    repository.observePollVotes(poll.id)
                        .map { votes -> poll.id to votes }
                        .catch { error ->
                            val fsErr = error.findFirestoreError()
                            if (fsErr == null && error is CancellationException) throw error
                            Log.w(TAG, "Error observing votes for ${poll.id}", fsErr ?: error)
                            emit(poll.id to emptyList())
                        }
                }
                combine(voteFlows) { pairs -> pairs.toMap() }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyMap()
        )

    // Society Rules & Bylaws (real-time synced; Admin edits, Approved Member reads)
    val rulesState: StateFlow<UiState<List<SocietyRule>>> = userRole
        .flatMapLatest { role ->
            if (role == UserRole.ADMIN || role == UserRole.MEMBER) {
                repository.observeRules()
                    .map<List<SocietyRule>, UiState<List<SocietyRule>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsErr = error.findFirestoreError()
                        if (fsErr == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing rules", fsErr ?: error)
                        emit(UiState.Error(fsErr?.localizedMessage ?: "নিয়মাবলি লোড করা যায়নি।"))
                    }
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    // --- Admin-only: Login Approval Requests & Immutable Audit Log ---
    val loginRequestsState: StateFlow<UiState<List<LoginRequest>>> = userRole
        .flatMapLatest { role ->
            if (role == UserRole.ADMIN) {
                repository.observeAllLoginRequests()
                    .map<List<LoginRequest>, UiState<List<LoginRequest>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsErr = error.findFirestoreError()
                        if (fsErr == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing login requests", fsErr ?: error)
                        emit(UiState.Error(fsErr?.localizedMessage ?: "লগইন আবেদন লোড করা যায়নি।"))
                    }
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val pendingLoginRequests: StateFlow<List<LoginRequest>> = loginRequestsState
        .map { state ->
            if (state is UiState.Success) {
                state.data.filter { it.pendingStatus || it.hasPendingReset }
            } else {
                emptyList()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    val auditLogsState: StateFlow<UiState<List<AuthAuditLog>>> = userRole
        .flatMapLatest { role ->
            if (role == UserRole.ADMIN) {
                repository.observeAuthAuditLogs()
                    .map<List<AuthAuditLog>, UiState<List<AuthAuditLog>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsErr = error.findFirestoreError()
                        if (fsErr == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing audit logs", fsErr ?: error)
                        emit(UiState.Error(fsErr?.localizedMessage ?: "অ্যাক্টিভিটি লগ লোড করা যায়নি।"))
                    }
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    // --- Contact Directory (Feature #10) ---
    val contactsState: StateFlow<UiState<List<SocietyContact>>> = userRole
        .flatMapLatest { role ->
            if (role == UserRole.ADMIN || role == UserRole.MEMBER) {
                repository.observeContacts()
                    .map<List<SocietyContact>, UiState<List<SocietyContact>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsErr = error.findFirestoreError()
                        if (fsErr == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing contacts", fsErr ?: error)
                        emit(UiState.Error(fsErr?.localizedMessage ?: "যোগাযোগ তালিকা লোড করা যায়নি।"))
                    }
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    // --- Payment Methods (Feature #11A-C) ---
    val paymentMethodsState: StateFlow<UiState<List<PaymentMethod>>> = userRole
        .flatMapLatest { role ->
            if (role == UserRole.ADMIN || role == UserRole.MEMBER) {
                repository.observePaymentMethods()
                    .map<List<PaymentMethod>, UiState<List<PaymentMethod>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsErr = error.findFirestoreError()
                        if (fsErr == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing payment methods", fsErr ?: error)
                        emit(UiState.Error(fsErr?.localizedMessage ?: "পেমেন্ট তথ্য লোড করা যায়নি।"))
                    }
            } else {
                flowOf(UiState.Success(emptyList()))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    // --- Payment Proof Submissions (Feature #11D) ---
    val paymentSubmissionsState: StateFlow<UiState<List<PaymentSubmission>>> = userRole
        .flatMapLatest { role ->
            when (role) {
                UserRole.ADMIN -> repository.observeAllPaymentSubmissions()
                    .map<List<PaymentSubmission>, UiState<List<PaymentSubmission>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsErr = error.findFirestoreError()
                        if (fsErr == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing payment submissions", fsErr ?: error)
                        emit(UiState.Error(fsErr?.localizedMessage ?: "পেমেন্ট আবেদন লোড করা যায়নি।"))
                    }
                UserRole.MEMBER -> repository.observeOwnPaymentSubmissions(currentUserId)
                    .map<List<PaymentSubmission>, UiState<List<PaymentSubmission>>> { UiState.Success(it) }
                    .catch { error ->
                        val fsErr = error.findFirestoreError()
                        if (fsErr == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing own payment submissions", fsErr ?: error)
                        emit(UiState.Error(fsErr?.localizedMessage ?: "আপনার পেমেন্ট তথ্য লোড করা যায়নি।"))
                    }
                else -> flowOf(UiState.Success(emptyList()))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val pendingPaymentSubmissions: StateFlow<List<PaymentSubmission>> = paymentSubmissionsState
        .map { state ->
            if (state is UiState.Success) state.data.filter { it.pendingStatus } else emptyList()
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = emptyList()
        )

    init {
        refreshRole()
    }

    fun refreshRole() {
        viewModelScope.launch {
            _isRefreshingRole.value = true
            try {
                val admin = repository.resolveIsAdmin(
                    uid = currentUserId,
                    email = currentUserEmail,
                    emailVerified = currentUserEmailVerified
                )
                _isAdmin.value = admin
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Role check failed", e)
                _isAdmin.value = false
            } finally {
                _isRefreshingRole.value = false
            }
        }
    }

    // --- Member Login Request / Password Unlock / Forgot Password ---
    fun submitLoginRequest(
        isResubmit: Boolean,
        memberName: String,
        memberCode: String,
        emailInput: String,
        phoneInput: String,
        password: String,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitLoginRequest(
                isResubmit = isResubmit,
                googleEmail = currentUserEmail,
                googleEmailVerified = currentUserEmailVerified,
                memberName = memberName,
                memberCode = memberCode,
                emailInput = emailInput,
                phoneInput = phoneInput,
                password = password
            )
            _isBusy.value = false
            result.onSuccess {
                onSuccess()
            }.onFailure { err ->
                onError(err.localizedMessage ?: "আবেদন পাঠানো যায়নি।")
            }
        }
    }

    fun verifyPasswordAndUnlock(
        request: LoginRequest,
        identifierInput: String,
        password: String,
        onError: (String) -> Unit,
        onUnlocked: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.verifyMemberPasswordAndUnlock(
                request = request,
                identifierInput = identifierInput,
                password = password
            )
            _isBusy.value = false
            result.onSuccess { ok ->
                if (ok) {
                    sessionPreferences?.markUnlocked(currentUserId)
                    _passwordUnlocked.value = true
                    onUnlocked()
                } else {
                    onError("Gmail/মোবাইল নম্বর অথবা পাসওয়ার্ড সঠিক নয়।")
                }
            }.onFailure { err ->
                onError(err.localizedMessage ?: "যাচাই করা যায়নি। পুনরায় চেষ্টা করুন।")
            }
        }
    }

    fun submitPasswordResetRequest(
        request: LoginRequest,
        identifierInput: String,
        newPassword: String,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.submitPasswordResetRequest(
                request = request,
                identifierInput = identifierInput,
                newPassword = newPassword
            )
            _isBusy.value = false
            result.onSuccess {
                onSuccess()
            }.onFailure { err ->
                onError(err.localizedMessage ?: "রিসেট আবেদন পাঠানো যায়নি।")
            }
        }
    }

    suspend fun logLogout() {
        sessionPreferences?.clearUnlocked(currentUserId)
        _passwordUnlocked.value = false
        val gate = authGateState.value
        val memberId = ownMemberProfile.value?.id.orEmpty()
        val targetName = ownMemberProfile.value?.fullName
            ?: currentUserDisplayName.ifBlank { currentUserEmail }
        repository.logAuthEvent(
            action = AuthAuditActions.LOGOUT,
            actorUid = currentUserId,
            actorEmail = currentUserEmail,
            targetUid = currentUserId,
            targetMemberId = memberId,
            targetName = targetName,
            identifier = currentUserEmail,
            note = if (gate is AuthGateState.Admin) "Admin logout" else "Member logout"
        )
    }

    // --- Admin Actions: Login Approvals & Access Control ---
    fun approveLoginRequest(
        request: LoginRequest,
        linkedMember: Member?,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.approveLoginRequest(request, linkedMember)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("${request.memberName}-এর লগইন আবেদন অনুমোদিত হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "অনুমোদন করা যায়নি।")
            }
        }
    }

    fun rejectLoginRequest(
        request: LoginRequest,
        reason: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.rejectLoginRequest(request, reason)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("${request.memberName}-এর আবেদন বাতিল করা হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "বাতিল করা যায়নি।")
            }
        }
    }

    fun approvePasswordReset(
        request: LoginRequest,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.approvePasswordReset(request)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("${request.memberName}-এর নতুন পাসওয়ার্ড অনুমোদিত হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "পাসওয়ার্ড রিসেট অনুমোদন করা যায়নি।")
            }
        }
    }

    fun rejectPasswordReset(
        request: LoginRequest,
        reason: String,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.rejectPasswordReset(request, reason)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("পাসওয়ার্ড রিসেটের আবেদন বাতিল করা হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "বাতিল করা যায়নি।")
            }
        }
    }

    fun revokeApprovedUser(
        request: LoginRequest,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.revokeApprovedUser(request)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("${request.memberName}-এর প্রবেশাধিকার বাতিল করা হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "প্রবেশাধিকার বাতিল করা যায়নি।")
            }
        }
    }

    // --- Admin Actions: Members ---
    fun saveMember(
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
        note: String,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveMember(
                existingMember = existingMember,
                memberCode = memberCode,
                fullName = fullName,
                email = email,
                phone = phone,
                designation = designation,
                shareCount = shareCount,
                totalDeposited = totalDeposited,
                nidOrBirthReg = nidOrBirthReg,
                idDocImageBase64 = idDocImageBase64,
                photoBase64 = photoBase64,
                status = status,
                note = note
            )
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(if (existingMember == null) "নতুন সদস্য সফলভাবে যোগ হয়েছে।" else "সদস্যের তথ্য আপডেট হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "সদস্য সংরক্ষণ করা যায়নি।")
            }
        }
    }

    fun deleteMember(member: Member, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val ext = extensionsRepository
            val result = if (ext != null) ext.setMemberArchived(member.id, true) else repository.deleteMember(member)
            _isBusy.value = false
            result.onSuccess {
                if (ext != null) _undoEvents.tryEmit(UndoAction.RestoreMember(member))
                else _events.tryEmit("সদস্য মুছে ফেলা হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "সদস্য মোছা যায়নি।")
            }
        }
    }

    // --- Admin Actions: Transactions ---
    fun saveTransaction(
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
        proofBase64: String = "",
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveTransaction(
                existingTx = existingTx,
                type = type,
                category = category,
                title = title,
                amount = amount,
                fineAmount = fineAmount,
                dateMillis = dateMillis,
                linkedMember = linkedMember,
                paymentMethod = paymentMethod,
                receivedBy = receivedBy,
                proofBase64 = proofBase64
            )
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(if (existingTx == null) "হিসাব সফলভাবে যোগ হয়েছে।" else "হিসাব আপডেট হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "হিসাব সংরক্ষণ করা যায়নি।")
            }
        }
    }

    fun deleteTransaction(tx: LedgerTransaction, onComplete: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val ext = extensionsRepository
            val result = if (ext != null) ext.setTransactionArchived(tx, true) else repository.deleteTransaction(tx)
            _isBusy.value = false
            result.onSuccess {
                if (ext != null) _undoEvents.tryEmit(UndoAction.RestoreTransaction(tx))
                else _events.tryEmit("হিসাব মুছে ফেলা হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "হিসাব মোছা যায়নি।")
            }
        }
    }

    // --- Undo Soft-Delete Handler (5-second Snackbar window) ---
    fun performUndo(action: UndoAction) {
        val ext = extensionsRepository ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val result = when (action) {
                is UndoAction.RestoreMember -> ext.setMemberArchived(action.member.id, false)
                is UndoAction.RestoreTransaction -> ext.setTransactionArchived(action.tx, false)
                is UndoAction.RestoreInvestment -> ext.setInvestmentArchived(action.investment.id, false)
                is UndoAction.RestoreProposedInvestment -> ext.setProposedInvestmentArchived(action.proposal.id, false)
            }
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("তথ্যটি সফলভাবে আগের অবস্থায় ফিরে এসেছে।")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "তথ্য ফিরিয়ে আনা যায়নি।")
            }
        }
    }

    // --- Polls ---
    fun createPoll(
        question: String,
        options: List<String>,
        startAtMillis: Long = 0L,
        endAtMillis: Long = 0L,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createPoll(question, options, startAtMillis, endAtMillis)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("নতুন পোল তৈরি হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "পোল তৈরি করা যায়নি।")
            }
        }
    }

    fun remindNonVoters(pollId: String) {
        val ext = extensionsRepository ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = ext.triggerPollReminder(pollId)
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit("ভোট না দেওয়া সদস্যদের কাছে রিমাইন্ডার পাঠানো হয়েছে।")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "রিমাইন্ডার পাঠানো যায়নি।")
            }
        }
    }

    fun togglePollStatus(poll: Poll) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.togglePollStatus(poll)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(if (poll.activeStatus) "পোল বন্ধ করা হয়েছে।" else "পোল পুনরায় চালু হয়েছে।")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "পোলের অবস্থা পরিবর্তন করা যায়নি।")
            }
        }
    }

    fun deletePoll(pollId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deletePoll(pollId)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("পোল মুছে ফেলা হয়েছে।")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "পোল মোছা যায়নি।")
            }
        }
    }

    fun castVote(pollId: String, optionIndex: Int) {
        viewModelScope.launch {
            val voterName = ownMemberProfile.value?.fullName
                ?: currentUserDisplayName.ifBlank { currentUserEmail.substringBefore("@") }
            val result = repository.castVote(pollId, optionIndex, voterName)
            result.onSuccess {
                _events.tryEmit("আপনার ভোট সফলভাবে গৃহীত হয়েছে।")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "ভোট দেওয়া যায়নি।")
            }
        }
    }

    // --- Society Settings / Logo ---
    fun updateSocietySettings(
        societyName: String,
        tagline: String,
        address: String,
        logoBase64: String?,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateSocietySettings(societyName, tagline, address, logoBase64)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("সমিতির তথ্য ও লোগো সংরক্ষিত হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "তথ্য সংরক্ষণ করা যায়নি।")
            }
        }
    }

    fun updateFundAdjustments(
        openingDeposit: Long,
        openingExpense: Long,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateFundAdjustments(
                openingDeposit = openingDeposit,
                openingExpense = openingExpense,
                fallbackSocietyName = settingsState.value.societyName.ifBlank { "SICS" }
            )
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("তহবিলের হিসাব সফলভাবে আপডেট হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "তহবিলের হিসাব আপডেট করা যায়নি।")
            }
        }
    }

    // --- Society Rules (Admin CRUD) ---
    fun saveRule(
        existingRule: SocietyRule?,
        title: String,
        body: String,
        category: String,
        orderIndex: Long,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveRule(existingRule, title, body, category, orderIndex)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(if (existingRule == null) "নতুন নিয়ম যুক্ত হয়েছে।" else "নিয়ম আপডেট হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "নিয়ম সংরক্ষণ করা যায়নি।")
            }
        }
    }

    fun deleteRule(ruleId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteRule(ruleId)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("নিয়ম মুছে ফেলা হয়েছে।")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "নিয়ম মোছা যায়নি।")
            }
        }
    }

    // --- Contacts Directory Actions ---
    fun saveContact(
        existing: SocietyContact?,
        name: String,
        designation: String,
        phone: String,
        whatsappPhone: String,
        orderIndex: Long,
        photoBase64: String = "",
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.saveContact(existing, name, designation, phone, whatsappPhone, orderIndex, photoBase64)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(if (existing == null) "নতুন যোগাযোগ যুক্ত হয়েছে।" else "যোগাযোগ আপডেট হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "যোগাযোগ সংরক্ষণ করা যায়নি।")
            }
        }
    }

    fun deleteContact(contactId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteContact(contactId)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("যোগাযোগ মুছে ফেলা হয়েছে।")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "যোগাযোগ মোছা যায়নি।")
            }
        }
    }

    // --- Payment Methods Actions ---
    fun savePaymentMethod(
        existing: PaymentMethod?,
        methodType: String,
        label: String,
        accountName: String,
        accountNumber: String,
        branchName: String,
        instruction: String,
        orderIndex: Long,
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.savePaymentMethod(
                existing, methodType, label, accountName, accountNumber, branchName, instruction, orderIndex
            )
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit(if (existing == null) "নতুন পেমেন্ট মাধ্যম যুক্ত হয়েছে।" else "পেমেন্ট মাধ্যম আপডেট হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "পেমেন্ট তথ্য সংরক্ষণ করা যায়নি।")
            }
        }
    }

    fun deletePaymentMethod(methodId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deletePaymentMethod(methodId)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("পেমেন্ট মাধ্যম মুছে ফেলা হয়েছে।")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "পেমেন্ট মাধ্যম মোছা যায়নি।")
            }
        }
    }

    // --- Payment Proof Submissions Actions (GMT+6 + automatic Ranking Board sync; loans excluded!) ---
    fun submitPaymentProof(
        method: PaymentMethod?,
        customMethodLabel: String,
        paymentKind: String = "monthly",
        amount: Long,
        fineAmount: Long,
        transactionId: String,
        senderNumber: String,
        note: String,
        screenshotBase64: String = "",
        onComplete: () -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val member = ownMemberProfile.value
            val result = repository.submitPaymentProof(
                member = member,
                fallbackName = currentUserDisplayName.ifBlank { currentUserEmail.substringBefore("@") },
                fallbackEmail = currentUserEmail,
                method = method,
                customMethodLabel = customMethodLabel,
                paymentKind = paymentKind,
                amount = amount,
                fineAmount = fineAmount,
                transactionId = transactionId,
                senderNumber = senderNumber,
                note = note,
                screenshotBase64 = screenshotBase64
            )
            _isBusy.value = false
            result.onSuccess { (submissionId, submittedAtMillis) ->
                if (paymentKind != "loan" && member != null) {
                    extensionsRepository?.recordRankEntryIfEligible(
                        submissionId = submissionId,
                        memberId = member.id,
                        memberCode = member.memberCode,
                        memberName = member.fullName,
                        photoBase64 = member.photoBase64,
                        paymentKind = paymentKind,
                        amount = amount,
                        submittedAtMillis = submittedAtMillis,
                        transactionId = transactionId
                    )?.onFailure { rankErr ->
                        Log.w(TAG, "Failed to record rank_board entry for $submissionId", rankErr)
                    }
                }
                _events.tryEmit("পেমেন্টের তথ্য জমা হয়েছে। অ্যাডমিন যাচাই করে অনুমোদন করবেন।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "পেমেন্ট তথ্য জমা দেওয়া যায়নি।")
            }
        }
    }

    fun approvePaymentSubmission(sub: PaymentSubmission) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.approvePaymentSubmission(sub)
            _isBusy.value = false
            result.onSuccess {
                extensionsRepository?.updateRankEntryStatus(sub.id, "approved")
                    ?.onFailure { rankErr ->
                        Log.w(TAG, "Failed to update rank_board status (approved) for ${sub.id}", rankErr)
                    }
                _events.tryEmit("${sub.memberName}-এর সঞ্চয় অনুমোদিত হয়েছে ও হিসাব আপডেট হয়েছে।")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "পেমেন্ট অনুমোদন করা যায়নি।")
            }
        }
    }

    fun rejectPaymentSubmission(sub: PaymentSubmission, reason: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.rejectPaymentSubmission(sub, reason)
            _isBusy.value = false
            result.onSuccess {
                extensionsRepository?.updateRankEntryStatus(sub.id, "rejected")
                    ?.onFailure { rankErr ->
                        Log.w(TAG, "Failed to update rank_board status (rejected) for ${sub.id}", rankErr)
                    }
                _events.tryEmit("পেমেন্ট আবেদন বাতিল করা হয়েছে।")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "পেমেন্ট বাতিল করা যায়নি।")
            }
        }
    }

    // --- Investments (Current Investments - Admin CRUD + 5s Undo Soft Delete) ---
    fun saveInvestment(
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
        dateMillis: Long,
        onComplete: () -> Unit
    ) {
        val ext = extensionsRepository ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = ext.saveInvestment(
                existing, investmentType, title, amount, sellerName, details,
                agreementDocBase64, agreementDocName, ownerPhotoBase64,
                extraDocBase64, extraDocName, dateMillis
            )
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit(if (existing == null) "বিনিয়োগ যুক্ত হয়েছে ও তহবিল আপডেট হয়েছে।" else "বিনিয়োগ আপডেট হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "বিনিয়োগ সংরক্ষণ করা যায়নি।")
            }
        }
    }

    fun archiveInvestment(investment: Investment, onComplete: () -> Unit = {}) {
        val ext = extensionsRepository ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = ext.setInvestmentArchived(investment.id, true)
            _isBusy.value = false
            res.onSuccess {
                _undoEvents.tryEmit(UndoAction.RestoreInvestment(investment))
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "বিনিয়োগ মোছা যায়নি।")
            }
        }
    }

    // --- Proposed Investments ---
    fun saveProposedInvestment(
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
        status: String,
        onComplete: () -> Unit
    ) {
        val ext = extensionsRepository ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = ext.saveProposedInvestment(
                existing, location, investmentType, proposedAmount, proposerName,
                durationYears, expectedProfit, details, benefits, risks,
                imageBase64, docBase64, docName, status
            )
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit(if (existing == null) "প্রস্তাবিত বিনিয়োগ যুক্ত হয়েছে।" else "প্রস্তাব আপডেট হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "প্রস্তাব সংরক্ষণ করা যায়নি।")
            }
        }
    }

    fun archiveProposedInvestment(proposal: ProposedInvestment, onComplete: () -> Unit = {}) {
        val ext = extensionsRepository ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = ext.setProposedInvestmentArchived(proposal.id, true)
            _isBusy.value = false
            res.onSuccess {
                _undoEvents.tryEmit(UndoAction.RestoreProposedInvestment(proposal))
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "প্রস্তাব মোছা যায়নি।")
            }
        }
    }

    // --- Separate Loan Return Tracking ---
    fun recordLoanReturn(loanTx: LedgerTransaction, returnAmount: Long, onComplete: () -> Unit = {}) {
        val ext = extensionsRepository ?: return
        viewModelScope.launch {
            _isBusy.value = true
            val res = ext.recordLoanReturn(loanTx, returnAmount)
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit("ধার ফেরত রেকর্ড হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "ধার ফেরত রেকর্ড করা যায়নি।")
            }
        }
    }

    // --- Member Self Change Password ---
    fun changeOwnPassword(
        currentPassword: String,
        newPassword: String,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) {
        val ext = extensionsRepository ?: run {
            onError("পাসওয়ার্ড পরিবর্তন সেবা এখন উপলব্ধ নয়।")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = ext.changeOwnPassword(currentUserId, currentPassword, newPassword)
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit("পাসওয়ার্ড সফলভাবে পরিবর্তিত হয়েছে।")
                onSuccess()
            }.onFailure { err ->
                onError(err.localizedMessage ?: "পাসওয়ার্ড পরিবর্তন করা যায়নি।")
            }
        }
    }

    // --- Member Self Profile Picture Update ONLY ---
    fun updateOwnProfilePhoto(
        memberId: String,
        photoBase64: String,
        onComplete: () -> Unit = {},
        onError: (String) -> Unit = {}
    ) {
        val ext = extensionsRepository ?: run {
            onError("সার্ভার সংযোগ পাওয়া যায়নি। আবার চেষ্টা করুন।")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = ext.updateOwnProfilePhoto(memberId, photoBase64)
            _isBusy.value = false
            res.onSuccess {
                _events.tryEmit("প্রোফাইল ছবি সফলভাবে আপডেট হয়েছে।")
                onComplete()
            }.onFailure { err ->
                val msg = err.localizedMessage ?: "ছবি আপডেট করা যায়নি।"
                _events.tryEmit(msg)
                onError(msg)
            }
        }
    }

    // --- Backup & Restore (Admin protection so data is never lost) ---
    fun buildBackupJson(): Pair<String, BackupStats> {
        val members = (membersState.value as? UiState.Success)?.data.orEmpty()
        val transactions = (transactionsState.value as? UiState.Success)?.data.orEmpty()
        val polls = (pollsState.value as? UiState.Success)?.data.orEmpty()
        val rules = (rulesState.value as? UiState.Success)?.data.orEmpty()
        val contacts = (contactsState.value as? UiState.Success)?.data.orEmpty()
        val paymentMethods = (paymentMethodsState.value as? UiState.Success)?.data.orEmpty()
        val settings = settingsState.value

        val json = SomitiBackupSerializer.exportToJson(
            exportedBy = currentUserEmail,
            settings = settings,
            members = members,
            transactions = transactions,
            polls = polls,
            rules = rules,
            contacts = contacts,
            paymentMethods = paymentMethods
        )
        val stats = BackupStats(
            exportedAtMillis = System.currentTimeMillis(),
            exportedBy = currentUserEmail,
            memberCount = members.size,
            transactionCount = transactions.size,
            pollCount = polls.size,
            ruleCount = rules.size,
            contactCount = contacts.size,
            paymentMethodCount = paymentMethods.size,
            hasSettings = true
        )
        return json to stats
    }

    fun restoreFromBackup(parsed: ParsedBackup, onDone: (Int) -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.restoreFromBackup(parsed)
            _isBusy.value = false
            result.onSuccess { count ->
                _events.tryEmit("ব্যাকআপ থেকে $count টি তথ্য সফলভাবে পুনরুদ্ধার হয়েছে।")
                onDone(count)
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "ব্যাকআপ পুনরুদ্ধার করা যায়নি।")
            }
        }
    }

    fun postMessage(message: String) {
        _events.tryEmit(message)
    }

    private companion object {
        const val TAG = "SomitiVM"
        const val STOP_TIMEOUT_MS = 15_000L
    }
}

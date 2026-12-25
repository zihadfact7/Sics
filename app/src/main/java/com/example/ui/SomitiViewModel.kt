package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FundSummary
import com.example.data.LedgerTransaction
import com.example.data.Member
import com.example.data.Poll
import com.example.data.PollVote
import com.example.data.SocietySettings
import com.example.data.SomitiRepository
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.findFirestoreError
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

@OptIn(ExperimentalCoroutinesApi::class)
class SomitiViewModel(
    private val repository: SomitiRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserEmailVerified: Boolean,
    val currentUserDisplayName: String
) : ViewModel() {

    private val _userRole = MutableStateFlow(UserRole.CHECKING)
    val userRole: StateFlow<UserRole> = _userRole.asStateFlow()

    private val _isRefreshingRole = MutableStateFlow(false)
    val isRefreshingRole: StateFlow<Boolean> = _isRefreshingRole.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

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

    // Admin observes all members; Member observes ONLY their own member record
    val membersState: StateFlow<UiState<List<Member>>> = _userRole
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
                UserRole.MEMBER -> repository.observeOwnMemberByEmail(currentUserEmail)
                    .map<Member?, UiState<List<Member>>> { member ->
                        UiState.Success(if (member != null) listOf(member) else emptyList())
                    }
                    .catch { error ->
                        val fsErr = error.findFirestoreError()
                        if (fsErr == null && error is CancellationException) throw error
                        Log.w(TAG, "Error observing own member record", fsErr ?: error)
                        emit(UiState.Error(fsErr?.localizedMessage ?: "আপনার হিসাব লোড করা যায়নি।"))
                    }
                else -> flowOf(UiState.Success(emptyList()))
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val ownMemberProfile: StateFlow<Member?> = membersState
        .map { state ->
            if (state is UiState.Success) {
                state.data.firstOrNull {
                    it.email.equals(currentUserEmail, ignoreCase = true)
                }
            } else {
                null
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = null
        )

    // Transactions (Admin & Member read society ledger; Admin edits)
    val transactionsState: StateFlow<UiState<List<LedgerTransaction>>> = _userRole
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

    val fundSummary: StateFlow<FundSummary> = transactionsState
        .map { state ->
            if (state is UiState.Success) {
                var totalIncome = 0L
                var totalExpense = 0L
                var incomeCount = 0
                var expenseCount = 0
                state.data.forEach { tx ->
                    if (tx.incomeType) {
                        totalIncome += tx.amount
                        incomeCount++
                    } else {
                        totalExpense += tx.amount
                        expenseCount++
                    }
                }
                FundSummary(
                    totalIncome = totalIncome,
                    totalExpense = totalExpense,
                    currentBalance = totalIncome - totalExpense,
                    incomeCount = incomeCount,
                    expenseCount = expenseCount
                )
            } else {
                FundSummary()
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = FundSummary()
        )

    // Polls
    val pollsState: StateFlow<UiState<List<Poll>>> = _userRole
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

    init {
        refreshRole()
    }

    fun refreshRole() {
        viewModelScope.launch {
            _isRefreshingRole.value = true
            try {
                val resolved = repository.resolveUserRole(
                    uid = currentUserId,
                    email = currentUserEmail,
                    emailVerified = currentUserEmailVerified
                )
                _userRole.value = resolved
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Role check failed", e)
                _userRole.value = UserRole.PENDING
            } finally {
                _isRefreshingRole.value = false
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
        monthlyTarget: Long,
        totalDeposited: Long,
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
                monthlyTarget = monthlyTarget,
                totalDeposited = totalDeposited,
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
            val result = repository.deleteMember(member)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("সদস্য মুছে ফেলা হয়েছে।")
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
        dateMillis: Long,
        linkedMember: Member?,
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
                dateMillis = dateMillis,
                linkedMember = linkedMember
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
            val result = repository.deleteTransaction(tx)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("হিসাব মুছে ফেলা হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "হিসাব মোছা যায়নি।")
            }
        }
    }

    // --- Polls ---
    fun createPoll(question: String, options: List<String>, onComplete: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createPoll(question, options)
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("নতুন পোল তৈরি হয়েছে।")
                onComplete()
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "পোল তৈরি করা যায়নি।")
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

    private companion object {
        const val TAG = "SomitiVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}

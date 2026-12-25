package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.HowToVote
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HowToVote
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.LedgerTransaction
import com.example.data.Member
import com.example.data.SomitiRepository
import com.example.data.UiState
import com.example.data.UserRole
import com.example.data.toBengaliDigits
import com.example.ui.SomitiViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.PendingApprovalScreen
import com.example.ui.auth.signOutUser
import com.example.ui.screens.CreatePollSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.MemberDetailSheet
import com.example.ui.screens.MemberEditorSheet
import com.example.ui.screens.MembersScreen
import com.example.ui.screens.PollsScreen
import com.example.ui.screens.SocietySettingsSheet
import com.example.ui.screens.TransactionEditorSheet
import com.example.ui.theme.SomitiKhataTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(
    val route: String,
    val adminLabel: String,
    val memberLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", "হোম", "হোম", Icons.Rounded.Home, Icons.Outlined.Home),
    LEDGER("ledger", "আয়-ব্যয়", "আয়-ব্যয়", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    MEMBERS("members", "সদস্য", "আমার হিসাব", Icons.Rounded.Groups, Icons.Outlined.Groups),
    POLLS("polls", "পোল", "পোল", Icons.Rounded.HowToVote, Icons.Outlined.HowToVote)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SomitiKhataTheme {
                SomitiRootApp()
            }
        }
    }
}

@Composable
private fun SomitiRootApp() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedSomitiShell(user = user)
        }
    }
}

@Composable
private fun AuthenticatedSomitiShell(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: SomitiViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                val repository = SomitiRepository(db, Firebase.auth)
                SomitiViewModel(
                    repository = repository,
                    currentUserId = user.uid,
                    currentUserEmail = user.email.orEmpty(),
                    currentUserEmailVerified = user.isEmailVerified,
                    currentUserDisplayName = user.displayName.orEmpty()
                )
            }
        }
    )

    val userRole by viewModel.userRole.collectAsStateWithLifecycle()
    val isRefreshingRole by viewModel.isRefreshingRole.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val membersUiState by viewModel.membersState.collectAsStateWithLifecycle()
    val ownMember by viewModel.ownMemberProfile.collectAsStateWithLifecycle()
    val transactionsUiState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val fundSummary by viewModel.fundSummary.collectAsStateWithLifecycle()
    val pollsUiState by viewModel.pollsState.collectAsStateWithLifecycle()
    val pollVotesMap by viewModel.pollVotesMap.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    when (userRole) {
        UserRole.CHECKING -> {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
        UserRole.PENDING -> {
            PendingApprovalScreen(
                settings = settings,
                userEmail = user.email.orEmpty(),
                isRefreshing = isRefreshingRole,
                onRefreshClick = { viewModel.refreshRole() },
                onSignOutClick = {
                    signOutUser(credentialManager, scope)
                }
            )
        }
        UserRole.ADMIN, UserRole.MEMBER -> {
            val isAdmin = userRole == UserRole.ADMIN
            val members = (membersUiState as? UiState.Success)?.data.orEmpty()
            val transactions = (transactionsUiState as? UiState.Success)?.data.orEmpty()
            val polls = (pollsUiState as? UiState.Success)?.data.orEmpty()

            var currentTab by remember { mutableStateOf(AppTab.HOME) }
            var showSettingsSheet by remember { mutableStateOf(false) }
            var showTxSheet by remember { mutableStateOf(false) }
            var editingTx by remember { mutableStateOf<LedgerTransaction?>(null) }
            var depositMember by remember { mutableStateOf<Member?>(null) }
            var showMemberEditor by remember { mutableStateOf(false) }
            var editingMember by remember { mutableStateOf<Member?>(null) }
            var selectedMemberDetail by remember { mutableStateOf<Member?>(null) }
            var showCreatePollSheet by remember { mutableStateOf(false) }

            BackHandler(enabled = currentTab != AppTab.HOME) {
                currentTab = AppTab.HOME
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useNavRail) {
                            NavigationBar(
                                windowInsets = WindowInsets.navigationBars,
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    val label = if (isAdmin) tab.adminLabel else tab.memberLabel
                                    val icon = when {
                                        tab == AppTab.MEMBERS && !isAdmin && selected -> Icons.Rounded.Person
                                        tab == AppTab.MEMBERS && !isAdmin -> Icons.Outlined.Person
                                        selected -> tab.selectedIcon
                                        else -> tab.unselectedIcon
                                    }
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("nav_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                    ) {
                        if (useNavRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    val label = if (isAdmin) tab.adminLabel else tab.memberLabel
                                    val icon = when {
                                        tab == AppTab.MEMBERS && !isAdmin && selected -> Icons.Rounded.Person
                                        tab == AppTab.MEMBERS && !isAdmin -> Icons.Outlined.Person
                                        selected -> tab.selectedIcon
                                        else -> tab.unselectedIcon
                                    }
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = { Icon(icon, contentDescription = label) },
                                        label = { Text(label) },
                                        modifier = Modifier.testTag("rail_${tab.route}")
                                    )
                                }
                            }
                        }

                        Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                            when (currentTab) {
                                AppTab.HOME -> DashboardScreen(
                                    settings = settings,
                                    isAdmin = isAdmin,
                                    ownMember = ownMember,
                                    members = members,
                                    transactions = transactions,
                                    fundSummary = fundSummary,
                                    polls = polls,
                                    onOpenSettings = { showSettingsSheet = true },
                                    onNavigateToLedger = { currentTab = AppTab.LEDGER },
                                    onNavigateToMembers = { currentTab = AppTab.MEMBERS },
                                    onNavigateToPolls = { currentTab = AppTab.POLLS },
                                    onQuickAddIncome = {
                                        editingTx = null
                                        depositMember = null
                                        showTxSheet = true
                                    },
                                    onQuickAddMember = {
                                        editingMember = null
                                        showMemberEditor = true
                                    },
                                    onQuickCreatePoll = { showCreatePollSheet = true },
                                    onTransactionClick = { tx ->
                                        editingTx = tx
                                        depositMember = null
                                        showTxSheet = true
                                    }
                                )
                                AppTab.LEDGER -> LedgerScreen(
                                    isAdmin = isAdmin,
                                    currentUserEmail = user.email.orEmpty(),
                                    transactions = transactions,
                                    fundSummary = fundSummary,
                                    onAddClick = {
                                        editingTx = null
                                        depositMember = null
                                        showTxSheet = true
                                    },
                                    onTransactionClick = { tx ->
                                        editingTx = tx
                                        depositMember = null
                                        showTxSheet = true
                                    }
                                )
                                AppTab.MEMBERS -> MembersScreen(
                                    isAdmin = isAdmin,
                                    members = members,
                                    ownMember = ownMember,
                                    transactions = transactions,
                                    onAddMemberClick = {
                                        editingMember = null
                                        showMemberEditor = true
                                    },
                                    onMemberClick = { member ->
                                        selectedMemberDetail = member
                                    }
                                )
                                AppTab.POLLS -> PollsScreen(
                                    isAdmin = isAdmin,
                                    currentUserId = user.uid,
                                    polls = polls,
                                    pollVotesMap = pollVotesMap,
                                    onCreatePollClick = { showCreatePollSheet = true },
                                    onVoteClick = { pollId, idx ->
                                        viewModel.castVote(pollId, idx)
                                    },
                                    onTogglePollStatus = { poll ->
                                        viewModel.togglePollStatus(poll)
                                    },
                                    onDeletePoll = { pollId ->
                                        viewModel.deletePoll(pollId)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (showSettingsSheet) {
                SocietySettingsSheet(
                    isAdmin = isAdmin,
                    settings = settings,
                    userEmail = user.email.orEmpty(),
                    isBusy = isBusy,
                    onDismiss = { showSettingsSheet = false },
                    onSaveSettings = { name, tagline, address, logoBase64 ->
                        viewModel.updateSocietySettings(name, tagline, address, logoBase64) {
                            showSettingsSheet = false
                        }
                    },
                    onSignOut = {
                        showSettingsSheet = false
                        signOutUser(credentialManager, scope)
                    }
                )
            }

            if (showTxSheet && isAdmin) {
                TransactionEditorSheet(
                    existingTx = editingTx,
                    preselectedMember = depositMember,
                    members = members,
                    isBusy = isBusy,
                    onDismiss = {
                        showTxSheet = false
                        editingTx = null
                        depositMember = null
                    },
                    onSave = { type, category, title, amount, dateMillis, linkedMember ->
                        viewModel.saveTransaction(
                            existingTx = editingTx,
                            type = type,
                            category = category,
                            title = title,
                            amount = amount,
                            dateMillis = dateMillis,
                            linkedMember = linkedMember
                        ) {
                            showTxSheet = false
                            editingTx = null
                            depositMember = null
                        }
                    },
                    onDelete = { tx ->
                        viewModel.deleteTransaction(tx) {
                            showTxSheet = false
                            editingTx = null
                            depositMember = null
                        }
                    }
                )
            }

            selectedMemberDetail?.let { member ->
                val latestMember = members.firstOrNull { it.id == member.id } ?: member
                MemberDetailSheet(
                    member = latestMember,
                    transactions = transactions,
                    onDismiss = { selectedMemberDetail = null },
                    onEditClick = { m ->
                        selectedMemberDetail = null
                        editingMember = m
                        showMemberEditor = true
                    },
                    onAddDepositClick = { m ->
                        selectedMemberDetail = null
                        editingTx = null
                        depositMember = m
                        showTxSheet = true
                    },
                    onDeleteClick = { m ->
                        viewModel.deleteMember(m) {
                            selectedMemberDetail = null
                        }
                    }
                )
            }

            if (showMemberEditor && isAdmin) {
                val nextCode = "SM-${(members.size + 1).toString().padStart(3, '0')}"
                MemberEditorSheet(
                    existingMember = editingMember,
                    suggestedCode = nextCode,
                    isBusy = isBusy,
                    onDismiss = {
                        showMemberEditor = false
                        editingMember = null
                    },
                    onSave = { code, name, email, phone, desig, target, deposited, status, note ->
                        viewModel.saveMember(
                            existingMember = editingMember,
                            memberCode = code,
                            fullName = name,
                            email = email,
                            phone = phone,
                            designation = desig,
                            monthlyTarget = target,
                            totalDeposited = deposited,
                            status = status,
                            note = note
                        ) {
                            showMemberEditor = false
                            editingMember = null
                        }
                    }
                )
            }

            if (showCreatePollSheet && isAdmin) {
                CreatePollSheet(
                    isBusy = isBusy,
                    onDismiss = { showCreatePollSheet = false },
                    onCreate = { question, options ->
                        viewModel.createPoll(question, options) {
                            showCreatePollSheet = false
                        }
                    }
                )
            }
        }
    }
}

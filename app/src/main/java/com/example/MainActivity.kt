package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.isSystemInDarkTheme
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
import android.content.Intent
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AuthGateState
import com.example.data.LedgerTransaction
import com.example.data.Member
import com.example.data.MemberPaymentSummary
import com.example.data.SomitiRepository
import com.example.data.UiState
import com.example.data.UserRole
import com.example.notifications.NotificationHelper
import com.example.ui.SessionPreferences
import com.example.ui.SomitiViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.MemberAccessRequestScreen
import com.example.ui.auth.MemberPasswordUnlockScreen
import com.example.ui.auth.WaitingForApprovalScreen
import com.example.ui.auth.signOutUser
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LanguagePreferences
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsFor
import com.example.ui.components.EditFundSummarySheet
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.CreatePollSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.LoginApprovalsScreen
import com.example.ui.screens.MemberDetailSheet
import com.example.ui.screens.MemberEditorSheet
import com.example.ui.screens.MembersScreen
import com.example.ui.screens.PaymentScreen
import com.example.ui.screens.PollsScreen
import com.example.ui.screens.RulesScreen
import com.example.ui.screens.SocietySettingsSheet
import com.example.ui.screens.TransactionEditorSheet
import com.example.ui.theme.SomitiKhataTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.google.firebase.firestore.firestoreSettings
import kotlinx.coroutines.launch
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarResult
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.data.CelebrationPreferences
import com.example.data.SomitiExtensionsRepository
import com.example.ui.components.CelebrationOverlay
import com.example.ui.screens.ContactsBottomSheet
import com.example.ui.screens.InvestmentsScreen
import com.example.ui.screens.MyAccountScreen
import com.example.ui.screens.ProposedInvestmentsScreen
import androidx.compose.animation.AnimatedContent
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.example.ui.components.AppMotion
import com.example.ui.components.LiquidGlassSurface
import com.example.ui.components.pressBounce
import com.example.ui.components.rememberScrollControlVisibilityState
import com.example.ui.theme.LocalAppColors
import com.example.ui.screens.RankingScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.GlassDarkBorder
import com.example.ui.theme.GlassDarkSurface
import com.example.ui.theme.GlassLightBorder
import com.example.ui.theme.GlassLightSurface
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.ThemePreferences
import kotlinx.coroutines.withTimeoutOrNull

private enum class AppTab(
    val route: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("home", Icons.Rounded.Home, Icons.Outlined.Home),
    LEDGER("ledger", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    MEMBERS("members", Icons.Rounded.Groups, Icons.Outlined.Groups),
    PAYMENT("payment", Icons.Rounded.Payments, Icons.Outlined.Payments),
    MY_ACCOUNT("my_account", Icons.Rounded.Person, Icons.Outlined.Person)
}

class MainActivity : ComponentActivity() {
    private val navTargetState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        preferHighestRefreshRate()
        NotificationHelper.ensureChannel(this)
        NotificationHelper.scheduleDailyPaymentCheck(this)
        navTargetState.value = intent?.getStringExtra(NotificationHelper.EXTRA_NAV_TARGET)
        setContent {
            val langPrefs = remember { LanguagePreferences(applicationContext) }
            val themePrefs = remember { ThemePreferences(applicationContext) }
            val currentLanguage by langPrefs.language.collectAsStateWithLifecycle()
            val currentThemeMode by themePrefs.themeMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val resolvedDarkTheme = when (currentThemeMode) {
                AppThemeMode.DARK -> true
                AppThemeMode.LIGHT -> false
                AppThemeMode.SYSTEM -> systemDark
            }
            // Keep system bar icon color strictly matched to the active app theme (#7)
            LaunchedEffect(resolvedDarkTheme) {
                if (resolvedDarkTheme) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        ),
                        navigationBarStyle = SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    )
                }
            }
            CompositionLocalProvider(LocalAppStrings provides stringsFor(currentLanguage)) {
                SomitiKhataTheme(
                    language = currentLanguage,
                    themeMode = currentThemeMode,
                    darkTheme = resolvedDarkTheme
                ) {
                    SomitiRootApp(
                        currentLanguage = currentLanguage,
                        currentThemeMode = currentThemeMode,
                        pendingNavTarget = navTargetState.value,
                        onConsumeNavTarget = { navTargetState.value = null },
                        onLanguageChange = { langPrefs.setLanguage(it) },
                        onThemeModeChange = { themePrefs.setThemeMode(it) }
                    )
                }
            }
        }
    }

    /** Gently request the display's highest refresh rate matching current resolution (60/90/120Hz). */
    private fun preferHighestRefreshRate() {
        runCatching {
            val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return
            val active = currentDisplay.mode
            val bestMode = currentDisplay.supportedModes
                .filter { it.physicalWidth == active.physicalWidth && it.physicalHeight == active.physicalHeight }
                .maxByOrNull { it.refreshRate }
                ?: return
            if (bestMode.modeId != active.modeId) {
                val params = window.attributes
                params.preferredDisplayModeId = bestMode.modeId
                window.attributes = params
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(NotificationHelper.EXTRA_NAV_TARGET)?.let { target ->
            navTargetState.value = target
        }
    }
}

@Composable
private fun SomitiRootApp(
    currentLanguage: AppLanguage,
    currentThemeMode: AppThemeMode,
    pendingNavTarget: String?,
    onConsumeNavTarget: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit
) {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val toggleLang: () -> Unit = {
        onLanguageChange(if (currentLanguage == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN)
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onToggleLanguage = toggleLang,
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            AuthenticatedSomitiShell(
                user = user,
                currentLanguage = currentLanguage,
                currentThemeMode = currentThemeMode,
                pendingNavTarget = pendingNavTarget,
                onConsumeNavTarget = onConsumeNavTarget,
                onLanguageChange = onLanguageChange,
                onThemeModeChange = onThemeModeChange,
                onToggleLanguage = toggleLang
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedSomitiShell(
    user: FirebaseUser,
    currentLanguage: AppLanguage,
    currentThemeMode: AppThemeMode,
    pendingNavTarget: String?,
    onConsumeNavTarget: () -> Unit,
    onLanguageChange: (AppLanguage) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onToggleLanguage: () -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    // Runtime notification permission request on Android 13+ (Play Policy compliant)
    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { /* Gracefully continue whether granted or denied */ }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val viewModel: SomitiViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId).apply {
                    try {
                        firestoreSettings = firestoreSettings {
                            setLocalCacheSettings(
                                persistentCacheSettings {
                                    setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                                }
                            )
                        }
                    } catch (_: IllegalStateException) {
                        // Firestore already started for this process; persistent cache stays active.
                    }
                }
                val repository = SomitiRepository(db, Firebase.auth)
                val extensionsRepo = SomitiExtensionsRepository(db, Firebase.auth)
                SomitiViewModel(
                    repository = repository,
                    currentUserId = user.uid,
                    currentUserEmail = user.email.orEmpty(),
                    currentUserEmailVerified = user.isEmailVerified,
                    currentUserDisplayName = user.displayName.orEmpty(),
                    extensionsRepository = extensionsRepo,
                    sessionPreferences = SessionPreferences(app)
                )
            }
        }
    )

    val authGateState by viewModel.authGateState.collectAsStateWithLifecycle()
    val userRole by viewModel.userRole.collectAsStateWithLifecycle()
    val isRefreshingRole by viewModel.isRefreshingRole.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val settings by viewModel.settingsState.collectAsStateWithLifecycle()
    val membersUiState by viewModel.membersState.collectAsStateWithLifecycle()
    val ownMember by viewModel.ownMemberProfile.collectAsStateWithLifecycle()
    val ownPaymentSummary by viewModel.ownPaymentSummary.collectAsStateWithLifecycle()
    val memberPaymentSummaries by viewModel.memberPaymentSummaries.collectAsStateWithLifecycle()
    val transactionsUiState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val fundSummary by viewModel.fundSummary.collectAsStateWithLifecycle()
    val societyMemberCounts by viewModel.societyMemberCounts.collectAsStateWithLifecycle()
    val pollsUiState by viewModel.pollsState.collectAsStateWithLifecycle()
    val activePolls by viewModel.activePolls.collectAsStateWithLifecycle()
    val pollVotesMap by viewModel.pollVotesMap.collectAsStateWithLifecycle()
    val rulesUiState by viewModel.rulesState.collectAsStateWithLifecycle()
    val loginRequestsUiState by viewModel.loginRequestsState.collectAsStateWithLifecycle()
    val pendingLoginRequests by viewModel.pendingLoginRequests.collectAsStateWithLifecycle()
    val auditLogsUiState by viewModel.auditLogsState.collectAsStateWithLifecycle()
    val contactsUiState by viewModel.contactsState.collectAsStateWithLifecycle()
    val paymentMethodsUiState by viewModel.paymentMethodsState.collectAsStateWithLifecycle()
    val paymentSubmissionsUiState by viewModel.paymentSubmissionsState.collectAsStateWithLifecycle()
    val pendingPaymentSubmissions by viewModel.pendingPaymentSubmissions.collectAsStateWithLifecycle()
    val publicMembers by viewModel.publicMembersState.collectAsStateWithLifecycle()
    val investments by viewModel.investmentsState.collectAsStateWithLifecycle()
    val proposedInvestments by viewModel.proposedInvestmentsState.collectAsStateWithLifecycle()
    val rankings by viewModel.memberRankings.collectAsStateWithLifecycle()
    val rankBoardEntries by viewModel.rankBoardEntries.collectAsStateWithLifecycle()
    val loanTransactions by viewModel.loanTransactions.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // 5-second Undo Snackbar for soft-deleted Members, Transactions, Investments, and Proposals (#13)
    LaunchedEffect(viewModel, currentLanguage) {
        viewModel.undoEvents.collect { action ->
            val msg = if (currentLanguage == AppLanguage.EN) action.labelEn else action.labelBn
            val undoLabel = if (currentLanguage == AppLanguage.EN) "Undo" else "ফিরিয়ে আনুন"
            val result = withTimeoutOrNull(5_000L) {
                snackbarHostState.showSnackbar(
                    message = msg,
                    actionLabel = undoLabel,
                    duration = SnackbarDuration.Indefinite
                )
            }
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.performUndo(action)
            } else {
                snackbarHostState.currentSnackbarData?.dismiss()
            }
        }
    }

    // Automatic payment reminder / warning / flat ৳100 fine notification trigger for Members
    LaunchedEffect(userRole, ownPaymentSummary, currentLanguage) {
        val summary = ownPaymentSummary
        if (userRole == UserRole.MEMBER && summary != null) {
            NotificationHelper.checkAndNotifyPaymentStatus(context, summary, currentLanguage)
        }
    }

    // Automatic notification when Admin publishes a new active poll or reminds non-voters (#30)
    LaunchedEffect(userRole, activePolls, pollVotesMap, currentLanguage) {
        if (userRole == UserRole.MEMBER && activePolls.isNotEmpty()) {
            val votedPollIds = pollVotesMap.entries
                .filter { (_, votes) -> votes.any { it.voterUid == user.uid } }
                .map { it.key }
                .toSet()
            NotificationHelper.notifyNewActivePolls(
                context = context,
                activePolls = activePolls,
                votedPollIds = votedPollIds,
                language = currentLanguage
            )
        }
    }

    // Automatic notification when a member submits a login request or password reset (Admin)
    LaunchedEffect(userRole, pendingLoginRequests, currentLanguage) {
        if (userRole == UserRole.ADMIN && pendingLoginRequests.isNotEmpty()) {
            NotificationHelper.notifyPendingLoginRequests(context, pendingLoginRequests, currentLanguage)
        }
    }

    val performSignOut: () -> Unit = {
        scope.launch {
            viewModel.logLogout()
            signOutUser(credentialManager, scope)
        }
    }

    when (val gate = authGateState) {
        AuthGateState.Checking -> {
            Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
        is AuthGateState.NeedsAccessRequest -> {
            MemberAccessRequestScreen(
                settings = settings,
                googleEmail = user.email.orEmpty(),
                displayName = user.displayName.orEmpty(),
                rejectedRequest = gate.rejectedRequest,
                isBusy = isBusy,
                onToggleLanguage = onToggleLanguage,
                onSubmit = { isResubmit, name, code, email, phone, password, onErr, onSuccess ->
                    viewModel.submitLoginRequest(
                        isResubmit = isResubmit,
                        memberName = name,
                        memberCode = code,
                        emailInput = email,
                        phoneInput = phone,
                        password = password,
                        onError = onErr,
                        onSuccess = onSuccess
                    )
                },
                onSignOut = performSignOut
            )
        }
        is AuthGateState.PendingApproval -> {
            WaitingForApprovalScreen(
                settings = settings,
                request = gate.request,
                isRefreshing = isRefreshingRole,
                onToggleLanguage = onToggleLanguage,
                onRefreshClick = { viewModel.refreshRole() },
                onSignOut = performSignOut
            )
        }
        is AuthGateState.NeedsPasswordUnlock -> {
            MemberPasswordUnlockScreen(
                settings = settings,
                request = gate.request,
                isBusy = isBusy,
                onToggleLanguage = onToggleLanguage,
                onUnlock = { identifier, password, onErr ->
                    viewModel.verifyPasswordAndUnlock(
                        request = gate.request,
                        identifierInput = identifier,
                        password = password,
                        onError = onErr,
                        onUnlocked = {}
                    )
                },
                onRequestReset = { identifier, newPassword, onErr, onSuccess ->
                    viewModel.submitPasswordResetRequest(
                        request = gate.request,
                        identifierInput = identifier,
                        newPassword = newPassword,
                        onError = onErr,
                        onSuccess = onSuccess
                    )
                },
                onSignOut = performSignOut
            )
        }
        AuthGateState.Admin, is AuthGateState.ApprovedMember -> {
            val isAdmin = gate is AuthGateState.Admin
            val members = (membersUiState as? UiState.Success)?.data.orEmpty()
            val transactions = (transactionsUiState as? UiState.Success)?.data.orEmpty()
            val polls = (pollsUiState as? UiState.Success)?.data.orEmpty()
            val rules = (rulesUiState as? UiState.Success)?.data.orEmpty()
            val loginRequests = (loginRequestsUiState as? UiState.Success)?.data.orEmpty()
            val auditLogs = (auditLogsUiState as? UiState.Success)?.data.orEmpty()
            val contacts = (contactsUiState as? UiState.Success)?.data.orEmpty()
            val paymentMethods = (paymentMethodsUiState as? UiState.Success)?.data.orEmpty()
            val paymentSubmissions = (paymentSubmissionsUiState as? UiState.Success)?.data.orEmpty()

            var currentTab by remember { mutableStateOf(AppTab.HOME) }
            var showSettingsSheet by remember { mutableStateOf(false) }
            var showContactsSheet by remember { mutableStateOf(false) }
            var showRulesScreen by remember { mutableStateOf(false) }
            var showApprovalsScreen by remember { mutableStateOf(false) }
            var showPollsScreen by remember { mutableStateOf(false) }
            var showInvestmentsScreen by remember { mutableStateOf(false) }
            var showProposedInvestmentsScreen by remember { mutableStateOf(false) }
            var showRankingScreen by remember { mutableStateOf(false) }
            var showEditFundSheet by remember { mutableStateOf(false) }

            // One-time celebration overlay for newly approved member payment (#27)
            var celebrationSubmission by remember { mutableStateOf<com.example.data.PaymentSubmission?>(null) }
            LaunchedEffect(isAdmin, paymentSubmissions) {
                if (!isAdmin && celebrationSubmission == null) {
                    val newlyApproved = paymentSubmissions.firstOrNull { sub ->
                        sub.approvedStatus &&
                            sub.id.isNotBlank() &&
                            !CelebrationPreferences.hasSeen(context, sub.id)
                    }
                    if (newlyApproved != null) {
                        celebrationSubmission = newlyApproved
                    }
                }
            }

            // Handle tapping a Payment or Poll notification directly
            LaunchedEffect(pendingNavTarget) {
                when (pendingNavTarget) {
                    NotificationHelper.NAV_TARGET_PAYMENT -> {
                        showRulesScreen = false
                        showApprovalsScreen = false
                        showPollsScreen = false
                        showInvestmentsScreen = false
                        showProposedInvestmentsScreen = false
                        showRankingScreen = false
                        showSettingsSheet = false
                        currentTab = AppTab.PAYMENT
                        onConsumeNavTarget()
                    }
                    NotificationHelper.NAV_TARGET_POLLS -> {
                        showRulesScreen = false
                        showApprovalsScreen = false
                        showInvestmentsScreen = false
                        showProposedInvestmentsScreen = false
                        showRankingScreen = false
                        showSettingsSheet = false
                        showPollsScreen = true
                        onConsumeNavTarget()
                    }
                }
            }
            var showTxSheet by remember { mutableStateOf(false) }
            var txInitialType by remember { mutableStateOf("income") }
            var editingTx by remember { mutableStateOf<LedgerTransaction?>(null) }
            var depositMember by remember { mutableStateOf<Member?>(null) }
            var depositPaymentSummary by remember { mutableStateOf<MemberPaymentSummary?>(null) }
            var showMemberEditor by remember { mutableStateOf(false) }
            var editingMember by remember { mutableStateOf<Member?>(null) }
            var selectedMemberDetail by remember { mutableStateOf<Member?>(null) }
            var showCreatePollSheet by remember { mutableStateOf(false) }

            val anyOverlayOpen = showRulesScreen || showApprovalsScreen || showPollsScreen ||
                showInvestmentsScreen || showProposedInvestmentsScreen || showRankingScreen || showSettingsSheet

            BackHandler(enabled = currentTab != AppTab.HOME && !anyOverlayOpen) {
                currentTab = AppTab.HOME
            }

            fun tabLabel(tab: AppTab): String = when (tab) {
                AppTab.HOME -> s.navHome
                AppTab.LEDGER -> s.navLedger
                AppTab.MEMBERS -> s.navMembers
                AppTab.PAYMENT -> s.navPayment
                AppTab.MY_ACCOUNT -> s.navMyAccount
            }

            val isDark = LocalIsDarkTheme.current
            val glassBg = if (isDark) GlassDarkSurface else GlassLightSurface
            val glassBorder = if (isDark) GlassDarkBorder else GlassLightBorder
            val scrollControlState = rememberScrollControlVisibilityState()
            LaunchedEffect(currentTab) {
                scrollControlState.show()
            }

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = {
                        SnackbarHost(
                            hostState = snackbarHostState,
                            modifier = Modifier.padding(bottom = if (useNavRail) 0.dp else 82.dp)
                        )
                    }
                ) { innerPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding())
                            .nestedScroll(scrollControlState.nestedScrollConnection)
                    ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                            if (useNavRail) {
                                NavigationRail(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                                ) {
                                    AppTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        val label = tabLabel(tab)
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { currentTab = tab },
                                            icon = {
                                                Icon(
                                                    if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = label
                                                )
                                            },
                                            label = { Text(label) },
                                            modifier = Modifier.testTag("rail_${tab.route}")
                                        )
                                    }
                                }
                            }

                            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                                AnimatedContent(
                                    targetState = currentTab,
                                    transitionSpec = {
                                        AppMotion.screenTransform(forward = targetState.ordinal >= initialState.ordinal)
                                    },
                                    label = "main_tab_transition"
                                ) { activeTab ->
                                    when (activeTab) {
                                        AppTab.HOME -> DashboardScreen(
                                            settings = settings,
                                            isAdmin = isAdmin,
                                            currentUserId = user.uid,
                                            userDisplayName = user.displayName.orEmpty(),
                                            ownMember = ownMember,
                                            ownPaymentSummary = ownPaymentSummary,
                                            members = members,
                                            memberPaymentSummaries = memberPaymentSummaries,
                                            transactions = transactions,
                                            fundSummary = fundSummary,
                                            societyActiveMembersCount = societyMemberCounts.first,
                                            societyOverdueCount = societyMemberCounts.second,
                                            polls = polls,
                                            pollVotesMap = pollVotesMap,
                                            proposedInvestments = proposedInvestments,
                                            pendingApprovalCount = if (isAdmin) pendingLoginRequests.size else 0,
                                            pendingPaymentCount = if (isAdmin) pendingPaymentSubmissions.size else 0,
                                            showFloatingControls = scrollControlState.isVisible,
                                            onOpenApprovals = { showApprovalsScreen = true },
                                            onOpenRules = { showRulesScreen = true },
                                            onOpenRanking = { showRankingScreen = true },
                                            onOpenInvestments = { showInvestmentsScreen = true },
                                            onOpenProposedInvestments = { showProposedInvestmentsScreen = true },
                                            onToggleLanguage = onToggleLanguage,
                                            onOpenSettings = { showSettingsSheet = true },
                                            onNavigateToLedger = { currentTab = AppTab.LEDGER },
                                            onNavigateToMembers = { currentTab = AppTab.MEMBERS },
                                            onNavigateToPayment = { currentTab = AppTab.PAYMENT },
                                            onNavigateToPolls = { showPollsScreen = true },
                                            onQuickAddIncome = {
                                                editingTx = null
                                                txInitialType = "income"
                                                depositMember = null
                                                depositPaymentSummary = null
                                                showTxSheet = true
                                            },
                                            onQuickAddExpense = {
                                                editingTx = null
                                                txInitialType = "expense"
                                                depositMember = null
                                                depositPaymentSummary = null
                                                showTxSheet = true
                                            },
                                            onEditFundSummary = { showEditFundSheet = true },
                                            onQuickAddMember = {
                                                editingMember = null
                                                showMemberEditor = true
                                            },
                                            onQuickCreatePoll = { showCreatePollSheet = true },
                                            onVoteClick = { pollId, idx ->
                                                viewModel.castVote(pollId, idx)
                                            },
                                            onTransactionClick = { tx ->
                                                editingTx = tx
                                                txInitialType = tx.type
                                                depositMember = null
                                                depositPaymentSummary = null
                                                showTxSheet = true
                                            }
                                        )
                                        AppTab.LEDGER -> LedgerScreen(
                                            isAdmin = isAdmin,
                                            currentUserEmail = user.email.orEmpty(),
                                            transactions = transactions,
                                            fundSummary = fundSummary,
                                            isBusy = isBusy,
                                            onRecordLoanReturn = { tx, amt -> viewModel.recordLoanReturn(tx, amt) },
                                            onAddClick = {
                                                editingTx = null
                                                txInitialType = "income"
                                                depositMember = null
                                                depositPaymentSummary = null
                                                showTxSheet = true
                                            },
                                            onTransactionClick = { tx ->
                                                editingTx = tx
                                                txInitialType = tx.type
                                                depositMember = null
                                                depositPaymentSummary = null
                                                showTxSheet = true
                                            }
                                        )
                                        AppTab.MEMBERS -> MembersScreen(
                                            isAdmin = isAdmin,
                                            members = members,
                                            publicMembers = publicMembers,
                                            rankings = rankings,
                                            ownMember = ownMember,
                                            ownPaymentSummary = ownPaymentSummary,
                                            memberPaymentSummaries = memberPaymentSummaries,
                                            transactions = transactions,
                                            onAddMemberClick = {
                                                editingMember = null
                                                showMemberEditor = true
                                            },
                                            onMemberClick = { member ->
                                                selectedMemberDetail = member
                                            },
                                            onUpdateProfilePhoto = { memberId, b64, onSuccess, onError ->
                                                viewModel.updateOwnProfilePhoto(memberId, b64, onSuccess, onError)
                                            }
                                        )
                                        AppTab.PAYMENT -> PaymentScreen(
                                            isAdmin = isAdmin,
                                            paymentMethods = paymentMethods,
                                            submissions = paymentSubmissions,
                                            ownPaymentSummary = ownPaymentSummary,
                                            isBusy = isBusy,
                                            onSaveMethod = { existing, type, label, accName, accNum, branch, instruction, order, onDone ->
                                                viewModel.savePaymentMethod(
                                                    existing, type, label, accName, accNum, branch, instruction, order, onDone
                                                )
                                            },
                                            onDeleteMethod = { id -> viewModel.deletePaymentMethod(id) },
                                            onSubmitProof = { method, customLabel, paymentKind, amount, fine, txId, sender, note, screenshotBase64, onDone ->
                                                viewModel.submitPaymentProof(
                                                    method, customLabel, paymentKind, amount, fine, txId, sender, note, screenshotBase64, onDone
                                                )
                                            },
                                            onApproveSubmission = { sub -> viewModel.approvePaymentSubmission(sub) },
                                            onRejectSubmission = { sub, reason -> viewModel.rejectPaymentSubmission(sub, reason) }
                                        )
                                        AppTab.MY_ACCOUNT -> MyAccountScreen(
                                            isAdmin = isAdmin,
                                            ownMember = ownMember,
                                            userDisplayName = user.displayName.orEmpty(),
                                            userEmail = user.email.orEmpty(),
                                            paymentSummary = ownPaymentSummary,
                                            ownRanking = rankings.firstOrNull { it.memberId == ownMember?.id },
                                            transactions = transactions,
                                            submissions = paymentSubmissions,
                                            onOpenSettings = { showSettingsSheet = true },
                                            onOpenRules = { showRulesScreen = true },
                                            onOpenPayment = { currentTab = AppTab.PAYMENT },
                                            onOpenRanking = { showRankingScreen = true },
                                            onUpdateProfilePhoto = { memberId, b64, onSuccess, onError ->
                                                viewModel.updateOwnProfilePhoto(memberId, b64, onSuccess, onError)
                                            }
                                        )
                                    }
                                }
                            }
                        }

                        // High-contrast, modern elevated Contact Trigger (replaces faint Liquid Glass)
                        AnimatedVisibility(
                            visible = scrollControlState.isVisible,
                            enter = AppMotion.floatingEnter,
                            exit = AppMotion.floatingExit,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .navigationBarsPadding()
                                .padding(end = 16.dp, bottom = if (useNavRail) 20.dp else 88.dp)
                        ) {
                            Surface(
                                onClick = { showContactsSheet = true },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                                shadowElevation = 10.dp,
                                modifier = Modifier
                                    .size(52.dp)
                                    .pressBounce(0.92f)
                                    .testTag("floating_contact_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.Call,
                                        contentDescription = s.navContact,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }

                        // Translucent Liquid Glass Floating Bottom Navigation Bar (#17)
                        if (!useNavRail) {
                            Surface(
                                shape = RoundedCornerShape(28.dp),
                                color = glassBg,
                                border = BorderStroke(1.dp, glassBorder),
                                shadowElevation = 14.dp,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .fillMaxWidth()
                                    .height(66.dp)
                                    .testTag("liquid_glass_nav_bar")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(horizontal = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    AppTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        val label = tabLabel(tab)
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(54.dp)
                                                .clip(RoundedCornerShape(20.dp))
                                                .background(
                                                    if (selected) MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.24f else 0.14f)
                                                    else Color.Transparent
                                                )
                                                .clickable { currentTab = tab }
                                                .testTag("nav_${tab.route}")
                                        ) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = label,
                                                tint = if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                text = label,
                                                fontSize = 10.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) MaterialTheme.colorScheme.primary
                                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (showContactsSheet) {
                ContactsBottomSheet(
                    isAdmin = isAdmin,
                    contacts = contacts,
                    isBusy = isBusy,
                    onSaveContact = { existing, name, desig, phone, waPhone, order, photoBase64, onDone ->
                        viewModel.saveContact(existing, name, desig, phone, waPhone, order, photoBase64, onDone)
                    },
                    onDeleteContact = { id -> viewModel.deleteContact(id) },
                    onDismiss = { showContactsSheet = false }
                )
            }

            AnimatedVisibility(
                visible = showSettingsSheet,
                enter = AppMotion.overlayEnter,
                exit = AppMotion.overlayExit
            ) {
                SocietySettingsSheet(
                    isAdmin = isAdmin,
                    settings = settings,
                    userEmail = user.email.orEmpty(),
                    currentLanguage = currentLanguage,
                    onLanguageChange = onLanguageChange,
                    currentThemeMode = currentThemeMode,
                    onThemeModeChange = onThemeModeChange,
                    ownMember = ownMember,
                    isBusy = isBusy,
                    pendingApprovalCount = if (isAdmin) pendingLoginRequests.size else 0,
                    onDismiss = { showSettingsSheet = false },
                    onOpenRules = {
                        showSettingsSheet = false
                        showRulesScreen = true
                    },
                    onOpenContact = {
                        showSettingsSheet = false
                        showContactsSheet = true
                    },
                    onOpenPayment = {
                        showSettingsSheet = false
                        currentTab = AppTab.PAYMENT
                    },
                    onOpenPolls = {
                        showSettingsSheet = false
                        showPollsScreen = true
                    },
                    onOpenApprovals = {
                        showSettingsSheet = false
                        showApprovalsScreen = true
                    },
                    onUpdateProfilePhoto = { memberId, b64, onSuccess, onError ->
                        viewModel.updateOwnProfilePhoto(memberId, b64, onSuccess, onError)
                    },
                    onChangePassword = { currentPw, newPw, onErr, onSuccess ->
                        viewModel.changeOwnPassword(currentPw, newPw, onErr, onSuccess)
                    },
                    onBuildBackupJson = { viewModel.buildBackupJson() },
                    onRestoreBackup = { parsed -> viewModel.restoreFromBackup(parsed) },
                    onStatusMessage = { msg -> viewModel.postMessage(msg) },
                    onSaveSettings = { name, tagline, address, logoBase64 ->
                        viewModel.updateSocietySettings(name, tagline, address, logoBase64) {
                            showSettingsSheet = false
                        }
                    },
                    onSignOut = {
                        showSettingsSheet = false
                        performSignOut()
                    }
                )
            }

            AnimatedVisibility(
                visible = showInvestmentsScreen,
                enter = AppMotion.overlayEnter,
                exit = AppMotion.overlayExit
            ) {
                InvestmentsScreen(
                    investments = investments,
                    transactions = transactions,
                    totalInvestment = fundSummary.totalInvestment,
                    isAdmin = isAdmin,
                    isBusy = isBusy,
                    onSaveInvestment = { existing, type, title, amt, seller, details, agrB64, agrName, ownerB64, extraB64, extraName, dateMillis, onDone ->
                        viewModel.saveInvestment(
                            existing, type, title, amt, seller, details,
                            agrB64, agrName, ownerB64, extraB64, extraName, dateMillis, onDone
                        )
                    },
                    onArchiveInvestment = { inv -> viewModel.archiveInvestment(inv) },
                    onBack = { showInvestmentsScreen = false }
                )
            }

            AnimatedVisibility(
                visible = showProposedInvestmentsScreen,
                enter = AppMotion.overlayEnter,
                exit = AppMotion.overlayExit
            ) {
                ProposedInvestmentsScreen(
                    proposals = proposedInvestments,
                    isAdmin = isAdmin,
                    isBusy = isBusy,
                    onSaveProposal = { existing, location, type, amt, proposer, duration, profit, details, benefits, risks, img, doc, docName, status, onDone ->
                        viewModel.saveProposedInvestment(
                            existing, location, type, amt, proposer, duration,
                            profit, details, benefits, risks, img, doc, docName, status, onDone
                        )
                    },
                    onArchiveProposal = { p -> viewModel.archiveProposedInvestment(p) },
                    onBack = { showProposedInvestmentsScreen = false }
                )
            }

            AnimatedVisibility(
                visible = showRankingScreen,
                enter = AppMotion.overlayEnter,
                exit = AppMotion.overlayExit
            ) {
                RankingScreen(
                    rankBoardEntries = rankBoardEntries,
                    publicMembers = publicMembers,
                    fallbackRankings = rankings,
                    onBack = { showRankingScreen = false }
                )
            }

            // One-time Celebration Overlay on newly approved payment (#27)
            val activeCelebration = celebrationSubmission
            CelebrationOverlay(
                visible = activeCelebration != null,
                approvedAmount = activeCelebration?.amount ?: 0L,
                onDismiss = {
                    activeCelebration?.let { CelebrationPreferences.markSeen(context, it.id) }
                    celebrationSubmission = null
                }
            )

            AnimatedVisibility(
                visible = showRulesScreen,
                enter = AppMotion.overlayEnter,
                exit = AppMotion.overlayExit
            ) {
                RulesScreen(
                    isAdmin = isAdmin,
                    rules = rules,
                    isBusy = isBusy,
                    onBack = { showRulesScreen = false },
                    onSaveRule = { existingRule, title, body, category, orderIndex, onSuccess ->
                        viewModel.saveRule(
                            existingRule = existingRule,
                            title = title,
                            body = body,
                            category = category,
                            orderIndex = orderIndex,
                            onComplete = onSuccess
                        )
                    },
                    onDeleteRule = { ruleId, onSuccess ->
                        viewModel.deleteRule(ruleId = ruleId)
                        onSuccess()
                    }
                )
            }

            AnimatedVisibility(
                visible = showApprovalsScreen && isAdmin,
                enter = AppMotion.overlayEnter,
                exit = AppMotion.overlayExit
            ) {
                LoginApprovalsScreen(
                    requests = loginRequests,
                    auditLogs = auditLogs,
                    members = members,
                    isBusy = isBusy,
                    onBack = { showApprovalsScreen = false },
                    onApproveRequest = { req, member ->
                        viewModel.approveLoginRequest(req, member)
                    },
                    onRejectRequest = { req, reason ->
                        viewModel.rejectLoginRequest(req, reason)
                    },
                    onApproveReset = { req ->
                        viewModel.approvePasswordReset(req)
                    },
                    onRejectReset = { req, reason ->
                        viewModel.rejectPasswordReset(req, reason)
                    },
                    onRevokeUser = { req ->
                        viewModel.revokeApprovedUser(req)
                    }
                )
            }

            AnimatedVisibility(
                visible = showPollsScreen,
                enter = AppMotion.overlayEnter,
                exit = AppMotion.overlayExit
            ) {
                BackHandler(enabled = showPollsScreen) { showPollsScreen = false }
                Scaffold(
                    contentWindowInsets = WindowInsets.safeDrawing,
                    topBar = {
                        TopAppBar(
                            title = { Text("Poll", fontWeight = FontWeight.ExtraBold) },
                            navigationIcon = {
                                IconButton(
                                    onClick = { showPollsScreen = false },
                                    modifier = Modifier.testTag("polls_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                        contentDescription = if (currentLanguage == AppLanguage.EN) "Back" else "পেছনে"
                                    )
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(
                                containerColor = MaterialTheme.colorScheme.background
                            )
                        )
                    }
                ) { pollPadding ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(pollPadding)
                    ) {
                        PollsScreen(
                            isAdmin = isAdmin,
                            currentUserId = user.uid,
                            polls = polls,
                            pollVotesMap = pollVotesMap,
                            totalMembersCount = publicMembers.size.coerceAtLeast(members.size),
                            onCreatePollClick = { showCreatePollSheet = true },
                            onVoteClick = { pollId, idx -> viewModel.castVote(pollId, idx) },
                            onTogglePollStatus = { poll -> viewModel.togglePollStatus(poll) },
                            onRemindNonVoters = { pollId -> viewModel.remindNonVoters(pollId) },
                            onDeletePoll = { pollId -> viewModel.deletePoll(pollId) }
                        )
                    }
                }
            }

            if (showEditFundSheet && isAdmin) {
                EditFundSummarySheet(
                    summary = fundSummary,
                    isBusy = isBusy,
                    onDismiss = { showEditFundSheet = false },
                    onSave = { openingDeposit, openingExpense ->
                        viewModel.updateFundAdjustments(openingDeposit, openingExpense) {
                            showEditFundSheet = false
                        }
                    },
                    onOpenLedger = { currentTab = AppTab.LEDGER }
                )
            }

            if (showTxSheet && isAdmin) {
                TransactionEditorSheet(
                    existingTx = editingTx,
                    initialType = txInitialType,
                    preselectedMember = depositMember,
                    preselectedPaymentSummary = depositPaymentSummary,
                    members = members,
                    isBusy = isBusy,
                    onDismiss = {
                        showTxSheet = false
                        editingTx = null
                        depositMember = null
                        depositPaymentSummary = null
                    },
                    onSave = { type, category, title, amount, fineAmount, dateMillis, linkedMember, paymentMethod, receivedBy, proofBase64 ->
                        viewModel.saveTransaction(
                            existingTx = editingTx,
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
                        ) {
                            showTxSheet = false
                            editingTx = null
                            depositMember = null
                            depositPaymentSummary = null
                        }
                    },
                    onDelete = { tx ->
                        viewModel.deleteTransaction(tx) {
                            showTxSheet = false
                            editingTx = null
                            depositMember = null
                            depositPaymentSummary = null
                        }
                    }
                )
            }

            selectedMemberDetail?.let { member ->
                val latestMember = members.firstOrNull { it.id == member.id } ?: member
                MemberDetailSheet(
                    member = latestMember,
                    paymentSummary = memberPaymentSummaries[latestMember.id],
                    transactions = transactions,
                    onDismiss = { selectedMemberDetail = null },
                    onEditClick = { m ->
                        selectedMemberDetail = null
                        editingMember = m
                        showMemberEditor = true
                    },
                    onAddDepositClick = { m, summary ->
                        selectedMemberDetail = null
                        editingTx = null
                        txInitialType = "income"
                        depositMember = m
                        depositPaymentSummary = summary
                        showTxSheet = true
                    },
                    onDeleteClick = { m ->
                        viewModel.deleteMember(m) {
                            selectedMemberDetail = null
                        }
                    },
                    onUpdateProfilePhoto = { memberId, b64, onSuccess, onError ->
                        viewModel.updateOwnProfilePhoto(memberId, b64, onSuccess, onError)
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
                    onSave = { code, name, email, phone, desig, shareCount, deposited, nid, idDoc, photo, status, note ->
                        viewModel.saveMember(
                            existingMember = editingMember,
                            memberCode = code,
                            fullName = name,
                            email = email,
                            phone = phone,
                            designation = desig,
                            shareCount = shareCount,
                            totalDeposited = deposited,
                            nidOrBirthReg = nid,
                            idDocImageBase64 = idDoc,
                            photoBase64 = photo,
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
                    onCreate = { question, options, startAt, endAt ->
                        viewModel.createPoll(question, options, startAt, endAt) {
                            showCreatePollSheet = false
                        }
                    }
                )
            }
        }
    }
}

package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HowToVote
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FundSummary
import com.example.data.LedgerTransaction
import com.example.data.Member
import com.example.data.MemberPaymentSummary
import com.example.data.MonthlyPaymentStatus
import com.example.data.Poll
import com.example.data.PollVote
import com.example.data.ProposedInvestment
import com.example.data.SocietySettings
import com.example.data.formatDigits
import com.example.ui.components.AnimatedHeaderDivider
import com.example.ui.components.AppMotion
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FundManagementDashboardCard
import com.example.ui.components.MemberAvatar
import com.example.ui.components.PaymentAlertBanner
import com.example.ui.components.SocietyLogoAvatar
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.TransactionRowCard
import com.example.ui.components.pressBounce
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseCrimson
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalIsDarkTheme

@Composable
fun DashboardScreen(
    settings: SocietySettings,
    isAdmin: Boolean,
    currentUserId: String,
    userDisplayName: String = "",
    ownMember: Member?,
    ownPaymentSummary: MemberPaymentSummary?,
    members: List<Member>,
    memberPaymentSummaries: Map<String, MemberPaymentSummary>,
    transactions: List<LedgerTransaction>,
    fundSummary: FundSummary,
    societyActiveMembersCount: Int? = null,
    societyOverdueCount: Int? = null,
    polls: List<Poll>,
    pollVotesMap: Map<String, List<PollVote>>,
    proposedInvestments: List<ProposedInvestment> = emptyList(),
    pendingApprovalCount: Int = 0,
    pendingPaymentCount: Int = 0,
    showFloatingControls: Boolean = true,
    onOpenApprovals: () -> Unit = {},
    onOpenRules: () -> Unit = {},
    onOpenRanking: () -> Unit = {},
    onOpenInvestments: () -> Unit = {},
    onOpenProposedInvestments: () -> Unit = {},
    onToggleLanguage: () -> Unit,
    onOpenSettings: () -> Unit,
    onNavigateToLedger: () -> Unit,
    onNavigateToMembers: () -> Unit,
    onNavigateToPayment: () -> Unit = {},
    onNavigateToPolls: () -> Unit,
    onQuickAddIncome: () -> Unit,
    onQuickAddExpense: () -> Unit,
    onEditFundSummary: () -> Unit,
    onQuickAddMember: () -> Unit,
    onQuickCreatePoll: () -> Unit,
    onVoteClick: (pollId: String, optionIndex: Int) -> Unit,
    onTransactionClick: (LedgerTransaction) -> Unit
) {
    val s = LocalAppStrings.current
    val appColors = LocalAppColors.current
    val isDark = LocalIsDarkTheme.current
    val lang = s.language
    val activePolls = remember(polls) { polls.filter { it.activeStatus } }
    val activeMembersCount = remember(members, societyActiveMembersCount) {
        societyActiveMembersCount ?: members.count { it.activeStatus }
    }
    val overdueCount = remember(members, memberPaymentSummaries, societyOverdueCount) {
        societyOverdueCount ?: members.count { m ->
            m.activeStatus && memberPaymentSummaries[m.id]?.status == MonthlyPaymentStatus.OVERDUE_FINE
        }
    }

    val listState = rememberLazyListState()
    val isScrolled by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 20
        }
    }
    val scrollProgress by animateFloatAsState(
        targetValue = if (isScrolled) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.88f, stiffness = 360f),
        label = "home_header_progress"
    )

    // Admin sees Society Name; Member dynamically sees their OWN full name (#2)
    val headerTitle = if (isAdmin) {
        settings.societyName.ifBlank { "SICS" }
    } else {
        ownMember?.fullName?.takeIf { it.isNotBlank() }
            ?: userDisplayName.takeIf { it.isNotBlank() }
            ?: settings.societyName.ifBlank { "SICS" }
    }
    val headerSubtitle = if (isAdmin) {
        s.adminBadge
    } else {
        ownMember?.designation?.ifBlank { s.memberBadge } ?: s.memberBadge
    }

    val headerElevation by animateDpAsState(
        targetValue = if (isScrolled) 4.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.9f, stiffness = 380f),
        label = "home_header_elevation"
    )
    val headerVerticalPad = 12.dp
    val avatarScale = 1f - (scrollProgress * 0.08f)
    val titleScale = 1f - (scrollProgress * 0.03f)

    val surfaceLowest = MaterialTheme.colorScheme.surfaceContainerLowest
    val surfaceLow = MaterialTheme.colorScheme.surfaceContainerLow
    val primaryContainerTint = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.22f)
    val headerGradient = remember(isDark, surfaceLowest, surfaceLow, primaryContainerTint) {
        Brush.horizontalGradient(
            colors = if (isDark) listOf(surfaceLow, surfaceLowest)
            else listOf(surfaceLowest, primaryContainerTint)
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Highlighted, Smooth, Scroll-Reactive Home Header — zero per-pixel recomposition!
        Surface(
            color = surfaceLowest,
            shadowElevation = headerElevation,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(headerGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier
                            .widthIn(max = 760.dp)
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = headerVerticalPad),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .graphicsLayer {
                                    scaleX = avatarScale
                                    scaleY = avatarScale
                                }
                                .size(46.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 1.4.dp,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.55f else 0.42f),
                                    shape = CircleShape
                                )
                                .pressBounce(0.94f)
                                .clickable(onClick = onOpenSettings)
                                .testTag("open_settings_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!isAdmin && ownMember != null && ownMember.photoBase64.isNotBlank()) {
                                MemberAvatar(
                                    photoBase64 = ownMember.photoBase64,
                                    fullName = ownMember.fullName,
                                    active = true,
                                    size = 44.dp
                                )
                            } else {
                                SocietyLogoAvatar(
                                    logoBase64 = settings.logoBase64,
                                    contentDescription = headerTitle,
                                    size = 44.dp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer {
                                    scaleX = titleScale
                                    scaleY = titleScale
                                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0f, 0.5f)
                                },
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = headerTitle,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontSize = 18.5.sp,
                                    letterSpacing = (-0.25).sp
                                ),
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isAdmin) MaterialTheme.colorScheme.secondary
                                            else MaterialTheme.colorScheme.primary
                                        )
                                )
                                Text(
                                    text = headerSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Redesigned Ranking Button in Header (moved from floating overlay; matches Contact button elevation & contrast)
                        Surface(
                            onClick = onOpenRanking,
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)),
                            shadowElevation = 4.dp,
                            modifier = Modifier
                                .height(48.dp)
                                .pressBounce(0.93f)
                                .testTag("home_rank_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Leaderboard,
                                    contentDescription = s.rankLabel,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                                Text(
                                    text = if (lang == AppLanguage.EN) "Rank" else "র‍্যাংক",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                        }
                    }
                }

                // Restrained scroll-reactive hairline divider
                AnimatedHeaderDivider(
                    scrollProgress = scrollProgress,
                    thickness = 1.dp
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 108.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (isAdmin && pendingApprovalCount > 0) {
                    item(key = "admin_pending_approvals") {
                        Surface(
                            onClick = onOpenApprovals,
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressBounce(0.985f)
                                .testTag("admin_pending_approvals_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NotificationsActive,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (lang == AppLanguage.EN) {
                                            "$pendingApprovalCount Pending Login Request(s)"
                                        } else {
                                            "${formatDigits(pendingApprovalCount.toString(), lang)} টি লগইন অনুমোদন অপেক্ষমাণ"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = if (lang == AppLanguage.EN) {
                                            "Tap to review and approve or reject."
                                        } else {
                                            "যাচাই করে অনুমোদন বা বাতিল করতে ট্যাপ করুন।"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                if (isAdmin && pendingPaymentCount > 0) {
                    item(key = "admin_pending_payments") {
                        Surface(
                            onClick = onNavigateToPayment,
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .pressBounce(0.985f)
                                .testTag("admin_pending_payments_banner")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(36.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Savings,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (lang == AppLanguage.EN) {
                                            "$pendingPaymentCount Payment Proof(s) to Verify"
                                        } else {
                                            "${formatDigits(pendingPaymentCount.toString(), lang)} টি পেমেন্ট যাচাই অপেক্ষমাণ"
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                    Text(
                                        text = if (lang == AppLanguage.EN) {
                                            "Tap to approve and update member dues automatically."
                                        } else {
                                            "অনুমোদন করলে সদস্যের বকেয়া স্বয়ংক্রিয়ভাবে আপডেট হবে।"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Due-only alert for Member (compact)
                if (!isAdmin && ownPaymentSummary != null && ownPaymentSummary.status != MonthlyPaymentStatus.PAID) {
                    item(key = "member_payment_alert") {
                        PaymentAlertBanner(
                            summary = ownPaymentSummary,
                            modifier = Modifier.clickable(onClick = onNavigateToPayment)
                        )
                    }
                }

                // Member homepage active poll banner (ONLY shown when Admin has published an active poll)
                if (!isAdmin && activePolls.isNotEmpty()) {
                    item(key = "home_active_poll_header") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = s.newActivePollBadge,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            TextButton(onClick = onNavigateToPolls) {
                                Text(s.viewAll)
                            }
                        }
                    }
                    items(activePolls, key = { "home_poll_${it.id}" }) { poll ->
                        PollCard(
                            poll = poll,
                            votes = pollVotesMap[poll.id].orEmpty(),
                            currentUserId = currentUserId,
                            isAdmin = false,
                            compact = true,
                            onVoteClick = { idx -> onVoteClick(poll.id, idx) },
                            onToggleStatus = {},
                            onDeleteClick = {}
                        )
                    }
                }

                // Hero Fund Management Dashboard Card
                item(key = "fund_dashboard_card") {
                    StaggeredEntrance(index = 0) {
                        FundManagementDashboardCard(
                            summary = fundSummary,
                            isAdmin = isAdmin,
                            onAddDepositClick = onQuickAddIncome,
                            onAddExpenseClick = onQuickAddExpense,
                            onEditFundClick = onEditFundSummary,
                            onViewHistoryClick = onNavigateToLedger,
                            onOpenInvestmentsClick = onOpenInvestments
                        )
                    }
                }

                // Admin Quick Action Grid — always includes crisp "Poll" menu button
                if (isAdmin) {
                    item(key = "admin_quick_actions") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = s.quickActions,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                QuickActionTile(
                                    icon = Icons.Rounded.Add,
                                    label = s.quickAddLedger,
                                    accentColor = appColors.success,
                                    onClick = onQuickAddIncome,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_add_transaction")
                                )
                                QuickActionTile(
                                    icon = Icons.Rounded.PersonAdd,
                                    label = s.quickAddMember,
                                    accentColor = MaterialTheme.colorScheme.primary,
                                    onClick = onQuickAddMember,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_add_member")
                                )
                                QuickActionTile(
                                    icon = Icons.Rounded.Poll,
                                    label = "Poll",
                                    accentColor = appColors.info,
                                    onClick = onNavigateToPolls,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("quick_open_polls")
                                )
                            }
                        }
                    }
                }

                // Summary Stat Cards — identical design & position on BOTH Admin and Member Home
                item(key = "summary_stat_cards") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        DashboardStatCard(
                            icon = Icons.Outlined.Groups,
                            value = formatDigits(activeMembersCount.toString(), lang),
                            label = s.activeMembers,
                            onClick = onNavigateToMembers,
                            modifier = Modifier.weight(1f)
                        )
                        if (overdueCount > 0) {
                            DashboardStatCard(
                                icon = Icons.Rounded.WarningAmber,
                                value = formatDigits(overdueCount.toString(), lang),
                                label = s.overdueCountLabel,
                                iconContainerColor = ExpenseContainer,
                                iconTint = ExpenseCrimson,
                                onClick = onNavigateToMembers,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            DashboardStatCard(
                                icon = Icons.Outlined.HowToVote,
                                value = formatDigits(activePolls.size.toString(), lang),
                                label = s.activePolls,
                                onClick = onNavigateToPolls,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Proposed Investments moved directly ABOVE Recent Transactions
                item(key = "proposed_investments_section") {
                    StaggeredEntrance(index = 2) {
                        ProposedInvestmentsHomeSection(
                            proposals = proposedInvestments,
                            onOpenAll = onOpenProposedInvestments
                        )
                    }
                }

                // Recent Activity Section
                item(key = "recent_activity_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (lang == AppLanguage.EN) {
                                "Transaction History"
                            } else {
                                "সকল ট্রানজেকশন হিস্টোরি"
                            },
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = onNavigateToLedger) {
                            Text(if (lang == AppLanguage.EN) "See More" else "আরও দেখুন")
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                if (transactions.isEmpty()) {
                    item(key = "empty_transactions") {
                        EmptyStateView(
                            icon = Icons.Outlined.ReceiptLong,
                            title = s.noTransactionsTitle,
                            subtitle = if (isAdmin) s.noTransactionsAdmin else s.noTransactionsMember
                        )
                    }
                } else {
                    items(
                        items = transactions.take(4),
                        key = { it.id },
                        contentType = { "tx_row" }
                    ) { tx ->
                        TransactionRowCard(
                            transaction = tx,
                            onClick = if (isAdmin) ({ onTransactionClick(tx) }) else null
                        )
                    }
                    if (transactions.size > 4) {
                        item(key = "tx_see_more_button") {
                            OutlinedButton(
                                onClick = onNavigateToLedger,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .pressBounce(0.98f)
                                    .testTag("home_see_more_transactions_button")
                            ) {
                                Text(
                                    text = if (lang == AppLanguage.EN) {
                                        "See More (${transactions.size - 4} more)"
                                    } else {
                                        "See More (আরও ${formatDigits((transactions.size - 4).toString(), lang)} টি লেনদেন)"
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .pressBounce()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accentColor.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium.copy(lineHeight = 15.sp),
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun DashboardStatCard(
    icon: ImageVector,
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContainerColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    iconTint: Color = MaterialTheme.colorScheme.secondary
) {
    Surface(
        modifier = modifier
            .pressBounce(0.97f)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }
    }
}

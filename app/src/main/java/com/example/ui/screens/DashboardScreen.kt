package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.HowToVote
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.FundSummary
import com.example.data.LedgerTransaction
import com.example.data.Member
import com.example.data.MemberPaymentSummary
import com.example.data.MonthlyPaymentStatus
import com.example.data.Poll
import com.example.data.PollVote
import com.example.data.SocietySettings
import com.example.data.formatDigits
import com.example.data.formatMoney
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HomeWork
import androidx.compose.material.icons.rounded.TrendingDown
import com.example.data.ProposedInvestment
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import com.example.ui.components.AnimatedHeaderDivider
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
import com.example.ui.theme.PodiumGoldBright
import com.example.ui.theme.PodiumGoldDeep

@Composable
fun DashboardScreen(
    settings: SocietySettings,
    isAdmin: Boolean,
    currentUserId: String,
    ownMember: Member?,
    ownPaymentSummary: MemberPaymentSummary?,
    members: List<Member>,
    memberPaymentSummaries: Map<String, MemberPaymentSummary>,
    transactions: List<LedgerTransaction>,
    fundSummary: FundSummary,
    polls: List<Poll>,
    pollVotesMap: Map<String, List<PollVote>>,
    proposedInvestments: List<ProposedInvestment> = emptyList(),
    pendingApprovalCount: Int = 0,
    pendingPaymentCount: Int = 0,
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
    val lang = s.language
    val activePolls = polls.filter { it.activeStatus }
    val activeMembersCount = members.count { it.activeStatus }
    val overdueCount = members.count { m ->
        m.activeStatus && memberPaymentSummaries[m.id]?.status == MonthlyPaymentStatus.OVERDUE_FINE
    }
    val listState = rememberLazyListState()
    val scrollProgress by remember {
        derivedStateOf {
            val totalOffset = (listState.firstVisibleItemIndex * 240) + listState.firstVisibleItemScrollOffset
            (totalOffset / 420f).coerceIn(0f, 1f)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Standalone Branded Header (#8): Left Logo/Photo -> Settings; Center App Name + Designation (NO slogan); Right Rules
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!isAdmin && ownMember != null && ownMember.photoBase64.isNotBlank()) {
                    MemberAvatar(
                        photoBase64 = ownMember.photoBase64,
                        fullName = ownMember.fullName,
                        active = true,
                        size = 46.dp,
                        modifier = Modifier
                            .pressBounce()
                            .clickable(onClick = onOpenSettings)
                            .testTag("open_settings_button")
                    )
                } else {
                    SocietyLogoAvatar(
                        logoBase64 = settings.logoBase64,
                        contentDescription = settings.societyName,
                        size = 46.dp,
                        modifier = Modifier
                            .pressBounce()
                            .clickable(onClick = onOpenSettings)
                            .testTag("open_settings_button")
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = settings.societyName.ifBlank { "SICS" },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = if (isAdmin) MaterialTheme.colorScheme.secondaryContainer
                        else MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(
                            0.8.dp,
                            if (isAdmin) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                        )
                    ) {
                        Text(
                            text = if (isAdmin) s.adminBadge else (ownMember?.designation?.ifBlank { s.memberBadge } ?: s.memberBadge),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isAdmin) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(8.dp))
                // Top-right Rules button
                Surface(
                    onClick = onOpenRules,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .pressBounce()
                        .testTag("home_rules_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Gavel,
                            contentDescription = s.rulesShort,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = s.rulesShort,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        // Scroll-reactive Highlighted Gradient Divider (#8) — distinct element separated from main content
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            AnimatedHeaderDivider(
                scrollProgress = scrollProgress,
                modifier = Modifier.widthIn(max = 760.dp),
                thickness = 3.dp
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 56.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {

            if (isAdmin && pendingApprovalCount > 0) {
                item {
                    Surface(
                        onClick = onOpenApprovals,
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_pending_approvals_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(22.dp)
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
                                tint = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            if (isAdmin && pendingPaymentCount > 0) {
                item {
                    Surface(
                        onClick = onNavigateToPayment,
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_pending_payments_banner")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Savings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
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
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.82f)
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Due-only alert for Member (#28): hide once paid & approved!
            // Read-only notice banner removed from Member home (#23A).
            if (!isAdmin && ownPaymentSummary != null && ownPaymentSummary.status != MonthlyPaymentStatus.PAID) {
                item {
                    PaymentAlertBanner(
                        summary = ownPaymentSummary,
                        modifier = Modifier.clickable(onClick = onNavigateToPayment)
                    )
                }
            }

            // Member homepage active poll banner (ONLY shown when Admin has published an active poll!)
            if (!isAdmin && activePolls.isNotEmpty()) {
                item {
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
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = s.newActivePollBadge,
                                style = MaterialTheme.typography.titleMedium,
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

            // Hero Fund Management Dashboard Card (#1: Current Fund big top, Current Investments in 3rd lower tile — NO duplication!)
            item {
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

            // Admin Quick Action Grid — always includes crisp "Poll" menu button (#5!)
            if (isAdmin) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = s.quickActions,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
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

            // Summary Stat Cards (Total Transactions moved to Ledger #23D!)
            if (isAdmin || activePolls.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (isAdmin) {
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
                        } else if (activePolls.isNotEmpty()) {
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
            }

            // Recent Activity Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.recentLedger,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onNavigateToLedger) {
                        Text(s.viewAll)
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
                item {
                    EmptyStateView(
                        icon = Icons.Outlined.ReceiptLong,
                        title = s.noTransactionsTitle,
                        subtitle = if (isAdmin) s.noTransactionsAdmin else s.noTransactionsMember
                    )
                }
            } else {
                items(transactions.take(6), key = { it.id }) { tx ->
                    TransactionRowCard(
                        transaction = tx,
                        onClick = if (isAdmin) ({ onTransactionClick(tx) }) else null
                    )
                }
            }

            // Proposed Investments Preview Section at bottom of Home (#29)
            item {
                ProposedInvestmentsHomeSection(
                    proposals = proposedInvestments,
                    onOpenAll = onOpenProposedInvestments
                )
            }
        }

            // Top-right Floating Golden Rank Popup Button (#2) — eye-catching, non-overlapping below header divider!
            Surface(
                onClick = onOpenRanking,
                shape = RoundedCornerShape(50.dp),
                color = Color.Transparent,
                shadowElevation = 8.dp,
                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.55f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 16.dp)
                    .pressBounce(0.93f)
                    .testTag("home_rank_button")
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(listOf(PodiumGoldBright, PodiumGoldDeep))
                        )
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = s.rankLabel,
                        tint = Color(0xFF281B00),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (lang == AppLanguage.EN) "Rank" else "র‍্যাংক",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFF281B00),
                        letterSpacing = 0.2.sp
                    )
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
        border = BorderStroke(1.2.dp, accentColor.copy(alpha = 0.32f)),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
    iconContainerColor: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.secondaryContainer,
    iconTint: androidx.compose.ui.graphics.Color = MaterialTheme.colorScheme.secondary
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(iconContainerColor),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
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
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Settings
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
import com.example.data.Poll
import com.example.data.SocietySettings
import com.example.data.formatTaka
import com.example.data.toBengaliDigits
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FundSummaryHeroCard
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.components.SocietyLogoAvatar
import com.example.ui.components.TransactionRowCard

@Composable
fun DashboardScreen(
    settings: SocietySettings,
    isAdmin: Boolean,
    ownMember: Member?,
    members: List<Member>,
    transactions: List<LedgerTransaction>,
    fundSummary: FundSummary,
    polls: List<Poll>,
    onOpenSettings: () -> Unit,
    onNavigateToLedger: () -> Unit,
    onNavigateToMembers: () -> Unit,
    onNavigateToPolls: () -> Unit,
    onQuickAddIncome: () -> Unit,
    onQuickAddMember: () -> Unit,
    onQuickCreatePoll: () -> Unit,
    onTransactionClick: (LedgerTransaction) -> Unit
) {
    val activePollsCount = polls.count { it.activeStatus }
    val activeMembersCount = members.count { it.activeStatus }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Branded Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SocietyLogoAvatar(
                        logoBase64 = settings.logoBase64,
                        contentDescription = settings.societyName,
                        size = 48.dp,
                        modifier = Modifier.clickable(onClick = onOpenSettings)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = settings.societyName.ifBlank { "SICS" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (isAdmin) MaterialTheme.colorScheme.secondaryContainer
                                else MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = if (isAdmin) "অ্যাডমিন" else "সদস্য",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isAdmin) MaterialTheme.colorScheme.onSecondaryContainer
                                    else MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                            if (settings.tagline.isNotBlank()) {
                                Text(
                                    text = settings.tagline,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier.testTag("open_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "সেটিংস ও লোগো",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (!isAdmin) {
                item {
                    ReadOnlyNoticeBanner()
                }
            }

            // Hero Fund Balance Card
            item {
                FundSummaryHeroCard(
                    summary = fundSummary,
                    title = "সমিতির বর্তমান তহবিল",
                    subtitle = "${toBengaliDigits((fundSummary.incomeCount + fundSummary.expenseCount).toString())} টি এন্ট্রি"
                )
            }

            // Personal deposit highlight for Member
            if (!isAdmin && ownMember != null) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onNavigateToMembers),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Savings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "আপনার মোট জমা (${ownMember.memberCode})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatTaka(ownMember.totalDeposited),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "মাসিক চাঁদা",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = formatTaka(ownMember.monthlyTarget),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            // Admin Quick Action Grid
            if (isAdmin) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "দ্রুত কাজ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickActionTile(
                                icon = Icons.Rounded.Add,
                                label = "আয়-ব্যয়",
                                onClick = onQuickAddIncome,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_add_transaction")
                            )
                            QuickActionTile(
                                icon = Icons.Rounded.PersonAdd,
                                label = "নতুন সদস্য",
                                onClick = onQuickAddMember,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_add_member")
                            )
                            QuickActionTile(
                                icon = Icons.Rounded.Poll,
                                label = "নতুন পোল",
                                onClick = onQuickCreatePoll,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("quick_create_poll")
                            )
                        }
                    }
                }
            }

            // Summary Stat Cards
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (isAdmin) {
                        DashboardStatCard(
                            icon = Icons.Outlined.Groups,
                            value = toBengaliDigits(activeMembersCount.toString()),
                            label = "সক্রিয় সদস্য",
                            onClick = onNavigateToMembers,
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        DashboardStatCard(
                            icon = Icons.Outlined.ReceiptLong,
                            value = toBengaliDigits(transactions.size.toString()),
                            label = "মোট লেনদেন",
                            onClick = onNavigateToLedger,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    DashboardStatCard(
                        icon = Icons.Outlined.HowToVote,
                        value = toBengaliDigits(activePollsCount.toString()),
                        label = "চলমান পোল",
                        onClick = onNavigateToPolls,
                        modifier = Modifier.weight(1f)
                    )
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
                        text = "সাম্প্রতিক আয়-ব্যয়",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = onNavigateToLedger) {
                        Text("সব দেখুন")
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
                        title = "এখনো কোনো হিসাব যুক্ত হয়নি",
                        subtitle = if (isAdmin) "উপরের 'আয়-ব্যয়' বোতামে ট্যাপ করে প্রথম হিসাব লিখুন।"
                        else "অ্যাডমিন হিসাব যুক্ত করলে এখানে দেখতে পাবেন।"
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
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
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
    modifier: Modifier = Modifier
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
                    .background(MaterialTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary,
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
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

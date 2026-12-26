package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.HowToVote
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Poll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.FilterChip
import com.example.data.Poll
import com.example.data.PollVote
import com.example.data.formatBangladeshDateTime
import com.example.data.formatDigits
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseCrimson
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.JadeTertiary
import com.example.ui.theme.JadeTertiaryContainer

import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.runtime.mutableIntStateOf
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.pressBounce
import com.example.ui.theme.LocalAppColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PollsScreen(
    isAdmin: Boolean,
    currentUserId: String,
    polls: List<Poll>,
    pollVotesMap: Map<String, List<PollVote>>,
    totalMembersCount: Int = 0,
    onCreatePollClick: () -> Unit,
    onVoteClick: (pollId: String, optionIndex: Int) -> Unit,
    onTogglePollStatus: (Poll) -> Unit,
    onRemindNonVoters: (String) -> Unit = {},
    onDeletePoll: (String) -> Unit
) {
    val s = LocalAppStrings.current
    val appColors = LocalAppColors.current
    val lang = s.language
    val isEn = lang == AppLanguage.EN
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Current Polls, 1 = Previous Polls
    var pollToDelete by remember { mutableStateOf<Poll?>(null) }

    val currentPolls = remember(polls) { polls.filter { it.activeStatus } }
    val previousPolls = remember(polls) { polls.filter { !it.activeStatus } }
    val visiblePolls = if (selectedTab == 0) currentPolls else previousPolls

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Admin Create New Poll prominent button at the TOP (#5!)
                if (isAdmin) {
                    item {
                        Button(
                            onClick = onCreatePollClick,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .pressBounce()
                                .testTag("create_poll_top_button")
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isEn) "Create New Poll" else "নতুন পোল তৈরি করুন (Create New Poll)",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Two Clear Tabs: 1. Current Polls  2. Previous Polls (#5!)
                item {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            modifier = Modifier.testTag("poll_tab_current")
                        ) {
                            Text(
                                text = (if (isEn) "Current Polls" else "বর্তমান পোল") +
                                    " (${formatDigits(currentPolls.size.toString(), lang)})",
                                maxLines = 1,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        SegmentedButton(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            modifier = Modifier.testTag("poll_tab_previous")
                        ) {
                            Text(
                                text = (if (isEn) "Previous Polls" else "আগের পোল") +
                                    " (${formatDigits(previousPolls.size.toString(), lang)})",
                                maxLines = 1,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                if (visiblePolls.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.HowToVote,
                            title = if (selectedTab == 0) {
                                if (isEn) "No current active polls" else "বর্তমানে কোনো চালু পোল নেই"
                            } else {
                                if (isEn) "No previous closed polls" else "আগের কোনো বন্ধ পোল নেই"
                            },
                            subtitle = if (isAdmin) {
                                if (selectedTab == 0) {
                                    if (isEn) "Tap 'Create New Poll' above to publish one."
                                    else "উপরের ‘নতুন পোল তৈরি করুন’ বাটনে ট্যাপ করে পোল প্রকাশ করুন।"
                                } else {
                                    if (isEn) "Closed polls and their complete results are archived here."
                                    else "বন্ধ হওয়া পোল ও ফলাফল এখানে সংরক্ষিত থাকবে।"
                                }
                            } else {
                                if (selectedTab == 0) s.noPollsMember
                                else if (isEn) "Past poll results will appear here once closed."
                                else "আগের পোলের ফলাফল এখানে দেখা যাবে।"
                            }
                        )
                    }
                } else {
                    items(visiblePolls, key = { it.id }) { poll ->
                        val votes = pollVotesMap[poll.id].orEmpty()
                        PollCard(
                            poll = poll,
                            votes = votes,
                            currentUserId = currentUserId,
                            isAdmin = isAdmin,
                            totalMembersCount = totalMembersCount,
                            onVoteClick = { idx -> onVoteClick(poll.id, idx) },
                            onToggleStatus = { onTogglePollStatus(poll) },
                            onRemindNonVoters = { onRemindNonVoters(poll.id) },
                            onDeleteClick = { pollToDelete = poll }
                        )
                    }
                }
            }
        }
    }

    pollToDelete?.let { poll ->
        ConfirmDeleteDialog(
            title = if (lang == AppLanguage.EN) "Delete poll?" else "পোল মুছে ফেলবেন?",
            message = if (lang == AppLanguage.EN) "'${poll.question}' will be deleted." else "‘${poll.question}’ পোলটি মুছে ফেলা হবে।",
            onConfirm = {
                onDeletePoll(poll.id)
                pollToDelete = null
            },
            onDismiss = { pollToDelete = null }
        )
    }
}

@Composable
fun PollCard(
    poll: Poll,
    votes: List<PollVote>,
    currentUserId: String,
    isAdmin: Boolean,
    totalMembersCount: Int = 0,
    compact: Boolean = false,
    onVoteClick: (Int) -> Unit,
    onToggleStatus: () -> Unit,
    onRemindNonVoters: () -> Unit = {},
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val lang = s.language
    val myVote = remember(votes, currentUserId) { votes.firstOrNull { it.voterUid == currentUserId } }
    val totalVotes = votes.size
    val canVote = poll.activeStatus && myVote == null
    val maxVotes = remember(votes, poll.options) {
        if (totalVotes == 0) 0 else poll.options.indices.maxOf { idx -> votes.count { it.optionIndex.toInt() == idx } }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(if (compact) 18.dp else 22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            width = if (poll.activeStatus) 1.4.dp else 1.dp,
            color = if (poll.activeStatus) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(if (compact) 13.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 7.dp else 10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (poll.activeStatus) JadeTertiaryContainer else ExpenseContainer
                    ) {
                        Text(
                            text = if (poll.activeStatus) s.activeLabel else s.closedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (poll.activeStatus) JadeTertiary else ExpenseCrimson,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (!poll.activeStatus && totalVotes > 0) {
                        Text(
                            text = s.pollResultsLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Text(
                    text = "${s.totalVotesLabel}: ${formatDigits(totalVotes.toString(), lang)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = poll.question,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (poll.startAtMillis > 0L && !compact) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = (if (lang == AppLanguage.EN) "Started: " else "শুরু: ") +
                            formatBangladeshDateTime(poll.startAtMillis, lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (poll.endAtMillis > 0L) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = if (poll.expiredBySchedule) ExpenseCrimson else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = (if (lang == AppLanguage.EN) "Ends: " else "শেষ সময়: ") +
                            formatBangladeshDateTime(poll.endAtMillis, lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (poll.expiredBySchedule) ExpenseCrimson else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
                poll.options.forEachIndexed { index, optionText ->
                    val optionVotes = votes.count { it.optionIndex.toInt() == index }
                    val fraction = if (totalVotes > 0) optionVotes.toFloat() / totalVotes.toFloat() else 0f
                    val animatedFraction by animateFloatAsState(
                        targetValue = fraction,
                        animationSpec = spring(),
                        label = "poll_progress"
                    )
                    val isSelected = myVote?.optionIndex?.toInt() == index
                    val isWinner = !poll.activeStatus && maxVotes > 0 && optionVotes == maxVotes
                    val percentage = if (totalVotes > 0) (fraction * 100).toInt() else 0
                    val showResults = myVote != null || !poll.activeStatus || isAdmin

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .then(
                                if (canVote) Modifier.clickable { onVoteClick(index) }
                                else Modifier
                            ),
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            width = if (isSelected || isWinner) 1.5.dp else 1.dp,
                            color = when {
                                isWinner -> GoldSecondary
                                isSelected -> MaterialTheme.colorScheme.primary
                                else -> MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (showResults) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animatedFraction)
                                        .height(if (compact) 42.dp else 48.dp)
                                        .background(
                                            when {
                                                isWinner -> GoldSecondary.copy(alpha = 0.22f)
                                                isSelected -> MaterialTheme.colorScheme.primaryContainer
                                                else -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                                            }
                                        )
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(if (compact) 42.dp else 48.dp)
                                    .padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (isWinner) {
                                        Icon(
                                            imageVector = Icons.Rounded.EmojiEvents,
                                            contentDescription = s.leadingBadge,
                                            tint = GoldSecondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    } else if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = s.votedNotice,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = optionText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected || isWinner) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                                if (showResults) {
                                    Text(
                                        text = "${formatDigits(optionVotes.toString(), lang)} (${formatDigits(percentage.toString(), lang)}%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = when {
                                            isWinner -> GoldSecondary
                                            isSelected -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (myVote != null) {
                Text(
                    text = s.votedNotice,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            } else if (poll.activeStatus) {
                Text(
                    text = s.tapToVoteHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Participation count (visible to everyone, voter NAMES strictly Admin-only #30!)
            if (totalMembersCount > 0) {
                val notVotedCount = (totalMembersCount - totalVotes).coerceAtLeast(0)
                Text(
                    text = if (lang == AppLanguage.EN) {
                        "Voted: $totalVotes • Not voted: $notVotedCount"
                    } else {
                        "ভোট দিয়েছেন: ${formatDigits(totalVotes.toString(), lang)} জন • বাকি: ${formatDigits(notVotedCount.toString(), lang)} জন"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isAdmin) {
                // Admin-only voter breakdown
                if (votes.isNotEmpty()) {
                    var showVoters by remember { mutableStateOf(false) }
                    TextButton(onClick = { showVoters = !showVoters }) {
                        Text(
                            if (showVoters) {
                                if (lang == AppLanguage.EN) "Hide voter list" else "ভোটার তালিকা লুকান"
                            } else {
                                if (lang == AppLanguage.EN) "View voter list (Admin only)" else "কে কোন অপশনে ভোট দিয়েছেন দেখুন"
                            }
                        )
                    }
                    if (showVoters) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                votes.forEach { v ->
                                    val optLabel = poll.options.getOrNull(v.optionIndex.toInt()) ?: "Option ${v.optionIndex + 1}"
                                    Text(
                                        text = "• ${v.voterName.ifBlank { "Member" }} → $optLabel",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (poll.activeStatus) {
                        TextButton(
                            onClick = onRemindNonVoters,
                            modifier = Modifier.testTag("remind_poll_${poll.id}")
                        ) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (lang == AppLanguage.EN) "Remind" else "রিমাইন্ডার")
                        }
                    } else {
                        Spacer(modifier = Modifier.width(4.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = onToggleStatus) {
                            Icon(
                                imageVector = if (poll.activeStatus) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (poll.activeStatus) s.closePollBtn else s.reopenPollBtn)
                        }
                        IconButton(onClick = onDeleteClick) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = s.delete,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePollSheet(
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onCreate: (question: String, options: List<String>, startAtMillis: Long, endAtMillis: Long) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = s.language
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var question by remember { mutableStateOf("") }
    val options = remember { mutableStateListOf("", "") }
    var durationDays by remember { mutableStateOf(3) } // 0 = no limit, else auto-close after N days
    var validationError by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = s.createPollTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                label = { Text(s.pollQuestionLabel) },
                placeholder = {
                    Text(if (lang == AppLanguage.EN) "e.g. When should the annual meeting be held?" else "যেমন: আগামী বার্ষিক সভা কবে হবে?")
                },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("poll_question_input")
            )

            Text(
                text = s.pollOptionsTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )

            options.forEachIndexed { idx, value ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { options[idx] = it },
                        label = {
                            Text(
                                if (lang == AppLanguage.EN) "Option ${idx + 1}"
                                else "অপশন ${formatDigits((idx + 1).toString(), lang)}"
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (options.size > 2) {
                        IconButton(onClick = { options.removeAt(idx) }) {
                            Icon(Icons.Rounded.Close, contentDescription = s.delete)
                        }
                    }
                }
            }

            if (options.size < 6) {
                TextButton(onClick = { options.add("") }) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(s.addOptionBtn)
                }
            }

            // Auto-close duration schedule (#30)
            Text(
                text = if (lang == AppLanguage.EN) "Auto-Close Schedule" else "পোল শেষ হওয়ার সময়সীমা",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(1, 3, 7, 0).forEach { days ->
                    val label = if (days == 0) (if (lang == AppLanguage.EN) "Manual" else "চলমান")
                    else "${formatDigits(days.toString(), lang)} ${if (lang == AppLanguage.EN) "d" else "দিন"}"
                    FilterChip(
                        selected = durationDays == days,
                        onClick = { durationDays = days },
                        label = { Text(label) }
                    )
                }
            }

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) { Text(s.cancel) }

                Button(
                    onClick = {
                        val cleaned = options.map { it.trim() }.filter { it.isNotEmpty() }
                        when {
                            question.trim().length < 3 -> validationError = if (lang == AppLanguage.EN) "Enter at least 3 characters." else "কমপক্ষে ৩ অক্ষরের প্রশ্ন লিখুন।"
                            cleaned.size < 2 -> validationError = if (lang == AppLanguage.EN) "Provide at least 2 options." else "কমপক্ষে ২টি অপশন লিখুন।"
                            else -> {
                                validationError = null
                                val now = System.currentTimeMillis()
                                val endAt = if (durationDays > 0) now + durationDays * 86_400_000L else 0L
                                onCreate(question.trim(), cleaned, now, endAt)
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("publish_poll_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(s.publishPollBtn)
                    }
                }
            }
        }
    }
}

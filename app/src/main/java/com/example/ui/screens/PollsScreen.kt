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
import androidx.compose.foundation.layout.fillMaxHeight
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
import com.example.data.Poll
import com.example.data.PollVote
import com.example.data.toBengaliDigits
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseCrimson
import com.example.ui.theme.JadeTertiary
import com.example.ui.theme.JadeTertiaryContainer

@Composable
fun PollsScreen(
    isAdmin: Boolean,
    currentUserId: String,
    polls: List<Poll>,
    pollVotesMap: Map<String, List<PollVote>>,
    onCreatePollClick: () -> Unit,
    onVoteClick: (pollId: String, optionIndex: Int) -> Unit,
    onTogglePollStatus: (Poll) -> Unit,
    onDeletePoll: (String) -> Unit
) {
    var pollToDelete by remember { mutableStateOf<Poll?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "সমিতির পোল ও ভোট",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isAdmin) "সদস্যদের মতামত নিতে নতুন পোল দিন ও ফলাফল দেখুন"
                            else "চলমান পোলে আপনার মতামত দিন (একবার ভোট দেওয়া যাবে)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (polls.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.HowToVote,
                            title = "এখনো কোনো পোল নেই",
                            subtitle = if (isAdmin) "নিচের বোতামে ট্যাপ করে সদস্যদের জন্য প্রথম পোল তৈরি করুন।"
                            else "অ্যাডমিন পোল তৈরি করলে এখানে ভোট দিতে পারবেন।"
                        )
                    }
                } else {
                    items(polls, key = { it.id }) { poll ->
                        val votes = pollVotesMap[poll.id].orEmpty()
                        PollCard(
                            poll = poll,
                            votes = votes,
                            currentUserId = currentUserId,
                            isAdmin = isAdmin,
                            onVoteClick = { idx -> onVoteClick(poll.id, idx) },
                            onToggleStatus = { onTogglePollStatus(poll) },
                            onDeleteClick = { pollToDelete = poll }
                        )
                    }
                }
            }
        }

        if (isAdmin) {
            FloatingActionButton(
                onClick = onCreatePollClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("create_poll_fab")
            ) {
                Icon(Icons.Rounded.Poll, contentDescription = "নতুন পোল তৈরি করুন")
            }
        }
    }

    pollToDelete?.let { poll ->
        ConfirmDeleteDialog(
            title = "পোল মুছে ফেলবেন?",
            message = "‘${poll.question}’ পোলটি মুছে ফেলা হবে।",
            onConfirm = {
                onDeletePoll(poll.id)
                pollToDelete = null
            },
            onDismiss = { pollToDelete = null }
        )
    }
}

@Composable
private fun PollCard(
    poll: Poll,
    votes: List<PollVote>,
    currentUserId: String,
    isAdmin: Boolean,
    onVoteClick: (Int) -> Unit,
    onToggleStatus: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val myVote = remember(votes, currentUserId) { votes.firstOrNull { it.voterUid == currentUserId } }
    val totalVotes = votes.size
    val canVote = poll.activeStatus && myVote == null

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (poll.activeStatus) JadeTertiaryContainer else ExpenseContainer
                ) {
                    Text(
                        text = if (poll.activeStatus) "চলমান" else "বন্ধ",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (poll.activeStatus) JadeTertiary else ExpenseCrimson,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
                Text(
                    text = "মোট ভোট: ${toBengaliDigits(totalVotes.toString())}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(
                text = poll.question,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                poll.options.forEachIndexed { index, optionText ->
                    val optionVotes = votes.count { it.optionIndex.toInt() == index }
                    val fraction = if (totalVotes > 0) optionVotes.toFloat() / totalVotes.toFloat() else 0f
                    val animatedFraction by animateFloatAsState(
                        targetValue = fraction,
                        animationSpec = spring(),
                        label = "poll_progress"
                    )
                    val isSelected = myVote?.optionIndex?.toInt() == index
                    val percentage = if (totalVotes > 0) (fraction * 100).toInt() else 0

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
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            if (myVote != null || !poll.activeStatus || isAdmin) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animatedFraction)
                                        .height(48.dp)
                                        .background(
                                            if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
                                        )
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = "আপনার ভোট",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                    }
                                    Text(
                                        text = optionText,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                                if (myVote != null || !poll.activeStatus || isAdmin) {
                                    Text(
                                        text = "${toBengaliDigits(optionVotes.toString())} (${toBengaliDigits(percentage.toString())}%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (myVote != null) {
                Text(
                    text = "আপনি এই পোলে ভোট দিয়েছেন।",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            } else if (poll.activeStatus) {
                Text(
                    text = "ভোট দিতে পছন্দের অপশনে ট্যাপ করুন।",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isAdmin) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onToggleStatus) {
                        Icon(
                            imageVector = if (poll.activeStatus) Icons.Outlined.Lock else Icons.Outlined.LockOpen,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (poll.activeStatus) "পোল বন্ধ করুন" else "পুনরায় চালু করুন")
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "পোল মুছে ফেলুন",
                            tint = MaterialTheme.colorScheme.error
                        )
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
    onCreate: (question: String, options: List<String>) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var question by remember { mutableStateOf("") }
    val options = remember { mutableStateListOf("", "") }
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
                text = "নতুন পোল তৈরি করুন",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                label = { Text("পোলের প্রশ্ন *") },
                placeholder = { Text("যেমন: আগামী বার্ষিক সভা কবে হবে?") },
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("poll_question_input")
            )

            Text(
                text = "অপশনসমূহ (২–৬টি)",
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
                        label = { Text("অপশন ${toBengaliDigits((idx + 1).toString())}") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (options.size > 2) {
                        IconButton(onClick = { options.removeAt(idx) }) {
                            Icon(Icons.Rounded.Close, contentDescription = "অপশন বাদ দিন")
                        }
                    }
                }
            }

            if (options.size < 6) {
                TextButton(onClick = { options.add("") }) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("আরও অপশন যোগ করুন")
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
                ) { Text("বাতিল") }

                Button(
                    onClick = {
                        val cleaned = options.map { it.trim() }.filter { it.isNotEmpty() }
                        when {
                            question.trim().length < 3 -> validationError = "কমপক্ষে ৩ অক্ষরের প্রশ্ন লিখুন।"
                            cleaned.size < 2 -> validationError = "কমপক্ষে ২টি অপশন লিখুন।"
                            else -> {
                                validationError = null
                                onCreate(question.trim(), cleaned)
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
                        Text("পোল প্রকাশ করুন")
                    }
                }
            }
        }
    }
}

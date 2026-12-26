package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AuthAuditActions
import com.example.data.AuthAuditLog
import com.example.data.LoginRequest
import com.example.data.Member
import com.example.data.formatDigits
import com.example.ui.components.EmptyStateView
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseCrimson
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.JadeTertiary
import com.example.ui.theme.JadeTertiaryContainer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LoginApprovalsScreen(
    requests: List<LoginRequest>,
    auditLogs: List<AuthAuditLog>,
    members: List<Member>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onApproveRequest: (LoginRequest, Member?) -> Unit,
    onRejectRequest: (LoginRequest, String) -> Unit,
    onApproveReset: (LoginRequest) -> Unit,
    onRejectReset: (LoginRequest, String) -> Unit,
    onRevokeUser: (LoginRequest) -> Unit
) {
    BackHandler(onBack = onBack)

    val lang = LocalAppStrings.current.language
    val isEn = lang == AppLanguage.EN

    var selectedTab by remember { mutableIntStateOf(0) }
    var rejectingTarget by remember { mutableStateOf<Pair<LoginRequest, Boolean>?>(null) } // Boolean = isReset
    var revokingTarget by remember { mutableStateOf<LoginRequest?>(null) }
    var linkingTarget by remember { mutableStateOf<LoginRequest?>(null) }
    var chosenMemberMap by remember { mutableStateOf<Map<String, Member?>>(emptyMap()) }

    val pendingList = remember(requests) {
        requests.filter { it.pendingStatus || it.hasPendingReset }
    }
    val allReviewedList = remember(requests) {
        requests.filter { !it.pendingStatus }
    }

    fun autoMatchMember(req: LoginRequest): Member? {
        if (chosenMemberMap.containsKey(req.uid)) return chosenMemberMap[req.uid]
        if (req.linkedMemberId.isNotBlank()) {
            members.firstOrNull { it.id == req.linkedMemberId }?.let { return it }
        }
        return members.firstOrNull { m ->
            (req.email.isNotBlank() && m.email.equals(req.email, ignoreCase = true)) ||
                (req.phoneKey.isNotBlank() && m.phoneKey == req.phoneKey) ||
                (req.memberCode.isNotBlank() && m.memberCode.equals(req.memberCode, ignoreCase = true))
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (isEn) "Login Approvals & Logs" else "লগইন অনুমোদন ও লগ",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isEn) {
                                "${pendingList.size} pending • ${auditLogs.size} events"
                            } else {
                                "অপেক্ষমাণ ${formatDigits(pendingList.size.toString(), lang)} টি • লগ ${formatDigits(auditLogs.size.toString(), lang)} টি"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("approvals_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = if (isEn) "Back" else "পেছনে"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize()
            ) {
                val tabs = listOf(
                    if (isEn) "Pending (${pendingList.size})" else "অপেক্ষমাণ (${formatDigits(pendingList.size.toString(), lang)})",
                    if (isEn) "All Users" else "সকল ব্যবহারকারী",
                    if (isEn) "Audit Log" else "অ্যাক্টিভিটি লগ"
                )
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    tabs.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                            modifier = Modifier.testTag("approvals_tab_$idx")
                        ) {
                            Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    when (selectedTab) {
                        0 -> {
                            if (pendingList.isEmpty()) {
                                item {
                                    EmptyStateView(
                                        icon = Icons.Outlined.HowToReg,
                                        title = if (isEn) "No Pending Requests" else "কোনো অপেক্ষমাণ আবেদন নেই",
                                        subtitle = if (isEn) {
                                            "New member login or password reset requests will appear here."
                                        } else {
                                            "নতুন সদস্যের লগইন বা পাসওয়ার্ড রিসেট আবেদন এলে এখানে দেখাবে।"
                                        }
                                    )
                                }
                            } else {
                                items(pendingList, key = { "pending_${it.uid}" }) { req ->
                                    val matchedMember = autoMatchMember(req)
                                    PendingRequestCard(
                                        request = req,
                                        matchedMember = matchedMember,
                                        isEn = isEn,
                                        isBusy = isBusy,
                                        onPickMember = { linkingTarget = req },
                                        onApprove = { onApproveRequest(req, matchedMember) },
                                        onReject = { rejectingTarget = req to false },
                                        onApproveReset = { onApproveReset(req) },
                                        onRejectReset = { rejectingTarget = req to true }
                                    )
                                }
                            }
                        }
                        1 -> {
                            if (allReviewedList.isEmpty()) {
                                item {
                                    EmptyStateView(
                                        icon = Icons.Outlined.PeopleOutline,
                                        title = if (isEn) "No Reviewed Accounts" else "এখনও কোনো অনুমোদিত/বাতিল অ্যাকাউন্ট নেই",
                                        subtitle = if (isEn) "Approved and rejected accounts will appear here." else "অনুমোদিত বা বাতিল করা অ্যাকাউন্টগুলো এখানে তালিকাভুক্ত থাকবে।"
                                    )
                                }
                            } else {
                                items(allReviewedList, key = { "all_${it.uid}" }) { req ->
                                    ReviewedAccountCard(
                                        request = req,
                                        matchedMember = autoMatchMember(req),
                                        isEn = isEn,
                                        isBusy = isBusy,
                                        onRevoke = { revokingTarget = req },
                                        onReApprove = { onApproveRequest(req, autoMatchMember(req)) }
                                    )
                                }
                            }
                        }
                        else -> {
                            if (auditLogs.isEmpty()) {
                                item {
                                    EmptyStateView(
                                        icon = Icons.Outlined.History,
                                        title = if (isEn) "No Activity Recorded" else "কোনো অ্যাক্টিভিটি লগ নেই",
                                        subtitle = if (isEn) "All login attempts, approvals, resets, and revocations are recorded immutably." else "সকল লগইন চেষ্টা, অনুমোদন, রিসেট ও বাতিলের ইতিহাস এখানে নিরাপদে সংরক্ষিত থাকে।"
                                    )
                                }
                            } else {
                                items(auditLogs, key = { it.id }) { log ->
                                    AuditLogRow(log = log, isEn = isEn)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    rejectingTarget?.let { (req, isReset) ->
        RejectReasonDialog(
            isReset = isReset,
            memberName = req.memberName,
            isEn = isEn,
            onDismiss = { rejectingTarget = null },
            onConfirm = { reason ->
                rejectingTarget = null
                if (isReset) onRejectReset(req, reason) else onRejectRequest(req, reason)
            }
        )
    }

    revokingTarget?.let { req ->
        AlertDialog(
            onDismissRequest = { revokingTarget = null },
            title = {
                Text(if (isEn) "Revoke Access?" else "প্রবেশাধিকার বাতিল করবেন?")
            },
            text = {
                Text(
                    if (isEn) {
                        "'${req.memberName}' will immediately lose access to all society data until approved again."
                    } else {
                        "‘${req.memberName}’ তাৎক্ষণিকভাবে সমিতির সব তথ্য দেখার অনুমতি হারাবেন।"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        revokingTarget = null
                        onRevokeUser(req)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(if (isEn) "Revoke" else "বাতিল করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { revokingTarget = null }) {
                    Text(if (isEn) "Cancel" else "না")
                }
            }
        )
    }

    linkingTarget?.let { req ->
        LinkMemberPickerDialog(
            members = members,
            currentSelectedId = autoMatchMember(req)?.id.orEmpty(),
            isEn = isEn,
            onDismiss = { linkingTarget = null },
            onSelect = { member ->
                chosenMemberMap = chosenMemberMap + (req.uid to member)
                linkingTarget = null
            }
        )
    }
}

@Composable
private fun PendingRequestCard(
    request: LoginRequest,
    matchedMember: Member?,
    isEn: Boolean,
    isBusy: Boolean,
    onPickMember: () -> Unit,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onApproveReset: () -> Unit,
    onRejectReset: () -> Unit
) {
    val googleMismatch = request.email.isNotBlank() &&
        request.googleEmail.isNotBlank() &&
        !request.email.equals(request.googleEmail, ignoreCase = true)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pending_request_card_${request.uid}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            1.dp,
            if (request.hasPendingReset) GoldSecondary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = request.memberName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (request.memberCode.isNotBlank()) {
                        Text(
                            text = "${if (isEn) "ID" else "কোড"}: ${request.memberCode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = if (request.hasPendingReset) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.primaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (request.hasPendingReset) Icons.Rounded.Key else Icons.Outlined.Security,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = if (request.hasPendingReset) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (request.hasPendingReset) {
                                if (isEn) "Password Reset" else "পাসওয়ার্ড রিসেট"
                            } else {
                                if (isEn) "New Request" else "নতুন আবেদন"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (request.hasPendingReset) MaterialTheme.colorScheme.onSecondaryContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (request.email.isNotBlank()) {
                        KeyValueLine("Gmail", request.email)
                    }
                    if (request.phone.isNotBlank()) {
                        KeyValueLine(if (isEn) "Mobile" else "মোবাইল", request.phone)
                    }
                    if (request.googleEmail.isNotBlank()) {
                        KeyValueLine(if (isEn) "Verified Google" else "যাচাইকৃত Google", request.googleEmail)
                    }
                }
            }

            if (googleMismatch) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ExpenseContainer.copy(alpha = 0.7f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.WarningAmber, contentDescription = null, tint = ExpenseCrimson, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isEn) {
                                "Warning: Claimed Gmail differs from verified Google sign-in email. Confirm identity before approving."
                            } else {
                                "সতর্কতা: আবেদনকৃত Gmail ও যাচাইকৃত Google ইমেইল ভিন্ন। অনুমোদনের আগে পরিচয় নিশ্চিত করুন।"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = ExpenseCrimson
                        )
                    }
                }
            }

            if (request.pendingStatus) {
                Surface(
                    onClick = onPickMember,
                    shape = RoundedCornerShape(12.dp),
                    color = if (matchedMember != null) JadeTertiaryContainer.copy(alpha = 0.65f)
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (matchedMember != null) JadeTertiary.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Link,
                            contentDescription = null,
                            tint = if (matchedMember != null) JadeTertiary else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (matchedMember != null) {
                                    if (isEn) "Linked Member: ${matchedMember.fullName} (${matchedMember.memberCode})"
                                    else "যুক্ত সদস্য: ${matchedMember.fullName} (${matchedMember.memberCode})"
                                } else {
                                    if (isEn) "Tap to link with an existing member profile"
                                    else "বিদ্যমান সদস্য প্রোফাইলের সাথে যুক্ত করতে ট্যাপ করুন"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (matchedMember != null) JadeTertiary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("reject_request_${request.uid}"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ExpenseCrimson.copy(alpha = 0.5f))
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = null, tint = ExpenseCrimson, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isEn) "Reject" else "বাতিল", color = ExpenseCrimson)
                    }
                    Button(
                        onClick = onApprove,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("approve_request_${request.uid}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isEn) "Approve" else "অনুমোদন")
                    }
                }
            }

            if (request.hasPendingReset) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRejectReset,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ExpenseCrimson.copy(alpha = 0.5f))
                    ) {
                        Text(if (isEn) "Reject Reset" else "রিসেট বাতিল", color = ExpenseCrimson)
                    }
                    Button(
                        onClick = onApproveReset,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isEn) "Approve Reset" else "রিসেট অনুমোদন")
                    }
                }
            }
        }
    }
}

@Composable
private fun ReviewedAccountCard(
    request: LoginRequest,
    matchedMember: Member?,
    isEn: Boolean,
    isBusy: Boolean,
    onRevoke: () -> Unit,
    onReApprove: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (request.approvedStatus) JadeTertiaryContainer else ExpenseContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (request.approvedStatus) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                    contentDescription = null,
                    tint = if (request.approvedStatus) JadeTertiary else ExpenseCrimson,
                    modifier = Modifier.size(22.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = request.memberName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = request.email.ifBlank { request.phone },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (request.approvedStatus) {
                        if (isEn) "Approved${matchedMember?.let { " • ${it.memberCode}" } ?: ""}"
                        else "অনুমোদিত${matchedMember?.let { " • ${it.memberCode}" } ?: ""}"
                    } else {
                        if (isEn) "Rejected" else "বাতিল"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = if (request.approvedStatus) JadeTertiary else ExpenseCrimson,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (request.approvedStatus) {
                OutlinedButton(
                    onClick = onRevoke,
                    enabled = !isBusy,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(if (isEn) "Revoke" else "বাতিল", color = ExpenseCrimson)
                }
            } else {
                TextButton(
                    onClick = onReApprove,
                    enabled = !isBusy,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(if (isEn) "Approve" else "অনুমোদন")
                }
            }
        }
    }
}

@Composable
private fun AuditLogRow(log: AuthAuditLog, isEn: Boolean) {
    val (label, badgeColor, textColor) = when (log.action) {
        AuthAuditActions.LOGIN_SUCCESS -> Triple(
            if (isEn) "Login Success" else "সফল লগইন",
            JadeTertiaryContainer, JadeTertiary
        )
        AuthAuditActions.LOGIN_FAILED -> Triple(
            if (isEn) "Login Failed" else "ব্যর্থ লগইন",
            ExpenseContainer, ExpenseCrimson
        )
        AuthAuditActions.REQUEST_SUBMITTED -> Triple(
            if (isEn) "Request Sent" else "নতুন আবেদন",
            MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary
        )
        AuthAuditActions.APPROVED -> Triple(
            if (isEn) "Approved" else "অনুমোদিত",
            JadeTertiaryContainer, JadeTertiary
        )
        AuthAuditActions.REJECTED -> Triple(
            if (isEn) "Rejected" else "বাতিল",
            ExpenseContainer, ExpenseCrimson
        )
        AuthAuditActions.RESET_REQUESTED -> Triple(
            if (isEn) "Reset Req." else "রিসেট আবেদন",
            MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary
        )
        AuthAuditActions.RESET_APPROVED -> Triple(
            if (isEn) "Reset OK" else "রিসেট অনুমোদিত",
            JadeTertiaryContainer, JadeTertiary
        )
        AuthAuditActions.RESET_REJECTED -> Triple(
            if (isEn) "Reset Denied" else "রিসেট বাতিল",
            ExpenseContainer, ExpenseCrimson
        )
        AuthAuditActions.ACCESS_REVOKED -> Triple(
            if (isEn) "Revoked" else "প্রবেশ বাতিল",
            ExpenseContainer, ExpenseCrimson
        )
        else -> Triple(
            if (isEn) "Logout" else "লগআউট",
            MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    val timeStr = remember(log.createdAt) {
        val date = log.createdAt?.toDate() ?: return@remember ""
        SimpleDateFormat("dd MMM, hh:mm a", Locale.ENGLISH).format(date)
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(6.dp), color = badgeColor) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = timeStr,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (log.targetName.isNotBlank() || log.identifier.isNotBlank()) {
                Text(
                    text = listOf(log.targetName, log.identifier).filter { it.isNotBlank() }.joinToString(" • "),
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold
                )
            }
            if (log.note.isNotBlank()) {
                Text(
                    text = log.note,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun KeyValueLine(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun RejectReasonDialog(
    isReset: Boolean,
    memberName: String,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (isReset) {
                    if (isEn) "Reject Password Reset" else "পাসওয়ার্ড রিসেট বাতিল করুন"
                } else {
                    if (isEn) "Reject Login Request" else "লগইন আবেদন বাতিল করুন"
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = memberName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(240) },
                    label = { Text(if (isEn) "Reason (optional)" else "কারণ (ঐচ্ছিক)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(reason.trim()) },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text(if (isEn) "Reject" else "বাতিল করুন")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEn) "Cancel" else "না")
            }
        }
    )
}

@Composable
private fun LinkMemberPickerDialog(
    members: List<Member>,
    currentSelectedId: String,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onSelect: (Member?) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEn) "Link to Member Profile" else "সদস্য প্রোফাইলের সাথে যুক্ত করুন") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelect(null) }
                        .padding(vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (isEn) "Do not link" else "যুক্ত করবেন না",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                HorizontalDivider()
                members.take(25).forEach { m ->
                    val isSelected = m.id == currentSelectedId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelect(m) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${m.fullName} (${m.memberCode})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                            Text(
                                text = m.email.ifBlank { m.phone },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = JadeTertiary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isEn) "Close" else "বন্ধ করুন")
            }
        }
    )
}

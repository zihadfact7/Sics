package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MemberPaymentSummary
import com.example.data.PaymentMethod
import com.example.data.PaymentSubmission
import com.example.data.formatBangladeshDateTime
import com.example.data.formatDigits
import com.example.data.formatMoney
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.PaymentAlertBanner
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseCrimson
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.JadeTertiary
import com.example.ui.theme.JadeTertiaryContainer
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun PaymentScreen(
    isAdmin: Boolean,
    paymentMethods: List<PaymentMethod>,
    submissions: List<PaymentSubmission>,
    ownPaymentSummary: MemberPaymentSummary?,
    isBusy: Boolean,
    onSaveMethod: (
        existing: PaymentMethod?,
        methodType: String,
        label: String,
        accountName: String,
        accountNumber: String,
        branchName: String,
        instruction: String,
        orderIndex: Long,
        onComplete: () -> Unit
    ) -> Unit,
    onDeleteMethod: (String) -> Unit,
    onSubmitProof: (
        method: PaymentMethod?,
        customMethodLabel: String,
        paymentKind: String,
        amount: Long,
        fineAmount: Long,
        transactionId: String,
        senderNumber: String,
        note: String,
        onComplete: () -> Unit
    ) -> Unit,
    onApproveSubmission: (PaymentSubmission) -> Unit,
    onRejectSubmission: (PaymentSubmission, String) -> Unit
) {
    val lang = LocalAppStrings.current.language
    val isEn = lang == AppLanguage.EN
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedTab by remember { mutableIntStateOf(0) }
    var showMethodEditor by remember { mutableStateOf(false) }
    var editingMethod by remember { mutableStateOf<PaymentMethod?>(null) }
    var deletingMethod by remember { mutableStateOf<PaymentMethod?>(null) }
    var showProofSheet by remember { mutableStateOf(false) }
    var preselectedMethod by remember { mutableStateOf<PaymentMethod?>(null) }
    var rejectingSub by remember { mutableStateOf<PaymentSubmission?>(null) }

    val bankMethods = remember(paymentMethods) { paymentMethods.filter { it.bankType } }
    val mobileMethods = remember(paymentMethods) { paymentMethods.filter { !it.bankType } }
    val pendingCount = remember(submissions) { submissions.count { it.pendingStatus } }

    fun copyNumber(text: String) {
        clipboard.setText(AnnotatedString(text))
        Toast.makeText(
            context,
            if (isEn) "Copied: $text" else "কপি করা হয়েছে: $text",
            Toast.LENGTH_SHORT
        ).show()
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isEn) "Payment" else "পেমেন্ট",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isEn) {
                                "Bank & mobile banking accounts • Copy number & submit Transaction ID"
                            } else {
                                "ব্যাংক ও মোবাইল ব্যাংকিং মাধ্যম • নম্বর কপি করুন ও Transaction ID জমা দিন"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                // Member monthly payment status card
                if (!isAdmin && ownPaymentSummary != null) {
                    item {
                        PaymentAlertBanner(summary = ownPaymentSummary)
                    }
                }

                // Segmented tabs: Accounts | Proofs/Verification
                item {
                    val tabs = listOf(
                        if (isEn) "Accounts" else "পেমেন্ট মাধ্যম",
                        if (isAdmin) {
                            if (isEn) "Verify ($pendingCount)" else "যাচাই (${formatDigits(pendingCount.toString(), lang)})"
                        } else {
                            if (isEn) "My Proofs" else "আমার পেমেন্ট"
                        }
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        tabs.forEachIndexed { idx, label ->
                            SegmentedButton(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                shape = SegmentedButtonDefaults.itemShape(index = idx, count = tabs.size),
                                modifier = Modifier.testTag("payment_tab_$idx")
                            ) {
                                Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }

                when (selectedTab) {
                    0 -> {
                        if (!isAdmin) {
                            item {
                                Button(
                                    onClick = {
                                        preselectedMethod = paymentMethods.firstOrNull()
                                        showProofSheet = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("submit_payment_proof_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        if (isEn) "Submit Payment / Transaction ID" else "পেমেন্টের তথ্য / Transaction ID জমা দিন",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        if (paymentMethods.isEmpty()) {
                            item {
                                EmptyStateView(
                                    icon = Icons.Outlined.Payments,
                                    title = if (isEn) "No payment accounts added" else "এখনও কোনো পেমেন্ট মাধ্যম যুক্ত হয়নি",
                                    subtitle = if (isAdmin) {
                                        if (isEn) "Tap + to add Bank, bKash, Nagad, or Rocket accounts."
                                        else "নিচের + বোতামে ট্যাপ করে ব্যাংক, বিকাশ, নগদ বা রকেট অ্যাকাউন্ট যুক্ত করুন।"
                                    } else {
                                        if (isEn) "Payment accounts added by the admin will appear here live."
                                        else "অ্যাডমিন পেমেন্ট অ্যাকাউন্ট যুক্ত করলে এখানে তাৎক্ষণিকভাবে দেখাবে।"
                                    }
                                )
                            }
                        } else {
                            if (bankMethods.isNotEmpty()) {
                                item {
                                    SectionHeaderRow(
                                        icon = Icons.Outlined.AccountBalance,
                                        title = if (isEn) "Bank Accounts (${bankMethods.size})" else "ব্যাংক অ্যাকাউন্ট (${formatDigits(bankMethods.size.toString(), lang)})"
                                    )
                                }
                                items(bankMethods, key = { "bank_${it.id}" }) { method ->
                                    PaymentMethodCard(
                                        method = method,
                                        isAdmin = isAdmin,
                                        isEn = isEn,
                                        onCopy = { copyNumber(method.accountNumber) },
                                        onUseForProof = {
                                            preselectedMethod = method
                                            showProofSheet = true
                                        },
                                        onEdit = {
                                            editingMethod = method
                                            showMethodEditor = true
                                        },
                                        onDelete = { deletingMethod = method }
                                    )
                                }
                            }

                            if (mobileMethods.isNotEmpty()) {
                                item {
                                    SectionHeaderRow(
                                        icon = Icons.Rounded.PhoneAndroid,
                                        title = if (isEn) "Mobile Banking (${mobileMethods.size})" else "মোবাইল ব্যাংকিং (${formatDigits(mobileMethods.size.toString(), lang)})"
                                    )
                                }
                                items(mobileMethods, key = { "mfs_${it.id}" }) { method ->
                                    PaymentMethodCard(
                                        method = method,
                                        isAdmin = isAdmin,
                                        isEn = isEn,
                                        onCopy = { copyNumber(method.accountNumber) },
                                        onUseForProof = {
                                            preselectedMethod = method
                                            showProofSheet = true
                                        },
                                        onEdit = {
                                            editingMethod = method
                                            showMethodEditor = true
                                        },
                                        onDelete = { deletingMethod = method }
                                    )
                                }
                            }
                        }
                    }

                    else -> {
                        if (!isAdmin) {
                            item {
                                Button(
                                    onClick = {
                                        preselectedMethod = paymentMethods.firstOrNull()
                                        showProofSheet = true
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(if (isEn) "New Payment Proof" else "নতুন পেমেন্ট তথ্য জমা দিন")
                                }
                            }
                        }

                        if (submissions.isEmpty()) {
                            item {
                                EmptyStateView(
                                    icon = Icons.Outlined.ReceiptLong,
                                    title = if (isEn) "No payment submissions yet" else "কোনো পেমেন্ট তথ্য জমা নেই",
                                    subtitle = if (isAdmin) {
                                        if (isEn) "Member Transaction ID submissions will appear here for approval."
                                        else "সদস্যরা টাকা পাঠিয়ে Transaction ID জমা দিলে এখানে যাচাইয়ের জন্য দেখাবে।"
                                    } else {
                                        if (isEn) "After sending money, submit your Transaction ID here for verification."
                                        else "টাকা পাঠানোর পর Transaction ID জমা দিলে অ্যাডমিন যাচাই করে আপনার বকেয়া আপডেট করবেন।"
                                    }
                                )
                            }
                        } else {
                            items(submissions, key = { it.id }) { sub ->
                                PaymentSubmissionCard(
                                    submission = sub,
                                    isAdmin = isAdmin,
                                    isEn = isEn,
                                    isBusy = isBusy,
                                    onApprove = { onApproveSubmission(sub) },
                                    onReject = { rejectingSub = sub }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isAdmin && selectedTab == 0) {
            FloatingActionButton(
                onClick = {
                    editingMethod = null
                    showMethodEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("add_payment_method_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = if (isEn) "Add Payment Account" else "পেমেন্ট মাধ্যম যুক্ত করুন"
                )
            }
        }
    }

    if (showMethodEditor && isAdmin) {
        PaymentMethodEditorSheet(
            existing = editingMethod,
            defaultOrder = (paymentMethods.size + 1).toLong(),
            isEn = isEn,
            isBusy = isBusy,
            onDismiss = {
                showMethodEditor = false
                editingMethod = null
            },
            onSave = { type, label, accName, accNum, branch, instruction, order ->
                onSaveMethod(editingMethod, type, label, accName, accNum, branch, instruction, order) {
                    showMethodEditor = false
                    editingMethod = null
                }
            }
        )
    }

    if (showProofSheet && !isAdmin) {
        SubmitPaymentProofSheet(
            paymentMethods = paymentMethods,
            initialMethod = preselectedMethod,
            suggestedAmount = ownPaymentSummary?.totalRemainingDue ?: 0L,
            suggestedFine = ownPaymentSummary?.fineAmount ?: 0L,
            isEn = isEn,
            isBusy = isBusy,
            onDismiss = { showProofSheet = false },
            onSubmit = { method, customLabel, paymentKind, amount, fine, txId, sender, note ->
                onSubmitProof(method, customLabel, paymentKind, amount, fine, txId, sender, note) {
                    showProofSheet = false
                    selectedTab = 1
                }
            }
        )
    }

    deletingMethod?.let { target ->
        ConfirmDeleteDialog(
            title = if (isEn) "Delete payment account?" else "পেমেন্ট মাধ্যম মুছে ফেলবেন?",
            message = if (isEn) "Remove '${target.label}'?" else "‘${target.label}’ তালিকা থেকে মুছে ফেলতে চান?",
            onConfirm = {
                deletingMethod = null
                onDeleteMethod(target.id)
            },
            onDismiss = { deletingMethod = null }
        )
    }

    rejectingSub?.let { target ->
        RejectPaymentDialog(
            memberName = target.memberName,
            isEn = isEn,
            onDismiss = { rejectingSub = null },
            onConfirm = { reason ->
                rejectingSub = null
                onRejectSubmission(target, reason)
            }
        )
    }
}

@Composable
private fun SectionHeaderRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(top = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun PaymentMethodCard(
    method: PaymentMethod,
    isAdmin: Boolean,
    isEn: Boolean,
    onCopy: () -> Unit,
    onUseForProof: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val (badgeLabel, badgeBg, badgeFg) = when (method.methodType) {
        "bank" -> Triple(if (isEn) "BANK" else "ব্যাংক", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.primary)
        "bkash" -> Triple("bKash", Color(0xFFFCE4EC), Color(0xFFC2185B))
        "nagad" -> Triple("Nagad", Color(0xFFFFF3E0), Color(0xFFD84315))
        "rocket" -> Triple("Rocket", Color(0xFFF3E5F5), Color(0xFF6A1B9A))
        else -> Triple(if (isEn) "Other" else "অন্যান্য", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payment_method_card_${method.id}"),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(shape = RoundedCornerShape(8.dp), color = badgeBg) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeFg,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = method.label,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isAdmin) {
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_method_${method.id}")) {
                            Icon(Icons.Outlined.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_method_${method.id}")) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                        }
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
                    if (method.accountName.isNotBlank()) {
                        MethodDetailLine(if (isEn) "Account Name" else "অ্যাকাউন্টের নাম", method.accountName)
                    }
                    MethodDetailLine(
                        if (method.bankType) (if (isEn) "Account No." else "অ্যাকাউন্ট নম্বর")
                        else (if (isEn) "Number" else "নম্বর"),
                        method.accountNumber
                    )
                    if (method.branchName.isNotBlank()) {
                        MethodDetailLine(if (isEn) "Branch" else "শাখা", method.branchName)
                    }
                    if (method.instruction.isNotBlank()) {
                        HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                        Text(
                            text = method.instruction,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onCopy,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("copy_number_${method.id}"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isEn) "Copy Number" else "নম্বর কপি করুন", fontWeight = FontWeight.SemiBold)
                }
                if (!isAdmin) {
                    Button(
                        onClick = onUseForProof,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(if (isEn) "I Have Paid" else "পেমেন্ট জমা", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MethodDetailLine(label: String, value: String) {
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
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PaymentSubmissionCard(
    submission: PaymentSubmission,
    isAdmin: Boolean,
    isEn: Boolean,
    isBusy: Boolean,
    onApprove: () -> Unit,
    onReject: () -> Unit
) {
    val lang = if (isEn) AppLanguage.EN else AppLanguage.BN
    val (statusLabel, bg, fg, icon) = when {
        submission.approvedStatus -> listOf(
            if (isEn) "Approved" else "অনুমোদিত",
            JadeTertiaryContainer, JadeTertiary, Icons.Rounded.CheckCircle
        )
        submission.rejectedStatus -> listOf(
            if (isEn) "Rejected" else "বাতিল",
            ExpenseContainer, ExpenseCrimson, Icons.Rounded.Block
        )
        else -> listOf(
            if (isEn) "Pending" else "অপেক্ষমাণ",
            MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.secondary, Icons.Rounded.HourglassTop
        )
    }
    val timeStr = remember(submission.submittedAtMillis, submission.createdAt, lang) {
        val ms = if (submission.submittedAtMillis > 0L) submission.submittedAtMillis
        else submission.createdAt?.toDate()?.time ?: 0L
        formatBangladeshDateTime(ms, lang)
    }
    val kindLabel = when (submission.paymentKind) {
        "advance" -> if (isEn) "Advance Savings" else "অগ্রিম সঞ্চয়"
        "loan" -> if (isEn) "Loan (No Rank)" else "ধার (র‍্যাংকে নয়)"
        else -> if (isEn) "Monthly Savings" else "মাসিক সঞ্চয়"
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payment_submission_${submission.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(
            1.dp,
            if (submission.pendingStatus) GoldSecondary.copy(alpha = 0.5f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAdmin) "${submission.memberName}${submission.memberCode.takeIf { it.isNotBlank() }?.let { " ($it)" } ?: ""}"
                        else submission.methodLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${formatMoney(submission.amount, lang)} • $kindLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "${if (isAdmin) "${submission.methodLabel} • " else ""}$timeStr",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(shape = RoundedCornerShape(50.dp), color = bg as Color) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = icon as androidx.compose.ui.graphics.vector.ImageVector,
                            contentDescription = null,
                            tint = fg as Color,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = statusLabel as String,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = fg
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    MethodDetailLine("Transaction ID", submission.transactionId)
                    if (submission.senderNumber.isNotBlank()) {
                        MethodDetailLine(if (isEn) "Sender No." else "প্রেরকের নম্বর", submission.senderNumber)
                    }
                    if (submission.fineAmount > 0L) {
                        MethodDetailLine(if (isEn) "Included Fine" else "যুক্ত জরিমানা", formatMoney(submission.fineAmount, lang))
                    }
                    if (submission.note.isNotBlank()) {
                        Text(
                            text = submission.note,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (submission.rejectedStatus && submission.rejectReason.isNotBlank()) {
                Text(
                    text = if (isEn) "Reason: ${submission.rejectReason}" else "কারণ: ${submission.rejectReason}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ExpenseCrimson
                )
            }

            if (isAdmin && submission.pendingStatus) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReject,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ExpenseCrimson.copy(alpha = 0.5f))
                    ) {
                        Text(if (isEn) "Reject" else "বাতিল", color = ExpenseCrimson)
                    }
                    Button(
                        onClick = onApprove,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("approve_payment_${submission.id}"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (isEn) "Approve" else "অনুমোদন")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaymentMethodEditorSheet(
    existing: PaymentMethod?,
    defaultOrder: Long,
    isEn: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        methodType: String,
        label: String,
        accountName: String,
        accountNumber: String,
        branchName: String,
        instruction: String,
        orderIndex: Long
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var methodType by remember(existing) { mutableStateOf(existing?.methodType ?: "bkash") }
    var label by remember(existing) { mutableStateOf(existing?.label.orEmpty()) }
    var accountName by remember(existing) { mutableStateOf(existing?.accountName.orEmpty()) }
    var accountNumber by remember(existing) { mutableStateOf(existing?.accountNumber.orEmpty()) }
    var branchName by remember(existing) { mutableStateOf(existing?.branchName.orEmpty()) }
    var instruction by remember(existing) { mutableStateOf(existing?.instruction.orEmpty()) }
    var orderText by remember(existing) { mutableStateOf((existing?.orderIndex ?: defaultOrder).toString()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val typeOptions = listOf(
        "bank" to (if (isEn) "Bank" else "ব্যাংক"),
        "bkash" to "bKash",
        "nagad" to "Nagad",
        "rocket" to "Rocket",
        "other" to (if (isEn) "Other" else "অন্যান্য")
    )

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
                text = if (existing == null) {
                    if (isEn) "Add Payment Method" else "নতুন পেমেন্ট মাধ্যম যুক্ত করুন"
                } else {
                    if (isEn) "Edit Payment Method" else "পেমেন্ট মাধ্যম সম্পাদনা"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                typeOptions.take(3).forEach { (key, title) ->
                    FilterChip(
                        selected = methodType == key,
                        onClick = {
                            methodType = key
                            if (label.isBlank() && key != "bank") label = "$title Personal"
                        },
                        label = { Text(title) }
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                typeOptions.drop(3).forEach { (key, title) ->
                    FilterChip(
                        selected = methodType == key,
                        onClick = {
                            methodType = key
                            if (label.isBlank() && key != "other") label = "$title Personal"
                        },
                        label = { Text(title) }
                    )
                }
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it.take(60) },
                label = {
                    Text(
                        if (methodType == "bank") (if (isEn) "Bank Name" else "ব্যাংকের নাম")
                        else (if (isEn) "Label (e.g. bKash Personal)" else "নাম (যেমন: বিকাশ পার্সোনাল)")
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payment_label_input")
            )
            OutlinedTextField(
                value = accountName,
                onValueChange = { accountName = it.take(80) },
                label = { Text(if (isEn) "Account Name (optional)" else "অ্যাকাউন্টের নাম (ঐচ্ছিক)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = accountNumber,
                onValueChange = { accountNumber = it.take(60) },
                label = {
                    Text(
                        if (methodType == "bank") (if (isEn) "Account Number" else "অ্যাকাউন্ট নম্বর")
                        else (if (isEn) "Mobile Number" else "মোবাইল নম্বর")
                    )
                },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payment_number_input")
            )
            if (methodType == "bank") {
                OutlinedTextField(
                    value = branchName,
                    onValueChange = { branchName = it.take(80) },
                    label = { Text(if (isEn) "Branch Name" else "শাখার নাম") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            OutlinedTextField(
                value = instruction,
                onValueChange = { instruction = it.take(200) },
                label = { Text(if (isEn) "Note / Instruction (optional)" else "নির্দেশনা (ঐচ্ছিক)") },
                placeholder = { Text(if (isEn) "e.g. Put Member ID as reference" else "যেমন: রেফারেন্সে সদস্য কোড লিখুন") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorText != null) {
                Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text(if (isEn) "Cancel" else "বাতিল")
                }
                Button(
                    onClick = {
                        when {
                            label.trim().isEmpty() -> errorText = if (isEn) "Enter bank or label name." else "নাম দিন।"
                            accountNumber.trim().length < 3 -> errorText = if (isEn) "Enter valid account or phone number." else "সঠিক অ্যাকাউন্ট বা নম্বর দিন।"
                            else -> {
                                errorText = null
                                onSave(
                                    methodType,
                                    label.trim(),
                                    accountName.trim(),
                                    accountNumber.trim(),
                                    branchName.trim(),
                                    instruction.trim(),
                                    orderText.toLongOrNull() ?: defaultOrder
                                )
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_payment_method_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Text(if (existing == null) (if (isEn) "Add" else "যুক্ত করুন") else (if (isEn) "Update" else "আপডেট"))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubmitPaymentProofSheet(
    paymentMethods: List<PaymentMethod>,
    initialMethod: PaymentMethod?,
    suggestedAmount: Long,
    suggestedFine: Long,
    isEn: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (
        method: PaymentMethod?,
        customLabel: String,
        paymentKind: String,
        amount: Long,
        fineAmount: Long,
        transactionId: String,
        senderNumber: String,
        note: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedMethod by remember { mutableStateOf(initialMethod ?: paymentMethods.firstOrNull()) }
    var methodMenuOpen by remember { mutableStateOf(false) }
    var customMethodLabel by remember { mutableStateOf("") }
    var paymentKind by remember { mutableStateOf("monthly") }
    var amountText by remember { mutableStateOf(if (suggestedAmount > 0L) suggestedAmount.toString() else "") }
    var transactionId by remember { mutableStateOf("") }
    var senderNumber by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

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
                text = if (isEn) "Submit Payment Proof" else "পেমেন্টের তথ্য জমা দিন",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isEn) {
                    "After sending money, submit your Transaction ID. Once the Admin approves, your monthly due updates automatically."
                } else {
                    "টাকা পাঠানোর পর Transaction ID জমা দিন। অ্যাডমিন যাচাই করে অনুমোদন করলেই আপনার বকেয়া স্বয়ংক্রিয়ভাবে আপডেট হবে।"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Payment Kind Selector (#32: Advance Savings earn rank bonus; Loans strictly excluded from Rank!)
            val kindOptions = listOf(
                "monthly" to (if (isEn) "Monthly Savings" else "মাসিক সঞ্চয়"),
                "advance" to (if (isEn) "Advance" else "অগ্রিম"),
                "loan" to (if (isEn) "Loan" else "ধার")
            )
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                kindOptions.forEachIndexed { idx, (key, label) ->
                    SegmentedButton(
                        selected = paymentKind == key,
                        onClick = { paymentKind = key },
                        shape = SegmentedButtonDefaults.itemShape(index = idx, count = kindOptions.size),
                        modifier = Modifier.testTag("payment_kind_$key")
                    ) {
                        Text(label, maxLines = 1)
                    }
                }
            }
            Text(
                text = when (paymentKind) {
                    "advance" -> if (isEn) "Advance savings earn bonus points (+10/share) in automatic ranking."
                    else "অগ্রিম সঞ্চয়ে স্বয়ংক্রিয় র‍্যাংকিংয়ে বোনাস পয়েন্ট (+১০/শেয়ার) যুক্ত হয়।"
                    "loan" -> if (isEn) "Loans are tracked separately as returnable and NEVER count toward ranking."
                    else "ধার আলাদাভাবে ফেরতযোগ্য হিসাব থাকে এবং কখনো র‍্যাংকিংয়ে আসে না।"
                    else -> if (isEn) "Timestamp (GMT+6) is recorded automatically for ranking order."
                    else "র‍্যাংকিংয়ের জন্য সঠিক বাংলাদেশ সময় (GMT+6) স্বয়ংক্রিয়ভাবে সংরক্ষিত হয়।"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (paymentKind == "loan") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
            )

            if (paymentMethods.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = methodMenuOpen,
                    onExpandedChange = { methodMenuOpen = it }
                ) {
                    OutlinedTextField(
                        value = selectedMethod?.let { "${it.label} (${it.accountNumber})" }.orEmpty(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (isEn) "Payment Account Used" else "যে মাধ্যমে টাকা পাঠিয়েছেন") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = methodMenuOpen) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = methodMenuOpen,
                        onDismissRequest = { methodMenuOpen = false }
                    ) {
                        paymentMethods.forEach { pm ->
                            DropdownMenuItem(
                                text = { Text("${pm.label} (${pm.accountNumber})") },
                                onClick = {
                                    selectedMethod = pm
                                    methodMenuOpen = false
                                }
                            )
                        }
                    }
                }
            } else {
                OutlinedTextField(
                    value = customMethodLabel,
                    onValueChange = { customMethodLabel = it.take(80) },
                    label = { Text(if (isEn) "Payment Method (e.g. bKash / Bank)" else "পেমেন্ট মাধ্যম (যেমন: বিকাশ / ব্যাংক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = amountText,
                onValueChange = { s -> amountText = s.filter { it.isDigit() }.take(10) },
                label = { Text(if (isEn) "Amount Sent (৳)" else "প্রেরিত টাকার পরিমাণ (৳)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("proof_amount_input")
            )
            OutlinedTextField(
                value = transactionId,
                onValueChange = { transactionId = it.take(80) },
                label = { Text(if (isEn) "Transaction ID / Reference" else "Transaction ID / রেফারেন্স নম্বর") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("proof_txid_input")
            )
            OutlinedTextField(
                value = senderNumber,
                onValueChange = { senderNumber = it.take(40) },
                label = { Text(if (isEn) "Sender Number / Account (optional)" else "প্রেরকের নম্বর (ঐচ্ছিক)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it.take(240) },
                label = { Text(if (isEn) "Note (optional)" else "মন্তব্য (ঐচ্ছিক)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            if (errorText != null) {
                Text(errorText.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val amount = amountText.toLongOrNull() ?: 0L
                    val effectiveLabel = selectedMethod?.let { "${it.label} (${it.accountNumber})" } ?: customMethodLabel.trim()
                    when {
                        effectiveLabel.isEmpty() -> errorText = if (isEn) "Select or enter payment method." else "পেমেন্ট মাধ্যম নির্বাচন করুন।"
                        amount <= 0L -> errorText = if (isEn) "Enter a valid amount." else "সঠিক টাকার পরিমাণ দিন।"
                        transactionId.trim().length < 2 -> errorText = if (isEn) "Enter Transaction ID." else "Transaction ID লিখুন।"
                        else -> {
                            errorText = null
                            onSubmit(
                                selectedMethod,
                                customMethodLabel.trim(),
                                paymentKind,
                                amount,
                                if (paymentKind == "monthly") suggestedFine.coerceAtMost(amount) else 0L,
                                transactionId.trim(),
                                senderNumber.trim(),
                                note.trim()
                            )
                        }
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("confirm_submit_proof_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text(if (isEn) "Submit for Verification" else "যাচাইয়ের জন্য জমা দিন", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun RejectPaymentDialog(
    memberName: String,
    isEn: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var reason by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isEn) "Reject Payment Proof?" else "পেমেন্ট বাতিল করবেন?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(memberName, fontWeight = FontWeight.SemiBold)
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(240) },
                    label = { Text(if (isEn) "Reason (optional)" else "কারণ (ঐচ্ছিক)") },
                    maxLines = 2,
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

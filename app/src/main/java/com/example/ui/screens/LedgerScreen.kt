package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.FundSummary
import com.example.data.IncomeExpenseCategories
import com.example.data.LedgerTransaction
import com.example.data.Member
import com.example.data.MemberPaymentSummary
import com.example.data.formatLocalizedDate
import com.example.data.formatMoney
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FundSummaryHeroCard
import com.example.ui.components.PreSubmitImagePreviewDialog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.components.TransactionRowCard
import com.example.data.formatDigits
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import com.example.data.formatBangladeshDateTime
import com.example.ui.theme.LocalAppColors
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings

private enum class LedgerFilter { ALL, INCOME, EXPENSE, INVESTMENT, LOANS, MINE }

@Composable
fun LedgerScreen(
    isAdmin: Boolean,
    currentUserEmail: String,
    transactions: List<LedgerTransaction>,
    fundSummary: FundSummary,
    isBusy: Boolean = false,
    onRecordLoanReturn: (LedgerTransaction, Long) -> Unit = { _, _ -> },
    onAddClick: () -> Unit,
    onTransactionClick: (LedgerTransaction) -> Unit
) {
    val s = LocalAppStrings.current
    val appColors = LocalAppColors.current
    val lang = s.language
    var filter by remember { mutableStateOf(LedgerFilter.ALL) }
    var returningLoan by remember { mutableStateOf<LedgerTransaction?>(null) }

    val filtered = remember(transactions, filter, currentUserEmail) {
        when (filter) {
            LedgerFilter.ALL -> transactions
            LedgerFilter.INCOME -> transactions.filter { it.incomeType && !it.loanType }
            LedgerFilter.EXPENSE -> transactions.filter { !it.incomeType && !it.loanType && !it.investmentEntry }
            LedgerFilter.INVESTMENT -> transactions.filter { it.investmentEntry }
            LedgerFilter.LOANS -> transactions.filter { it.loanType }
            LedgerFilter.MINE -> transactions.filter {
                currentUserEmail.isNotBlank() &&
                    it.memberEmail.equals(currentUserEmail, ignoreCase = true)
            }
        }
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
                            text = s.ledgerTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = s.ledgerSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        // Total Transactions stat moved from Home into Ledger (#23D)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = "${s.totalTransactions}: ${formatDigits(fundSummary.totalTransactionsCount.toString(), lang)}",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (!isAdmin) {
                    item { ReadOnlyNoticeBanner() }
                }

                item {
                    FundSummaryHeroCard(
                        summary = fundSummary,
                        title = s.societyFund
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val tabs = if (isAdmin) {
                            listOf(
                                LedgerFilter.ALL,
                                LedgerFilter.INCOME,
                                LedgerFilter.EXPENSE,
                                LedgerFilter.INVESTMENT,
                                LedgerFilter.LOANS
                            )
                        } else {
                            LedgerFilter.entries
                        }
                        tabs.forEach { tab ->
                            val label = when (tab) {
                                LedgerFilter.ALL -> s.filterAll
                                LedgerFilter.INCOME -> s.filterIncome
                                LedgerFilter.EXPENSE -> s.filterExpense
                                LedgerFilter.INVESTMENT -> s.filterInvestment
                                LedgerFilter.LOANS -> s.filterLoans
                                LedgerFilter.MINE -> s.filterMine
                            }
                            FilterChip(
                                selected = filter == tab,
                                onClick = { filter = tab },
                                label = { Text(label) },
                                modifier = Modifier.testTag("ledger_filter_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                if (filter == LedgerFilter.EXPENSE) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = appColors.dangerContainer,
                            border = BorderStroke(1.dp, appColors.danger.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(appColors.danger.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.RemoveCircleOutline,
                                        contentDescription = null,
                                        tint = appColors.danger
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (lang == AppLanguage.EN) "Total Project Expense" else "মোট প্রকল্প ব্যয়",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = appColors.onDangerContainer.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = formatMoney(fundSummary.totalExpense, lang),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = appColors.onDangerContainer
                                    )
                                    Text(
                                        text = if (lang == AppLanguage.EN) {
                                            "General & project costs only — strictly excludes Current Investments."
                                        } else {
                                            "সাধারণ ও বিভিন্ন কাজের খরচ — বর্তমান বিনিয়োগ এখানে যুক্ত নয়।"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = appColors.onDangerContainer.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }
                    }
                }

                if (filter == LedgerFilter.INVESTMENT) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.42f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.TrendingUp,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (lang == AppLanguage.EN) "Total Current Investments" else "মোট বর্তমান বিনিয়োগ",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = formatMoney(fundSummary.totalInvestment, lang),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = if (lang == AppLanguage.EN) {
                                            "Kept completely separate from Project Expenses."
                                        } else {
                                            "প্রকল্প ব্যয় থেকে সম্পূর্ণ আলাদা হিসাব।"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }
                    }
                }

                if (filter == LedgerFilter.LOANS) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = appColors.infoContainer,
                            border = BorderStroke(1.dp, appColors.info.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(appColors.info.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Rounded.Handshake,
                                        contentDescription = null,
                                        tint = appColors.info
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (lang == AppLanguage.EN) "Total Returnable Loans" else "মোট ফেরতযোগ্য ধার",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = appColors.onInfoContainer.copy(alpha = 0.85f)
                                    )
                                    Text(
                                        text = formatMoney(fundSummary.totalLoansReturnable, lang),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = appColors.onInfoContainer
                                    )
                                    Text(
                                        text = if (lang == AppLanguage.EN) {
                                            "Separate from Ranking & monthly savings targets."
                                        } else {
                                            "র‍্যাংকিং ও মাসিক সঞ্চয় থেকে সম্পূর্ণ আলাদা হিসাব।"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = appColors.onInfoContainer.copy(alpha = 0.78f)
                                    )
                                }
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.ReceiptLong,
                            title = s.noEntriesFound,
                            subtitle = if (isAdmin) {
                                if (lang == AppLanguage.EN) "Tap '+' below to add an income or expense entry."
                                else "নিচের '+' বোতামে ট্যাপ করে আয় বা ব্যয়ের হিসাব যোগ করুন।"
                            } else {
                                if (lang == AppLanguage.EN) "No entries match this filter yet."
                                else "এই ফিল্টারে এখনো কোনো হিসাব নেই।"
                            }
                        )
                    }
                } else if (filter == LedgerFilter.LOANS) {
                    items(
                        items = filtered,
                        key = { it.id },
                        contentType = { "loan_row" }
                    ) { tx ->
                        val isReturnEntry = tx.paymentKind == "loan_return"
                        val remaining = (tx.amount - tx.returnedAmount).coerceAtLeast(0L)
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tx.memberName.ifBlank { tx.title },
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isReturnEntry) {
                                                if (lang == AppLanguage.EN) "Loan Returned" else "ধার পরিশোধ"
                                            } else {
                                                if (lang == AppLanguage.EN) "Loan Given to Society" else "সমিতিকে ধার"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isReturnEntry) appColors.success else appColors.info
                                        )
                                    }
                                    Text(
                                        text = formatMoney(tx.amount, lang),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isReturnEntry) appColors.danger else appColors.info
                                    )
                                }
                                Text(
                                    text = formatBangladeshDateTime(
                                        if (tx.submittedAtMillis > 0L) tx.submittedAtMillis else tx.dateMillis,
                                        lang
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (!isReturnEntry) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (lang == AppLanguage.EN) {
                                                "Returned: ${formatMoney(tx.returnedAmount, lang)} • Left: ${formatMoney(remaining, lang)}"
                                            } else {
                                                "ফেরত: ${formatMoney(tx.returnedAmount, lang)} • বাকি: ${formatMoney(remaining, lang)}"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (isAdmin && remaining > 0L) {
                                            OutlinedButton(
                                                onClick = { returningLoan = tx },
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, appColors.info.copy(alpha = 0.6f)),
                                                colors = ButtonDefaults.outlinedButtonColors(contentColor = appColors.info),
                                                modifier = Modifier.testTag("return_loan_btn_${tx.id}")
                                            ) {
                                                Icon(Icons.Rounded.Undo, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(if (lang == AppLanguage.EN) "Return" else "ফেরত")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(
                        items = filtered,
                        key = { it.id },
                        contentType = { "tx_row" }
                    ) { tx ->
                        TransactionRowCard(
                            transaction = tx,
                            onClick = if (isAdmin) ({ onTransactionClick(tx) }) else null
                        )
                    }
                }
            }
        }

        if (isAdmin) {
            FloatingActionButton(
                onClick = onAddClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("add_transaction_fab")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = s.addLedgerTitle)
            }
        }
    }

    returningLoan?.let { loanTx ->
        val maxRemaining = (loanTx.amount - loanTx.returnedAmount).coerceAtLeast(0L)
        var amountInput by remember(loanTx.id) { mutableStateOf(maxRemaining.toString()) }
        AlertDialog(
            onDismissRequest = { returningLoan = null },
            title = { Text(if (lang == AppLanguage.EN) "Record Loan Return" else "ধার ফেরত রেকর্ড", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${loanTx.memberName} • ${if (lang == AppLanguage.EN) "Remaining" else "বাকি ফেরতযোগ্য"}: ${formatMoney(maxRemaining, lang)}",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = amountInput,
                        onValueChange = { amountInput = it.filter { ch -> ch.isDigit() } },
                        label = { Text(s.amountLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy && (amountInput.toLongOrNull() ?: 0L) in 1..maxRemaining,
                    onClick = {
                        val amt = amountInput.toLongOrNull() ?: 0L
                        if (amt in 1..maxRemaining) {
                            onRecordLoanReturn(loanTx, amt)
                            returningLoan = null
                        }
                    }
                ) { Text(s.save) }
            },
            dismissButton = {
                TextButton(onClick = { returningLoan = null }) { Text(s.cancel) }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditorSheet(
    existingTx: LedgerTransaction?,
    initialType: String = "income",
    preselectedMember: Member? = null,
    preselectedPaymentSummary: MemberPaymentSummary? = null,
    members: List<Member>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        type: String,
        category: String,
        title: String,
        amount: Long,
        fineAmount: Long,
        dateMillis: Long,
        linkedMember: Member?,
        paymentMethod: String,
        receivedBy: String,
        proofBase64: String
    ) -> Unit,
    onDelete: (LedgerTransaction) -> Unit
) {
    val s = LocalAppStrings.current
    val appColors = LocalAppColors.current
    val lang = s.language
    val isEn = lang == AppLanguage.EN
    val context = androidx.compose.ui.platform.LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var type by remember(existingTx, initialType) { mutableStateOf(existingTx?.type ?: initialType) }
    var category by remember(existingTx, initialType, preselectedMember) {
        mutableStateOf(
            existingTx?.category
                ?: if (initialType == "expense") IncomeExpenseCategories.expenseCategories.first()
                else IncomeExpenseCategories.incomeCategories.first()
        )
    }
    var title by remember(existingTx, preselectedMember) {
        mutableStateOf(
            existingTx?.title
                ?: if (preselectedMember != null) {
                    if (isEn) "${preselectedMember.fullName} Monthly Savings"
                    else "${preselectedMember.fullName}-এর মাসিক শেয়ার সঞ্চয়"
                } else ""
        )
    }
    val initialAmount = remember(existingTx, preselectedMember, preselectedPaymentSummary) {
        when {
            existingTx != null -> existingTx.amount.toString()
            preselectedPaymentSummary != null && preselectedPaymentSummary.totalRemainingDue > 0L ->
                preselectedPaymentSummary.totalRemainingDue.toString()
            preselectedMember != null -> preselectedMember.effectiveMonthlyTarget.toString()
            else -> ""
        }
    }
    val initialFine = remember(existingTx, preselectedPaymentSummary) {
        when {
            existingTx != null && existingTx.fineAmount > 0L -> existingTx.fineAmount.toString()
            preselectedPaymentSummary != null && preselectedPaymentSummary.fineAmount > 0L ->
                preselectedPaymentSummary.fineAmount.toString()
            else -> ""
        }
    }
    var amountText by remember(existingTx, preselectedMember, preselectedPaymentSummary) { mutableStateOf(initialAmount) }
    var fineAmountText by remember(existingTx, preselectedPaymentSummary) { mutableStateOf(initialFine) }
    var dateMillis by remember(existingTx) {
        mutableLongStateOf(existingTx?.dateMillis ?: System.currentTimeMillis())
    }
    var selectedMember by remember(existingTx, preselectedMember, members) {
        mutableStateOf(
            preselectedMember ?: members.firstOrNull { it.id == existingTx?.memberId }
        )
    }
    var paymentMethod by remember(existingTx) {
        mutableStateOf(existingTx?.paymentMethod.orEmpty())
    }
    var receivedBy by remember(existingTx) {
        mutableStateOf(existingTx?.receivedBy.orEmpty())
    }
    var proofBase64 by remember(existingTx) {
        mutableStateOf(existingTx?.proofBase64.orEmpty())
    }
    var proofError by remember { mutableStateOf<String?>(null) }

    var showDatePicker by remember { mutableStateOf(false) }
    var showCategorySuggestions by remember { mutableStateOf(false) }
    var showMemberSuggestions by remember { mutableStateOf(false) }
    var memberSearchQuery by remember { mutableStateOf("") }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val availableCategories = if (type == "income") {
        IncomeExpenseCategories.incomeCategories
    } else {
        IncomeExpenseCategories.expenseCategories
    }
    val filteredCategories = remember(category, availableCategories) {
        val q = category.trim()
        if (q.isEmpty() || q in availableCategories) availableCategories
        else availableCategories.filter { it.contains(q, ignoreCase = true) }.ifEmpty { availableCategories }
    }
    val filteredMembers = remember(memberSearchQuery, members) {
        val q = memberSearchQuery.trim()
        if (q.isEmpty()) members
        else members.filter {
            it.fullName.contains(q, ignoreCase = true) ||
                it.memberCode.contains(q, ignoreCase = true) ||
                it.phone.contains(q, ignoreCase = true)
        }
    }

    val isMonthlySavingsCollection = remember(type, category) {
        type == "income" && (
            category.trim() == "মাসিক শেয়ার সঞ্চয়" ||
                category.contains("মাসিক", ignoreCase = true) ||
                category.contains("monthly", ignoreCase = true)
            )
    }

    val scope = rememberCoroutineScope()
    var pendingProofPreviewBase64 by remember { mutableStateOf<String?>(null) }
    var inspectProofBase64 by remember { mutableStateOf<String?>(null) }
    var isEncodingProof by remember { mutableStateOf(false) }

    val proofBitmap = remember(proofBase64) {
        if (proofBase64.isNotBlank()) com.example.data.decodeBase64ToBitmap(proofBase64) else null
    }
    val proofPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            isEncodingProof = true
            proofError = null
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    com.example.data.encodeImageUriToBase64(
                        context = context,
                        uri = uri,
                        maxDim = 800,
                        maxBytes = 180_000,
                        maxBase64Len = 260_000
                    )
                }
                isEncodingProof = false
                res.onSuccess { encoded ->
                    pendingProofPreviewBase64 = encoded
                    proofError = null
                }.onFailure { err ->
                    proofError = err.message ?: if (isEn) "Could not load document image." else "ছবি বা ডকুমেন্ট লোড করা যায়নি।"
                }
            }
        }
    }

    val fieldShape = RoundedCornerShape(14.dp)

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
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (existingTx == null) s.addLedgerTitle else s.editLedgerTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (isEn) "Record accurate society income & expense" else "সমিতির নির্ভুল আয়-ব্যয়ের হিসাব সংরক্ষণ করুন",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (existingTx != null) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = s.delete,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            val isLinkedInvestment = existingTx?.investmentId?.isNotBlank() == true

            // Transaction Type Segmented Switch
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    enabled = !isLinkedInvestment,
                    selected = type == "income",
                    onClick = {
                        type = "income"
                        if (category !in IncomeExpenseCategories.incomeCategories) {
                            category = IncomeExpenseCategories.incomeCategories.first()
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) { Text(s.incomeTab, fontWeight = FontWeight.Bold) }
                SegmentedButton(
                    enabled = !isLinkedInvestment,
                    selected = type == "expense",
                    onClick = {
                        type = "expense"
                        selectedMember = null
                        fineAmountText = ""
                        paymentMethod = ""
                        receivedBy = ""
                        proofBase64 = ""
                        if (category !in IncomeExpenseCategories.expenseCategories) {
                            category = IncomeExpenseCategories.expenseCategories.first()
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) { Text(s.expenseTab, fontWeight = FontWeight.Bold) }
            }

            // Date Picker Card
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true },
                shape = fieldShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = s.dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatLocalizedDate(dateMillis, lang),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // Category Field with INLINE non-dismissing suggestions list (fixes disappearing popup bug!)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = category,
                    onValueChange = {
                        if (!isLinkedInvestment) {
                            category = it
                            showCategorySuggestions = true
                        }
                    },
                    enabled = !isLinkedInvestment,
                    readOnly = isLinkedInvestment,
                    label = { Text(s.categoryLabel) },
                    shape = fieldShape,
                    trailingIcon = {
                        IconButton(
                            enabled = !isLinkedInvestment,
                            onClick = { showCategorySuggestions = !showCategorySuggestions },
                            modifier = Modifier.testTag("tx_category_toggle")
                        ) {
                            Icon(
                                imageVector = if (showCategorySuggestions) Icons.Rounded.KeyboardArrowUp
                                else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = if (isEn) "Show categories" else "খাতের তালিকা"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_category_input"),
                    singleLine = true
                )

                androidx.compose.animation.AnimatedVisibility(visible = !isLinkedInvestment && showCategorySuggestions) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp, vertical = 2.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isEn) "Suggestions" else "প্রস্তাবিত খাত",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                TextButton(
                                    onClick = { showCategorySuggestions = false },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                ) {
                                    Text(if (isEn) "Hide" else "লুকান", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            filteredCategories.forEach { option ->
                                val isSelected = category == option
                                Surface(
                                    onClick = {
                                        category = option
                                        showCategorySuggestions = false
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLowest,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = option,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                        else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                if (type == "expense") {
                    val isInvestmentCat = existingTx?.investmentId?.isNotBlank() == true ||
                        category.trim() == "বিনিয়োগ ব্যয়" ||
                        category.trim().equals("Investment Expense", ignoreCase = true)
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isInvestmentCat) MaterialTheme.colorScheme.secondaryContainer
                        else appColors.dangerContainer,
                        border = BorderStroke(
                            0.8.dp,
                            if (isInvestmentCat) MaterialTheme.colorScheme.secondary.copy(alpha = 0.38f)
                            else appColors.danger.copy(alpha = 0.32f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = when {
                                existingTx?.investmentId?.isNotBlank() == true -> if (isEn) {
                                    "Linked to a Current Investment record — counted strictly under Current Investments."
                                } else {
                                    "এটি বর্তমান বিনিয়োগের সাথে যুক্ত — শুধুমাত্র বর্তমান বিনিয়োগ হিসাবে গণনা হবে।"
                                }
                                isInvestmentCat -> if (isEn) {
                                    "Counted strictly under Current Investments (separate from Project Expense)."
                                } else {
                                    "এই লেনদেন শুধুমাত্র 'বর্তমান বিনিয়োগ' খাতে যোগ হবে (প্রকল্প ব্যয় নয়)।"
                                }
                                else -> if (isEn) {
                                    "Counted strictly under Project Expense (separate from Current Investments)."
                                } else {
                                    "এই লেনদেন শুধুমাত্র 'প্রকল্প ব্যয়' খাতে যোগ হবে (বিনিয়োগ নয়)।"
                                }
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isInvestmentCat) MaterialTheme.colorScheme.onSecondaryContainer else appColors.onDangerContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Member Selector with INLINE searchable list (never vanishes on screen touch!)
            if (type == "income" && members.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        onClick = { showMemberSuggestions = !showMemberSuggestions },
                        shape = fieldShape,
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(
                            width = if (showMemberSuggestions) 1.5.dp else 1.dp,
                            color = if (showMemberSuggestions) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("tx_member_selector")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = s.optionalMemberLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = selectedMember?.let { "${it.fullName} (${it.memberCode})" }
                                        ?: s.generalIncomeNoMember,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            Icon(
                                imageVector = if (showMemberSuggestions) Icons.Rounded.KeyboardArrowUp
                                else Icons.Rounded.KeyboardArrowDown,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    androidx.compose.animation.AnimatedVisibility(visible = showMemberSuggestions) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                OutlinedTextField(
                                    value = memberSearchQuery,
                                    onValueChange = { memberSearchQuery = it },
                                    placeholder = {
                                        Text(if (isEn) "Search member name or ID..." else "নাম বা আইডি দিয়ে খুঁজুন...")
                                    },
                                    shape = RoundedCornerShape(11.dp),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Surface(
                                    onClick = {
                                        selectedMember = null
                                        showMemberSuggestions = false
                                        memberSearchQuery = ""
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selectedMember == null) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerLowest,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = s.generalIncomeNoMember,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                    )
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp * minOf(filteredMembers.size, 5))
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    filteredMembers.forEach { member ->
                                        val isPicked = selectedMember?.id == member.id
                                        Surface(
                                            onClick = {
                                                selectedMember = member
                                                if (title.isBlank()) {
                                                    title = if (isEn) "${member.fullName} Monthly Savings"
                                                    else "${member.fullName}-এর মাসিক শেয়ার সঞ্চয়"
                                                }
                                                if (amountText.isBlank()) {
                                                    amountText = member.effectiveMonthlyTarget.toString()
                                                }
                                                showMemberSuggestions = false
                                                memberSearchQuery = ""
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                            color = if (isPicked) MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceContainerLowest,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = "${member.fullName} (${member.memberCode})",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = if (isPicked) FontWeight.Bold else FontWeight.Medium
                                                )
                                                Text(
                                                    text = formatMoney(member.effectiveMonthlyTarget, lang),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Dynamic Payment Method Section for Monthly Savings Collection
            androidx.compose.animation.AnimatedVisibility(visible = isMonthlySavingsCollection) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = if (isEn) "Payment Method" else "পেমেন্ট মাধ্যম নির্বাচন করুন",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        val methods = listOf(
                            "hand_cash" to (if (isEn) "Hand Cash" else "Hand Cash (নগদ)"),
                            "bank" to "Bank",
                            "bkash" to "bKash",
                            "nagad" to "Nagad"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            methods.take(2).forEach { (key, label) ->
                                val active = paymentMethod == key
                                Surface(
                                    onClick = {
                                        paymentMethod = key
                                        if (key == "hand_cash") {
                                            proofBase64 = ""
                                            proofError = null
                                        } else {
                                            receivedBy = ""
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("tx_method_$key")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            methods.drop(2).forEach { (key, label) ->
                                val active = paymentMethod == key
                                Surface(
                                    onClick = {
                                        paymentMethod = key
                                        receivedBy = ""
                                    },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceContainerLowest,
                                    border = BorderStroke(
                                        1.dp,
                                        if (active) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.outlineVariant
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("tx_method_$key")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = if (active) MaterialTheme.colorScheme.onPrimary
                                            else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }

                        // Hand Cash -> Who received the money?
                        androidx.compose.animation.AnimatedVisibility(visible = paymentMethod == "hand_cash") {
                            OutlinedTextField(
                                value = receivedBy,
                                onValueChange = { receivedBy = it.take(80) },
                                label = {
                                    Text(if (isEn) "Who received the money?" else "কার কাছে টাকা দেওয়া হয়েছে?")
                                },
                                placeholder = {
                                    Text(if (isEn) "Enter receiver's name" else "গ্রহণকারীর নাম লিখুন")
                                },
                                shape = fieldShape,
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("tx_received_by_input")
                            )
                        }

                        // Bank / bKash / Nagad -> Payment Document / Screenshot Upload
                        androidx.compose.animation.AnimatedVisibility(
                            visible = paymentMethod == "bank" || paymentMethod == "bkash" || paymentMethod == "nagad"
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (isEn) "Payment Document / Screenshot" else "পেমেন্ট ডকুমেন্ট / স্ক্রিনশট আপলোড",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                                if (proofBitmap != null) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            androidx.compose.foundation.Image(
                                                bitmap = proofBitmap.asImageBitmap(),
                                                contentDescription = if (isEn) "Payment proof" else "পেমেন্ট প্রমাণ",
                                                contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                                modifier = Modifier
                                                    .size(58.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable { inspectProofBase64 = proofBase64 }
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = if (isEn) "Document attached" else "ডকুমেন্ট যুক্ত হয়েছে",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = if (isEn) "Tap thumbnail to preview" else "দেখতে ছবিতে ট্যাপ করুন",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    TextButton(
                                                        onClick = {
                                                            proofPicker.launch(
                                                                androidx.activity.result.PickVisualMediaRequest(
                                                                    androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                                                                )
                                                            )
                                                        },
                                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                                    ) {
                                                        Text(if (isEn) "Change" else "পরিবর্তন")
                                                    }
                                                    TextButton(
                                                        onClick = { proofBase64 = "" },
                                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp)
                                                    ) {
                                                        Text(
                                                            if (isEn) "Remove" else "মুছুন",
                                                            color = MaterialTheme.colorScheme.error
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    OutlinedButton(
                                        onClick = {
                                            proofPicker.launch(
                                                androidx.activity.result.PickVisualMediaRequest(
                                                    androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                                                )
                                            )
                                        },
                                        enabled = !isEncodingProof,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("tx_upload_proof_button")
                                    ) {
                                        if (isEncodingProof) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = if (isEn) "Loading preview..." else "প্রিভিউ লোড হচ্ছে...",
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Outlined.CameraAlt,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = if (isEn) "Upload Screenshot / Document" else "স্ক্রিনশট বা ডকুমেন্ট আপলোড করুন",
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                                if (proofError != null) {
                                    Text(
                                        text = proofError.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (preselectedPaymentSummary != null && preselectedPaymentSummary.fineAmount > 0L) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.6f)
                ) {
                    Text(
                        text = if (isEn) {
                            "Auto-filled flat late fine: ${formatMoney(preselectedPaymentSummary.fineAmount, lang)} included in total ${formatMoney(preselectedPaymentSummary.totalRemainingDue, lang)}."
                        } else {
                            "নির্দিষ্ট জরিমানা (${formatMoney(preselectedPaymentSummary.fineAmount, lang)}) সহ মোট বকেয়া ${formatMoney(preselectedPaymentSummary.totalRemainingDue, lang)} স্বয়ংক্রিয়ভাবে বসানো হয়েছে।"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(s.descriptionLabel) },
                shape = fieldShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_title_input"),
                singleLine = true
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { input -> amountText = input.filter { it.isDigit() } },
                label = { Text(s.amountLabel) },
                shape = fieldShape,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_amount_input"),
                singleLine = true
            )

            if (type == "income") {
                OutlinedTextField(
                    value = fineAmountText,
                    onValueChange = { input -> fineAmountText = input.filter { it.isDigit() } },
                    label = { Text(s.fineIncludedLabel) },
                    shape = fieldShape,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("tx_fine_input"),
                    singleLine = true
                )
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
                        val parsedAmount = amountText.toLongOrNull() ?: 0L
                        val parsedFine = if (type == "income") (fineAmountText.toLongOrNull() ?: 0L) else 0L
                        val cleanMethod = if (isMonthlySavingsCollection) paymentMethod else ""
                        val cleanReceiver = if (cleanMethod == "hand_cash") receivedBy.trim() else ""
                        val cleanProof = if (cleanMethod in setOf("bank", "bkash", "nagad")) proofBase64 else ""
                        when {
                            category.isBlank() -> validationError = if (isEn) "Enter a category." else "খাতের নাম লিখুন।"
                            title.isBlank() -> validationError = if (isEn) "Enter a description." else "বিবরণ লিখুন।"
                            parsedAmount <= 0L -> validationError = if (isEn) "Enter a valid amount." else "সঠিক টাকার পরিমাণ দিন।"
                            parsedFine > parsedAmount -> validationError = if (isEn) "Fine cannot exceed total amount." else "জরিমানা মোট টাকার চেয়ে বেশি হতে পারে না।"
                            cleanMethod == "hand_cash" && cleanReceiver.isBlank() -> validationError = if (isEn) {
                                "Please enter who received the cash."
                            } else {
                                "কার কাছে টাকা দেওয়া হয়েছে তার নাম লিখুন।"
                            }
                            else -> {
                                validationError = null
                                onSave(
                                    type,
                                    category,
                                    title,
                                    parsedAmount,
                                    parsedFine,
                                    dateMillis,
                                    selectedMember,
                                    cleanMethod,
                                    cleanReceiver,
                                    cleanProof
                                )
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_transaction_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(if (existingTx == null) s.save else s.update, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = dateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { dateMillis = it }
                        showDatePicker = false
                    }
                ) { Text(s.ok) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text(s.cancel) }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDeleteConfirm && existingTx != null) {
        ConfirmDeleteDialog(
            title = if (isEn) "Delete entry?" else "হিসাব মুছে ফেলবেন?",
            message = if (isEn) "'${existingTx.title}' will be permanently removed."
            else "‘${existingTx.title}’ হিসাবটি স্থায়ীভাবে মুছে যাবে।",
            onConfirm = {
                showDeleteConfirm = false
                onDelete(existingTx)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    pendingProofPreviewBase64?.let { previewB64 ->
        PreSubmitImagePreviewDialog(
            imageBase64 = previewB64,
            title = if (isEn) "Verify Payment Proof" else "পেমেন্ট ডকুমেন্ট যাচাই করুন",
            isEn = isEn,
            confirmLabel = if (isEn) "Attach Proof" else "যুক্ত করুন",
            onChangeImage = {
                pendingProofPreviewBase64 = null
                proofPicker.launch(
                    androidx.activity.result.PickVisualMediaRequest(
                        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly
                    )
                )
            },
            onConfirm = {
                proofBase64 = previewB64
                proofError = null
                pendingProofPreviewBase64 = null
            },
            onDismiss = { pendingProofPreviewBase64 = null }
        )
    }

    inspectProofBase64?.let { previewB64 ->
        PreSubmitImagePreviewDialog(
            imageBase64 = previewB64,
            title = if (isEn) "Attached Document" else "সংযুক্ত ডকুমেন্ট",
            isEn = isEn,
            confirmLabel = null,
            onDismiss = { inspectProofBase64 = null }
        )
    }
}

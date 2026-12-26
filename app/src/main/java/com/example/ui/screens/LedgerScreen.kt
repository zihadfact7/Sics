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
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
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
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings

private enum class LedgerFilter { ALL, INCOME, EXPENSE, LOANS, MINE }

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
            LedgerFilter.EXPENSE -> transactions.filter { !it.incomeType && !it.loanType }
            LedgerFilter.LOANS -> transactions.filter { it.loanType }
            LedgerFilter.MINE -> transactions.filter {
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
                            listOf(LedgerFilter.ALL, LedgerFilter.INCOME, LedgerFilter.EXPENSE, LedgerFilter.LOANS)
                        } else {
                            LedgerFilter.entries
                        }
                        tabs.forEach { tab ->
                            val label = when (tab) {
                                LedgerFilter.ALL -> s.filterAll
                                LedgerFilter.INCOME -> s.filterIncome
                                LedgerFilter.EXPENSE -> s.filterExpense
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
                    items(filtered, key = { it.id }) { tx ->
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
                    items(filtered, key = { it.id }) { tx ->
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
        linkedMember: Member?
    ) -> Unit,
    onDelete: (LedgerTransaction) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = s.language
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
                    if (lang == AppLanguage.EN) "${preselectedMember.fullName} Monthly Savings"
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
    var showDatePicker by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var memberExpanded by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val availableCategories = if (type == "income") {
        IncomeExpenseCategories.incomeCategories
    } else {
        IncomeExpenseCategories.expenseCategories
    }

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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingTx == null) s.addLedgerTitle else s.editLedgerTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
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

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = type == "income",
                    onClick = {
                        type = "income"
                        if (category !in IncomeExpenseCategories.incomeCategories) {
                            category = IncomeExpenseCategories.incomeCategories.first()
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) { Text(s.incomeTab) }
                SegmentedButton(
                    selected = type == "expense",
                    onClick = {
                        type = "expense"
                        selectedMember = null
                        fineAmountText = ""
                        if (category !in IncomeExpenseCategories.expenseCategories) {
                            category = IncomeExpenseCategories.expenseCategories.first()
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) { Text(s.expenseTab) }
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true },
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = s.dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatLocalizedDate(dateMillis, lang),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = it }
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(s.categoryLabel) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = categoryExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryEditable),
                    singleLine = true
                )
                ExposedDropdownMenu(
                    expanded = categoryExpanded,
                    onDismissRequest = { categoryExpanded = false }
                ) {
                    availableCategories.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option) },
                            onClick = {
                                category = option
                                categoryExpanded = false
                            }
                        )
                    }
                }
            }

            if (type == "income" && members.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = memberExpanded,
                    onExpandedChange = { memberExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedMember?.let { "${it.fullName} (${it.memberCode})" } ?: s.generalIncomeNoMember,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(s.optionalMemberLabel) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = memberExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = memberExpanded,
                        onDismissRequest = { memberExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(s.generalIncomeNoMember) },
                            onClick = {
                                selectedMember = null
                                memberExpanded = false
                            }
                        )
                        members.forEach { member ->
                            DropdownMenuItem(
                                text = { Text("${member.fullName} (${member.memberCode})") },
                                onClick = {
                                    selectedMember = member
                                    if (title.isBlank()) {
                                        title = if (lang == AppLanguage.EN) "${member.fullName} Monthly Savings"
                                        else "${member.fullName}-এর মাসিক শেয়ার সঞ্চয়"
                                    }
                                    if (amountText.isBlank()) {
                                        amountText = member.effectiveMonthlyTarget.toString()
                                    }
                                    memberExpanded = false
                                }
                            )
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
                        text = if (lang == AppLanguage.EN) {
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
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_title_input"),
                singleLine = true
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { input -> amountText = input.filter { it.isDigit() } },
                label = { Text(s.amountLabel) },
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
                        when {
                            category.isBlank() -> validationError = if (lang == AppLanguage.EN) "Enter a category." else "খাতের নাম লিখুন।"
                            title.isBlank() -> validationError = if (lang == AppLanguage.EN) "Enter a description." else "বিবরণ লিখুন।"
                            parsedAmount <= 0L -> validationError = if (lang == AppLanguage.EN) "Enter a valid amount." else "সঠিক টাকার পরিমাণ দিন।"
                            parsedFine > parsedAmount -> validationError = if (lang == AppLanguage.EN) "Fine cannot exceed total amount." else "জরিমানা মোট টাকার চেয়ে বেশি হতে পারে না।"
                            else -> {
                                validationError = null
                                onSave(type, category, title, parsedAmount, parsedFine, dateMillis, selectedMember)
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
                        Text(if (existingTx == null) s.save else s.update)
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
            title = if (lang == AppLanguage.EN) "Delete entry?" else "হিসাব মুছে ফেলবেন?",
            message = if (lang == AppLanguage.EN) "'${existingTx.title}' will be permanently removed."
            else "‘${existingTx.title}’ হিসাবটি স্থায়ীভাবে মুছে যাবে।",
            onConfirm = {
                showDeleteConfirm = false
                onDelete(existingTx)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

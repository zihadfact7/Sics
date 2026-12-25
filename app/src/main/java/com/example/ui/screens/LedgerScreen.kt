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
import com.example.data.formatBengaliDate
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FundSummaryHeroCard
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.components.TransactionRowCard

private enum class LedgerFilter(val label: String) {
    ALL("সব"),
    INCOME("আয়"),
    EXPENSE("ব্যয়"),
    MINE("আমার জমা")
}

@Composable
fun LedgerScreen(
    isAdmin: Boolean,
    currentUserEmail: String,
    transactions: List<LedgerTransaction>,
    fundSummary: FundSummary,
    onAddClick: () -> Unit,
    onTransactionClick: (LedgerTransaction) -> Unit
) {
    var filter by remember { mutableStateOf(LedgerFilter.ALL) }

    val filtered = remember(transactions, filter, currentUserEmail) {
        when (filter) {
            LedgerFilter.ALL -> transactions
            LedgerFilter.INCOME -> transactions.filter { it.incomeType }
            LedgerFilter.EXPENSE -> transactions.filter { !it.incomeType }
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
                            text = "আয়-ব্যয় হিসাব",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "তারিখ, খাত ও টাকার পরিমাণসহ সমিতির সম্পূর্ণ খাতা",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!isAdmin) {
                    item { ReadOnlyNoticeBanner() }
                }

                item {
                    FundSummaryHeroCard(
                        summary = fundSummary,
                        title = "বর্তমান তহবিল"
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
                            listOf(LedgerFilter.ALL, LedgerFilter.INCOME, LedgerFilter.EXPENSE)
                        } else {
                            LedgerFilter.entries
                        }
                        tabs.forEach { tab ->
                            FilterChip(
                                selected = filter == tab,
                                onClick = { filter = tab },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("ledger_filter_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.ReceiptLong,
                            title = "কোনো এন্ট্রি পাওয়া যায়নি",
                            subtitle = if (isAdmin) "নিচের '+' বোতামে ট্যাপ করে আয় বা ব্যয়ের হিসাব যোগ করুন।"
                            else "এই ফিল্টারে এখনো কোনো হিসাব নেই।"
                        )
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
                Icon(Icons.Rounded.Add, contentDescription = "নতুন আয়-ব্যয় যোগ করুন")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionEditorSheet(
    existingTx: LedgerTransaction?,
    preselectedMember: Member? = null,
    members: List<Member>,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        type: String,
        category: String,
        title: String,
        amount: Long,
        dateMillis: Long,
        linkedMember: Member?
    ) -> Unit,
    onDelete: (LedgerTransaction) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var type by remember(existingTx) { mutableStateOf(existingTx?.type ?: "income") }
    var category by remember(existingTx, preselectedMember) {
        mutableStateOf(
            existingTx?.category
                ?: if (preselectedMember != null) "মাসিক চাঁদা"
                else IncomeExpenseCategories.incomeCategories.first()
        )
    }
    var title by remember(existingTx, preselectedMember) {
        mutableStateOf(
            existingTx?.title
                ?: if (preselectedMember != null) "${preselectedMember.fullName}-এর চাঁদা জমা" else ""
        )
    }
    var amountText by remember(existingTx, preselectedMember) {
        mutableStateOf(
            existingTx?.amount?.toString()
                ?: if (preselectedMember != null && preselectedMember.monthlyTarget > 0)
                    preselectedMember.monthlyTarget.toString()
                else ""
        )
    }
    var dateMillis by remember(existingTx) {
        mutableLongStateOf(existingTx?.dateMillis ?: System.currentTimeMillis())
    }
    var selectedMember by remember(existingTx, preselectedMember, members) {
        mutableStateOf(
            preselectedMember
                ?: members.firstOrNull { it.id == existingTx?.memberId }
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
                    text = if (existingTx == null) "নতুন আয়-ব্যয় লিখুন" else "হিসাব সম্পাদনা করুন",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (existingTx != null) {
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "হিসাব মুছে ফেলুন",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            // Type Toggle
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
                ) { Text("আয় / জমা") }
                SegmentedButton(
                    selected = type == "expense",
                    onClick = {
                        type = "expense"
                        selectedMember = null
                        if (category !in IncomeExpenseCategories.expenseCategories) {
                            category = IncomeExpenseCategories.expenseCategories.first()
                        }
                    },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) { Text("ব্যয় / খরচ") }
            }

            // Date Picker Trigger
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
                            text = "তারিখ",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = formatBengaliDate(dateMillis),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Category Dropdown
            ExposedDropdownMenuBox(
                expanded = categoryExpanded,
                onExpandedChange = { categoryExpanded = it }
            ) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("খাত (যেমন: মাসিক চাঁদা)") },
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

            // Optional member selector for Income
            if (type == "income" && members.isNotEmpty()) {
                ExposedDropdownMenuBox(
                    expanded = memberExpanded,
                    onExpandedChange = { memberExpanded = it }
                ) {
                    OutlinedTextField(
                        value = selectedMember?.let { "${it.fullName} (${it.memberCode})" } ?: "সাধারণ আয় (সদস্য ছাড়া)",
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("সদস্য নির্বাচন (ঐচ্ছিক)") },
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
                            text = { Text("সাধারণ আয় (সদস্য ছাড়া)") },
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
                                        title = "${member.fullName}-এর চাঁদা জমা"
                                    }
                                    memberExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("বিবরণ") },
                placeholder = { Text("যেমন: ডিসেম্বর মাসের চাঁদা") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_title_input"),
                singleLine = true
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { input -> amountText = input.filter { it.isDigit() } },
                label = { Text("টাকার পরিমাণ (৳)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_amount_input"),
                singleLine = true
            )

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
                        val parsedAmount = amountText.toLongOrNull() ?: 0L
                        when {
                            category.isBlank() -> validationError = "খাতের নাম লিখুন।"
                            title.isBlank() -> validationError = "বিবরণ লিখুন।"
                            parsedAmount <= 0L -> validationError = "সঠিক টাকার পরিমাণ দিন।"
                            else -> {
                                validationError = null
                                onSave(type, category, title, parsedAmount, dateMillis, selectedMember)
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
                        Text(if (existingTx == null) "সংরক্ষণ করুন" else "আপডেট করুন")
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
                ) { Text("ঠিক আছে") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("বাতিল") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (showDeleteConfirm && existingTx != null) {
        ConfirmDeleteDialog(
            title = "হিসাব মুছে ফেলবেন?",
            message = "‘${existingTx.title}’ হিসাবটি স্থায়ীভাবে মুছে যাবে।",
            onConfirm = {
                showDeleteConfirm = false
                onDelete(existingTx)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

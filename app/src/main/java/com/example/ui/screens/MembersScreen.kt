package com.example.ui.screens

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
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.IncomeExpenseCategories
import com.example.data.LedgerTransaction
import com.example.data.Member
import com.example.data.formatTaka
import com.example.data.toBengaliDigits
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.MemberCard
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.components.TransactionRowCard
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseCrimson
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.JadeTertiary
import com.example.ui.theme.JadeTertiaryContainer

@Composable
fun MembersScreen(
    isAdmin: Boolean,
    members: List<Member>,
    ownMember: Member?,
    transactions: List<LedgerTransaction>,
    onAddMemberClick: () -> Unit,
    onMemberClick: (Member) -> Unit
) {
    if (isAdmin) {
        AdminMembersView(
            members = members,
            onAddMemberClick = onAddMemberClick,
            onMemberClick = onMemberClick
        )
    } else {
        MemberOwnAccountView(
            ownMember = ownMember,
            transactions = transactions
        )
    }
}

@Composable
private fun AdminMembersView(
    members: List<Member>,
    onAddMemberClick: () -> Unit,
    onMemberClick: (Member) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(members, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) members
        else members.filter {
            it.fullName.lowercase().contains(q) ||
                it.memberCode.lowercase().contains(q) ||
                it.email.lowercase().contains(q) ||
                it.phone.contains(q)
        }
    }

    val totalMemberDeposits = remember(members) { members.sumOf { it.totalDeposited } }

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
                            text = "সদস্য ব্যবস্থাপনা",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "মোট ${toBengaliDigits(members.size.toString())} জন সদস্য • মোট জমা ${formatTaka(totalMemberDeposits)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("নাম, কোড বা ইমেইল খুঁজুন...") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("member_search_input")
                    )
                }

                if (filtered.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.Groups,
                            title = if (members.isEmpty()) "এখনো কোনো সদস্য নেই" else "মিল পাওয়া যায়নি",
                            subtitle = if (members.isEmpty()) "নিচের বোতামে ট্যাপ করে আপনার সমিতির প্রথম সদস্য যুক্ত করুন।"
                            else "অন্য নাম বা ইমেইল দিয়ে চেষ্টা করুন।"
                        )
                    }
                } else {
                    items(filtered, key = { it.id }) { member ->
                        MemberCard(
                            member = member,
                            onClick = { onMemberClick(member) }
                        )
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = onAddMemberClick,
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_member_fab")
        ) {
            Icon(Icons.Rounded.PersonAdd, contentDescription = "নতুন সদস্য যুক্ত করুন")
        }
    }
}

@Composable
private fun MemberOwnAccountView(
    ownMember: Member?,
    transactions: List<LedgerTransaction>
) {
    val myTransactions = remember(transactions, ownMember) {
        if (ownMember == null) emptyList()
        else transactions.filter {
            it.memberId == ownMember.id ||
                it.memberEmail.equals(ownMember.email, ignoreCase = true)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "আমার হিসাব",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            item { ReadOnlyNoticeBanner() }

            if (ownMember == null) {
                item {
                    EmptyStateView(
                        icon = Icons.Outlined.Groups,
                        title = "সদস্য প্রোফাইল পাওয়া যায়নি",
                        subtitle = "অ্যাডমিন আপনার প্রোফাইল যুক্ত করলে এখানে সব তথ্য দেখা যাবে।"
                    )
                }
            } else {
                // Personal Emerald Pass Card
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(26.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0A4A38), Color(0xFF0D5C46), Color(0xFF17795C))
                                )
                            )
                            .padding(22.dp)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = GoldSecondary.copy(alpha = 0.25f)
                                ) {
                                    Text(
                                        text = ownMember.memberCode,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color(0xFFFFE59A),
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50.dp),
                                    color = if (ownMember.activeStatus) Color(0xFF28A776).copy(alpha = 0.35f)
                                    else Color(0xFFE55B55).copy(alpha = 0.35f)
                                ) {
                                    Text(
                                        text = if (ownMember.activeStatus) "সক্রিয় সদস্য" else "নিষ্ক্রিয়",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = ownMember.fullName,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = ownMember.designation,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                            Spacer(modifier = Modifier.height(18.dp))
                            HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "মোট জমা",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                    Text(
                                        text = formatTaka(ownMember.totalDeposited),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "মাসিক চাঁদা",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                    Text(
                                        text = formatTaka(ownMember.monthlyTarget),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color(0xFFFFE59A),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Contact Info
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            InfoLine(Icons.Outlined.Email, "ইমেইল", ownMember.email)
                            if (ownMember.phone.isNotBlank()) {
                                InfoLine(Icons.Outlined.Phone, "মোবাইল", ownMember.phone)
                            }
                            InfoLine(Icons.Outlined.Badge, "পদবি", ownMember.designation)
                            if (ownMember.note.isNotBlank()) {
                                HorizontalDivider()
                                Text(
                                    text = ownMember.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                item {
                    Text(
                        text = "আমার জমার বিবরণ",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (myTransactions.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.ReceiptLong,
                            title = "এখনো কোনো ব্যক্তিগত জমা নেই",
                            subtitle = "অ্যাডমিন আপনার চাঁদা যুক্ত করলে এখানে দেখতে পাবেন।"
                        )
                    }
                } else {
                    items(myTransactions, key = { it.id }) { tx ->
                        TransactionRowCard(transaction = tx)
                    }
                }
            }
        }
    }
}

@Composable
private fun InfoLine(icon: ImageVector, label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberDetailSheet(
    member: Member,
    transactions: List<LedgerTransaction>,
    onDismiss: () -> Unit,
    onEditClick: (Member) -> Unit,
    onAddDepositClick: (Member) -> Unit,
    onDeleteClick: (Member) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val memberTxs = remember(transactions, member) {
        transactions.filter {
            it.memberId == member.id || it.memberEmail.equals(member.email, ignoreCase = true)
        }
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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = member.fullName.firstOrNull()?.toString() ?: "স",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = member.fullName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${member.memberCode} • ${member.designation}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (member.activeStatus) JadeTertiaryContainer else ExpenseContainer
                ) {
                    Text(
                        text = if (member.activeStatus) "সক্রিয়" else "নিষ্ক্রিয়",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (member.activeStatus) JadeTertiary else ExpenseCrimson,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("মোট জমা", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            formatTaka(member.totalDeposited),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("মাসিক চাঁদা", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            formatTaka(member.monthlyTarget),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                InfoLine(Icons.Outlined.Email, "Google লগইন ইমেইল", member.email)
                if (member.phone.isNotBlank()) {
                    InfoLine(Icons.Outlined.Phone, "ফোন নম্বর", member.phone)
                }
                if (member.note.isNotBlank()) {
                    Text(
                        text = "নোট: ${member.note}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onAddDepositClick(member) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("record_member_deposit_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("জমা তুলুন")
                }
                OutlinedButton(
                    onClick = { onEditClick(member) },
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("edit_member_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("সম্পাদনা")
                }
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.testTag("delete_member_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "সদস্য মুছে ফেলুন",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            HorizontalDivider()
            Text(
                text = "জমার ইতিহাস (${toBengaliDigits(memberTxs.size.toString())})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            if (memberTxs.isEmpty()) {
                Text(
                    text = "এখনো কোনো জমা রেকর্ড করা হয়নি।",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                memberTxs.take(10).forEach { tx ->
                    TransactionRowCard(transaction = tx)
                }
            }
        }
    }

    if (showDeleteConfirm) {
        ConfirmDeleteDialog(
            title = "সদস্য মুছে ফেলবেন?",
            message = "‘${member.fullName}’-কে তালিকা থেকে মুছে ফেললে তিনি আর লগইন করে সমিতির হিসাব দেখতে পারবেন না।",
            onConfirm = {
                showDeleteConfirm = false
                onDeleteClick(member)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MemberEditorSheet(
    existingMember: Member?,
    suggestedCode: String,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        memberCode: String,
        fullName: String,
        email: String,
        phone: String,
        designation: String,
        monthlyTarget: Long,
        totalDeposited: Long,
        status: String,
        note: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var memberCode by remember(existingMember) { mutableStateOf(existingMember?.memberCode ?: suggestedCode) }
    var fullName by remember(existingMember) { mutableStateOf(existingMember?.fullName.orEmpty()) }
    var email by remember(existingMember) { mutableStateOf(existingMember?.email.orEmpty()) }
    var phone by remember(existingMember) { mutableStateOf(existingMember?.phone.orEmpty()) }
    var designation by remember(existingMember) { mutableStateOf(existingMember?.designation ?: "সদস্য") }
    var monthlyTargetText by remember(existingMember) { mutableStateOf(existingMember?.monthlyTarget?.toString() ?: "1000") }
    var totalDepositedText by remember(existingMember) { mutableStateOf(existingMember?.totalDeposited?.toString() ?: "0") }
    var status by remember(existingMember) { mutableStateOf(existingMember?.status ?: "active") }
    var note by remember(existingMember) { mutableStateOf(existingMember?.note.orEmpty()) }
    var desigExpanded by remember { mutableStateOf(false) }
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
                text = if (existingMember == null) "নতুন সদস্য যুক্ত করুন" else "সদস্যের তথ্য সম্পাদনা",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = memberCode,
                    onValueChange = { memberCode = it },
                    label = { Text("সদস্য কোড") },
                    singleLine = true,
                    modifier = Modifier.weight(0.4f)
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("পুরো নাম *") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.6f)
                        .testTag("member_name_input")
                )
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Google ইমেইল * (লগইনের জন্য)") },
                placeholder = { Text("example@gmail.com") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("member_email_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("মোবাইল নম্বর") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )

                ExposedDropdownMenuBox(
                    expanded = desigExpanded,
                    onExpandedChange = { desigExpanded = it },
                    modifier = Modifier.weight(1f)
                ) {
                    OutlinedTextField(
                        value = designation,
                        onValueChange = { designation = it },
                        label = { Text("পদবি") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = desigExpanded) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = desigExpanded,
                        onDismissRequest = { desigExpanded = false }
                    ) {
                        IncomeExpenseCategories.designations.forEach { d ->
                            DropdownMenuItem(
                                text = { Text(d) },
                                onClick = {
                                    designation = d
                                    desigExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = monthlyTargetText,
                    onValueChange = { s -> monthlyTargetText = s.filter { it.isDigit() } },
                    label = { Text("মাসিক চাঁদা (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = totalDepositedText,
                    onValueChange = { s -> totalDepositedText = s.filter { it.isDigit() } },
                    label = { Text("মোট জমা (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = status == "active",
                    onClick = { status = "active" },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) { Text("সক্রিয়") }
                SegmentedButton(
                    selected = status == "inactive",
                    onClick = { status = "inactive" },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) { Text("নিষ্ক্রিয়") }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("নোট (ঐচ্ছিক)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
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
                        val cleanEmail = email.trim().lowercase()
                        val validEmail = Regex("^[a-z0-9._%+\\-]+@[a-z0-9.\\-]+\\.[a-z]{2,}$").matches(cleanEmail)
                        when {
                            memberCode.isBlank() -> validationError = "সদস্য কোড দিন।"
                            fullName.trim().length < 2 -> validationError = "সদস্যের পুরো নাম লিখুন।"
                            !validEmail -> validationError = "সঠিক Google ইমেইল ঠিকানা দিন।"
                            else -> {
                                validationError = null
                                onSave(
                                    memberCode.trim(),
                                    fullName.trim(),
                                    cleanEmail,
                                    phone.trim(),
                                    designation.trim().ifBlank { "সদস্য" },
                                    monthlyTargetText.toLongOrNull() ?: 0L,
                                    totalDepositedText.toLongOrNull() ?: 0L,
                                    status,
                                    note.trim()
                                )
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_member_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(if (existingMember == null) "সদস্য যোগ করুন" else "আপডেট করুন")
                    }
                }
            }
        }
    }
}

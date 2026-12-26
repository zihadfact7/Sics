package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.Button
import com.example.data.IncomeExpenseCategories
import com.example.data.SocietyRule
import com.example.data.formatDigits
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ExpenseCrimson

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RulesScreen(
    isAdmin: Boolean,
    rules: List<SocietyRule>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveRule: (existingRule: SocietyRule?, title: String, body: String, category: String, orderIndex: Long, onSuccess: () -> Unit) -> Unit,
    onDeleteRule: (ruleId: String, onSuccess: () -> Unit) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = s.language

    BackHandler(onBack = onBack)

    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editingRule by remember { mutableStateOf<SocietyRule?>(null) }
    var deletingRule by remember { mutableStateOf<SocietyRule?>(null) }

    val availableCategories = remember(rules) {
        rules.map { it.category }.filter { it.isNotBlank() }.distinct()
    }
    val filteredRules = remember(rules, selectedCategory) {
        if (selectedCategory == null) rules else rules.filter { it.category == selectedCategory }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = s.rulesScreenTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${formatDigits(rules.size.toString(), lang)} ${if (lang == AppLanguage.EN) "rules" else "টি নিয়ম"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("rules_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = if (lang == AppLanguage.EN) "Back" else "ফিরে যান"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        floatingActionButton = {
            if (isAdmin) {
                FloatingActionButton(
                    onClick = {
                        editingRule = null
                        showEditorSheet = true
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.testTag("add_rule_fab")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = s.addRuleTitle
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = if (isAdmin) 96.dp else 32.dp
                ),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (!isAdmin) {
                    item {
                        ReadOnlyNoticeBanner(text = s.rulesReadOnlyHint)
                    }
                }

                if (availableCategories.size > 1) {
                    item {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp)
                        ) {
                            item {
                                FilterChip(
                                    selected = selectedCategory == null,
                                    onClick = { selectedCategory = null },
                                    label = { Text(s.filterAll) },
                                    modifier = Modifier.testTag("rules_filter_all")
                                )
                            }
                            items(availableCategories, key = { it }) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = {
                                        selectedCategory = if (selectedCategory == cat) null else cat
                                    },
                                    label = { Text(cat) }
                                )
                            }
                        }
                    }
                }

                if (filteredRules.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.Gavel,
                            title = s.noRulesTitle,
                            subtitle = if (isAdmin) s.noRulesAdmin else s.noRulesMember
                        )
                    }
                } else {
                    itemsIndexed(
                        items = filteredRules,
                        key = { _, rule -> rule.id }
                    ) { index, rule ->
                        val displayNumber = if (rule.orderIndex > 0L) rule.orderIndex else (index + 1).toLong()
                        RuleCard(
                            orderNumber = displayNumber,
                            rule = rule,
                            isAdmin = isAdmin,
                            onEditClick = {
                                editingRule = rule
                                showEditorSheet = true
                            },
                            onDeleteClick = {
                                deletingRule = rule
                            }
                        )
                    }
                }
            }
        }
    }

    if (showEditorSheet && isAdmin) {
        val suggestedOrder = remember(rules, editingRule) {
            editingRule?.orderIndex?.takeIf { it > 0L }
                ?: ((rules.maxOfOrNull { it.orderIndex } ?: rules.size.toLong()) + 1L)
        }
        RuleEditorSheet(
            existingRule = editingRule,
            suggestedOrder = suggestedOrder,
            isBusy = isBusy,
            onDismiss = {
                showEditorSheet = false
                editingRule = null
            },
            onSave = { title, body, category, orderIndex ->
                onSaveRule(editingRule, title, body, category, orderIndex) {
                    showEditorSheet = false
                    editingRule = null
                }
            }
        )
    }

    deletingRule?.let { rule ->
        ConfirmDeleteDialog(
            title = if (lang == AppLanguage.EN) "Delete rule?" else "নিয়মটি মুছে ফেলবেন?",
            message = if (lang == AppLanguage.EN) {
                "\"${rule.title}\" will be removed for all members immediately."
            } else {
                "\"${rule.title}\" নিয়মটি সকল সদস্যের অ্যাপ থেকে তাৎক্ষণিকভাবে মুছে যাবে।"
            },
            onConfirm = {
                val id = rule.id
                deletingRule = null
                onDeleteRule(id) {}
            },
            onDismiss = { deletingRule = null }
        )
    }
}

@Composable
private fun RuleCard(
    orderNumber: Long,
    rule: SocietyRule,
    isAdmin: Boolean,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = s.language
    val numberLabel = remember(orderNumber, lang) {
        formatDigits(orderNumber.toString().padStart(2, '0'), lang)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize()
            .testTag("rule_card_${rule.id}"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = numberLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    if (rule.category.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = rule.category,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Text(
                        text = rule.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))

            Text(
                text = rule.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.15f
            )

            if (isAdmin) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier.testTag("edit_rule_${rule.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = s.edit,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier.testTag("delete_rule_${rule.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = s.delete,
                            tint = ExpenseCrimson,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RuleEditorSheet(
    existingRule: SocietyRule?,
    suggestedOrder: Long,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (title: String, body: String, category: String, orderIndex: Long) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = s.language
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(existingRule) { mutableStateOf(existingRule?.title.orEmpty()) }
    var body by remember(existingRule) { mutableStateOf(existingRule?.body.orEmpty()) }
    var category by remember(existingRule) {
        mutableStateOf(
            existingRule?.category?.takeIf { it.isNotBlank() }
                ?: IncomeExpenseCategories.ruleCategories.first()
        )
    }
    var orderText by remember(existingRule, suggestedOrder) {
        mutableStateOf(suggestedOrder.toString())
    }
    var categoryMenuExpanded by remember { mutableStateOf(false) }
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
                text = if (existingRule == null) s.addRuleTitle else s.editRuleTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = orderText,
                    onValueChange = { input -> orderText = input.filter { it.isDigit() } },
                    label = { Text(s.ruleOrderLabel) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(0.35f)
                        .testTag("rule_order_input")
                )

                Box(modifier = Modifier.weight(0.65f)) {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text(s.ruleCategoryLabel) },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = { categoryMenuExpanded = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.ArrowDropDown,
                                    contentDescription = s.ruleCategoryLabel
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { categoryMenuExpanded = true }
                            .testTag("rule_category_input")
                    )
                    DropdownMenu(
                        expanded = categoryMenuExpanded,
                        onDismissRequest = { categoryMenuExpanded = false }
                    ) {
                        IncomeExpenseCategories.ruleCategories.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat) },
                                onClick = {
                                    category = cat
                                    categoryMenuExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(s.ruleTitleLabel) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rule_title_input")
            )

            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text(s.ruleBodyLabel) },
                minLines = 4,
                maxLines = 10,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rule_body_input")
            )

            if (errorText != null) {
                Text(
                    text = errorText.orEmpty(),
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
                ) {
                    Text(s.cancel)
                }

                Button(
                    onClick = {
                        val trimmedTitle = title.trim()
                        val trimmedBody = body.trim()
                        val orderNum = (orderText.toLongOrNull() ?: suggestedOrder).coerceAtLeast(1L)
                        when {
                            trimmedTitle.length < 2 -> {
                                errorText = if (lang == AppLanguage.EN) {
                                    "Please enter a rule title."
                                } else {
                                    "অনুগ্রহ করে নিয়মের শিরোনাম লিখুন।"
                                }
                            }
                            trimmedBody.length < 4 -> {
                                errorText = if (lang == AppLanguage.EN) {
                                    "Please enter rule details."
                                } else {
                                    "অনুগ্রহ করে বিস্তারিত নিয়ম লিখুন।"
                                }
                            }
                            else -> {
                                errorText = null
                                onSave(trimmedTitle, trimmedBody, category.trim(), orderNum)
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_rule_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(if (existingRule == null) s.save else s.update)
                    }
                }
            }
        }
    }
}

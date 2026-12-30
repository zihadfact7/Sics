package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.InvestmentTypes
import com.example.data.ProposedInvestment
import com.example.data.decodeBase64ToBitmap
import com.example.data.encodeImageUriToBase64
import com.example.data.formatDigits
import com.example.data.formatMoney
import com.example.ui.components.PreSubmitImagePreviewDialog
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Compact preview section shown at the bottom of Home (#29).
 */
@Composable
fun ProposedInvestmentsHomeSection(
    proposals: List<ProposedInvestment>,
    onOpenAll: () -> Unit
) {
    val s = LocalAppStrings.current
    val isEn = s.language == AppLanguage.EN
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Lightbulb,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    s.proposedInvestmentsTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            OutlinedButton(
                onClick = onOpenAll,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("home_view_proposed_investments_btn")
            ) {
                Text(s.viewAll, style = MaterialTheme.typography.labelMedium)
            }
        }

        if (proposals.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                onClick = onOpenAll,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.Lightbulb,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Text(
                        text = if (isEn) {
                            "No proposed investments yet — tap to view or add."
                        } else {
                            "এখনো কোনো প্রস্তাবিত বিনিয়োগ নেই — দেখতে ট্যাপ করুন।"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            proposals.take(2).forEach { p ->
                val statusLabel = when (p.status) {
                    "approved" -> if (isEn) "Approved" else "অনুমোদিত"
                    "under_review" -> if (isEn) "In Review" else "পর্যালোচনায়"
                    "rejected" -> if (isEn) "Declined" else "বাতিল"
                    else -> if (isEn) "Proposed" else "প্রস্তাবিত"
                }
                val statusBg = when (p.status) {
                    "approved" -> MaterialTheme.colorScheme.primaryContainer
                    "under_review" -> MaterialTheme.colorScheme.secondaryContainer
                    "rejected" -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.tertiaryContainer
                }
                val statusFg = when (p.status) {
                    "approved" -> MaterialTheme.colorScheme.onPrimaryContainer
                    "under_review" -> MaterialTheme.colorScheme.onSecondaryContainer
                    "rejected" -> MaterialTheme.colorScheme.onErrorContainer
                    else -> MaterialTheme.colorScheme.onTertiaryContainer
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLowest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                    shadowElevation = 1.dp,
                    onClick = onOpenAll,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    p.location,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(8.dp))
                                Surface(shape = RoundedCornerShape(50.dp), color = statusBg) {
                                    Text(
                                        text = statusLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = statusFg,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                "${InvestmentTypes.label(p.investmentType, s.language)} • ${formatMoney(p.proposedAmount, s.language)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.secondary
                            )
                            if (p.expectedProfit.isNotBlank()) {
                                Text(
                                    p.expectedProfit,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProposedInvestmentsScreen(
    proposals: List<ProposedInvestment>,
    isAdmin: Boolean,
    isBusy: Boolean,
    onSaveProposal: (
        existing: ProposedInvestment?,
        location: String,
        investmentType: String,
        proposedAmount: Long,
        proposerName: String,
        durationYears: Long,
        expectedProfit: String,
        details: String,
        benefits: String,
        risks: String,
        imageBase64: String,
        docBase64: String,
        docName: String,
        status: String,
        onDone: () -> Unit
    ) -> Unit,
    onArchiveProposal: (ProposedInvestment) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    var editing by remember { mutableStateOf<ProposedInvestment?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.proposedInvestmentsTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("proposed_inv_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.close)
                    }
                }
            )
        },
        floatingActionButton = {
            if (isAdmin) {
                FloatingActionButton(
                    onClick = { editing = null; showEditor = true },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.testTag("add_proposed_inv_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = s.proposedInvestmentsTitle)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (proposals.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Lightbulb, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.secondary)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                if (s.language == AppLanguage.EN) "No proposed investments yet" else "এখনো কোনো প্রস্তাবিত বিনিয়োগ নেই",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                items(proposals, key = { it.id }) { p ->
                    val img = remember(p.imageBase64) { decodeBase64ToBitmap(p.imageBase64) }
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (img != null) {
                                Image(
                                    bitmap = img.asImageBitmap(),
                                    contentDescription = p.location,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(14.dp))
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(p.location, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(
                                        "${InvestmentTypes.label(p.investmentType, s.language)} • ${
                                            formatDigits(p.durationYears.toString(), s.language)
                                        } ${if (s.language == AppLanguage.EN) "yrs" else "বছর"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Text(
                                    formatMoney(p.proposedAmount, s.language),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (p.proposerName.isNotBlank()) {
                                Text(
                                    "${if (s.language == AppLanguage.EN) "Proposer" else "প্রস্তাবক"}: ${p.proposerName}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (p.expectedProfit.isNotBlank()) {
                                Text(
                                    "${if (s.language == AppLanguage.EN) "Expected Profit" else "সম্ভাব্য লাভ"}: ${p.expectedProfit}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (p.details.isNotBlank()) {
                                Text(p.details, style = MaterialTheme.typography.bodySmall)
                            }
                            if (p.benefits.isNotBlank()) {
                                Text(
                                    "${if (s.language == AppLanguage.EN) "Benefits" else "সুবিধা"}: ${p.benefits}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (p.risks.isNotBlank()) {
                                Text(
                                    "${if (s.language == AppLanguage.EN) "Risks" else "ঝুঁকি"}: ${p.risks}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                                )
                            }
                            if (isAdmin) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { editing = p; showEditor = true }, shape = RoundedCornerShape(10.dp)) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(s.edit, style = MaterialTheme.typography.labelMedium)
                                    }
                                    OutlinedButton(
                                        onClick = { onArchiveProposal(p) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(s.delete, style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    if (showEditor) {
        val context = LocalContext.current
        val existing = editing
        var location by remember(existing) { mutableStateOf(existing?.location ?: "") }
        var type by remember(existing) { mutableStateOf(existing?.investmentType ?: InvestmentTypes.LAND_PURCHASE) }
        var amount by remember(existing) { mutableStateOf(existing?.proposedAmount?.takeIf { it > 0L }?.toString() ?: "") }
        var proposer by remember(existing) { mutableStateOf(existing?.proposerName ?: "") }
        var duration by remember(existing) { mutableStateOf(existing?.durationYears?.toString() ?: "1") }
        var expectedProfit by remember(existing) { mutableStateOf(existing?.expectedProfit ?: "") }
        var details by remember(existing) { mutableStateOf(existing?.details ?: "") }
        var benefits by remember(existing) { mutableStateOf(existing?.benefits ?: "") }
        var risks by remember(existing) { mutableStateOf(existing?.risks ?: "") }
        var imageB64 by remember(existing) { mutableStateOf(existing?.imageBase64 ?: "") }
        var docB64 by remember(existing) { mutableStateOf(existing?.docBase64 ?: "") }
        var docName by remember(existing) { mutableStateOf(existing?.docName ?: "") }

        val scope = rememberCoroutineScope()
        val isEn = s.language == AppLanguage.EN
        var pendingProposalImgB64 by remember { mutableStateOf<String?>(null) }
        var pendingProposalDocB64 by remember { mutableStateOf<String?>(null) }
        var inspectProposalB64 by remember { mutableStateOf<Pair<String, String>?>(null) }

        val imgPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                scope.launch {
                    val remainingBudget = (960_000 - docB64.length).coerceAtLeast(80_000)
                    val targetMaxBytes = ((remainingBudget * 3L) / 4L).toInt().coerceIn(60_000, 680_000)
                    val res = withContext(Dispatchers.IO) {
                        encodeImageUriToBase64(context, uri, 1440, targetMaxBytes, remainingBudget)
                    }
                    res.onSuccess { pendingProposalImgB64 = it }
                        .onFailure { err ->
                            Toast.makeText(
                                context,
                                err.localizedMessage ?: if (isEn) "Could not load image." else "ছবি লোড করা যায়নি।",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                }
            }
        }
        val docPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
            if (uri != null) {
                scope.launch {
                    val remainingBudget = (960_000 - imageB64.length).coerceAtLeast(80_000)
                    val targetMaxBytes = ((remainingBudget * 3L) / 4L).toInt().coerceIn(60_000, 680_000)
                    val res = withContext(Dispatchers.IO) {
                        encodeImageUriToBase64(context, uri, 1440, targetMaxBytes, remainingBudget)
                    }
                    res.onSuccess { pendingProposalDocB64 = it }
                        .onFailure { err ->
                            Toast.makeText(
                                context,
                                err.localizedMessage ?: if (isEn) "Could not load document." else "ডকুমেন্ট লোড করা যায়নি।",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                }
            }
        }

        ModalBottomSheet(
            onDismissRequest = { showEditor = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(s.proposedInvestmentsTitle, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(InvestmentTypes.all) { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(InvestmentTypes.label(t, s.language)) })
                    }
                }
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text(if (s.language == AppLanguage.EN) "Location *" else "অবস্থান / জায়গা *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amount, onValueChange = { amount = it.filter { c -> c.isDigit() } }, label = { Text(s.amountLabel) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = duration, onValueChange = { duration = it.filter { c -> c.isDigit() } }, label = { Text(if (s.language == AppLanguage.EN) "Years" else "মেয়াদ (বছর)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, modifier = Modifier.width(110.dp))
                }
                OutlinedTextField(value = proposer, onValueChange = { proposer = it }, label = { Text(if (s.language == AppLanguage.EN) "Proposer Name" else "প্রস্তাবকের নাম") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = expectedProfit, onValueChange = { expectedProfit = it }, label = { Text(if (s.language == AppLanguage.EN) "Expected Profit" else "সম্ভাব্য লাভ") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text(s.descriptionLabel) }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = benefits, onValueChange = { benefits = it }, label = { Text(if (s.language == AppLanguage.EN) "Benefits" else "সম্ভাব্য সুবিধা") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = risks, onValueChange = { risks = it }, label = { Text(if (s.language == AppLanguage.EN) "Risks" else "ঝুঁকি") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (imageB64.isNotBlank()) "✓ ছবি" else "ছবি দিন")
                    }
                    OutlinedButton(onClick = { docPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (docB64.isNotBlank()) "✓ ডকুমেন্ট" else "ডকুমেন্ট")
                    }
                }
                if (imageB64.isNotBlank() || docB64.isNotBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (imageB64.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    inspectProposalB64 = imageB64 to (if (isEn) "Proposal Photo" else "প্রস্তাবনার ছবি")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (isEn) "Preview Photo" else "ছবি প্রিভিউ")
                            }
                        }
                        if (docB64.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    inspectProposalB64 = docB64 to (if (isEn) "Proposal Document" else "প্রস্তাবনার ডকুমেন্ট")
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (isEn) "Preview Doc" else "ডকুমেন্ট প্রিভিউ")
                            }
                        }
                    }
                }
                Button(
                    enabled = !isBusy && location.isNotBlank() && (amount.toLongOrNull() ?: 0L) > 0L,
                    onClick = {
                        onSaveProposal(
                            existing, location.trim(), type, amount.toLongOrNull() ?: 0L,
                            proposer.trim(), (duration.toLongOrNull() ?: 1L).coerceAtLeast(1L),
                            expectedProfit.trim(), details.trim(), benefits.trim(), risks.trim(),
                            imageB64, docB64, docName, existing?.status ?: "proposed"
                        ) { showEditor = false }
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text(s.save, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(20.dp))
            }
        }

        pendingProposalImgB64?.let { b64 ->
            PreSubmitImagePreviewDialog(
                imageBase64 = b64,
                title = if (isEn) "Verify Proposal Photo" else "প্রস্তাবনার ছবি যাচাই করুন",
                isEn = isEn,
                confirmLabel = if (isEn) "Attach Photo" else "যুক্ত করুন",
                onChangeImage = {
                    pendingProposalImgB64 = null
                    imgPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onConfirm = {
                    imageB64 = b64
                    pendingProposalImgB64 = null
                },
                onDismiss = { pendingProposalImgB64 = null }
            )
        }

        pendingProposalDocB64?.let { b64 ->
            PreSubmitImagePreviewDialog(
                imageBase64 = b64,
                title = if (isEn) "Verify Document" else "ডকুমেন্ট যাচাই করুন",
                isEn = isEn,
                confirmLabel = if (isEn) "Attach Document" else "যুক্ত করুন",
                onChangeImage = {
                    pendingProposalDocB64 = null
                    docPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                onConfirm = {
                    docB64 = b64
                    docName = "proposal_doc_${System.currentTimeMillis()}.jpg"
                    pendingProposalDocB64 = null
                },
                onDismiss = { pendingProposalDocB64 = null }
            )
        }

        inspectProposalB64?.let { (b64, title) ->
            PreSubmitImagePreviewDialog(
                imageBase64 = b64,
                title = title,
                isEn = isEn,
                confirmLabel = null,
                onDismiss = { inspectProposalB64 = null }
            )
        }
    }
}

package com.example.ui.screens

import android.graphics.Bitmap
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.HomeWork
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.window.Dialog
import com.example.data.Investment
import com.example.data.InvestmentTypes
import com.example.data.LedgerTransaction
import com.example.data.decodeBase64ToBitmap
import com.example.data.encodeImageUriToBase64
import com.example.ui.components.PreSubmitImagePreviewDialog
import com.example.ui.components.ProfileImageCropDialog
import com.example.ui.components.decodeSampledBitmapFromUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.data.formatLocalizedDate
import com.example.data.formatMoney
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings

/**
 * Current Investments screen (#15):
 * Admin CRUD + soft-delete (auto-synced to ledger expenses);
 * Members read-only + view/download agreement documents via zero-permission SAF.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvestmentsScreen(
    investments: List<Investment>,
    transactions: List<LedgerTransaction>,
    totalInvestment: Long,
    isAdmin: Boolean,
    isBusy: Boolean,
    onSaveInvestment: (
        existing: Investment?,
        investmentType: String,
        title: String,
        amount: Long,
        sellerName: String,
        details: String,
        agreementDocBase64: String,
        agreementDocName: String,
        ownerPhotoBase64: String,
        extraDocBase64: String,
        extraDocName: String,
        dateMillis: Long,
        onDone: () -> Unit
    ) -> Unit,
    onArchiveInvestment: (Investment) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    val context = LocalContext.current

    var editing by remember { mutableStateOf<Investment?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var viewing by remember { mutableStateOf<Investment?>(null) }
    var previewBitmapBase64 by remember { mutableStateOf<String?>(null) }
    var pendingSaveDoc by remember { mutableStateOf<Pair<String, String>?>(null) }

    val saveDocLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("image/jpeg")
    ) { uri ->
        val payload = pendingSaveDoc
        pendingSaveDoc = null
        if (uri != null && payload != null) {
            try {
                val bytes = Base64.decode(payload.second, Base64.DEFAULT)
                val out = context.contentResolver.openOutputStream(uri)
                    ?: error("Output stream unavailable")
                out.use { it.write(bytes) }
                Toast.makeText(
                    context,
                    if (s.language == AppLanguage.EN) "Document saved!" else "ডকুমেন্ট সংরক্ষণ হয়েছে!",
                    Toast.LENGTH_SHORT
                ).show()
            } catch (_: Exception) {
                Toast.makeText(
                    context,
                    if (s.language == AppLanguage.EN) "Failed to save document." else "ডকুমেন্ট সংরক্ষণ করা যায়নি।",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(s.currentInvestmentsTitle, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("investments_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.close)
                    }
                }
            )
        },
        floatingActionButton = {
            if (isAdmin) {
                FloatingActionButton(
                    onClick = { editing = null; showEditor = true },
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary,
                    modifier = Modifier.testTag("add_investment_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = s.currentInvestmentsTitle)
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.HomeWork,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (s.language == AppLanguage.EN) "Total Invested" else "সর্বমোট বর্তমান বিনিয়োগ",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
                            )
                            Text(
                                text = formatMoney(totalInvestment, s.language),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }
            }

            if (investments.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.HomeWork, contentDescription = null, modifier = Modifier.size(44.dp), tint = MaterialTheme.colorScheme.tertiary)
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = if (s.language == AppLanguage.EN) "No active investments yet" else "এখনো কোনো বর্তমান বিনিয়োগ নেই",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else {
                items(investments, key = { it.id }) { inv ->
                    val linkedCount = transactions.count { !it.archived && it.investmentId == inv.id }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        onClick = { viewing = inv },
                        modifier = Modifier.fillMaxWidth().testTag("investment_card_${inv.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                val ownerBmp = remember(inv.ownerPhotoBase64) { decodeBase64ToBitmap(inv.ownerPhotoBase64) }
                                if (ownerBmp != null) {
                                    Image(
                                        bitmap = ownerBmp.asImageBitmap(),
                                        contentDescription = inv.sellerName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(12.dp))
                                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.HomeWork, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(inv.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${InvestmentTypes.label(inv.investmentType, s.language)} • ${formatLocalizedDate(inv.dateMillis, s.language)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    if (inv.sellerName.isNotBlank()) {
                                        Text(inv.sellerName, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        formatMoney(inv.amount, s.language),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                    Text(
                                        "$linkedCount ${s.entriesSuffix}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (inv.details.isNotBlank()) {
                                Text(inv.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            if (isAdmin) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = { editing = inv; showEditor = true }, shape = RoundedCornerShape(10.dp)) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(s.edit, style = MaterialTheme.typography.labelMedium)
                                    }
                                    OutlinedButton(
                                        onClick = { onArchiveInvestment(inv) },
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

    // Detail Sheet with Agreement view/export & per-investment history
    viewing?.let { inv ->
        val history = transactions.filter { !it.archived && it.investmentId == inv.id }
        ModalBottomSheet(
            onDismissRequest = { viewing = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(inv.title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text(
                    "${InvestmentTypes.label(inv.investmentType, s.language)} • ${formatMoney(inv.amount, s.language)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.tertiary
                )
                if (inv.sellerName.isNotBlank()) {
                    Text(
                        "${if (s.language == AppLanguage.EN) "Owner / Seller" else "মালিক / বিক্রেতা"}: ${inv.sellerName}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                if (inv.details.isNotBlank()) {
                    Text(inv.details, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                // Agreement document view / download
                if (inv.agreementDocBase64.isNotBlank()) {
                    val bmp = remember(inv.agreementDocBase64) { decodeBase64ToBitmap(inv.agreementDocBase64) }
                    Text(if (s.language == AppLanguage.EN) "Agreement Paper" else "চুক্তিপত্র", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    if (bmp != null) {
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Agreement",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(14.dp))
                                .clickable { previewBitmapBase64 = inv.agreementDocBase64 }
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val name = inv.agreementDocName.ifBlank { "agreement_${inv.id}.jpg" }
                            pendingSaveDoc = name to inv.agreementDocBase64
                            saveDocLauncher.launch(name)
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (s.language == AppLanguage.EN) "Download Agreement" else "চুক্তিপত্র সেভ করুন")
                    }
                }

                if (inv.extraDocBase64.isNotBlank()) {
                    OutlinedButton(
                        onClick = { previewBitmapBase64 = inv.extraDocBase64 },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (s.language == AppLanguage.EN) "View Extra Document" else "অতিরিক্ত ডকুমেন্ট দেখুন")
                    }
                }

                Text(
                    if (s.language == AppLanguage.EN) "Transaction History" else "এই বিনিয়োগের লেনদেন ইতিহাস",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (history.isEmpty()) {
                    Text(s.noEntriesFound, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    history.forEach { tx ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${tx.title} (${formatLocalizedDate(tx.dateMillis, s.language)})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text(formatMoney(tx.amount, s.language), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }

    if (showEditor) {
        InvestmentEditorSheet(
            existing = editing,
            isBusy = isBusy,
            onDismiss = { showEditor = false },
            onSave = { type, title, amt, seller, details, agrB64, agrName, ownerB64, extraB64, extraName, dateMillis ->
                onSaveInvestment(
                    editing, type, title, amt, seller, details,
                    agrB64, agrName, ownerB64, extraB64, extraName, dateMillis
                ) { showEditor = false }
            }
        )
    }

    previewBitmapBase64?.let { b64 ->
        val bmp = remember(b64) { decodeBase64ToBitmap(b64) }
        if (bmp != null) {
            Dialog(onDismissRequest = { previewBitmapBase64 = null }) {
                Surface(shape = RoundedCornerShape(18.dp)) {
                    Image(
                        bitmap = bmp.asImageBitmap(),
                        contentDescription = "Document Preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxWidth().padding(8.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InvestmentEditorSheet(
    existing: Investment?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Long, String, String, String, String, String, String, String, Long) -> Unit
) {
    val s = LocalAppStrings.current
    val context = LocalContext.current

    var type by remember(existing) { mutableStateOf(existing?.investmentType ?: InvestmentTypes.LAND_LEASE) }
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var amount by remember(existing) { mutableStateOf(existing?.amount?.takeIf { it > 0L }?.toString() ?: "") }
    var seller by remember(existing) { mutableStateOf(existing?.sellerName ?: "") }
    var details by remember(existing) { mutableStateOf(existing?.details ?: "") }
    var agrB64 by remember(existing) { mutableStateOf(existing?.agreementDocBase64 ?: "") }
    var agrName by remember(existing) { mutableStateOf(existing?.agreementDocName ?: "") }
    var ownerB64 by remember(existing) { mutableStateOf(existing?.ownerPhotoBase64 ?: "") }
    var extraB64 by remember(existing) { mutableStateOf(existing?.extraDocBase64 ?: "") }
    var extraName by remember(existing) { mutableStateOf(existing?.extraDocName ?: "") }

    val scope = rememberCoroutineScope()
    val isEn = s.language == AppLanguage.EN
    var pendingAgrB64 by remember { mutableStateOf<String?>(null) }
    var pendingExtraB64 by remember { mutableStateOf<String?>(null) }
    var pendingOwnerBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var inspectDoc by remember { mutableStateOf<Pair<String, String>?>(null) }

    val agrPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    encodeImageUriToBase64(context, uri, 960, 260_000, 360_000)
                }
                res.onSuccess { pendingAgrB64 = it }
                    .onFailure { Toast.makeText(context, it.localizedMessage, Toast.LENGTH_SHORT).show() }
            }
        }
    }
    val ownerPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    decodeSampledBitmapFromUri(context, uri, maxDim = 1024)
                }
                res.onSuccess { pendingOwnerBitmap = it }
                    .onFailure { Toast.makeText(context, it.localizedMessage, Toast.LENGTH_SHORT).show() }
            }
        }
    }
    val extraPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    encodeImageUriToBase64(context, uri, 960, 240_000, 340_000)
                }
                res.onSuccess { pendingExtraB64 = it }
                    .onFailure { Toast.makeText(context, it.localizedMessage, Toast.LENGTH_SHORT).show() }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                if (existing == null) s.currentInvestmentsTitle else s.edit,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(InvestmentTypes.all) { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text(InvestmentTypes.label(t, s.language)) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(if (s.language == AppLanguage.EN) "Investment Title *" else "বিনিয়োগের শিরোনাম *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it.filter { c -> c.isDigit() } },
                label = { Text(s.amountLabel) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = seller,
                onValueChange = { seller = it },
                label = { Text(if (s.language == AppLanguage.EN) "Owner / Seller Name *" else "জমির মালিক / বিক্রেতার নাম *") },
                isError = title.isNotBlank() && (amount.toLongOrNull() ?: 0L) > 0L && seller.isBlank(),
                supportingText = if (title.isNotBlank() && (amount.toLongOrNull() ?: 0L) > 0L && seller.isBlank()) {
                    { Text(if (isEn) "Owner / Seller name is required" else "মালিক বা বিক্রেতার নাম আবশ্যক") }
                } else null,
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = details,
                onValueChange = { details = it },
                label = { Text(s.descriptionLabel) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )

            // Zero-permission Photo Picker attachment buttons
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { agrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (agrB64.isNotBlank()) "✓ চুক্তি" else "চুক্তিপত্র", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { ownerPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Person, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (ownerB64.isNotBlank()) "✓ মালিক" else "ছবি", maxLines = 1)
                }
                OutlinedButton(
                    onClick = { extraPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (extraB64.isNotBlank()) "✓ দলিল" else "ডকুমেন্ট", maxLines = 1)
                }
            }

            if (agrB64.isNotBlank() || ownerB64.isNotBlank() || extraB64.isNotBlank()) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    if (agrB64.isNotBlank()) {
                        TextButton(
                            onClick = { inspectDoc = agrB64 to (if (isEn) "Agreement Document" else "চুক্তিপত্র") },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (isEn) "Preview Agr." else "চুক্তি দেখুন", maxLines = 1) }
                    }
                    if (ownerB64.isNotBlank()) {
                        TextButton(
                            onClick = { inspectDoc = ownerB64 to (if (isEn) "Owner Photo" else "মালিকের ছবি") },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (isEn) "Preview Photo" else "ছবি দেখুন", maxLines = 1) }
                    }
                    if (extraB64.isNotBlank()) {
                        TextButton(
                            onClick = { inspectDoc = extraB64 to (if (isEn) "Extra Document" else "অতিরিক্ত দলিল") },
                            modifier = Modifier.weight(1f)
                        ) { Text(if (isEn) "Preview Doc" else "দলিল দেখুন", maxLines = 1) }
                    }
                }
            }

            val combinedImageLen = agrB64.length + ownerB64.length + extraB64.length
            val overImageLimit = combinedImageLen > 940_000
            if (overImageLimit) {
                Text(
                    text = if (isEn) {
                        "Combined attachments exceed the 1 MB limit. Please replace one image with a smaller file."
                    } else {
                        "তিনটি ছবির সম্মিলিত আকার ১ MB সীমা ছাড়িয়ে গেছে। অনুগ্রহ করে একটি ছবি ছোট করে দিন।"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            Button(
                enabled = !isBusy && !overImageLimit && title.isNotBlank() && seller.isNotBlank() && (amount.toLongOrNull() ?: 0L) > 0L,
                onClick = {
                    onSave(
                        type, title.trim(), amount.toLongOrNull() ?: 0L, seller.trim(), details.trim(),
                        agrB64, agrName, ownerB64, extraB64, extraName,
                        existing?.dateMillis ?: System.currentTimeMillis()
                    )
                },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text(s.save, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(20.dp))
        }
    }

    pendingAgrB64?.let { b64 ->
        PreSubmitImagePreviewDialog(
            imageBase64 = b64,
            title = if (isEn) "Verify Agreement" else "চুক্তিপত্র যাচাই করুন",
            isEn = isEn,
            confirmLabel = if (isEn) "Attach" else "যুক্ত করুন",
            onChangeImage = {
                pendingAgrB64 = null
                agrPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onConfirm = {
                agrB64 = b64
                agrName = "agreement_${System.currentTimeMillis()}.jpg"
                pendingAgrB64 = null
            },
            onDismiss = { pendingAgrB64 = null }
        )
    }

    pendingExtraB64?.let { b64 ->
        PreSubmitImagePreviewDialog(
            imageBase64 = b64,
            title = if (isEn) "Verify Document" else "দলিল যাচাই করুন",
            isEn = isEn,
            confirmLabel = if (isEn) "Attach" else "যুক্ত করুন",
            onChangeImage = {
                pendingExtraB64 = null
                extraPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onConfirm = {
                extraB64 = b64
                extraName = "doc_${System.currentTimeMillis()}.jpg"
                pendingExtraB64 = null
            },
            onDismiss = { pendingExtraB64 = null }
        )
    }

    pendingOwnerBitmap?.let { bmp ->
        ProfileImageCropDialog(
            sourceBitmap = bmp,
            isEn = isEn,
            outputSizePx = 300,
            maxBytes = 120_000,
            maxBase64Len = 180_000,
            onDismiss = { pendingOwnerBitmap = null },
            onCropped = { encoded ->
                ownerB64 = encoded
                pendingOwnerBitmap = null
            }
        )
    }

    inspectDoc?.let { (b64, docTitle) ->
        PreSubmitImagePreviewDialog(
            imageBase64 = b64,
            title = docTitle,
            isEn = isEn,
            confirmLabel = null,
            onDismiss = { inspectDoc = null }
        )
    }
}

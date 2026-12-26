package com.example.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.HourglassTop
import androidx.compose.material.icons.filled.Payment
import androidx.compose.material.icons.filled.Savings
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LedgerTransaction
import com.example.data.Member
import com.example.data.MemberPaymentSummary
import com.example.data.MemberRankStanding
import com.example.data.MonthlyPaymentStatus
import com.example.data.PaymentSubmission
import com.example.data.decodeBase64ToBitmap
import com.example.data.formatBangladeshDateTime
import com.example.data.formatDigits
import com.example.data.formatMoney
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.ui.platform.LocalContext
import com.example.data.encodeImageUriToBase64
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.pressBounce
import com.example.ui.theme.LocalAppColors
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.HeroChampagne
import com.example.ui.theme.HeroMintMuted
import com.example.ui.theme.HeroObsidianEnd
import com.example.ui.theme.HeroObsidianMid
import com.example.ui.theme.HeroObsidianStart
import com.example.ui.theme.HeroRoseMuted

/**
 * Private personal account tab (#23B, #23C, #25):
 * Profile card, Rank, personal Total Saved (with modern financial icon),
 * monthly savings & flat ৳100 fine, separate Loan balance, and GMT+6 history.
 */
@Composable
fun MyAccountScreen(
    isAdmin: Boolean,
    ownMember: Member?,
    userDisplayName: String,
    userEmail: String,
    paymentSummary: MemberPaymentSummary?,
    ownRanking: MemberRankStanding?,
    transactions: List<LedgerTransaction>,
    submissions: List<PaymentSubmission>,
    onOpenSettings: () -> Unit,
    onOpenPayment: () -> Unit,
    onOpenRanking: () -> Unit,
    onUpdateProfilePhoto: (memberId: String, photoBase64: String) -> Unit = { _, _ -> }
) {
    val s = LocalAppStrings.current
    val appColors = LocalAppColors.current
    val context = LocalContext.current
    val isEn = s.language == AppLanguage.EN
    val photoBitmap = remember(ownMember?.photoBase64) {
        decodeBase64ToBitmap(ownMember?.photoBase64.orEmpty())
    }
    val memberPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val memberId = ownMember?.id.orEmpty()
        if (uri != null && memberId.isNotBlank()) {
            encodeImageUriToBase64(
                context = context,
                uri = uri,
                maxDim = 256,
                maxBytes = 90_000,
                maxBase64Len = 135_000
            ).onSuccess { encoded ->
                onUpdateProfilePhoto(memberId, encoded)
            }
        }
    }

    val personalTxs = remember(transactions, ownMember?.id, ownMember?.email) {
        if (ownMember == null) {
            emptyList()
        } else {
            transactions.filter { tx ->
                !tx.archived && (
                    tx.memberId == ownMember.id ||
                        (ownMember.email.isNotBlank() && tx.memberEmail.equals(ownMember.email, ignoreCase = true))
                    )
            }
        }
    }

    val personalSubmissions = remember(submissions, ownMember?.id) {
        if (ownMember == null) submissions
        else submissions.filter { it.memberId == ownMember.id || it.memberEmail.equals(ownMember.email, ignoreCase = true) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = s.myAccountTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                OutlinedButton(
                    onClick = onOpenSettings,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("my_account_settings_button")
                ) {
                    Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (s.language == AppLanguage.EN) "Settings" else "সেটিংস")
                }
            }
        }

        // Premium Personal Profile Card
        item {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(HeroObsidianStart, HeroObsidianMid, HeroObsidianEnd)
                            )
                        )
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .pressBounce()
                                    .then(
                                        if (ownMember != null) {
                                            Modifier.clickable {
                                                memberPhotoPicker.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                        } else Modifier
                                    )
                                    .testTag("my_account_avatar_picker")
                            ) {
                                if (photoBitmap != null) {
                                    Image(
                                        bitmap = photoBitmap.asImageBitmap(),
                                        contentDescription = ownMember?.fullName ?: userDisplayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(66.dp)
                                            .clip(CircleShape)
                                            .align(Alignment.Center)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(66.dp)
                                            .clip(CircleShape)
                                            .align(Alignment.Center)
                                            .background(Brush.linearGradient(listOf(HeroChampagne, HeroMintMuted))),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = (ownMember?.fullName ?: userDisplayName).take(1).ifBlank { "S" },
                                            style = MaterialTheme.typography.headlineSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF062520)
                                        )
                                    }
                                }
                                if (ownMember != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = HeroChampagne,
                                        shadowElevation = 3.dp,
                                        modifier = Modifier
                                            .size(26.dp)
                                            .align(Alignment.BottomEnd)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.CameraAlt,
                                                contentDescription = if (isEn) "Change profile photo" else "প্রোফাইল ছবি পরিবর্তন করুন",
                                                tint = Color(0xFF1F1602),
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = ownMember?.fullName?.ifBlank { userDisplayName } ?: userDisplayName.ifBlank { userEmail },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = ownMember?.designation?.ifBlank { if (isAdmin) s.adminBadge else s.memberBadge }
                                        ?: if (isAdmin) s.adminBadge else s.memberBadge,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HeroChampagne
                                )
                                if (ownMember != null) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Badge,
                                            contentDescription = null,
                                            tint = Color.White.copy(alpha = 0.7f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "ID: ${ownMember.memberCode.ifBlank { "—" }} • ${
                                                formatDigits(ownMember.effectiveShareCount.toString(), s.language)
                                            } ${s.sharesLabel}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.8f)
                                        )
                                    }
                                }
                            }

                            // Rank badge
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = HeroChampagne.copy(alpha = 0.2f),
                                onClick = onOpenRanking,
                                modifier = Modifier.testTag("my_account_rank_pill")
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Icon(
                                        Icons.Default.EmojiEvents,
                                        contentDescription = null,
                                        tint = HeroChampagne,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = if (ownRanking != null) {
                                            "#${formatDigits(ownRanking.rank.toString(), s.language)}"
                                        } else {
                                            "—"
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                        if (ownMember != null && !isAdmin) {
                            Text(
                                text = if (isEn) {
                                    "Tap your avatar to update profile photo only. Other details are managed by Admin."
                                } else {
                                    "ছবি পরিবর্তন করতে আপনার ছবিতে ট্যাপ করুন। অন্য সব তথ্য অ্যাডমিন দ্বারা নিয়ন্ত্রিত।"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.72f)
                            )
                        }

                        // Personal Total Saved (#23C modern financial icon!)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White.copy(alpha = 0.09f)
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
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(HeroMintMuted.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Savings,
                                        contentDescription = null,
                                        tint = HeroMintMuted,
                                        modifier = Modifier.size(26.dp)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (s.language == AppLanguage.EN) "My Total Saved" else "আমার মোট সঞ্চয় জমা",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                    Text(
                                        text = formatMoney(ownMember?.totalDeposited ?: 0L, s.language),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

                        // Advance & Separate Loan quick pills
                        if (ownMember != null && (ownMember.advanceBalance > 0L || ownMember.loanToSocietyBalance > 0L)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = HeroMintMuted.copy(alpha = 0.14f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = if (s.language == AppLanguage.EN) "Advance Savings" else "অগ্রিম সঞ্চয়",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HeroMintMuted
                                        )
                                        Text(
                                            text = formatMoney(ownMember.advanceBalance, s.language),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = HeroChampagne.copy(alpha = 0.16f),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = if (s.language == AppLanguage.EN) "Loan (Returnable)" else "ধার (ফেরতযোগ্য)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HeroChampagne
                                        )
                                        Text(
                                            text = formatMoney(ownMember.loanToSocietyBalance, s.language),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Current Month Dues & Flat ৳100 Fine Breakdown
        if (paymentSummary != null) {
            item {
                val isOverdue = paymentSummary.status == MonthlyPaymentStatus.OVERDUE_FINE
                val isPaid = paymentSummary.status == MonthlyPaymentStatus.PAID
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        when {
                            isPaid -> MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                            isOverdue -> MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                            else -> MaterialTheme.colorScheme.outlineVariant
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (isPaid) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                                contentDescription = null,
                                tint = when {
                                    isPaid -> MaterialTheme.colorScheme.primary
                                    isOverdue -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.secondary
                                }
                            )
                            Text(
                                text = if (isPaid) s.paymentPaidTitle else s.dueThisMonthMine,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(s.baseShareDue, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatMoney(paymentSummary.baseMonthlyDue, s.language), fontWeight = FontWeight.SemiBold)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(s.lateFineFlatLabel, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                formatMoney(paymentSummary.fineAmount, s.language),
                                fontWeight = FontWeight.SemiBold,
                                color = if (paymentSummary.fineAmount > 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(s.paidThisMonth, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatMoney(paymentSummary.paidThisMonth, s.language), fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                        }
                        if (!isPaid) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(s.totalDueLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(
                                    formatMoney(paymentSummary.totalRemainingDue, s.language),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            }
                            Button(
                                onClick = onOpenPayment,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.fillMaxWidth().height(48.dp)
                            ) {
                                Icon(Icons.Default.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(if (s.language == AppLanguage.EN) "Pay Now" else "এখনই পেমেন্ট করুন")
                            }
                        }
                    }
                }
            }
        }

        // Verification Requests History (Exact GMT+6 Date & Time!)
        if (personalSubmissions.isNotEmpty()) {
            item {
                Text(
                    text = if (s.language == AppLanguage.EN) "Payment Verification History" else "পেমেন্ট ভেরিফিকেশন ইতিহাস",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            items(personalSubmissions, key = { "sub_${it.id}" }) { sub ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = when (sub.status) {
                                "approved" -> Icons.Default.CheckCircle
                                "rejected" -> Icons.Default.WarningAmber
                                else -> Icons.Default.HourglassTop
                            },
                            contentDescription = null,
                            tint = when (sub.status) {
                                "approved" -> MaterialTheme.colorScheme.primary
                                "rejected" -> MaterialTheme.colorScheme.error
                                else -> MaterialTheme.colorScheme.secondary
                            }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (sub.paymentKind) {
                                    "advance" -> if (s.language == AppLanguage.EN) "Advance Savings" else "অগ্রিম সঞ্চয়"
                                    "loan" -> if (s.language == AppLanguage.EN) "Loan to Society" else "সমিতিকে ধার"
                                    else -> if (s.language == AppLanguage.EN) "Monthly Savings" else "মাসিক সঞ্চয়"
                                } + " • ${sub.methodLabel}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = formatBangladeshDateTime(
                                    if (sub.submittedAtMillis > 0L) sub.submittedAtMillis
                                    else sub.createdAt?.toDate()?.time ?: 0L,
                                    s.language
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (sub.transactionId.isNotBlank()) {
                                Text(
                                    text = "TrxID: ${sub.transactionId}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = formatMoney(sub.amount, s.language),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = when (sub.status) {
                                    "approved" -> if (s.language == AppLanguage.EN) "Approved" else "অনুমোদিত"
                                    "rejected" -> if (s.language == AppLanguage.EN) "Rejected" else "বাতিল"
                                    else -> if (s.language == AppLanguage.EN) "Pending" else "যাচাই চলছে"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = when (sub.status) {
                                    "approved" -> MaterialTheme.colorScheme.primary
                                    "rejected" -> MaterialTheme.colorScheme.error
                                    else -> MaterialTheme.colorScheme.secondary
                                }
                            )
                        }
                    }
                }
            }
        }

        // Personal Deposit / Loan History
        item {
            Text(
                text = s.depositHistory,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
        if (personalTxs.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = s.noDepositHistory,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }
        } else {
            items(personalTxs, key = { "tx_${it.id}" }) { tx ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (tx.loanType) MaterialTheme.colorScheme.tertiaryContainer
                                    else MaterialTheme.colorScheme.primaryContainer
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (tx.loanType) Icons.Default.Handshake else Icons.Default.AccountBalanceWallet,
                                contentDescription = null,
                                tint = if (tx.loanType) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tx.title.ifBlank { tx.category },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatBangladeshDateTime(
                                    if (tx.submittedAtMillis > 0L) tx.submittedAtMillis else tx.dateMillis,
                                    s.language
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = formatMoney(tx.amount, s.language, showSign = true, isExpense = !tx.incomeType),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (tx.incomeType) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

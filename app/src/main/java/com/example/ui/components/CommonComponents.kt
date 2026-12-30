package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.data.FundSummary
import com.example.data.LedgerTransaction
import com.example.data.Member
import com.example.data.MemberPaymentSummary
import com.example.data.MonthlyPaymentStatus
import com.example.data.decodeBase64ToBitmap
import com.example.data.effectiveTransactionDateTimeMillis
import com.example.data.formatBangladeshDateTimeWithSeconds
import com.example.data.formatDigits
import com.example.data.formatLocalizedDate
import com.example.data.formatMoney
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseCrimson
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.HeroChampagne
import com.example.ui.theme.HeroMintMuted
import com.example.ui.theme.HeroObsidianEnd
import com.example.ui.theme.HeroObsidianMid
import com.example.ui.theme.HeroObsidianStart
import com.example.ui.theme.HeroRoseMuted
import com.example.ui.theme.JadeTertiary
import com.example.ui.theme.JadeTertiaryContainer
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.SlateWarning
import com.example.ui.theme.SlateWarningContainer

@Composable
fun SocietyLogoAvatar(
    logoBase64: String,
    contentDescription: String,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val decodedBitmap = remember(logoBase64) { decodeBase64ToBitmap(logoBase64) }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_sics_logo)
    } else null

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xFFF9F7EA))
            .border(1.5.dp, GoldSecondary.copy(alpha = 0.65f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (decodedBitmap != null) {
            Image(
                bitmap = decodedBitmap.asImageBitmap(),
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AsyncImage(
                model = R.drawable.img_sics_logo,
                contentDescription = contentDescription,
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun MemberAvatar(
    photoBase64: String,
    fullName: String,
    active: Boolean,
    size: Dp = 46.dp,
    modifier: Modifier = Modifier
) {
    val bitmap = remember(photoBase64) { decodeBase64ToBitmap(photoBase64) }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(
                if (active) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.surfaceContainerHigh
            )
            .border(
                width = if (bitmap != null) 1.5.dp else 0.dp,
                color = if (bitmap != null) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                else Color.Transparent,
                shape = CircleShape
            ),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = fullName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val initial = fullName.firstOrNull()?.toString()
            if (initial != null) {
                Text(
                    text = initial,
                    style = if (size >= 60.dp) MaterialTheme.typography.headlineSmall
                    else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (active) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(size * 0.55f)
                )
            }
        }
    }
}

@Composable
fun PaymentAlertBanner(
    summary: MemberPaymentSummary,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val lang = s.language

    val isNormalDue = summary.status == MonthlyPaymentStatus.DUE_OPEN
    val isPaid = summary.status == MonthlyPaymentStatus.PAID

    val (bgBrush, borderColor, icon, iconTint, titleColor, titleText, bodyText) = when (summary.status) {
        MonthlyPaymentStatus.DUE_OPEN -> PaymentBannerStyle(
            bgBrush = Brush.linearGradient(
                listOf(
                    MaterialTheme.colorScheme.surfaceContainerLowest,
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                )
            ),
            borderColor = MaterialTheme.colorScheme.outlineVariant,
            icon = Icons.Rounded.NotificationsActive,
            iconTint = MaterialTheme.colorScheme.primary,
            titleColor = MaterialTheme.colorScheme.onSurface,
            titleText = s.paymentDueBannerTitle,
            bodyText = s.paymentDueBannerBody
        )
        MonthlyPaymentStatus.WARNING -> PaymentBannerStyle(
            bgBrush = Brush.linearGradient(listOf(Color(0xFF7A4B08), SlateWarning)),
            borderColor = HeroChampagne.copy(alpha = 0.65f),
            icon = Icons.Rounded.WarningAmber,
            iconTint = Color(0xFFFFEAB0),
            titleColor = Color.White,
            titleText = s.paymentWarningBannerTitle,
            bodyText = s.paymentWarningBannerBody
        )
        MonthlyPaymentStatus.OVERDUE_FINE -> PaymentBannerStyle(
            bgBrush = Brush.linearGradient(listOf(Color(0xFF731E24), ExpenseCrimson)),
            borderColor = HeroRoseMuted.copy(alpha = 0.6f),
            icon = Icons.Rounded.ErrorOutline,
            iconTint = Color(0xFFFFDAD6),
            titleColor = Color.White,
            titleText = s.paymentOverdueBannerTitle,
            bodyText = s.paymentOverdueBannerBody
        )
        MonthlyPaymentStatus.PAID -> PaymentBannerStyle(
            bgBrush = Brush.linearGradient(listOf(JadeTertiaryContainer, JadeTertiaryContainer)),
            borderColor = JadeTertiary.copy(alpha = 0.35f),
            icon = Icons.Rounded.CheckCircle,
            iconTint = JadeTertiary,
            titleColor = JadeTertiary,
            titleText = s.paymentPaidTitle,
            bodyText = s.paymentPaidBody
        )
    }

    val useDarkInk = isPaid || isNormalDue
    val secondaryTextColor = if (useDarkInk) MaterialTheme.colorScheme.onSurfaceVariant else Color.White.copy(alpha = 0.92f)
    val amountColor = if (isNormalDue) MaterialTheme.colorScheme.primary else Color(0xFFFFEAB0)
    val dividerColor = if (isNormalDue) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.22f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(bgBrush)
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .padding(horizontal = 13.dp, vertical = 10.dp)
            .testTag("payment_alert_banner")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                isPaid -> JadeTertiary.copy(alpha = 0.14f)
                                isNormalDue -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                else -> Color.White.copy(alpha = 0.18f)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = titleText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = titleColor
                    )
                    Text(
                        text = bodyText,
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryTextColor
                    )
                }
                if (!isPaid) {
                    Text(
                        text = formatMoney(summary.totalRemainingDue, lang),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = amountColor,
                        softWrap = false
                    )
                }
            }

            if (!isPaid) {
                HorizontalDivider(color = dividerColor)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${s.baseShareDue}: ${formatMoney(summary.baseMonthlyDue, lang)}" +
                            if (summary.paidThisMonth > 0L) " • -${formatMoney(summary.paidThisMonth, lang)}" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = secondaryTextColor,
                        modifier = Modifier.weight(1f)
                    )
                    if (summary.fineAmount > 0L) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = HeroChampagne.copy(alpha = 0.26f)
                        ) {
                            Text(
                                text = "+${formatMoney(summary.fineAmount, lang)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFFFEAB0),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = s.paidThisMonth,
                        style = MaterialTheme.typography.bodySmall,
                        color = JadeTertiary,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = formatMoney(summary.paidThisMonth, lang),
                        style = MaterialTheme.typography.titleSmall,
                        color = JadeTertiary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private data class PaymentBannerStyle(
    val bgBrush: Brush,
    val borderColor: Color,
    val icon: ImageVector,
    val iconTint: Color,
    val titleColor: Color,
    val titleText: String,
    val bodyText: String
)

@Composable
private fun PaymentBreakdownRow(label: String, value: String, color: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, style = MaterialTheme.typography.bodySmall, color = color)
        Text(text = value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
fun FullImagePreviewDialog(
    imageBase64: String,
    title: String,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    val bitmap = remember(imageBase64) { decodeBase64ToBitmap(imageBase64) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_image_preview_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = s.close, tint = Color.White)
                }
            }
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center)
                        .padding(vertical = 64.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
            }
        }
    }
}

@Composable
fun FundSummaryHeroCard(
    summary: FundSummary,
    title: String? = null,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val lang = s.language
    val gradient = remember {
        Brush.linearGradient(
            colors = listOf(
                HeroObsidianStart,
                HeroObsidianMid,
                HeroObsidianEnd
            )
        )
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(gradient)
            .border(
                width = 1.dp,
                color = GoldSecondary.copy(alpha = 0.35f),
                shape = RoundedCornerShape(26.dp)
            )
            .padding(22.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title ?: s.societyFund,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White.copy(alpha = 0.85f)
                )
                if (subtitle != null) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = GoldSecondary.copy(alpha = 0.25f)
                    ) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = HeroChampagne,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = formatMoney(summary.currentBalance, lang),
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(18.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                FundMetricPill(
                    label = s.totalIncome,
                    amount = formatMoney(summary.totalIncome, lang),
                    icon = Icons.Rounded.ArrowDownward,
                    iconBg = HeroMintMuted.copy(alpha = 0.22f),
                    iconTint = HeroMintMuted,
                    modifier = Modifier.weight(1f)
                )
                FundMetricPill(
                    label = s.projectExpenseOverall,
                    amount = formatMoney(summary.totalExpense, lang),
                    icon = Icons.Rounded.ArrowUpward,
                    iconBg = HeroRoseMuted.copy(alpha = 0.22f),
                    iconTint = HeroRoseMuted,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            FundMetricPill(
                label = s.currentInvestmentsTitle,
                amount = formatMoney(summary.totalInvestment, lang),
                icon = Icons.Rounded.TrendingUp,
                iconBg = HeroChampagne.copy(alpha = 0.22f),
                iconTint = HeroChampagne,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun FundMetricPill(
    label: String,
    amount: String,
    icon: ImageVector,
    iconBg: Color,
    iconTint: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White.copy(alpha = 0.09f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f)
            )
            Text(
                text = amount,
                style = MaterialTheme.typography.titleSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TransactionRowCard(
    transaction: LedgerTransaction,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val appColors = LocalAppColors.current
    val lang = s.language
    val isIncome = transaction.incomeType
    val isFine = transaction.lateFineType
    val isInvestment = transaction.investmentEntry
    val badgeBg = when {
        isInvestment -> MaterialTheme.colorScheme.secondaryContainer
        isFine -> appColors.warningContainer
        isIncome -> appColors.infoContainer
        else -> appColors.dangerContainer
    }
    val badgeTint = when {
        isInvestment -> MaterialTheme.colorScheme.secondary
        isFine -> appColors.warning
        isIncome -> appColors.info
        else -> appColors.danger
    }
    var showProofDialog by remember { mutableStateOf(false) }
    val formattedDateTime = remember(transaction.dateMillis, transaction.submittedAtMillis, transaction.createdAt, lang) {
        formatBangladeshDateTimeWithSeconds(effectiveTransactionDateTimeMillis(transaction), lang)
    }
    val formattedAmount = remember(transaction.amount, lang, isIncome) {
        formatMoney(transaction.amount, lang, showSign = true, isExpense = !isIncome)
    }
    val paymentMethodLabel = remember(transaction.paymentMethod, transaction.receivedBy) {
        when (transaction.paymentMethod) {
            "hand_cash" -> {
                if (transaction.receivedBy.isNotBlank()) "Hand Cash • ${transaction.receivedBy}"
                else "Hand Cash"
            }
            "bank" -> "Bank"
            "bkash" -> "bKash"
            "nagad" -> "Nagad"
            else -> ""
        }
    }
    val hasMetaRow = transaction.memberName.isNotBlank() ||
        (!isFine && transaction.fineAmount > 0L) ||
        paymentMethodLabel.isNotBlank() ||
        transaction.proofBase64.isNotBlank()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.58f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(badgeBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = when {
                            isFine -> Icons.Rounded.WarningAmber
                            isInvestment -> Icons.Rounded.TrendingUp
                            isIncome -> Icons.Rounded.ArrowDownward
                            else -> Icons.Rounded.ArrowUpward
                        },
                        contentDescription = when {
                            isInvestment -> s.currentInvestmentsTitle
                            isIncome -> s.incomeLabel
                            else -> s.projectExpenseOverall
                        },
                        tint = badgeTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = transaction.title,
                        style = MaterialTheme.typography.titleSmall.copy(lineHeight = 19.sp),
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (transaction.category.isNotBlank()) {
                        Text(
                            text = transaction.category,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = formattedDateTime,
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = formattedAmount,
                        style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = badgeTint,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (isFine || isInvestment) {
                        val chipBg = if (isInvestment) MaterialTheme.colorScheme.secondaryContainer else appColors.warningContainer
                        val chipText = if (isInvestment) MaterialTheme.colorScheme.onSecondaryContainer else appColors.onWarningContainer
                        val chipBorder = if (isInvestment) MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f) else appColors.warning.copy(alpha = 0.35f)
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = chipBg,
                            border = BorderStroke(0.8.dp, chipBorder)
                        ) {
                            Text(
                                text = when {
                                    isFine -> if (lang == AppLanguage.EN) "Fine" else "জরিমানা"
                                    else -> if (lang == AppLanguage.EN) "Investment" else "বিনিয়োগ"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = chipText,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            if (hasMetaRow) {
                HorizontalDivider(
                    thickness = 0.5.dp,
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (transaction.memberName.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = transaction.memberName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (!isFine && transaction.fineAmount > 0L) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = appColors.dangerContainer
                        ) {
                            Text(
                                text = "${s.fineShort}: ${formatMoney(transaction.fineAmount, lang)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = appColors.onDangerContainer,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    if (paymentMethodLabel.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerHigh
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Payments,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = paymentMethodLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    if (transaction.proofBase64.isNotBlank()) {
                        Surface(
                            onClick = { showProofDialog = true },
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                            modifier = Modifier.testTag("tx_view_proof_${transaction.id}")
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Image,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (lang == AppLanguage.EN) "View Proof" else "প্রমাণ দেখুন",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showProofDialog && transaction.proofBase64.isNotBlank()) {
        val proofBitmap = remember(transaction.proofBase64) {
            decodeBase64ToBitmap(transaction.proofBase64)
        }
        Dialog(
            onDismissRequest = { showProofDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (lang == AppLanguage.EN) "Payment Proof" else "পেমেন্ট প্রমাণ",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { showProofDialog = false }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = if (lang == AppLanguage.EN) "Close" else "বন্ধ করুন"
                            )
                        }
                    }
                    if (proofBitmap != null) {
                        Image(
                            bitmap = proofBitmap.asImageBitmap(),
                            contentDescription = if (lang == AppLanguage.EN) "Payment proof image" else "পেমেন্ট প্রমাণের ছবি",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(360.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        )
                    } else {
                        Text(
                            text = if (lang == AppLanguage.EN) "Could not load image." else "ছবি লোড করা যায়নি।",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MemberCard(
    member: Member,
    paymentSummary: MemberPaymentSummary? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    val lang = s.language

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MemberAvatar(
                photoBase64 = member.photoBase64,
                fullName = member.fullName,
                active = member.activeStatus,
                size = 46.dp
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = member.fullName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (!member.activeStatus) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ExpenseContainer
                        ) {
                            Text(
                                text = s.inactiveStatus,
                                style = MaterialTheme.typography.labelSmall,
                                color = ExpenseCrimson,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = "${member.memberCode} • ${formatDigits(member.effectiveShareCount.toString(), lang)} ${s.sharesLabel} • ${formatMoney(member.effectiveMonthlyTarget, lang)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = member.email,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (paymentSummary != null && member.activeStatus) {
                        val (chipBg, chipFg, chipText) = when (paymentSummary.status) {
                            MonthlyPaymentStatus.PAID -> Triple(
                                JadeTertiaryContainer,
                                JadeTertiary,
                                if (lang == AppLanguage.EN) "Paid" else "পরিশোধিত"
                            )
                            MonthlyPaymentStatus.DUE_OPEN -> Triple(
                                MaterialTheme.colorScheme.primaryContainer,
                                MaterialTheme.colorScheme.primary,
                                if (lang == AppLanguage.EN) "Due" else "বকেয়া"
                            )
                            MonthlyPaymentStatus.WARNING -> Triple(
                                SlateWarningContainer,
                                SlateWarning,
                                if (lang == AppLanguage.EN) "Warning" else "সতর্কতা"
                            )
                            MonthlyPaymentStatus.OVERDUE_FINE -> Triple(
                                ExpenseContainer,
                                ExpenseCrimson,
                                if (lang == AppLanguage.EN) "+৳100 Fine" else "+৳১০০ জরিমানা"
                            )
                        }
                        Surface(shape = RoundedCornerShape(5.dp), color = chipBg) {
                            Text(
                                text = chipText,
                                style = MaterialTheme.typography.labelSmall,
                                color = chipFg,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = formatMoney(member.totalDeposited, lang),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = s.totalDeposited,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun ReadOnlyNoticeBanner(
    text: String? = null,
    modifier: Modifier = Modifier
) {
    val s = LocalAppStrings.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Outlined.Lock,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text ?: s.readOnlyNotice,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
fun EmptyStateView(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 36.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
        }
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val s = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(message) },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Text(s.delete, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(s.cancel)
            }
        }
    )
}

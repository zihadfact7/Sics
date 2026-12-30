package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RemoveCircleOutline
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FundSummary
import com.example.data.formatDigits
import com.example.data.formatLocalizedMonthYear
import com.example.data.formatMoney
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ExpenseCrimson
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.HeroAmberMuted
import com.example.ui.theme.HeroChampagne
import com.example.ui.theme.HeroMintMuted
import com.example.ui.theme.HeroObsidianEnd
import com.example.ui.theme.HeroObsidianMid
import com.example.ui.theme.HeroObsidianStart
import com.example.ui.theme.HeroRoseMuted
import com.example.ui.theme.JadeTertiary
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.numeric
import kotlin.math.roundToInt

private val FundGreenAccent = HeroMintMuted
private val FundCoralAccent = HeroRoseMuted
private val FundAmberAccent = HeroAmberMuted

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FundManagementDashboardCard(
    summary: FundSummary,
    isAdmin: Boolean,
    onAddDepositClick: () -> Unit,
    onAddExpenseClick: () -> Unit,
    onEditFundClick: () -> Unit,
    onViewHistoryClick: () -> Unit,
    onOpenInvestmentsClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val appColors = LocalAppColors.current
    val animatedBalance = rememberAnimatedLong(summary.currentBalance)
    val s = LocalAppStrings.current
    val lang = s.language
    val monthLabel = remember(lang) { formatLocalizedMonthYear(System.currentTimeMillis(), lang) }

    val outflowTotal = summary.totalExpense + summary.totalInvestment
    val overallBase = maxOf(summary.totalIncome, outflowTotal).coerceAtLeast(0L)
    val expenseRatioTarget = when {
        overallBase <= 0L -> 0f
        else -> (summary.totalExpense.toFloat() / overallBase.toFloat()).coerceIn(0f, 1f)
    }
    val investmentRatioTarget = when {
        overallBase <= 0L -> 0f
        else -> (summary.totalInvestment.toFloat() / overallBase.toFloat()).coerceIn(0f, 1f)
    }
    val remainingRatioTarget = when {
        overallBase <= 0L -> 0f
        summary.totalIncome <= outflowTotal -> 0f
        else -> ((summary.totalIncome - outflowTotal).toFloat() / overallBase.toFloat()).coerceIn(0f, 1f)
    }

    val animatedRemaining by animateFloatAsState(
        targetValue = remainingRatioTarget,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "fund_remaining_sweep"
    )
    val animatedExpense by animateFloatAsState(
        targetValue = expenseRatioTarget,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "fund_expense_sweep"
    )
    val animatedInvestment by animateFloatAsState(
        targetValue = investmentRatioTarget,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "fund_investment_sweep"
    )

    val monthlyTotal = summary.thisMonthCollected + summary.thisMonthDue
    val collectedRatioTarget = if (monthlyTotal > 0L) {
        (summary.thisMonthCollected.toFloat() / monthlyTotal.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedCollectedRatio by animateFloatAsState(
        targetValue = collectedRatioTarget,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "monthly_collected_bar"
    )
    val collectionPct = if (monthlyTotal > 0L) (collectedRatioTarget * 100f).roundToInt() else 100

    val heroBrush = remember {
        Brush.linearGradient(
            colors = listOf(HeroObsidianStart, HeroObsidianMid, HeroObsidianEnd)
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("fund_management_dashboard_card"),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.78f)),
        shadowElevation = 0.dp
    ) {
        Column {
            // Section A: Overall Financial Summary (Refined obsidian-teal header + animated Donut chart)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(heroBrush)
                    .padding(horizontal = 18.dp, vertical = 18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    // Header row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.overallSummaryTitle,
                                style = MaterialTheme.typography.labelMedium,
                                color = HeroChampagne,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = s.currentFundBalance,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = Color.White.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = monthLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        if (isAdmin) {
                            IconButton(
                                onClick = onEditFundClick,
                                modifier = Modifier.testTag("edit_fund_chart_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Edit,
                                    contentDescription = s.editFundBtn,
                                    tint = HeroChampagne
                                )
                            }
                        }
                    }

                    // Balance + Donut Chart Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val balanceText = formatMoney(animatedBalance, lang)
                            val balanceFontSize = when {
                                balanceText.length >= 13 -> 22.sp
                                balanceText.length >= 10 -> 26.sp
                                else -> 30.sp
                            }
                            Text(
                                text = balanceText,
                                style = MaterialTheme.typography.displaySmall.numeric().copy(
                                    fontSize = balanceFontSize,
                                    lineHeight = (balanceFontSize.value + 6f).sp
                                ),
                                color = if (summary.currentBalance >= 0L) Color.White else HeroRoseMuted,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            val txCount = formatDigits(summary.totalTransactionsCount.toString(), lang)
                            Text(
                                text = "$txCount ${s.entriesSuffix}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                MiniLegendDot(
                                    color = FundGreenAccent,
                                    label = s.currentFundBalance
                                )
                                MiniLegendDot(
                                    color = FundCoralAccent,
                                    label = s.projectExpenseOverall
                                )
                                MiniLegendDot(
                                    color = HeroChampagne,
                                    label = s.currentInvestmentsTitle
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        // Animated Donut Ring Chart
                        Box(
                            modifier = Modifier.size(100.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            val remainPct = if (overallBase > 0L) (remainingRatioTarget * 100f).roundToInt() else 0
                            Canvas(modifier = Modifier.size(100.dp)) {
                                val strokeWidth = 12.dp.toPx()
                                val inset = strokeWidth / 2f + 2.dp.toPx()
                                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                                val topLeft = Offset(inset, inset)

                                // Subtle inner halo ring for financial chart depth
                                drawArc(
                                    color = HeroChampagne.copy(alpha = 0.14f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = Offset(inset + 8.dp.toPx(), inset + 8.dp.toPx()),
                                    size = Size(arcSize.width - 16.dp.toPx(), arcSize.height - 16.dp.toPx()),
                                    style = Stroke(width = 1.dp.toPx())
                                )

                                // Base track
                                drawArc(
                                    color = Color.White.copy(alpha = 0.13f),
                                    startAngle = 0f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    topLeft = topLeft,
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                )
                                val visibleSegments = listOf(animatedRemaining, animatedExpense, animatedInvestment).count { it > 0.02f }
                                val gapDeg = if (visibleSegments > 1) 4f else 0f
                                var startAngle = -90f
                                // Remaining Fund arc (Mint)
                                if (animatedRemaining > 0f) {
                                    val sweep = 360f * animatedRemaining
                                    drawArc(
                                        color = FundGreenAccent,
                                        startAngle = startAngle,
                                        sweepAngle = (sweep - gapDeg).coerceAtLeast(1f),
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                    startAngle += sweep
                                }
                                // Project Expense arc (Coral — strictly excluding investments)
                                if (animatedExpense > 0f) {
                                    val sweep = 360f * animatedExpense
                                    drawArc(
                                        color = FundCoralAccent,
                                        startAngle = startAngle,
                                        sweepAngle = (sweep - gapDeg).coerceAtLeast(1f),
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                    startAngle += sweep
                                }
                                // Current Investment arc (Champagne Gold — strictly separate)
                                if (animatedInvestment > 0f) {
                                    val sweep = 360f * animatedInvestment
                                    drawArc(
                                        color = HeroChampagne,
                                        startAngle = startAngle,
                                        sweepAngle = (sweep - gapDeg).coerceAtLeast(1f),
                                        useCenter = false,
                                        topLeft = topLeft,
                                        size = arcSize,
                                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                                    )
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${formatDigits(remainPct.toString(), lang)}%",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (lang == AppLanguage.EN) "Retained" else "জমা আছে",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.78f)
                                )
                            }
                        }
                    }

                    // Overall Summary Metrics — spacious 2-col row + full-width Investments bar (ZERO clipped text!)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OverallMetricTile(
                                label = s.totalDepositedOverall,
                                amount = formatMoney(summary.totalIncome, lang),
                                accent = FundGreenAccent,
                                modifier = Modifier.weight(1f)
                            )
                            OverallMetricTile(
                                label = s.projectExpenseOverall,
                                amount = formatMoney(summary.totalExpense, lang),
                                accent = FundCoralAccent,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(GoldSecondary.copy(alpha = 0.22f))
                                .border(
                                    width = 1.dp,
                                    color = HeroChampagne.copy(alpha = 0.58f),
                                    shape = RoundedCornerShape(14.dp)
                                )
                                .clickable(onClick = onOpenInvestmentsClick)
                                .padding(horizontal = 14.dp, vertical = 11.dp)
                                .testTag("home_investments_tile"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(HeroChampagne.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TrendingUp,
                                    contentDescription = null,
                                    tint = HeroChampagne,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Text(
                                text = s.currentInvestmentsTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = formatMoney(summary.totalInvestment, lang),
                                style = MaterialTheme.typography.titleMedium.numeric(),
                                color = HeroChampagne,
                                fontWeight = FontWeight.Bold
                            )
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = HeroChampagne.copy(alpha = 0.9f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Section B: Current Month Summary + Horizontal Comparison Bar Chart
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.monthlySummaryTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = if (summary.thisMonthDue == 0L && summary.thisMonthCollected > 0L) {
                            JadeTertiary.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ) {
                        Text(
                            text = "${s.collectionRateLabel}: ${formatDigits(collectionPct.toString(), lang)}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Animated Stacked Horizontal Bar Chart (Collected vs Due)
                val dueBarColor = if (summary.thisMonthDue > 0L) FundAmberAccent else JadeTertiary
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(14.dp)
                        .clip(RoundedCornerShape(50.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    if (monthlyTotal <= 0L) return@Canvas
                    val collectedWidth = size.width * animatedCollectedRatio
                    // Draw full track as Due color when there is due
                    if (summary.thisMonthDue > 0L) {
                        drawRoundRect(
                            color = dueBarColor,
                            topLeft = Offset.Zero,
                            size = size,
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                    }
                    // Draw Collected portion on top in Deep Emerald / Jade
                    if (collectedWidth > 0f) {
                        drawRoundRect(
                            color = JadeTertiary,
                            topLeft = Offset.Zero,
                            size = Size(collectedWidth, size.height),
                            cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                        )
                    }
                }

                // Two monthly metric cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MonthlyMetricCard(
                        label = s.collectedThisMonth,
                        amount = formatMoney(summary.thisMonthCollected, lang),
                        dotColor = JadeTertiary,
                        valueColor = JadeTertiary,
                        containerColor = JadeTertiary.copy(alpha = 0.08f),
                        modifier = Modifier.weight(1f)
                    )
                    MonthlyMetricCard(
                        label = if (summary.isDueSocietyWide) s.dueThisMonthAll else s.dueThisMonthMine,
                        amount = formatMoney(summary.thisMonthDue, lang),
                        dotColor = if (summary.thisMonthDue > 0L) ExpenseCrimson else JadeTertiary,
                        valueColor = if (summary.thisMonthDue > 0L) ExpenseCrimson else JadeTertiary,
                        containerColor = if (summary.thisMonthDue > 0L) ExpenseCrimson.copy(alpha = 0.08f)
                        else JadeTertiary.copy(alpha = 0.08f),
                        modifier = Modifier.weight(1f)
                    )
                }

                // Section C: Admin Control Bar (Add Deposit, Add Project Expense, Edit Fund, History)
                if (isAdmin) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FundActionChip(
                            icon = Icons.Rounded.Add,
                            label = s.addDepositShort,
                            tint = appColors.success,
                            onClick = onAddDepositClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("fund_add_deposit_chip")
                        )
                        FundActionChip(
                            icon = Icons.Rounded.RemoveCircleOutline,
                            label = s.addProjectExpenseShort,
                            tint = appColors.danger,
                            onClick = onAddExpenseClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("fund_add_expense_chip")
                        )
                        FundActionChip(
                            icon = Icons.Rounded.Edit,
                            label = s.editFundBtn,
                            tint = MaterialTheme.colorScheme.primary,
                            onClick = onEditFundClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("fund_edit_summary_chip")
                        )
                        FundActionChip(
                            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
                            label = s.txHistoryShort,
                            tint = appColors.info,
                            onClick = onViewHistoryClick,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("fund_history_chip")
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.88f)
        )
    }
}

@Composable
private fun OverallMetricTile(
    label: String,
    amount: String,
    accent: Color,
    highlighted: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (highlighted) GoldSecondary.copy(alpha = 0.24f)
                else Color.White.copy(alpha = 0.11f)
            )
            .border(
                width = 1.dp,
                color = if (highlighted) HeroChampagne.copy(alpha = 0.65f) else Color.White.copy(alpha = 0.16f),
                shape = RoundedCornerShape(14.dp)
            )
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 11.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                color = Color.White.copy(alpha = 0.88f)
            )
        }
        Text(
            text = amount,
            style = MaterialTheme.typography.titleMedium.numeric(),
            color = Color.White,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun MonthlyMetricCard(
    label: String,
    amount: String,
    dotColor: Color,
    valueColor: Color,
    containerColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(containerColor)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(lineHeight = 14.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = amount,
            style = MaterialTheme.typography.titleMedium.numeric(),
            color = valueColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun FundActionChip(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .heightIn(min = 66.dp)
            .pressBounce()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.2.dp, tint.copy(alpha = 0.36f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp, lineHeight = 13.sp),
                color = tint,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditFundSummarySheet(
    summary: FundSummary,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (openingDeposit: Long, openingExpense: Long) -> Unit,
    onOpenLedger: () -> Unit
) {
    val s = LocalAppStrings.current
    val lang = s.language
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var totalDepositText by remember(summary.totalIncome) {
        mutableStateOf(summary.totalIncome.toString())
    }
    var totalExpenseText by remember(summary.totalExpense) {
        mutableStateOf(summary.totalExpense.toString())
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val desiredDeposit = totalDepositText.toLongOrNull() ?: 0L
    val desiredExpense = totalExpenseText.toLongOrNull() ?: 0L
    val previewBalance = desiredDeposit - desiredExpense - summary.totalInvestment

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
                text = s.editFundSheetTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = s.editFundSheetDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = s.currentFundBalance,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = formatMoney(previewBalance, lang),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (previewBalance >= 0L) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                    )
                }
            }

            OutlinedTextField(
                value = totalDepositText,
                onValueChange = { input -> totalDepositText = input.filter { it.isDigit() } },
                label = { Text(s.desiredTotalDepositLabel) },
                supportingText = {
                    Text("${s.recordedInLedgerLabel}: ${formatMoney(summary.txIncome, lang)}")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_fund_deposit_input")
            )

            OutlinedTextField(
                value = totalExpenseText,
                onValueChange = { input -> totalExpenseText = input.filter { it.isDigit() } },
                label = { Text(s.desiredTotalExpenseLabel) },
                supportingText = {
                    Text("${s.recordedInLedgerLabel}: ${formatMoney(summary.txExpense, lang)}")
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_fund_expense_input")
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.42f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.currentInvestmentsTitle,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = if (lang == AppLanguage.EN) {
                                "Tracked separately from Project Expense"
                            } else {
                                "প্রকল্প ব্যয় থেকে সম্পূর্ণ আলাদা হিসাব"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.78f)
                        )
                    }
                    Text(
                        text = formatMoney(summary.totalInvestment, lang),
                        style = MaterialTheme.typography.titleMedium.numeric(),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            Text(
                text = s.openingAdjustmentNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (validationError != null) {
                Text(
                    text = validationError.orEmpty(),
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            OutlinedButton(
                onClick = {
                    onDismiss()
                    onOpenLedger()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(s.ledgerTitle)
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
                        when {
                            desiredDeposit < summary.txIncome -> {
                                validationError = if (lang == AppLanguage.EN) {
                                    "Total deposit cannot be lower than recorded ledger deposits (${formatMoney(summary.txIncome, lang)}). Edit entries in Ledger."
                                } else {
                                    "মোট জমা খাতায় রেকর্ডকৃত আয়ের (${formatMoney(summary.txIncome, lang)}) চেয়ে কম হতে পারে না। আয়-ব্যয় খাতা থেকে এন্ট্রি সম্পাদনা করুন।"
                                }
                            }
                            desiredExpense < summary.txExpense -> {
                                validationError = if (lang == AppLanguage.EN) {
                                    "Total expense cannot be lower than recorded ledger expenses (${formatMoney(summary.txExpense, lang)}). Edit entries in Ledger."
                                } else {
                                    "প্রকল্পে ব্যয় খাতায় রেকর্ডকৃত খরচের (${formatMoney(summary.txExpense, lang)}) চেয়ে কম হতে পারে না। আয়-ব্যয় খাতা থেকে এন্ট্রি সম্পাদনা করুন।"
                                }
                            }
                            else -> {
                                validationError = null
                                onSave(
                                    desiredDeposit - summary.txIncome,
                                    desiredExpense - summary.txExpense
                                )
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_fund_summary_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(s.update)
                    }
                }
            }
        }
    }
}

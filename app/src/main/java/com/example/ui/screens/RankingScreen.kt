package com.example.ui.screens

import android.app.Activity
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.example.data.MemberRankStanding
import com.example.data.PublicMemberProfile
import com.example.data.RANKING_FRESH_START_MILLIS
import com.example.data.RankBoardEntry
import com.example.data.calculateMemberRankings
import com.example.data.countPendingRankingEntriesForYear
import com.example.data.currentBangladeshYear
import com.example.data.decodeBase64ToBitmap
import com.example.data.extractAvailableRankingYears
import com.example.data.formatBangladeshDateTime
import com.example.data.formatDigits
import com.example.data.localizedMonthName
import com.example.data.pointsForMonthlyPosition
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.pressBounce
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.PlayfairDisplayFontFamily
import com.example.ui.theme.numeric

// Multi-color Jewel-Tone Championship Palette (distinct from rest of app, NOT monochrome gold/black!)
private val HeaderIndigo = Color(0xFF1E1B4B)
private val HeaderSapphire = Color(0xFF173D7A)
private val HeaderTeal = Color(0xFF0E6166)

private val FirstSapphireTop = Color(0xFF1E3A8A)
private val FirstSapphireBot = Color(0xFF0F2557)
private val FirstAmberGold = Color(0xFFF59E0B)
private val FirstAmberLight = Color(0xFFFDE68A)

private val SecondTealTop = Color(0xFF0F766E)
private val SecondTealBot = Color(0xFF0E4442)
private val SecondSilver = Color(0xFFE2E8F0)
private val SecondMint = Color(0xFF5EEAD4)

private val ThirdPlumTop = Color(0xFF6B21A8)
private val ThirdPlumBot = Color(0xFF3B0764)
private val ThirdCopper = Color(0xFFFB923C)
private val ThirdCopperDeep = Color(0xFFEA580C)

private val ListCanvasLight = Color(0xFFF1F5FB)
private val ListCanvasDark = Color(0xFF0C1424)
private val RowSurfaceLight = Color(0xFFFFFFFF)
private val RowSurfaceDark = Color(0xFF16213A)

private val RankAccentPalette = listOf(
    Color(0xFF2563EB), // Blue
    Color(0xFF0D9488), // Teal
    Color(0xFF7C3AED), // Violet
    Color(0xFFE11D48), // Rose
    Color(0xFFD97706), // Amber
    Color(0xFF0891B2)  // Cyan
)

/**
 * Annual Combined Ranking Screen — Multi-Color Jewel-Tone Championship UI:
 * - Distinct Royal Indigo / Sapphire / Teal highlighted header spanning behind the status bar
 *   with crisp white status bar icons (restored on dispose).
 * - Compact clickable Rules Pill tucked right on the right side of the Header.
 * - Distinct multi-hue Top 3 Cards (#1 Sapphire+Amber Gold, #2 Teal+Silver, #3 Plum+Copper).
 * - Rank Badge attached directly beside EVERY member's Avatar (Top 3 & Lower List).
 * - Clean, uncluttered Lower Ranking List showing only Position, Avatar+Badge, Name & Total Points.
 * - Ranking Rules & point calculation math remain strictly unchanged.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RankingScreen(
    rankBoardEntries: List<RankBoardEntry> = emptyList(),
    publicMembers: List<PublicMemberProfile> = emptyList(),
    fallbackRankings: List<MemberRankStanding> = emptyList(),
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    val lang = s.language
    val isEn = lang == AppLanguage.EN
    val isDark = LocalIsDarkTheme.current
    val view = LocalView.current

    // Force crisp white status bar icons over the deep highlighted Ranking header and restore on exit
    DisposableEffect(view, isDark) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val previousLightStatusBars = controller?.isAppearanceLightStatusBars ?: !isDark
        controller?.isAppearanceLightStatusBars = false
        onDispose {
            controller?.isAppearanceLightStatusBars = previousLightStatusBars
        }
    }

    val currentYear = remember { currentBangladeshYear() }
    val availableYears = remember(rankBoardEntries, currentYear) {
        extractAvailableRankingYears(rankBoardEntries, currentYear)
    }
    var selectedYear by remember(availableYears) {
        mutableIntStateOf(if (availableYears.contains(currentYear)) currentYear else availableYears.first())
    }
    var showRulesSheet by remember { mutableStateOf(false) }
    var selectedMemberForBreakdown by remember { mutableStateOf<MemberRankStanding?>(null) }

    val rankings = remember(rankBoardEntries, publicMembers, selectedYear, fallbackRankings) {
        if (rankBoardEntries.isNotEmpty()) {
            calculateMemberRankings(
                entries = rankBoardEntries,
                publicMembers = publicMembers,
                year = selectedYear
            )
        } else if (selectedYear == currentYear) {
            fallbackRankings
        } else {
            emptyList()
        }
    }
    val pendingCount = remember(rankBoardEntries, selectedYear) {
        countPendingRankingEntriesForYear(rankBoardEntries, selectedYear)
    }
    val isActiveYear = selectedYear == currentYear

    val topThree = remember(rankings) { rankings.take(3) }
    val others = remember(rankings) { if (rankings.size > 3) rankings.drop(3) else emptyList() }

    val pageBg = if (isDark) ListCanvasDark else ListCanvasLight
    val cardBg = if (isDark) RowSurfaceDark else RowSurfaceLight
    val primaryText = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)
    val secondaryText = if (isDark) Color(0xFF94A3B8) else Color(0xFF475569)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(pageBg)
    ) {
        // Highlighted Header extending cleanly behind Status Bar (fixes invisible status bar icons!)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(HeaderIndigo, HeaderSapphire, HeaderTeal)
                    )
                )
        ) {
            // Subtle decorative geometric circles inside header banner
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.06f),
                    radius = size.width * 0.28f,
                    center = Offset(size.width * 0.92f, size.height * 0.2f)
                )
                drawCircle(
                    color = FirstAmberGold.copy(alpha = 0.10f),
                    radius = size.width * 0.18f,
                    center = Offset(size.width * 0.12f, size.height * 0.95f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Header Row aligned with Back Button + Compact Rules Card on RIGHT
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.28f)),
                        modifier = Modifier
                            .size(48.dp)
                            .pressBounce(0.92f)
                            .testTag("ranking_back_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = s.close,
                                tint = Color.White,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = FirstAmberLight,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isEn) "Annual Ranking" else "বার্ষিক র‍্যাংকিং",
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = if (isEn) "Yearly Leaderboard • $selectedYear"
                            else "বার্ষিক লিডারবোর্ড • ${formatDigits(selectedYear.toString(), lang)}",
                            color = Color.White.copy(alpha = 0.80f),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }

                    // Compact Rules Card tucked on the RIGHT side of the Header!
                    Surface(
                        onClick = { showRulesSheet = true },
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White.copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, FirstAmberLight.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .height(48.dp)
                            .pressBounce(0.94f)
                            .testTag("ranking_point_chart_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.MenuBook,
                                contentDescription = if (isEn) "Point Rules" else "পয়েন্ট নিয়ম",
                                tint = FirstAmberLight,
                                modifier = Modifier.size(16.dp)
                            )
                            Column(verticalArrangement = Arrangement.Center) {
                                Text(
                                    text = if (isEn) "Rules" else "নিয়মাবলী",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = if (isEn) "Point Chart" else "পয়েন্ট চার্ট",
                                    color = FirstAmberLight,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Year Selector Chips + Active/History Status Pill inside Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        availableYears.forEach { year ->
                            val selected = year == selectedYear
                            FilterChip(
                                selected = selected,
                                onClick = { selectedYear = year },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Default.CalendarMonth,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = {
                                    Text(
                                        text = formatDigits(year.toString(), lang),
                                        fontWeight = FontWeight.Bold
                                    )
                                },
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = Color.White.copy(alpha = 0.28f),
                                    selectedBorderColor = FirstAmberLight
                                ),
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = Color.White.copy(alpha = 0.12f),
                                    labelColor = Color.White,
                                    iconColor = Color.White.copy(alpha = 0.9f),
                                    selectedContainerColor = FirstAmberGold,
                                    selectedLabelColor = Color(0xFF1A1203),
                                    selectedLeadingIconColor = Color(0xFF1A1203)
                                ),
                                modifier = Modifier.testTag("ranking_year_chip_$year")
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = if (isActiveYear) Color(0xFF10B981).copy(alpha = 0.24f)
                        else Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(
                            0.8.dp,
                            if (isActiveYear) Color(0xFF6EE7B7).copy(alpha = 0.7f)
                            else Color.White.copy(alpha = 0.35f)
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (isActiveYear) Color(0xFF6EE7B7) else FirstAmberLight)
                            )
                            Text(
                                text = if (isActiveYear) {
                                    if (isEn) "Active" else "চলমান"
                                } else {
                                    if (isEn) "Saved" else "সংরক্ষিত"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Scrollable Multi-Color Leaderboard Body
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (rankings.isEmpty()) {
                    item {
                        EmptyRankBoardCard(
                            year = selectedYear,
                            pendingCount = pendingCount,
                            lang = lang,
                            cardBg = cardBg,
                            primaryText = primaryText,
                            secondaryText = secondaryText
                        )
                    }
                } else {
                    // Top 3 Multi-Color Jewel Championship Section
                    if (topThree.isNotEmpty()) {
                        item {
                            StaggeredEntrance(index = 0) {
                                JewelTopThreeSection(
                                    topThree = topThree,
                                    year = selectedYear,
                                    lang = lang,
                                    onMemberClick = { selectedMemberForBreakdown = it }
                                )
                            }
                        }
                    }

                    // Lower Standings (4th onwards)
                    if (others.isNotEmpty()) {
                        item {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, start = 2.dp, end = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = if (isEn) "All Standings" else "অন্যান্য সদস্যদের অবস্থান",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = primaryText
                                )
                                HorizontalDivider(
                                    modifier = Modifier.weight(1f),
                                    color = (if (isDark) Color.White else Color(0xFF0F172A)).copy(alpha = 0.12f)
                                )
                            }
                        }

                        itemsIndexed(
                            items = others,
                            key = { _, item -> "${selectedYear}_${item.memberId}" },
                            contentType = { _, _ -> "rank_row" }
                        ) { idx, standing ->
                            val accent = RankAccentPalette[idx % RankAccentPalette.size]
                            StaggeredEntrance(index = idx + 1, delayPerItemMs = 30) {
                                JewelRankRow(
                                    standing = standing,
                                    accentColor = accent,
                                    cardBg = cardBg,
                                    primaryText = primaryText,
                                    secondaryText = secondaryText,
                                    isDark = isDark,
                                    lang = lang,
                                    onClick = { selectedMemberForBreakdown = standing }
                                )
                            }
                        }
                    }

                    item {
                        Text(
                            text = if (isEn) {
                                "Tap any member to view their 12-month point breakdown"
                            } else {
                                "মাসভিত্তিক পয়েন্ট দেখতে যেকোনো সদস্যে ট্যাপ করুন"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = secondaryText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }

    if (showRulesSheet) {
        RankingRulesModalSheet(
            year = selectedYear,
            lang = lang,
            isDark = isDark,
            onDismiss = { showRulesSheet = false }
        )
    }

    selectedMemberForBreakdown?.let { standing ->
        MemberMonthlyBreakdownSheet(
            standing = standing,
            lang = lang,
            isDark = isDark,
            onDismiss = { selectedMemberForBreakdown = null }
        )
    }
}

@Composable
private fun JewelTopThreeSection(
    topThree: List<MemberRankStanding>,
    year: Int,
    lang: AppLanguage,
    onMemberClick: (MemberRankStanding) -> Unit
) {
    val first = topThree.getOrNull(0)
    val second = topThree.getOrNull(1)
    val third = topThree.getOrNull(2)

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // #1 Champion — Royal Sapphire & Amber Gold
        if (first != null) {
            ChampionSapphireCard(
                standing = first,
                year = year,
                lang = lang,
                onClick = { onMemberClick(first) }
            )
        }

        // #2 Emerald Teal + Silver & #3 Royal Plum + Rose Copper
        if (second != null || third != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (second != null) {
                    JewelRunnerUpCard(
                        standing = second,
                        rankBadgeText = formatDigits("2", lang),
                        rankTitle = if (lang == AppLanguage.EN) "2nd Place" else "২য় স্থান",
                        bgColors = listOf(SecondTealTop, SecondTealBot),
                        accentPrimary = SecondMint,
                        accentLight = SecondSilver,
                        badgeContentColor = Color(0xFF062A29),
                        lang = lang,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = { onMemberClick(second) }
                    )
                }
                if (third != null) {
                    JewelRunnerUpCard(
                        standing = third,
                        rankBadgeText = formatDigits("3", lang),
                        rankTitle = if (lang == AppLanguage.EN) "3rd Place" else "৩য় স্থান",
                        bgColors = listOf(ThirdPlumTop, ThirdPlumBot),
                        accentPrimary = ThirdCopper,
                        accentLight = Color(0xFFFED7AA),
                        badgeContentColor = Color(0xFF2B1103),
                        lang = lang,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        onClick = { onMemberClick(third) }
                    )
                } else if (second != null) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ChampionSapphireCard(
    standing: MemberRankStanding,
    year: Int,
    lang: AppLanguage,
    onClick: () -> Unit
) {
    val isEn = lang == AppLanguage.EN
    val bitmap = remember(standing.photoBase64) { decodeBase64ToBitmap(standing.photoBase64) }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .pressBounce(0.975f)
            .border(
                width = 1.8.dp,
                brush = Brush.linearGradient(listOf(FirstAmberLight, FirstAmberGold, Color(0xFF60A5FA))),
                shape = RoundedCornerShape(24.dp)
            )
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick)
            .testTag("ranking_podium_1")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(listOf(FirstSapphireTop, HeaderIndigo, FirstSapphireBot))
                )
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(FirstAmberGold.copy(alpha = 0.28f), Color.Transparent),
                        center = Offset(size.width * 0.22f, size.height * 0.5f),
                        radius = size.width * 0.45f
                    ),
                    radius = size.width * 0.45f,
                    center = Offset(size.width * 0.22f, size.height * 0.5f)
                )
                drawCircle(
                    color = Color(0xFF38BDF8).copy(alpha = 0.14f),
                    radius = size.width * 0.24f,
                    center = Offset(size.width * 0.94f, size.height * 0.15f)
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Avatar with distinct attached #1 Crown Badge beside it
                Box(modifier = Modifier.size(84.dp), contentAlignment = Alignment.CenterStart) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(FirstAmberLight, FirstAmberGold)))
                            .padding(3.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(FirstSapphireBot)
                                .padding(2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = standing.memberName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Text(
                                    text = standing.memberName.take(1).ifBlank { "S" },
                                    fontFamily = PlayfairDisplayFontFamily,
                                    fontSize = 28.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FirstAmberLight
                                )
                            }
                        }
                    }

                    // #1 Crown Badge attached beside Avatar
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = FirstAmberGold,
                        border = BorderStroke(1.8.dp, Color.White),
                        shadowElevation = 4.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = "#1",
                                tint = Color(0xFF1F1400),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(50.dp),
                        color = FirstAmberGold.copy(alpha = 0.22f),
                        border = BorderStroke(0.8.dp, FirstAmberLight.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = FirstAmberLight,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (isEn) "1ST • CHAMPION • $year"
                                else "১ম স্থান • চ্যাম্পিয়ন • ${formatDigits(year.toString(), lang)}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = FirstAmberLight,
                                maxLines = 1
                            )
                        }
                    }

                    Text(
                        text = standing.memberName,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50.dp),
                            color = FirstAmberGold
                        ) {
                            Text(
                                text = "${formatDigits(standing.totalScore.toString(), lang)} ${if (isEn) "PTS" else "পয়েন্ট"}",
                                style = MaterialTheme.typography.labelLarge.numeric(),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF1F1400),
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JewelRunnerUpCard(
    standing: MemberRankStanding,
    rankBadgeText: String,
    rankTitle: String,
    bgColors: List<Color>,
    accentPrimary: Color,
    accentLight: Color,
    badgeContentColor: Color,
    lang: AppLanguage,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val isEn = lang == AppLanguage.EN
    val bitmap = remember(standing.photoBase64) { decodeBase64ToBitmap(standing.photoBase64) }

    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        shadowElevation = 6.dp,
        modifier = modifier
            .pressBounce(0.97f)
            .border(
                width = 1.4.dp,
                brush = Brush.linearGradient(listOf(accentLight, accentPrimary)),
                shape = RoundedCornerShape(22.dp)
            )
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
            .testTag("ranking_podium_${standing.rank}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(bgColors))
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = accentPrimary.copy(alpha = 0.16f),
                    radius = size.width * 0.48f,
                    center = Offset(size.width * 0.5f, size.height * 0.25f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 12.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = Color.White.copy(alpha = 0.16f),
                    border = BorderStroke(0.7.dp, accentLight.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MilitaryTech,
                            contentDescription = null,
                            tint = accentLight,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = rankTitle,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))

                // Avatar with distinct attached Rank Badge beside it
                Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.CenterStart) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(accentLight, accentPrimary)))
                            .padding(2.6.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(bgColors.last())
                                .padding(1.5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (bitmap != null) {
                                Image(
                                    bitmap = bitmap.asImageBitmap(),
                                    contentDescription = standing.memberName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                )
                            } else {
                                Text(
                                    text = standing.memberName.take(1).ifBlank { "S" },
                                    fontFamily = PlayfairDisplayFontFamily,
                                    fontSize = 23.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentLight
                                )
                            }
                        }
                    }

                    // Rank Number Badge attached to Avatar edge
                    Surface(
                        shape = CircleShape,
                        color = accentPrimary,
                        border = BorderStroke(1.8.dp, Color.White),
                        shadowElevation = 3.dp,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(26.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = rankBadgeText,
                                style = MaterialTheme.typography.labelSmall.numeric(),
                                fontWeight = FontWeight.ExtraBold,
                                color = badgeContentColor
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Text(
                    text = standing.memberName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = accentPrimary
                ) {
                    Text(
                        text = "${formatDigits(standing.totalScore.toString(), lang)} ${if (isEn) "pts" else "পয়েন্ট"}",
                        style = MaterialTheme.typography.labelMedium.numeric(),
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeContentColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

/**
 * Clean, modern lower leaderboard row with Rank Badge right beside the Avatar,
 * Member Name, and Total Annual Points — zero clutter!
 */
@Composable
private fun JewelRankRow(
    standing: MemberRankStanding,
    accentColor: Color,
    cardBg: Color,
    primaryText: Color,
    secondaryText: Color,
    isDark: Boolean,
    lang: AppLanguage,
    onClick: () -> Unit
) {
    val isEn = lang == AppLanguage.EN
    val bitmap = remember(standing.photoBase64) { decodeBase64ToBitmap(standing.photoBase64) }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.dp, accentColor.copy(alpha = if (isDark) 0.35f else 0.18f)),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .pressBounce(0.985f)
            .testTag("ranking_row_${standing.rank}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Avatar with attached Ranking Badge right beside it!
            Box(modifier = Modifier.size(50.dp), contentAlignment = Alignment.CenterStart) {
                if (bitmap != null) {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = standing.memberName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, accentColor.copy(alpha = 0.55f), CircleShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.14f))
                            .border(1.5.dp, accentColor.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = standing.memberName.take(1).ifBlank { "S" },
                            fontWeight = FontWeight.ExtraBold,
                            color = accentColor
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = accentColor,
                    border = BorderStroke(1.5.dp, cardBg),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(22.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = formatDigits(standing.rank.toString(), lang),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1
                        )
                    }
                }
            }

            // Member Name (clean & prominent)
            Text(
                text = standing.memberName,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = primaryText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            // Total Annual Points Pill
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accentColor.copy(alpha = if (isDark) 0.22f else 0.10f),
                border = BorderStroke(0.8.dp, accentColor.copy(alpha = 0.35f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = formatDigits(standing.totalScore.toString(), lang),
                        style = MaterialTheme.typography.titleSmall.numeric(),
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isDark) Color.White else accentColor
                    )
                    Text(
                        text = if (isEn) "pts" else "পয়েন্ট",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = secondaryText
                    )
                }
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = if (isEn) "View monthly breakdown" else "মাসভিত্তিক পয়েন্ট দেখুন",
                tint = secondaryText.copy(alpha = 0.7f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun EmptyRankBoardCard(
    year: Int,
    pendingCount: Int,
    lang: AppLanguage,
    cardBg: Color,
    primaryText: Color,
    secondaryText: Color
) {
    val isEn = lang == AppLanguage.EN
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = cardBg,
        border = BorderStroke(1.dp, HeaderSapphire.copy(alpha = 0.18f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(FirstSapphireTop.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = FirstSapphireTop,
                    modifier = Modifier.size(30.dp)
                )
            }
            val cycleStarted = remember { System.currentTimeMillis() >= RANKING_FRESH_START_MILLIS }
            Text(
                text = if (cycleStarted) {
                    if (isEn) "No Savings Recorded Yet"
                    else "এখনও কোনো সঞ্চয় জমা হয়নি"
                } else {
                    if (isEn) "Fresh Ranking Cycle Starts Jan 1"
                    else "মাসের ১ তারিখ থেকে নতুন র‍্যাংকিং শুরু"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = primaryText,
                textAlign = TextAlign.Center
            )
            Text(
                text = when {
                    pendingCount > 0 -> {
                        if (isEn) "$pendingCount payment request(s) awaiting Admin confirmation."
                        else "${formatDigits(pendingCount.toString(), lang)} টি পেমেন্ট অ্যাডমিনের অনুমোদনের অপেক্ষায় আছে।"
                    }
                    cycleStarted -> {
                        if (isEn) "Approved online or hand-cash savings submitted from January 1, 2027 will appear here automatically."
                        else "১ জানুয়ারি ২০২৭ থেকে অনুমোদিত অনলাইন বা হ্যান্ড ক্যাশ সঞ্চয় জমা হলেই এখানে স্বয়ংক্রিয়ভাবে র‍্যাংকিং দেখা যাবে।"
                    }
                    else -> {
                        if (isEn) "Previous records are safely preserved. From January 1, 2027, Admin-confirmed savings will be counted fresh here."
                        else "আগের সব তথ্য নিরাপদে সংরক্ষিত আছে। ১ জানুয়ারি ২০২৭ থেকে অ্যাডমিন অনুমোদিত নতুন মাসিক সঞ্চয় অনুযায়ী এখানে র‍্যাংকিং হিসাব শুরু হবে।"
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = secondaryText,
                textAlign = TextAlign.Center
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RankingRulesModalSheet(
    year: Int,
    lang: AppLanguage,
    isDark: Boolean,
    onDismiss: () -> Unit
) {
    val isEn = lang == AppLanguage.EN
    val positions = (1..10).toList()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (isDark) ListCanvasDark else Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Brush.linearGradient(listOf(HeaderIndigo, HeaderTeal))),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MenuBook,
                        contentDescription = null,
                        tint = FirstAmberLight,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = if (isEn) "Current Point Rules" else "বর্তমান পয়েন্ট নির্ধারণের নিয়ম",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (isEn) "Annual Cycle • $year" else "বার্ষিক চক্র • ${formatDigits(year.toString(), lang)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                positions.take(5).forEach { pos ->
                    val accent = when (pos) {
                        1 -> FirstAmberGold
                        2 -> SecondTealTop
                        3 -> ThirdPlumTop
                        else -> FirstSapphireTop
                    }
                    RulePointTile(
                        posLabel = "#${formatDigits(pos.toString(), lang)}",
                        ptsLabel = formatDigits(pointsForMonthlyPosition(pos).toString(), lang),
                        accent = accent,
                        isDark = isDark,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                positions.drop(5).forEach { pos ->
                    val isLast = pos == 10
                    RulePointTile(
                        posLabel = if (isLast) "#${formatDigits("10", lang)}+" else "#${formatDigits(pos.toString(), lang)}",
                        ptsLabel = if (isLast) "${formatDigits("55", lang)}→${formatDigits("10", lang)}"
                        else formatDigits(pointsForMonthlyPosition(pos).toString(), lang),
                        accent = Color(0xFF475569),
                        isDark = isDark,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isEn) {
                        "• Every month, the earliest Admin-confirmed deposit earns the highest points.\n• All 12 months combine into one annual score (no mid-year reset).\n• Actual submission time (GMT+6) determines monthly order.\n• Loans are strictly excluded. Past years' rankings stay saved."
                    } else {
                        "• প্রতি মাসে যে সদস্য সবার আগে সঞ্চয় জমা দেবেন, তিনি সর্বোচ্চ পয়েন্ট পাবেন।\n• ১২ মাসের পয়েন্ট একত্রে যোগ হয়ে বার্ষিক র‍্যাংকিং তৈরি হবে (মাঝপথে রিসেট হয় না)।\n• শুধু অ্যাডমিন অনুমোদিত জমা ও প্রকৃত জমার সময় (GMT+6) গণনা হয়।\n• ধারের হিসাব র‍্যাংকিং থেকে বাদ। আগের বছরের ইতিহাস সংরক্ষিত থাকবে।"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun RulePointTile(
    posLabel: String,
    ptsLabel: String,
    accent: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(accent.copy(alpha = if (isDark) 0.24f else 0.11f))
            .border(0.9.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = posLabel,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = accent,
            maxLines = 1
        )
        Text(
            text = ptsLabel,
            style = MaterialTheme.typography.labelMedium.numeric(),
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemberMonthlyBreakdownSheet(
    standing: MemberRankStanding,
    lang: AppLanguage,
    isDark: Boolean,
    onDismiss: () -> Unit
) {
    val isEn = lang == AppLanguage.EN
    val byMonth = remember(standing.monthlyBreakdown) {
        standing.monthlyBreakdown.associateBy { it.month }
    }
    val bitmap = remember(standing.photoBase64) { decodeBase64ToBitmap(standing.photoBase64) }
    val headerAccent = when (standing.rank) {
        1 -> FirstSapphireTop
        2 -> SecondTealTop
        3 -> ThirdPlumTop
        else -> HeaderSapphire
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = if (isDark) ListCanvasDark else Color.White
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.CenterStart) {
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = standing.memberName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .border(1.8.dp, headerAccent, CircleShape)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(headerAccent.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = standing.memberName.take(1).ifBlank { "S" },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = headerAccent
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = headerAccent,
                            border = BorderStroke(1.5.dp, Color.White),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(22.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = formatDigits(standing.rank.toString(), lang),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = standing.memberName,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (isEn) "Rank #${standing.rank} • ${standing.year} Monthly Points"
                            else "অবস্থান #${formatDigits(standing.rank.toString(), lang)} • ${formatDigits(standing.year.toString(), lang)} মাসভিত্তিক পয়েন্ট",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = headerAccent
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = formatDigits(standing.totalScore.toString(), lang),
                                style = MaterialTheme.typography.titleMedium.numeric(),
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            Text(
                                text = if (isEn) "total pts" else "মোট পয়েন্ট",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            }

            itemsIndexed((1..12).toList(), key = { _, m -> m }) { _, month ->
                val detail = byMonth[month]
                val monthTitle = "${localizedMonthName(month, lang)} ${formatDigits(standing.year.toString(), lang)}"
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (detail != null) {
                        headerAccent.copy(alpha = if (isDark) 0.22f else 0.08f)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        0.9.dp,
                        if (detail != null) headerAccent.copy(alpha = 0.35f)
                        else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = monthTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                if (detail != null) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = headerAccent.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "#${formatDigits(detail.monthlyRank.toString(), lang)}/${formatDigits(detail.totalPaidInMonth.toString(), lang)}",
                                            style = MaterialTheme.typography.labelSmall.numeric(),
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color.White else headerAccent,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (detail != null) {
                                    formatBangladeshDateTime(detail.submittedAtMillis, lang)
                                } else {
                                    if (isEn) "No confirmed payment" else "কোনো অনুমোদিত জমা নেই"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (detail != null) headerAccent else Color.Transparent
                        ) {
                            Text(
                                text = if (detail != null) {
                                    "+${formatDigits(detail.pointsEarned.toString(), lang)} ${if (isEn) "pts" else "পয়েন্ট"}"
                                } else {
                                    "${formatDigits("0", lang)} ${if (isEn) "pts" else "পয়েন্ট"}"
                                },
                                style = MaterialTheme.typography.labelMedium.numeric(),
                                fontWeight = FontWeight.ExtraBold,
                                color = if (detail != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

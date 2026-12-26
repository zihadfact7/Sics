package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.MemberRankStanding
import com.example.data.decodeBase64ToBitmap
import com.example.data.formatBangladeshDateTime
import com.example.data.formatDigits
import com.example.ui.components.StaggeredEntrance
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.HeroChampagne
import com.example.ui.theme.HeroObsidianEnd
import com.example.ui.theme.HeroObsidianStart
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.PodiumBronzeBright
import com.example.ui.theme.PodiumBronzeDeep
import com.example.ui.theme.PodiumGoldBright
import com.example.ui.theme.PodiumGoldDeep
import com.example.ui.theme.PodiumSilverBright
import com.example.ui.theme.PodiumSilverDeep
import com.example.ui.theme.numeric

/**
 * Refined, dignified Golden Podium Ranking Screen (#2).
 * Loans are completely separated and live inside Transactions (LedgerScreen).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RankingScreen(
    rankings: List<MemberRankStanding>,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val s = LocalAppStrings.current
    val appColors = LocalAppColors.current
    val isDark = LocalIsDarkTheme.current
    val isEn = s.language == AppLanguage.EN

    val topThree = remember(rankings) { rankings.take(3) }
    val others = remember(rankings) { if (rankings.size > 3) rankings.drop(3) else emptyList() }

    Scaffold(
        containerColor = if (isDark) MaterialTheme.colorScheme.background else appColors.podiumGoldSurface,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WorkspacePremium,
                            contentDescription = null,
                            tint = PodiumGoldDeep,
                            modifier = Modifier.size(24.dp)
                        )
                        Text(
                            text = if (isEn) "Leaderboard" else "সম্মানিত র‍্যাংকিং",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("ranking_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = s.close)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = if (isDark) {
                            listOf(
                                Color(0xFF1D1609),
                                Color(0xFF0E1417),
                                MaterialTheme.colorScheme.background
                            )
                        } else {
                            listOf(
                                Color(0xFFFFF3CC),
                                Color(0xFFFFFAEB),
                                MaterialTheme.colorScheme.background
                            )
                        }
                    )
                )
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 36.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Dignified Golden Podium for 1st, 2nd & 3rd
                if (topThree.isNotEmpty()) {
                    item {
                        StaggeredEntrance(index = 0) {
                            GoldenPodiumCard(
                                topThree = topThree,
                                isEn = isEn,
                                isDark = isDark
                            )
                        }
                    }
                }

                // Compact Tamper-Proof Explanation Banner
                item {
                    StaggeredEntrance(index = 1) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, PodiumGoldDeep.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .background(
                                        Brush.linearGradient(listOf(HeroObsidianStart, HeroObsidianEnd))
                                    )
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(HeroChampagne.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = HeroChampagne,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = if (isEn) {
                                        "Tamper-proof automatic ranking from Jan 1 using earliest verification time (GMT+6). Advance savings earn +10 pts/share."
                                    } else {
                                        "১ জানুয়ারি থেকে সর্বপ্রথম Verification Request-এর সময় (GMT+6) অনুযায়ী স্বয়ংক্রিয় ও অপরিবর্তনযোগ্য র‍্যাংকিং। অগ্রিম সঞ্চয়ে প্রতি শেয়ারে +১০ পয়েন্ট।"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.9f)
                                )
                            }
                        }
                    }
                }

                if (rankings.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLowest,
                            border = BorderStroke(1.dp, PodiumGoldDeep.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(34.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = PodiumGoldDeep,
                                    modifier = Modifier.size(52.dp)
                                )
                                Spacer(Modifier.height(10.dp))
                                Text(
                                    text = if (isEn) "No ranking entries yet this year"
                                    else "এই বছরের কোনো র‍্যাংকিং এন্ট্রি এখনো নেই",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = if (isEn) "Members appear automatically once they submit monthly or advance savings verification."
                                    else "মাসিক বা অগ্রিম সঞ্চয়ের ভেরিফিকেশন রিকোয়েস্ট দিলেই স্বয়ংক্রিয়ভাবে র‍্যাংক তৈরি হবে।",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                } else if (others.isNotEmpty()) {
                    item {
                        Text(
                            text = if (isEn) "All Standings (4th & onwards)" else "পরবর্তী অবস্থানসমূহ (৪র্থ থেকে)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isDark) HeroChampagne else Color(0xFF5E4104),
                            modifier = Modifier.padding(top = 4.dp, start = 2.dp)
                        )
                    }
                    itemsIndexed(others, key = { _, item -> item.memberId }) { idx, standing ->
                        StaggeredEntrance(index = idx + 2, delayPerItemMs = 40) {
                            RankListRow(standing = standing)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GoldenPodiumCard(
    topThree: List<MemberRankStanding>,
    isEn: Boolean,
    isDark: Boolean
) {
    val first = topThree.getOrNull(0)
    val second = topThree.getOrNull(1)
    val third = topThree.getOrNull(2)

    val borderBrush = Brush.linearGradient(
        listOf(PodiumGoldBright, PodiumGoldDeep, PodiumGoldBright)
    )
    val cardBg = if (isDark) {
        Brush.verticalGradient(listOf(Color(0xFF2B210E), Color(0xFF1A150B)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFFF8DF), Color(0xFFFFF0BF)))
    }

    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        shadowElevation = if (isDark) 4.dp else 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.8.dp, borderBrush, RoundedCornerShape(26.dp))
            .clip(RoundedCornerShape(26.dp))
    ) {
        Column(
            modifier = Modifier
                .background(cardBg)
                .padding(horizontal = 14.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = PodiumGoldDeep,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (isEn) "TOP PERFORMERS" else "সেরা সঞ্চয়কারীগণ",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isDark) PodiumGoldBright else Color(0xFF6B4700),
                    letterSpacing = 1.sp
                )
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = PodiumGoldDeep,
                    modifier = Modifier.size(20.dp)
                )
            }

            // Classic elevated 2nd - 1st - 3rd podium row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // 2nd Place (Left)
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
                    if (second != null) {
                        PodiumColumn(
                            standing = second,
                            rankLabel = "2nd",
                            avatarSize = 58.dp,
                            pedestalHeight = 76.dp,
                            ringColors = listOf(PodiumSilverBright, PodiumSilverDeep),
                            pedestalBrush = Brush.verticalGradient(
                                listOf(PodiumSilverBright.copy(alpha = 0.85f), PodiumSilverDeep.copy(alpha = 0.9f))
                            ),
                            badgeColor = Color(0xFF1F2B36),
                            isEn = isEn,
                            isDark = isDark
                        )
                    }
                }

                // 1st Place (Center — tallest & highlighted!)
                Box(modifier = Modifier.weight(1.18f), contentAlignment = Alignment.BottomCenter) {
                    if (first != null) {
                        PodiumColumn(
                            standing = first,
                            rankLabel = "1st",
                            avatarSize = 72.dp,
                            pedestalHeight = 104.dp,
                            ringColors = listOf(PodiumGoldBright, PodiumGoldDeep),
                            pedestalBrush = Brush.verticalGradient(
                                listOf(PodiumGoldBright, PodiumGoldDeep)
                            ),
                            badgeColor = Color(0xFF2B1C00),
                            isChampion = true,
                            isEn = isEn,
                            isDark = isDark
                        )
                    }
                }

                // 3rd Place (Right)
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.BottomCenter) {
                    if (third != null) {
                        PodiumColumn(
                            standing = third,
                            rankLabel = "3rd",
                            avatarSize = 56.dp,
                            pedestalHeight = 62.dp,
                            ringColors = listOf(PodiumBronzeBright, PodiumBronzeDeep),
                            pedestalBrush = Brush.verticalGradient(
                                listOf(PodiumBronzeBright.copy(alpha = 0.9f), PodiumBronzeDeep.copy(alpha = 0.95f))
                            ),
                            badgeColor = Color(0xFF2E1706),
                            isEn = isEn,
                            isDark = isDark
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumColumn(
    standing: MemberRankStanding,
    rankLabel: String,
    avatarSize: Dp,
    pedestalHeight: Dp,
    ringColors: List<Color>,
    pedestalBrush: Brush,
    badgeColor: Color,
    isChampion: Boolean = false,
    isEn: Boolean,
    isDark: Boolean
) {
    val s = LocalAppStrings.current
    val bitmap = remember(standing.photoBase64) { decodeBase64ToBitmap(standing.photoBase64) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        if (isChampion) {
            Icon(
                imageVector = Icons.Rounded.WorkspacePremium,
                contentDescription = "1st",
                tint = PodiumGoldDeep,
                modifier = Modifier.size(28.dp)
            )
            Spacer(Modifier.height(2.dp))
        }

        // Ringed avatar
        Box(
            modifier = Modifier
                .size(avatarSize + 6.dp)
                .clip(CircleShape)
                .background(Brush.linearGradient(ringColors))
                .padding(3.dp),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = standing.memberName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(avatarSize)
                        .clip(CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(avatarSize)
                        .clip(CircleShape)
                        .background(if (isDark) Color(0xFF202B30) else Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = standing.memberName.take(1).ifBlank { "S" },
                        style = if (isChampion) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = ringColors.last()
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        Text(
            text = standing.memberName,
            style = if (isChampion) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = if (isDark) Color(0xFFFFF4D1) else Color(0xFF261A04),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(6.dp))

        // Elevated Metallic Pedestal
        Surface(
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 8.dp, bottomEnd = 8.dp),
            color = Color.Transparent,
            modifier = Modifier
                .fillMaxWidth()
                .height(pedestalHeight)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(pedestalBrush)
                    .padding(horizontal = 4.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = rankLabel,
                    fontSize = if (isChampion) 22.sp else 17.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = badgeColor
                )
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = Color.White.copy(alpha = 0.55f)
                ) {
                    Text(
                        text = "${formatDigits(standing.totalScore.toString(), s.language)} ${if (isEn) "pts" else "পয়েন্ট"}",
                        style = MaterialTheme.typography.labelSmall.numeric(),
                        fontWeight = FontWeight.ExtraBold,
                        color = badgeColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun RankListRow(standing: MemberRankStanding) {
    val s = LocalAppStrings.current
    val isDark = LocalIsDarkTheme.current
    val appColors = LocalAppColors.current
    val bitmap = remember(standing.photoBase64) { decodeBase64ToBitmap(standing.photoBase64) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, PodiumGoldDeep.copy(alpha = if (isDark) 0.32f else 0.28f)),
        shadowElevation = if (isDark) 0.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isDark) Color(0xFF2B2210) else Color(0xFFFEF0CF)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "#${formatDigits(standing.rank.toString(), s.language)}",
                    style = MaterialTheme.typography.titleSmall.numeric(),
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isDark) PodiumGoldBright else Color(0xFF6B4700)
                )
            }

            if (bitmap != null) {
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = standing.memberName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = standing.memberName.take(1).ifBlank { "S" },
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = standing.memberName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = formatBangladeshDateTime(standing.earliestSubmissionMillis, s.language),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (standing.advanceSavingsTotal > 0L) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            Icons.Default.Bolt,
                            contentDescription = null,
                            tint = appColors.success,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (s.language == AppLanguage.EN) {
                                "Advance bonus +${standing.advanceBonusScore} pts"
                            } else {
                                "অগ্রিম বোনাস +${formatDigits(standing.advanceBonusScore.toString(), s.language)} পয়েন্ট"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = appColors.success,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = formatDigits(standing.totalScore.toString(), s.language),
                        style = MaterialTheme.typography.titleSmall.numeric(),
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = if (s.language == AppLanguage.EN) "pts" else "পয়েন্ট",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                }
            }
        }
    }
}

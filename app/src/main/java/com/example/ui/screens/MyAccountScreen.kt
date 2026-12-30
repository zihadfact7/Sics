package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import com.example.data.effectiveTransactionDateTimeMillis
import com.example.data.formatBangladeshDateTimeWithSeconds
import com.example.ui.components.ProfileImageCropDialog
import com.example.ui.components.decodeSampledBitmapFromUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.NoteAlt
import androidx.compose.material.icons.outlined.Payment
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LedgerTransaction
import com.example.data.Member
import com.example.data.MemberPaymentSummary
import com.example.data.MemberRankStanding
import com.example.data.MonthlyPaymentStatus
import com.example.data.PaymentSubmission
import com.example.data.decodeBase64ToBitmap
import com.example.data.encodeImageUriToBase64
import com.example.data.formatBangladeshDateTime
import com.example.data.formatDigits
import com.example.data.formatLocalizedDate
import com.example.data.formatMoney
import com.example.ui.components.AppMotion
import com.example.ui.components.StaggeredEntrance
import com.example.ui.components.pressBounce
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.HeroChampagne
import com.example.ui.theme.HeroMintMuted
import com.example.ui.theme.HeroObsidianEnd
import com.example.ui.theme.HeroObsidianMid
import com.example.ui.theme.HeroObsidianStart
import com.example.ui.theme.LocalAppColors
import com.example.ui.theme.numeric

/**
 * Complete Digital Membership Profile ("My Profile" / "আমার প্রোফাইল"):
 * - Prominent Share Count + Total Saved + Monthly Completion Progress Ring
 * - Displays ALL stored member DB fields (showing "Not Available" / "তথ্য নেই" when blank)
 * - Clean expandable sections for Personal Info, Monthly Dues, Verification & Deposit History
 * - Houses the Society Rules menu entry moved from the Home Header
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
    onOpenRules: () -> Unit = {},
    onOpenPayment: () -> Unit,
    onOpenRanking: () -> Unit,
    onUpdateProfilePhoto: (
        memberId: String,
        photoBase64: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit = { _, _, _, _ -> }
) {
    val s = LocalAppStrings.current
    val appColors = LocalAppColors.current
    val context = LocalContext.current
    val isEn = s.language == AppLanguage.EN
    val notAvailable = if (isEn) "Not Available" else "তথ্য নেই"

    var personalInfoExpanded by remember { mutableStateOf(false) }
    var membershipInfoExpanded by remember { mutableStateOf(false) }
    var verificationsExpanded by remember { mutableStateOf(false) }

    val scope = rememberCoroutineScope()
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSavingPhoto by remember { mutableStateOf(false) }
    var photoSaveError by remember { mutableStateOf<String?>(null) }

    val photoBitmap = remember(ownMember?.photoBase64) {
        decodeBase64ToBitmap(ownMember?.photoBase64.orEmpty())
    }
    val memberPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val memberId = ownMember?.id.orEmpty()
        if (uri != null) {
            if (memberId.isBlank()) {
                Toast.makeText(
                    context,
                    if (isEn) "Member profile not linked yet. Contact admin."
                    else "সদস্য প্রোফাইল এখনও লিঙ্ক হয়নি। অ্যাডমিনের সাথে যোগাযোগ করুন।",
                    Toast.LENGTH_SHORT
                ).show()
                return@rememberLauncherForActivityResult
            }
            scope.launch {
                photoSaveError = null
                val res = withContext(Dispatchers.IO) {
                    decodeSampledBitmapFromUri(context, uri, maxDim = 1280)
                }
                res.onSuccess { bmp ->
                    pendingCropBitmap = bmp
                }.onFailure { err ->
                    Toast.makeText(
                        context,
                        err.localizedMessage ?: if (isEn) "Could not load photo." else "ছবি লোড করা যায়নি।",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    val personalTxs = remember(transactions, ownMember?.id, ownMember?.email) {
        if (ownMember == null) {
            emptyList()
        } else {
            transactions.filter { tx ->
                !tx.archived && !tx.lateFineType &&
                    com.example.data.isStrictMemberMatch(ownMember, tx.memberId, tx.memberEmail)
            }
        }
    }

    // Actual total savings deposited by the member — strictly EXCLUDES any late payment fine!
    val displayTotalSaved = remember(ownMember?.totalDeposited, ownMember?.id, ownMember?.email, transactions) {
        val rawTotal = ownMember?.totalDeposited ?: 0L
        if (ownMember == null) {
            0L
        } else {
            val legacyFineSum = transactions.filter { tx ->
                !tx.archived &&
                    com.example.data.isStrictMemberMatch(ownMember, tx.memberId, tx.memberEmail)
            }.sumOf { tx ->
                when {
                    tx.lateFineType -> tx.amount
                    tx.incomeType && !tx.loanType -> tx.fineAmount.coerceAtLeast(0L)
                    else -> 0L
                }
            }
            (rawTotal - legacyFineSum).coerceAtLeast(0L)
        }
    }

    val personalSubmissions = remember(submissions, ownMember?.id, ownMember?.email) {
        if (ownMember == null) submissions
        else submissions.filter { sub ->
            com.example.data.isStrictMemberMatch(ownMember, sub.memberId, sub.memberEmail)
        }
    }

    val joinDateText = remember(ownMember?.createdAt, s.language) {
        val millis = ownMember?.createdAt?.toDate()?.time ?: 0L
        if (millis > 0L) formatLocalizedDate(millis, s.language) else notAvailable
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            item(key = "profile_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = s.myAccountTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isEn) "Digital membership card & complete profile" else "ডিজিটাল সদস্য কার্ড ও সম্পূর্ণ ব্যক্তিগত তথ্য",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        onClick = onOpenSettings,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .pressBounce(0.95f)
                            .testTag("my_account_settings_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isEn) "Settings" else "সেটিংস",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Digital Membership Card Hero (compact ~10% shorter, includes Phone & Gmail, no Share Target strip)
            item(key = "profile_hero_card") {
                val heroBgBrush = remember {
                    Brush.linearGradient(
                        listOf(HeroObsidianStart, HeroObsidianMid, HeroObsidianEnd)
                    )
                }
                StaggeredEntrance(index = 0) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, HeroChampagne.copy(alpha = 0.24f)),
                        shadowElevation = 0.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .background(heroBgBrush)
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                                // Identity Header
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(11.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(58.dp)
                                            .pressBounce(0.94f)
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
                                                    .size(52.dp)
                                                    .clip(CircleShape)
                                                    .border(1.8.dp, HeroChampagne.copy(alpha = 0.72f), CircleShape)
                                                    .align(Alignment.Center)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .clip(CircleShape)
                                                    .align(Alignment.Center)
                                                    .background(
                                                        Brush.linearGradient(listOf(HeroChampagne, HeroMintMuted))
                                                    ),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = (ownMember?.fullName ?: userDisplayName).take(1).ifBlank { "S" },
                                                    style = MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF062520)
                                                )
                                            }
                                        }
                                        if (ownMember != null) {
                                            Surface(
                                                shape = CircleShape,
                                                color = HeroChampagne,
                                                shadowElevation = 0.dp,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .align(Alignment.BottomEnd)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Outlined.CameraAlt,
                                                        contentDescription = if (isEn) "Change profile photo" else "প্রোফাইল ছবি পরিবর্তন করুন",
                                                        tint = Color(0xFF1F1602),
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = ownMember?.fullName?.ifBlank { userDisplayName }
                                                ?: userDisplayName.ifBlank { userEmail },
                                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(
                                                text = ownMember?.designation?.ifBlank { if (isAdmin) s.adminBadge else s.memberBadge }
                                                    ?: if (isAdmin) s.adminBadge else s.memberBadge,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = HeroChampagne,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (ownMember != null) {
                                                val isActive = ownMember.activeStatus
                                                Surface(
                                                    shape = RoundedCornerShape(50.dp),
                                                    color = (if (isActive) HeroMintMuted else Color(0xFFE57373)).copy(alpha = 0.20f)
                                                ) {
                                                    Text(
                                                        text = if (isActive) s.activeStatus else s.inactiveStatus,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = if (isActive) HeroMintMuted else Color(0xFFFFB4B4),
                                                        fontWeight = FontWeight.SemiBold,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                                    )
                                                }
                                            }
                                        }
                                        if (ownMember != null) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.Badge,
                                                        contentDescription = null,
                                                        tint = Color.White.copy(alpha = 0.65f),
                                                        modifier = Modifier.size(12.dp)
                                                    )
                                                    Text(
                                                        text = "ID: ${ownMember.memberCode.ifBlank { notAvailable }}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = Color.White.copy(alpha = 0.78f),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Text(
                                                    text = "•",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White.copy(alpha = 0.4f)
                                                )
                                                Text(
                                                    text = if (isEn) "Change photo" else "ছবি পরিবর্তন",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = HeroChampagne,
                                                    maxLines = 1,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .clickable {
                                                            memberPhotoPicker.launch(
                                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                            )
                                                        }
                                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                                        .testTag("my_account_change_photo_link")
                                                )
                                            }
                                        }
                                    }

                                    // Rank Badge
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color.White.copy(alpha = 0.10f),
                                        border = BorderStroke(0.8.dp, HeroChampagne.copy(alpha = 0.45f)),
                                        onClick = onOpenRanking,
                                        modifier = Modifier
                                            .pressBounce(0.94f)
                                            .testTag("my_account_rank_pill")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(
                                                Icons.Outlined.EmojiEvents,
                                                contentDescription = null,
                                                tint = HeroChampagne,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = if (ownRanking != null) {
                                                    "#${formatDigits(ownRanking.rank.toString(), s.language)}"
                                                } else "—",
                                                style = MaterialTheme.typography.labelLarge.numeric(),
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }

                                // Phone Number & Gmail Address compact strip inside Profile Card
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.06f))
                                        .padding(horizontal = 11.dp, vertical = 8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    val displayPhone = ownMember?.phone?.takeIf { it.isNotBlank() } ?: notAvailable
                                    val displayEmail = (ownMember?.email?.takeIf { it.isNotBlank() } ?: userEmail).ifBlank { notAvailable }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Phone,
                                            contentDescription = null,
                                            tint = HeroMintMuted,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = displayPhone,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White.copy(alpha = 0.90f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Email,
                                            contentDescription = null,
                                            tint = HeroChampagne,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = displayEmail,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White.copy(alpha = 0.86f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                // Total Saved + Compact Share Count Box
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.Transparent,
                                        border = BorderStroke(1.dp, HeroMintMuted.copy(alpha = 0.42f)),
                                        modifier = Modifier
                                            .weight(1.48f)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(
                                                        HeroMintMuted.copy(alpha = 0.22f),
                                                        Color.White.copy(alpha = 0.08f)
                                                    )
                                                )
                                            )
                                            .testTag("my_account_total_saved_card")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(RoundedCornerShape(7.dp))
                                                        .background(HeroMintMuted.copy(alpha = 0.24f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        Icons.Outlined.Savings,
                                                        contentDescription = null,
                                                        tint = HeroMintMuted,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                                Text(
                                                    text = if (isEn) "Total Saved" else "মোট সঞ্চয়",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = HeroMintMuted,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1
                                                )
                                            }
                                            Text(
                                                text = formatMoney(displayTotalSaved, s.language),
                                                style = MaterialTheme.typography.titleLarge.numeric().copy(
                                                    fontSize = 20.sp
                                                ),
                                                fontWeight = FontWeight.ExtraBold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = if (isEn) "Savings only (excludes fines)" else "শুধু সঞ্চয় (জরিমানা মুক্ত)",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = Color.White.copy(alpha = 0.72f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    if (ownMember != null) {
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = HeroChampagne.copy(alpha = 0.15f),
                                            border = BorderStroke(1.dp, HeroChampagne.copy(alpha = 0.54f)),
                                            modifier = Modifier
                                                .weight(0.85f)
                                                .testTag("my_account_share_count_card")
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(22.dp)
                                                            .clip(RoundedCornerShape(6.dp))
                                                            .background(HeroChampagne.copy(alpha = 0.24f)),
                                                        contentAlignment = Alignment.Center
                                                    ) {
                                                        Icon(
                                                            Icons.Outlined.PieChart,
                                                            contentDescription = null,
                                                            tint = HeroChampagne,
                                                            modifier = Modifier.size(13.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = s.sharesLabel,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = HeroChampagne,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1
                                                    )
                                                }
                                                Text(
                                                    text = formatDigits(ownMember.effectiveShareCount.toString(), s.language),
                                                    style = MaterialTheme.typography.headlineSmall.numeric().copy(
                                                        fontSize = 23.sp
                                                    ),
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = HeroChampagne,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Secondary Financial Balance Row (always clean & informative)
            if (ownMember != null) {
                item(key = "profile_balances_row") {
                    StaggeredEntrance(index = 1) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProfileMetricChip(
                                icon = Icons.Outlined.Savings,
                                label = if (isEn) "Advance" else "অগ্রিম জমা",
                                value = formatMoney(ownMember.advanceBalance, s.language),
                                tint = appColors.success,
                                modifier = Modifier.weight(1f)
                            )
                            ProfileMetricChip(
                                icon = Icons.Outlined.Handshake,
                                label = if (isEn) "Loan" else "ধার",
                                value = formatMoney(ownMember.loanToSocietyBalance, s.language),
                                tint = appColors.info,
                                modifier = Modifier.weight(1f)
                            )
                            ProfileMetricChip(
                                icon = Icons.Outlined.Payment,
                                label = if (isEn) "Monthly" else "মাসিক হার",
                                value = formatMoney(ownMember.effectiveMonthlyTarget, s.language),
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Society Rules Shortcut Card (moved here from Home Page Header!)
            item(key = "profile_rules_entry") {
                StaggeredEntrance(index = 2) {
                    Surface(
                        onClick = onOpenRules,
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .pressBounce(0.98f)
                            .testTag("profile_rules_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Gavel,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = s.rulesMenuTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = s.rulesMenuSubtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Icon(
                                imageVector = Icons.Rounded.ChevronRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // Collapsible Card 1: Personal Info (HIDDEN by default!)
            item(key = "profile_personal_info") {
                StaggeredEntrance(index = 3) {
                    val chevronRotation by animateFloatAsState(
                        targetValue = if (personalInfoExpanded) 180f else 0f,
                        animationSpec = tween(260, easing = AppMotion.EmphasizedDecel),
                        label = "personal_info_chevron"
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { personalInfoExpanded = !personalInfoExpanded }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("profile_info_expand_toggle"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.secondaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Outlined.Person,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = if (isEn) "Personal Info" else "ব্যক্তিগত তথ্য",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (personalInfoExpanded) {
                                                if (isEn) "Tap to hide details" else "লুকাতে ট্যাপ করুন"
                                            } else {
                                                if (isEn) "Tap to view personal details" else "ব্যক্তিগত তথ্য দেখতে ট্যাপ করুন"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.rotate(chevronRotation)
                                )
                            }

                            AnimatedVisibility(
                                visible = personalInfoExpanded,
                                enter = expandVertically(tween(280, easing = AppMotion.EmphasizedDecel)) + fadeIn(tween(220)),
                                exit = shrinkVertically(tween(220, easing = AppMotion.EmphasizedAccel)) + fadeOut(tween(150))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .padding(bottom = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                    ProfileInfoRow(Icons.Outlined.Person, if (isEn) "Full Name" else "পুরো নাম", ownMember?.fullName?.ifBlank { userDisplayName } ?: userDisplayName.ifBlank { notAvailable })
                                    ProfileInfoRow(Icons.Outlined.Phone, if (isEn) "Mobile Number" else "মোবাইল নম্বর", ownMember?.phone?.ifBlank { notAvailable } ?: notAvailable)
                                    ProfileInfoRow(Icons.Outlined.Email, if (isEn) "Gmail Address" else "Gmail ঠিকানা", (ownMember?.email?.ifBlank { userEmail } ?: userEmail).ifBlank { notAvailable })
                                    ProfileInfoRow(Icons.Outlined.CreditCard, if (isEn) "NID / Birth Reg." else "NID / জন্মনিবন্ধন", ownMember?.nidOrBirthReg?.ifBlank { notAvailable } ?: notAvailable)
                                    ProfileInfoRow(Icons.Outlined.Home, if (isEn) "Address" else "ঠিকানা", ownMember?.address?.ifBlank { notAvailable } ?: notAvailable)
                                }
                            }
                        }
                    }
                }
            }

            // Collapsible Card 2: Membership Info (HIDDEN by default!)
            item(key = "profile_membership_info") {
                StaggeredEntrance(index = 4) {
                    val chevronRotation by animateFloatAsState(
                        targetValue = if (membershipInfoExpanded) 180f else 0f,
                        animationSpec = tween(260, easing = AppMotion.EmphasizedDecel),
                        label = "membership_info_chevron"
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { membershipInfoExpanded = !membershipInfoExpanded }
                                    .padding(horizontal = 16.dp, vertical = 14.dp)
                                    .testTag("profile_membership_expand_toggle"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Outlined.Badge,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column {
                                        Text(
                                            text = if (isEn) "Membership Info" else "সদস্যপদের তথ্য",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (membershipInfoExpanded) {
                                                if (isEn) "Tap to hide details" else "লুকাতে ট্যাপ করুন"
                                            } else {
                                                if (isEn) "Tap to view membership details" else "সদস্যপদের তথ্য দেখতে ট্যাপ করুন"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.rotate(chevronRotation)
                                )
                            }

                            AnimatedVisibility(
                                visible = membershipInfoExpanded,
                                enter = expandVertically(tween(280, easing = AppMotion.EmphasizedDecel)) + fadeIn(tween(220)),
                                exit = shrinkVertically(tween(220, easing = AppMotion.EmphasizedAccel)) + fadeOut(tween(150))
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp)
                                        .padding(bottom = 16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                                    ProfileInfoRow(Icons.Outlined.Badge, if (isEn) "Member ID" else "সদস্য আইডি", ownMember?.memberCode?.ifBlank { notAvailable } ?: notAvailable)
                                    ProfileInfoRow(Icons.Outlined.VerifiedUser, if (isEn) "Designation" else "পদবি", ownMember?.designation?.ifBlank { notAvailable } ?: if (isAdmin) s.adminBadge else notAvailable)
                                    ProfileInfoRow(Icons.Outlined.CalendarToday, if (isEn) "Join Date" else "যোগদানের তারিখ", joinDateText)
                                    ProfileInfoRow(
                                        Icons.Outlined.CheckCircle,
                                        if (isEn) "Membership Status" else "সদস্যপদের অবস্থা",
                                        if (ownMember != null) (if (ownMember.activeStatus) s.activeStatus else s.inactiveStatus) else notAvailable
                                    )
                                    ProfileInfoRow(
                                        Icons.Outlined.NoteAlt,
                                        if (isEn) "Admin Note" else "নোট",
                                        ownMember?.note?.ifBlank { notAvailable } ?: notAvailable
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Current Month Dues & Fine Breakdown Card
            if (paymentSummary != null) {
                item(key = "account_dues_card") {
                    val isOverdue = paymentSummary.status == MonthlyPaymentStatus.OVERDUE_FINE
                    val isPaid = paymentSummary.status == MonthlyPaymentStatus.PAID
                    val accent = when {
                        isPaid -> appColors.success
                        isOverdue -> appColors.danger
                        else -> MaterialTheme.colorScheme.secondary
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, accent.copy(alpha = if (isPaid || isOverdue) 0.38f else 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(accent.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (isPaid) Icons.Outlined.CheckCircle else Icons.Outlined.WarningAmber,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                Text(
                                    text = if (isPaid) s.paymentPaidTitle else s.dueThisMonthMine,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                            AccountBreakdownRow(
                                label = s.baseShareDue,
                                value = formatMoney(paymentSummary.baseMonthlyDue, s.language)
                            )
                            AccountBreakdownRow(
                                label = s.lateFineFlatLabel,
                                value = formatMoney(paymentSummary.fineAmount, s.language),
                                valueColor = if (paymentSummary.fineAmount > 0L) appColors.danger
                                else MaterialTheme.colorScheme.onSurface
                            )
                            AccountBreakdownRow(
                                label = s.paidThisMonth,
                                value = formatMoney(paymentSummary.paidThisMonth, s.language),
                                valueColor = appColors.success
                            )
                            if (!isPaid) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(s.totalDueLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(
                                        text = formatMoney(paymentSummary.totalRemainingDue, s.language),
                                        style = MaterialTheme.typography.titleMedium.numeric(),
                                        fontWeight = FontWeight.Bold,
                                        color = if (isOverdue) appColors.danger else MaterialTheme.colorScheme.primary
                                    )
                                }
                                Button(
                                    onClick = onOpenPayment,
                                    shape = RoundedCornerShape(13.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .pressBounce(0.97f)
                                ) {
                                    Icon(Icons.Outlined.Payment, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isEn) "Pay Now" else "এখনই পেমেন্ট করুন",
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Expandable Verification History
            if (personalSubmissions.isNotEmpty()) {
                item(key = "verification_history_section") {
                    val chevronRot by animateFloatAsState(
                        targetValue = if (verificationsExpanded) 180f else 0f,
                        animationSpec = tween(250, easing = AppMotion.EmphasizedDecel),
                        label = "verif_chevron"
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { verificationsExpanded = !verificationsExpanded }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isEn) "Payment Verification (${personalSubmissions.size})"
                                    else "পেমেন্ট ভেরিফিকেশন (${formatDigits(personalSubmissions.size.toString(), s.language)})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Icon(
                                    imageVector = Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.rotate(chevronRot)
                                )
                            }
                            AnimatedVisibility(
                                visible = verificationsExpanded,
                                enter = expandVertically(tween(260, easing = AppMotion.EmphasizedDecel)) + fadeIn(tween(200)),
                                exit = shrinkVertically(tween(200, easing = AppMotion.EmphasizedAccel)) + fadeOut(tween(150))
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 14.dp).padding(bottom = 14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    personalSubmissions.forEach { sub ->
                                        val statusTint = when (sub.status) {
                                            "approved" -> appColors.success
                                            "rejected" -> appColors.danger
                                            else -> MaterialTheme.colorScheme.secondary
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = when (sub.status) {
                                                        "approved" -> Icons.Outlined.CheckCircle
                                                        "rejected" -> Icons.Outlined.WarningAmber
                                                        else -> Icons.Outlined.HourglassTop
                                                    },
                                                    contentDescription = null,
                                                    tint = statusTint,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = sub.methodLabel,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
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
                                                }
                                                Column(horizontalAlignment = Alignment.End) {
                                                    Text(
                                                        text = formatMoney(sub.amount, s.language),
                                                        style = MaterialTheme.typography.labelLarge.numeric(),
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = when (sub.status) {
                                                            "approved" -> if (isEn) "Approved" else "অনুমোদিত"
                                                            "rejected" -> if (isEn) "Rejected" else "বাতিল"
                                                            else -> if (isEn) "Pending" else "যাচাই চলছে"
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = statusTint
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Personal Deposit / Loan History
            item(key = "deposit_history_header") {
                Text(
                    text = s.depositHistory,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            if (personalTxs.isEmpty()) {
                item(key = "empty_deposit_history") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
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
                    val txTint = if (tx.loanType) appColors.info
                    else if (tx.incomeType) appColors.success
                    else appColors.danger

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateItem()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(txTint.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (tx.loanType) Icons.Outlined.Handshake
                                    else Icons.Outlined.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = txTint,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = tx.title.ifBlank { tx.category },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = formatBangladeshDateTimeWithSeconds(
                                        effectiveTransactionDateTimeMillis(tx),
                                        s.language
                                    ),
                                    style = MaterialTheme.typography.labelSmall.numeric(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                text = formatMoney(tx.amount, s.language),
                                style = MaterialTheme.typography.titleSmall.numeric(),
                                fontWeight = FontWeight.Bold,
                                color = txTint
                            )
                        }
                    }
                }
            }
        }
    }

    pendingCropBitmap?.let { cropSource ->
        val memberId = ownMember?.id.orEmpty()
        ProfileImageCropDialog(
            sourceBitmap = cropSource,
            isEn = isEn,
            outputSizePx = 256,
            maxBytes = 90_000,
            maxBase64Len = 135_000,
            isSaving = isSavingPhoto,
            externalError = photoSaveError,
            onChangeImage = {
                photoSaveError = null
                pendingCropBitmap = null
                memberPhotoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDismiss = {
                if (!isSavingPhoto) {
                    photoSaveError = null
                    pendingCropBitmap = null
                }
            },
            onCropped = { encoded ->
                if (memberId.isBlank()) {
                    photoSaveError = if (isEn) "Member profile not found." else "সদস্য প্রোফাইল পাওয়া যায়নি।"
                    return@ProfileImageCropDialog
                }
                isSavingPhoto = true
                photoSaveError = null
                onUpdateProfilePhoto(
                    memberId,
                    encoded,
                    {
                        isSavingPhoto = false
                        photoSaveError = null
                        pendingCropBitmap = null
                    },
                    { errMsg ->
                        isSavingPhoto = false
                        photoSaveError = errMsg
                    }
                )
            }
        )
    }
}

@Composable
private fun ProfileMetricChip(
    icon: ImageVector,
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.72f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 11.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelLarge.numeric(),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileInfoRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.surfaceContainerLow),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(15.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = if (value == "Not Available" || value == "তথ্য নেই") {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}

@Composable
private fun AccountBreakdownRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.numeric(),
            fontWeight = FontWeight.SemiBold,
            color = valueColor
        )
    }
}

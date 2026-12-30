package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.IncomeExpenseCategories
import com.example.data.LedgerTransaction
import com.example.data.Member
import com.example.data.MemberPaymentSummary
import com.example.data.SHARE_UNIT_PRICE
import com.example.data.decodeBase64ToBitmap
import com.example.data.encodeImageUriToBase64
import com.example.data.formatDigits
import com.example.data.formatMoney
import com.example.data.isStrictMemberMatch
import com.example.ui.components.PreSubmitImagePreviewDialog
import com.example.ui.components.ProfileImageCropDialog
import com.example.ui.components.decodeSampledBitmapFromUri
import com.example.security.ContactNormalizer
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.EmptyStateView
import com.example.ui.components.FullImagePreviewDialog
import com.example.ui.components.MemberAvatar
import com.example.ui.components.MemberCard
import com.example.ui.components.PaymentAlertBanner
import com.example.ui.components.ReadOnlyNoticeBanner
import com.example.ui.components.TransactionRowCard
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

import com.example.data.MemberRankStanding
import com.example.data.PublicMemberProfile
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.outlined.LocationOn

@Composable
fun MembersScreen(
    isAdmin: Boolean,
    members: List<Member>,
    publicMembers: List<PublicMemberProfile> = emptyList(),
    rankings: List<MemberRankStanding> = emptyList(),
    ownMember: Member?,
    ownPaymentSummary: MemberPaymentSummary?,
    memberPaymentSummaries: Map<String, MemberPaymentSummary>,
    transactions: List<LedgerTransaction>,
    onAddMemberClick: () -> Unit,
    onMemberClick: (Member) -> Unit,
    onUpdateProfilePhoto: (
        memberId: String,
        photoBase64: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit = { _, _, _, _ -> }
) {
    if (isAdmin) {
        AdminMembersView(
            members = members,
            memberPaymentSummaries = memberPaymentSummaries,
            onAddMemberClick = onAddMemberClick,
            onMemberClick = onMemberClick
        )
    } else {
        PublicMembersDirectoryView(
            publicMembers = publicMembers,
            rankings = rankings,
            ownMemberId = ownMember?.id.orEmpty(),
            onUpdateProfilePhoto = onUpdateProfilePhoto
        )
    }
}

@Composable
private fun MembersSummaryCard(
    totalMembers: Int,
    totalShares: Long,
    lang: AppLanguage
) {
    val isEn = lang == AppLanguage.EN
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("members_summary_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = if (isEn) "Total Members" else "মোট সদস্য সংখ্যা",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatDigits(totalMembers.toString(), lang),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(34.dp)
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                Text(
                    text = if (isEn) "Total Shares" else "মোট শেয়ার সংখ্যা",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = formatDigits(totalShares.toString(), lang),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PublicMembersDirectoryView(
    publicMembers: List<PublicMemberProfile>,
    rankings: List<MemberRankStanding>,
    ownMemberId: String = "",
    onUpdateProfilePhoto: (
        memberId: String,
        photoBase64: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit = { _, _, _, _ -> }
) {
    val s = LocalAppStrings.current
    val lang = s.language
    val isEn = lang == AppLanguage.EN
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var selectedProfile by remember { mutableStateOf<PublicMemberProfile?>(null) }
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSavingPhoto by remember { mutableStateOf(false) }
    var photoSaveError by remember { mutableStateOf<String?>(null) }

    val ownPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            if (ownMemberId.isBlank()) {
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

    val rankLookup = remember(rankings) { rankings.associateBy { it.memberId } }
    val totalShares = remember(publicMembers) { publicMembers.sumOf { it.shareCount } }
    val filtered = remember(publicMembers, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) publicMembers
        else publicMembers.filter {
            it.fullName.lowercase().contains(q) ||
                it.memberCode.lowercase().contains(q) ||
                it.designation.lowercase().contains(q) ||
                it.address.lowercase().contains(q)
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 760.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = s.memberListTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (lang == AppLanguage.EN) {
                            "Sensitive IDs & emails are strictly private."
                        } else {
                            "NID ও গোপন তথ্য সম্পূর্ণ সুরক্ষিত।"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item {
                MembersSummaryCard(
                    totalMembers = publicMembers.size,
                    totalShares = totalShares,
                    lang = lang
                )
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(s.memberSearchHint) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                    shape = RoundedCornerShape(16.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("public_member_search_input")
                )
            }
            if (filtered.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Outlined.Groups,
                        title = if (query.isBlank()) s.noMembersYet else s.noMembersMatch,
                        subtitle = if (lang == AppLanguage.EN) "No public member profiles found." else "কোনো সদস্যের তথ্য পাওয়া যায়নি।"
                    )
                }
            } else {
                items(
                    items = filtered,
                    key = { it.memberId.ifBlank { it.id } },
                    contentType = { "public_member_card" }
                ) { profile ->
                    val rank = rankLookup[profile.memberId.ifBlank { profile.id }]
                    Surface(
                        onClick = { selectedProfile = profile },
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            MemberAvatar(
                                photoBase64 = profile.photoBase64,
                                fullName = profile.fullName,
                                active = profile.status == "active",
                                size = 48.dp
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = profile.fullName,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${profile.designation} • ${formatDigits(profile.shareCount.toString(), lang)} ${s.sharesLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${s.totalDeposited}: ${formatMoney(profile.totalDeposited, lang)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (rank != null) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.onSecondaryContainer)
                                        Text(
                                            "#${formatDigits(rank.rank.toString(), lang)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer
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

    selectedProfile?.let { rawProfile ->
        val p = publicMembers.firstOrNull { it.memberId.ifBlank { it.id } == rawProfile.memberId.ifBlank { rawProfile.id } } ?: rawProfile
        val pId = p.memberId.ifBlank { p.id }
        val isSelf = ownMemberId.isNotBlank() && pId == ownMemberId
        val rank = rankLookup[pId]
        ModalBottomSheet(
            onDismissRequest = { selectedProfile = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(82.dp)
                        .then(
                            if (isSelf) {
                                Modifier.clickable {
                                    ownPhotoPicker.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            } else Modifier
                        )
                        .testTag("public_self_avatar_picker"),
                    contentAlignment = Alignment.Center
                ) {
                    MemberAvatar(photoBase64 = p.photoBase64, fullName = p.fullName, active = p.status == "active", size = 76.dp)
                    if (isSelf) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .size(26.dp)
                                .align(Alignment.BottomEnd)
                                .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.PhotoCamera,
                                    contentDescription = if (isEn) "Change photo" else "ছবি পরিবর্তন করুন",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }
                if (isSelf) {
                    TextButton(
                        onClick = {
                            ownPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.testTag("public_self_change_photo_btn")
                    ) {
                        Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isEn) "Change profile photo" else "প্রোফাইল ছবি পরিবর্তন করুন")
                    }
                }
                Text(p.fullName, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text("${p.designation} • ID: ${p.memberCode.ifBlank { "—" }}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (rank != null) {
                    Surface(shape = RoundedCornerShape(50.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                        Text(
                            text = "${s.rankLabel} #${formatDigits(rank.rank.toString(), lang)}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }
                }
                HorizontalDivider()
                if (p.address.isNotBlank()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(p.address, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                if (p.publicPhone.isNotBlank()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Phone, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(p.publicPhone, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(s.monthlyPayable, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatMoney(p.monthlyTarget, lang), fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(s.totalDeposited, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(formatMoney(p.totalDeposited, lang), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }

    pendingCropBitmap?.let { cropSource ->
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
                ownPhotoPicker.launch(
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
                if (ownMemberId.isBlank()) {
                    photoSaveError = if (isEn) "Member profile not found." else "সদস্য প্রোফাইল পাওয়া যায়নি।"
                    return@ProfileImageCropDialog
                }
                isSavingPhoto = true
                photoSaveError = null
                onUpdateProfilePhoto(
                    ownMemberId,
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
private fun AdminMembersView(
    members: List<Member>,
    memberPaymentSummaries: Map<String, MemberPaymentSummary>,
    onAddMemberClick: () -> Unit,
    onMemberClick: (Member) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = s.language
    var searchQuery by remember { mutableStateOf("") }
    val filtered = remember(members, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) members
        else members.filter {
            it.fullName.lowercase().contains(q) ||
                it.memberCode.lowercase().contains(q) ||
                it.email.lowercase().contains(q) ||
                it.phone.contains(q) ||
                it.nidOrBirthReg.lowercase().contains(q)
        }
    }

    val totalMemberDeposits = remember(members) { members.sumOf { it.totalDeposited } }
    val totalShares = remember(members) { members.sumOf { it.effectiveShareCount } }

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
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = s.membersTitle,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (lang == AppLanguage.EN) {
                                "Total saved: ${formatMoney(totalMemberDeposits, lang)}"
                            } else {
                                "সদস্যদের মোট জমা: ${formatMoney(totalMemberDeposits, lang)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                item {
                    MembersSummaryCard(
                        totalMembers = members.size,
                        totalShares = totalShares,
                        lang = lang
                    )
                }

                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text(s.memberSearchHint) },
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
                            title = if (members.isEmpty()) s.noMembersYet else s.noMembersMatch,
                            subtitle = if (lang == AppLanguage.EN) {
                                if (members.isEmpty()) "Tap the button below to add your first member."
                                else "Try a different name, code, NID, or email."
                            } else {
                                if (members.isEmpty()) "নিচের বোতামে ট্যাপ করে আপনার সমিতির প্রথম সদস্য যুক্ত করুন।"
                                else "অন্য নাম, NID বা ইমেইল দিয়ে চেষ্টা করুন।"
                            }
                        )
                    }
                } else {
                    items(
                        items = filtered,
                        key = { it.id },
                        contentType = { "member_card" }
                    ) { member ->
                        MemberCard(
                            member = member,
                            paymentSummary = memberPaymentSummaries[member.id],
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
            Icon(Icons.Rounded.PersonAdd, contentDescription = s.addMemberTitle)
        }
    }
}

@Composable
private fun MemberOwnAccountView(
    ownMember: Member?,
    ownPaymentSummary: MemberPaymentSummary?,
    transactions: List<LedgerTransaction>
) {
    val s = LocalAppStrings.current
    val lang = s.language
    var previewDoc by remember { mutableStateOf(false) }

    val myTransactions = remember(transactions, ownMember) {
        if (ownMember == null) emptyList()
        else transactions.filter { tx ->
            !tx.archived && isStrictMemberMatch(ownMember, tx.memberId, tx.memberEmail)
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
                    text = s.myAccountTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            item { ReadOnlyNoticeBanner() }

            if (ownMember == null) {
                item {
                    EmptyStateView(
                        icon = Icons.Outlined.Groups,
                        title = if (lang == AppLanguage.EN) "Member profile not found" else "সদস্য প্রোফাইল পাওয়া যায়নি",
                        subtitle = if (lang == AppLanguage.EN) "Once the admin links your email, your shares and deposits appear here."
                        else "অ্যাডমিন আপনার প্রোফাইল যুক্ত করলে এখানে সব তথ্য দেখা যাবে।"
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
                                    listOf(HeroObsidianStart, HeroObsidianMid, HeroObsidianEnd)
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
                                        color = HeroChampagne,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50.dp),
                                    color = if (ownMember.activeStatus) HeroMintMuted.copy(alpha = 0.25f)
                                    else HeroRoseMuted.copy(alpha = 0.25f)
                                ) {
                                    Text(
                                        text = if (ownMember.activeStatus) s.activeStatus else s.inactiveStatus,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                MemberAvatar(
                                    photoBase64 = ownMember.photoBase64,
                                    fullName = ownMember.fullName,
                                    active = ownMember.activeStatus,
                                    size = 56.dp
                                )
                                Column {
                                    Text(
                                        text = ownMember.fullName,
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${ownMember.designation} • ${formatDigits(ownMember.effectiveShareCount.toString(), lang)} ${s.sharesLabel}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.88f)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(18.dp))
                            HorizontalDivider(color = Color.White.copy(alpha = 0.16f))
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = s.totalDeposited,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                    Text(
                                        text = formatMoney(ownMember.totalDeposited, lang),
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = s.monthlyPayable,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.78f)
                                    )
                                    Text(
                                        text = formatMoney(ownMember.effectiveMonthlyTarget, lang),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = HeroChampagne,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                if (ownPaymentSummary != null) {
                    item { PaymentAlertBanner(summary = ownPaymentSummary) }
                }

                // Contact & Document Info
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
                            if (ownMember.email.isNotBlank()) {
                                InfoLine(Icons.Outlined.Email, if (lang == AppLanguage.EN) "Gmail" else "Gmail ঠিকানা", ownMember.email)
                            }
                            if (ownMember.phone.isNotBlank()) {
                                InfoLine(Icons.Outlined.Phone, s.phoneLabel, ownMember.phone)
                            }
                            if (ownMember.nidOrBirthReg.isNotBlank()) {
                                InfoLine(Icons.Outlined.CreditCard, s.nidLabel, ownMember.nidOrBirthReg)
                            }
                            InfoLine(Icons.Outlined.Badge, s.designationLabel, ownMember.designation)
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

                if (ownMember.idDocImageBase64.isNotBlank()) {
                    item {
                        DocumentThumbnailCard(
                            imageBase64 = ownMember.idDocImageBase64,
                            title = s.idDocumentTitle,
                            onClick = { previewDoc = true }
                        )
                    }
                }

                item {
                    Text(
                        text = s.depositHistory,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (myTransactions.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.ReceiptLong,
                            title = s.noDepositHistory,
                            subtitle = if (lang == AppLanguage.EN) "Deposits recorded by the admin will appear here."
                            else "অ্যাডমিন আপনার সঞ্চয় যুক্ত করলে এখানে দেখতে পাবেন।"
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

    if (previewDoc && ownMember != null && ownMember.idDocImageBase64.isNotBlank()) {
        FullImagePreviewDialog(
            imageBase64 = ownMember.idDocImageBase64,
            title = s.idDocumentTitle,
            onDismiss = { previewDoc = false }
        )
    }
}

@Composable
private fun DocumentThumbnailCard(
    imageBase64: String,
    title: String,
    onClick: () -> Unit
) {
    val s = LocalAppStrings.current
    val bitmap = remember(imageBase64) { decodeBase64ToBitmap(imageBase64) }
    if (bitmap == null) return
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("id_doc_preview_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(
                    text = s.tapToViewFull,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = title,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(12.dp))
            )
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
    paymentSummary: MemberPaymentSummary?,
    transactions: List<LedgerTransaction>,
    onDismiss: () -> Unit,
    onEditClick: (Member) -> Unit,
    onAddDepositClick: (Member, MemberPaymentSummary?) -> Unit,
    onDeleteClick: (Member) -> Unit,
    onUpdateProfilePhoto: (
        memberId: String,
        photoBase64: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit = { _, _, _, _ -> }
) {
    val s = LocalAppStrings.current
    val lang = s.language
    val isEn = lang == AppLanguage.EN
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var previewDoc by remember { mutableStateOf(false) }
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSavingPhoto by remember { mutableStateOf(false) }
    var photoSaveError by remember { mutableStateOf<String?>(null) }

    val detailPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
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

    val memberTxs = remember(transactions, member) {
        transactions.filter { tx ->
            !tx.archived && isStrictMemberMatch(member, tx.memberId, tx.memberEmail)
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
                        .size(62.dp)
                        .clickable {
                            detailPhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("member_detail_avatar_picker"),
                    contentAlignment = Alignment.Center
                ) {
                    MemberAvatar(
                        photoBase64 = member.photoBase64,
                        fullName = member.fullName,
                        active = member.activeStatus,
                        size = 56.dp
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(22.dp)
                            .align(Alignment.BottomEnd)
                            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = if (isEn) "Change photo" else "ছবি পরিবর্তন করুন",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(12.dp)
                            )
                        }
                    }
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
                        text = if (member.activeStatus) s.activeStatus else s.inactiveStatus,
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
                        Text(s.totalDeposited, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            formatMoney(member.totalDeposited, lang),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            "${formatDigits(member.effectiveShareCount.toString(), lang)} ${s.sharesLabel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "${formatMoney(member.effectiveMonthlyTarget, lang)} / ${if (lang == AppLanguage.EN) "mo" else "মাস"}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (paymentSummary != null && member.activeStatus) {
                PaymentAlertBanner(summary = paymentSummary)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (member.email.isNotBlank()) {
                    InfoLine(Icons.Outlined.Email, s.googleEmailLabel, member.email)
                }
                if (member.phone.isNotBlank()) {
                    InfoLine(Icons.Outlined.Phone, s.phoneLabel, member.phone)
                }
                if (member.nidOrBirthReg.isNotBlank()) {
                    InfoLine(Icons.Outlined.CreditCard, s.nidLabel, member.nidOrBirthReg)
                }
                if (member.note.isNotBlank()) {
                    Text(
                        text = member.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (member.idDocImageBase64.isNotBlank()) {
                DocumentThumbnailCard(
                    imageBase64 = member.idDocImageBase64,
                    title = s.idDocumentTitle,
                    onClick = { previewDoc = true }
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { onAddDepositClick(member, paymentSummary) },
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("record_member_deposit_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(s.recordDepositBtn)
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
                    Text(s.edit)
                }
                IconButton(
                    onClick = { showDeleteConfirm = true },
                    modifier = Modifier.testTag("delete_member_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = s.delete,
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            HorizontalDivider()
            Text(
                text = "${s.depositHistory} (${formatDigits(memberTxs.size.toString(), lang)})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )

            if (memberTxs.isEmpty()) {
                Text(
                    text = s.noDepositHistory,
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
            title = if (lang == AppLanguage.EN) "Delete member?" else "সদস্য মুছে ফেলবেন?",
            message = if (lang == AppLanguage.EN) "Removing '${member.fullName}' revokes their access to society records."
            else "‘${member.fullName}’-কে তালিকা থেকে মুছে ফেললে তিনি আর লগইন করে সমিতির হিসাব দেখতে পারবেন না।",
            onConfirm = {
                showDeleteConfirm = false
                onDeleteClick(member)
            },
            onDismiss = { showDeleteConfirm = false }
        )
    }

    if (previewDoc && member.idDocImageBase64.isNotBlank()) {
        FullImagePreviewDialog(
            imageBase64 = member.idDocImageBase64,
            title = s.idDocumentTitle,
            onDismiss = { previewDoc = false }
        )
    }

    pendingCropBitmap?.let { cropSource ->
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
                detailPhotoPicker.launch(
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
                if (member.id.isBlank()) {
                    photoSaveError = if (isEn) "Member profile not found." else "সদস্য প্রোফাইল পাওয়া যায়নি।"
                    return@ProfileImageCropDialog
                }
                isSavingPhoto = true
                photoSaveError = null
                onUpdateProfilePhoto(
                    member.id,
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
        shareCount: Long,
        totalDeposited: Long,
        nidOrBirthReg: String,
        idDocImageBase64: String,
        photoBase64: String,
        status: String,
        note: String
    ) -> Unit
) {
    val s = LocalAppStrings.current
    val lang = s.language
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var memberCode by remember(existingMember) { mutableStateOf(existingMember?.memberCode ?: suggestedCode) }
    var fullName by remember(existingMember) { mutableStateOf(existingMember?.fullName.orEmpty()) }
    var email by remember(existingMember) { mutableStateOf(existingMember?.email.orEmpty()) }
    var phone by remember(existingMember) { mutableStateOf(existingMember?.phone.orEmpty()) }
    var designation by remember(existingMember) { mutableStateOf(existingMember?.designation ?: "সদস্য") }
    var shareCount by remember(existingMember) { mutableLongStateOf(existingMember?.effectiveShareCount ?: 1L) }
    var totalDepositedText by remember(existingMember) { mutableStateOf(existingMember?.totalDeposited?.toString() ?: "0") }
    var nidOrBirthReg by remember(existingMember) { mutableStateOf(existingMember?.nidOrBirthReg.orEmpty()) }
    var photoBase64 by remember(existingMember) { mutableStateOf(existingMember?.photoBase64.orEmpty()) }
    var idDocBase64 by remember(existingMember) { mutableStateOf(existingMember?.idDocImageBase64.orEmpty()) }
    var status by remember(existingMember) { mutableStateOf(existingMember?.status ?: "active") }
    var note by remember(existingMember) { mutableStateOf(existingMember?.note.orEmpty()) }
    var desigExpanded by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }
    var isProcessingPhoto by remember { mutableStateOf(false) }
    var isProcessingDoc by remember { mutableStateOf(false) }
    var pendingCropBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }
    var pendingDocPreviewBase64 by remember { mutableStateOf<String?>(null) }
    var showExistingDocPreview by remember { mutableStateOf(false) }

    val profilePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingPhoto = true
                val res = withContext(Dispatchers.IO) {
                    decodeSampledBitmapFromUri(context, uri, maxDim = 1280)
                }
                isProcessingPhoto = false
                res.onSuccess { bmp -> pendingCropBitmap = bmp; validationError = null }
                    .onFailure { validationError = it.localizedMessage }
            }
        }
    }

    val idDocPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isProcessingDoc = true
                val res = withContext(Dispatchers.IO) {
                    encodeImageUriToBase64(context, uri, maxDim = 720, maxBytes = 190_000, maxBase64Len = 270_000)
                }
                isProcessingDoc = false
                res.onSuccess { encoded ->
                    pendingDocPreviewBase64 = encoded
                    validationError = null
                }.onFailure { validationError = it.localizedMessage }
            }
        }
    }

    val computedMonthly = shareCount * SHARE_UNIT_PRICE
    val idDocBitmap = remember(idDocBase64) { decodeBase64ToBitmap(idDocBase64) }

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
                text = if (existingMember == null) s.addMemberTitle else s.editMemberTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Profile Photo Uploader
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clickable(enabled = !isProcessingPhoto) {
                            profilePhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("member_editor_avatar_picker"),
                    contentAlignment = Alignment.Center
                ) {
                    MemberAvatar(
                        photoBase64 = photoBase64,
                        fullName = fullName.ifBlank { "S" },
                        active = true,
                        size = 68.dp
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .size(24.dp)
                            .align(Alignment.BottomEnd)
                            .border(1.5.dp, MaterialTheme.colorScheme.surface, CircleShape)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.PhotoCamera,
                                contentDescription = if (photoBase64.isBlank()) s.uploadProfilePhoto else s.changeProfilePhoto,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(
                        onClick = {
                            profilePhotoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isProcessingPhoto,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("upload_member_photo_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        if (isProcessingPhoto) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.PhotoCamera, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (photoBase64.isBlank()) s.uploadProfilePhoto else s.changeProfilePhoto)
                    }
                    if (existingMember != null && photoBase64 != existingMember.photoBase64) {
                        Text(
                            text = if (lang == AppLanguage.EN) "New photo ready — tap Update below to save"
                            else "নতুন ছবি প্রস্তুত — সংরক্ষণ করতে নিচে আপডেট চাপুন",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (photoBase64.isNotBlank()) {
                        TextButton(onClick = { photoBase64 = "" }) {
                            Text(
                                if (lang == AppLanguage.EN) "Remove photo" else "ছবি সরান",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = memberCode,
                    onValueChange = { memberCode = it },
                    label = { Text(s.memberCodeLabel) },
                    singleLine = true,
                    modifier = Modifier.weight(0.4f)
                )
                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text(s.fullNameLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .weight(0.6f)
                        .testTag("member_name_input")
                )
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text(if (lang == AppLanguage.EN) "Gmail Address" else "Gmail ঠিকানা") },
                placeholder = { Text("example@gmail.com") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                supportingText = {
                    Text(
                        if (lang == AppLanguage.EN) {
                            "Provide Gmail or Mobile (at least one). Duplicates are blocked."
                        } else {
                            "Gmail অথবা মোবাইল নম্বর — অন্তত একটি দিন (ডুপ্লিকেট গ্রহণযোগ্য নয়)।"
                        }
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("member_email_input")
            )

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(s.phoneLabel) },
                    placeholder = { Text("01XXXXXXXXX") },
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
                        label = { Text(s.designationLabel) },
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

            // Share Count Selector (Fixed 2,000 BDT per share)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = s.sharesLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = s.shareUnitNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (shareCount > 1L) shareCount-- },
                                modifier = Modifier.testTag("share_decrement_button")
                            ) {
                                Icon(Icons.Rounded.Remove, contentDescription = "Decrease shares")
                            }
                            Text(
                                text = formatDigits(shareCount.toString(), lang),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                            IconButton(
                                onClick = { if (shareCount < 500L) shareCount++ },
                                modifier = Modifier.testTag("share_increment_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Increase shares")
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(1L, 2L, 3L, 4L, 5L, 10L).forEach { count ->
                            FilterChip(
                                selected = shareCount == count,
                                onClick = { shareCount = count },
                                label = { Text("${formatDigits(count.toString(), lang)} ${s.sharesLabel}") },
                                modifier = Modifier.testTag("share_chip_$count")
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = s.monthlyPayable,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = "${formatDigits(shareCount.toString(), lang)} × ${formatMoney(SHARE_UNIT_PRICE, lang)} = ${formatMoney(computedMonthly, lang)}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            OutlinedTextField(
                value = totalDepositedText,
                onValueChange = { str -> totalDepositedText = str.filter { it.isDigit() } },
                label = { Text("${s.totalDeposited} (৳)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // NID / Birth Registration Number + Document Image
            OutlinedTextField(
                value = nidOrBirthReg,
                onValueChange = { nidOrBirthReg = it.take(40) },
                label = { Text(s.nidLabel) },
                leadingIcon = { Icon(Icons.Outlined.CreditCard, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("member_nid_input")
            )

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (idDocBitmap != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(130.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                                .clickable { showExistingDocPreview = true }
                        ) {
                            Image(
                                bitmap = idDocBitmap.asImageBitmap(),
                                contentDescription = s.idDocumentTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.Black.copy(alpha = 0.62f),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = if (lang == AppLanguage.EN) "Tap to preview" else "দেখতে ট্যাপ করুন",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                idDocPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isProcessingDoc,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("upload_id_doc_button"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isProcessingDoc) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Outlined.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (idDocBase64.isBlank()) s.uploadIdPhoto else s.changeIdPhoto)
                        }
                        if (idDocBase64.isNotBlank()) {
                            IconButton(onClick = { idDocBase64 = "" }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = s.delete,
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = status == "active",
                    onClick = { status = "active" },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                ) { Text(s.activeStatus) }
                SegmentedButton(
                    selected = status == "inactive",
                    onClick = { status = "inactive" },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                ) { Text(s.inactiveStatus) }
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(s.noteLabel) },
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
                ) { Text(s.cancel) }

                Button(
                    onClick = {
                        val cleanEmail = ContactNormalizer.normalizeEmail(email)
                        val cleanPhoneKey = ContactNormalizer.normalizePhoneKey(phone)
                        val validEmail = cleanEmail.isEmpty() || ContactNormalizer.isValidEmail(cleanEmail)
                        val validPhone = cleanPhoneKey.isEmpty() || ContactNormalizer.isValidPhoneKey(cleanPhoneKey)
                        when {
                            memberCode.isBlank() -> validationError = if (lang == AppLanguage.EN) "Enter member code." else "সদস্য কোড দিন।"
                            fullName.trim().length < 2 -> validationError = if (lang == AppLanguage.EN) "Enter full name." else "সদস্যের পুরো নাম লিখুন।"
                            cleanEmail.isEmpty() && cleanPhoneKey.isEmpty() ->
                                validationError = if (lang == AppLanguage.EN) {
                                    "Enter at least a Gmail address or a Mobile number."
                                } else {
                                    "Gmail অথবা মোবাইল নম্বর — অন্তত একটি অবশ্যই দিন।"
                                }
                            !validEmail -> validationError = if (lang == AppLanguage.EN) "Enter a valid Gmail address." else "সঠিক Gmail ঠিকানা দিন।"
                            !validPhone -> validationError = if (lang == AppLanguage.EN) "Enter a valid mobile number (10–15 digits)." else "সঠিক মোবাইল নম্বর দিন (১০–১৫ ডিজিট)।"
                            else -> {
                                validationError = null
                                onSave(
                                    memberCode.trim(),
                                    fullName.trim(),
                                    cleanEmail,
                                    phone.trim(),
                                    designation.trim().ifBlank { "সদস্য" },
                                    shareCount,
                                    totalDepositedText.toLongOrNull() ?: 0L,
                                    nidOrBirthReg.trim(),
                                    idDocBase64,
                                    photoBase64,
                                    status,
                                    note.trim()
                                )
                            }
                        }
                    },
                    enabled = !isBusy && !isProcessingPhoto && !isProcessingDoc,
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
                        Text(if (existingMember == null) s.addMemberBtn else s.update)
                    }
                }
            }
        }
    }

    pendingCropBitmap?.let { cropSource ->
        ProfileImageCropDialog(
            sourceBitmap = cropSource,
            isEn = lang == AppLanguage.EN,
            outputSizePx = 220,
            maxBytes = 95_000,
            maxBase64Len = 135_000,
            confirmLabel = if (lang == AppLanguage.EN) "Use Photo" else "ছবি যুক্ত করুন",
            onChangeImage = {
                pendingCropBitmap = null
                profilePhotoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDismiss = { pendingCropBitmap = null },
            onCropped = { encoded ->
                photoBase64 = encoded
                pendingCropBitmap = null
                validationError = null
            }
        )
    }

    pendingDocPreviewBase64?.let { previewB64 ->
        PreSubmitImagePreviewDialog(
            imageBase64 = previewB64,
            title = if (lang == AppLanguage.EN) "Document Preview" else "ডকুমেন্ট প্রিভিউ",
            isEn = lang == AppLanguage.EN,
            confirmLabel = if (lang == AppLanguage.EN) "Use Document" else "যুক্ত করুন",
            onChangeImage = {
                pendingDocPreviewBase64 = null
                idDocPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onConfirm = {
                idDocBase64 = previewB64
                pendingDocPreviewBase64 = null
            },
            onDismiss = { pendingDocPreviewBase64 = null }
        )
    }

    if (showExistingDocPreview && idDocBase64.isNotBlank()) {
        PreSubmitImagePreviewDialog(
            imageBase64 = idDocBase64,
            title = if (lang == AppLanguage.EN) "ID Document Preview" else "ডকুমেন্ট প্রিভিউ",
            isEn = lang == AppLanguage.EN,
            confirmLabel = null,
            onChangeImage = {
                showExistingDocPreview = false
                idDocPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onConfirm = null,
            onDismiss = { showExistingDocPreview = false }
        )
    }
}

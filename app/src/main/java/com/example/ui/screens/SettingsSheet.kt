package com.example.ui.screens

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.HowToVote
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BackupPreferences
import com.example.data.BackupStats
import com.example.data.Member
import com.example.data.ParsedBackup
import com.example.data.SocietySettings
import com.example.data.SomitiBackupSerializer
import com.example.data.decodeBase64ToBitmap
import com.example.data.encodeImageUriToBase64
import com.example.data.encodeLogoUriToBase64
import com.example.data.formatLocalizedDate
import com.example.ui.components.AnimatedHeaderDivider
import com.example.ui.components.AppMotion
import com.example.ui.components.DeveloperCard
import com.example.ui.components.ProfileImageCropDialog
import com.example.ui.components.decodeSampledBitmapFromUri
import com.example.ui.components.pressBounce
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalAppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class SettingsSection {
    NONE,
    LANGUAGE,
    THEME,
    CHANGE_PASSWORD,
    BACKUP,
    SOCIETY_INFO
}

/**
 * Full-Screen, Minimal Executive Profile & Settings Interface (#4 & #8):
 * - Left Header Back button returning directly to Home (system Back safe)
 * - User Profile positioned at the VERY TOP (NO society logo displayed here)
 * - Compact 18.dp icons inside 36.dp soft-tinted squares
 * - Smooth expandable/collapsible Accordion Card/List layout
 * - Executive Developer Information Card at bottom
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SocietySettingsSheet(
    isAdmin: Boolean,
    settings: SocietySettings,
    userEmail: String,
    currentLanguage: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    currentThemeMode: AppThemeMode = AppThemeMode.DARK,
    onThemeModeChange: (AppThemeMode) -> Unit = {},
    ownMember: Member? = null,
    isBusy: Boolean,
    pendingApprovalCount: Int = 0,
    onDismiss: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenContact: () -> Unit = {},
    onOpenPayment: () -> Unit = {},
    onOpenPolls: () -> Unit = {},
    onOpenApprovals: () -> Unit = {},
    onUpdateProfilePhoto: (
        memberId: String,
        photoBase64: String,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit = { _, _, _, _ -> },
    onChangePassword: (current: String, newPass: String, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit = { _, _, _, _ -> },
    onBuildBackupJson: () -> Pair<String, BackupStats> = { "" to BackupStats(0L, "", 0, 0, 0, 0, 0, 0, false) },
    onRestoreBackup: (ParsedBackup) -> Unit = {},
    onStatusMessage: (String) -> Unit = {},
    onSaveSettings: (name: String, tagline: String, address: String, logoBase64: String?) -> Unit,
    onSignOut: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val appColors = LocalAppColors.current
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val isEn = currentLanguage == AppLanguage.EN

    var expandedSection by remember { mutableStateOf(SettingsSection.NONE) }
    var name by remember(settings) { mutableStateOf(settings.societyName) }
    var tagline by remember(settings) { mutableStateOf(settings.tagline) }
    var address by remember(settings) { mutableStateOf(settings.address) }
    var pendingLogoBase64 by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var lastBackupMillis by remember { mutableLongStateOf(BackupPreferences.getLastBackupMillis(context)) }
    var pendingRestore by remember { mutableStateOf<ParsedBackup?>(null) }
    var backupErrorText by remember { mutableStateOf<String?>(null) }

    // Inline Change Password fields
    var currentPw by remember { mutableStateOf("") }
    var newPw by remember { mutableStateOf("") }
    var confirmPw by remember { mutableStateOf("") }
    var pwError by remember { mutableStateOf<String?>(null) }

    fun toggleSection(section: SettingsSection) {
        expandedSection = if (expandedSection == section) SettingsSection.NONE else section
    }

    val scope = rememberCoroutineScope()
    var pendingProfileCropBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSavingProfilePhoto by remember { mutableStateOf(false) }
    var profilePhotoError by remember { mutableStateOf<String?>(null) }
    var pendingLogoCropBitmap by remember { mutableStateOf<Bitmap?>(null) }

    // Zero-permission Android Photo Picker (society logo upload for Admin only)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    decodeSampledBitmapFromUri(context, uri, maxDim = 1280)
                }
                res.onSuccess { bmp ->
                    pendingLogoCropBitmap = bmp
                    errorText = null
                }.onFailure { err ->
                    errorText = err.localizedMessage ?: if (isEn) "Could not load logo." else "লোগো নির্বাচন করা যায়নি।"
                }
            }
        }
    }

    // Zero-permission Photo Picker for member's OWN profile picture ONLY (opens Crop -> Preview -> Save)
    val memberPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        val memberId = ownMember?.id.orEmpty()
        if (uri != null) {
            if (memberId.isBlank()) {
                onStatusMessage(
                    if (isEn) "Member profile not linked yet. Contact admin."
                    else "সদস্য প্রোফাইল এখনও লিঙ্ক হয়নি। অ্যাডমিনের সাথে যোগাযোগ করুন।"
                )
                return@rememberLauncherForActivityResult
            }
            scope.launch {
                profilePhotoError = null
                val res = withContext(Dispatchers.IO) {
                    decodeSampledBitmapFromUri(context, uri, maxDim = 1280)
                }
                res.onSuccess { bmp ->
                    pendingProfileCropBitmap = bmp
                }.onFailure { err ->
                    onStatusMessage(
                        err.localizedMessage ?: if (isEn) "Could not load photo." else "ছবি নির্বাচন করা যায়নি।"
                    )
                }
            }
        }
    }

    // Zero-permission SAF Backup Export
    val exportBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                val (json, stats) = onBuildBackupJson()
                val os = context.contentResolver.openOutputStream(uri)
                    ?: error(if (isEn) "Could not open file for writing." else "ফাইল সংরক্ষণের জন্য খোলা যায়নি।")
                os.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                val now = System.currentTimeMillis()
                val summary = if (isEn) {
                    "${stats.memberCount} members, ${stats.transactionCount} entries"
                } else {
                    "${stats.memberCount} সদস্য, ${stats.transactionCount} হিসাব"
                }
                BackupPreferences.saveLastBackup(context, now, summary)
                lastBackupMillis = now
                backupErrorText = null
                onStatusMessage(
                    if (isEn) "Backup saved safely (${stats.totalRecords} records)."
                    else "ব্যাকআপ সফলভাবে সংরক্ষিত হয়েছে (${stats.totalRecords} টি তথ্য)।"
                )
            }.onFailure { err ->
                backupErrorText = err.localizedMessage ?: if (isEn) "Backup export failed." else "ব্যাকআপ সংরক্ষণ করা যায়নি।"
            }
        }
    }

    // Zero-permission SAF Backup Restore
    val importBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val input = context.contentResolver.openInputStream(uri)
                    ?: error(if (isEn) "Could not read selected file." else "ফাইলটি পড়া যায়নি।")
                val raw = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
                SomitiBackupSerializer.parseAndInspect(raw).getOrThrow()
            }.onSuccess { parsed ->
                backupErrorText = null
                pendingRestore = parsed
            }.onFailure { err ->
                backupErrorText = err.localizedMessage ?: if (isEn) "Invalid backup file." else "বৈধ ব্যাকআপ ফাইল নয়।"
            }
        }
    }

    val themeLabel = when (currentThemeMode) {
        AppThemeMode.DARK -> s.themeDark
        AppThemeMode.LIGHT -> s.themeLight
        AppThemeMode.SYSTEM -> s.themeSystem
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Clean Header Back Button safely below status bar
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("settings_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = if (isEn) "Back to Home" else "হোম পেজে ফিরুন",
                                tint = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isAdmin) s.settingsTitleAdmin else s.settingsTitleMember,
                            style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp),
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    AnimatedHeaderDivider(scrollProgress = 0.55f, thickness = 1.dp)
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
                    .widthIn(max = 700.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // 1. USER PROFILE CARD AT THE VERY TOP (NO society logo!)
                item(key = "settings_profile_top") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLowest,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            val memberBmp = remember(ownMember?.photoBase64) {
                                decodeBase64ToBitmap(ownMember?.photoBase64.orEmpty())
                            }
                            val displayName = ownMember?.fullName?.takeIf { it.isNotBlank() }
                                ?: if (isAdmin) s.adminBadge else s.memberBadge

                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .then(
                                        if (ownMember != null) {
                                            Modifier
                                                .pressBounce(0.94f)
                                                .clickable {
                                                    memberPhotoLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                }
                                        } else Modifier
                                    )
                                    .testTag("settings_member_photo_picker")
                            ) {
                                if (memberBmp != null) {
                                    Image(
                                        bitmap = memberBmp.asImageBitmap(),
                                        contentDescription = displayName,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
                                            .align(Alignment.Center)
                                    )
                                } else {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .align(Alignment.Center)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = displayName.take(1).uppercase(),
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                    }
                                }
                                if (ownMember != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .align(Alignment.BottomEnd)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.CameraAlt,
                                                contentDescription = if (isEn) "Change photo" else "ছবি পরিবর্তন",
                                                tint = MaterialTheme.colorScheme.onPrimary,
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
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp),
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = if (isAdmin) MaterialTheme.colorScheme.secondaryContainer
                                        else MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            text = if (isAdmin) s.adminBadge else s.memberBadge,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isAdmin) MaterialTheme.colorScheme.onSecondaryContainer
                                            else MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = userEmail.ifBlank { ownMember?.phone.orEmpty() },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (ownMember != null) {
                                    Text(
                                        text = if (isEn) "Tap photo to crop & update"
                                        else "ছবি ক্রপ ও পরিবর্তন করতে ট্যাপ করুন",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .clickable {
                                                memberPhotoLauncher.launch(
                                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                )
                                            }
                                            .padding(vertical = 2.dp)
                                            .testTag("settings_change_photo_text")
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. PREFERENCES SECTION (Expandable Cards)
                item(key = "preferences_label") {
                    SettingsSectionHeader(if (isEn) "PREFERENCES" else "পছন্দসমূহ")
                }

                item(key = "preferences_group") {
                    SettingsCardGroup {
                        ExpandableSettingsItem(
                            icon = Icons.Outlined.Language,
                            iconTint = MaterialTheme.colorScheme.primary,
                            title = s.languageSectionTitle,
                            subtitle = currentLanguage.label,
                            expanded = expandedSection == SettingsSection.LANGUAGE,
                            onToggle = { toggleSection(SettingsSection.LANGUAGE) },
                            testTag = "settings_expand_language"
                        ) {
                            SingleChoiceSegmentedButtonRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            ) {
                                AppLanguage.entries.forEachIndexed { idx, lang ->
                                    SegmentedButton(
                                        selected = currentLanguage == lang,
                                        onClick = { onLanguageChange(lang) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = idx,
                                            count = AppLanguage.entries.size
                                        ),
                                        modifier = Modifier.testTag("language_option_${lang.code}")
                                    ) {
                                        Text(lang.label, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))

                        ExpandableSettingsItem(
                            icon = Icons.Outlined.DarkMode,
                            iconTint = appColors.info,
                            title = s.themeSectionTitle,
                            subtitle = themeLabel,
                            expanded = expandedSection == SettingsSection.THEME,
                            onToggle = { toggleSection(SettingsSection.THEME) },
                            testTag = "settings_expand_theme"
                        ) {
                            SingleChoiceSegmentedButtonRow(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 8.dp)
                            ) {
                                AppThemeMode.entries.forEachIndexed { idx, mode ->
                                    val label = when (mode) {
                                        AppThemeMode.DARK -> s.themeDark
                                        AppThemeMode.LIGHT -> s.themeLight
                                        AppThemeMode.SYSTEM -> s.themeSystem
                                    }
                                    SegmentedButton(
                                        selected = currentThemeMode == mode,
                                        onClick = { onThemeModeChange(mode) },
                                        shape = SegmentedButtonDefaults.itemShape(
                                            index = idx,
                                            count = AppThemeMode.entries.size
                                        ),
                                        modifier = Modifier.testTag("theme_option_${mode.code}")
                                    ) {
                                        Text(label, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. QUICK SHORTCUTS & RESOURCES
                item(key = "navigation_label") {
                    SettingsSectionHeader(if (isEn) "SHORTCUTS & SOCIETY" else "দ্রুত লিংক ও সমিতি")
                }

                item(key = "navigation_group") {
                    SettingsCardGroup {
                        SettingsActionRow(
                            icon = Icons.Outlined.Gavel,
                            iconTint = MaterialTheme.colorScheme.primary,
                            title = s.rulesMenuTitle,
                            subtitle = s.rulesMenuSubtitle,
                            onClick = onOpenRules,
                            testTag = "open_rules_button"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        SettingsActionRow(
                            icon = Icons.Outlined.HowToVote,
                            iconTint = appColors.info,
                            title = "Poll",
                            subtitle = if (isEn) "View active & previous polls" else "বর্তমান ও আগের পোল দেখুন",
                            onClick = onOpenPolls,
                            testTag = "settings_poll_shortcut"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        SettingsActionRow(
                            icon = Icons.Outlined.Payments,
                            iconTint = appColors.success,
                            title = s.navPayment,
                            subtitle = if (isEn) "Bank, mobile banking & payment proofs" else "ব্যাংক, মোবাইল ব্যাংকিং ও পেমেন্ট প্রমাণ",
                            onClick = onOpenPayment,
                            testTag = "settings_payment_shortcut"
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        SettingsActionRow(
                            icon = Icons.Outlined.ContactPhone,
                            iconTint = MaterialTheme.colorScheme.secondary,
                            title = s.navContact,
                            subtitle = if (isEn) "Committee phone & WhatsApp directory" else "দায়িত্বশীলদের ফোন ও WhatsApp নম্বর",
                            onClick = onOpenContact,
                            testTag = "settings_contact_shortcut"
                        )
                    }
                }

                // 4. SECURITY & MANAGEMENT (Expandable Sections)
                item(key = "security_label") {
                    SettingsSectionHeader(
                        if (isAdmin) {
                            if (isEn) "ADMINISTRATION" else "অ্যাডমিন পরিচালনা"
                        } else {
                            if (isEn) "SECURITY & INFO" else "নিরাপত্তা ও তথ্য"
                        }
                    )
                }

                item(key = "security_group") {
                    SettingsCardGroup {
                        if (isAdmin) {
                            SettingsActionRow(
                                icon = Icons.Outlined.HowToReg,
                                iconTint = if (pendingApprovalCount > 0) MaterialTheme.colorScheme.secondary
                                else MaterialTheme.colorScheme.primary,
                                title = if (isEn) "Login Approvals & Logs" else "লগইন অনুমোদন ও লগ",
                                subtitle = if (isEn) "Requests, password resets & audit trail"
                                else "নতুন আবেদন, পাসওয়ার্ড রিসেট ও লগ",
                                badgeCount = pendingApprovalCount,
                                onClick = onOpenApprovals,
                                testTag = "open_approvals_button"
                            )
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                            ExpandableSettingsItem(
                                icon = Icons.Outlined.CloudDone,
                                iconTint = appColors.success,
                                title = if (isEn) "Data Protection & Backup" else "ডেটা সুরক্ষা ও ব্যাকআপ",
                                subtitle = if (lastBackupMillis > 0L) {
                                    val d = formatLocalizedDate(lastBackupMillis, currentLanguage)
                                    if (isEn) "Last backup: $d" else "সর্বশেষ ব্যাকআপ: $d"
                                } else {
                                    if (isEn) "Cloud auto-sync active • export copy" else "ক্লাউড অটো-সিঙ্ক চালু আছে"
                                },
                                expanded = expandedSection == SettingsSection.BACKUP,
                                onToggle = { toggleSection(SettingsSection.BACKUP) },
                                testTag = "settings_expand_backup"
                            ) {
                                Column(
                                    modifier = Modifier.padding(top = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = if (isEn) {
                                            "Save a JSON backup copy to Google Drive or device storage for extra peace of mind."
                                        } else {
                                            "অতিরিক্ত সুরক্ষার জন্য Google Drive বা ফোনে ব্যাকআপ কপি সংরক্ষণ করুন।"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (backupErrorText != null) {
                                        Text(
                                            text = backupErrorText.orEmpty(),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                                exportBackupLauncher.launch("SICS_Backup_$stamp.json")
                                            },
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("export_backup_button")
                                        ) {
                                            Icon(Icons.Outlined.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (isEn) "Save Backup" else "ব্যাকআপ সেভ", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = {
                                                importBackupLauncher.launch(arrayOf("application/json", "text/*"))
                                            },
                                            enabled = !isBusy,
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("restore_backup_button")
                                        ) {
                                            Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(if (isEn) "Restore" else "পুনরুদ্ধার", maxLines = 1)
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        } else {
                            ExpandableSettingsItem(
                                icon = Icons.Outlined.LockReset,
                                iconTint = MaterialTheme.colorScheme.primary,
                                title = s.changePasswordTitle,
                                subtitle = if (isEn) "Verify current password to update"
                                else "বর্তমান পাসওয়ার্ড যাচাই করে পরিবর্তন করুন",
                                expanded = expandedSection == SettingsSection.CHANGE_PASSWORD,
                                onToggle = { toggleSection(SettingsSection.CHANGE_PASSWORD) },
                                testTag = "open_change_password_button"
                            ) {
                                Column(
                                    modifier = Modifier.padding(top = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = currentPw,
                                        onValueChange = { currentPw = it; pwError = null },
                                        label = { Text(s.currentPasswordLabel) },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("pw_current_input")
                                    )
                                    OutlinedTextField(
                                        value = newPw,
                                        onValueChange = { newPw = it; pwError = null },
                                        label = { Text(s.newPasswordLabel) },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("pw_new_input")
                                    )
                                    OutlinedTextField(
                                        value = confirmPw,
                                        onValueChange = { confirmPw = it; pwError = null },
                                        label = { Text(s.confirmNewPasswordLabel) },
                                        visualTransformation = PasswordVisualTransformation(),
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("pw_confirm_input")
                                    )
                                    if (pwError != null) {
                                        Text(
                                            text = pwError.orEmpty(),
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Button(
                                        enabled = !isBusy,
                                        shape = RoundedCornerShape(12.dp),
                                        onClick = {
                                            when {
                                                currentPw.isBlank() -> pwError = if (isEn) "Enter your current password." else "বর্তমান পাসওয়ার্ড দিন।"
                                                newPw.length < 6 -> pwError = if (isEn) "New password must be at least 6 characters." else "নতুন পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।"
                                                newPw != confirmPw -> pwError = if (isEn) "New passwords do not match." else "নতুন পাসওয়ার্ড দুটি মেলেনি।"
                                                else -> onChangePassword(currentPw, newPw, { pwError = it }) {
                                                    currentPw = ""
                                                    newPw = ""
                                                    confirmPw = ""
                                                    pwError = null
                                                    expandedSection = SettingsSection.NONE
                                                }
                                            }
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("pw_submit_button")
                                    ) {
                                        Text(s.update, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                        }

                        // Expandable Society Information (NO society logo displayed here!)
                        ExpandableSettingsItem(
                            icon = Icons.Outlined.Business,
                            iconTint = MaterialTheme.colorScheme.secondary,
                            title = if (isAdmin) {
                                if (isEn) "Society Information" else "সমিতির তথ্য ও নাম"
                            } else {
                                if (isEn) "About Society" else "সমিতি পরিচিতি"
                            },
                            subtitle = settings.societyName.ifBlank { "SICS" },
                            expanded = expandedSection == SettingsSection.SOCIETY_INFO,
                            onToggle = { toggleSection(SettingsSection.SOCIETY_INFO) },
                            testTag = "settings_expand_society_info"
                        ) {
                            Column(
                                modifier = Modifier.padding(top = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (isAdmin) {
                                    OutlinedTextField(
                                        value = name,
                                        onValueChange = { name = it },
                                        label = { Text(s.societyNameLabel) },
                                        singleLine = true,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("society_name_input")
                                    )
                                    OutlinedTextField(
                                        value = tagline,
                                        onValueChange = { tagline = it },
                                        label = { Text(s.taglineLabel) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = address,
                                        onValueChange = { address = it },
                                        label = { Text(s.addressLabel) },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedButton(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("pick_logo_button")
                                    ) {
                                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(if (pendingLogoBase64 != null) s.changeLogoBtn else s.pickLogoBtn)
                                    }
                                    if (errorText != null) {
                                        Text(
                                            text = errorText.orEmpty(),
                                            color = MaterialTheme.colorScheme.error,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            if (name.trim().length < 2) {
                                                errorText = if (isEn) {
                                                    "Society name must be at least 2 characters."
                                                } else {
                                                    "সমিতির নাম কমপক্ষে ২ অক্ষরের হতে হবে।"
                                                }
                                            } else {
                                                errorText = null
                                                onSaveSettings(name.trim(), tagline.trim(), address.trim(), pendingLogoBase64)
                                            }
                                        },
                                        enabled = !isBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("save_settings_button"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        if (isBusy) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        } else {
                                            Text(s.saveSettingsBtn, fontWeight = FontWeight.SemiBold)
                                        }
                                    }
                                } else {
                                    Text(
                                        text = settings.societyName.ifBlank { "SICS" },
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (settings.tagline.isNotBlank()) {
                                        Text(
                                            text = settings.tagline,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (settings.address.isNotBlank()) {
                                        Text(
                                            text = settings.address,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 5. DEVELOPER CARD (Executive Minimal Design)
                item(key = "developer_card_item") {
                    Spacer(Modifier.height(4.dp))
                    DeveloperCard()
                }

                // 6. SIGN OUT
                item(key = "sign_out_item") {
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .pressBounce(0.97f)
                            .testTag("sign_out_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, appColors.danger.copy(alpha = 0.45f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = appColors.danger)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(s.logout, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(12.dp))
                }
            }
        }
    }

    pendingRestore?.let { parsed ->
        val st = parsed.stats
        val exportedDate = if (st.exportedAtMillis > 0L) {
            formatLocalizedDate(st.exportedAtMillis, currentLanguage)
        } else "—"
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = {
                Text(
                    text = if (isEn) "Restore Backup Data?" else "ব্যাকআপ থেকে পুনরুদ্ধার করবেন?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isEn) {
                        "Backup date: $exportedDate\n" +
                            "Members: ${st.memberCount} • Ledger: ${st.transactionCount}\n" +
                            "Polls: ${st.pollCount} • Rules: ${st.ruleCount}\n" +
                            "Contacts: ${st.contactCount} • Payment accounts: ${st.paymentMethodCount}\n\n" +
                            "Existing matching records will be updated and missing ones restored."
                    } else {
                        "ব্যাকআপের তারিখ: $exportedDate\n" +
                            "সদস্য: ${st.memberCount} • হিসাব এন্ট্রি: ${st.transactionCount}\n" +
                            "পোল: ${st.pollCount} • নিয়মাবলি: ${st.ruleCount}\n" +
                            "যোগাযোগ: ${st.contactCount} • পেমেন্ট নম্বর: ${st.paymentMethodCount}\n\n" +
                            "মুছে যাওয়া তথ্য ফিরে আসবে এবং বিদ্যমান একই তথ্য আপডেট হবে।"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingRestore = null
                        onRestoreBackup(parsed)
                    },
                    modifier = Modifier.testTag("confirm_restore_button")
                ) {
                    Text(if (isEn) "Restore Now" else "পুনরুদ্ধার করুন")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) {
                    Text(if (isEn) "Cancel" else "বাতিল")
                }
            }
        )
    }

    pendingProfileCropBitmap?.let { cropSource ->
        val memberId = ownMember?.id.orEmpty()
        ProfileImageCropDialog(
            sourceBitmap = cropSource,
            isEn = isEn,
            outputSizePx = 256,
            maxBytes = 90_000,
            maxBase64Len = 135_000,
            isSaving = isSavingProfilePhoto,
            externalError = profilePhotoError,
            onChangeImage = {
                profilePhotoError = null
                pendingProfileCropBitmap = null
                memberPhotoLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDismiss = {
                if (!isSavingProfilePhoto) {
                    profilePhotoError = null
                    pendingProfileCropBitmap = null
                }
            },
            onCropped = { encoded ->
                if (memberId.isBlank()) {
                    profilePhotoError = if (isEn) "Member profile not found." else "সদস্য প্রোফাইল পাওয়া যায়নি।"
                    return@ProfileImageCropDialog
                }
                isSavingProfilePhoto = true
                profilePhotoError = null
                onUpdateProfilePhoto(
                    memberId,
                    encoded,
                    {
                        isSavingProfilePhoto = false
                        profilePhotoError = null
                        pendingProfileCropBitmap = null
                    },
                    { errMsg ->
                        isSavingProfilePhoto = false
                        profilePhotoError = errMsg
                    }
                )
            }
        )
    }

    pendingLogoCropBitmap?.let { logoSource ->
        ProfileImageCropDialog(
            sourceBitmap = logoSource,
            isEn = isEn,
            outputSizePx = 256,
            maxBytes = 180_000,
            maxBase64Len = 290_000,
            confirmLabel = if (isEn) "Use Logo" else "লোগো ব্যবহার করুন",
            onChangeImage = {
                pendingLogoCropBitmap = null
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDismiss = { pendingLogoCropBitmap = null },
            onCropped = { encoded ->
                pendingLogoBase64 = encoded
                pendingLogoCropBitmap = null
                errorText = null
                onStatusMessage(
                    if (isEn) "Logo cropped. Tap Save to apply."
                    else "লোগো ক্রপ হয়েছে। সংরক্ষণ করতে সেভ চাপুন।"
                )
            }
        )
    }
}

@Composable
private fun SettingsSectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.8.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp)
    )
}

@Composable
private fun SettingsCardGroup(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
    ) {
        Column(modifier = Modifier.fillMaxWidth(), content = content)
    }
}

@Composable
private fun ExpandableSettingsItem(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String,
    content: @Composable () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200, easing = AppMotion.StandardEase),
        label = "settings_chevron_rotation"
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconTint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(rotation)
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(animationSpec = tween(220, easing = AppMotion.EmphasizedDecel)) +
                fadeIn(animationSpec = tween(180)),
            exit = shrinkVertically(animationSpec = tween(180, easing = AppMotion.EmphasizedAccel)) +
                fadeOut(animationSpec = tween(120))
        ) {
            content()
        }
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    badgeCount: Int = 0,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(iconTint.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(18.dp)
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (badgeCount > 0) {
            Surface(
                shape = RoundedCornerShape(50.dp),
                color = MaterialTheme.colorScheme.secondary
            ) {
                Text(
                    text = badgeCount.toString(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondary,
                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                )
            }
        }
        Icon(
            imageVector = Icons.Rounded.ChevronRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp)
        )
    }
}

package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.HowToReg
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BackupPreferences
import com.example.data.BackupStats
import com.example.data.ParsedBackup
import com.example.data.SocietySettings
import com.example.data.SomitiBackupSerializer
import com.example.data.encodeLogoUriToBase64
import com.example.data.formatLocalizedDate
import com.example.ui.components.SocietyLogoAvatar
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import androidx.compose.foundation.Image
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.LockReset
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.input.PasswordVisualTransformation
import com.example.data.Member
import com.example.data.decodeBase64ToBitmap
import com.example.ui.components.DeveloperCard
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.outlined.HowToVote
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material3.ButtonDefaults
import com.example.data.encodeImageUriToBase64
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.LocalAppColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    onUpdateProfilePhoto: (memberId: String, photoBase64: String) -> Unit = { _, _ -> },
    onChangePassword: (current: String, newPass: String, onError: (String) -> Unit, onSuccess: () -> Unit) -> Unit = { _, _, _, _ -> },
    onBuildBackupJson: () -> Pair<String, BackupStats> = { "" to BackupStats(0L, "", 0, 0, 0, 0, 0, 0, false) },
    onRestoreBackup: (ParsedBackup) -> Unit = {},
    onStatusMessage: (String) -> Unit = {},
    onSaveSettings: (name: String, tagline: String, address: String, logoBase64: String?) -> Unit,
    onSignOut: () -> Unit
) {
    val appColors = LocalAppColors.current
    val s = LocalAppStrings.current
    val context = LocalContext.current
    val isEn = currentLanguage == AppLanguage.EN
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember(settings) { mutableStateOf(settings.societyName) }
    var tagline by remember(settings) { mutableStateOf(settings.tagline) }
    var address by remember(settings) { mutableStateOf(settings.address) }
    var pendingLogoBase64 by remember { mutableStateOf<String?>(null) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var lastBackupMillis by remember { mutableLongStateOf(BackupPreferences.getLastBackupMillis(context)) }
    var pendingRestore by remember { mutableStateOf<ParsedBackup?>(null) }
    var backupErrorText by remember { mutableStateOf<String?>(null) }
    var showChangePassword by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            encodeLogoUriToBase64(context, uri)
                .onSuccess { encoded ->
                    pendingLogoBase64 = encoded
                    errorText = null
                }
                .onFailure { err ->
                    errorText = err.localizedMessage ?: "লোগো নির্বাচন করা যায়নি।"
                }
        }
    }

    // Zero-permission Photo Picker for member's OWN profile picture ONLY
    val memberPhotoLauncher = rememberLauncherForActivityResult(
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
            }.onFailure { err ->
                onStatusMessage(err.localizedMessage ?: if (isEn) "Could not select photo." else "ছবি নির্বাচন করা যায়নি।")
            }
        }
    }

    // Zero-permission SAF Backup Export (lets Admin save directly to Google Drive or device storage)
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
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = if (isAdmin) s.settingsTitleAdmin else s.settingsTitleMember,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Language selector available to BOTH Admin and Member
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Language,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = s.languageSectionTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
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
            }

            // Theme selector: Dark (default), Light, System (#16)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DarkMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = s.themeSectionTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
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

            // Quick Shortcuts: Contact, Payment & Poll (#5 exact label "Poll")
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenContact,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.secondary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_contact_shortcut")
                ) {
                    Icon(Icons.Outlined.ContactPhone, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.navContact, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenPayment,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("settings_payment_shortcut")
                ) {
                    Icon(Icons.Outlined.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(s.navPayment, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onOpenPolls,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, appColors.info.copy(alpha = 0.6f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = appColors.info
                    ),
                    modifier = Modifier
                        .weight(0.9f)
                        .height(48.dp)
                        .testTag("settings_poll_shortcut")
                ) {
                    Icon(Icons.Outlined.HowToVote, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Poll", maxLines = 1, style = MaterialTheme.typography.labelMedium)
                }
            }

            if (!isAdmin) {
                Surface(
                    onClick = { showChangePassword = true },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_change_password_button"),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LockReset,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.changePasswordTitle, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Text(
                                if (isEn) "Verify current password to update" else "বর্তমান পাসওয়ার্ড যাচাই করে পরিবর্তন করুন",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Society Rules option visible to BOTH Admin and Member
            Surface(
                onClick = onOpenRules,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("open_rules_button"),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Gavel,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = s.rulesMenuTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = s.rulesMenuSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            if (isAdmin) {
                Surface(
                    onClick = onOpenApprovals,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_approvals_button"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (pendingApprovalCount > 0) MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f)
                    else MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(
                        1.dp,
                        if (pendingApprovalCount > 0) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                        else MaterialTheme.colorScheme.outlineVariant
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.HowToReg,
                            contentDescription = null,
                            tint = if (pendingApprovalCount > 0) MaterialTheme.colorScheme.secondary
                            else MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (currentLanguage == AppLanguage.EN) "Login Approvals & Logs" else "লগইন অনুমোদন ও লগ",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (currentLanguage == AppLanguage.EN) {
                                    "Approve requests, password resets & view audit trail"
                                } else {
                                    "নতুন আবেদন, পাসওয়ার্ড রিসেট ও নিরাপত্তা লগ"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (pendingApprovalCount > 0) {
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = MaterialTheme.colorScheme.secondary
                            ) {
                                Text(
                                    text = pendingApprovalCount.toString(),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Cloud Sync & Backup Protection Card (Admin-only)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudDone,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isEn) "Data Protection & Backup" else "ডেটা সুরক্ষা ও ব্যাকআপ",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isEn) {
                                        "Auto-synced to Cloud + offline cache active"
                                    } else {
                                        "ক্লাউড অটো-সিঙ্ক ও অফলাইন ক্যাশ চালু আছে"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Text(
                            text = if (lastBackupMillis > 0L) {
                                val d = formatLocalizedDate(lastBackupMillis, currentLanguage)
                                if (isEn) "Last backup file: $d" else "সর্বশেষ ব্যাকআপ ফাইল: $d"
                            } else {
                                if (isEn) "Tip: Save a backup copy to Google Drive or device storage."
                                else "পরামর্শ: অতিরিক্ত সুরক্ষার জন্য Google Drive বা ফোনে ব্যাকআপ কপি রাখুন।"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (lastBackupMillis > 0L) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                                Icon(
                                    imageVector = Icons.Outlined.CloudUpload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isEn) "Save Backup" else "ব্যাকআপ সেভ",
                                    maxLines = 1,
                                    fontWeight = FontWeight.SemiBold
                                )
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
                                Icon(
                                    imageVector = Icons.Outlined.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isEn) "Restore" else "পুনরুদ্ধার",
                                    maxLines = 1,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }

            SocietyLogoAvatar(
                logoBase64 = pendingLogoBase64 ?: settings.logoBase64,
                contentDescription = settings.societyName,
                size = 86.dp,
                modifier = if (isAdmin) {
                    Modifier.clickable {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                } else Modifier
            )

            if (isAdmin) {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("pick_logo_button")
                ) {
                    Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (pendingLogoBase64 != null) s.changeLogoBtn else s.pickLogoBtn)
                }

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
                            errorText = if (currentLanguage == AppLanguage.EN) {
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
                        .height(50.dp)
                        .testTag("save_settings_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(s.saveSettingsBtn)
                    }
                }
            } else {
                Text(
                    text = settings.societyName.ifBlank { "SICS" },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                if (settings.tagline.isNotBlank()) {
                    Text(
                        text = settings.tagline,
                        style = MaterialTheme.typography.bodyMedium,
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

            HorizontalDivider()

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val memberBmp = remember(ownMember?.photoBase64) { decodeBase64ToBitmap(ownMember?.photoBase64.orEmpty()) }
                    if (!isAdmin && ownMember != null) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clickable {
                                    memberPhotoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                                .testTag("settings_member_photo_picker")
                        ) {
                            if (memberBmp != null) {
                                Image(
                                    bitmap = memberBmp.asImageBitmap(),
                                    contentDescription = ownMember.fullName,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(50.dp).clip(CircleShape).align(Alignment.Center)
                                )
                            } else {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(50.dp).align(Alignment.Center)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = ownMember.fullName.take(1).ifBlank { "S" },
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                    }
                                }
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp).align(Alignment.BottomEnd)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.CameraAlt,
                                        contentDescription = if (isEn) "Change photo" else "ছবি পরিবর্তন",
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }
                    } else if (memberBmp != null) {
                        Image(
                            bitmap = memberBmp.asImageBitmap(),
                            contentDescription = ownMember?.fullName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(44.dp).clip(CircleShape)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isAdmin) s.loggedInAdmin else s.loggedInMember,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (ownMember != null && ownMember.fullName.isNotBlank()) {
                            Text(
                                text = ownMember.fullName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = userEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!isAdmin && ownMember != null) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (isEn) "Only profile photo can be changed by you." else "শুধু প্রোফাইল ছবি পরিবর্তন করতে পারবেন।",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            // Developer Profile Card (#26)
            DeveloperCard()

            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.2.dp, appColors.danger.copy(alpha = 0.55f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = appColors.danger)
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(s.logout, fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showChangePassword) {
        var currentPw by remember { mutableStateOf("") }
        var newPw by remember { mutableStateOf("") }
        var confirmPw by remember { mutableStateOf("") }
        var pwError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showChangePassword = false },
            title = { Text(s.changePasswordTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        Text(pwError.orEmpty(), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBusy,
                    onClick = {
                        when {
                            currentPw.isBlank() -> pwError = if (isEn) "Enter your current password." else "বর্তমান পাসওয়ার্ড দিন।"
                            newPw.length < 6 -> pwError = if (isEn) "New password must be at least 6 characters." else "নতুন পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।"
                            newPw != confirmPw -> pwError = if (isEn) "New passwords do not match." else "নতুন পাসওয়ার্ড দুটি মেলেনি।"
                            else -> onChangePassword(currentPw, newPw, { pwError = it }) { showChangePassword = false }
                        }
                    },
                    modifier = Modifier.testTag("pw_submit_button")
                ) {
                    Text(s.update)
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePassword = false }) { Text(s.cancel) }
            }
        )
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
                            "পোল: ${st.pollCount} • নিয়মাবলি: ${st.ruleCount}\n" +
                            "যোগাযোগ: ${st.contactCount} • পেমেন্ট নম্বর: ${st.paymentMethodCount}\n\n" +
                            "মুছে যাওয়া তথ্য ফিরে আসবে এবং বিদ্যমান একই তথ্য আপডেট হবে।"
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
}

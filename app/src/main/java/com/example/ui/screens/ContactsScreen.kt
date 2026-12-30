package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContactPhone
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import com.example.R
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SocietyContact
import com.example.data.decodeBase64ToBitmap
import com.example.data.encodeImageUriToBase64
import com.example.data.formatDigits
import com.example.security.ContactNormalizer
import com.example.ui.components.ConfirmDeleteDialog
import com.example.ui.components.ProfileImageCropDialog
import com.example.ui.components.decodeSampledBitmapFromUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.components.EmptyStateView
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.WhatsAppGreenDark
import com.example.ui.theme.WhatsAppGreenLight
import com.example.ui.theme.WhatsAppOnGreenDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ContactsBottomSheet(
    isAdmin: Boolean,
    contacts: List<SocietyContact>,
    isBusy: Boolean,
    onSaveContact: (
        existing: SocietyContact?,
        name: String,
        designation: String,
        phone: String,
        whatsappPhone: String,
        orderIndex: Long,
        photoBase64: String,
        onComplete: () -> Unit
    ) -> Unit,
    onDeleteContact: (String) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(520.dp)
        ) {
            ContactsScreen(
                isAdmin = isAdmin,
                contacts = contacts,
                isBusy = isBusy,
                onSaveContact = onSaveContact,
                onDeleteContact = onDeleteContact
            )
        }
    }
}

@Composable
fun ContactsScreen(
    isAdmin: Boolean,
    contacts: List<SocietyContact>,
    isBusy: Boolean,
    onSaveContact: (
        existing: SocietyContact?,
        name: String,
        designation: String,
        phone: String,
        whatsappPhone: String,
        orderIndex: Long,
        photoBase64: String,
        onComplete: () -> Unit
    ) -> Unit,
    onDeleteContact: (String) -> Unit
) {
    val lang = LocalAppStrings.current.language
    val isEn = lang == AppLanguage.EN
    val context = LocalContext.current

    var showEditor by remember { mutableStateOf(false) }
    var editingContact by remember { mutableStateOf<SocietyContact?>(null) }
    var deletingContact by remember { mutableStateOf<SocietyContact?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            LazyColumn(
                modifier = Modifier
                    .widthIn(max = 760.dp)
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Text(
                            text = if (isEn) "Contact" else "যোগাযোগ",
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isEn) {
                                "${contacts.size} responsible person(s) • Direct Call & WhatsApp"
                            } else {
                                "দায়িত্বশীল ব্যক্তিবর্গ (${formatDigits(contacts.size.toString(), lang)} জন) • কল ও WhatsApp"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (contacts.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Outlined.ContactPhone,
                            title = if (isEn) "No contacts added yet" else "এখনও কোনো যোগাযোগের তথ্য যুক্ত হয়নি",
                            subtitle = if (isAdmin) {
                                if (isEn) "Tap the + button to add committee members' phone numbers."
                                else "নিচের + বোতামে ট্যাপ করে দায়িত্বশীল ব্যক্তিদের নাম, পদবি ও নম্বর যুক্ত করুন।"
                            } else {
                                if (isEn) "Contacts added by the admin will appear here live."
                                else "অ্যাডমিন যোগাযোগের তথ্য যুক্ত করলে এখানে তাৎক্ষণিকভাবে দেখাবে।"
                            }
                        )
                    }
                } else {
                    items(contacts, key = { it.id }) { contact ->
                        ContactCard(
                            contact = contact,
                            isAdmin = isAdmin,
                            isEn = isEn,
                            onCall = { launchDialer(context, contact.phone, isEn) },
                            onWhatsApp = {
                                val waNum = contact.whatsappPhone.ifBlank { contact.phone }
                                launchWhatsApp(context, waNum, isEn)
                            },
                            onEdit = {
                                editingContact = contact
                                showEditor = true
                            },
                            onDelete = { deletingContact = contact }
                        )
                    }
                }
            }
        }

        if (isAdmin) {
            FloatingActionButton(
                onClick = {
                    editingContact = null
                    showEditor = true
                },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(20.dp)
                    .testTag("add_contact_fab")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = if (isEn) "Add Contact" else "যোগাযোগ যুক্ত করুন"
                )
            }
        }
    }

    if (showEditor && isAdmin) {
        ContactEditorSheet(
            existing = editingContact,
            defaultOrder = (contacts.size + 1).toLong(),
            isEn = isEn,
            isBusy = isBusy,
            onDismiss = {
                showEditor = false
                editingContact = null
            },
            onSave = { name, desig, phone, waPhone, order, photoBase64 ->
                onSaveContact(editingContact, name, desig, phone, waPhone, order, photoBase64) {
                    showEditor = false
                    editingContact = null
                }
            }
        )
    }

    deletingContact?.let { target ->
        ConfirmDeleteDialog(
            title = if (isEn) "Delete contact?" else "যোগাযোগ মুছে ফেলবেন?",
            message = if (isEn) "Remove '${target.name}' from the contact list?"
            else "‘${target.name}’-কে যোগাযোগ তালিকা থেকে মুছে ফেলতে চান?",
            onConfirm = {
                deletingContact = null
                onDeleteContact(target.id)
            },
            onDismiss = { deletingContact = null }
        )
    }
}

@Composable
private fun ContactCard(
    contact: SocietyContact,
    isAdmin: Boolean,
    isEn: Boolean,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val initial = contact.name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "C"
    val avatarBitmap = remember(contact.photoBase64) {
        if (contact.photoBase64.isNotBlank()) decodeBase64ToBitmap(contact.photoBase64) else null
    }
    val isDark = LocalIsDarkTheme.current
    val waBg = if (isDark) WhatsAppGreenDark else WhatsAppGreenLight
    val waFg = if (isDark) WhatsAppOnGreenDark else Color.White

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("contact_card_${contact.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.78f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(if (isAdmin) 4.dp else 0.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (avatarBitmap != null) {
                        Image(
                            bitmap = avatarBitmap.asImageBitmap(),
                            contentDescription = contact.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = initial,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = contact.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = contact.designation,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                            )
                        }
                    }
                    Text(
                        text = contact.phone,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Inline Call & WhatsApp compact action icons for non-admin
                if (!isAdmin) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onCall,
                            modifier = Modifier.testTag("call_contact_${contact.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = if (isEn) "Call" else "কল করুন",
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onWhatsApp,
                            modifier = Modifier.testTag("whatsapp_contact_${contact.id}")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF25D366).copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_whatsapp),
                                    contentDescription = "WhatsApp",
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.testTag("edit_contact_${contact.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = if (isEn) "Edit" else "সম্পাদনা",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.testTag("delete_contact_${contact.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = if (isEn) "Delete" else "মুছুন",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }

            if (isAdmin) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onCall,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("call_contact_${contact.id}")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Call,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isEn) "Call" else "কল করুন",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    Surface(
                        onClick = onWhatsApp,
                        shape = RoundedCornerShape(10.dp),
                        color = waBg,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("whatsapp_contact_${contact.id}")
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Image(
                                painter = painterResource(R.drawable.ic_whatsapp),
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "WhatsApp",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = waFg
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ContactEditorSheet(
    existing: SocietyContact?,
    defaultOrder: Long,
    isEn: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        designation: String,
        phone: String,
        whatsappPhone: String,
        orderIndex: Long,
        photoBase64: String
    ) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember(existing) { mutableStateOf(existing?.name.orEmpty()) }
    var designation by remember(existing) { mutableStateOf(existing?.designation.orEmpty()) }
    var phone by remember(existing) { mutableStateOf(existing?.phone.orEmpty()) }
    var whatsappPhone by remember(existing) { mutableStateOf(existing?.whatsappPhone.orEmpty()) }
    var orderText by remember(existing) { mutableStateOf((existing?.orderIndex ?: defaultOrder).toString()) }
    var photoBase64 by remember(existing) { mutableStateOf(existing?.photoBase64.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()
    var pendingCropBitmap by remember { mutableStateOf<Bitmap?>(null) }

    val previewBitmap = remember(photoBase64) {
        if (photoBase64.isNotBlank()) decodeBase64ToBitmap(photoBase64) else null
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val res = withContext(Dispatchers.IO) {
                    decodeSampledBitmapFromUri(context, uri, maxDim = 1280)
                }
                res.onSuccess { bmp ->
                    pendingCropBitmap = bmp
                    errorText = null
                }.onFailure { err ->
                    errorText = err.message ?: if (isEn) "Could not load photo." else "ছবি লোড করা যায়নি।"
                }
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = if (existing == null) {
                    if (isEn) "Add Contact" else "নতুন যোগাযোগ যুক্ত করুন"
                } else {
                    if (isEn) "Edit Contact" else "যোগাযোগ সম্পাদনা"
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Optional contact photo picker row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer)
                        .border(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), CircleShape)
                        .clickable {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                        .testTag("contact_photo_picker"),
                    contentAlignment = Alignment.Center
                ) {
                    if (previewBitmap != null) {
                        Image(
                            bitmap = previewBitmap.asImageBitmap(),
                            contentDescription = if (isEn) "Contact photo" else "যোগাযোগের ছবি",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.CameraAlt,
                            contentDescription = if (isEn) "Add photo" else "ছবি যোগ করুন",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (isEn) "Photo (Optional)" else "ছবি (ঐচ্ছিক)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                photoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.height(48.dp),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp)
                        ) {
                            Text(
                                text = if (photoBase64.isBlank()) {
                                    if (isEn) "Upload Photo" else "ছবি আপলোড"
                                } else {
                                    if (isEn) "Change" else "পরিবর্তন"
                                },
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                        if (photoBase64.isNotBlank()) {
                            TextButton(
                                onClick = { photoBase64 = "" },
                                modifier = Modifier.height(48.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    if (isEn) "Remove" else "মুছুন",
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(80) },
                label = { Text(if (isEn) "Person's Name" else "ব্যক্তির নাম") },
                leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contact_name_input")
            )
            OutlinedTextField(
                value = designation,
                onValueChange = { designation = it.take(60) },
                label = { Text(if (isEn) "Designation / Role" else "সমিতিতে পদবি") },
                placeholder = { Text(if (isEn) "e.g. President, Cashier" else "যেমন: সভাপতি, কোষাধ্যক্ষ") },
                leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contact_designation_input")
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.take(30) },
                label = { Text(if (isEn) "Mobile Number" else "মোবাইল নম্বর") },
                placeholder = { Text("01XXXXXXXXX") },
                leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contact_phone_input")
            )
            OutlinedTextField(
                value = whatsappPhone,
                onValueChange = { whatsappPhone = it.take(30) },
                label = { Text(if (isEn) "WhatsApp Number (optional)" else "WhatsApp নম্বর (ঐচ্ছিক)") },
                placeholder = { Text(if (isEn) "Leave blank to use mobile number" else "ফাঁকা রাখলে মোবাইল নম্বরটিই ব্যবহৃত হবে") },
                leadingIcon = {
                    Image(
                        painter = painterResource(R.drawable.ic_whatsapp),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = orderText,
                onValueChange = { s -> orderText = s.filter { it.isDigit() }.take(4) },
                label = { Text(if (isEn) "Display Order" else "ক্রম নম্বর") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                ) {
                    Text(if (isEn) "Cancel" else "বাতিল")
                }
                Button(
                    onClick = {
                        when {
                            name.trim().length < 2 -> errorText = if (isEn) "Enter full name." else "ব্যক্তির নাম লিখুন।"
                            designation.trim().isEmpty() -> errorText = if (isEn) "Enter designation." else "পদবি লিখুন।"
                            phone.trim().length < 6 -> errorText = if (isEn) "Enter a valid mobile number." else "সঠিক মোবাইল নম্বর দিন।"
                            else -> {
                                errorText = null
                                onSave(
                                    name.trim(),
                                    designation.trim(),
                                    phone.trim(),
                                    whatsappPhone.trim(),
                                    orderText.toLongOrNull() ?: defaultOrder,
                                    photoBase64
                                )
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("save_contact_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Text(if (existing == null) (if (isEn) "Add" else "যুক্ত করুন") else (if (isEn) "Update" else "আপডেট"))
                    }
                }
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
            confirmLabel = if (isEn) "Use Photo" else "ছবি যুক্ত করুন",
            onChangeImage = {
                pendingCropBitmap = null
                photoPicker.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onDismiss = { pendingCropBitmap = null },
            onCropped = { encoded ->
                photoBase64 = encoded
                pendingCropBitmap = null
                errorText = null
            }
        )
    }
}

private fun launchDialer(context: Context, rawPhone: String, isEn: Boolean) {
    val sanitized = rawPhone.replace(Regex("[^+0-9]"), "")
    if (sanitized.isBlank()) return
    try {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized"))
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(
            context,
            if (isEn) "No phone app found." else "ফোন অ্যাপ পাওয়া যায়নি।",
            Toast.LENGTH_SHORT
        ).show()
    }
}

private fun launchWhatsApp(context: Context, rawPhone: String, isEn: Boolean) {
    val normalized = ContactNormalizer.normalizePhoneKey(rawPhone)
    val waNumber = when {
        normalized.startsWith("01") && normalized.length == 11 -> "88$normalized"
        normalized.isNotEmpty() -> normalized
        else -> rawPhone.replace(Regex("[^0-9]"), "")
    }
    if (waNumber.isBlank()) return
    try {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$waNumber"))
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(
            context,
            if (isEn) "WhatsApp or browser not available." else "WhatsApp বা ব্রাউজার পাওয়া যায়নি।",
            Toast.LENGTH_SHORT
        ).show()
    }
}

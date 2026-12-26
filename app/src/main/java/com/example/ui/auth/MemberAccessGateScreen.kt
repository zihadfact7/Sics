package com.example.ui.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.outlined.Badge
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Send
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
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.LoginRequest
import com.example.data.SocietySettings
import com.example.security.ContactNormalizer
import com.example.ui.components.SocietyLogoAvatar
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.theme.ExpenseContainer
import com.example.ui.theme.ExpenseCrimson
import com.example.ui.theme.GoldSecondary
import com.example.ui.theme.JadeTertiary
import com.example.ui.theme.JadeTertiaryContainer

/**
 * 1. Request Access Screen (also displays Rejected notice with resubmit option).
 * Layered on top of verified Google Sign-In so every request is anti-impersonation protected.
 */
@Composable
fun MemberAccessRequestScreen(
    settings: SocietySettings,
    googleEmail: String,
    displayName: String,
    rejectedRequest: LoginRequest?,
    isBusy: Boolean,
    onToggleLanguage: () -> Unit,
    onSubmit: (
        isResubmit: Boolean,
        memberName: String,
        memberCode: String,
        emailInput: String,
        phoneInput: String,
        password: String,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) -> Unit,
    onSignOut: () -> Unit
) {
    val lang = LocalAppStrings.current.language
    val isEn = lang == AppLanguage.EN

    var showForm by remember(rejectedRequest) { mutableStateOf(rejectedRequest == null) }
    var memberName by remember(rejectedRequest, displayName) {
        mutableStateOf(rejectedRequest?.memberName?.ifBlank { displayName } ?: displayName)
    }
    var memberCode by remember(rejectedRequest) {
        mutableStateOf(rejectedRequest?.memberCode.orEmpty())
    }
    var emailInput by remember(rejectedRequest, googleEmail) {
        mutableStateOf(rejectedRequest?.email?.ifBlank { googleEmail } ?: googleEmail)
    }
    var phoneInput by remember(rejectedRequest) {
        mutableStateOf(rejectedRequest?.phone.orEmpty())
    }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val passwordsMismatch = confirmPassword.isNotEmpty() && password != confirmPassword

    AuthGateScaffold(
        settings = settings,
        isEn = isEn,
        onToggleLanguage = onToggleLanguage
    ) {
        // Verified Google badge
        VerifiedGooglePill(googleEmail = googleEmail, isEn = isEn)

        if (rejectedRequest != null && !showForm) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = ExpenseContainer.copy(alpha = 0.65f),
                border = BorderStroke(1.dp, ExpenseCrimson.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(ExpenseCrimson.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Block,
                            contentDescription = null,
                            tint = ExpenseCrimson,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Text(
                        text = if (isEn) "Access Request Rejected" else "লগইন আবেদন বাতিল হয়েছে",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = ExpenseCrimson,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (rejectedRequest.rejectReason.isNotBlank()) {
                            if (isEn) "Reason: ${rejectedRequest.rejectReason}"
                            else "কারণ: ${rejectedRequest.rejectReason}"
                        } else {
                            if (isEn) "The admin did not approve this request. You may update your details and resubmit."
                            else "অ্যাডমিন এই আবেদনটি অনুমোদন করেননি। তথ্য ঠিক করে পুনরায় আবেদন করতে পারেন।"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = { showForm = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("resubmit_request_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(if (isEn) "Update & Resubmit" else "তথ্য সংশোধন করে পুনরায় আবেদন")
                    }
                }
            }
        } else {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (rejectedRequest != null) {
                            if (isEn) "Resubmit Login Request" else "পুনরায় লগইন আবেদন"
                        } else {
                            if (isEn) "Member Access Request" else "সদস্য প্রবেশের আবেদন"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isEn) {
                            "Provide your registered Gmail or Mobile Number and set a secure password. Access opens only after Admin approval."
                        } else {
                            "আপনার প্রোফাইলে সংযুক্ত Gmail অথবা মোবাইল নম্বর এবং একটি নতুন পাসওয়ার্ড দিন। অ্যাডমিন অনুমোদন করলেই অ্যাপে প্রবেশ করতে পারবেন।"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = memberName,
                        onValueChange = { memberName = it.take(80) },
                        label = { Text(if (isEn) "Full Name" else "পুরো নাম") },
                        leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("request_name_input")
                    )

                    OutlinedTextField(
                        value = memberCode,
                        onValueChange = { memberCode = it.take(30) },
                        label = { Text(if (isEn) "Member ID (optional)" else "সদস্য কোড / আইডি (ঐচ্ছিক)") },
                        placeholder = { Text("SM-001") },
                        leadingIcon = { Icon(Icons.Outlined.Badge, contentDescription = null) },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("request_code_input")
                    )

                    OutlinedTextField(
                        value = emailInput,
                        onValueChange = { emailInput = it.trim().take(128) },
                        label = { Text(if (isEn) "Gmail Address" else "Gmail ঠিকানা") },
                        placeholder = { Text("example@gmail.com") },
                        leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("request_email_input")
                    )

                    OutlinedTextField(
                        value = phoneInput,
                        onValueChange = { phoneInput = it.take(30) },
                        label = { Text(if (isEn) "Mobile Number" else "মোবাইল নম্বর") },
                        placeholder = { Text("01XXXXXXXXX") },
                        leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        supportingText = {
                            Text(
                                if (isEn) "At least one of Gmail or Mobile Number is required."
                                else "Gmail অথবা মোবাইল নম্বর — অন্তত একটি অবশ্যই দিন।"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("request_phone_input")
                    )

                    HorizontalDivider()

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it.take(128) },
                        label = { Text(if (isEn) "New Password" else "নতুন পাসওয়ার্ড (New Password)") },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showPassword) "Hide password" else "Show password"
                                )
                            }
                        },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        supportingText = {
                            Text(
                                if (isEn) "Minimum 8 characters (stored securely hashed)."
                                else "কমপক্ষে ৮ অক্ষর (নিরাপদভাবে এনক্রিপ্টেড/হ্যাশ করে সংরক্ষিত হবে)।"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("request_password_input")
                    )

                    OutlinedTextField(
                        value = confirmPassword,
                        onValueChange = { confirmPassword = it.take(128) },
                        label = { Text(if (isEn) "Confirm Password" else "পাসওয়ার্ড নিশ্চিত করুন (Confirm Password)") },
                        leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                                Icon(
                                    imageVector = if (showConfirmPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                    contentDescription = if (showConfirmPassword) "Hide password" else "Show password"
                                )
                            }
                        },
                        isError = passwordsMismatch,
                        visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                        singleLine = true,
                        supportingText = if (passwordsMismatch) {
                            {
                                Text(
                                    if (isEn) "Passwords do not match." else "দুটি পাসওয়ার্ড একরকম হয়নি।"
                                )
                            }
                        } else null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("request_confirm_password_input")
                    )

                    if (errorText != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorText.orEmpty(),
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    Button(
                        onClick = {
                            val cleanName = memberName.trim()
                            val cleanEmail = ContactNormalizer.normalizeEmail(emailInput)
                            val cleanPhoneKey = ContactNormalizer.normalizePhoneKey(phoneInput)
                            errorText = when {
                                cleanName.length < 2 -> if (isEn) "Enter your full name." else "আপনার পুরো নাম লিখুন।"
                                cleanEmail.isEmpty() && cleanPhoneKey.isEmpty() ->
                                    if (isEn) "Enter at least a Gmail address or a Mobile number."
                                    else "Gmail অথবা মোবাইল নম্বর — অন্তত একটি অবশ্যই দিন।"
                                cleanEmail.isNotEmpty() && !ContactNormalizer.isValidEmail(cleanEmail) ->
                                    if (isEn) "Enter a valid Gmail address." else "সঠিক Gmail ঠিকানা দিন।"
                                cleanPhoneKey.isNotEmpty() && !ContactNormalizer.isValidPhoneKey(cleanPhoneKey) ->
                                    if (isEn) "Enter a valid mobile number (10–15 digits)."
                                    else "সঠিক মোবাইল নম্বর দিন (১০–১৫ ডিজিট)।"
                                password.length < 8 ->
                                    if (isEn) "Password must be at least 8 characters."
                                    else "পাসওয়ার্ড কমপক্ষে ৮ অক্ষরের হতে হবে।"
                                password != confirmPassword ->
                                    if (isEn) "Password and Confirm Password must match."
                                    else "New Password ও Confirm Password অবশ্যই মিলতে হবে।"
                                else -> null
                            }
                            if (errorText == null) {
                                onSubmit(
                                    rejectedRequest != null,
                                    cleanName,
                                    memberCode.trim(),
                                    cleanEmail,
                                    phoneInput.trim(),
                                    password,
                                    { msg -> errorText = msg },
                                    {
                                        password = ""
                                        confirmPassword = ""
                                    }
                                )
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("submit_login_request_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        } else {
                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = if (isEn) "Submit for Admin Approval" else "অনুমোদনের জন্য আবেদন পাঠান",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        SignOutOutlineButton(isEn = isEn, onClick = onSignOut)
    }
}

/**
 * 2. Waiting for Admin Approval Screen (auto-advances live once Admin approves).
 */
@Composable
fun WaitingForApprovalScreen(
    settings: SocietySettings,
    request: LoginRequest,
    isRefreshing: Boolean,
    onToggleLanguage: () -> Unit,
    onRefreshClick: () -> Unit,
    onSignOut: () -> Unit
) {
    val lang = LocalAppStrings.current.language
    val isEn = lang == AppLanguage.EN

    AuthGateScaffold(
        settings = settings,
        isEn = isEn,
        onToggleLanguage = onToggleLanguage
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, GoldSecondary.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.HourglassTop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Text(
                    text = if (isEn) "Waiting for Admin Approval" else "অ্যাডমিনের অনুমোদনের অপেক্ষায়",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (isEn) {
                        "Your login request has been sent to the Admin. Once approved, this screen will unlock automatically."
                    } else {
                        "আপনার লগইন আবেদন অ্যাডমিনের কাছে পাঠানো হয়েছে। অ্যাডমিন অনুমোদন করলেই স্বয়ংক্রিয়ভাবে পরবর্তী ধাপে চলে যাবেন।"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        DetailPair(if (isEn) "Name" else "নাম", request.memberName)
                        if (request.memberCode.isNotBlank()) {
                            DetailPair(if (isEn) "Member ID" else "সদস্য কোড", request.memberCode)
                        }
                        if (request.email.isNotBlank()) {
                            DetailPair("Gmail", request.email)
                        }
                        if (request.phone.isNotBlank()) {
                            DetailPair(if (isEn) "Mobile" else "মোবাইল", request.phone)
                        }
                        if (request.googleEmail.isNotBlank()) {
                            DetailPair(if (isEn) "Verified Google" else "যাচাইকৃত Google", request.googleEmail)
                        }
                    }
                }

                Button(
                    onClick = onRefreshClick,
                    enabled = !isRefreshing,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("refresh_approval_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (isEn) "Check Status" else "অবস্থা যাচাই করুন")
                }
            }
        }

        SignOutOutlineButton(isEn = isEn, onClick = onSignOut)
    }
}

/**
 * 3. Member Password Unlock Screen (shown to approved members on each new app session).
 * Includes Forgot Password -> Admin-approved reset request bottom sheet.
 */
@Composable
fun MemberPasswordUnlockScreen(
    settings: SocietySettings,
    request: LoginRequest,
    isBusy: Boolean,
    onToggleLanguage: () -> Unit,
    onUnlock: (
        identifier: String,
        password: String,
        onError: (String) -> Unit
    ) -> Unit,
    onRequestReset: (
        identifier: String,
        newPassword: String,
        onError: (String) -> Unit,
        onSuccess: () -> Unit
    ) -> Unit,
    onSignOut: () -> Unit
) {
    val lang = LocalAppStrings.current.language
    val isEn = lang == AppLanguage.EN

    var identifier by remember(request) {
        mutableStateOf(request.email.ifBlank { request.phone })
    }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var showForgotSheet by remember { mutableStateOf(false) }
    var resetSuccessMsg by remember { mutableStateOf<String?>(null) }

    AuthGateScaffold(
        settings = settings,
        isEn = isEn,
        onToggleLanguage = onToggleLanguage
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLowest,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(JadeTertiaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = JadeTertiary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (isEn) "Welcome, ${request.memberName}" else "স্বাগতম, ${request.memberName}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isEn) "Approved Member • Unlock with Password" else "অনুমোদিত সদস্য • পাসওয়ার্ড দিয়ে প্রবেশ করুন",
                            style = MaterialTheme.typography.bodySmall,
                            color = JadeTertiary
                        )
                    }
                }

                if (request.hasPendingReset || resetSuccessMsg != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = resetSuccessMsg ?: if (isEn) {
                                "Your password reset request is waiting for Admin approval. You can still unlock with your previous password."
                            } else {
                                "আপনার পাসওয়ার্ড রিসেটের আবেদন অ্যাডমিনের অনুমোদনের অপেক্ষায় আছে। চাইলে আগের পাসওয়ার্ড দিয়েও প্রবেশ করতে পারেন।"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = identifier,
                    onValueChange = { identifier = it.trim().take(128) },
                    label = { Text(if (isEn) "Gmail or Mobile Number" else "Gmail অথবা মোবাইল নম্বর") },
                    leadingIcon = { Icon(Icons.Outlined.Email, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unlock_identifier_input")
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it.take(128) },
                    label = { Text(if (isEn) "Password" else "পাসওয়ার্ড") },
                    leadingIcon = { Icon(Icons.Outlined.Lock, contentDescription = null) },
                    trailingIcon = {
                        IconButton(onClick = { showPassword = !showPassword }) {
                            Icon(
                                imageVector = if (showPassword) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                                contentDescription = if (showPassword) "Hide password" else "Show password"
                            )
                        }
                    },
                    visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("unlock_password_input")
                )

                if (errorText != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorText.orEmpty(),
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Button(
                    onClick = {
                        when {
                            identifier.isBlank() -> errorText = if (isEn) "Enter Gmail or Mobile Number." else "Gmail বা মোবাইল নম্বর দিন।"
                            password.isBlank() -> errorText = if (isEn) "Enter your password." else "আপনার পাসওয়ার্ড দিন।"
                            else -> {
                                errorText = null
                                onUnlock(identifier, password) { msg -> errorText = msg }
                            }
                        }
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("unlock_submit_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    } else {
                        Icon(Icons.Rounded.LockOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(if (isEn) "Login" else "প্রবেশ করুন", fontWeight = FontWeight.SemiBold)
                }

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    TextButton(
                        onClick = { showForgotSheet = true },
                        modifier = Modifier.testTag("forgot_password_button")
                    ) {
                        Text(if (isEn) "Forgot Password?" else "পাসওয়ার্ড ভুলে গেছেন?")
                    }
                }
            }
        }

        SignOutOutlineButton(isEn = isEn, onClick = onSignOut)
    }

    if (showForgotSheet) {
        ForgotPasswordSheet(
            defaultIdentifier = identifier,
            isEn = isEn,
            isBusy = isBusy,
            onDismiss = { showForgotSheet = false },
            onSubmit = { id, newPass, onErr ->
                onRequestReset(id, newPass, onErr) {
                    showForgotSheet = false
                    resetSuccessMsg = if (isEn) {
                        "Password reset request sent. Waiting for Admin approval."
                    } else {
                        "পাসওয়ার্ড রিসেটের আবেদন পাঠানো হয়েছে। অ্যাডমিন অনুমোদন করলে নতুন পাসওয়ার্ড চালু হবে।"
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ForgotPasswordSheet(
    defaultIdentifier: String,
    isEn: Boolean,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (identifier: String, newPassword: String, onError: (String) -> Unit) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var identifier by remember { mutableStateOf(defaultIdentifier) }
    var newPassword by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var showPass by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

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
                text = if (isEn) "Request Password Reset" else "পাসওয়ার্ড রিসেটের আবেদন",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (isEn) {
                    "For security, your new password becomes active only after Admin approval."
                } else {
                    "নিরাপত্তার জন্য অ্যাডমিন অনুমোদন করার পরই নতুন পাসওয়ার্ড কার্যকর হবে।"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = identifier,
                onValueChange = { identifier = it.trim().take(128) },
                label = { Text(if (isEn) "Registered Gmail or Mobile" else "সংযুক্ত Gmail বা মোবাইল নম্বর") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = newPassword,
                onValueChange = { newPassword = it.take(128) },
                label = { Text(if (isEn) "New Password (min 8 chars)" else "নতুন পাসওয়ার্ড (কমপক্ষে ৮ অক্ষর)") },
                trailingIcon = {
                    IconButton(onClick = { showPass = !showPass }) {
                        Icon(
                            if (showPass) Icons.Outlined.VisibilityOff else Icons.Outlined.Visibility,
                            contentDescription = "Toggle password"
                        )
                    }
                },
                visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = confirmPassword,
                onValueChange = { confirmPassword = it.take(128) },
                label = { Text(if (isEn) "Confirm New Password" else "নতুন পাসওয়ার্ড নিশ্চিত করুন") },
                visualTransformation = if (showPass) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                isError = confirmPassword.isNotEmpty() && newPassword != confirmPassword,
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
                    when {
                        identifier.isBlank() -> errorText = if (isEn) "Enter Gmail or Mobile." else "Gmail বা মোবাইল দিন।"
                        newPassword.length < 8 -> errorText = if (isEn) "Minimum 8 characters." else "কমপক্ষে ৮ অক্ষর দিন।"
                        newPassword != confirmPassword -> errorText = if (isEn) "Passwords do not match." else "দুটি পাসওয়ার্ড মেলেনি।"
                        else -> {
                            errorText = null
                            onSubmit(identifier, newPassword) { msg -> errorText = msg }
                        }
                    }
                },
                enabled = !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("submit_reset_request_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(if (isEn) "Send Reset Request" else "রিসেট আবেদন পাঠান")
                }
            }
        }
    }
}

@Composable
private fun AuthGateScaffold(
    settings: SocietySettings,
    isEn: Boolean,
    onToggleLanguage: () -> Unit,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 540.dp)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SocietyLogoAvatar(
                            logoBase64 = settings.logoBase64,
                            contentDescription = settings.societyName,
                            size = 42.dp
                        )
                        Column {
                            Text(
                                text = settings.societyName.ifBlank { "SICS" },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isEn) "Member Security Gate" else "সদস্য নিরাপত্তা যাচাই",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Surface(
                        onClick = onToggleLanguage,
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = if (isEn) "বাংলা" else "EN",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                content()
            }
        }
    }
}

@Composable
private fun VerifiedGooglePill(googleEmail: String, isEn: Boolean) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = JadeTertiaryContainer.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, JadeTertiary.copy(alpha = 0.3f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.VerifiedUser,
                contentDescription = null,
                tint = JadeTertiary,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isEn) "Verified Google Account" else "যাচাইকৃত Google অ্যাকাউন্ট",
                    style = MaterialTheme.typography.labelSmall,
                    color = JadeTertiary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = googleEmail.ifBlank { if (isEn) "Signed in" else "সাইন-ইন করা হয়েছে" },
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun DetailPair(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun SignOutOutlineButton(isEn: Boolean, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .testTag("gate_sign_out_button"),
        shape = RoundedCornerShape(14.dp)
    ) {
        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(if (isEn) "Sign out / Switch Account" else "লগআউট / অন্য অ্যাকাউন্ট")
    }
}

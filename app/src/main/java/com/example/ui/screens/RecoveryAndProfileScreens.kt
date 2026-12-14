package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.BrightnessAuto
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AccountType
import com.example.data.AppLanguage
import com.example.data.AppThemeMode
import com.example.data.FormatUtils
import com.example.data.LocalAppLanguage
import com.example.data.PinSecurity
import com.example.data.RecoveryRequest
import com.example.data.RecoveryRequestType
import com.example.data.RecoveryStatus
import com.example.data.SupportConfig
import com.example.data.TransactionEntry
import com.example.data.TransactionType
import com.example.data.UserProfile
import com.example.data.tr
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen

@Composable
fun RecoveryScreen(
    profile: UserProfile,
    supportConfig: SupportConfig,
    trashedTransactions: List<TransactionEntry>,
    myRecoveryRequests: List<RecoveryRequest>,
    isBusy: Boolean,
    onRestoreTransaction: (String) -> Unit,
    onPermanentDelete: (String) -> Unit,
    onSubmitRecovery: (
        userName: String,
        mobile: String,
        type: RecoveryRequestType,
        message: String,
        onDone: (Boolean, String) -> Unit
    ) -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    var showRequestDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Admin Helpline Card
            item(key = "admin_helpline_card") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.SupportAgent,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = tr("অ্যাডমিন সহায়তা ও রিকভারি", "Admin Support & Recovery"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = supportConfig.adminName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = supportConfig.recoveryMessage,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr("অ্যাডমিন মোবাইল নাম্বার", "Admin Phone Number"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (supportConfig.adminPhone.isNotBlank()) {
                                            FormatUtils.formatDigits(supportConfig.adminPhone, lang)
                                        } else {
                                            tr(
                                                "অ্যাডমিন প্যানেল থেকে নাম্বার সেট করুন",
                                                "Set phone number from Admin Panel"
                                            )
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }

                                if (supportConfig.adminPhone.isNotBlank()) {
                                    Button(
                                        onClick = {
                                            val dial = Intent(
                                                Intent.ACTION_DIAL,
                                                Uri.parse("tel:${supportConfig.adminPhone}")
                                            )
                                            context.startActivity(dial)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.testTag("recovery_call_admin_button")
                                    ) {
                                        Icon(
                                            Icons.Filled.Call,
                                            contentDescription = stringResource(R.string.cd_call_admin),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(tr("কল করুন", "Call"))
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = { showRequestDialog = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("open_recovery_request_button")
                        ) {
                            Text(
                                tr(
                                    "অ্যাডমিনকে রিকভারি / পিন রিসেট অনুরোধ পাঠান",
                                    "Send Recovery / PIN Reset Request to Admin"
                                )
                            )
                        }
                    }
                }
            }

            // Soft-Deleted Recovery Bin
            item(key = "trash_header") {
                val countText = FormatUtils.formatDigits(trashedTransactions.size.toString(), lang)
                Text(
                    text = tr(
                        "মুছে ফেলা হিসাব / রিকভারি বিন (${countText}টি)",
                        "Deleted Entries / Recovery Bin ($countText)"
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (trashedTransactions.isEmpty()) {
                item(key = "trash_empty") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr(
                                "কোনো হিসাব মুছে ফেলা হয়নি। কোনো হিসাব ভুলে ডিলিট হলে সেটি এখানে জমা থাকবে এবং এক ক্লিকেই ফেরত আনা যাবে।",
                                "No deleted entries. Accidentally deleted items stay here so you can restore them in one tap."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(trashedTransactions, key = { "trash_${it.id}" }) { tx ->
                    val isExp = tx.parsedType() == TransactionType.EXPENSE
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${tx.parsedCategory().label(lang)} • ${FormatUtils.formatTaka(tx.amount, language = lang)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isExp) ExpenseRed else IncomeGreen
                                )
                                if (tx.note.isNotBlank()) {
                                    Text(
                                        text = tx.note,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = FormatUtils.formatShortDate(tx.entryDateMillis, lang),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            IconButton(
                                onClick = { onRestoreTransaction(tx.id) },
                                modifier = Modifier.testTag("restore_tx_${tx.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.RestoreFromTrash,
                                    contentDescription = stringResource(R.string.cd_restore_entry),
                                    tint = IncomeGreen
                                )
                            }
                            IconButton(
                                onClick = { onPermanentDelete(tx.id) },
                                modifier = Modifier.testTag("purge_tx_${tx.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.DeleteForever,
                                    contentDescription = stringResource(R.string.cd_delete_entry),
                                    tint = ExpenseRed
                                )
                            }
                        }
                    }
                }
            }

            // My Submitted Requests
            if (myRecoveryRequests.isNotEmpty()) {
                item(key = "my_requests_header") {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = tr("আমার পাঠানো রিকভারি অনুরোধ", "My Recovery Requests"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(myRecoveryRequests, key = { "myreq_${it.id}" }) { req ->
                    RecoveryRequestCard(request = req)
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showRequestDialog) {
        SubmitRecoveryDialog(
            profile = profile,
            isBusy = isBusy,
            onSubmit = { type, msg, onDone ->
                onSubmitRecovery(profile.fullName, profile.mobileNumber, type, msg, onDone)
            },
            onDismiss = { showRequestDialog = false }
        )
    }
}

@Composable
private fun RecoveryRequestCard(request: RecoveryRequest) {
    val lang = LocalAppLanguage.current
    val status = request.parsedStatus()
    val statusBg = when (status) {
        RecoveryStatus.PENDING -> MaterialTheme.colorScheme.secondaryContainer
        RecoveryStatus.RESOLVED -> IncomeGreen.copy(alpha = 0.16f)
        RecoveryStatus.REJECTED -> ExpenseRed.copy(alpha = 0.16f)
    }
    val statusFg = when (status) {
        RecoveryStatus.PENDING -> MaterialTheme.colorScheme.onSecondaryContainer
        RecoveryStatus.RESOLVED -> IncomeGreen
        RecoveryStatus.REJECTED -> ExpenseRed
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = request.parsedType().label(lang),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Surface(shape = RoundedCornerShape(8.dp), color = statusBg) {
                    Text(
                        text = status.label(lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = statusFg,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
            Text(
                text = request.message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (request.adminNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = tr(
                            "অ্যাডমিন নোট: ${request.adminNote}",
                            "Admin note: ${request.adminNote}"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SubmitRecoveryDialog(
    profile: UserProfile,
    isBusy: Boolean,
    onSubmit: (RecoveryRequestType, String, (Boolean, String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var selectedType by remember { mutableStateOf(RecoveryRequestType.DATA_RECOVERY) }
    var message by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("রিকভারি অনুরোধ পাঠান", "Send Recovery Request"), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = tr(
                        "মোবাইল: ${FormatUtils.formatDigits(profile.mobileNumber, lang)}",
                        "Mobile: ${FormatUtils.formatDigits(profile.mobileNumber, lang)}"
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                RecoveryRequestType.entries.forEach { reqType ->
                    FilterChip(
                        selected = selectedType == reqType,
                        onClick = { selectedType = reqType },
                        label = { Text(reqType.label(lang)) }
                    )
                }
                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it.take(300) },
                    label = { Text(tr("বিস্তারিত লিখুন", "Write details")) },
                    placeholder = {
                        Text(
                            tr(
                                "কী সমস্যা হয়েছে বা কোন হিসাব রিকভারি দরকার...",
                                "Describe the issue or which entries need recovery..."
                            )
                        )
                    },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                if (feedback != null) {
                    Text(
                        text = feedback ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (message.trim().isEmpty()) {
                        feedback = lang.pick("দয়া করে বিবরণ লিখুন।", "Please enter details.")
                    } else {
                        onSubmit(selectedType, message) { ok, msg ->
                            feedback = msg
                            if (ok) onDismiss()
                        }
                    }
                },
                enabled = !isBusy
            ) {
                Text(tr("পাঠান", "Send"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("বাতিল", "Cancel")) }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileAndAdminScreen(
    profile: UserProfile,
    userEmail: String?,
    isVerifiedAdmin: Boolean,
    supportConfig: SupportConfig,
    adminRecoveryRequests: List<RecoveryRequest>,
    isBusy: Boolean,
    currentLanguage: AppLanguage,
    currentThemeMode: AppThemeMode,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onUpdateProfile: (String, String, AccountType, Double) -> Unit,
    onChangePin: (currentPin: String, newPin: String, onResult: (Boolean, String) -> Unit) -> Unit,
    onSaveAdminConfig: (adminName: String, adminPhone: String, recoveryMessage: String) -> Unit,
    onResolveRequest: (RecoveryRequest, RecoveryStatus, String, Boolean) -> Unit,
    onLockApp: () -> Unit,
    onSignOut: () -> Unit
) {
    val lang = LocalAppLanguage.current

    var fullName by remember(profile.fullName) { mutableStateOf(profile.fullName) }
    var mobileNumber by remember(profile.mobileNumber) { mutableStateOf(profile.mobileNumber) }
    var accountType by remember(profile.accountType) { mutableStateOf(profile.parsedAccountType()) }
    var budgetText by remember(profile.monthlyBudget) {
        mutableStateOf(
            if (profile.monthlyBudget > 0.0) profile.monthlyBudget.toLong().toString() else ""
        )
    }

    var adminName by remember(supportConfig.adminName) { mutableStateOf(supportConfig.adminName) }
    var adminPhone by remember(supportConfig.adminPhone) { mutableStateOf(supportConfig.adminPhone) }
    var adminMsg by remember(supportConfig.recoveryMessage) { mutableStateOf(supportConfig.recoveryMessage) }

    var showChangePinDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // User Header Summary
            item(key = "profile_header") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = profile.fullName,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    "মোবাইল: ${FormatUtils.formatDigits(profile.mobileNumber, lang)}",
                                    "Mobile: ${FormatUtils.formatDigits(profile.mobileNumber, lang)}"
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Medium
                            )
                            if (!userEmail.isNullOrBlank()) {
                                Text(
                                    text = userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            // Language (Bangla / English) & Theme (Light / Dark / System) Card
            item(key = "language_and_theme_card") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Translate,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr("ভাষা ও থিম (ডে / নাইট মোড)", "Language & Theme (Day / Night)"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = tr(
                                    "অ্যাপের ভাষা (বাংলা বা ইংলিশে লিখুন ও দেখুন)",
                                    "App Language (Read & write in Bangla or English)"
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                FilterChip(
                                    selected = currentLanguage == AppLanguage.BN,
                                    onClick = { onSelectLanguage(AppLanguage.BN) },
                                    label = { Text("বাংলা (Bangla)") },
                                    modifier = Modifier.testTag("pref_lang_bn")
                                )
                                FilterChip(
                                    selected = currentLanguage == AppLanguage.EN,
                                    onClick = { onSelectLanguage(AppLanguage.EN) },
                                    label = { Text("English") },
                                    modifier = Modifier.testTag("pref_lang_en")
                                )
                            }
                        }

                        HorizontalDivider()

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = tr("থিম / ডিসপ্লে মোড", "Theme / Display Mode"),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilterChip(
                                    selected = currentThemeMode == AppThemeMode.LIGHT,
                                    onClick = { onSelectThemeMode(AppThemeMode.LIGHT) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.LightMode,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    label = { Text(AppThemeMode.LIGHT.label(lang)) },
                                    modifier = Modifier.testTag("pref_theme_light")
                                )
                                FilterChip(
                                    selected = currentThemeMode == AppThemeMode.DARK,
                                    onClick = { onSelectThemeMode(AppThemeMode.DARK) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.DarkMode,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    label = { Text(AppThemeMode.DARK.label(lang)) },
                                    modifier = Modifier.testTag("pref_theme_dark")
                                )
                                FilterChip(
                                    selected = currentThemeMode == AppThemeMode.SYSTEM,
                                    onClick = { onSelectThemeMode(AppThemeMode.SYSTEM) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Filled.BrightnessAuto,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    label = { Text(AppThemeMode.SYSTEM.label(lang)) },
                                    modifier = Modifier.testTag("pref_theme_system")
                                )
                            }
                        }
                    }
                }
            }

            // Editable Profile & Occupation Mode Card
            item(key = "profile_edit_card") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = tr("অ্যাকাউন্ট ও পেশার তথ্য", "Account & Profession"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )

                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it.take(80) },
                            label = { Text(tr("নাম", "Name")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = mobileNumber,
                            onValueChange = {
                                mobileNumber = PinSecurity.normalizeDigits(it).filter { c -> c.isDigit() || c == '+' }.take(15)
                            },
                            label = { Text(tr("মোবাইল নাম্বার", "Mobile Number")) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = tr("হিসাবের ধরন পরিবর্তন করুন", "Change Account Type"),
                            style = MaterialTheme.typography.labelLarge
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            AccountType.entries.forEach { type ->
                                FilterChip(
                                    selected = accountType == type,
                                    onClick = { accountType = type },
                                    label = { Text(type.label(lang)) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = budgetText,
                            onValueChange = {
                                budgetText = PinSecurity.normalizeDigits(it).filter { c -> c.isDigit() }.take(9)
                            },
                            label = {
                                Text(
                                    when (accountType) {
                                        AccountType.JOB -> tr(
                                            "মাসিক বেতন / লক্ষ্য (টাকা)",
                                            "Monthly Salary / Target (BDT)"
                                        )
                                        AccountType.BUSINESS -> tr(
                                            "মাসিক সংসার বাজেট (টাকা)",
                                            "Monthly Household Budget (BDT)"
                                        )
                                        AccountType.GENERAL -> tr(
                                            "মাসিক বাজেট (টাকা)",
                                            "Monthly Budget (BDT)"
                                        )
                                    }
                                )
                            },
                            prefix = { Text("৳ ") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Button(
                            onClick = {
                                onUpdateProfile(
                                    fullName,
                                    mobileNumber,
                                    accountType,
                                    budgetText.toDoubleOrNull() ?: 0.0
                                )
                            },
                            enabled = !isBusy,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("save_profile_button")
                        ) {
                            Text(tr("তথ্য আপডেট করুন", "Update Profile"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Security Actions (Change 6-digit PIN, Lock Now, Sign Out)
            item(key = "security_actions") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = tr("নিরাপত্তা ও লক", "Security & Lock"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = { showChangePinDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("change_pin_button")
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("পিন পরিবর্তন", "Change PIN"))
                            }
                            Button(
                                onClick = onLockApp,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("lock_app_now_button")
                            ) {
                                Icon(Icons.Filled.Lock, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("এখনই লক", "Lock Now"))
                            }
                        }

                        HorizontalDivider()

                        OutlinedButton(
                            onClick = onSignOut,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = ExpenseRed),
                            border = BorderStroke(1.dp, ExpenseRed.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("অ্যাকাউন্ট পরিবর্তন / লগ-আউট", "Switch Account / Sign Out"))
                        }
                    }
                }
            }

            // VERIFIED ADMIN PANEL (Exclusive to bootstrapped Admin)
            if (isVerifiedAdmin) {
                item(key = "admin_panel_config") {
                    Card(
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(28.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = tr("অ্যাডমিন প্যানেল (আপনি অ্যাডমিন)", "Admin Panel (Verified Admin)"),
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = tr(
                                            "আপনার সাপোর্ট নাম্বার সেট করুন—হিসাব বা পিন হারালে ব্যবহারকারীরা এই নাম্বারে যোগাযোগ করবে",
                                            "Set your support number—users will contact this number if they lose data or PIN"
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = adminName,
                                onValueChange = { adminName = it.take(80) },
                                label = { Text(tr("অ্যাডমিনের নাম", "Admin Name")) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            OutlinedTextField(
                                value = adminPhone,
                                onValueChange = {
                                    adminPhone = PinSecurity.normalizeDigits(it).filter { c -> c.isDigit() || c == '+' }.take(15)
                                },
                                label = { Text(tr("আপনার অ্যাডমিন মোবাইল নাম্বার", "Admin Phone Number")) },
                                placeholder = { Text(tr("যেমন: 017XXXXXXXX", "e.g., 017XXXXXXXX")) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_phone_input")
                            )

                            OutlinedTextField(
                                value = adminMsg,
                                onValueChange = { adminMsg = it.take(300) },
                                label = { Text(tr("ব্যবহারকারীদের জন্য নির্দেশনা", "Recovery Notice for Users")) },
                                minLines = 2,
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Button(
                                onClick = { onSaveAdminConfig(adminName, adminPhone, adminMsg) },
                                enabled = !isBusy,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("save_admin_config_button")
                            ) {
                                Text(tr("অ্যাডমিন নাম্বার সেভ করুন", "Save Admin Settings"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                item(key = "admin_requests_header") {
                    val reqCount = FormatUtils.formatDigits(adminRecoveryRequests.size.toString(), lang)
                    Text(
                        text = tr(
                            "ব্যবহারকারীদের রিকভারি অনুরোধ (${reqCount}টি)",
                            "User Recovery Requests ($reqCount)"
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (adminRecoveryRequests.isEmpty()) {
                    item(key = "admin_requests_empty") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = tr(
                                    "বর্তমানে কোনো রিকভারি অনুরোধ জমা নেই।",
                                    "No recovery requests submitted right now."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(adminRecoveryRequests, key = { "admreq_${it.id}" }) { req ->
                        AdminRecoveryActionCard(
                            request = req,
                            isBusy = isBusy,
                            onApprovePinReset = {
                                onResolveRequest(
                                    req,
                                    RecoveryStatus.RESOLVED,
                                    lang.pick(
                                        "অ্যাডমিন আপনার ৬ সংখ্যার পিন রিসেট অনুমোদন করেছেন।",
                                        "Admin approved your 6-digit PIN reset."
                                    ),
                                    true
                                )
                            },
                            onMarkResolved = {
                                onResolveRequest(
                                    req,
                                    RecoveryStatus.RESOLVED,
                                    lang.pick(
                                        "আপনার রিকভারি অনুরোধ সমাধান করা হয়েছে।",
                                        "Your recovery request has been resolved."
                                    ),
                                    false
                                )
                            }
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    if (showChangePinDialog) {
        ChangePinDialog(
            isBusy = isBusy,
            onChangePin = onChangePin,
            onDismiss = { showChangePinDialog = false }
        )
    }
}

@Composable
private fun AdminRecoveryActionCard(
    request: RecoveryRequest,
    isBusy: Boolean,
    onApprovePinReset: () -> Unit,
    onMarkResolved: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isPending = request.parsedStatus() == RecoveryStatus.PENDING

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${request.userName} (${FormatUtils.formatDigits(request.mobileNumber, lang)})",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = request.parsedStatus().label(lang),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isPending) ExpenseRed else IncomeGreen,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "${request.parsedType().label(lang)}: ${request.message}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (isPending) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (request.parsedType() == RecoveryRequestType.PIN_RESET) {
                        Button(
                            onClick = onApprovePinReset,
                            enabled = !isBusy,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(tr("পিন রিসেট দিন", "Approve PIN Reset"), style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    OutlinedButton(
                        onClick = onMarkResolved,
                        enabled = !isBusy,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(tr("সমাধান হয়েছে", "Mark Resolved"), style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangePinDialog(
    isBusy: Boolean,
    onChangePin: (String, String, (Boolean, String) -> Unit) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(tr("৬ সংখ্যার পিন পরিবর্তন", "Change 6-Digit PIN"), fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = currentPin,
                    onValueChange = { currentPin = PinSecurity.normalizeDigits(it).filter { c -> c.isDigit() }.take(6) },
                    label = { Text(tr("বর্তমান ৬ সংখ্যার পিন", "Current 6-Digit PIN")) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { newPin = PinSecurity.normalizeDigits(it).filter { c -> c.isDigit() }.take(6) },
                    label = { Text(tr("নতুন ৬ সংখ্যার পিন", "New 6-Digit PIN")) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { confirmPin = PinSecurity.normalizeDigits(it).filter { c -> c.isDigit() }.take(6) },
                    label = { Text(tr("নতুন পিন আবার লিখুন", "Confirm New PIN")) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        !PinSecurity.isValidSixDigitPin(currentPin) ->
                            errorMsg = lang.pick("বর্তমান ৬ সংখ্যার পিন দিন।", "Enter your current 6-digit PIN.")
                        !PinSecurity.isValidSixDigitPin(newPin) ->
                            errorMsg = lang.pick("নতুন পিন ৬ সংখ্যার হতে হবে।", "New PIN must be 6 digits.")
                        newPin != confirmPin ->
                            errorMsg = lang.pick("নতুন পিন দুটি মিলছে না।", "New PINs do not match.")
                        else -> {
                            errorMsg = null
                            onChangePin(currentPin, newPin) { ok, msg ->
                                if (ok) onDismiss() else errorMsg = msg
                            }
                        }
                    }
                },
                enabled = !isBusy
            ) {
                Text(tr("পরিবর্তন করুন", "Update PIN"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("বাতিল", "Cancel")) }
        }
    )
}

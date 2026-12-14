package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.data.AccountType
import com.example.data.AppLanguage
import com.example.data.FormatUtils
import com.example.data.LocalAppLanguage
import com.example.data.PinSecurity
import com.example.data.RecoveryRequestType
import com.example.data.SupportConfig
import com.example.data.UserProfile
import com.example.data.tr
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryDark

@Composable
fun GoogleAuthScreen(
    onAuthSuccess: () -> Unit,
    onContinueWithMobilePin: () -> Unit = {},
    isDarkTheme: Boolean = false,
    onToggleLanguage: () -> Unit = {},
    onToggleTheme: () -> Unit = {}
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Quick Language & Day/Night Theme Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleLanguage)
                        .testTag("welcome_language_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Translate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (lang == AppLanguage.BN) "English" else "বাংলা",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onToggleTheme)
                        .testTag("welcome_theme_toggle")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isDarkTheme) tr("ডে মোড", "Day Mode") else tr("ডার্ক মোড", "Dark Mode"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Hero Editorial Banner with Logo Badge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(26.dp))
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_welcome_banner),
                    contentDescription = stringResource(R.string.cd_welcome_banner),
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    EmeraldPrimaryDark.copy(alpha = 0.74f)
                                )
                            )
                        )
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_khuchra_logo),
                        contentDescription = stringResource(R.string.cd_app_logo),
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .border(2.dp, Color.White.copy(alpha = 0.85f), RoundedCornerShape(16.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = tr("খুচরা হিসাব", "Khuchra Hishab"),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = tr(
                                "দৈনন্দিন খুচরা খরচ ও সংসারের স্মার্ট খাতা",
                                "Smart Daily Petty Expense & Household Ledger"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = tr(
                    "দিনশেষে আর ভাবতে হবে না — টাকা কোথায় গেল?",
                    "Never wonder at night — where did my money go?"
                ),
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = tr(
                    "প্রতিদিনের খুচরা খরচ, চাকরিজীবীর বেতন ও ব্যবসায়ীর সংসারের বাজেট রাখুন এক অ্যাপে।",
                    "Track daily petty spending, monthly salary, and business household budgets in one app."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            FeatureHighlightCard(
                icon = Icons.Filled.AccountBalanceWallet,
                title = tr("প্রতিদিনের খুচরা খরচ", "Daily Petty Expenses"),
                description = tr(
                    "চা-নাস্তা, বাজার, যাতায়াত—সব খরচ সাথে সাথে লিখে রাখুন।",
                    "Log groceries, snacks, transport, and daily costs instantly."
                )
            )
            Spacer(modifier = Modifier.height(10.dp))
            FeatureHighlightCard(
                icon = Icons.Filled.CloudDone,
                title = tr("নূন্যতম ৬ মাসের হিসাব সংরক্ষণ", "6+ Months History Backup"),
                description = tr(
                    "প্রতি মাসের আয়-ব্যয়, সংসার খরচ ও চার্ট সংরক্ষিত থাকবে।",
                    "Keep 6+ months of income, expenses, and monthly charts safely stored."
                )
            )
            Spacer(modifier = Modifier.height(10.dp))
            FeatureHighlightCard(
                icon = Icons.Filled.Security,
                title = tr("মোবাইল নাম্বার ও ৬ সংখ্যার পিন সুরক্ষা", "Mobile Number & 6-Digit PIN"),
                description = tr(
                    "বাংলা বা ইংরেজি যেকোনো ভাষায় লিখুন ও পিনে লক করে রাখুন।",
                    "Write in Bangla or English and protect your ledger with a 6-digit PIN."
                )
            )

            Spacer(modifier = Modifier.height(22.dp))

            if (errorMessage != null) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Text(
                        text = errorMessage ?: "",
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = onContinueWithMobilePin,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("mobile_pin_start_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.PhoneAndroid,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = tr(
                        "মোবাইল নাম্বার ও ৬ সংখ্যার পিন দিয়ে শুরু করুন",
                        "Start with Mobile Number & 6-Digit PIN"
                    ),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            OutlinedButton(
                onClick = {
                    errorMessage = null
                    isLoading = true
                    onGoogleSignInClicked(
                        context = context,
                        credentialManager = credentialManager,
                        onAuthSuccess = {
                            isLoading = false
                            onAuthSuccess()
                        },
                        onAuthError = { msg ->
                            isLoading = false
                            errorMessage = msg
                        },
                        scope = scope,
                        onAuthCancelled = {
                            isLoading = false
                        }
                    )
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("google_sign_in_button")
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(tr("অপেক্ষা করুন...", "Please wait..."), style = MaterialTheme.typography.labelLarge)
                } else {
                    Icon(
                        imageVector = Icons.Filled.CloudDone,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr("গুগল দিয়ে ক্লাউড ব্যাকআপ চালু করুন", "Enable Cloud Backup with Google"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = tr(
                    "ইমেইল ছাড়াই মোবাইল নাম্বার ও ৬ সংখ্যার পিন দিয়ে সরাসরি শুরু করুন, অথবা ক্লাউড ব্যাকআপের জন্য গুগল সাইন-ইন ব্যবহার করুন।",
                    "Start right away with your mobile number & 6-digit PIN, or sign in with Google for cloud backup."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun FeatureHighlightCard(
    icon: ImageVector,
    title: String,
    description: String
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun ProfilePinSetupScreen(
    initialName: String,
    isBusy: Boolean,
    onSubmit: (
        fullName: String,
        mobileNumber: String,
        accountType: AccountType,
        monthlyBudget: Double,
        sixDigitPin: String,
        onError: (String) -> Unit
    ) -> Unit,
    onSignOut: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var fullName by rememberSaveable { mutableStateOf(initialName) }
    var mobileNumber by rememberSaveable { mutableStateOf("") }
    var accountType by rememberSaveable { mutableStateOf(AccountType.JOB) }
    var monthlyBudgetText by rememberSaveable { mutableStateOf("30000") }
    var pin by rememberSaveable { mutableStateOf("") }
    var confirmPin by rememberSaveable { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_khuchra_logo),
                    contentDescription = stringResource(R.string.cd_app_logo),
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("অ্যাকাউন্ট ও ৬ সংখ্যার পিন সেট করুন", "Set Up Account & 6-Digit PIN"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = tr(
                            "প্রতিবার মোবাইল নাম্বার ও ৬ সংখ্যার পিন দিয়ে খুলতে পারবেন",
                            "Unlock anytime using your mobile number and 6-digit PIN"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text(tr("আপনার নাম", "Your Name")) },
                placeholder = { Text(tr("যেমন: রহিম উদ্দিন বা Rahim", "e.g., Rahim Uddin")) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_name_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = mobileNumber,
                onValueChange = { input ->
                    val clean = PinSecurity.normalizeDigits(input).filter { it.isDigit() || it == '+' }
                    if (clean.length <= 15) mobileNumber = clean
                },
                label = { Text(tr("মোবাইল নাম্বার", "Mobile Number")) },
                placeholder = { Text("017XXXXXXXX") },
                leadingIcon = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_mobile_input")
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = tr("আপনার পেশা / হিসাবের ধরন", "Your Profession / Ledger Mode"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))

            AccountType.entries.forEach { type ->
                val selected = accountType == type
                val icon = when (type) {
                    AccountType.JOB -> Icons.Filled.Badge
                    AccountType.BUSINESS -> Icons.Filled.Storefront
                    AccountType.GENERAL -> Icons.Filled.AccountBalanceWallet
                }
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surface
                        }
                    ),
                    border = BorderStroke(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { accountType = type }
                        .testTag("account_type_${type.name.lowercase()}")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = type.label(lang),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = type.subtitle(lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val budgetLabel = when (accountType) {
                AccountType.JOB -> tr("মাসিক বেতন / আয় (টাকা) — ঐচ্ছিক", "Monthly Salary (৳) — Optional")
                AccountType.BUSINESS -> tr("মাসিক সংসার খরচের বাজেট (টাকা) — ঐচ্ছিক", "Monthly Household Budget (৳) — Optional")
                AccountType.GENERAL -> tr("মাসিক আনুমানিক বাজেট (টাকা) — ঐচ্ছিক", "Monthly Target Budget (৳) — Optional")
            }
            OutlinedTextField(
                value = monthlyBudgetText,
                onValueChange = { input ->
                    val clean = PinSecurity.normalizeDigits(input).filter { it.isDigit() }
                    if (clean.length <= 9) monthlyBudgetText = clean
                },
                label = { Text(budgetLabel) },
                placeholder = { Text(tr("যেমন: 30000", "e.g. 30000")) },
                prefix = { Text("৳ ") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_budget_input")
            )

            Spacer(modifier = Modifier.height(14.dp))

            OutlinedTextField(
                value = pin,
                onValueChange = { input ->
                    val clean = PinSecurity.normalizeDigits(input).filter { it.isDigit() }
                    if (clean.length <= 6) pin = clean
                },
                label = { Text(tr("৬ সংখ্যার পাসওয়ার্ড / পিন", "6-Digit Numeric PIN")) },
                placeholder = { Text(tr("যেকোনো ৬টি সংখ্যা (যেমন: 123456)", "Any 6 digits (e.g. 123456)")) },
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_pin_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = confirmPin,
                onValueChange = { input ->
                    val clean = PinSecurity.normalizeDigits(input).filter { it.isDigit() }
                    if (clean.length <= 6) confirmPin = clean
                },
                label = { Text(tr("৬ সংখ্যার পিন আবার লিখুন", "Confirm 6-Digit PIN")) },
                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_confirm_pin_input")
            )

            if (errorText != null) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = errorText ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            Button(
                onClick = {
                    val cleanName = fullName.trim()
                    val cleanPhone = PinSecurity.normalizeDigits(mobileNumber.trim())
                    val cleanPin = PinSecurity.normalizeDigits(pin.trim())
                    val cleanConfirm = PinSecurity.normalizeDigits(confirmPin.trim())
                    val budgetVal = monthlyBudgetText.toDoubleOrNull() ?: 0.0

                    when {
                        cleanName.isEmpty() -> errorText = lang.pick("আপনার নাম লিখুন।", "Please enter your name.")
                        cleanPhone.length < 10 -> errorText = lang.pick(
                            "সঠিক মোবাইল নাম্বার লিখুন (কমপক্ষে ১০ সংখ্যা)।",
                            "Enter a valid mobile number (at least 10 digits)."
                        )
                        !PinSecurity.isValidSixDigitPin(cleanPin) -> errorText = lang.pick(
                            "পাসওয়ার্ড অবশ্যই ৬টি সংখ্যা হতে হবে।",
                            "PIN must be exactly 6 digits."
                        )
                        cleanPin != cleanConfirm -> errorText = lang.pick(
                            "দুটি পিন মিলছে না, আবার দেখুন।",
                            "The two PINs do not match."
                        )
                        else -> {
                            errorText = null
                            onSubmit(cleanName, cleanPhone, accountType, budgetVal, cleanPin) { err ->
                                errorText = err
                            }
                        }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("setup_submit_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = tr("অ্যাকাউন্ট তৈরি করে শুরু করুন", "Create Account & Start"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            TextButton(
                onClick = onSignOut,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(tr("পেছনে ফিরে যান", "Go Back"))
            }
        }
    }
}

@Composable
fun PinResetAfterApprovalScreen(
    profile: UserProfile,
    isBusy: Boolean,
    onSetNewPin: (String, (String) -> Unit) -> Unit
) {
    val lang = LocalAppLanguage.current
    var newPin by rememberSaveable { mutableStateOf("") }
    var confirmPin by rememberSaveable { mutableStateOf("") }
    var errorText by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .padding(24.dp)
                .widthIn(max = 460.dp)
                .fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = tr("অ্যাডমিন পিন রিসেট অনুমোদন করেছেন!", "Admin Approved Your PIN Reset!"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${profile.fullName} (${FormatUtils.formatDigits(profile.mobileNumber, lang)}) — ${
                        tr("নতুন ৬ সংখ্যার পিন সেট করুন।", "set your new 6-digit PIN.")
                    }",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(18.dp))

                OutlinedTextField(
                    value = newPin,
                    onValueChange = { input ->
                        val clean = PinSecurity.normalizeDigits(input).filter { it.isDigit() }
                        if (clean.length <= 6) newPin = clean
                    },
                    label = { Text(tr("নতুন ৬ সংখ্যার পিন", "New 6-Digit PIN")) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_new_pin_input")
                )
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { input ->
                        val clean = PinSecurity.normalizeDigits(input).filter { it.isDigit() }
                        if (clean.length <= 6) confirmPin = clean
                    },
                    label = { Text(tr("নতুন পিন নিশ্চিত করুন", "Confirm New PIN")) },
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_confirm_pin_input")
                )

                if (errorText != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = errorText ?: "",
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = {
                        when {
                            !PinSecurity.isValidSixDigitPin(newPin) -> errorText = lang.pick("অবশ্যই ৬টি সংখ্যা দিন।", "Must be 6 digits.")
                            newPin != confirmPin -> errorText = lang.pick("দুটি পিন মিলছে না।", "PINs do not match.")
                            else -> {
                                errorText = null
                                onSetNewPin(newPin) { errorText = it }
                            }
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("reset_pin_save_button")
                ) {
                    Text(tr("নতুন পিন সেভ করুন", "Save New PIN"), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun PinUnlockScreen(
    profile: UserProfile,
    supportConfig: SupportConfig,
    isBusy: Boolean,
    onVerifyPin: (mobile: String, pin: String) -> String?,
    onSubmitRecovery: (
        mobile: String,
        type: RecoveryRequestType,
        message: String,
        onDone: (Boolean, String) -> Unit
    ) -> Unit,
    onSignOut: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var enteredMobile by rememberSaveable(profile.mobileNumber) { mutableStateOf(profile.mobileNumber) }
    var enteredPin by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var showForgotDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        EmeraldPrimaryDark,
                        EmeraldPrimary,
                        MaterialTheme.colorScheme.background
                    ),
                    startY = 0f,
                    endY = 760f
                )
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 460.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(10.dp))
            Image(
                painter = painterResource(id = R.drawable.img_khuchra_logo),
                contentDescription = stringResource(R.string.cd_app_logo),
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .border(2.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(20.dp)),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = tr("স্বাগতম, ${profile.fullName}", "Welcome, ${profile.fullName}"),
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = tr("খুচরা হিসাব খুলতে আপনার ৬ সংখ্যার পিন দিন", "Enter your 6-digit PIN to unlock"),
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.88f)
            )

            Spacer(modifier = Modifier.height(20.dp))

            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    OutlinedTextField(
                        value = enteredMobile,
                        onValueChange = { input ->
                            val clean = PinSecurity.normalizeDigits(input).filter { it.isDigit() || it == '+' }
                            if (clean.length <= 15) enteredMobile = clean
                        },
                        label = { Text(tr("মোবাইল নাম্বার", "Mobile Number")) },
                        leadingIcon = { Icon(Icons.Filled.PhoneAndroid, contentDescription = null) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("unlock_mobile_input")
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // 6-digit PIN dots indicator
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(6) { index ->
                            val filled = index < enteredPin.length
                            val dotColor by animateColorAsState(
                                targetValue = if (filled) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                label = "pin_dot_$index"
                            )
                            Box(
                                modifier = Modifier
                                    .size(if (filled) 18.dp else 16.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                                    .border(
                                        width = 1.5.dp,
                                        color = if (filled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                            )
                        }
                    }

                    if (errorMsg != null) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = errorMsg ?: "",
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodySmall,
                            textAlign = TextAlign.Center
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    val rows = listOf(
                        listOf("1", "2", "3"),
                        listOf("4", "5", "6"),
                        listOf("7", "8", "9")
                    )
                    rows.forEach { rowDigits ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            rowDigits.forEach { digit ->
                                PinKeyButton(
                                    label = FormatUtils.formatDigits(digit, lang),
                                    tag = "pin_key_$digit",
                                    onClick = {
                                        if (enteredPin.length < 6) {
                                            errorMsg = null
                                            val next = enteredPin + digit
                                            enteredPin = next
                                            if (next.length == 6) {
                                                val err = onVerifyPin(enteredMobile, next)
                                                if (err != null) {
                                                    errorMsg = err
                                                    enteredPin = ""
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .clickable {
                                    enteredPin = ""
                                    errorMsg = null
                                }
                                .testTag("pin_key_clear"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tr("মুছুন", "Clear"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        PinKeyButton(
                            label = FormatUtils.formatDigits("0", lang),
                            tag = "pin_key_0",
                            onClick = {
                                if (enteredPin.length < 6) {
                                    errorMsg = null
                                    val next = enteredPin + "0"
                                    enteredPin = next
                                    if (next.length == 6) {
                                        val err = onVerifyPin(enteredMobile, next)
                                        if (err != null) {
                                            errorMsg = err
                                            enteredPin = ""
                                        }
                                    }
                                }
                            }
                        )

                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .clickable {
                                    if (enteredPin.isNotEmpty()) {
                                        enteredPin = enteredPin.dropLast(1)
                                    }
                                }
                                .testTag("pin_key_backspace"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Backspace,
                                contentDescription = stringResource(R.string.cd_backspace),
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = { showForgotDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("forgot_pin_help_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SupportAgent,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("পিন ভুলে গেছেন? অ্যাডমিন সহায়তা নিন", "Forgot PIN? Get Admin Help"))
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            TextButton(onClick = onSignOut) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(tr("অন্য অ্যাকাউন্ট / হোম পেজ", "Switch Account / Welcome"))
            }
        }
    }

    if (showForgotDialog) {
        ForgotPinRecoveryDialog(
            profile = profile,
            supportConfig = supportConfig,
            isBusy = isBusy,
            onSubmitRecovery = onSubmitRecovery,
            onDismiss = { showForgotDialog = false }
        )
    }
}

@Composable
private fun PinKeyButton(
    label: String,
    tag: String,
    onClick: () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = Modifier
            .size(64.dp)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag(tag)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = label,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun ForgotPinRecoveryDialog(
    profile: UserProfile,
    supportConfig: SupportConfig,
    isBusy: Boolean,
    onSubmitRecovery: (
        mobile: String,
        type: RecoveryRequestType,
        message: String,
        onDone: (Boolean, String) -> Unit
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    var mobile by remember { mutableStateOf(profile.mobileNumber) }
    var note by remember {
        mutableStateOf(
            lang.pick(
                "আমি আমার ৬ সংখ্যার পিন ভুলে গেছি। অনুগ্রহ করে রিসেট করে দিন।",
                "I forgot my 6-digit PIN. Please reset it."
            )
        )
    }
    var feedback by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(tr("অ্যাডমিন সহায়তা ও পিন রিকভারি", "Admin Support & PIN Recovery"), fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = supportConfig.recoveryMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = supportConfig.adminName,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (supportConfig.adminPhone.isNotBlank()) {
                                    FormatUtils.formatDigits(supportConfig.adminPhone, lang)
                                } else {
                                    tr("অ্যাডমিন নাম্বার এখনো যুক্ত হয়নি", "Admin number not set yet")
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (supportConfig.adminPhone.isNotBlank()) {
                            Button(
                                onClick = {
                                    val dialIntent = Intent(
                                        Intent.ACTION_DIAL,
                                        Uri.parse("tel:${supportConfig.adminPhone}")
                                    )
                                    context.startActivity(dialIntent)
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    Icons.Filled.Call,
                                    contentDescription = stringResource(R.string.cd_call_admin),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(tr("কল", "Call"))
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = mobile,
                    onValueChange = { mobile = PinSecurity.normalizeDigits(it).filter { c -> c.isDigit() || c == '+' }.take(15) },
                    label = { Text(tr("আপনার মোবাইল নাম্বার", "Your Mobile Number")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text(tr("অ্যাডমিনকে মেসেজ", "Message to Admin")) },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                if (feedback != null) {
                    Text(
                        text = feedback ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmitRecovery(mobile, RecoveryRequestType.PIN_RESET, note) { ok, msg ->
                        feedback = msg
                        if (ok) onDismiss()
                    }
                },
                enabled = !isBusy
            ) {
                Text(tr("অনুরোধ পাঠান", "Send Request"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("বন্ধ করুন", "Close"))
            }
        }
    )
}

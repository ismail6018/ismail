package com.example

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.signOutFromGoogle
import com.example.data.AccountType
import com.example.data.AppLanguage
import com.example.data.AppPreferences
import com.example.data.AppThemeMode
import com.example.data.ExpenseBucket
import com.example.data.FormatUtils
import com.example.data.LedgerCategory
import com.example.data.LedgerRepository
import com.example.data.LocalAppLanguage
import com.example.data.LocalLedgerStore
import com.example.data.RecoveryRequest
import com.example.data.RecoveryRequestType
import com.example.data.RecoveryStatus
import com.example.data.SupportConfig
import com.example.data.TransactionEntry
import com.example.data.TransactionType
import com.example.data.UserProfile
import com.example.data.tr
import com.example.ui.components.TransactionEditorSheet
import com.example.ui.screens.GoogleAuthScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PinResetAfterApprovalScreen
import com.example.ui.screens.PinUnlockScreen
import com.example.ui.screens.ProfileAndAdminScreen
import com.example.ui.screens.ProfilePinSetupScreen
import com.example.ui.screens.RecoveryScreen
import com.example.ui.theme.KhuchraHishabTheme
import com.example.viewmodel.CategoryBreakdownItem
import com.example.viewmodel.DashboardSummary
import com.example.viewmodel.LedgerViewModel
import com.example.viewmodel.LocalLedgerViewModel
import com.example.viewmodel.MonthlyChartPoint
import com.example.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AppTab(
    val labelBn: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY("আজকের হিসাব", "Today", Icons.Filled.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet),
    HISTORY("৬ মাসের হিসাব", "6 Months", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    RECOVERY("রিকভারি", "Recovery", Icons.Filled.RestoreFromTrash, Icons.Outlined.RestoreFromTrash),
    PROFILE("প্রোফাইল", "Profile", Icons.Filled.Person, Icons.Outlined.Person);

    fun label(lang: AppLanguage): String = lang.pick(labelBn, labelEn)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val appPrefs = remember { AppPreferences(applicationContext) }
            val language by appPrefs.language.collectAsStateWithLifecycle()
            val themeMode by appPrefs.themeMode.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val isDarkTheme = when (themeMode) {
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
                AppThemeMode.SYSTEM -> systemDark
            }

            SideEffect {
                val barStyle = if (isDarkTheme) {
                    SystemBarStyle.dark(AndroidColor.TRANSPARENT)
                } else {
                    SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
            }

            CompositionLocalProvider(LocalAppLanguage provides language) {
                KhuchraHishabTheme(darkTheme = isDarkTheme) {
                    AppContent(
                        currentLanguage = language,
                        currentThemeMode = themeMode,
                        isDarkTheme = isDarkTheme,
                        onSelectLanguage = { appPrefs.setLanguage(it) },
                        onToggleLanguage = { appPrefs.toggleLanguage() },
                        onSelectThemeMode = { appPrefs.setThemeMode(it) },
                        onToggleLightDark = { appPrefs.toggleLightDark(isDarkTheme) }
                    )
                }
            }
        }
    }
}

@Composable
fun AppContent(
    currentLanguage: AppLanguage = AppLanguage.BN,
    currentThemeMode: AppThemeMode = AppThemeMode.LIGHT,
    isDarkTheme: Boolean = false,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onToggleLanguage: () -> Unit = {},
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onToggleLightDark: () -> Unit = {}
) {
    val context = LocalContext.current
    val hasExistingLocalProfile = remember(context) {
        LocalLedgerStore(context).hasLocalProfile()
    }
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var useLocalMobileMode by rememberSaveable { mutableStateOf(hasExistingLocalProfile) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    when {
        // Authenticated Google Cloud Mode (Firebase Firestore)
        user != null -> {
            key(user.uid) {
                AuthenticatedLedgerFlow(
                    currentUser = user,
                    currentLanguage = currentLanguage,
                    currentThemeMode = currentThemeMode,
                    isDarkTheme = isDarkTheme,
                    onSelectLanguage = onSelectLanguage,
                    onToggleLanguage = onToggleLanguage,
                    onSelectThemeMode = onSelectThemeMode,
                    onToggleLightDark = onToggleLightDark,
                    onSignedOut = {
                        currentUser = null
                        useLocalMobileMode = false
                    }
                )
            }
        }
        // Instant Mobile Number + 6-Digit PIN Mode (Local Device Storage, Zero Firestore Calls)
        useLocalMobileMode -> {
            LocalMobileLedgerFlow(
                currentLanguage = currentLanguage,
                currentThemeMode = currentThemeMode,
                isDarkTheme = isDarkTheme,
                onSelectLanguage = onSelectLanguage,
                onToggleLanguage = onToggleLanguage,
                onSelectThemeMode = onSelectThemeMode,
                onToggleLightDark = onToggleLightDark,
                onSwitchToWelcome = { useLocalMobileMode = false }
            )
        }
        // Welcome Screen: Choose Mobile+PIN OR Google Cloud Backup
        else -> {
            GoogleAuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onContinueWithMobilePin = { useLocalMobileMode = true },
                isDarkTheme = isDarkTheme,
                onToggleLanguage = onToggleLanguage,
                onToggleTheme = onToggleLightDark
            )
        }
    }
}

@Composable
private fun LocalMobileLedgerFlow(
    currentLanguage: AppLanguage,
    currentThemeMode: AppThemeMode,
    isDarkTheme: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleLanguage: () -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleLightDark: () -> Unit,
    onSwitchToWelcome: () -> Unit
) {
    val viewModel: LocalLedgerViewModel = viewModel(
        key = "local_mobile_ledger",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                LocalLedgerViewModel(LocalLedgerStore(app))
            }
        }
    )

    val profile by viewModel.profile.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val supportConfig by viewModel.supportConfig.collectAsStateWithLifecycle()
    val recoveryRequests by viewModel.recoveryRequests.collectAsStateWithLifecycle()
    val pinUnlocked by viewModel.pinUnlocked.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()

    val activeProfile = profile
    when {
        activeProfile == null -> {
            ProfilePinSetupScreen(
                initialName = "",
                isBusy = false,
                onSubmit = { name, mobile, accountType, budget, pin, onErr ->
                    viewModel.createProfileAndUnlock(name, mobile, accountType, budget, pin, onErr)
                },
                onSignOut = onSwitchToWelcome
            )
        }
        activeProfile.pinResetApproved && activeProfile.pinHash.isEmpty() -> {
            PinResetAfterApprovalScreen(
                profile = activeProfile,
                isBusy = false,
                onSetNewPin = { newPin, onErr ->
                    viewModel.resetPinAfterAdminApproval(newPin, onErr)
                }
            )
        }
        !pinUnlocked -> {
            PinUnlockScreen(
                profile = activeProfile,
                supportConfig = supportConfig,
                isBusy = false,
                onVerifyPin = { mobile, pin ->
                    viewModel.verifyPinAndUnlock(activeProfile, mobile, pin)
                },
                onSubmitRecovery = { mobile, reqType, msg, onDone ->
                    viewModel.submitRecoveryRequest(activeProfile.fullName, mobile, reqType, msg, onDone)
                },
                onSignOut = onSwitchToWelcome
            )
        }
        else -> {
            MainLedgerWorkspace(
                profile = activeProfile,
                userEmailLabel = tr("লোকাল মোড (ফোনে সংরক্ষিত)", "Local Mode (Saved on device)"),
                isVerifiedAdmin = true,
                transactionsState = UiState.Success(transactions),
                supportConfig = supportConfig,
                myRecoveryRequests = recoveryRequests,
                adminRecoveryRequests = recoveryRequests,
                statusBanner = statusBanner,
                isBusy = false,
                currentLanguage = currentLanguage,
                currentThemeMode = currentThemeMode,
                isDarkTheme = isDarkTheme,
                onSelectLanguage = onSelectLanguage,
                onToggleLanguage = onToggleLanguage,
                onSelectThemeMode = onSelectThemeMode,
                onToggleLightDark = onToggleLightDark,
                computeSummary = { active, prof -> viewModel.computeDashboardSummary(active, prof) },
                computeSixMonthChart = { active -> viewModel.computeSixMonthChart(active) },
                computeBreakdown = { list -> viewModel.computeCategoryBreakdown(list) },
                onClearBanner = { viewModel.clearStatusBanner() },
                onLockApp = { viewModel.lockApp() },
                onSaveTransaction = { id, type, bucket, cat, amount, note, millis, onOk, onErr ->
                    viewModel.saveTransaction(id, type, bucket, cat, amount, note, millis, onOk, onErr)
                },
                onMoveToTrash = { viewModel.setTransactionDeleted(it, deleted = true) },
                onRestoreFromTrash = { viewModel.setTransactionDeleted(it, deleted = false) },
                onPermanentDelete = { viewModel.permanentlyDeleteTransaction(it) },
                onSubmitRecovery = { name, mobile, type, msg, onDone ->
                    viewModel.submitRecoveryRequest(name, mobile, type, msg, onDone)
                },
                onUpdateProfile = { name, mobile, type, budget ->
                    viewModel.updateProfileDetails(name, mobile, type, budget)
                },
                onChangePin = { cur, next, onRes ->
                    viewModel.changePin(activeProfile, cur, next, onRes)
                },
                onSaveAdminConfig = { name, phone, msg ->
                    viewModel.saveAdminSupportConfig(name, phone, msg)
                },
                onResolveRequest = { req, status, note, approve ->
                    viewModel.resolveRecoveryRequest(req, status, note, approve)
                },
                onSignOut = onSwitchToWelcome
            )
        }
    }
}

@Composable
private fun AuthenticatedLedgerFlow(
    currentUser: FirebaseUser,
    currentLanguage: AppLanguage,
    currentThemeMode: AppThemeMode,
    isDarkTheme: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleLanguage: () -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleLightDark: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: LedgerViewModel = viewModel(
        key = currentUser.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                LedgerViewModel(
                    repository = LedgerRepository(db),
                    currentUserId = currentUser.uid,
                    currentUserEmail = currentUser.email,
                    currentUserEmailVerified = currentUser.isEmailVerified,
                    currentUserDisplayName = currentUser.displayName
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val transactionsState by viewModel.transactionsState.collectAsStateWithLifecycle()
    val supportConfig by viewModel.supportConfigState.collectAsStateWithLifecycle()
    val myRecoveryRequests by viewModel.myRecoveryRequestsState.collectAsStateWithLifecycle()
    val adminRecoveryRequests by viewModel.adminRecoveryRequestsState.collectAsStateWithLifecycle()
    val pinUnlocked by viewModel.pinUnlocked.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val performSignOut: () -> Unit = {
        signOutFromGoogle(
            credentialManager = credentialManager,
            scope = scope,
            onSignOutComplete = onSignedOut
        )
    }

    when (val pState = profileState) {
        is UiState.Loading -> {
            FullScreenLoading(tr("আপনার হিসাব লোড হচ্ছে...", "Loading your ledger..."))
        }
        is UiState.Error -> {
            FullScreenError(
                message = pState.message,
                onSignOut = performSignOut
            )
        }
        is UiState.Success -> {
            val profile = pState.data
            when {
                profile == null -> {
                    ProfilePinSetupScreen(
                        initialName = currentUser.displayName.orEmpty(),
                        isBusy = isBusy,
                        onSubmit = { name, mobile, accountType, budget, pin, onErr ->
                            viewModel.createProfileAndUnlock(
                                fullName = name,
                                mobileNumber = mobile,
                                accountType = accountType,
                                monthlyBudget = budget,
                                sixDigitPin = pin,
                                onError = onErr
                            )
                        },
                        onSignOut = performSignOut
                    )
                }
                profile.pinResetApproved && profile.pinHash.isEmpty() -> {
                    PinResetAfterApprovalScreen(
                        profile = profile,
                        isBusy = isBusy,
                        onSetNewPin = { newPin, onErr ->
                            viewModel.resetPinAfterAdminApproval(newPin, onErr)
                        }
                    )
                }
                !pinUnlocked -> {
                    PinUnlockScreen(
                        profile = profile,
                        supportConfig = supportConfig,
                        isBusy = isBusy,
                        onVerifyPin = { mobile, pin ->
                            viewModel.verifyPinAndUnlock(profile, mobile, pin)
                        },
                        onSubmitRecovery = { mobile, reqType, msg, onDone ->
                            viewModel.submitRecoveryRequest(
                                userName = profile.fullName,
                                mobileNumber = mobile,
                                requestType = reqType,
                                message = msg,
                                onDone = onDone
                            )
                        },
                        onSignOut = performSignOut
                    )
                }
                else -> {
                    MainLedgerWorkspace(
                        profile = profile,
                        userEmailLabel = viewModel.currentUserEmail,
                        isVerifiedAdmin = viewModel.isVerifiedAdmin,
                        transactionsState = transactionsState,
                        supportConfig = supportConfig,
                        myRecoveryRequests = myRecoveryRequests,
                        adminRecoveryRequests = adminRecoveryRequests,
                        statusBanner = statusBanner,
                        isBusy = isBusy,
                        currentLanguage = currentLanguage,
                        currentThemeMode = currentThemeMode,
                        isDarkTheme = isDarkTheme,
                        onSelectLanguage = onSelectLanguage,
                        onToggleLanguage = onToggleLanguage,
                        onSelectThemeMode = onSelectThemeMode,
                        onToggleLightDark = onToggleLightDark,
                        computeSummary = { active, prof -> viewModel.computeDashboardSummary(active, prof) },
                        computeSixMonthChart = { active -> viewModel.computeSixMonthChart(active) },
                        computeBreakdown = { list -> viewModel.computeCategoryBreakdown(list) },
                        onClearBanner = { viewModel.clearStatusBanner() },
                        onLockApp = { viewModel.lockApp() },
                        onSaveTransaction = { id, type, bucket, cat, amount, note, millis, onOk, onErr ->
                            viewModel.saveTransaction(id, type, bucket, cat, amount, note, millis, onOk, onErr)
                        },
                        onMoveToTrash = { viewModel.moveTransactionToTrash(it) },
                        onRestoreFromTrash = { viewModel.restoreTransactionFromTrash(it) },
                        onPermanentDelete = { viewModel.permanentlyDeleteTransaction(it) },
                        onSubmitRecovery = { name, mobile, type, msg, onDone ->
                            viewModel.submitRecoveryRequest(name, mobile, type, msg, onDone)
                        },
                        onUpdateProfile = { name, mobile, type, budget ->
                            viewModel.updateProfileDetails(name, mobile, type, budget)
                        },
                        onChangePin = { cur, next, onRes ->
                            viewModel.changePin(profile, cur, next, onRes)
                        },
                        onSaveAdminConfig = { name, phone, msg ->
                            viewModel.saveAdminSupportConfig(name, phone, msg)
                        },
                        onResolveRequest = { req, status, note, approve ->
                            viewModel.resolveRecoveryRequest(req, status, note, approve)
                        },
                        onSignOut = performSignOut
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainLedgerWorkspace(
    profile: UserProfile,
    userEmailLabel: String?,
    isVerifiedAdmin: Boolean,
    transactionsState: UiState<List<TransactionEntry>>,
    supportConfig: SupportConfig,
    myRecoveryRequests: List<RecoveryRequest>,
    adminRecoveryRequests: List<RecoveryRequest>,
    statusBanner: String?,
    isBusy: Boolean,
    currentLanguage: AppLanguage,
    currentThemeMode: AppThemeMode,
    isDarkTheme: Boolean,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggleLanguage: () -> Unit,
    onSelectThemeMode: (AppThemeMode) -> Unit,
    onToggleLightDark: () -> Unit,
    computeSummary: (List<TransactionEntry>, UserProfile?) -> DashboardSummary,
    computeSixMonthChart: (List<TransactionEntry>) -> List<MonthlyChartPoint>,
    computeBreakdown: (List<TransactionEntry>) -> List<CategoryBreakdownItem>,
    onClearBanner: () -> Unit,
    onLockApp: () -> Unit,
    onSaveTransaction: (
        existingId: String?,
        type: TransactionType,
        bucket: ExpenseBucket,
        category: LedgerCategory,
        amount: Double,
        note: String,
        entryDateMillis: Long,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) -> Unit,
    onMoveToTrash: (String) -> Unit,
    onRestoreFromTrash: (String) -> Unit,
    onPermanentDelete: (String) -> Unit,
    onSubmitRecovery: (
        userName: String,
        mobile: String,
        type: RecoveryRequestType,
        message: String,
        onDone: (Boolean, String) -> Unit
    ) -> Unit,
    onUpdateProfile: (String, String, AccountType, Double) -> Unit,
    onChangePin: (String, String, (Boolean, String) -> Unit) -> Unit,
    onSaveAdminConfig: (String, String, String) -> Unit,
    onResolveRequest: (RecoveryRequest, RecoveryStatus, String, Boolean) -> Unit,
    onSignOut: () -> Unit
) {
    val lang = LocalAppLanguage.current
    var currentTab by rememberSaveable { mutableStateOf(AppTab.TODAY) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var editorInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editingEntry by remember { mutableStateOf<TransactionEntry?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(statusBanner) {
        if (!statusBanner.isNullOrBlank()) {
            snackbarHostState.showSnackbar(statusBanner)
            onClearBanner()
        }
    }

    BackHandler(enabled = currentTab != AppTab.TODAY) {
        currentTab = AppTab.TODAY
    }

    val allTransactions = (transactionsState as? UiState.Success)?.data.orEmpty()
    val activeTransactions = remember(allTransactions) { allTransactions.filter { !it.deleted } }
    val trashedTransactions = remember(allTransactions) { allTransactions.filter { it.deleted } }
    val summary = remember(activeTransactions, profile) {
        computeSummary(activeTransactions, profile)
    }
    val sixMonthChart = remember(activeTransactions) {
        computeSixMonthChart(activeTransactions)
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.background
                    ),
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Image(
                                painter = painterResource(id = R.drawable.img_khuchra_logo),
                                contentDescription = stringResource(R.string.cd_app_logo),
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = tr("খুচরা হিসাব", "Khuchra Hishab"),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${profile.fullName} • ${FormatUtils.formatDigits(profile.mobileNumber, lang)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    },
                    actions = {
                        // Quick Bangla / English Toggle Pill
                        Surface(
                            onClick = onToggleLanguage,
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                            modifier = Modifier
                                .padding(end = 2.dp)
                                .testTag("topbar_language_toggle")
                        ) {
                            Text(
                                text = if (lang == AppLanguage.BN) "EN" else "বাংলা",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        // Quick Light (Day) / Dark (Night) Toggle
                        IconButton(
                            onClick = onToggleLightDark,
                            modifier = Modifier.testTag("topbar_theme_toggle")
                        ) {
                            Icon(
                                imageVector = if (isDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                contentDescription = tr(
                                    if (isDarkTheme) "লাইট / ডে মোড চালু করুন" else "ডার্ক / নাইট মোড চালু করুন",
                                    if (isDarkTheme) "Switch to Light / Day mode" else "Switch to Dark / Night mode"
                                ),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        // Lock App Button
                        IconButton(
                            onClick = onLockApp,
                            modifier = Modifier.testTag("topbar_lock_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lock,
                                contentDescription = stringResource(R.string.cd_lock_app),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        trashCount = trashedTransactions.size
                                    )
                                },
                                label = { Text(tab.label(lang), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (currentTab == AppTab.TODAY || currentTab == AppTab.HISTORY) {
                    FloatingActionButton(
                        onClick = {
                            editingEntry = null
                            editorInitialType = TransactionType.EXPENSE
                            showEditorSheet = true
                        },
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.testTag("fab_add_transaction")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = stringResource(R.string.cd_add_expense)
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    TabIconWithBadge(
                                        tab = tab,
                                        selected = selected,
                                        trashCount = trashedTransactions.size
                                    )
                                },
                                label = { Text(tab.label(lang), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                modifier = Modifier.testTag("rail_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    when (transactionsState) {
                        is UiState.Loading -> FullScreenLoading(tr("হিসাব লোড হচ্ছে...", "Loading ledger..."))
                        is UiState.Error -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = transactionsState.message,
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                        }
                        is UiState.Success -> {
                            when (currentTab) {
                                AppTab.TODAY -> HomeScreen(
                                    profile = profile,
                                    summary = summary,
                                    activeTransactions = activeTransactions,
                                    onAddExpenseClick = {
                                        editingEntry = null
                                        editorInitialType = TransactionType.EXPENSE
                                        showEditorSheet = true
                                    },
                                    onAddIncomeClick = {
                                        editingEntry = null
                                        editorInitialType = TransactionType.INCOME
                                        showEditorSheet = true
                                    },
                                    onEditTransaction = { entry ->
                                        editingEntry = entry
                                        editorInitialType = entry.parsedType()
                                        showEditorSheet = true
                                    },
                                    onDeleteTransaction = { entry ->
                                        onMoveToTrash(entry.id)
                                    }
                                )

                                AppTab.HISTORY -> HistoryScreen(
                                    activeTransactions = activeTransactions,
                                    sixMonthChart = sixMonthChart,
                                    computeBreakdown = computeBreakdown,
                                    onEditTransaction = { entry ->
                                        editingEntry = entry
                                        editorInitialType = entry.parsedType()
                                        showEditorSheet = true
                                    },
                                    onDeleteTransaction = { entry ->
                                        onMoveToTrash(entry.id)
                                    }
                                )

                                AppTab.RECOVERY -> RecoveryScreen(
                                    profile = profile,
                                    supportConfig = supportConfig,
                                    trashedTransactions = trashedTransactions,
                                    myRecoveryRequests = myRecoveryRequests,
                                    isBusy = isBusy,
                                    onRestoreTransaction = onRestoreFromTrash,
                                    onPermanentDelete = onPermanentDelete,
                                    onSubmitRecovery = onSubmitRecovery
                                )

                                AppTab.PROFILE -> ProfileAndAdminScreen(
                                    profile = profile,
                                    userEmail = userEmailLabel,
                                    isVerifiedAdmin = isVerifiedAdmin,
                                    supportConfig = supportConfig,
                                    adminRecoveryRequests = adminRecoveryRequests,
                                    isBusy = isBusy,
                                    currentLanguage = currentLanguage,
                                    currentThemeMode = currentThemeMode,
                                    onSelectLanguage = onSelectLanguage,
                                    onSelectThemeMode = onSelectThemeMode,
                                    onUpdateProfile = onUpdateProfile,
                                    onChangePin = onChangePin,
                                    onSaveAdminConfig = onSaveAdminConfig,
                                    onResolveRequest = onResolveRequest,
                                    onLockApp = onLockApp,
                                    onSignOut = onSignOut
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditorSheet) {
        TransactionEditorSheet(
            initialType = editorInitialType,
            accountType = profile.parsedAccountType(),
            editingEntry = editingEntry,
            isBusy = isBusy,
            onDismiss = {
                showEditorSheet = false
                editingEntry = null
            },
            onSave = { existingId, type, bucket, category, amount, note, millis, onError ->
                onSaveTransaction(
                    existingId,
                    type,
                    bucket,
                    category,
                    amount,
                    note,
                    millis,
                    {
                        showEditorSheet = false
                        editingEntry = null
                    },
                    onError
                )
            }
        )
    }
}

@Composable
private fun TabIconWithBadge(
    tab: AppTab,
    selected: Boolean,
    trashCount: Int
) {
    val lang = LocalAppLanguage.current
    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
    if (tab == AppTab.RECOVERY && trashCount > 0) {
        BadgedBox(
            badge = {
                Badge {
                    Text(FormatUtils.formatDigits(trashCount.toString(), lang))
                }
            }
        ) {
            Icon(icon, contentDescription = tab.label(lang))
        }
    } else {
        Icon(icon, contentDescription = tab.label(lang))
    }
}

@Composable
private fun FullScreenLoading(message: String) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator()
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun FullScreenError(
    message: String,
    onSignOut: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = tr("ডাটাবেস সংযোগে সমস্যা হয়েছে", "Database connection issue"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onSignOut) {
                Text(tr("আবার সাইন-ইন করুন", "Sign In Again"))
            }
        }
    }
}

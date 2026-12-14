package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountType
import com.example.data.BOOTSTRAPPED_ADMIN_EMAIL
import com.example.data.ExpenseBucket
import com.example.data.FormatUtils
import com.example.data.LedgerCategory
import com.example.data.LedgerRepository
import com.example.data.PinSecurity
import com.example.data.RecoveryRequest
import com.example.data.RecoveryRequestType
import com.example.data.RecoveryStatus
import com.example.data.SupportConfig
import com.example.data.TransactionEntry
import com.example.data.TransactionType
import com.example.data.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class MonthlyChartPoint(
    val monthKey: String,
    val shortLabelBn: String,
    val totalIncome: Double,
    val totalExpense: Double
)

data class CategoryBreakdownItem(
    val category: LedgerCategory,
    val totalAmount: Double,
    val fraction: Float
)

data class DashboardSummary(
    val todayExpense: Double = 0.0,
    val todayIncome: Double = 0.0,
    val todayCount: Int = 0,
    val monthIncome: Double = 0.0,
    val monthExpense: Double = 0.0,
    val monthHouseholdExpense: Double = 0.0,
    val monthPersonalAndDailyExpense: Double = 0.0,
    val monthBusinessExpense: Double = 0.0,
    val remainingBalance: Double = 0.0
)

class LedgerViewModel(
    private val repository: LedgerRepository,
    val currentUserId: String,
    val currentUserEmail: String?,
    val currentUserEmailVerified: Boolean,
    val currentUserDisplayName: String?
) : ViewModel() {

    val isVerifiedAdmin: Boolean =
        currentUserEmail.equals(BOOTSTRAPPED_ADMIN_EMAIL, ignoreCase = true) &&
            currentUserEmailVerified

    private val _pinUnlocked = MutableStateFlow(false)
    val pinUnlocked: StateFlow<Boolean> = _pinUnlocked.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreErrorOrRethrow(error)
            Log.w(TAG, "Error observing profile", firestoreError)
            emit(UiState.Error(firestoreError.message ?: "প্রোফাইল লোড করা যায়নি"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val transactionsState: StateFlow<UiState<List<TransactionEntry>>> =
        repository.observeTransactions(currentUserId)
            .map<List<TransactionEntry>, UiState<List<TransactionEntry>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = unwrapFirestoreErrorOrRethrow(error)
                Log.w(TAG, "Error observing transactions", firestoreError)
                emit(UiState.Error(firestoreError.message ?: "হিসাব লোড করা যায়নি"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = UiState.Loading
            )

    val supportConfigState: StateFlow<SupportConfig> =
        repository.observeSupportConfig(currentUserId)
            .catch { error ->
                val firestoreError = unwrapFirestoreErrorOrRethrow(error)
                Log.w(TAG, "Error observing support config", firestoreError)
                emit(SupportConfig())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = SupportConfig()
            )

    val myRecoveryRequestsState: StateFlow<List<RecoveryRequest>> =
        repository.observeMyRecoveryRequests(currentUserId)
            .catch { error ->
                val firestoreError = unwrapFirestoreErrorOrRethrow(error)
                Log.w(TAG, "Error observing my recovery requests", firestoreError)
                emit(emptyList())
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )

    val adminRecoveryRequestsState: StateFlow<List<RecoveryRequest>> =
        if (isVerifiedAdmin) {
            repository.observeAllRecoveryRequestsForAdmin(currentUserId)
                .catch { error ->
                    val firestoreError = unwrapFirestoreErrorOrRethrow(error)
                    Log.w(TAG, "Error observing admin recovery requests", firestoreError)
                    emit(emptyList())
                }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                    initialValue = emptyList()
                )
        } else {
            flowOf(emptyList<RecoveryRequest>()).stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
                initialValue = emptyList()
            )
        }

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun lockApp() {
        _pinUnlocked.value = false
    }

    fun verifyPinAndUnlock(profile: UserProfile, enteredMobile: String, enteredPin: String): String? {
        val cleanPhone = PinSecurity.normalizeDigits(enteredMobile.trim())
        val cleanPin = PinSecurity.normalizeDigits(enteredPin.trim())
        if (cleanPhone.isNotEmpty() && cleanPhone != profile.mobileNumber) {
            return "মোবাইল নাম্বার মিলছে না।"
        }
        if (!PinSecurity.isValidSixDigitPin(cleanPin)) {
            return "৬ সংখ্যার সঠিক পিন দিন।"
        }
        return if (PinSecurity.verifyPin(cleanPin, profile.pinSalt, profile.pinHash)) {
            _pinUnlocked.value = true
            null
        } else {
            "পিন সঠিক নয়। আবার চেষ্টা করুন অথবা অ্যাডমিনের সহায়তা নিন।"
        }
    }

    fun createProfileAndUnlock(
        fullName: String,
        mobileNumber: String,
        accountType: AccountType,
        monthlyBudget: Double,
        sixDigitPin: String,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createUserProfile(
                fullName = fullName,
                mobileNumber = mobileNumber,
                accountType = accountType,
                monthlyBudget = monthlyBudget,
                sixDigitPin = sixDigitPin
            )
            _isBusy.value = false
            result.onSuccess {
                _pinUnlocked.value = true
                _statusBanner.value = "আপনার খুচরা হিসাব অ্যাকাউন্ট তৈরি হয়েছে!"
            }.onFailure { err ->
                onError(err.localizedMessage ?: "প্রোফাইল সেভ করা যায়নি।")
            }
        }
    }

    fun resetPinAfterAdminApproval(newSixDigitPin: String, onError: (String) -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateSixDigitPin(newSixDigitPin)
            _isBusy.value = false
            result.onSuccess {
                _pinUnlocked.value = true
                _statusBanner.value = "নতুন ৬ সংখ্যার পিন সেট হয়েছে!"
            }.onFailure { err ->
                onError(err.localizedMessage ?: "পিন আপডেট করা যায়নি।")
            }
        }
    }

    fun changePin(
        profile: UserProfile,
        currentPin: String,
        newPin: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val cleanCurrent = PinSecurity.normalizeDigits(currentPin.trim())
        val cleanNew = PinSecurity.normalizeDigits(newPin.trim())
        if (!PinSecurity.verifyPin(cleanCurrent, profile.pinSalt, profile.pinHash)) {
            onResult(false, "বর্তমান ৬ সংখ্যার পিন সঠিক নয়।")
            return
        }
        if (!PinSecurity.isValidSixDigitPin(cleanNew)) {
            onResult(false, "নতুন পিন অবশ্যই ৬ সংখ্যার হতে হবে।")
            return
        }
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateSixDigitPin(cleanNew)
            _isBusy.value = false
            res.onSuccess {
                onResult(true, "পিন সফলভাবে পরিবর্তন হয়েছে।")
                _statusBanner.value = "আপনার ৬ সংখ্যার পিন পরিবর্তন হয়েছে।"
            }.onFailure { err ->
                onResult(false, err.localizedMessage ?: "পিন পরিবর্তন ব্যর্থ হয়েছে।")
            }
        }
    }

    fun updateProfileDetails(
        fullName: String,
        mobileNumber: String,
        accountType: AccountType,
        monthlyBudget: Double
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.updateUserProfile(
                fullName = fullName,
                mobileNumber = mobileNumber,
                accountType = accountType,
                monthlyBudget = monthlyBudget
            )
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = "প্রোফাইল আপডেট হয়েছে।"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "আপডেট ব্যর্থ হয়েছে।"
            }
        }
    }

    fun saveTransaction(
        existingId: String?,
        type: TransactionType,
        bucket: ExpenseBucket,
        category: LedgerCategory,
        amount: Double,
        note: String,
        entryDateMillis: Long,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = if (existingId.isNullOrBlank()) {
                repository.addTransaction(type, bucket, category, amount, note, entryDateMillis)
            } else {
                repository.updateTransaction(existingId, type, bucket, category, amount, note, entryDateMillis)
            }
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = if (existingId.isNullOrBlank()) {
                    if (type == TransactionType.EXPENSE) "খরচ সংরক্ষিত হয়েছে।" else "টাকা যোগ করা হয়েছে।"
                } else {
                    "হিসাব সংশোধন করা হয়েছে।"
                }
                onSuccess()
            }.onFailure { err ->
                onError(err.localizedMessage ?: "হিসাব সংরক্ষণ ব্যর্থ হয়েছে।")
            }
        }
    }

    fun moveTransactionToTrash(transactionId: String) {
        viewModelScope.launch {
            val res = repository.setTransactionDeleted(transactionId, deleted = true)
            res.onSuccess {
                _statusBanner.value = "হিসাবটি রিকভারি বিনে রাখা হয়েছে (চাইলে ফিরিয়ে আনতে পারবেন)।"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "মুছে ফেলা যায়নি।"
            }
        }
    }

    fun restoreTransactionFromTrash(transactionId: String) {
        viewModelScope.launch {
            val res = repository.setTransactionDeleted(transactionId, deleted = false)
            res.onSuccess {
                _statusBanner.value = "হিসাবটি আবার ফিরিয়ে আনা হয়েছে!"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "ফিরিয়ে আনা যায়নি।"
            }
        }
    }

    fun permanentlyDeleteTransaction(transactionId: String) {
        viewModelScope.launch {
            val res = repository.permanentlyDeleteTransaction(transactionId)
            res.onSuccess {
                _statusBanner.value = "হিসাবটি স্থায়ীভাবে মুছে ফেলা হয়েছে।"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "স্থায়ীভাবে মোছা যায়নি।"
            }
        }
    }

    fun submitRecoveryRequest(
        userName: String,
        mobileNumber: String,
        requestType: RecoveryRequestType,
        message: String,
        onDone: (Boolean, String) -> Unit
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.submitRecoveryRequest(userName, mobileNumber, requestType, message)
            _isBusy.value = false
            res.onSuccess {
                onDone(true, "অ্যাডমিনের কাছে আপনার অনুরোধ পাঠানো হয়েছে।")
                _statusBanner.value = "রিকভারি অনুরোধ পাঠানো হয়েছে।"
            }.onFailure { err ->
                onDone(false, err.localizedMessage ?: "অনুরোধ পাঠানো যায়নি।")
            }
        }
    }

    fun saveAdminSupportConfig(
        adminName: String,
        adminPhone: String,
        recoveryMessage: String
    ) {
        if (!isVerifiedAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.saveAdminSupportConfig(adminName, adminPhone, recoveryMessage)
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = "অ্যাডমিন সাপোর্ট নাম্বার সেভ হয়েছে! সব ব্যবহারকারী এখন এই নাম্বার দেখতে পাবেন।"
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "সেভ করা যায়নি।"
            }
        }
    }

    fun resolveRecoveryRequest(
        request: RecoveryRequest,
        status: RecoveryStatus,
        adminNote: String,
        approvePinReset: Boolean
    ) {
        if (!isVerifiedAdmin) return
        viewModelScope.launch {
            _isBusy.value = true
            val res = repository.resolveRecoveryRequestAsAdmin(
                request = request,
                newStatus = status,
                adminNote = adminNote,
                alsoApprovePinReset = approvePinReset
            )
            _isBusy.value = false
            res.onSuccess {
                _statusBanner.value = if (approvePinReset) {
                    "পিন রিসেট অনুমোদন ও অনুরোধ সমাধান করা হয়েছে।"
                } else {
                    "অনুরোধ আপডেট করা হয়েছে।"
                }
            }.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "আপডেট ব্যর্থ হয়েছে।"
            }
        }
    }

    fun computeDashboardSummary(
        activeTransactions: List<TransactionEntry>,
        profile: UserProfile?
    ): DashboardSummary {
        val currentMonth = FormatUtils.currentMonthKey()
        var todayExpense = 0.0
        var todayIncome = 0.0
        var todayCount = 0
        var monthIncome = 0.0
        var monthExpense = 0.0
        var monthHousehold = 0.0
        var monthPersonalDaily = 0.0
        var monthBusiness = 0.0

        for (tx in activeTransactions) {
            val isExpense = tx.parsedType() == TransactionType.EXPENSE
            if (FormatUtils.isToday(tx.entryDateMillis)) {
                todayCount++
                if (isExpense) todayExpense += tx.amount else todayIncome += tx.amount
            }
            if (tx.monthKey == currentMonth) {
                if (isExpense) {
                    monthExpense += tx.amount
                    when (tx.parsedBucket()) {
                        ExpenseBucket.HOUSEHOLD -> monthHousehold += tx.amount
                        ExpenseBucket.BUSINESS -> monthBusiness += tx.amount
                        ExpenseBucket.DAILY, ExpenseBucket.PERSONAL -> monthPersonalDaily += tx.amount
                    }
                } else {
                    monthIncome += tx.amount
                }
            }
        }

        val effectiveMonthFunds = if (monthIncome > 0.0) {
            monthIncome
        } else {
            profile?.monthlyBudget ?: 0.0
        }

        return DashboardSummary(
            todayExpense = todayExpense,
            todayIncome = todayIncome,
            todayCount = todayCount,
            monthIncome = monthIncome,
            monthExpense = monthExpense,
            monthHouseholdExpense = monthHousehold,
            monthPersonalAndDailyExpense = monthPersonalDaily,
            monthBusinessExpense = monthBusiness,
            remainingBalance = effectiveMonthFunds - monthExpense
        )
    }

    fun computeSixMonthChart(activeTransactions: List<TransactionEntry>): List<MonthlyChartPoint> {
        val monthKeys = FormatUtils.lastSixMonthKeys().reversed()
        val byMonth = activeTransactions.groupBy { it.monthKey }
        return monthKeys.map { key ->
            val list = byMonth[key].orEmpty()
            val inc = list.filter { it.parsedType() == TransactionType.INCOME }.sumOf { it.amount }
            val exp = list.filter { it.parsedType() == TransactionType.EXPENSE }.sumOf { it.amount }
            MonthlyChartPoint(
                monthKey = key,
                shortLabelBn = FormatUtils.formatMonthKeyBn(key, shortLabel = true),
                totalIncome = inc,
                totalExpense = exp
            )
        }
    }

    fun computeCategoryBreakdown(
        monthTransactions: List<TransactionEntry>
    ): List<CategoryBreakdownItem> {
        val expenses = monthTransactions.filter { it.parsedType() == TransactionType.EXPENSE }
        val total = expenses.sumOf { it.amount }
        if (total <= 0.0) return emptyList()
        return expenses
            .groupBy { it.parsedCategory() }
            .map { (cat, list) ->
                val sum = list.sumOf { it.amount }
                CategoryBreakdownItem(
                    category = cat,
                    totalAmount = sum,
                    fraction = (sum / total).toFloat().coerceIn(0f, 1f)
                )
            }
            .sortedByDescending { it.totalAmount }
    }

    private fun unwrapFirestoreErrorOrRethrow(error: Throwable): Throwable {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        return firestoreError ?: error
    }

    private companion object {
        const val TAG = "LedgerVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}

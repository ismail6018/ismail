package com.example.viewmodel

import androidx.lifecycle.ViewModel
import com.example.data.AccountType
import com.example.data.ExpenseBucket
import com.example.data.FormatUtils
import com.example.data.LedgerCategory
import com.example.data.LocalLedgerStore
import com.example.data.PinSecurity
import com.example.data.RecoveryRequest
import com.example.data.RecoveryRequestType
import com.example.data.RecoveryStatus
import com.example.data.SupportConfig
import com.example.data.TransactionEntry
import com.example.data.TransactionType
import com.example.data.UserProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.UUID

class LocalLedgerViewModel(
    private val store: LocalLedgerStore
) : ViewModel() {

    private val _profile = MutableStateFlow<UserProfile?>(store.loadProfile())
    val profile: StateFlow<UserProfile?> = _profile.asStateFlow()

    private val _transactions = MutableStateFlow<List<TransactionEntry>>(store.loadTransactions())
    val transactions: StateFlow<List<TransactionEntry>> = _transactions.asStateFlow()

    private val _supportConfig = MutableStateFlow<SupportConfig>(store.loadSupportConfig())
    val supportConfig: StateFlow<SupportConfig> = _supportConfig.asStateFlow()

    private val _recoveryRequests = MutableStateFlow<List<RecoveryRequest>>(store.loadRecoveryRequests())
    val recoveryRequests: StateFlow<List<RecoveryRequest>> = _recoveryRequests.asStateFlow()

    private val _pinUnlocked = MutableStateFlow(false)
    val pinUnlocked: StateFlow<Boolean> = _pinUnlocked.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    fun clearStatusBanner() {
        _statusBanner.value = null
    }

    fun lockApp() {
        _pinUnlocked.value = false
    }

    fun createProfileAndUnlock(
        fullName: String,
        mobileNumber: String,
        accountType: AccountType,
        monthlyBudget: Double,
        sixDigitPin: String,
        onError: (String) -> Unit
    ) {
        val cleanName = fullName.trim().take(80)
        val cleanPhone = PinSecurity.normalizeDigits(mobileNumber.trim()).take(20)
        val cleanPin = PinSecurity.normalizeDigits(sixDigitPin.trim())
        if (cleanName.isEmpty()) {
            onError("আপনার নাম লিখুন।")
            return
        }
        if (cleanPhone.length < 6) {
            onError("সঠিক মোবাইল নাম্বার দিন।")
            return
        }
        if (!PinSecurity.isValidSixDigitPin(cleanPin)) {
            onError("পাসওয়ার্ড অবশ্যই ৬ সংখ্যার হতে হবে।")
            return
        }
        val salt = PinSecurity.generateSalt()
        val hash = PinSecurity.hashPin(cleanPin, salt)
        val newProfile = UserProfile(
            id = LocalLedgerStore.LOCAL_USER_ID,
            userId = LocalLedgerStore.LOCAL_USER_ID,
            fullName = cleanName,
            mobileNumber = cleanPhone,
            accountType = accountType.name,
            monthlyBudget = monthlyBudget.coerceIn(0.0, 100_000_000.0),
            pinHash = hash,
            pinSalt = salt,
            pinResetApproved = false
        )
        store.saveProfile(newProfile)
        _profile.value = newProfile
        _pinUnlocked.value = true
        _statusBanner.value = "আপনার খুচরা হিসাব অ্যাকাউন্ট তৈরি হয়েছে!"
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
            "পিন সঠিক নয়। আবার চেষ্টা করুন।"
        }
    }

    fun updateProfileDetails(
        fullName: String,
        mobileNumber: String,
        accountType: AccountType,
        monthlyBudget: Double
    ) {
        val current = _profile.value ?: return
        val updated = current.copy(
            fullName = fullName.trim().take(80).ifEmpty { current.fullName },
            mobileNumber = PinSecurity.normalizeDigits(mobileNumber.trim()).take(20).ifEmpty { current.mobileNumber },
            accountType = accountType.name,
            monthlyBudget = monthlyBudget.coerceIn(0.0, 100_000_000.0)
        )
        store.saveProfile(updated)
        _profile.value = updated
        _statusBanner.value = "প্রোফাইল আপডেট হয়েছে।"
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
        val salt = PinSecurity.generateSalt()
        val hash = PinSecurity.hashPin(cleanNew, salt)
        val updated = profile.copy(pinHash = hash, pinSalt = salt, pinResetApproved = false)
        store.saveProfile(updated)
        _profile.value = updated
        onResult(true, "পিন সফলভাবে পরিবর্তন হয়েছে।")
        _statusBanner.value = "আপনার ৬ সংখ্যার পিন পরিবর্তন হয়েছে।"
    }

    fun resetPinAfterAdminApproval(newSixDigitPin: String, onError: (String) -> Unit) {
        val current = _profile.value ?: return
        val cleanNew = PinSecurity.normalizeDigits(newSixDigitPin.trim())
        if (!PinSecurity.isValidSixDigitPin(cleanNew)) {
            onError("নতুন পিন অবশ্যই ৬ সংখ্যার হতে হবে।")
            return
        }
        val salt = PinSecurity.generateSalt()
        val hash = PinSecurity.hashPin(cleanNew, salt)
        val updated = current.copy(pinHash = hash, pinSalt = salt, pinResetApproved = false)
        store.saveProfile(updated)
        _profile.value = updated
        _pinUnlocked.value = true
        _statusBanner.value = "নতুন ৬ সংখ্যার পিন সেট হয়েছে!"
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
        if (amount <= 0.0 || amount > 100_000_000.0) {
            onError("সঠিক টাকার পরিমাণ লিখুন।")
            return
        }
        val currentList = _transactions.value.toMutableList()
        if (existingId.isNullOrBlank()) {
            val newTx = TransactionEntry(
                id = UUID.randomUUID().toString().replace("-", ""),
                userId = LocalLedgerStore.LOCAL_USER_ID,
                type = type.name,
                bucket = bucket.name,
                category = category.name,
                amount = amount,
                note = note.trim().take(200),
                monthKey = FormatUtils.monthKeyFromMillis(entryDateMillis),
                entryDateMillis = entryDateMillis,
                deleted = false
            )
            currentList.add(0, newTx)
            _statusBanner.value = if (type == TransactionType.EXPENSE) "খরচ সংরক্ষিত হয়েছে।" else "টাকা যোগ করা হয়েছে।"
        } else {
            val idx = currentList.indexOfFirst { it.id == existingId }
            if (idx >= 0) {
                currentList[idx] = currentList[idx].copy(
                    type = type.name,
                    bucket = bucket.name,
                    category = category.name,
                    amount = amount,
                    note = note.trim().take(200),
                    monthKey = FormatUtils.monthKeyFromMillis(entryDateMillis),
                    entryDateMillis = entryDateMillis
                )
            }
            _statusBanner.value = "হিসাব সংশোধন করা হয়েছে।"
        }
        val sorted = currentList.sortedByDescending { it.entryDateMillis }
        store.saveTransactions(sorted)
        _transactions.value = sorted
        onSuccess()
    }

    fun setTransactionDeleted(transactionId: String, deleted: Boolean) {
        val updated = _transactions.value.map { tx ->
            if (tx.id == transactionId) tx.copy(deleted = deleted) else tx
        }
        store.saveTransactions(updated)
        _transactions.value = updated
        _statusBanner.value = if (deleted) {
            "হিসাবটি রিকভারি বিনে রাখা হয়েছে (চাইলে ফিরিয়ে আনতে পারবেন)।"
        } else {
            "হিসাবটি আবার ফিরিয়ে আনা হয়েছে!"
        }
    }

    fun permanentlyDeleteTransaction(transactionId: String) {
        val updated = _transactions.value.filterNot { it.id == transactionId }
        store.saveTransactions(updated)
        _transactions.value = updated
        _statusBanner.value = "হিসাবটি স্থায়ীভাবে মুছে ফেলা হয়েছে।"
    }

    fun saveAdminSupportConfig(adminName: String, adminPhone: String, recoveryMessage: String) {
        val cleanPhone = PinSecurity.normalizeDigits(adminPhone.trim()).take(20)
        val updated = SupportConfig(
            id = "support",
            adminName = adminName.trim().take(80).ifEmpty { "অ্যাডমিন (খুচরা হিসাব)" },
            adminPhone = cleanPhone,
            recoveryMessage = recoveryMessage.trim().take(300),
            updatedBy = LocalLedgerStore.LOCAL_USER_ID
        )
        store.saveSupportConfig(updated)
        _supportConfig.value = updated
        _statusBanner.value = "অ্যাডমিন সাপোর্ট নাম্বার সেভ হয়েছে!"
    }

    fun submitRecoveryRequest(
        userName: String,
        mobileNumber: String,
        requestType: RecoveryRequestType,
        message: String,
        onDone: (Boolean, String) -> Unit
    ) {
        val req = RecoveryRequest(
            id = UUID.randomUUID().toString().replace("-", ""),
            userId = LocalLedgerStore.LOCAL_USER_ID,
            userName = userName.trim().take(80).ifEmpty { "ব্যবহারকারী" },
            mobileNumber = PinSecurity.normalizeDigits(mobileNumber.trim()).take(20),
            requestType = requestType.name,
            message = message.trim().take(300),
            status = RecoveryStatus.PENDING.name,
            adminNote = ""
        )
        val updated = listOf(req) + _recoveryRequests.value
        store.saveRecoveryRequests(updated)
        _recoveryRequests.value = updated
        onDone(true, "অনুরোধ সংরক্ষিত হয়েছে।")
        _statusBanner.value = "রিকভারি অনুরোধ জমা হয়েছে।"
    }

    fun resolveRecoveryRequest(
        request: RecoveryRequest,
        status: RecoveryStatus,
        adminNote: String,
        approvePinReset: Boolean
    ) {
        if (approvePinReset) {
            val current = _profile.value
            if (current != null) {
                val resetProfile = current.copy(pinHash = "", pinResetApproved = true)
                store.saveProfile(resetProfile)
                _profile.value = resetProfile
            }
        }
        val updated = _recoveryRequests.value.map { item ->
            if (item.id == request.id) {
                item.copy(status = status.name, adminNote = adminNote.trim().take(200))
            } else {
                item
            }
        }
        store.saveRecoveryRequests(updated)
        _recoveryRequests.value = updated
        _statusBanner.value = "অনুরোধ সমাধান করা হয়েছে।"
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

        val effectiveMonthFunds = if (monthIncome > 0.0) monthIncome else (profile?.monthlyBudget ?: 0.0)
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
}

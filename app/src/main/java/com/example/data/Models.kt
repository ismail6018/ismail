package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.security.MessageDigest
import java.security.SecureRandom

const val BOOTSTRAPPED_ADMIN_EMAIL = "ismail.fahim100@gmail.com"

enum class AccountType(
    val labelBn: String,
    val labelEn: String,
    val subtitleBn: String,
    val subtitleEn: String
) {
    JOB(
        labelBn = "চাকরিজীবী",
        labelEn = "Job Holder",
        subtitleBn = "মাসিক বেতন, সংসার ও নিজের খরচ হিসাব",
        subtitleEn = "Track monthly salary, household & personal expenses"
    ),
    BUSINESS(
        labelBn = "ব্যবসায়ী",
        labelEn = "Business Owner",
        subtitleBn = "ব্যবসা থেকে সংসারের বাজেট ও দৈনন্দিন খরচ",
        subtitleEn = "Track household budget & daily business/family spending"
    ),
    GENERAL(
        labelBn = "সাধারণ হিসাব",
        labelEn = "General",
        subtitleBn = "প্রতিদিনের খুচরা খরচ ও জমার হিসাব",
        subtitleEn = "Simple daily petty expense & income ledger"
    );

    fun label(lang: AppLanguage): String = lang.pick(labelBn, labelEn)
    fun subtitle(lang: AppLanguage): String = lang.pick(subtitleBn, subtitleEn)

    companion object {
        fun fromRaw(raw: String?): AccountType =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

enum class TransactionType(val labelBn: String, val labelEn: String) {
    EXPENSE("খরচ", "Expense"),
    INCOME("আয় / টাকা যোগ", "Income / Add Money");

    fun label(lang: AppLanguage): String = lang.pick(labelBn, labelEn)

    companion object {
        fun fromRaw(raw: String?): TransactionType =
            entries.firstOrNull { it.name == raw } ?: EXPENSE
    }
}

enum class ExpenseBucket(val labelBn: String, val labelEn: String) {
    DAILY("খুচরা খরচ", "Daily Petty"),
    HOUSEHOLD("সংসার খরচ", "Household"),
    PERSONAL("নিজের খরচ", "Personal"),
    BUSINESS("ব্যবসা খরচ", "Business");

    fun label(lang: AppLanguage): String = lang.pick(labelBn, labelEn)

    companion object {
        fun fromRaw(raw: String?): ExpenseBucket =
            entries.firstOrNull { it.name == raw } ?: DAILY
    }
}

enum class LedgerCategory(
    val labelBn: String,
    val labelEn: String,
    val forIncome: Boolean = false
) {
    BAZAR("বাজার ও খাবার", "Groceries & Food"),
    HOUSEHOLD("সংসার ও বাসাভাড়া", "Household & Rent"),
    TRANSPORT("যাতায়াত ও ভাড়া", "Transport & Fare"),
    BILLS("বিল ও রিচার্জ", "Bills & Recharge"),
    PERSONAL("ব্যক্তিগত ও নাস্তা", "Personal & Snacks"),
    HEALTH("চিকিৎসা ও ওষুধ", "Medical & Health"),
    EDUCATION("পড়াশোনা ও পরিবার", "Education & Family"),
    BUSINESS_EXPENSE("দোকান / ব্যবসা খরচ", "Shop / Business Cost"),
    OTHER_EXPENSE("অন্যান্য খরচ", "Other Expense"),
    SALARY("মাসিক বেতন", "Monthly Salary", forIncome = true),
    BUSINESS_INCOME("ব্যবসার আয় / উত্তোলন", "Business Income", forIncome = true),
    HOUSEHOLD_BUDGET("সংসারের জন্য বরাদ্দ", "Household Budget", forIncome = true),
    EXTRA_INCOME("অতিরিক্ত আয় / বোনাস", "Extra Income / Bonus", forIncome = true);

    fun label(lang: AppLanguage): String = lang.pick(labelBn, labelEn)

    companion object {
        val expenseCategories: List<LedgerCategory> = entries.filter { !it.forIncome }
        val incomeCategories: List<LedgerCategory> = entries.filter { it.forIncome }

        fun fromRaw(raw: String?): LedgerCategory =
            entries.firstOrNull { it.name == raw } ?: OTHER_EXPENSE
    }
}

enum class RecoveryRequestType(val labelBn: String, val labelEn: String) {
    PIN_RESET("৬ সংখ্যার পিন ভুলে গেছি", "Forgot 6-Digit PIN"),
    DATA_RECOVERY("মুছে যাওয়া হিসাব ফেরত চাই", "Recover Deleted Records"),
    OTHER("অন্যান্য সহায়তা", "Other Support");

    fun label(lang: AppLanguage): String = lang.pick(labelBn, labelEn)

    companion object {
        fun fromRaw(raw: String?): RecoveryRequestType =
            entries.firstOrNull { it.name == raw } ?: PIN_RESET
    }
}

enum class RecoveryStatus(val labelBn: String, val labelEn: String) {
    PENDING("অপেক্ষমাণ", "Pending"),
    RESOLVED("সমাধান হয়েছে", "Resolved"),
    REJECTED("বাতিল", "Rejected");

    fun label(lang: AppLanguage): String = lang.pick(labelBn, labelEn)

    companion object {
        fun fromRaw(raw: String?): RecoveryStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val mobileNumber: String = "",
    val accountType: String = AccountType.JOB.name,
    val monthlyBudget: Double = 0.0,
    val pinHash: String = "",
    val pinSalt: String = "",
    val pinResetApproved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedAccountType(): AccountType = AccountType.fromRaw(accountType)
}

@Keep
@IgnoreExtraProperties
data class TransactionEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val type: String = TransactionType.EXPENSE.name,
    val bucket: String = ExpenseBucket.DAILY.name,
    val category: String = LedgerCategory.BAZAR.name,
    val amount: Double = 0.0,
    val note: String = "",
    val monthKey: String = "",
    val entryDateMillis: Long = 0L,
    val deleted: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedType(): TransactionType = TransactionType.fromRaw(type)
    fun parsedBucket(): ExpenseBucket = ExpenseBucket.fromRaw(bucket)
    fun parsedCategory(): LedgerCategory = LedgerCategory.fromRaw(category)
}

@Keep
@IgnoreExtraProperties
data class SupportConfig(
    @DocumentId val id: String = "",
    val adminName: String = "অ্যাডমিন (খুচরা হিসাব)",
    val adminPhone: String = "",
    val recoveryMessage: String = "পাসওয়ার্ড ভুলে গেলে বা কোনো হিসাব মুছে গেলে অ্যাডমিনের নাম্বারে যোগাযোগ করুন অথবা নিচে রিকভারি অনুরোধ পাঠান।",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RecoveryRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val mobileNumber: String = "",
    val requestType: String = RecoveryRequestType.PIN_RESET.name,
    val message: String = "",
    val status: String = RecoveryStatus.PENDING.name,
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedType(): RecoveryRequestType = RecoveryRequestType.fromRaw(requestType)
    fun parsedStatus(): RecoveryStatus = RecoveryStatus.fromRaw(status)
}

object PinSecurity {
    private val secureRandom = SecureRandom()

    fun isValidSixDigitPin(pin: String): Boolean =
        pin.length == 6 && pin.all { it in '0'..'9' }

    fun normalizeDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            when (ch) {
                in '০'..'৯' -> sb.append(('0'.code + (ch.code - '০'.code)).toChar())
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$salt:$pin:khuchra_hishab_v1".toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, salt: String, expectedHash: String): Boolean {
        if (expectedHash.length != 64 || salt.isBlank()) return false
        val computed = hashPin(pin, salt)
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            expectedHash.toByteArray(Charsets.UTF_8)
        )
    }
}

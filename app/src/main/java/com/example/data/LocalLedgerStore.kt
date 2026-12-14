package com.example.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class LocalLedgerStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun hasLocalProfile(): Boolean = !prefs.getString(KEY_PROFILE, null).isNullOrBlank()

    fun loadProfile(): UserProfile? {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            UserProfile(
                id = LOCAL_USER_ID,
                userId = LOCAL_USER_ID,
                fullName = obj.optString("fullName", ""),
                mobileNumber = obj.optString("mobileNumber", ""),
                accountType = obj.optString("accountType", AccountType.JOB.name),
                monthlyBudget = obj.optDouble("monthlyBudget", 0.0),
                pinHash = obj.optString("pinHash", ""),
                pinSalt = obj.optString("pinSalt", ""),
                pinResetApproved = obj.optBoolean("pinResetApproved", false)
            )
        } catch (_: Exception) {
            null
        }
    }

    fun saveProfile(profile: UserProfile) {
        val obj = JSONObject().apply {
            put("fullName", profile.fullName)
            put("mobileNumber", profile.mobileNumber)
            put("accountType", profile.accountType)
            put("monthlyBudget", profile.monthlyBudget)
            put("pinHash", profile.pinHash)
            put("pinSalt", profile.pinSalt)
            put("pinResetApproved", profile.pinResetApproved)
        }
        prefs.edit().putString(KEY_PROFILE, obj.toString()).apply()
    }

    fun loadTransactions(): List<TransactionEntry> {
        val raw = prefs.getString(KEY_TRANSACTIONS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        TransactionEntry(
                            id = obj.optString("id", ""),
                            userId = LOCAL_USER_ID,
                            type = obj.optString("type", TransactionType.EXPENSE.name),
                            bucket = obj.optString("bucket", ExpenseBucket.DAILY.name),
                            category = obj.optString("category", LedgerCategory.BAZAR.name),
                            amount = obj.optDouble("amount", 0.0),
                            note = obj.optString("note", ""),
                            monthKey = obj.optString("monthKey", FormatUtils.currentMonthKey()),
                            entryDateMillis = obj.optLong("entryDateMillis", System.currentTimeMillis()),
                            deleted = obj.optBoolean("deleted", false)
                        )
                    )
                }
            }.sortedByDescending { it.entryDateMillis }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveTransactions(items: List<TransactionEntry>) {
        val arr = JSONArray()
        items.forEach { tx ->
            arr.put(
                JSONObject().apply {
                    put("id", tx.id)
                    put("type", tx.type)
                    put("bucket", tx.bucket)
                    put("category", tx.category)
                    put("amount", tx.amount)
                    put("note", tx.note)
                    put("monthKey", tx.monthKey)
                    put("entryDateMillis", tx.entryDateMillis)
                    put("deleted", tx.deleted)
                }
            )
        }
        prefs.edit().putString(KEY_TRANSACTIONS, arr.toString()).apply()
    }

    fun loadSupportConfig(): SupportConfig {
        val raw = prefs.getString(KEY_SUPPORT_CONFIG, null) ?: return SupportConfig()
        return try {
            val obj = JSONObject(raw)
            SupportConfig(
                id = "support",
                adminName = obj.optString("adminName", "অ্যাডমিন (খুচরা হিসাব)"),
                adminPhone = obj.optString("adminPhone", ""),
                recoveryMessage = obj.optString(
                    "recoveryMessage",
                    "পাসওয়ার্ড ভুলে গেলে বা কোনো হিসাব মুছে গেলে অ্যাডমিনের নাম্বারে যোগাযোগ করুন।"
                ),
                updatedBy = LOCAL_USER_ID
            )
        } catch (_: Exception) {
            SupportConfig()
        }
    }

    fun saveSupportConfig(config: SupportConfig) {
        val obj = JSONObject().apply {
            put("adminName", config.adminName)
            put("adminPhone", config.adminPhone)
            put("recoveryMessage", config.recoveryMessage)
        }
        prefs.edit().putString(KEY_SUPPORT_CONFIG, obj.toString()).apply()
    }

    fun loadRecoveryRequests(): List<RecoveryRequest> {
        val raw = prefs.getString(KEY_RECOVERY_REQUESTS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        RecoveryRequest(
                            id = obj.optString("id", ""),
                            userId = LOCAL_USER_ID,
                            userName = obj.optString("userName", ""),
                            mobileNumber = obj.optString("mobileNumber", ""),
                            requestType = obj.optString("requestType", RecoveryRequestType.PIN_RESET.name),
                            message = obj.optString("message", ""),
                            status = obj.optString("status", RecoveryStatus.PENDING.name),
                            adminNote = obj.optString("adminNote", "")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveRecoveryRequests(items: List<RecoveryRequest>) {
        val arr = JSONArray()
        items.forEach { req ->
            arr.put(
                JSONObject().apply {
                    put("id", req.id)
                    put("userName", req.userName)
                    put("mobileNumber", req.mobileNumber)
                    put("requestType", req.requestType)
                    put("message", req.message)
                    put("status", req.status)
                    put("adminNote", req.adminNote)
                }
            )
        }
        prefs.edit().putString(KEY_RECOVERY_REQUESTS, arr.toString()).apply()
    }

    companion object {
        private const val PREFS_NAME = "khuchra_hishab_local_ledger"
        private const val KEY_PROFILE = "profile_json"
        private const val KEY_TRANSACTIONS = "transactions_json"
        private const val KEY_SUPPORT_CONFIG = "support_config_json"
        private const val KEY_RECOVERY_REQUESTS = "recovery_requests_json"
        const val LOCAL_USER_ID = "local_device_user"
    }
}

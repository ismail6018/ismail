package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LedgerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Google Sign-In required before accessing Firestore.")
        }
        return uid
    }

    private fun logStreamErrorIfSignedIn(
        error: Throwable,
        expectedUid: String,
        operationType: OperationType,
        path: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: error
        if (auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(toLog, operationType, path)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> {
        val path = "users/$userId"
        return db.collection("users").document(userId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                } else {
                    null
                }
            }
            .catch { error ->
                logStreamErrorIfSignedIn(error, userId, OperationType.GET, path)
                throw error
            }
    }

    fun observeTransactions(userId: String): Flow<List<TransactionEntry>> {
        val path = "users/$userId/transactions"
        return db.collection("users").document(userId).collection("transactions")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    TransactionEntry::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.entryDateMillis }
            }
            .catch { error ->
                logStreamErrorIfSignedIn(error, userId, OperationType.LIST, path)
                throw error
            }
    }

    fun observeSupportConfig(userId: String): Flow<SupportConfig> {
        val path = "app_config/support"
        return db.collection("app_config").document("support")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(
                        SupportConfig::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: SupportConfig()
                } else {
                    SupportConfig()
                }
            }
            .catch { error ->
                logStreamErrorIfSignedIn(error, userId, OperationType.GET, path)
                throw error
            }
    }

    fun observeMyRecoveryRequests(userId: String): Flow<List<RecoveryRequest>> {
        val path = "recovery_requests"
        return db.collection("recovery_requests")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    RecoveryRequest::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamErrorIfSignedIn(error, userId, OperationType.LIST, path)
                throw error
            }
    }

    fun observeAllRecoveryRequestsForAdmin(adminUid: String): Flow<List<RecoveryRequest>> {
        val path = "recovery_requests"
        return db.collection("recovery_requests")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    RecoveryRequest::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                logStreamErrorIfSignedIn(error, adminUid, OperationType.LIST, path)
                throw error
            }
    }

    suspend fun createUserProfile(
        fullName: String,
        mobileNumber: String,
        accountType: AccountType,
        monthlyBudget: Double,
        sixDigitPin: String
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val trimmedName = fullName.trim().take(80)
            val normalizedPhone = PinSecurity.normalizeDigits(mobileNumber.trim()).take(20)
            val normalizedPin = PinSecurity.normalizeDigits(sixDigitPin.trim())

            require(trimmedName.isNotEmpty()) { "নাম লিখুন।" }
            require(normalizedPhone.length in 6..20) { "সঠিক মোবাইল নাম্বার দিন।" }
            require(PinSecurity.isValidSixDigitPin(normalizedPin)) { "পাসওয়ার্ড অবশ্যই ৬ সংখ্যার হতে হবে।" }
            require(monthlyBudget in 0.0..100_000_000.0) { "বাজেট সঠিক নয়।" }

            val salt = PinSecurity.generateSalt()
            val hash = PinSecurity.hashPin(normalizedPin, salt)

            val payload = mapOf(
                "userId" to uid,
                "fullName" to trimmedName,
                "mobileNumber" to normalizedPhone,
                "accountType" to accountType.name,
                "monthlyBudget" to monthlyBudget,
                "pinHash" to hash,
                "pinSalt" to salt,
                "pinResetApproved" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        fullName: String,
        mobileNumber: String,
        accountType: AccountType,
        monthlyBudget: Double
    ): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val trimmedName = fullName.trim().take(80)
            val normalizedPhone = PinSecurity.normalizeDigits(mobileNumber.trim()).take(20)

            require(trimmedName.isNotEmpty()) { "নাম খালি রাখা যাবে না।" }
            require(normalizedPhone.length in 6..20) { "সঠিক মোবাইল নাম্বার দিন।" }
            require(monthlyBudget in 0.0..100_000_000.0) { "বাজেট সঠিক নয়।" }

            db.collection("users").document(uid).update(
                mapOf(
                    "fullName" to trimmedName,
                    "mobileNumber" to normalizedPhone,
                    "accountType" to accountType.name,
                    "monthlyBudget" to monthlyBudget,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSixDigitPin(newSixDigitPin: String): Result<Unit> {
        var path = "users/unauthenticated"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val normalizedPin = PinSecurity.normalizeDigits(newSixDigitPin.trim())
            require(PinSecurity.isValidSixDigitPin(normalizedPin)) {
                "নতুন পিন অবশ্যই ৬ সংখ্যার হতে হবে।"
            }
            val salt = PinSecurity.generateSalt()
            val hash = PinSecurity.hashPin(normalizedPin, salt)

            db.collection("users").document(uid).update(
                mapOf(
                    "pinHash" to hash,
                    "pinSalt" to salt,
                    "pinResetApproved" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addTransaction(
        type: TransactionType,
        bucket: ExpenseBucket,
        category: LedgerCategory,
        amount: Double,
        note: String,
        entryDateMillis: Long
    ): Result<Unit> {
        var path = "users/unauthenticated/transactions"
        return try {
            val uid = requireUserId()
            require(amount > 0.0 && amount <= 100_000_000.0) { "সঠিক টাকার পরিমাণ লিখুন।" }
            require(entryDateMillis > 0L) { "সঠিক তারিখ নির্বাচন করুন।" }

            val docRef = db.collection("users").document(uid).collection("transactions").document()
            path = docRef.path

            val payload = mapOf(
                "userId" to uid,
                "type" to type.name,
                "bucket" to bucket.name,
                "category" to category.name,
                "amount" to amount,
                "note" to note.trim().take(200),
                "monthKey" to FormatUtils.monthKeyFromMillis(entryDateMillis),
                "entryDateMillis" to entryDateMillis,
                "deleted" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTransaction(
        transactionId: String,
        type: TransactionType,
        bucket: ExpenseBucket,
        category: LedgerCategory,
        amount: Double,
        note: String,
        entryDateMillis: Long
    ): Result<Unit> {
        var path = "users/unauthenticated/transactions/$transactionId"
        return try {
            val uid = requireUserId()
            require(transactionId.isNotBlank()) { "হিসাব আইডি পাওয়া যায়নি।" }
            require(amount > 0.0 && amount <= 100_000_000.0) { "সঠিক টাকার পরিমাণ লিখুন।" }
            require(entryDateMillis > 0L) { "সঠিক তারিখ নির্বাচন করুন।" }

            val docRef = db.collection("users").document(uid)
                .collection("transactions").document(transactionId)
            path = docRef.path

            docRef.update(
                mapOf(
                    "type" to type.name,
                    "bucket" to bucket.name,
                    "category" to category.name,
                    "amount" to amount,
                    "note" to note.trim().take(200),
                    "monthKey" to FormatUtils.monthKeyFromMillis(entryDateMillis),
                    "entryDateMillis" to entryDateMillis,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setTransactionDeleted(transactionId: String, deleted: Boolean): Result<Unit> {
        var path = "users/unauthenticated/transactions/$transactionId"
        return try {
            val uid = requireUserId()
            require(transactionId.isNotBlank()) { "হিসাব আইডি পাওয়া যায়নি।" }
            val docRef = db.collection("users").document(uid)
                .collection("transactions").document(transactionId)
            path = docRef.path

            docRef.update(
                mapOf(
                    "deleted" to deleted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun permanentlyDeleteTransaction(transactionId: String): Result<Unit> {
        var path = "users/unauthenticated/transactions/$transactionId"
        return try {
            val uid = requireUserId()
            require(transactionId.isNotBlank()) { "হিসাব আইডি পাওয়া যায়নি।" }
            val docRef = db.collection("users").document(uid)
                .collection("transactions").document(transactionId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun submitRecoveryRequest(
        userName: String,
        mobileNumber: String,
        requestType: RecoveryRequestType,
        message: String
    ): Result<Unit> {
        var path = "recovery_requests"
        return try {
            val uid = requireUserId()
            val cleanName = userName.trim().take(80).ifEmpty { "ব্যবহারকারী" }
            val cleanPhone = PinSecurity.normalizeDigits(mobileNumber.trim()).take(20)
            val cleanMsg = message.trim().take(300)

            require(cleanPhone.length in 6..20) { "সঠিক মোবাইল নাম্বার লিখুন।" }
            require(cleanMsg.isNotEmpty()) { "আপনার সমস্যার বিবরণ লিখুন।" }

            val docRef = db.collection("recovery_requests").document()
            path = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "userName" to cleanName,
                "mobileNumber" to cleanPhone,
                "requestType" to requestType.name,
                "message" to cleanMsg,
                "status" to RecoveryStatus.PENDING.name,
                "adminNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveAdminSupportConfig(
        adminName: String,
        adminPhone: String,
        recoveryMessage: String
    ): Result<Unit> {
        val path = "app_config/support"
        return try {
            val uid = requireUserId()
            val cleanName = adminName.trim().take(80)
            val cleanPhone = PinSecurity.normalizeDigits(adminPhone.trim()).take(20)
            val cleanMessage = recoveryMessage.trim().take(300)

            require(cleanName.isNotEmpty()) { "অ্যাডমিনের নাম লিখুন।" }
            require(cleanPhone.length in 6..20) { "অ্যাডমিনের সঠিক মোবাইল নাম্বার দিন।" }

            val docRef = db.collection("app_config").document("support")
            val existingSnap = docRef.get().await()
            if (existingSnap.exists()) {
                docRef.update(
                    mapOf(
                        "adminName" to cleanName,
                        "adminPhone" to cleanPhone,
                        "recoveryMessage" to cleanMessage,
                        "updatedBy" to uid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "adminName" to cleanName,
                        "adminPhone" to cleanPhone,
                        "recoveryMessage" to cleanMessage,
                        "updatedBy" to uid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveRecoveryRequestAsAdmin(
        request: RecoveryRequest,
        newStatus: RecoveryStatus,
        adminNote: String,
        alsoApprovePinReset: Boolean
    ): Result<Unit> {
        val reqPath = "recovery_requests/${request.id}"
        return try {
            requireUserId()
            require(request.id.isNotBlank()) { "রিকোয়েস্ট আইডি পাওয়া যায়নি।" }

            if (alsoApprovePinReset && request.userId.isNotBlank()) {
                val userRef = db.collection("users").document(request.userId)
                val userSnap = userRef.get().await()
                if (userSnap.exists()) {
                    userRef.update(
                        mapOf(
                            "pinHash" to "",
                            "pinResetApproved" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    ).await()
                }
            }

            db.collection("recovery_requests").document(request.id).update(
                mapOf(
                    "status" to newStatus.name,
                    "adminNote" to adminNote.trim().take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, reqPath)
            Result.failure(e)
        }
    }
}

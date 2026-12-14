package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ShoppingBasket
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AccountType
import com.example.data.ExpenseBucket
import com.example.data.FormatUtils
import com.example.data.LedgerCategory
import com.example.data.LocalAppLanguage
import com.example.data.PinSecurity
import com.example.data.TransactionEntry
import com.example.data.TransactionType
import com.example.data.tr
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import java.util.Calendar

fun categoryIcon(category: LedgerCategory): ImageVector = when (category) {
    LedgerCategory.BAZAR -> Icons.Filled.ShoppingBasket
    LedgerCategory.HOUSEHOLD -> Icons.Filled.Home
    LedgerCategory.TRANSPORT -> Icons.Filled.DirectionsBus
    LedgerCategory.BILLS -> Icons.Filled.ReceiptLong
    LedgerCategory.PERSONAL -> Icons.Filled.Person
    LedgerCategory.HEALTH -> Icons.Filled.LocalHospital
    LedgerCategory.EDUCATION -> Icons.Filled.School
    LedgerCategory.BUSINESS_EXPENSE -> Icons.Filled.Storefront
    LedgerCategory.OTHER_EXPENSE -> Icons.Filled.MoreHoriz
    LedgerCategory.SALARY -> Icons.Filled.AccountBalanceWallet
    LedgerCategory.BUSINESS_INCOME -> Icons.Filled.Storefront
    LedgerCategory.HOUSEHOLD_BUDGET -> Icons.Filled.Home
    LedgerCategory.EXTRA_INCOME -> Icons.Filled.TrendingUp
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TransactionEditorSheet(
    initialType: TransactionType,
    accountType: AccountType,
    editingEntry: TransactionEntry? = null,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        type: TransactionType,
        bucket: ExpenseBucket,
        category: LedgerCategory,
        amount: Double,
        note: String,
        entryDateMillis: Long,
        onError: (String) -> Unit
    ) -> Unit
) {
    val lang = LocalAppLanguage.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedType by remember {
        mutableStateOf(editingEntry?.parsedType() ?: initialType)
    }
    var selectedBucket by remember {
        mutableStateOf(
            editingEntry?.parsedBucket() ?: when (accountType) {
                AccountType.BUSINESS -> ExpenseBucket.HOUSEHOLD
                else -> ExpenseBucket.DAILY
            }
        )
    }
    var selectedCategory by remember {
        mutableStateOf(
            editingEntry?.parsedCategory() ?: if (initialType == TransactionType.INCOME) {
                when (accountType) {
                    AccountType.JOB -> LedgerCategory.SALARY
                    AccountType.BUSINESS -> LedgerCategory.HOUSEHOLD_BUDGET
                    AccountType.GENERAL -> LedgerCategory.EXTRA_INCOME
                }
            } else {
                LedgerCategory.BAZAR
            }
        )
    }
    var amountText by remember {
        mutableStateOf(
            editingEntry?.amount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: ""
        )
    }
    var noteText by remember { mutableStateOf(editingEntry?.note ?: "") }
    var entryDateMillis by remember {
        mutableLongStateOf(editingEntry?.entryDateMillis ?: System.currentTimeMillis())
    }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val availableCategories = remember(selectedType) {
        if (selectedType == TransactionType.EXPENSE) {
            LedgerCategory.expenseCategories
        } else {
            LedgerCategory.incomeCategories
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            Text(
                text = if (editingEntry != null) {
                    tr("হিসাব পরিবর্তন করুন", "Edit Entry")
                } else if (selectedType == TransactionType.EXPENSE) {
                    tr("নতুন খরচ লিখুন", "Add New Expense")
                } else {
                    tr("টাকা যোগ করুন (আয় / বাজেট)", "Add Money (Income / Budget)")
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(14.dp))

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                TransactionType.entries.forEachIndexed { index, type ->
                    SegmentedButton(
                        selected = selectedType == type,
                        onClick = {
                            selectedType = type
                            selectedCategory = if (type == TransactionType.EXPENSE) {
                                LedgerCategory.BAZAR
                            } else {
                                when (accountType) {
                                    AccountType.JOB -> LedgerCategory.SALARY
                                    AccountType.BUSINESS -> LedgerCategory.HOUSEHOLD_BUDGET
                                    AccountType.GENERAL -> LedgerCategory.EXTRA_INCOME
                                }
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = TransactionType.entries.size
                        ),
                        modifier = Modifier.testTag("tx_type_${type.name.lowercase()}")
                    ) {
                        Text(type.label(lang), fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    val normalized = PinSecurity.normalizeDigits(input)
                    if (normalized.matches(Regex("^\\d{0,8}(\\.\\d{0,2})?$"))) {
                        amountText = normalized
                        errorMsg = null
                    }
                },
                label = { Text(tr("টাকার পরিমাণ", "Amount (BDT)")) },
                placeholder = { Text(tr("যেমন: 500 বা 8000", "e.g. 500 or 8000")) },
                prefix = {
                    Text(
                        "৳ ",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (selectedType == TransactionType.EXPENSE) ExpenseRed else IncomeGreen
                    )
                },
                textStyle = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_amount_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            val quickAmounts = if (selectedType == TransactionType.EXPENSE) {
                listOf(50, 100, 500, 1000, 2000)
            } else {
                listOf(1000, 5000, 10000, 30000)
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickAmounts.forEach { preset ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .clickable {
                                val current = amountText.toDoubleOrNull() ?: 0.0
                                val updated = (current + preset).toLong()
                                amountText = updated.toString()
                                errorMsg = null
                            }
                            .testTag("quick_amount_$preset")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(14.dp))
                            Text(
                                text = "৳${FormatUtils.formatDigits(preset.toString(), lang)}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (selectedType == TransactionType.EXPENSE) {
                    tr("কোন খাতের খরচ?", "Expense Group")
                } else {
                    tr("কোন হিসাবের টাকা?", "Account Group")
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                ExpenseBucket.entries.forEach { bucket ->
                    FilterChip(
                        selected = selectedBucket == bucket,
                        onClick = { selectedBucket = bucket },
                        label = { Text(bucket.label(lang)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        modifier = Modifier.testTag("tx_bucket_${bucket.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = tr("ক্যাটাগরি নির্বাচন করুন", "Select Category"),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                availableCategories.forEach { category ->
                    val isSelected = selectedCategory == category
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = category },
                        leadingIcon = {
                            Icon(
                                imageVector = categoryIcon(category),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = { Text(category.label(lang)) },
                        modifier = Modifier.testTag("tx_category_${category.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "${tr("তারিখ:", "Date:")} ${FormatUtils.formatShortDate(entryDateMillis, lang)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(6.dp))
            val dateChoices = remember(lang) {
                listOf(
                    lang.pick("আজ", "Today") to 0,
                    lang.pick("গতকাল", "Yesterday") to -1,
                    lang.pick("২ দিন আগে", "2 days ago") to -2,
                    lang.pick("৭ দিন আগে", "7 days ago") to -7
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                dateChoices.forEach { (label, daysOffset) ->
                    val targetMillis = remember(daysOffset) {
                        Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, daysOffset) }.timeInMillis
                    }
                    val isSelected = FormatUtils.isSameDay(entryDateMillis, targetMillis)
                    FilterChip(
                        selected = isSelected,
                        onClick = { entryDateMillis = targetMillis },
                        leadingIcon = {
                            Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(15.dp))
                        },
                        label = { Text(label) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it.take(200) },
                label = { Text(tr("বিবরণ / নোট (বাংলা বা English)", "Note / Description (Bangla or English)")) },
                placeholder = {
                    Text(
                        if (selectedType == TransactionType.EXPENSE) {
                            tr("যেমন: মাছ-সবজি, রিকশা ভাড়া, বাসাভাড়া...", "e.g. Groceries, rickshaw fare, rent...")
                        } else {
                            tr("যেমন: ডিসেম্বর মাসের বেতন, সংসার বাজেট...", "e.g. Monthly salary, business budget...")
                        }
                    )
                },
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("tx_note_input")
            )

            if (errorMsg != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = errorMsg ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Button(
                onClick = {
                    val amountVal = amountText.toDoubleOrNull() ?: 0.0
                    if (amountVal <= 0.0) {
                        errorMsg = lang.pick("দয়া করে টাকার পরিমাণ লিখুন।", "Please enter a valid amount.")
                    } else {
                        errorMsg = null
                        onSave(
                            editingEntry?.id,
                            selectedType,
                            selectedBucket,
                            selectedCategory,
                            amountVal,
                            noteText,
                            entryDateMillis
                        ) { err -> errorMsg = err }
                    }
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (selectedType == TransactionType.EXPENSE) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        IncomeGreen
                    }
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_transaction_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text(
                        text = if (editingEntry != null) {
                            tr("পরিবর্তন সেভ করুন", "Save Changes")
                        } else {
                            tr("হিসাব সেভ করুন", "Save Entry")
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

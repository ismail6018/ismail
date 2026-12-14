package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.RemoveCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AccountType
import com.example.data.ExpenseBucket
import com.example.data.FormatUtils
import com.example.data.LocalAppLanguage
import com.example.data.TransactionEntry
import com.example.data.TransactionType
import com.example.data.UserProfile
import com.example.data.tr
import com.example.ui.components.categoryIcon
import com.example.ui.theme.BusinessBlue
import com.example.ui.theme.BusinessBlueBg
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldPrimaryDark
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.ExpenseRedBg
import com.example.ui.theme.HouseholdAmber
import com.example.ui.theme.HouseholdAmberBg
import com.example.ui.theme.IncomeGreen
import com.example.ui.theme.IncomeGreenBg
import com.example.viewmodel.DashboardSummary

@Composable
fun HomeScreen(
    profile: UserProfile,
    summary: DashboardSummary,
    activeTransactions: List<TransactionEntry>,
    onAddExpenseClick: () -> Unit,
    onAddIncomeClick: () -> Unit,
    onEditTransaction: (TransactionEntry) -> Unit,
    onDeleteTransaction: (TransactionEntry) -> Unit
) {
    val lang = LocalAppLanguage.current
    var selectedBucketFilter by remember { mutableStateOf<ExpenseBucket?>(null) }

    val filteredTransactions = remember(activeTransactions, selectedBucketFilter) {
        if (selectedBucketFilter == null) {
            activeTransactions
        } else {
            activeTransactions.filter { it.parsedBucket() == selectedBucketFilter }
        }
    }

    val todayItems = remember(filteredTransactions) {
        filteredTransactions.filter { FormatUtils.isToday(it.entryDateMillis) }
    }
    val recentOlderItems = remember(filteredTransactions) {
        filteredTransactions.filterNot { FormatUtils.isToday(it.entryDateMillis) }.take(25)
    }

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
            item(key = "hero_card") {
                HeroBalanceCard(
                    profile = profile,
                    summary = summary
                )
            }

            item(key = "quick_actions") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = onAddExpenseClick,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ExpenseRed,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("home_add_expense_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.RemoveCircle,
                            contentDescription = stringResource(R.string.cd_add_expense),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("খরচ লিখুন", "Add Expense"), fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = onAddIncomeClick,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IncomeGreen,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp)
                            .testTag("home_add_income_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddCircle,
                            contentDescription = stringResource(R.string.cd_add_income),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr("টাকা যোগ", "Add Money"), fontWeight = FontWeight.Bold)
                    }
                }
            }

            item(key = "bucket_breakdown") {
                MonthlyBreakdownRow(
                    accountType = profile.parsedAccountType(),
                    summary = summary
                )
            }

            item(key = "bucket_filters") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = selectedBucketFilter == null,
                            onClick = { selectedBucketFilter = null },
                            label = { Text(tr("সব হিসাব", "All")) },
                            modifier = Modifier.testTag("filter_bucket_all")
                        )
                    }
                    items(ExpenseBucket.entries) { bucket ->
                        FilterChip(
                            selected = selectedBucketFilter == bucket,
                            onClick = {
                                selectedBucketFilter = if (selectedBucketFilter == bucket) null else bucket
                            },
                            label = { Text(bucket.label(lang)) },
                            modifier = Modifier.testTag("filter_bucket_${bucket.name.lowercase()}")
                        )
                    }
                }
            }

            item(key = "today_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr(
                            "আজকের হিসাব (${FormatUtils.formatDigits(todayItems.size.toString(), lang)}টি)",
                            "Today's Entries (${todayItems.size})"
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = FormatUtils.formatShortDate(System.currentTimeMillis(), lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (todayItems.isEmpty()) {
                item(key = "today_empty") {
                    EmptyTransactionsCard(
                        title = tr("আজ এখনো কোনো হিসাব লেখা হয়নি", "No entries recorded today"),
                        subtitle = tr(
                            "দিনশেষে মনে রাখতে না পারার ঝামেলা এড়াতে প্রতিটি খুচরা খরচ সাথে সাথে লিখে রাখুন।",
                            "Write down each small expense as you spend so you always know where your money went."
                        ),
                        onAddExpenseClick = onAddExpenseClick
                    )
                }
            } else {
                items(todayItems, key = { "today_${it.id}" }) { entry ->
                    TransactionRowCard(
                        entry = entry,
                        onEdit = { onEditTransaction(entry) },
                        onDelete = { onDeleteTransaction(entry) }
                    )
                }
            }

            if (recentOlderItems.isNotEmpty()) {
                item(key = "recent_header") {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tr("আগের দিনের সাম্প্রতিক হিসাব", "Recent Previous Entries"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                items(recentOlderItems, key = { "older_${it.id}" }) { entry ->
                    TransactionRowCard(
                        entry = entry,
                        onEdit = { onEditTransaction(entry) },
                        onDelete = { onDeleteTransaction(entry) }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}

@Composable
private fun HeroBalanceCard(
    profile: UserProfile,
    summary: DashboardSummary
) {
    val lang = LocalAppLanguage.current
    val accountType = profile.parsedAccountType()
    val monthTitle = FormatUtils.formatMonthKey(FormatUtils.currentMonthKey(), lang)
    val incomeOrBudgetLabel = when {
        summary.monthIncome > 0.0 -> tr("মাসের জমা/আয়", "Month Income")
        accountType == AccountType.JOB -> tr("মাসিক বেতন বাজেট", "Salary Budget")
        accountType == AccountType.BUSINESS -> tr("সংসার বাজেট", "Family Budget")
        else -> tr("মাসিক বাজেট", "Month Budget")
    }
    val effectiveIncome = if (summary.monthIncome > 0.0) summary.monthIncome else profile.monthlyBudget

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(EmeraldPrimaryDark, EmeraldPrimary)
                )
            )
            .padding(20.dp)
    ) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = tr("আজকের মোট খরচ", "Today's Total Expense"),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = FormatUtils.formatTaka(summary.todayExpense, language = lang),
                        style = MaterialTheme.typography.displaySmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = accountType.label(lang),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFCEBC8),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            if (summary.todayIncome > 0.0) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${tr("আজকে টাকা যোগ হয়েছে:", "Added today:")} ${
                        FormatUtils.formatTaka(summary.todayIncome, showSign = true, language = lang)
                    }",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFA7F3D0)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = Color.White.copy(alpha = 0.18f))
            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "$monthTitle — ${tr("মাসের সারসংক্ষেপ", "Monthly Summary")}",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f)
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                MetricCol(
                    label = incomeOrBudgetLabel,
                    value = FormatUtils.formatTaka(effectiveIncome, language = lang),
                    valueColor = Color(0xFFFCEBC8)
                )
                MetricCol(
                    label = tr("মাসের মোট খরচ", "Month Expense"),
                    value = FormatUtils.formatTaka(summary.monthExpense, language = lang),
                    valueColor = Color(0xFFFFD1CC)
                )
                MetricCol(
                    label = tr("হাতে আছে", "Remaining"),
                    value = FormatUtils.formatTaka(summary.remainingBalance, language = lang),
                    valueColor = if (summary.remainingBalance >= 0) Color(0xFFA7F3D0) else Color(0xFFFFB4AB)
                )
            }
        }
    }
}

@Composable
private fun MetricCol(
    label: String,
    value: String,
    valueColor: Color
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.78f)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            color = valueColor,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun MonthlyBreakdownRow(
    accountType: AccountType,
    summary: DashboardSummary
) {
    val lang = LocalAppLanguage.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BreakdownMiniCard(
            title = tr("সংসার খরচ", "Household"),
            amount = FormatUtils.formatTaka(summary.monthHouseholdExpense, language = lang),
            bgColor = HouseholdAmberBg,
            accentColor = HouseholdAmber,
            modifier = Modifier.weight(1f)
        )
        BreakdownMiniCard(
            title = tr("নিজের ও খুচরা", "Daily & Personal"),
            amount = FormatUtils.formatTaka(summary.monthPersonalAndDailyExpense, language = lang),
            bgColor = ExpenseRedBg,
            accentColor = ExpenseRed,
            modifier = Modifier.weight(1f)
        )
        if (accountType == AccountType.BUSINESS || summary.monthBusinessExpense > 0.0) {
            BreakdownMiniCard(
                title = tr("ব্যবসা খরচ", "Business"),
                amount = FormatUtils.formatTaka(summary.monthBusinessExpense, language = lang),
                bgColor = BusinessBlueBg,
                accentColor = BusinessBlue,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun BreakdownMiniCard(
    title: String,
    amount: String,
    bgColor: Color,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = accentColor,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = amount,
                style = MaterialTheme.typography.titleSmall,
                color = Color(0xFF1A2421),
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun TransactionRowCard(
    entry: TransactionEntry,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val isExpense = entry.parsedType() == TransactionType.EXPENSE
    val category = entry.parsedCategory()
    val bucket = entry.parsedBucket()

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
            .testTag("transaction_card_${entry.id}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isExpense) ExpenseRedBg else IncomeGreenBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = categoryIcon(category),
                    contentDescription = category.label(lang),
                    tint = if (isExpense) ExpenseRed else IncomeGreen,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.label(lang),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (entry.note.isNotBlank()) {
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = bucket.label(lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = FormatUtils.formatDateTime(entry.entryDateMillis, lang),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = FormatUtils.formatTaka(
                        amount = if (isExpense) -entry.amount else entry.amount,
                        showSign = !isExpense,
                        language = lang
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isExpense) ExpenseRed else IncomeGreen
                )
                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.cd_edit_entry),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_entry),
                            tint = ExpenseRed.copy(alpha = 0.8f),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyTransactionsCard(
    title: String,
    subtitle: String,
    onAddExpenseClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.AccountBalanceWallet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onAddExpenseClick,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(tr("প্রথম খরচ লিখুন", "Add First Expense"))
            }
        }
    }
}

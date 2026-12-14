package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ExpenseBucket
import com.example.data.FormatUtils
import com.example.data.LocalAppLanguage
import com.example.data.TransactionEntry
import com.example.data.TransactionType
import com.example.data.tr
import com.example.ui.theme.ExpenseRed
import com.example.ui.theme.IncomeGreen
import com.example.viewmodel.CategoryBreakdownItem
import com.example.viewmodel.MonthlyChartPoint

@Composable
fun HistoryScreen(
    activeTransactions: List<TransactionEntry>,
    sixMonthChart: List<MonthlyChartPoint>,
    computeBreakdown: (List<TransactionEntry>) -> List<CategoryBreakdownItem>,
    onEditTransaction: (TransactionEntry) -> Unit,
    onDeleteTransaction: (TransactionEntry) -> Unit
) {
    val lang = LocalAppLanguage.current

    val availableMonthKeys = remember(activeTransactions) {
        val base = FormatUtils.lastSixMonthKeys()
        val extra = activeTransactions.map { it.monthKey }.filter { it.isNotBlank() }
        (base + extra).distinct().sortedDescending()
    }

    var selectedMonthKey by rememberSaveable { mutableStateOf(FormatUtils.currentMonthKey()) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val monthTransactions = remember(activeTransactions, selectedMonthKey) {
        activeTransactions.filter { it.monthKey == selectedMonthKey }
    }

    val displayedTransactions = remember(monthTransactions, searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) {
            monthTransactions
        } else {
            monthTransactions.filter { tx ->
                val cat = tx.parsedCategory()
                val bucket = tx.parsedBucket()
                tx.note.contains(q, ignoreCase = true) ||
                    cat.labelBn.contains(q, ignoreCase = true) ||
                    cat.labelEn.contains(q, ignoreCase = true) ||
                    bucket.labelBn.contains(q, ignoreCase = true) ||
                    bucket.labelEn.contains(q, ignoreCase = true)
            }
        }
    }

    val monthIncome = remember(monthTransactions) {
        monthTransactions.filter { it.parsedType() == TransactionType.INCOME }.sumOf { it.amount }
    }
    val monthExpense = remember(monthTransactions) {
        monthTransactions.filter { it.parsedType() == TransactionType.EXPENSE }.sumOf { it.amount }
    }
    val monthHousehold = remember(monthTransactions) {
        monthTransactions
            .filter { it.parsedType() == TransactionType.EXPENSE && it.parsedBucket() == ExpenseBucket.HOUSEHOLD }
            .sumOf { it.amount }
    }
    val categoryBreakdown = remember(monthTransactions) { computeBreakdown(monthTransactions) }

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
            // 6-Month Retention Guarantee Banner
            item(key = "retention_banner") {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = tr(
                                    "নূন্যতম ৬ মাসের হিসাব সংরক্ষিত",
                                    "At least 6 months of ledger safely saved"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = tr(
                                    "যেকোনো মাসের আয়, সংসার খরচ ও দৈনন্দিন খুচরা খরচ এখান থেকে দেখুন।",
                                    "Review any month's income, household spending, and daily petty expenses."
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // 6-Month Comparison Bar Chart
            item(key = "six_month_chart") {
                SixMonthBarChartCard(
                    points = sixMonthChart,
                    selectedMonthKey = selectedMonthKey
                )
            }

            // Month Selector Chips
            item(key = "month_chips") {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(availableMonthKeys, key = { it }) { mKey ->
                        FilterChip(
                            selected = selectedMonthKey == mKey,
                            onClick = { selectedMonthKey = mKey },
                            label = { Text(FormatUtils.formatMonthKey(mKey, lang)) },
                            modifier = Modifier.testTag("history_month_$mKey")
                        )
                    }
                }
            }

            // Selected Month Totals Card
            item(key = "month_summary_card") {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = tr(
                                "${FormatUtils.formatMonthKey(selectedMonthKey, lang)} — মাসিক সারাংশ",
                                "${FormatUtils.formatMonthKey(selectedMonthKey, lang)} — Monthly Summary"
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SummaryStatItem(
                                label = tr("মোট আয়/জমা", "Total Income"),
                                value = FormatUtils.formatTaka(monthIncome, language = lang),
                                color = IncomeGreen
                            )
                            SummaryStatItem(
                                label = tr("মোট খরচ", "Total Expense"),
                                value = FormatUtils.formatTaka(monthExpense, language = lang),
                                color = ExpenseRed
                            )
                            SummaryStatItem(
                                label = tr("সংসার খরচ", "Household"),
                                value = FormatUtils.formatTaka(monthHousehold, language = lang),
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }

            // Category Breakdown Bars
            if (categoryBreakdown.isNotEmpty()) {
                item(key = "category_breakdown") {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = tr("কোন খাতে কত খরচ হয়েছে", "Spending by Category"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            categoryBreakdown.take(6).forEach { item ->
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = item.category.label(lang),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.Medium
                                        )
                                        Text(
                                            text = "${FormatUtils.formatTaka(item.totalAmount, language = lang)} (${FormatUtils.formatDigits((item.fraction * 100).toInt().toString(), lang)}%)",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { item.fraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(4.dp)),
                                        color = MaterialTheme.colorScheme.primary,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Search Input
            item(key = "history_search") {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(tr("খরচের নোট বা ক্যাটাগরি খুঁজুন...", "Search notes or categories..."))
                    },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("history_search_input")
                )
            }

            if (displayedTransactions.isEmpty()) {
                item(key = "history_empty") {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr(
                                "এই মাসে কোনো হিসাব পাওয়া যায়নি।",
                                "No entries found for this month."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(24.dp)
                        )
                    }
                }
            } else {
                items(displayedTransactions, key = { "hist_${it.id}" }) { entry ->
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
private fun SummaryStatItem(
    label: String,
    value: String,
    color: Color
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = color
        )
    }
}

@Composable
private fun SixMonthBarChartCard(
    points: List<MonthlyChartPoint>,
    selectedMonthKey: String
) {
    val lang = LocalAppLanguage.current
    val maxVal = remember(points) {
        points.maxOfOrNull { maxOf(it.totalIncome, it.totalExpense) }?.coerceAtLeast(1000.0) ?: 1000.0
    }
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("গত ৬ মাসের আয় বনাম খরচ", "6-Month Income vs Expense"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(tr("আয়", "Income"), IncomeGreen)
                    LegendDot(tr("খরচ", "Expense"), ExpenseRed)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
            ) {
                val count = points.size.coerceAtLeast(1)
                val slotWidth = size.width / count
                val barWidth = (slotWidth * 0.28f).coerceAtMost(24.dp.toPx())
                val gap = 4.dp.toPx()

                // Horizontal guide lines
                for (step in 0..2) {
                    val y = size.height * (step / 2f)
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 1.dp.toPx()
                    )
                }

                points.forEachIndexed { idx, pt ->
                    val centerX = slotWidth * idx + slotWidth / 2f
                    val incHeight = ((pt.totalIncome / maxVal).toFloat() * (size.height - 8.dp.toPx()))
                        .coerceAtLeast(if (pt.totalIncome > 0) 6.dp.toPx() else 2.dp.toPx())
                    val expHeight = ((pt.totalExpense / maxVal).toFloat() * (size.height - 8.dp.toPx()))
                        .coerceAtLeast(if (pt.totalExpense > 0) 6.dp.toPx() else 2.dp.toPx())

                    val isSelected = pt.monthKey == selectedMonthKey
                    val incColor = if (isSelected) IncomeGreen else IncomeGreen.copy(alpha = 0.55f)
                    val expColor = if (isSelected) ExpenseRed else ExpenseRed.copy(alpha = 0.55f)

                    drawRoundRect(
                        color = incColor,
                        topLeft = Offset(centerX - barWidth - gap / 2f, size.height - incHeight),
                        size = Size(barWidth, incHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                    drawRoundRect(
                        color = expColor,
                        topLeft = Offset(centerX + gap / 2f, size.height - expHeight),
                        size = Size(barWidth, expHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                points.forEach { pt ->
                    val isSelected = pt.monthKey == selectedMonthKey
                    Text(
                        text = FormatUtils.formatMonthKey(pt.monthKey, lang, shortLabel = true),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

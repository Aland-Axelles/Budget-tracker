package com.example.budgetapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.budgetapp.data.AppCurrency
import com.example.budgetapp.data.BudgetDao
import com.example.budgetapp.data.BudgetLimitEntity
import com.example.budgetapp.data.TransactionEntity
import com.example.budgetapp.data.TransactionType
import com.example.budgetapp.data.UserPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToLong

data class CategoryProgress(
    val category: String,
    val spentCents: Long,
    val limitCents: Long
) {
    val progress: Float
        get() = if (limitCents > 0) (spentCents.toFloat() / limitCents).coerceIn(0f, 1f) else 0f
    val isOverBudget: Boolean
        get() = limitCents > 0 && spentCents > limitCents
    val isWarning: Boolean
        get() = limitCents > 0 && !isOverBudget && spentCents.toFloat() / limitCents >= 0.8f
    val remainingCents: Long
        get() = limitCents - spentCents
}

data class MonthlyBarPoint(
    val monthLabel: String,
    val incomeCents: Long,
    val expenseCents: Long,
    val isSelected: Boolean
)

data class BudgetUiState(
    val selectedMonth: YearMonth = YearMonth.now(),
    val monthBalanceCents: Long = 0L,
    val monthIncomeCents: Long = 0L,
    val monthExpenseCents: Long = 0L,
    val allTimeBalanceCents: Long = 0L,
    val savingsRatePercent: Int = 0,
    val totalBudgetLimitCents: Long = 0L,
    val totalBudgetedSpentCents: Long = 0L,
    val dailySafeToSpendCents: Long? = null,
    val monthTransactions: List<TransactionEntity> = emptyList(),
    val allTransactions: List<TransactionEntity> = emptyList(),
    val categoryProgress: List<CategoryProgress> = emptyList(),
    val spendingSlices: List<CategoryProgress> = emptyList(),
    val sixMonthTrend: List<MonthlyBarPoint> = emptyList(),
    val currency: AppCurrency = AppCurrency.USD,
    val darkTheme: Boolean = true
)

class BudgetViewModel(
    private val dao: BudgetDao,
    private val prefs: UserPrefs
) : ViewModel() {

    private val selectedMonthFlow = MutableStateFlow(YearMonth.now())
    private val currencyFlow = MutableStateFlow(prefs.getCurrency())
    private val darkThemeFlow = MutableStateFlow(prefs.isDarkTheme())

    val uiState: StateFlow<BudgetUiState> = combine(
        dao.observeTransactions(),
        dao.observeLimits(),
        selectedMonthFlow,
        currencyFlow,
        darkThemeFlow
    ) { transactions, limits, selectedMonth, currency, darkTheme ->
        val zone = ZoneId.systemDefault()

        val allIncome = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents }
        val allExpense = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents }

        val monthTx = transactions.filter { tx ->
            YearMonth.from(Instant.ofEpochMilli(tx.timestamp).atZone(zone)) == selectedMonth
        }

        val monthIncome = monthTx.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents }
        val monthExpense = monthTx.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents }
        val monthNet = monthIncome - monthExpense
        val savingsRate = if (monthIncome > 0) {
            ((monthNet.toDouble() / monthIncome.toDouble()) * 100.0).roundToLong().toInt()
        } else {
            0
        }

        val spentByCategory = monthTx
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amountCents } }

        val limitMap = limits.associate { it.category to it.monthlyLimitCents }
        val activeCategories = (spentByCategory.keys + limitMap.keys).sortedByDescending {
            spentByCategory[it] ?: 0L
        }

        val progressList = activeCategories.map { cat ->
            CategoryProgress(
                category = cat,
                spentCents = spentByCategory[cat] ?: 0L,
                limitCents = limitMap[cat] ?: 0L
            )
        }

        val spendingSlices = spentByCategory.entries
            .sortedByDescending { it.value }
            .map { (cat, spent) ->
                CategoryProgress(
                    category = cat,
                    spentCents = spent,
                    limitCents = limitMap[cat] ?: 0L
                )
            }

        val totalLimit = limitMap.values.sum()
        val totalBudgetedSpent = limitMap.keys.sumOf { spentByCategory[it] ?: 0L }
        val dailySafe = if (totalLimit > 0) {
            val today = LocalDate.now(zone)
            val daysLeft = when {
                selectedMonth == YearMonth.from(today) ->
                    (selectedMonth.lengthOfMonth() - today.dayOfMonth + 1).coerceAtLeast(1)
                selectedMonth.isAfter(YearMonth.from(today)) -> selectedMonth.lengthOfMonth()
                else -> 1
            }
            ((totalLimit - totalBudgetedSpent).coerceAtLeast(0L)) / daysLeft
        } else {
            null
        }

        val monthLabelFmt = DateTimeFormatter.ofPattern("MMM")
        val groupedByMonth = transactions.groupBy { tx ->
            YearMonth.from(Instant.ofEpochMilli(tx.timestamp).atZone(zone))
        }
        val trend = (5 downTo 0).map { offset ->
            val ym = selectedMonth.minusMonths(offset.toLong())
            val list = groupedByMonth[ym].orEmpty()
            MonthlyBarPoint(
                monthLabel = ym.format(monthLabelFmt),
                incomeCents = list.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents },
                expenseCents = list.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents },
                isSelected = ym == selectedMonth
            )
        }

        BudgetUiState(
            selectedMonth = selectedMonth,
            monthBalanceCents = monthNet,
            monthIncomeCents = monthIncome,
            monthExpenseCents = monthExpense,
            allTimeBalanceCents = allIncome - allExpense,
            savingsRatePercent = savingsRate,
            totalBudgetLimitCents = totalLimit,
            totalBudgetedSpentCents = totalBudgetedSpent,
            dailySafeToSpendCents = dailySafe,
            monthTransactions = monthTx,
            allTransactions = transactions,
            categoryProgress = progressList,
            spendingSlices = spendingSlices,
            sixMonthTrend = trend,
            currency = currency,
            darkTheme = darkTheme
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BudgetUiState(
            currency = prefs.getCurrency(),
            darkTheme = prefs.isDarkTheme()
        )
    )

    fun previousMonth() {
        selectedMonthFlow.value = selectedMonthFlow.value.minusMonths(1)
    }

    fun nextMonth() {
        selectedMonthFlow.value = selectedMonthFlow.value.plusMonths(1)
    }

    fun setCurrency(currency: AppCurrency) {
        prefs.setCurrency(currency)
        currencyFlow.value = currency
    }

    fun setDarkTheme(enabled: Boolean) {
        prefs.setDarkTheme(enabled)
        darkThemeFlow.value = enabled
    }

    fun saveTransaction(
        existingId: Long?,
        title: String,
        amountMajor: Double,
        category: String,
        type: TransactionType,
        timestamp: Long
    ) {
        val cents = (amountMajor * 100.0).roundToLong()
        if (cents <= 0L) return
        val cleanTitle = title.trim().ifBlank { category }
        viewModelScope.launch {
            if (existingId != null && existingId > 0L) {
                dao.updateTransaction(
                    TransactionEntity(
                        id = existingId,
                        title = cleanTitle,
                        amountCents = cents,
                        category = category,
                        type = type,
                        timestamp = timestamp
                    )
                )
            } else {
                dao.insertTransaction(
                    TransactionEntity(
                        title = cleanTitle,
                        amountCents = cents,
                        category = category,
                        type = type,
                        timestamp = timestamp
                    )
                )
            }
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch { dao.deleteTransaction(tx) }
    }

    fun restoreTransaction(tx: TransactionEntity) {
        viewModelScope.launch { dao.insertTransaction(tx.copy(id = 0)) }
    }

    fun setCategoryLimit(category: String, limitMajor: Double) {
        val cents = (limitMajor * 100.0).roundToLong()
        viewModelScope.launch {
            if (cents <= 0L) {
                dao.deleteLimit(category)
            } else {
                dao.upsertLimit(BudgetLimitEntity(category = category, monthlyLimitCents = cents))
            }
        }
    }

    fun buildCsvExport(): String {
        val zone = ZoneId.systemDefault()
        val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        val sb = StringBuilder()
        sb.appendLine("Date,Type,Category,Title,Amount (${uiState.value.currency.code})")
        uiState.value.allTransactions.forEach { tx ->
            val dateStr = Instant.ofEpochMilli(tx.timestamp).atZone(zone).format(fmt)
            val q = 34.toChar().toString(); val escapedTitle = q + tx.title.replace(q, q + q) + q
            val amountStr = String.format(java.util.Locale.US, "%.2f", tx.amountCents / 100.0)
            sb.appendLine("$dateStr,${tx.type.name},${tx.category},$escapedTitle,$amountStr")
        }
        return sb.toString()
    }
}

class BudgetViewModelFactory(
    private val dao: BudgetDao,
    private val prefs: UserPrefs
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return BudgetViewModel(dao, prefs) as T
    }
}

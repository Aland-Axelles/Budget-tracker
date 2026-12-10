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
import com.example.budgetapp.data.WalletAccount
import com.example.budgetapp.data.WalletTransfer
import com.example.budgetapp.data.WalletCategory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.flow.first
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

internal fun cycleStart(month: YearMonth, day: Int): LocalDate = month.atDay(day.coerceIn(1,month.lengthOfMonth()))
internal fun cycleMonth(date: LocalDate, day: Int = 25): YearMonth {
    val month = YearMonth.from(date)
    return if (date.isBefore(cycleStart(month, day))) month.minusMonths(1) else month
}
private data class DisplayPrefs(val currency: AppCurrency, val dark: Boolean, val hide: Boolean)

data class BudgetUiState(
    val selectedMonth: YearMonth = cycleMonth(LocalDate.now()),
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
    val darkTheme: Boolean = true,
    val cycleDay: Int = 25,
    val hideSummary: Boolean = false
)

class BudgetViewModel(
    private val dao: BudgetDao,
    private val prefs: UserPrefs
) : ViewModel() {

    private val cycleDayFlow = MutableStateFlow(prefs.getCycleDay())
    private val hideSummaryFlow = MutableStateFlow(prefs.hideSummary())
    private val selectedMonthFlow = MutableStateFlow(cycleMonth(LocalDate.now(), prefs.getCycleDay()))
    private val currencyFlow = MutableStateFlow(prefs.getCurrency())
    private val darkThemeFlow = MutableStateFlow(prefs.isDarkTheme())

    private val rateFlow = MutableStateFlow(prefs.getUsdIqdRate())
    val walletState: StateFlow<WalletState> = combine(
        dao.observeTransactions(), dao.observeAccounts(), dao.observeTransfers(), dao.observeCustomCategories(), rateFlow
    ) { transactions, accounts, transfers, categories, rate ->
        buildWalletState(transactions, accounts, transfers, categories, rate)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WalletState())

    fun saveWalletAccount(account: WalletAccount) { viewModelScope.launch { dao.upsertAccount(account) } }
    fun saveWalletTransfer(transfer: WalletTransfer) { viewModelScope.launch { dao.upsertTransfer(transfer) } }
    fun deleteWalletTransfer(transfer: WalletTransfer) { viewModelScope.launch { dao.deleteTransfer(transfer) } }
    fun addWalletCategory(name: String, type: TransactionType) {
        val clean = name.trim()
        if (clean.isNotBlank()) viewModelScope.launch { dao.upsertCategory(WalletCategory(clean, type.name)) }
    }
    fun saveUsdIqdRate(rate: String) {
        prefs.setUsdIqdRate(rate)
        rateFlow.value = rate
    }

    val uiState: StateFlow<BudgetUiState> = combine(
        dao.observeTransactions(),
        dao.observeLimits(),
        combine(selectedMonthFlow, cycleDayFlow) { month, day -> month to day },
        combine(currencyFlow, darkThemeFlow, hideSummaryFlow) { currency, dark, hide -> DisplayPrefs(currency, dark, hide) }
    ) { allEntries, allLimits, period, display ->
        val (selectedMonth, cycleDay) = period
        val (currency, darkTheme, hideSummary) = display
        val transactions = allEntries.filter { it.currency == currency.code }
        val limits = allLimits.filter { it.currency == currency.code }
        val zone = ZoneId.systemDefault()

        val allIncome = transactions.filter { it.type == TransactionType.INCOME }.sumOf { it.amountCents }
        val allExpense = transactions.filter { it.type == TransactionType.EXPENSE }.sumOf { it.amountCents }

        val monthTx = transactions.filter { tx ->
            cycleMonth(Instant.ofEpochMilli(tx.timestamp).atZone(zone).toLocalDate(), cycleDay) == selectedMonth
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
                selectedMonth == cycleMonth(today, cycleDay) ->
                    ChronoUnit.DAYS.between(today, cycleStart(selectedMonth.plusMonths(1), cycleDay)).toInt().coerceAtLeast(1)
                selectedMonth.isAfter(cycleMonth(today, cycleDay)) -> ChronoUnit.DAYS.between(cycleStart(selectedMonth, cycleDay), cycleStart(selectedMonth.plusMonths(1), cycleDay)).toInt()
                else -> 1
            }
            ((totalLimit - totalBudgetedSpent).coerceAtLeast(0L)) / daysLeft
        } else {
            null
        }

        val monthLabelFmt = DateTimeFormatter.ofPattern("MMM")
        val groupedByMonth = transactions.groupBy { tx ->
            cycleMonth(Instant.ofEpochMilli(tx.timestamp).atZone(zone).toLocalDate(), cycleDay)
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
            darkTheme = darkTheme,
            cycleDay = cycleDay,
            hideSummary = hideSummary
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BudgetUiState(
            currency = prefs.getCurrency(),
            darkTheme = prefs.isDarkTheme(),
            selectedMonth = cycleMonth(LocalDate.now(), prefs.getCycleDay()),
            cycleDay = prefs.getCycleDay(),
            hideSummary = prefs.hideSummary()
        )
    )

    fun setCycleDay(day: Int) {
        val safe = day.coerceIn(1,31)
        prefs.setCycleDay(safe)
        selectedMonthFlow.value = cycleMonth(LocalDate.now(), safe)
        cycleDayFlow.value = safe
    }
    fun setHideSummary(hide: Boolean) {
        prefs.setHideSummary(hide)
        hideSummaryFlow.value = hide
    }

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
        timestamp: Long,
        currency: AppCurrency = currencyFlow.value,
        account: String = ""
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
                        timestamp = timestamp,
                        currency = currency.code,
                        account = account.trim()
                    )
                )
            } else {
                dao.insertTransaction(
                    TransactionEntity(
                        title = cleanTitle,
                        amountCents = cents,
                        category = category,
                        type = type,
                        timestamp = timestamp,
                        currency = currency.code,
                        account = account.trim()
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
                dao.deleteLimit(category, currencyFlow.value.code)
            } else {
                dao.upsertLimit(BudgetLimitEntity(category = category, monthlyLimitCents = cents, currency = currencyFlow.value.code))
            }
        }
    }

    suspend fun importTransactions(entries: List<TransactionEntity>): Int {
        fun key(tx: TransactionEntity) = listOf(
            Instant.ofEpochMilli(tx.timestamp).atZone(ZoneId.systemDefault()).toLocalDate().toString(),
            tx.type.name, tx.category.trim().lowercase(), tx.title.trim().lowercase(),
            tx.amountCents.toString(), tx.currency, tx.account.trim().lowercase()
        )
        val seen = dao.observeTransactions().first().map(::key).toMutableSet()
        val fresh = entries.filter { seen.add(key(it)) }
        if (fresh.isNotEmpty()) dao.insertTransactions(fresh)
        return fresh.size
    }

    suspend fun buildBackup(): String = FolioBackup.encode(
        dao.observeTransactions().first(), dao.observeLimits().first(), dao.observeAccounts().first(),
        dao.observeTransfers().first(), dao.observeCustomCategories().first(), prefs.getCurrency().code,
        prefs.getUsdIqdRate(), prefs.getCycleDay(), prefs.isDarkTheme(), prefs.hideSummary()
    )

    suspend fun buildCsvExport(): String {
        val zone = ZoneId.systemDefault()
        val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
        return buildString {
            appendLine("Date,Type,Category,Title,Amount,Currency,Account")
            dao.observeTransactions().first().forEach { tx ->
                val amount = java.math.BigDecimal.valueOf(tx.amountCents, 2).toPlainString()
                appendLine(listOf(Instant.ofEpochMilli(tx.timestamp).atZone(zone).format(fmt), tx.type.name, tx.category, tx.title, amount, tx.currency, tx.account).joinToString(",") { csvQuote(it) })
            }
        }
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

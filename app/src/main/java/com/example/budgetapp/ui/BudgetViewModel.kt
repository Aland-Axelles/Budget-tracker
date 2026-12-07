package com.example.budgetapp.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.budgetapp.data.BudgetDao
import com.example.budgetapp.data.BudgetLimitEntity
import com.example.budgetapp.data.TransactionEntity
import com.example.budgetapp.data.TransactionType
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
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
}

data class BudgetUiState(
    val balanceCents: Long = 0L,
    val totalIncomeCents: Long = 0L,
    val totalExpenseCents: Long = 0L,
    val transactions: List<TransactionEntity> = emptyList(),
    val categoryProgress: List<CategoryProgress> = emptyList()
)

class BudgetViewModel(private val dao: BudgetDao) : ViewModel() {

    val defaultCategories = listOf(
        "Food",
        "Housing",
        "Transport",
        "Utilities",
        "Entertainment",
        "Salary",
        "Other"
    )

    val uiState: StateFlow<BudgetUiState> = combine(
        dao.observeTransactions(),
        dao.observeLimits()
    ) { transactions, limits ->
        val income = transactions
            .filter { it.type == TransactionType.INCOME }
            .sumOf { it.amountCents }
        val expense = transactions
            .filter { it.type == TransactionType.EXPENSE }
            .sumOf { it.amountCents }

        val spentByCategory = transactions
            .filter { it.type == TransactionType.EXPENSE }
            .groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amountCents } }

        val limitMap = limits.associate { it.category to it.monthlyLimitCents }
        val activeCategories = (spentByCategory.keys + limitMap.keys).sorted()

        val progressList = activeCategories.map { cat ->
            CategoryProgress(
                category = cat,
                spentCents = spentByCategory[cat] ?: 0L,
                limitCents = limitMap[cat] ?: 0L
            )
        }

        BudgetUiState(
            balanceCents = income - expense,
            totalIncomeCents = income,
            totalExpenseCents = expense,
            transactions = transactions,
            categoryProgress = progressList
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = BudgetUiState()
    )

    fun addTransaction(
        title: String,
        amountDollars: Double,
        category: String,
        type: TransactionType
    ) {
        val cents = (amountDollars * 100.0).roundToLong()
        if (title.isBlank() || cents <= 0L) return
        viewModelScope.launch {
            dao.insertTransaction(
                TransactionEntity(
                    title = title.trim(),
                    amountCents = cents,
                    category = category,
                    type = type
                )
            )
        }
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch { dao.deleteTransaction(tx) }
    }

    fun setCategoryLimit(category: String, limitDollars: Double) {
        val cents = (limitDollars * 100.0).roundToLong()
        if (cents <= 0L) return
        viewModelScope.launch {
            dao.upsertLimit(BudgetLimitEntity(category = category, monthlyLimitCents = cents))
        }
    }
}

class BudgetViewModelFactory(private val dao: BudgetDao) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        @Suppress("UNCHECKED_CAST")
        return BudgetViewModel(dao) as T
    }
}

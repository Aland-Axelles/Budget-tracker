package com.example.budgetapp.ui

import com.example.budgetapp.data.*
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Assert.*
import org.junit.Test

class WalletRegressionTest {
    @Test fun paydayBoundary() {
        assertEquals(YearMonth.of(2026,11), cycleMonth(LocalDate.of(2026,12,24),25))
        assertEquals(YearMonth.of(2026,12), cycleMonth(LocalDate.of(2026,12,25),25))
        assertEquals(YearMonth.of(2026,12), cycleMonth(LocalDate.of(2026,12,1),1))
        assertEquals(LocalDate.of(2027,2,28), cycleStart(YearMonth.of(2027,2),31))
        assertEquals(YearMonth.of(2027,2), cycleMonth(LocalDate.of(2027,2,28),31))
    }
    @Test fun exchangeAndExcludedWallets() {
        val accounts = listOf(WalletAccount("Cash","USD",100000),WalletAccount("Cash","IQD"),WalletAccount("Savings","USD",50000,true))
        val tx = listOf(TransactionEntity(title="Salary",amountCents=100000,category="Salary",type=TransactionType.INCOME,currency="USD",account="Cash"),
            TransactionEntity(title="Food",amountCents=1500000,category="Food",type=TransactionType.EXPENSE,currency="IQD",account="Cash"))
        val transfer = WalletTransfer(fromName="Cash",fromCurrency="USD",toName="Cash",toCurrency="IQD",sentCents=50000,receivedCents=85000000)
        val state = buildWalletState(tx,accounts,listOf(transfer),emptyList(),"1700")
        assertEquals(150000L,state.totalFor("USD"))
        assertEquals(200000L,state.totalFor("USD",true))
        assertEquals(83500000L,state.totalFor("IQD"))
        assertEquals(2,state.transactions.size)
        assertEquals(85000000L,convertedAmount(50000, BigDecimal("1700"),AppCurrency.IQD)!!)
    }
    @Test fun currencyValidation() {
        assertNull(parseWalletAmount("1.5",AppCurrency.IQD))
        assertEquals(150L,parseWalletAmount("1.50",AppCurrency.USD)!!)
        assertNull(convertedAmount(100,BigDecimal.ZERO,AppCurrency.IQD))
    }
}

package com.example.budgetapp.ui
import com.example.budgetapp.data.AppCurrency
import org.junit.Assert.*
import org.junit.Test
class QuickEntryTest {
    @Test fun iqdKeypad() {
        assertEquals("5000", listOf("5","0","0","0").fold("") { a,k -> appendQuickDigit(a,k,AppCurrency.IQD) })
        assertEquals("5",appendQuickDigit("5",".",AppCurrency.IQD))
        assertEquals("50",appendQuickDigit("500","⌫",AppCurrency.IQD))
    }
    @Test fun usdKeypad() {
        assertEquals("0.",appendQuickDigit("",".",AppCurrency.USD))
        assertEquals("12.34",appendQuickDigit("12.34","5",AppCurrency.USD))
        assertEquals("12.3",appendQuickDigit("12.34","⌫",AppCurrency.USD))
    }
}

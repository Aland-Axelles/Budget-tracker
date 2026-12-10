package com.example.budgetapp.data

import android.content.Context
import java.text.NumberFormat
import java.util.Locale

enum class AppCurrency(
    val code: String,
    val symbol: String,
    val displayName: String,
    val decimals: Int
) {
    USD("USD", "$", "US Dollar ($)", 2),
    IQD("IQD", "IQD", "Iraqi Dinar (IQD)", 0),
    EUR("EUR", "€", "Euro (€)", 2),
    GBP("GBP", "£", "British Pound (£)", 2);

    fun format(amountCents: Long): String {
        val isNegative = amountCents < 0
        val absCents = kotlin.math.abs(amountCents)
        val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = decimals
            maximumFractionDigits = decimals
        }
        val value = absCents / 100.0
        val formatted = formatter.format(value)
        val sign = if (isNegative) "-" else ""
        return if (this == IQD) {
            "$sign$formatted IQD"
        } else {
            "$sign$symbol$formatted"
        }
    }
}

class UserPrefs(context: Context) {
    private val prefs = context.getSharedPreferences("budget_tracker_prefs", Context.MODE_PRIVATE)

    fun getCurrency(): AppCurrency {
        val code = prefs.getString("currency", AppCurrency.USD.code)
        return AppCurrency.entries.firstOrNull { it.code == code } ?: AppCurrency.USD
    }

    fun setCurrency(currency: AppCurrency) {
        prefs.edit().putString("currency", currency.code).apply()
    }

    fun getUsdIqdRate(): String = prefs.getString("usd_iqd_rate", "") ?: ""
    fun setUsdIqdRate(rate: String) { prefs.edit().putString("usd_iqd_rate", rate).apply() }

    fun getCycleDay(): Int = prefs.getInt("cycle_day", 25).coerceIn(1,31)
    fun setCycleDay(day: Int) { prefs.edit().putInt("cycle_day", day.coerceIn(1,31)).apply() }
    fun hideSummary(): Boolean = prefs.getBoolean("hide_summary", false)
    fun setHideSummary(hide: Boolean) { prefs.edit().putBoolean("hide_summary", hide).apply() }

    fun isDarkTheme(): Boolean = prefs.getBoolean("dark_theme", true)

    fun setDarkTheme(enabled: Boolean) {
        prefs.edit().putBoolean("dark_theme", enabled).apply()
    }
}

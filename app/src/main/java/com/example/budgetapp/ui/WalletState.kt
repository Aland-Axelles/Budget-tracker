package com.example.budgetapp.ui

import com.example.budgetapp.data.*
import java.math.BigDecimal
import java.math.RoundingMode

data class AccountBalance(val account: WalletAccount, val balanceCents: Long, val recordedNet: Long)

data class WalletState(
    val accounts: List<AccountBalance> = emptyList(),
    val transfers: List<WalletTransfer> = emptyList(),
    val categories: List<WalletCategory> = emptyList(),
    val usdIqdRate: String = "",
    val transactions: List<TransactionEntity> = emptyList()
) {
    fun totalFor(code: String, includeExcluded: Boolean = false): Long =
        accounts.filter { it.account.currency == code && (includeExcluded || !it.account.excluded) }.sumOf { it.balanceCents }
    fun categoriesFor(type: TransactionType): List<CategoryMeta> =
        (CategoryCatalog.forType(type) + categories.filter { it.type == type.name }.map { CategoryCatalog.metaFor(it.name) })
            .distinctBy { it.name.lowercase() }
}

internal fun buildWalletState(
    transactions: List<TransactionEntity>, accounts: List<WalletAccount>, transfers: List<WalletTransfer>,
    categories: List<WalletCategory>, rate: String
): WalletState {
    val keys = linkedMapOf<Pair<String,String>, WalletAccount>()
    accounts.forEach { keys[it.name to it.currency] = it }
    fun ensure(name: String, currency: String) { keys.putIfAbsent(name to currency, WalletAccount(name, currency)) }
    transactions.forEach { ensure(it.account, it.currency) }
    transfers.forEach { ensure(it.fromName,it.fromCurrency); ensure(it.toName,it.toCurrency) }
    val balances = keys.values.map { a ->
        val tx = transactions.filter { it.account == a.name && it.currency == a.currency }
        val net = tx.sumOf { if (it.type == TransactionType.INCOME) it.amountCents else -it.amountCents } +
            transfers.filter { it.toName == a.name && it.toCurrency == a.currency }.sumOf { it.receivedCents } -
            transfers.filter { it.fromName == a.name && it.fromCurrency == a.currency }.sumOf { it.sentCents }
        AccountBalance(a, a.openingCents + net, net)
    }.sortedWith(compareBy({ it.account.currency }, { it.account.name }))
    val inferred = transactions.map { WalletCategory(it.category, it.type.name) }
    return WalletState(balances, transfers, (categories + inferred).distinctBy { it.name.lowercase() to it.type }, rate, transactions)
}

internal fun parseWalletAmount(raw: String, currency: AppCurrency, signed: Boolean = false): Long? = runCatching {
    val n = raw.trim().toBigDecimal()
    require(n.abs() < BigDecimal("1000000000000") && (signed || n.signum() > 0))
    require(n.stripTrailingZeros().scale() <= currency.decimals)
    n.movePointRight(2).longValueExact()
}.getOrNull()

internal fun convertedAmount(sent: Long, rate: BigDecimal, destination: AppCurrency): Long? = runCatching {
    require(sent > 0 && rate.signum() > 0)
    val major = BigDecimal.valueOf(sent, 2).multiply(rate).setScale(destination.decimals, RoundingMode.HALF_UP)
    require(major.signum() > 0 && major < BigDecimal("1000000000000"))
    major.movePointRight(2).longValueExact()
}.getOrNull()

internal fun currencyOf(code: String): AppCurrency = AppCurrency.entries.first { it.code == code }
internal fun majorText(cents: Long): String = BigDecimal.valueOf(cents,2).stripTrailingZeros().toPlainString()

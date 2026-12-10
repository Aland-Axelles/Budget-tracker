package com.example.budgetapp.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.budgetapp.data.*
import java.math.BigDecimal
import java.math.MathContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
internal fun WalletScreen(state: WalletState, vm: BudgetViewModel, modifier: Modifier = Modifier, onBack: () -> Unit, onEditEntry: (TransactionEntity) -> Unit, hideSummary: Boolean = false) {
    var create by remember { mutableStateOf(false) }
    var editing by remember { mutableStateOf<AccountBalance?>(null) }
    var transfer by remember { mutableStateOf(false) }
    var editingTransfer by remember { mutableStateOf<WalletTransfer?>(null) }
    var category by remember { mutableStateOf(false) }
    var rate by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf<Pair<String,String>?>(null) }
    fun money(code: String, cents: Long) = if (hideSummary) "••••" else currencyOf(code).format(cents)
    val selectedAccount = state.accounts.firstOrNull { it.account.name to it.account.currency == selected }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(if (selectedAccount == null) "Your wallets" else selectedAccount.account.name.ifBlank { "Unassigned" }, style = MaterialTheme.typography.headlineMedium)
            TextButton(onClick = { if (selected != null) selected = null else onBack() }) { Text("Back") }
        }
        if (selectedAccount != null) {
            val a = selectedAccount.account
            WalletCard {
                Text("CURRENT BALANCE", style = MaterialTheme.typography.labelMedium)
                Text(money(a.currency, selectedAccount.balanceCents), style = MaterialTheme.typography.headlineLarge)
                Text("Opening balance: " + money(a.currency, a.openingCents))
                Text(if (a.excluded) "Excluded from available balance" else "Included in available balance", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { editing = selectedAccount }) { Text("Account settings / reconcile") }
            }
            Text("Account activity", style = MaterialTheme.typography.titleLarge)
            val entries = state.transactions.filter { it.account == a.name && it.currency == a.currency }
            entries.forEach { tx ->
                WalletCard {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(tx.title, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Text((if (tx.type == TransactionType.INCOME) "+" else "−") + currencyOf(a.currency).format(tx.amountCents))
                    }
                    Text(tx.category + " · " + walletDate(tx.timestamp), style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = { onEditEntry(tx) }) { Text("Edit") }
                }
            }
            state.transfers.filter { (it.fromName == a.name && it.fromCurrency == a.currency) || (it.toName == a.name && it.toCurrency == a.currency) }.forEach { tx ->
                TransferRow(tx) { editingTransfer = tx }
            }
            if (entries.isEmpty() && state.transfers.none { (it.fromName == a.name && it.fromCurrency == a.currency) || (it.toName == a.name && it.toCurrency == a.currency) }) Text("No activity yet")
        } else {
            Text("Balances include opening funds and all recorded account activity.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            state.accounts.groupBy { it.account.currency }.forEach { (code, accounts) ->
                WalletCard {
                    Text(code + " AVAILABLE", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    Text(money(code, state.totalFor(code)), style = MaterialTheme.typography.headlineMedium)
                    if (accounts.any { it.account.excluded }) Text("Including excluded: " + money(code, state.totalFor(code, true)), style = MaterialTheme.typography.bodySmall)
                }
                accounts.forEach { balance ->
                    val a = balance.account
                    Surface(onClick = { selected = a.name to a.currency }, shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Rounded.AccountBalanceWallet, null, tint = MaterialTheme.colorScheme.primary)
                            Column(Modifier.weight(1f)) {
                                Text(a.name.ifBlank { "Unassigned" }, fontWeight = FontWeight.Bold)
                                Text(a.currency + if (a.excluded) " · Excluded" else "", style = MaterialTheme.typography.labelMedium)
                            }
                            Text(money(a.currency, balance.balanceCents), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
            if (state.accounts.isEmpty()) Text("Create your first account, e.g. Cash, Bank or Card.")
            Button(onClick = { create = true }, modifier = Modifier.fillMaxWidth()) { Text("+ Add account") }
            OutlinedButton(onClick = { transfer = true }, enabled = state.accounts.count { it.account.name.isNotBlank() } >= 2, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Rounded.SwapHoriz, null); Spacer(Modifier.width(8.dp)); Text("Transfer / exchange")
            }
            if (state.accounts.count { it.account.name.isNotBlank() } < 2) Text("Create two named accounts to transfer money.", style = MaterialTheme.typography.bodySmall)
            WalletCard {
                Text("Custom exchange rate", style = MaterialTheme.typography.titleMedium)
                Text(if (state.usdIqdRate.isBlank()) "USD → IQD: not set" else "1 USD = " + state.usdIqdRate + " IQD")
                Text("Used as the default for new USD/IQD transfers; each transfer keeps its actual amounts.", style = MaterialTheme.typography.bodySmall)
                OutlinedButton(onClick = { rate = true }) { Text("Set rate") }
                if (state.usdIqdRate.isNotBlank()) {
                    val usd = state.totalFor("USD")
                    val iqd = state.totalFor("IQD")
                    val total = runCatching { BigDecimal.valueOf(usd,2) + BigDecimal.valueOf(iqd,2).divide(state.usdIqdRate.toBigDecimal(), MathContext.DECIMAL64) }.getOrNull()
                    if (total != null) Text("Available USD + IQD: " + if (hideSummary) "••••" else "$" + total.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString(), fontWeight = FontWeight.Bold)
                }
            }
            WalletCard {
                Text("Categories", style = MaterialTheme.typography.titleMedium)
                Text("Create your own income and expense categories. They are also available in budgets.")
                OutlinedButton(onClick = { category = true }) { Text("+ Add category") }
                state.categories.forEach { Text(it.name + " · " + it.type.lowercase(), style = MaterialTheme.typography.bodySmall) }
            }
            Text("Transfer history", style = MaterialTheme.typography.titleLarge)
            if (state.transfers.isEmpty()) Text("No transfers yet.")
            state.transfers.forEach { tx -> TransferRow(tx) { editingTransfer = tx } }
        }
    }
    if (create || editing != null) AccountDialog(state, editing, { create = false; editing = null }, { vm.saveWalletAccount(it); create = false; editing = null })
    if (transfer || editingTransfer != null) TransferDialog(state, editingTransfer, { transfer = false; editingTransfer = null }, { vm.saveWalletTransfer(it); transfer = false; editingTransfer = null }, { vm.deleteWalletTransfer(it); editingTransfer = null })
    if (category) NewCategoryDialog(state, null, { category = false }, { name, type -> vm.addWalletCategory(name,type); category = false })
    if (rate) RateDialog(state.usdIqdRate, { rate = false }, { vm.saveUsdIqdRate(it); rate = false })
}

@Composable
private fun WalletCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

private fun walletDate(timestamp: Long): String = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("MMM d, yyyy"))

@Composable
private fun TransferRow(tx: WalletTransfer, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(18.dp), color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(tx.fromName + " → " + tx.toName, fontWeight = FontWeight.Bold)
            Text(currencyOf(tx.fromCurrency).format(tx.sentCents) + " → " + currencyOf(tx.toCurrency).format(tx.receivedCents))
            if (tx.fromCurrency != tx.toCurrency) Text("Actual rate: " + BigDecimal.valueOf(tx.receivedCents).divide(BigDecimal.valueOf(tx.sentCents), MathContext.DECIMAL64).stripTrailingZeros().toPlainString() + " " + tx.toCurrency + "/" + tx.fromCurrency, style = MaterialTheme.typography.bodySmall)
            Text(walletDate(tx.timestamp) + if (tx.note.isBlank()) "" else " · " + tx.note, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun AccountDialog(state: WalletState, existing: AccountBalance?, dismiss: () -> Unit, save: (WalletAccount) -> Unit) {
    var name by remember { mutableStateOf(existing?.account?.name ?: "") }
    var code by remember { mutableStateOf(existing?.account?.currency ?: "USD") }
    var reconcile by remember { mutableStateOf(existing != null) }
    var excluded by remember { mutableStateOf(existing?.account?.excluded ?: false) }
    var amount by remember { mutableStateOf(majorText(existing?.balanceCents ?: 0L)) }
    val currency = currencyOf(code)
    val parsed = parseWalletAmount(amount, currency, signed = true)
    val duplicate = existing == null && state.accounts.any { it.account.name.equals(name.trim(), true) && it.account.currency == code }
    AlertDialog(onDismissRequest = dismiss, title = { Text(if (existing == null) "New account" else "Account settings") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (existing == null) {
                    OutlinedTextField(name, { name = it }, label = { Text("Account name") }, singleLine = true)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        AppCurrency.entries.forEach { c -> FilterChip(selected = code == c.code, onClick = { code = c.code }, label = { Text(c.code) }) }
                    }
                } else Text(existing.account.name.ifBlank { "Unassigned" } + " · " + code)
                if (existing != null) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(selected = reconcile, onClick = { reconcile = true; amount = majorText(existing.balanceCents) }, label = { Text("Current") })
                    FilterChip(selected = !reconcile, onClick = { reconcile = false; amount = majorText(existing.account.openingCents) }, label = { Text("Opening") })
                }
                OutlinedTextField(amount, { amount = it }, label = { Text(if (reconcile) "Actual current balance ($code)" else "Opening balance ($code)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                Text(if (reconcile) "Reconciliation changes the opening balance, not income or spending." else "Enter funds held before your earliest recorded activity.", style = MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) { Text("Exclude from available total", Modifier.weight(1f)); Switch(checked = excluded, onCheckedChange = { excluded = it }) }
                if (existing != null && parsed != null) Text("New current balance: " + currency.format(if (reconcile) parsed else parsed + existing.recordedNet))
                if (duplicate) Text("This account already exists.", color = MaterialTheme.colorScheme.error)
            }
        }, confirmButton = { TextButton(enabled = parsed != null && (existing != null || name.trim().isNotEmpty()) && !duplicate, onClick = { parsed?.let { save(WalletAccount(name.trim(), code, if (reconcile && existing != null) it - existing.recordedNet else it, excluded)) } }) { Text("Save") } },
        dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } })
}

@Composable
internal fun NewCategoryDialog(state: WalletState, initialType: TransactionType?, dismiss: () -> Unit, save: (String, TransactionType) -> Unit) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(initialType ?: TransactionType.EXPENSE) }
    val duplicate = state.categoriesFor(type).any { it.name.equals(name.trim(), true) }
    AlertDialog(onDismissRequest = dismiss, title = { Text("Create category") }, text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (initialType == null) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                TransactionType.entries.forEach { t -> FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t.name.lowercase().replaceFirstChar { it.uppercase() }) }) }
            }
            OutlinedTextField(name, { name = it }, label = { Text("Category name") }, singleLine = true)
            if (duplicate) Text("Category already exists.", color = MaterialTheme.colorScheme.error)
        }
    }, confirmButton = { TextButton(enabled = name.trim().isNotEmpty() && !duplicate, onClick = { save(name.trim(), type) }) { Text("Add") } }, dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } })
}

@Composable
private fun RateDialog(initial: String, dismiss: () -> Unit, save: (String) -> Unit) {
    var rate by remember { mutableStateOf(initial) }
    val n = rate.toBigDecimalOrNull()
    AlertDialog(onDismissRequest = dismiss, title = { Text("Custom USD/IQD rate") }, text = {
        Column {
            OutlinedTextField(rate, { rate = it }, label = { Text("IQD for 1 USD") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
            Text("Leave blank to remove the default. No online rate is used.", style = MaterialTheme.typography.bodySmall)
        }
    }, confirmButton = { TextButton(enabled = rate.isBlank() || (n != null && n.signum() > 0 && n < BigDecimal("1000000000")), onClick = { save(n?.stripTrailingZeros()?.toPlainString() ?: "") }) { Text("Save") } }, dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } })
}

@Composable
private fun TransferDialog(state: WalletState, existing: WalletTransfer?, dismiss: () -> Unit, save: (WalletTransfer) -> Unit, delete: (WalletTransfer) -> Unit) {
    val accounts = state.accounts.map { it.account }.filter { it.name.isNotBlank() }
    var from by remember { mutableStateOf(accounts.firstOrNull { it.name == existing?.fromName && it.currency == existing?.fromCurrency }) }
    var to by remember { mutableStateOf(accounts.firstOrNull { it.name == existing?.toName && it.currency == existing?.toCurrency }) }
    var sent by remember { mutableStateOf(existing?.let { majorText(it.sentCents) } ?: "") }
    var receivedOverride by remember { mutableStateOf(existing?.let { majorText(it.receivedCents) } ?: "") }
    var rate by remember { mutableStateOf("") }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var timestamp by remember { mutableStateOf(existing?.timestamp ?: System.currentTimeMillis()) }
    var showDelete by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val a = from; val b = to
    val same = a != null && b != null && a.currency == b.currency
    val sentCents = a?.let { parseWalletAmount(sent,currencyOf(it.currency)) }
    val defaultRate = state.usdIqdRate.toBigDecimalOrNull()?.takeIf { it.signum() > 0 }
    val effectiveRate = rate.toBigDecimalOrNull() ?: if (rate.isBlank() && a != null && b != null && defaultRate != null) {
        when { a.currency == "USD" && b.currency == "IQD" -> defaultRate
            a.currency == "IQD" && b.currency == "USD" -> BigDecimal.ONE.divide(defaultRate, MathContext.DECIMAL64)
            else -> null }
    } else null
    val received = when {
        same -> sentCents
        b == null -> null
        receivedOverride.isNotBlank() -> parseWalletAmount(receivedOverride,currencyOf(b.currency))
        sentCents != null && effectiveRate != null -> convertedAmount(sentCents,effectiveRate,currencyOf(b.currency))
        else -> null
    }
    val valid = a != null && b != null && (a.name != b.name || a.currency != b.currency) && sentCents != null && received != null
    val sourceBalance = state.accounts.firstOrNull { it.account == a }?.balanceCents
    AlertDialog(onDismissRequest = dismiss, title = { Text(if (existing == null) "Transfer money" else "Edit transfer") }, text = {
        Column(Modifier.heightIn(max = 490.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AccountSelector("From account", accounts, from) { from = it; receivedOverride = ""; rate = "" }
            AccountSelector("To account", accounts, to) { to = it; receivedOverride = ""; rate = "" }
            OutlinedTextField(sent, { sent = it }, label = { Text("Amount sent" + (a?.let { " (" + it.currency + ")" } ?: "")) }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
            if (!same && a != null && b != null) {
                OutlinedTextField(rate, { rate = it; receivedOverride = "" }, label = { Text(b.currency + " per 1 " + a.currency) }, placeholder = { Text(effectiveRate?.stripTrailingZeros()?.toPlainString() ?: "Custom rate") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                OutlinedTextField(receivedOverride, { receivedOverride = it }, label = { Text("Actual received (optional)") }, placeholder = { Text(received?.let { majorText(it) } ?: "") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
            }
            if (received != null && b != null) Text("Receives " + currencyOf(b.currency).format(received), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            if (sentCents != null && sourceBalance != null && sentCents > sourceBalance + (existing?.takeIf { it.fromName == a?.name && it.fromCurrency == a?.currency }?.sentCents ?: 0L)) Text("This transfer may leave the source account negative.", color = MaterialTheme.colorScheme.error)
            TextButton(onClick = {
                val date = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
                DatePickerDialog(context, { _, y, m, d -> timestamp = LocalDate.of(y,m+1,d).atTime(12,0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() },date.year,date.monthValue-1,date.dayOfMonth).show()
            }) { Text(walletDate(timestamp)) }
            OutlinedTextField(note, { note = it }, label = { Text("Note (optional)") }, singleLine = true)
            Text("Transfers do not count as income or spending.", style = MaterialTheme.typography.bodySmall)
            if (existing != null) TextButton(onClick = { showDelete = true }) { Text("Delete transfer", color = MaterialTheme.colorScheme.error) }
        }
    }, confirmButton = { TextButton(enabled = valid, onClick = {
        if (a != null && b != null && sentCents != null && received != null) save(WalletTransfer(existing?.id ?: 0L,a.name,a.currency,b.name,b.currency,sentCents,received,timestamp,note.trim()))
    }) { Text("Save transfer") } }, dismissButton = { TextButton(onClick = dismiss) { Text("Cancel") } })
    if (showDelete && existing != null) AlertDialog(onDismissRequest = { showDelete = false }, title = { Text("Delete transfer?") }, text = { Text("Both account balances will be recalculated.") }, confirmButton = { TextButton(onClick = { delete(existing) }) { Text("Delete") } }, dismissButton = { TextButton(onClick = { showDelete = false }) { Text("Cancel") } })
}

@Composable
internal fun AccountSelector(label: String, accounts: List<WalletAccount>, selected: WalletAccount?, onSelect: (WalletAccount) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) { Text(label + ": " + (selected?.let { it.name.ifBlank { "Unassigned" } + " · " + it.currency } ?: "Select")) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            accounts.forEach { account -> DropdownMenuItem(text = { Text(account.name.ifBlank { "Unassigned" } + " · " + account.currency) }, onClick = { open = false; onSelect(account) }) }
        }
    }
}

package com.example.budgetapp.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Backspace
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.budgetapp.data.*
import java.math.BigDecimal

internal fun appendQuickDigit(amount: String, key: String, currency: AppCurrency): String {
    if (key == "⌫") return amount.dropLast(1)
    val candidate = if (key == "." && amount.isEmpty()) "0." else if (amount == "0" && key != ".") key else amount + key
    if (candidate.length > 14) return amount
    val pattern = if (currency.decimals == 0) Regex("""\d*""") else Regex("""\d*\.?\d{0,2}""")
    return if (candidate.matches(pattern)) candidate else amount
}

@Composable
internal fun QuickEntryScreen(wallet: WalletState, fallback: AppCurrency, initialType: TransactionType, busy: Boolean,
    error: String?, onClose: () -> Unit, onOpenFull: () -> Unit, onSave: (TransactionEntity) -> Unit) {
    val recent = wallet.transactions.sortedByDescending { it.timestamp }
    val last = recent.firstOrNull { it.type == initialType }
    var type by rememberSaveable { mutableStateOf(initialType) }
    var code by rememberSaveable { mutableStateOf(last?.currency ?: fallback.code) }
    var account by rememberSaveable { mutableStateOf(last?.account ?: wallet.accounts.firstOrNull { it.account.currency == code && it.account.name.isNotBlank() && !it.account.excluded }?.account?.name ?: "") }
    var category by rememberSaveable { mutableStateOf(last?.category ?: "") }
    var amount by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var showNote by rememberSaveable { mutableStateOf(false) }
    var allCategories by rememberSaveable { mutableStateOf(false) }
    val currency = currencyOf(code)
    val haptic = LocalHapticFeedback.current
    val parsed = parseWalletAmount(amount, currency)
    val choices = (wallet.accounts.map { it.account } + WalletAccount("",code)).filter { it.currency == code }.distinctBy { it.name }
    val selectedAccount = choices.firstOrNull { it.name == account }
    val catalog = wallet.categoriesFor(type)
    val ordered = (recent.filter { it.type == type }.map { it.category } + catalog.map { it.name }).distinct().mapNotNull { name -> catalog.firstOrNull { it.name == name } }
    val selectedCategory = catalog.firstOrNull { it.name == category }
    val valid = !busy && parsed != null && selectedCategory != null && selectedAccount != null
    val submit = {
        if (valid && parsed != null) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onSave(TransactionEntity(title = note.trim().ifBlank { category }, amountCents = parsed, category = category,
                type = type, timestamp = System.currentTimeMillis(), currency = code, account = account))
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(enabled = !busy, onClick = onClose) { Icon(Icons.Rounded.Close, "Close quick entry") }
                Text("Quick entry", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                TextButton(enabled = !busy, onClick = onOpenFull) { Text("Full editor") }
            }
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (error != null) Text(error, color = MaterialTheme.colorScheme.error)
                    if (!valid && !busy) Text(when { parsed == null -> "Enter an amount"; selectedCategory == null -> "Choose a category"; else -> "Choose an account" }, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    QuickSaveControl(valid, busy, if (type == TransactionType.EXPENSE) "Save expense" else "Save income", submit)
                }
            }
        },
        modifier = Modifier.imePadding()
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TransactionType.entries.forEach { t ->
                    FilterChip(selected = type == t, enabled = !busy, onClick = {
                        if (type != t) {
                            type = t
                            val previous = recent.firstOrNull { it.type == t && it.currency == code }
                            category = previous?.category ?: ""
                            if (previous != null) account = previous.account
                        }
                    }, label = { Text(if (t == TransactionType.EXPENSE) "Expense" else "Income") }, modifier = Modifier.weight(1f))
                }
                (listOf(AppCurrency.USD,AppCurrency.IQD) + currency).distinct().forEach { c ->
                    FilterChip(selected = code == c.code, enabled = !busy, onClick = {
                        if (code != c.code) {
                            code = c.code; amount = ""
                            account = recent.firstOrNull { it.type == type && it.currency == code }?.account
                                ?: wallet.accounts.firstOrNull { it.account.currency == code && !it.account.excluded && it.account.name.isNotBlank() }?.account?.name ?: ""
                        }
                    }, label = { Text(c.code) })
                }
            }
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(vertical = 10.dp, horizontal = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(if (type == TransactionType.EXPENSE) "AMOUNT SPENT" else "AMOUNT RECEIVED", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    val display = amount.ifBlank { "0" }
                    Text(display, fontSize = if (display.length > 10) 28.sp else 46.sp, fontWeight = FontWeight.Bold, maxLines = 1, color = MaterialTheme.colorScheme.primary)
                    Text(code, style = MaterialTheme.typography.labelMedium)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (if (currency == AppCurrency.IQD) listOf(1000,5000,10000,25000) else listOf(5,10,20,50)).forEach { n ->
                    Surface(onClick = { if (!busy) { val next = (amount.toBigDecimalOrNull() ?: BigDecimal.ZERO).add(BigDecimal.valueOf(n.toLong())).stripTrailingZeros().toPlainString(); if (next.length <= 14) amount = next } },
                        modifier = Modifier.weight(1f), shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Box(Modifier.height(40.dp), contentAlignment = Alignment.Center) { Text(if (n >= 1000) "+${n/1000}k" else "+$n", style = MaterialTheme.typography.labelMedium) }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Category", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { allCategories = true }) { Text("All categories") }
            }
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                val visible = (listOfNotNull(selectedCategory) + ordered).distinctBy { it.name }.take(6)
                visible.forEach { meta ->
                    Surface(onClick = { if (!busy) category = meta.name }, shape = RoundedCornerShape(15.dp),
                        color = if (category == meta.name) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface) {
                        Column(Modifier.width(74.dp).height(66.dp).padding(5.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                            Icon(meta.icon, null, tint = if (category == meta.name) MaterialTheme.colorScheme.onPrimaryContainer else meta.color, modifier = Modifier.size(21.dp))
                            Text(meta.name, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
            AccountSelector(if (type == TransactionType.INCOME) "Deposit to" else "Pay from", choices, selectedAccount) { if (!busy) account = it.name }
            if (selectedAccount?.name.isNullOrBlank()) Text("Unassigned · choose a wallet if you want its balance updated", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val rows = listOf(listOf("1","2","3"),listOf("4","5","6"),listOf("7","8","9"),listOf(if (currency.decimals == 0) "000" else ".","0","⌫"))
            rows.forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { key ->
                        Surface(onClick = { if (!busy) { amount = if (key == "000") (1..3).fold(amount) { a, _ -> appendQuickDigit(a,"0",currency) } else appendQuickDigit(amount,key,currency) } }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface) {
                            Box(Modifier.height(49.dp), contentAlignment = Alignment.Center) {
                                if (key == "⌫") Icon(Icons.Rounded.Backspace, "Backspace") else Text(key, fontSize = 23.sp, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            }
            TextButton(onClick = { showNote = !showNote }) { Text(if (showNote) "Hide note" else "+ Optional note") }
            if (showNote) OutlinedTextField(note, { note = it }, label = { Text("Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
    }
    if (allCategories) AlertDialog(onDismissRequest = { allCategories = false }, title = { Text("Choose category") },
        text = { Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState())) {
            ordered.forEach { meta -> TextButton(onClick = { category = meta.name; allCategories = false }, modifier = Modifier.fillMaxWidth()) {
                Icon(meta.icon, null, tint = meta.color); Spacer(Modifier.width(10.dp)); Text(meta.name, Modifier.weight(1f))
            } }
        } }, confirmButton = { TextButton(onClick = { allCategories = false }) { Text("Close") } })
}

@Composable
private fun QuickSaveControl(enabled: Boolean, busy: Boolean, label: String, onSave: () -> Unit) {
    var fraction by remember { mutableFloatStateOf(0f) }
    val latestSave by rememberUpdatedState(onSave)
    val latestEnabled by rememberUpdatedState(enabled)
    val primary = MaterialTheme.colorScheme.primary
    val onPrimary = MaterialTheme.colorScheme.onPrimary
    BoxWithConstraints(Modifier.fillMaxWidth().height(56.dp).clip(RoundedCornerShape(18.dp))
        .background(if (enabled) primary else MaterialTheme.colorScheme.surfaceVariant)
        .pointerInput(enabled) {
            detectHorizontalDragGestures(onDragStart = { fraction = 0f }, onDragCancel = { fraction = 0f }, onDragEnd = {
                val commit = fraction >= .65f && latestEnabled
                fraction = 0f
                if (commit) latestSave()
            }) { change, delta ->
                if (latestEnabled) { change.consume(); fraction = (fraction + delta / size.width.coerceAtLeast(1)).coerceIn(0f,1f) }
            }
        }
        .clickable(enabled = enabled, onClick = onSave),
        contentAlignment = Alignment.Center) {
        if (enabled && fraction > 0f) Box(Modifier.align(Alignment.CenterStart).fillMaxWidth(fraction).fillMaxHeight().background(onPrimary.copy(alpha = .15f)))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (busy) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            else Icon(Icons.Rounded.ArrowForward, null, tint = if (enabled) onPrimary else MaterialTheme.colorScheme.onSurfaceVariant)
            Text(if (busy) "Saving…" else "$label · tap or swipe", color = if (enabled) onPrimary else MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
        }
    }
}

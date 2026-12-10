package com.example.budgetapp.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.sp
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.ui.semantics.Role
import com.example.budgetapp.ui.theme.Citron
import com.example.budgetapp.ui.theme.Ink
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.layout.statusBarsPadding
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.imePadding
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.budgetapp.data.AppCurrency
import com.example.budgetapp.data.TransactionEntity
import com.example.budgetapp.data.TransactionType
import com.example.budgetapp.ui.theme.AmberWarn
import com.example.budgetapp.ui.theme.CoralRed
import com.example.budgetapp.ui.theme.Emerald
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetAppRoot(viewModel: BudgetViewModel, openFullEntry: Boolean = false) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val wallet by viewModel.walletState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showEditorSheet by remember { mutableStateOf(openFullEntry) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var editingLimitCategory by remember { mutableStateOf<String?>(null) }
    var importPreview by remember { mutableStateOf<List<TransactionEntity>?>(null) }
    var importing by remember { mutableStateOf(false) }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            try {
                importPreview = withContext(Dispatchers.IO) {
                    val input = context.contentResolver.openInputStream(uri) ?: error("Cannot open CSV")
                    val text = input.bufferedReader().use { reader ->
                        val data = CharArray(2_000_001)
                        var count = 0
                        while (count < data.size) {
                            val n = reader.read(data, count, data.size - count)
                            if (n < 0) break
                            count += n
                        }
                        String(data, 0, count)
                    }
                    parseBudgetCsv(text)
                }
            } catch (e: Exception) { snackbarHostState.showSnackbar(e.message ?: "Import failed") }
        }
    }

    val backupLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) scope.launch {
            try {
                val backup = viewModel.buildBackup()
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri) ?: error("Cannot open backup destination")
                    output.use { it.write(backup.toByteArray(Charsets.UTF_8)) }
                }
                snackbarHostState.showSnackbar("Full JSON backup saved")
            } catch (e: Exception) { snackbarHostState.showSnackbar(e.message ?: "Backup failed") }
        }
    }
    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) scope.launch {
            try {
                val csv = viewModel.buildCsvExport()
                withContext(Dispatchers.IO) {
                    val output = context.contentResolver.openOutputStream(uri) ?: error("Cannot open CSV destination")
                    output.use { it.write(csv.toByteArray(Charsets.UTF_8)) }
                }
                snackbarHostState.showSnackbar("Exported all currencies")
            } catch (e: Exception) { snackbarHostState.showSnackbar("Export failed: ${e.message}") }
        }
    }

    fun handleDelete(tx: TransactionEntity) {
        viewModel.deleteTransaction(tx)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val res = snackbarHostState.showSnackbar(
                message = "Deleted '${tx.title}'",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (res == SnackbarResult.ActionPerformed) {
                viewModel.restoreTransaction(tx)
            }
        }
    }

    if (showEditorSheet) {
        TransactionEditorSheet(
            existing = editingTransaction,
            currency = state.currency,
            wallet = wallet,
            onNewCategory = viewModel::addWalletCategory,
            onWallets = { showEditorSheet = false; editingTransaction = null; selectedTab = 5 },
            onDismiss = {
                showEditorSheet = false
                editingTransaction = null
            },
            onSave = { title, amount, category, type, timestamp, currency, account ->
                viewModel.saveTransaction(
                    existingId = editingTransaction?.id,
                    title = title,
                    amountMajor = amount,
                    category = category,
                    type = type,
                    timestamp = timestamp,
                    currency = currency,
                    account = account
                )
                viewModel.setCurrency(currency)
                showEditorSheet = false
                editingTransaction = null
            },
            onDelete = editingTransaction?.let { tx ->
                {
                    showEditorSheet = false
                    editingTransaction = null
                    handleDelete(tx)
                }
            }
        )
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 20.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("folio.", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.primary)
                    Text("PERSONAL FINANCE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, letterSpacing = 1.3.sp)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Row(Modifier.padding(3.dp)) {
                            (listOf(AppCurrency.USD, AppCurrency.IQD) + state.currency).distinct().forEach { curr ->
                                Surface(onClick = { viewModel.setCurrency(curr) }, shape = RoundedCornerShape(50),
                                    color = if (state.currency == curr) MaterialTheme.colorScheme.primary else Color.Transparent,
                                    contentColor = if (state.currency == curr) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant) {
                                    Box(Modifier.heightIn(min = 42.dp).padding(horizontal = 13.dp), contentAlignment = Alignment.Center) { Text(curr.code, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium) }
                                }
                            }
                        }
                    }
                    IconButton(onClick = { selectedTab = 4 }) { Icon(Icons.Rounded.Settings, "Settings") }
                }
            }
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface, shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp)) {
                Row(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                    FolioNavItem("Home", Icons.Rounded.Home, selectedTab == 0, { selectedTab = 0 }, Modifier.weight(1f))
                    FolioNavItem("Activity", Icons.Rounded.ReceiptLong, selectedTab == 2, { selectedTab = 2 }, Modifier.weight(1f))
                    Surface(onClick = { context.startActivity(com.example.budgetapp.QuickEntryActivity.intent(context)) }, color = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary, shape = RoundedCornerShape(21.dp), modifier = Modifier.size(60.dp)) {
                        Box(contentAlignment = Alignment.Center) { Icon(Icons.Rounded.Add, "Quick entry", modifier = Modifier.size(32.dp)) }
                    }
                    FolioNavItem("Wallets", Icons.Rounded.AccountBalanceWallet, selectedTab == 5, { selectedTab = 5 }, Modifier.weight(1f))
                    FolioNavItem("Insights", Icons.Rounded.BarChart, selectedTab == 3, { selectedTab = 3 }, Modifier.weight(1f))
                }
            }
        }
    ) { padding ->
        when (selectedTab) {
            0 -> OverviewTab(
                state = state,
                modifier = Modifier.padding(padding),
                onPrevMonth = viewModel::previousMonth,
                onNextMonth = viewModel::nextMonth,
                onToggleTheme = { viewModel.setDarkTheme(!state.darkTheme) },
                onEditTransaction = { tx ->
                    editingTransaction = tx
                    showEditorSheet = true
                },
                onDeleteTransaction = ::handleDelete,
                onSeeAllClick = { selectedTab = 2 },
                wallet = wallet,
                onWallets = { selectedTab = 5 },
                onPlan = { selectedTab = 1 },
                onTogglePrivacy = { viewModel.setHideSummary(!state.hideSummary) }
            )
            1 -> BudgetsTab(
                state = state,
                modifier = Modifier.padding(padding),
                onPrevMonth = viewModel::previousMonth,
                onNextMonth = viewModel::nextMonth,
                onEditLimit = { cat -> editingLimitCategory = cat },
                customCategories = wallet.categoriesFor(TransactionType.EXPENSE)
            )
            5 -> WalletScreen(wallet, viewModel, Modifier.padding(padding), { selectedTab = 0 }, { tx -> editingTransaction = tx; showEditorSheet = true }, state.hideSummary)
            3 -> InsightsTab(state, Modifier.padding(padding), viewModel::previousMonth, viewModel::nextMonth)
            2, 4 -> ActivityAndSettingsTab(
                state = state,
                modifier = Modifier.padding(padding),
                onEditTransaction = { tx ->
                    editingTransaction = tx
                    showEditorSheet = true
                },
                onDeleteTransaction = ::handleDelete,
                settingsOnly = selectedTab == 4,
                onCycleDay = viewModel::setCycleDay,
                onPrivacy = viewModel::setHideSummary,
                onBackup = { backupLauncher.launch("Folio-backup-" + LocalDate.now() + ".json") },
                onImportCsv = { importLauncher.launch(arrayOf("text/*", "application/csv", "application/octet-stream")) },
                onCurrencyChange = viewModel::setCurrency,
                onToggleTheme = viewModel::setDarkTheme,
                onExportCsv = {
                    val fileName = "BudgetTracker_${YearMonth.now()}.csv"
                    csvLauncher.launch(fileName)
                }
            )
        }
    }

    importPreview?.let { entries ->
        AlertDialog(
            onDismissRequest = { if (!importing) importPreview = null },
            title = { Text("Review import") },
            text = {
                Column(Modifier.height(300.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${entries.size} entries. Exact matching entries are skipped.")
                    entries.groupBy { it.currency }.forEach { (code, list) ->
                        Text("$code · ${list.size} entries", fontWeight = FontWeight.Bold)
                    }
                    entries.forEach { tx ->
                        val curr = AppCurrency.entries.first { it.code == tx.currency }
                        Text("${tx.title} · ${tx.type.name.lowercase()} · ${curr.format(tx.amountCents)}" + if (tx.account.isNotBlank()) " · ${tx.account}" else "")
                    }
                }
            },
            confirmButton = { TextButton(enabled = !importing, onClick = {
                importing = true
                scope.launch {
                    try {
                        val added = viewModel.importTransactions(entries)
                        importPreview = null
                        snackbarHostState.showSnackbar("Imported $added entries; ${entries.size - added} skipped")
                    } catch (e: Exception) { snackbarHostState.showSnackbar(e.message ?: "Import failed") }
                    finally { importing = false }
                }
            }) { Text(if (importing) "Importing…" else "Import") } },
            dismissButton = { TextButton(enabled = !importing, onClick = { importPreview = null }) { Text("Cancel") } }
        )
    }

    editingLimitCategory?.let { category ->
        val existingLimit = state.categoryProgress.firstOrNull { it.category == category }?.limitCents ?: 0L
        LimitEditorDialog(
            category = category,
            currentLimitCents = existingLimit,
            currency = state.currency,
            onDismiss = { editingLimitCategory = null },
            onSave = { amount ->
                viewModel.setCategoryLimit(category, amount)
                editingLimitCategory = null
            }
        )
    }
}

@Composable
private fun MonthSwitcherBar(
    selectedMonth: YearMonth,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    cycleDay: Int = 25,
    trailingAction: @Composable (() -> Unit)? = null
) {
    val label = cycleStart(selectedMonth, cycleDay).format(DateTimeFormatter.ofPattern("MMM d")) + " – " + cycleStart(selectedMonth.plusMonths(1), cycleDay).minusDays(1).format(DateTimeFormatter.ofPattern("MMM d, yy"))
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onPrev) {
                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous Month")
            }
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            IconButton(onClick = onNext) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = "Next Month")
            }
        }
        trailingAction?.invoke()
    }
}

@Composable
private fun OverviewTab(
    state: BudgetUiState,
    modifier: Modifier = Modifier,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onToggleTheme: () -> Unit,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    onSeeAllClick: () -> Unit,
    wallet: WalletState,
    onWallets: () -> Unit,
    onPlan: () -> Unit,
    onTogglePrivacy: () -> Unit
) {
    val zone = ZoneId.systemDefault()
    val grouped = remember(state.monthTransactions) {
        state.monthTransactions.sortedByDescending { it.timestamp }.take(5).groupBy { tx ->
            Instant.ofEpochMilli(tx.timestamp).atZone(zone).toLocalDate()
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            MonthSwitcherBar(
                selectedMonth = state.selectedMonth,
                cycleDay = state.cycleDay,
                onPrev = onPrevMonth,
                onNext = onNextMonth,
                trailingAction = {
                    IconButton(onClick = onToggleTheme) {
                        Icon(
                            imageVector = if (state.darkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = "Toggle Theme"
                        )
                    }
                }
            )
        }

        item {
            HeroBalanceCard(
                monthBalance = state.monthBalanceCents,
                monthIncome = state.monthIncomeCents,
                monthExpense = state.monthExpenseCents,
                allTimeBalance = wallet.totalFor(state.currency.code),
                savingsRate = state.savingsRatePercent,
                currency = state.currency,
                hideSummary = state.hideSummary,
                onTogglePrivacy = onTogglePrivacy
            )
        }

        item {
            SectionCard(title = "Wallet balances") {
                val accounts = wallet.accounts.filter { it.account.currency == state.currency.code }
                Text(if (state.hideSummary) "••••" else state.currency.format(wallet.totalFor(state.currency.code)), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                Text("Available · excludes marked wallets", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                accounts.filterNot { it.account.excluded }.take(3).forEach { entry ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(entry.account.name.ifBlank { "Unassigned" })
                        Text(if (state.hideSummary) "••••" else state.currency.format(entry.balanceCents))
                    }
                }
                TextButton(onClick = onWallets) { Text("Manage wallets / transfers →") }
            }
        }
        item {
            SectionCard(title = "Your spending plan") {
                TextButton(onClick = onPlan) { Text("Manage budgets →") }
                if (state.totalBudgetLimitCents == 0L) {
                    Text("Set category limits in Budgets to plan your spending.")
                } else {
                    Text(state.currency.format(state.totalBudgetLimitCents - state.totalBudgetedSpentCents), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)
                    Text("Remaining across categories with limits", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    state.dailySafeToSpendCents?.let { Text(state.currency.format(it) + " / day in remaining category budget", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary) }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(progress = { (state.totalBudgetedSpentCents.toFloat() / state.totalBudgetLimitCents).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Recent activity",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (state.monthTransactions.isNotEmpty()) {
                    TextButton(onClick = onSeeAllClick) {
                        Text("See all")
                    }
                }
            }
        }

        if (state.monthTransactions.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No transactions this month",
                    subtitle = "Tap the + button below to log an expense or income in seconds."
                )
            }
        } else {
            grouped.forEach { (date, txList) ->
                item(key = "header_$date") {
                    Text(
                        text = formatDateHeader(date),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                items(txList, key = { it.id }) { tx ->
                    TransactionItemCard(
                        transaction = tx,
                        currency = state.currency,
                        onClick = { onEditTransaction(tx) },
                        onDelete = { onDeleteTransaction(tx) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FolioNavItem(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, selected: Boolean, onClick: () -> Unit, modifier: Modifier) {
    Column(modifier.clickable(role = Role.Tab, onClick = onClick).padding(vertical = 5.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Box(Modifier.clip(RoundedCornerShape(14.dp)).background(if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent).padding(horizontal = 13.dp, vertical = 7.dp)) {
            Icon(icon, contentDescription = null, tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal, color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun HeroBalanceCard(monthBalance: Long, monthIncome: Long, monthExpense: Long, allTimeBalance: Long, savingsRate: Int, currency: AppCurrency, hideSummary: Boolean, onTogglePrivacy: () -> Unit) {
    val ratio = if (monthIncome > 0L) (monthExpense.toDouble() / monthIncome).toFloat().coerceIn(0f, 1f) else 0f
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Citron).padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("CYCLE NET", color = Ink.copy(alpha = .75f), style = MaterialTheme.typography.labelMedium, letterSpacing = 1.6.sp)
            IconButton(onClick = onTogglePrivacy) { Icon(if (hideSummary) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, if (hideSummary) "Show balance" else "Hide balance", tint = Ink) }
        }
        Text(if (hideSummary) "••••" else currency.format(monthBalance), color = Ink, style = MaterialTheme.typography.displayLarge.copy(fontSize = if (currency.format(monthBalance).length > 13) 34.sp else if (currency.format(monthBalance).length > 10) 42.sp else 52.sp), maxLines = 1)
        Text("Available wallets  " + if (hideSummary) "••••" else currency.format(allTimeBalance), color = Ink.copy(alpha = .78f), style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(2.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Income used", color = Ink, style = MaterialTheme.typography.labelMedium)
            Text(if (hideSummary) "••••" else if (monthIncome > 0L) String.format(Locale.US, "%.0f%%", monthExpense.toDouble() / monthIncome * 100) else "No income recorded", color = Ink, style = MaterialTheme.typography.labelMedium)
        }
        LinearProgressIndicator(progress = { if (hideSummary) 0f else ratio }, modifier = Modifier.fillMaxWidth().height(9.dp).clip(CircleShape), color = Ink, trackColor = Ink.copy(alpha = .13f))
        HorizontalDivider(color = Ink.copy(alpha = .15f))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            FolioMetric("Inflow", if (hideSummary) "••••" else currency.format(monthIncome), Icons.Rounded.ArrowDownward, Modifier.weight(1f))
            FolioMetric("Outflow", if (hideSummary) "••••" else currency.format(monthExpense), Icons.Rounded.ArrowUpward, Modifier.weight(1f))
        }
    }
}
@Composable
private fun FolioMetric(label: String, amount: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Icon(icon, null, tint = Ink, modifier = Modifier.size(17.dp))
            Text(label, color = Ink.copy(alpha = .76f), style = MaterialTheme.typography.labelMedium)
        }
        Text(amount, color = Ink, fontWeight = FontWeight.Bold, fontSize = if (amount.length > 12) 15.sp else 19.sp)
    }
}

@Composable
private fun BudgetsTab(
    state: BudgetUiState,
    modifier: Modifier = Modifier,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onEditLimit: (String) -> Unit,
    customCategories: List<CategoryMeta>
) {
    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            MonthSwitcherBar(
                selectedMonth = state.selectedMonth,
                cycleDay = state.cycleDay,
                onPrev = onPrevMonth,
                onNext = onNextMonth
            )
        }

        item {
            SectionCard(title = "Monthly Budget Health") {
                if (state.totalBudgetLimitCents <= 0L) {
                    Text(
                        text = "Tap any category below to set a monthly spending cap and unlock your daily safe-to-spend tracker.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val progress = (state.totalBudgetedSpentCents.toFloat() / state.totalBudgetLimitCents).coerceIn(0f, 1f)
                    val over = state.totalBudgetedSpentCents > state.totalBudgetLimitCents
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = state.currency.format(state.totalBudgetedSpentCents),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "of ${state.currency.format(state.totalBudgetLimitCents)} budgeted",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        state.dailySafeToSpendCents?.let { daily ->
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = "${state.currency.format(daily)} / day",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (over) CoralRed else Emerald
                                )
                                Text(
                                    text = "Safe to spend",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(10.dp)
                            .clip(RoundedCornerShape(50)),
                        color = if (over) CoralRed else Emerald,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }
        }


        item {
            Text(
                text = "Category Budgets (Tap to Set Limit)",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        val progressMap = state.categoryProgress.associateBy { it.category }
        items(customCategories, key = { it.name }) { meta ->
            val item = progressMap[meta.name] ?: CategoryProgress(meta.name, 0L, 0L)
            CategoryBudgetCard(
                meta = meta,
                item = item,
                currency = state.currency,
                onClick = { onEditLimit(meta.name) }
            )
        }
    }
}

@Composable
private fun CategoryBudgetCard(
    meta: CategoryMeta,
    item: CategoryProgress,
    currency: AppCurrency,
    onClick: () -> Unit
) {
    val barColor = when {
        item.isOverBudget -> CoralRed
        item.isWarning -> AmberWarn
        else -> meta.color
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = null
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(meta.color.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(meta.icon, contentDescription = null, tint = meta.color, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(meta.name, fontWeight = FontWeight.SemiBold)
                    val sub = when {
                        item.limitCents <= 0L -> "No limit set · Tap to add"
                        item.isOverBudget -> "Over by ${currency.format(-item.remainingCents)}"
                        else -> "${currency.format(item.remainingCents)} left"
                    }
                    Text(
                        text = sub,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (item.isOverBudget) CoralRed else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = currency.format(item.spentCents),
                        fontWeight = FontWeight.Bold
                    )
                    if (item.limitCents > 0L) {
                        Text(
                            text = "/ ${currency.format(item.limitCents)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (item.limitCents > 0L) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { item.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50)),
                    color = barColor,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ActivityAndSettingsTab(
    state: BudgetUiState,
    modifier: Modifier = Modifier,
    onEditTransaction: (TransactionEntity) -> Unit,
    onDeleteTransaction: (TransactionEntity) -> Unit,
    settingsOnly: Boolean,
    onCycleDay: (Int) -> Unit,
    onPrivacy: (Boolean) -> Unit,
    onBackup: () -> Unit,
    onImportCsv: () -> Unit,
    onCurrencyChange: (AppCurrency) -> Unit,
    onToggleTheme: (Boolean) -> Unit,
    onExportCsv: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf<TransactionType?>(null) }
    var accountFilter by remember { mutableStateOf<String?>(null) }
    var categoryFilter by remember { mutableStateOf<String?>(null) }
    var cycleOnly by remember { mutableStateOf(false) }
    var cycleDialog by remember { mutableStateOf(false) }
    val source = if (cycleOnly) state.monthTransactions else state.allTransactions
    val accountOptions = state.allTransactions.map { it.account }.distinct().sorted()
    val categoryOptions = state.allTransactions.map { it.category }.distinct().sorted()

    val filtered = remember(source, query, typeFilter, accountFilter, categoryFilter) {
        source.filter { tx ->
            val matchesType = typeFilter == null || tx.type == typeFilter
            val matchesQuery = query.isBlank() ||
                tx.title.contains(query, ignoreCase = true) ||
                tx.category.contains(query, ignoreCase = true) || tx.account.contains(query, ignoreCase = true)
            matchesType && matchesQuery && (accountFilter == null || tx.account == accountFilter) && (categoryFilter == null || tx.category == categoryFilter)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
    ) {
        item {
            Text(
                text = if (settingsOnly) "Settings" else "Transactions",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        if (settingsOnly) item {
            SectionCard(title = "Preferences & Data") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Dark Mode", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Switch(checked = state.darkTheme, onCheckedChange = onToggleTheme)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Hide dashboard balances")
                        Text("Does not hide individual transactions", style = MaterialTheme.typography.bodySmall)
                    }
                    Switch(checked = state.hideSummary, onCheckedChange = onPrivacy)
                }
                OutlinedButton(onClick = { cycleDialog = true }, modifier = Modifier.fillMaxWidth()) { Text("Budget cycle starts on day ${state.cycleDay}") }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Currency",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppCurrency.entries.forEach { curr ->
                        FilterChip(
                            selected = state.currency == curr,
                            onClick = { onCurrencyChange(curr) },
                            label = { Text(curr.code) }
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onExportCsv,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Export all transactions (CSV)")
                }
                OutlinedButton(onClick = onImportCsv, modifier = Modifier.fillMaxWidth()) { Text("Import transactions (CSV)") }
                OutlinedButton(onClick = onBackup, modifier = Modifier.fillMaxWidth()) { Text("Export full backup (JSON)") }
                Text("JSON includes wallets, transfers, budgets, categories and settings. Store it privately.", style = MaterialTheme.typography.bodySmall)
            }
        }

        if (!settingsOnly) item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search transactions or categories...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                } else null,
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (!settingsOnly) item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = typeFilter == null,
                    onClick = { typeFilter = null },
                    label = { Text("All (${state.allTransactions.size})") }
                )
                FilterChip(
                    selected = typeFilter == TransactionType.EXPENSE,
                    onClick = { typeFilter = TransactionType.EXPENSE },
                    label = { Text("Expenses") }
                )
                FilterChip(
                    selected = typeFilter == TransactionType.INCOME,
                    onClick = { typeFilter = TransactionType.INCOME },
                    label = { Text("Income") }
                )
            }
        }

        if (!settingsOnly) item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActivityFilter("Account", accountOptions, accountFilter, { accountFilter = it }, Modifier.weight(1f))
                ActivityFilter("Category", categoryOptions, categoryFilter, { categoryFilter = it }, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                FilterChip(selected = cycleOnly, onClick = { cycleOnly = !cycleOnly }, label = { Text("Selected cycle") })
                Text("${filtered.size} entries", style = MaterialTheme.typography.labelMedium)
            }
        }
        if (!settingsOnly && filtered.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No matching transactions",
                    subtitle = "Try clearing your search or filter, or tap + to add a new entry."
                )
            }
        } else if (!settingsOnly) {
            items(filtered, key = { it.id }) { tx ->
                TransactionItemCard(
                    transaction = tx,
                    currency = state.currency,
                    showFullDate = true,
                    onClick = { onEditTransaction(tx) },
                    onDelete = { onDeleteTransaction(tx) }
                )
            }
        }
    }
    if (cycleDialog) {
        var day by remember { mutableStateOf(state.cycleDay.toString()) }
        val parsed = day.toIntOrNull()
        AlertDialog(onDismissRequest = { cycleDialog = false }, title = { Text("Budget cycle") }, text = {
            Column {
                OutlinedTextField(day, { day = it }, label = { Text("Start day (1–31)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                Text("Short months use their last day. Day 1 uses calendar months.", style = MaterialTheme.typography.bodySmall)
            }
        }, confirmButton = { TextButton(enabled = parsed != null && parsed in 1..31, onClick = { parsed?.let(onCycleDay); cycleDialog = false }) { Text("Save") } }, dismissButton = { TextButton(onClick = { cycleDialog = false }) { Text("Cancel") } })
    }

}

@Composable
private fun TransactionItemCard(
    transaction: TransactionEntity,
    currency: AppCurrency,
    showFullDate: Boolean = false,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val isIncome = transaction.type == TransactionType.INCOME
    val meta = CategoryCatalog.metaFor(transaction.category)
    val zone = ZoneId.systemDefault()
    val timeText = remember(transaction.timestamp, showFullDate) {
        val dt = Instant.ofEpochMilli(transaction.timestamp).atZone(zone)
        if (showFullDate) {
            dt.format(DateTimeFormatter.ofPattern("MMM d, yyyy"))
        } else {
            dt.format(DateTimeFormatter.ofPattern("h:mm a"))
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(meta.color.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(meta.icon, contentDescription = null, tint = meta.color, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = transaction.title,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${transaction.category} · $timeText" + if (transaction.account.isNotBlank()) " · ${transaction.account}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(8.dp))
            Text(
                text = (if (isIncome) "+" else "-") + currency.format(transaction.amountCents),
                color = if (isIncome) Emerald else CoralRed,
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.bodyMedium
            )

        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun TransactionEditorSheet(
    existing: TransactionEntity?,
    currency: AppCurrency,
    wallet: WalletState,
    onNewCategory: (String, TransactionType) -> Unit,
    onWallets: () -> Unit,
    onDismiss: () -> Unit,
    onSave: (String, Double, String, TransactionType, Long, AppCurrency, String) -> Unit,
    onDelete: (() -> Unit)?
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    var entryCurrency by rememberSaveable { mutableStateOf(existing?.currency ?: currency.code) }
    val curr = AppCurrency.entries.first { it.code == entryCurrency }
    var account by rememberSaveable { mutableStateOf(existing?.account ?: "") }
    var type by rememberSaveable { mutableStateOf(existing?.type ?: TransactionType.EXPENSE) }
    var category by rememberSaveable { mutableStateOf(existing?.category ?: "") }
    var amount by rememberSaveable { mutableStateOf(existing?.let { java.math.BigDecimal.valueOf(it.amountCents, 2).stripTrailingZeros().toPlainString() } ?: "") }
    var note by rememberSaveable { mutableStateOf(existing?.title ?: "") }
    var timestamp by rememberSaveable { mutableLongStateOf(existing?.timestamp ?: System.currentTimeMillis()) }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var creatingCategory by remember { mutableStateOf(false) }
    val categories = wallet.categoriesFor(type)
    val selected = categories.firstOrNull { it.name == category }
    val parsed = amount.toDoubleOrNull() ?: 0.0
    val valid = !saving && parsed.isFinite() && parsed > 0 && parsed < 1000000000000.0 && (curr.decimals != 0 || parsed % 1 == 0.0) && category.isNotBlank()
    val date = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    val accent = MaterialTheme.colorScheme.primary

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        modifier = Modifier.imePadding(),
        topBar = {
            Row(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss) { Icon(Icons.Rounded.Close, "Close editor") }
                Column(Modifier.weight(1f)) {
                    Text(if (existing == null) "New entry" else "Edit entry", style = MaterialTheme.typography.titleLarge)
                    Text("Every little bit counts.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (existing == null) TextButton(onClick = onWallets) { Text("Transfer") }
                if (onDelete != null) IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Rounded.Delete, "Delete entry", tint = MaterialTheme.colorScheme.error) }
            }
        },
        bottomBar = {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Button(onClick = {
                        saving = true
                        keyboard?.hide()
                        onSave(note, parsed, category, type, timestamp, curr, account)
                    }, enabled = valid, modifier = Modifier.fillMaxWidth().height(56.dp), shape = RoundedCornerShape(18.dp)) {
                        Text(if (existing != null) "Save changes" else if (type == TransactionType.EXPENSE) "Record expense" else "Record income", style = MaterialTheme.typography.titleMedium)
                    }
                    if (category.isBlank()) Text("Choose a category to continue", modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    ) { padding ->
        Column(Modifier.padding(padding).fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(TransactionType.EXPENSE, TransactionType.INCOME).forEach { kind ->
                        Surface(onClick = { if (type != kind) { type = kind; category = "" } },
                            modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp),
                            color = if (type == kind) MaterialTheme.colorScheme.primary else Color.Transparent,
                            contentColor = if (type == kind) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant) {
                            Box(Modifier.height(46.dp), contentAlignment = Alignment.Center) { Text(if (kind == TransactionType.EXPENSE) "Expense" else "Income", fontWeight = FontWeight.Bold) }
                        }
                    }
                }
            }
            Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("AMOUNT", style = MaterialTheme.typography.labelMedium, letterSpacing = 2.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    BasicTextField(
                        value = amount, onValueChange = { v -> if (v.length <= 14 && v.matches(if (curr.decimals == 0) Regex("""\d*""") else Regex("""\d*\.?\d{0,2}"""))) amount = v },
                        textStyle = TextStyle(color = MaterialTheme.colorScheme.onSurface, fontSize = if (amount.length > 9) 34.sp else 48.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center),
                        singleLine = true, cursorBrush = SolidColor(accent), keyboardOptions = KeyboardOptions(keyboardType = if (curr.decimals == 0) KeyboardType.Number else KeyboardType.Decimal, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { focus.clearFocus(); keyboard?.hide() }),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            Box(Modifier.fillMaxWidth().heightIn(min = 64.dp), contentAlignment = Alignment.Center) {
                                if (amount.isEmpty()) Text("0", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                                inner()
                            }
                        }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        (listOf(AppCurrency.USD, AppCurrency.IQD) + curr).distinct().forEach { option ->
                            FilterChip(selected = curr == option, onClick = { if (entryCurrency != option.code) { entryCurrency = option.code; account = ""; amount = "" } }, label = { Text(option.code) })
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (if (curr == AppCurrency.IQD) listOf(1000, 5000, 10000, 25000) else listOf(5, 10, 25, 50)).forEach { n ->
                            Surface(onClick = { val next = (amount.toBigDecimalOrNull() ?: java.math.BigDecimal.ZERO).add(java.math.BigDecimal.valueOf(n.toLong())).stripTrailingZeros().toPlainString(); if (next.length <= 14) amount = next }, modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.surfaceVariant, shape = RoundedCornerShape(12.dp)) {
                                Box(Modifier.height(44.dp), contentAlignment = Alignment.Center) { Text(if (n >= 1000) "+${n/1000}k" else "+$n", style = MaterialTheme.typography.labelMedium) }
                            }
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Category", style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = { creatingCategory = true }) { Text("+ Category") }
            }
            categories.chunked(4).forEach { group ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    group.forEach { meta ->
                        val active = category == meta.name
                        Surface(onClick = { category = meta.name; focus.clearFocus(); keyboard?.hide() }, modifier = Modifier.weight(1f), shape = RoundedCornerShape(16.dp),
                            color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = if (active) BorderStroke(1.dp, accent) else null) {
                            Column(Modifier.heightIn(min = 76.dp).padding(horizontal = 2.dp, vertical = 9.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Icon(meta.icon, null, tint = if (active) MaterialTheme.colorScheme.onPrimaryContainer else meta.color, modifier = Modifier.size(24.dp))
                                Spacer(Modifier.height(6.dp))
                                Text(meta.name, fontSize = 10.sp, fontWeight = if (active) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                    repeat(4 - group.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            if (selected == null && category.isNotBlank()) Text("Category: $category", style = MaterialTheme.typography.labelMedium)
            Surface(shape = RoundedCornerShape(20.dp), color = MaterialTheme.colorScheme.surface) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Paid with", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { expanded = !expanded }) { Text(if (expanded) "Less" else "More details") }
                    }
                    val choices = (wallet.accounts.map { it.account } + com.example.budgetapp.data.WalletAccount("", curr.code)).filter { it.currency == curr.code }.distinctBy { it.name }
                    AccountSelector(if (type == TransactionType.INCOME) "Deposit to" else "Pay from", choices, choices.firstOrNull { it.name == account }) { account = it.name }
                    if (choices.none { it.name.isNotBlank() }) Text("Create a wallet from the Wallets tab, or leave this entry unassigned.", style = MaterialTheme.typography.bodySmall)
                    TextButton(onClick = {
                        android.app.DatePickerDialog(context, { _, y, m, d -> timestamp = LocalDate.of(y,m+1,d).atTime(12,0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli() }, date.year,date.monthValue-1,date.dayOfMonth).show()
                    }) {
                        Icon(Icons.Rounded.CalendarToday, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (date == LocalDate.now()) "Today" else date.format(DateTimeFormatter.ofPattern("MMM d, yyyy")))
                    }
                    if (expanded || note.isNotBlank()) OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Note (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
    if (creatingCategory) NewCategoryDialog(wallet, type, { creatingCategory = false }, { name, kind -> onNewCategory(name, kind); category = name; creatingCategory = false })
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false }, title = { Text("Delete this entry?") }, text = { Text("You can undo the deletion immediately afterward.") }, confirmButton = { TextButton(onClick = { confirmDelete = false; onDelete?.invoke() }) { Text("Delete", color = MaterialTheme.colorScheme.error) } }, dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancel") } })
}

@Composable
private fun LimitEditorDialog(
    category: String,
    currentLimitCents: Long,
    currency: AppCurrency,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var limitText by remember {
        mutableStateOf(
            if (currentLimitCents > 0L) {
                if (currency.decimals == 0) (currentLimitCents / 100L).toString()
                else String.format(Locale.US, "%.2f", currentLimitCents / 100.0)
            } else ""
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Tune, contentDescription = null) },
        title = { Text("$category Monthly Limit") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Set a monthly cap for $category. Enter 0 to remove the limit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { input ->
                        if (input.isEmpty() || input.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                            limitText = input
                        }
                    },
                    label = { Text("Monthly Limit (${currency.code})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val value = limitText.toDoubleOrNull() ?: 0.0
                onSave(value)
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = null
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun EmptyStateCard(title: String, subtitle: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatDateHeader(date: LocalDate): String {
    val today = LocalDate.now()
    return when (date) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> date.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
    }
}

@Composable
private fun InsightsTab(state: BudgetUiState, modifier: Modifier, previous: () -> Unit, next: () -> Unit) {
    LazyColumn(modifier = modifier.fillMaxSize().padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
        item { MonthSwitcherBar(state.selectedMonth, previous, next, state.cycleDay) }
        item {
            SectionCard(title = "Monthly cash flow") {
                Text("Income: " + state.currency.format(state.monthIncomeCents))
                Text("Expenses: " + state.currency.format(state.monthExpenseCents))
                Text("Net: " + state.currency.format(state.monthBalanceCents), fontWeight = FontWeight.Bold)
                Text(if (state.monthIncomeCents > 0) "Savings rate: " + state.savingsRatePercent + "%" else "Record income to calculate your savings rate.")
            }
        }
        item { SectionCard(title = "Six-month trend") { SixMonthBarChart(points = state.sixMonthTrend) } }
        if (state.spendingSlices.isNotEmpty()) {
            item { SectionCard(title = "Where your money goes") { SpendingDonutChart(slices = state.spendingSlices, totalSpentCents = state.monthExpenseCents, currency = state.currency) } }
            items(state.spendingSlices, key = { it.category }) { slice ->
                SectionCard(title = slice.category) {
                    Text(state.currency.format(slice.spentCents), fontWeight = FontWeight.Bold)
                    val share = if (state.monthExpenseCents > 0) slice.spentCents.toFloat() / state.monthExpenseCents else 0f
                    LinearProgressIndicator(progress = { share.coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth())
                    Text(String.format(Locale.US, "%.1f%% of monthly spending", share * 100))
                }
            }
        } else item { EmptyStateCard("No spending yet", "Record expenses to see your spending breakdown.") }
    }
}

@Composable
private fun ActivityFilter(label: String, options: List<String>, value: String?, onChange: (String?) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        OutlinedButton(onClick = { open = true }, modifier = Modifier.fillMaxWidth()) { Text(value?.ifBlank { "Unassigned" } ?: "All $label", maxLines = 1, overflow = TextOverflow.Ellipsis) }
        androidx.compose.material3.DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            androidx.compose.material3.DropdownMenuItem(text = { Text("All") }, onClick = { onChange(null); open = false })
            options.forEach { option -> androidx.compose.material3.DropdownMenuItem(text = { Text(option.ifBlank { "Unassigned" }) }, onClick = { onChange(option); open = false }) }
        }
    }
}

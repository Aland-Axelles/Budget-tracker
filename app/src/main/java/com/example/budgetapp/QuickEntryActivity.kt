package com.example.budgetapp

import android.os.Bundle
import android.content.Intent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.lifecycleScope
import androidx.compose.runtime.*
import androidx.compose.material3.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import com.example.budgetapp.data.*
import com.example.budgetapp.ui.*
import com.example.budgetapp.ui.theme.BudgetTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class QuickEntryActivity : ComponentActivity() {
    companion object {
        const val EXTRA_INCOME = "quick_income"
        fun intent(context: android.content.Context, income: Boolean = false) =
            Intent(context, QuickEntryActivity::class.java).putExtra(EXTRA_INCOME, income)
    }
    private var saving = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val prefs = UserPrefs(this)
        val dao = BudgetDatabase.getInstance(this).budgetDao()
        val initialType = if (intent.getBooleanExtra(EXTRA_INCOME, false)) TransactionType.INCOME else TransactionType.EXPENSE
        setContent {
            var wallet by remember { mutableStateOf<WalletState?>(null) }
            var loadError by remember { mutableStateOf<String?>(null) }
            var saveError by remember { mutableStateOf<String?>(null) }
            var busy by remember { mutableStateOf(false) }
            LaunchedEffect(Unit) {
                try {
                    wallet = buildWalletState(dao.observeTransactions().first(), dao.observeAccounts().first(),
                        dao.observeTransfers().first(), dao.observeCustomCategories().first(), prefs.getUsdIqdRate())
                } catch (e: Exception) { loadError = "Could not load your wallets. Open Folio and try again." }
            }
            BudgetTheme(prefs.isDarkTheme()) {
                Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    val loaded = wallet
                    if (loaded != null) {
                        QuickEntryScreen(loaded, prefs.getCurrency(), initialType, busy, saveError,
                            onClose = { finish() },
                            onOpenFull = {
                                startActivity(Intent(this, MainActivity::class.java).putExtra("open_full_entry", true))
                                finish()
                            },
                            onSave = { entry ->
                                if (!saving) {
                                    saving = true; busy = true; saveError = null
                                    lifecycleScope.launch {
                                        try {
                                            dao.insertTransaction(entry)
                                            Toast.makeText(this@QuickEntryActivity, "Saved · " + entry.category, Toast.LENGTH_SHORT).show()
                                            finish()
                                        } catch (e: Exception) {
                                            saving = false; busy = false; saveError = "Not saved. Please try again."
                                        }
                                    }
                                }
                            })
                    } else {
                        Box(Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.Center) {
                            if (loadError == null) CircularProgressIndicator()
                            else Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(loadError ?: "")
                                TextButton(onClick = { finish() }) { Text("Close") }
                            }
                        }
                    }
                }
            }
        }
    }
}

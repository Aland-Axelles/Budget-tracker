package com.example.budgetapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.budgetapp.data.BudgetDatabase
import com.example.budgetapp.data.UserPrefs
import com.example.budgetapp.ui.BudgetAppRoot
import com.example.budgetapp.ui.BudgetViewModel
import com.example.budgetapp.ui.BudgetViewModelFactory
import com.example.budgetapp.ui.theme.BudgetTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.auto(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )
        val dao = BudgetDatabase.getInstance(this).budgetDao()
        val prefs = UserPrefs(this)

        setContent {
            val vm: BudgetViewModel = viewModel(factory = BudgetViewModelFactory(dao, prefs))
            val state by vm.uiState.collectAsStateWithLifecycle()

            BudgetTheme(darkTheme = state.darkTheme) {
                BudgetAppRoot(viewModel = vm, openFullEntry = intent.getBooleanExtra("open_full_entry", false))
            }
        }
    }
}

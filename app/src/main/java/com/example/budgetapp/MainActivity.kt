package com.example.budgetapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.material3.MaterialTheme
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.budgetapp.data.BudgetDatabase
import com.example.budgetapp.ui.BudgetScreen
import com.example.budgetapp.ui.BudgetViewModel
import com.example.budgetapp.ui.BudgetViewModelFactory

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val dao = BudgetDatabase.getInstance(this).budgetDao()

        setContent {
            MaterialTheme {
                val vm: BudgetViewModel = viewModel(factory = BudgetViewModelFactory(dao))
                BudgetScreen(viewModel = vm)
            }
        }
    }
}

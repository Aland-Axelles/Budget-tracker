package com.example.budgetapp.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Category
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.budgetapp.data.TransactionType

data class CategoryMeta(
    val name: String,
    val icon: ImageVector,
    val color: Color,
    val isIncome: Boolean = false
)

object CategoryCatalog {
    val expenseCategories = listOf(
        CategoryMeta("Food", Icons.Rounded.Restaurant, Color(0xFFF97316)),
        CategoryMeta("Coffee", Icons.Rounded.LocalCafe, Color(0xFFD97706)),
        CategoryMeta("Groceries", Icons.Rounded.ShoppingCart, Color(0xFF84CC16)),
        CategoryMeta("Housing", Icons.Rounded.Apartment, Color(0xFF6366F1)),
        CategoryMeta("Transport", Icons.Rounded.DirectionsCar, Color(0xFF0EA5E9)),
        CategoryMeta("Utilities", Icons.Rounded.Bolt, Color(0xFFEAB308)),
        CategoryMeta("Shopping", Icons.Rounded.ShoppingBag, Color(0xFFEC4899)),
        CategoryMeta("Entertainment", Icons.Rounded.Movie, Color(0xFFA855F7)),
        CategoryMeta("Health", Icons.Rounded.Favorite, Color(0xFFEF4444)),
        CategoryMeta("Travel", Icons.Rounded.Flight, Color(0xFF14B8A6)),
        CategoryMeta("Other", Icons.Rounded.Category, Color(0xFF64748B))
    )

    val incomeCategories = listOf(
        CategoryMeta("Salary", Icons.Rounded.AccountBalanceWallet, Color(0xFF10B981), isIncome = true),
        CategoryMeta("Freelance", Icons.Rounded.Work, Color(0xFF06B6D4), isIncome = true),
        CategoryMeta("Gift", Icons.Rounded.CardGiftcard, Color(0xFFF472B6), isIncome = true),
        CategoryMeta("Other", Icons.Rounded.Category, Color(0xFF64748B), isIncome = true)
    )

    private val lookupMap = (expenseCategories + incomeCategories).associateBy { it.name }

    fun forType(type: TransactionType): List<CategoryMeta> =
        if (type == TransactionType.INCOME) incomeCategories else expenseCategories

    fun metaFor(name: String): CategoryMeta =
        lookupMap[name] ?: CategoryMeta(name, Icons.Rounded.Category, Color(0xFF64748B))
}

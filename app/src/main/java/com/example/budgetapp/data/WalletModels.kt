package com.example.budgetapp.data

import androidx.room3.ColumnInfo
import androidx.room3.Entity
import androidx.room3.PrimaryKey

@Entity(tableName = "wallet_accounts", primaryKeys = ["name", "currency"])
data class WalletAccount(val name: String, val currency: String, val openingCents: Long = 0L, @ColumnInfo(defaultValue = "0") val excluded: Boolean = false)

@Entity(tableName = "wallet_transfers")
data class WalletTransfer(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fromName: String, val fromCurrency: String,
    val toName: String, val toCurrency: String,
    val sentCents: Long, val receivedCents: Long,
    val timestamp: Long = System.currentTimeMillis(), val note: String = ""
)

@Entity(tableName = "wallet_categories", primaryKeys = ["name", "type"])
data class WalletCategory(val name: String, val type: String)

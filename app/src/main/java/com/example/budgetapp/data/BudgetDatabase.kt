package com.example.budgetapp.data

import android.content.Context
import androidx.room3.ColumnInfo
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Delete
import androidx.room3.Entity
import androidx.room3.Insert
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.Room
import androidx.room3.RoomDatabase
import androidx.room3.Update
import androidx.room3.Upsert
import androidx.sqlite.driver.AndroidSQLiteDriver
import kotlinx.coroutines.flow.Flow

enum class TransactionType { INCOME, EXPENSE }

@Entity(tableName = "transactions")
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val amountCents: Long,
    val category: String,
    val type: TransactionType,
    val timestamp: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "'USD'") val currency: String = "USD",
    @ColumnInfo(defaultValue = "''") val account: String = ""
)

@Entity(tableName = "budget_limits", primaryKeys = ["category", "currency"])
data class BudgetLimitEntity(
    val category: String,
    val monthlyLimitCents: Long,
    @ColumnInfo(defaultValue = "'USD'") val currency: String = "USD"
)

@Dao
interface BudgetDao {
    @Query("SELECT * FROM wallet_accounts ORDER BY name")
    fun observeAccounts(): Flow<List<WalletAccount>>
    @Query("SELECT * FROM wallet_transfers ORDER BY timestamp DESC")
    fun observeTransfers(): Flow<List<WalletTransfer>>
    @Query("SELECT * FROM wallet_categories ORDER BY name")
    fun observeCustomCategories(): Flow<List<WalletCategory>>
    @Upsert
    suspend fun upsertAccount(account: WalletAccount)
    @Upsert
    suspend fun upsertTransfer(transfer: WalletTransfer)
    @Delete
    suspend fun deleteTransfer(transfer: WalletTransfer)
    @Upsert
    suspend fun upsertCategory(category: WalletCategory)

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun observeTransactions(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM budget_limits")
    fun observeLimits(): Flow<List<BudgetLimitEntity>>

    @Insert
    suspend fun insertTransaction(transaction: TransactionEntity)

    @Insert
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Update
    suspend fun updateTransaction(transaction: TransactionEntity)

    @Delete
    suspend fun deleteTransaction(transaction: TransactionEntity)

    @Upsert
    suspend fun upsertLimit(limit: BudgetLimitEntity)

    @Query("DELETE FROM budget_limits WHERE category = :category AND currency = :currency")
    suspend fun deleteLimit(category: String, currency: String)
}

@Database(
    entities = [TransactionEntity::class, BudgetLimitEntity::class, WalletAccount::class, WalletTransfer::class, WalletCategory::class],
    version = 4,
    exportSchema = false
)
abstract class BudgetDatabase : RoomDatabase() {
    abstract fun budgetDao(): BudgetDao

    companion object {
        @Volatile
        private var INSTANCE: BudgetDatabase? = null

        fun getInstance(context: Context): BudgetDatabase {
            return INSTANCE ?: synchronized(this) {
                val legacyCurrency = UserPrefs(context).getCurrency().code
                val migration = object : Migration(1, 2) {
                    override suspend fun migrate(connection: SQLiteConnection) {
                        connection.execSQL("ALTER TABLE transactions ADD COLUMN currency TEXT NOT NULL DEFAULT 'USD'")
                        connection.execSQL("ALTER TABLE transactions ADD COLUMN account TEXT NOT NULL DEFAULT ''")
                        connection.execSQL("UPDATE transactions SET currency = '$legacyCurrency'")
                        connection.execSQL("CREATE TABLE budget_limits_new (category TEXT NOT NULL, monthlyLimitCents INTEGER NOT NULL, currency TEXT NOT NULL DEFAULT 'USD', PRIMARY KEY(category, currency))")
                        connection.execSQL("INSERT INTO budget_limits_new (category, monthlyLimitCents, currency) SELECT category, monthlyLimitCents, '$legacyCurrency' FROM budget_limits")
                        connection.execSQL("DROP TABLE budget_limits")
                        connection.execSQL("ALTER TABLE budget_limits_new RENAME TO budget_limits")
                    }
                }
                val walletMigration = object : Migration(2, 3) {
                    override suspend fun migrate(connection: SQLiteConnection) {
                        connection.execSQL("CREATE TABLE IF NOT EXISTS wallet_accounts (name TEXT NOT NULL, currency TEXT NOT NULL, openingCents INTEGER NOT NULL, PRIMARY KEY(name, currency))")
                        connection.execSQL("CREATE TABLE IF NOT EXISTS wallet_transfers (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, fromName TEXT NOT NULL, fromCurrency TEXT NOT NULL, toName TEXT NOT NULL, toCurrency TEXT NOT NULL, sentCents INTEGER NOT NULL, receivedCents INTEGER NOT NULL, timestamp INTEGER NOT NULL, note TEXT NOT NULL)")
                        connection.execSQL("CREATE TABLE IF NOT EXISTS wallet_categories (name TEXT NOT NULL, type TEXT NOT NULL, PRIMARY KEY(name, type))")
                    }
                }
                val accountMigration = object : Migration(3, 4) {
                    override suspend fun migrate(connection: SQLiteConnection) {
                        connection.execSQL("ALTER TABLE wallet_accounts ADD COLUMN excluded INTEGER NOT NULL DEFAULT 0")
                    }
                }
                Room.databaseBuilder<BudgetDatabase>(
                    context = context.applicationContext,
                    name = "budget_app.db"
                )
                    .setDriver(AndroidSQLiteDriver())
                    .addMigrations(migration, walletMigration, accountMigration)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

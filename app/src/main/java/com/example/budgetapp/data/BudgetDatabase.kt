package com.example.budgetapp.data

import android.content.Context
import androidx.room3.ColumnInfo
import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.async.executeSQL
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
    entities = [TransactionEntity::class, BudgetLimitEntity::class],
    version = 2,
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
                        connection.executeSQL("ALTER TABLE transactions ADD COLUMN currency TEXT NOT NULL DEFAULT 'USD'")
                        connection.executeSQL("ALTER TABLE transactions ADD COLUMN account TEXT NOT NULL DEFAULT ''")
                        connection.executeSQL("UPDATE transactions SET currency = '$legacyCurrency'")
                        connection.executeSQL("CREATE TABLE budget_limits_new (category TEXT NOT NULL, monthlyLimitCents INTEGER NOT NULL, currency TEXT NOT NULL DEFAULT 'USD', PRIMARY KEY(category, currency))")
                        connection.executeSQL("INSERT INTO budget_limits_new (category, monthlyLimitCents, currency) SELECT category, monthlyLimitCents, '$legacyCurrency' FROM budget_limits")
                        connection.executeSQL("DROP TABLE budget_limits")
                        connection.executeSQL("ALTER TABLE budget_limits_new RENAME TO budget_limits")
                    }
                }
                Room.databaseBuilder<BudgetDatabase>(
                    context = context.applicationContext,
                    name = "budget_app.db"
                )
                    .setDriver(AndroidSQLiteDriver())
                    .addMigrations(migration)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

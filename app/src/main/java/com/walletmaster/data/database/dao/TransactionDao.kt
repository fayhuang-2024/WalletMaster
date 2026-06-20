package com.walletmaster.data.database.dao

import androidx.room.*
import com.walletmaster.data.database.entity.Transaction
import com.walletmaster.data.database.entity.TransactionType
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Query("SELECT * FROM transactions ORDER BY date DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getTransactionById(id: Long): Transaction?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTransaction(transaction: Transaction): Long

    @Update
    suspend fun updateTransaction(transaction: Transaction)

    @Delete
    suspend fun deleteTransaction(transaction: Transaction)

    @Query("SELECT * FROM transactions WHERE type = :type ORDER BY date DESC")
    fun getTransactionsByType(type: TransactionType): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE fromAccountId = :accountId OR toAccountId = :accountId ORDER BY date DESC")
    fun getTransactionsByAccount(accountId: Long): Flow<List<Transaction>>

    @Query("SELECT * FROM transactions WHERE date BETWEEN :startDate AND :endDate ORDER BY date DESC")
    fun getTransactionsByDateRange(startDate: Long, endDate: Long): Flow<List<Transaction>>

    // 统计某月总支出（不含转账）
    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM transactions 
        WHERE type = 'EXPENSE' 
        AND date BETWEEN :startDate AND :endDate
    """)
    suspend fun getTotalExpense(startDate: Long, endDate: Long): Double

    // 统计某月总收入（不含转账）
    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM transactions 
        WHERE type = 'INCOME' 
        AND date BETWEEN :startDate AND :endDate
    """)
    suspend fun getTotalIncome(startDate: Long, endDate: Long): Double

    // 获取指定日期范围内的收入交易列表（用于趋势分析）
    @Query("""
        SELECT * FROM transactions 
        WHERE type = 'INCOME' 
        AND date BETWEEN :startDate AND :endDate
        ORDER BY date DESC
    """)
    suspend fun getIncomeTransactionsInRange(startDate: Long, endDate: Long): List<Transaction>
}
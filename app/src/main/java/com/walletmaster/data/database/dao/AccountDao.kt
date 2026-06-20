package com.walletmaster.data.database.dao

import androidx.room.*
import com.walletmaster.data.database.entity.Account
import kotlinx.coroutines.flow.Flow

@Dao
interface AccountDao {

    @Query("SELECT * FROM accounts WHERE isActive = 1 ORDER BY createdAt DESC")
    fun getAllAccounts(): Flow<List<Account>>

    @Query("SELECT * FROM accounts WHERE id = :id")
    suspend fun getAccountById(id: Long): Account?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAccount(account: Account): Long

    @Update
    suspend fun updateAccount(account: Account)

    @Query("UPDATE accounts SET balance = :balance WHERE id = :id")
    suspend fun updateBalance(id: Long, balance: Double)

    @Query("UPDATE accounts SET isActive = 0 WHERE id = :id")
    suspend fun deactivateAccount(id: Long)

    @Query("SELECT SUM(balance) FROM accounts WHERE isActive = 1")
    fun getTotalBalance(): Flow<Double?>

    @Query("SELECT * FROM accounts WHERE isActive = 1 ORDER BY createdAt DESC")
    suspend fun getAllAccountsSnapshot(): List<Account>
}
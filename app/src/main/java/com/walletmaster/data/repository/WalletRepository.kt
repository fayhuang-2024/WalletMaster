package com.walletmaster.data.repository

import com.walletmaster.data.database.AppDatabase
import com.walletmaster.data.database.entity.*
import kotlinx.coroutines.flow.Flow

/**
 * 数据仓库——核心业务逻辑层
 *
 * 关键设计：转账 vs 收入/支出
 * - 收入(INCOME)：资金从外部进入某个账户，只有 toAccountId 有值
 * - 支出(EXPENSE)：资金从某个账户流出到外部，只有 fromAccountId 有值
 * - 转账(TRANSFER)：资金在本人账户间流转，fromAccountId 和 toAccountId 都有值
 *   转账不算收入也不算支出，只改变两个账户的余额
 */
class WalletRepository(private val db: AppDatabase) {

    private val accountDao = db.accountDao()
    private val transactionDao = db.transactionDao()
    private val categoryDao = db.categoryDao()

    // ==================== 账户操作 ====================

    fun getAllAccounts(): Flow<List<Account>> = accountDao.getAllAccounts()

    suspend fun getAccountById(id: Long): Account? = accountDao.getAccountById(id)

    fun getTotalBalance(): Flow<Double?> = accountDao.getTotalBalance()

    suspend fun addAccount(account: Account): Long {
        // 如果是银行卡类型，仅按卡号尾号去重（卡尾号是唯一标识）
        if (account.type == AccountType.BANK_CARD && account.cardNumber.isNotEmpty()) {
            val existingAccounts = accountDao.getAllAccountsSnapshot()
            val alreadyExists = existingAccounts.any { existing ->
                existing.type == AccountType.BANK_CARD &&
                existing.cardNumber.takeLast(4) == account.cardNumber.takeLast(4)
            }
            if (alreadyExists) {
                return -1
            }
        }
        return accountDao.insertAccount(account)
    }

    suspend fun updateAccount(account: Account) = accountDao.updateAccount(account)

    suspend fun deleteAccount(id: Long) = accountDao.deactivateAccount(id)

    suspend fun getAllAccountsSnapshot(): List<Account> = accountDao.getAllAccountsSnapshot()

    suspend fun updateAccountBalanceDirectly(accountId: Long, newBalance: Double) {
        accountDao.updateBalance(accountId, newBalance)
    }

    /**
     * 清理重复的银行卡账户
     * 按卡号尾号分组，保留每组中创建时间最早的账户，删除其他重复账户
     */
    suspend fun deduplicateBankAccounts() {
        val allAccounts = accountDao.getAllAccountsSnapshot()
        val bankCards = allAccounts.filter { it.type == AccountType.BANK_CARD }
        
        // 按卡号尾号分组
        val groupedByTail = bankCards.groupBy { it.cardNumber.takeLast(4) }
        
        var deletedCount = 0
        for ((tail, accounts) in groupedByTail) {
            if (accounts.size > 1) {
                // 按创建时间排序，保留最早的
                val sorted = accounts.sortedBy { it.createdAt }
                val keep = sorted.first()
                val toDelete = sorted.drop(1)
                
                android.util.Log.d("WalletRepository", "发现重复银行卡: 尾号$tail, 共${accounts.size}个账户, 保留id=${keep.id}, 删除${toDelete.size}个")
                
                for (account in toDelete) {
                    accountDao.deactivateAccount(account.id)
                    deletedCount++
                }
            }
        }
        
        if (deletedCount > 0) {
            android.util.Log.d("WalletRepository", "清理完成: 共删除${deletedCount}个重复账户")
        }
    }

    // ==================== 交易操作 ====================

    /**
     * 添加收入记录
     * 资金从外部进入某个账户，该账户余额增加
     */
    suspend fun addIncome(
        amount: Double,
        toAccountId: Long,
        categoryId: Long?,
        note: String,
        date: Long
    ): Long {
        val account = accountDao.getAccountById(toAccountId)
            ?: throw IllegalArgumentException("账户不存在")

        val transaction = Transaction(
            type = TransactionType.INCOME,
            amount = amount,
            toAccountId = toAccountId,
            categoryId = categoryId,
            note = note,
            date = date
        )
        val txId = transactionDao.insertTransaction(transaction)
        accountDao.updateBalance(toAccountId, account.balance + amount)
        return txId
    }

    /**
     * 添加支出记录
     * 资金从某个账户流出到外部，该账户余额减少
     */
    suspend fun addExpense(
        amount: Double,
        fromAccountId: Long,
        categoryId: Long?,
        note: String,
        date: Long
    ): Long {
        val account = accountDao.getAccountById(fromAccountId)
            ?: throw IllegalArgumentException("账户不存在")

        val transaction = Transaction(
            type = TransactionType.EXPENSE,
            amount = amount,
            fromAccountId = fromAccountId,
            categoryId = categoryId,
            note = note,
            date = date
        )
        val txId = transactionDao.insertTransaction(transaction)
        accountDao.updateBalance(fromAccountId, account.balance - amount)
        return txId
    }

    /**
     * 添加转账记录（核心功能）
     *
     * 这是本人账户之间的资产转移，不算收入也不支出。
     * 例如：从工商银行卡转5000元到微信零钱
     * - 工商银行卡余额减少5000
     * - 微信零钱余额增加5000
     * - 总资产不变
     * - 记录类型为 TRANSFER，在统计中不计入收入/支出
     */
    suspend fun addTransfer(
        amount: Double,
        fromAccountId: Long,
        toAccountId: Long,
        note: String,
        date: Long
    ): Long {
        if (fromAccountId == toAccountId) {
            throw IllegalArgumentException("不能转账到同一个账户")
        }

        val fromAccount = accountDao.getAccountById(fromAccountId)
            ?: throw IllegalArgumentException("转出账户不存在")
        val toAccount = accountDao.getAccountById(toAccountId)
            ?: throw IllegalArgumentException("转入账户不存在")

        val transaction = Transaction(
            type = TransactionType.TRANSFER,
            amount = amount,
            fromAccountId = fromAccountId,
            toAccountId = toAccountId,
            categoryId = null, // 转账不需要分类
            note = note,
            date = date
        )
        val txId = transactionDao.insertTransaction(transaction)

        // 更新两个账户的余额
        accountDao.updateBalance(fromAccountId, fromAccount.balance - amount)
        accountDao.updateBalance(toAccountId, toAccount.balance + amount)

        return txId
    }

    /**
     * 删除交易记录（同时恢复/调整账户余额）
     */
    suspend fun deleteTransaction(transaction: Transaction) {
        when (transaction.type) {
            TransactionType.INCOME -> {
                transaction.toAccountId?.let { toId ->
                    val account = accountDao.getAccountById(toId)
                    account?.let {
                        accountDao.updateBalance(toId, it.balance - transaction.amount)
                    }
                }
            }
            TransactionType.EXPENSE -> {
                transaction.fromAccountId?.let { fromId ->
                    val account = accountDao.getAccountById(fromId)
                    account?.let {
                        accountDao.updateBalance(fromId, it.balance + transaction.amount)
                    }
                }
            }
            TransactionType.TRANSFER -> {
                transaction.fromAccountId?.let { fromId ->
                    val fromAccount = accountDao.getAccountById(fromId)
                    fromAccount?.let {
                        accountDao.updateBalance(fromId, it.balance + transaction.amount)
                    }
                }
                transaction.toAccountId?.let { toId ->
                    val toAccount = accountDao.getAccountById(toId)
                    toAccount?.let {
                        accountDao.updateBalance(toId, it.balance - transaction.amount)
                    }
                }
            }
        }
        transactionDao.deleteTransaction(transaction)
    }

    // ==================== 分类操作 ====================

    fun getAllCategories(): Flow<List<Category>> = categoryDao.getAllCategories()

    fun getCategoriesByType(type: CategoryType): Flow<List<Category>> =
        categoryDao.getCategoriesByType(type)

    suspend fun addCategory(category: Category): Long = categoryDao.insertCategory(category)

    suspend fun deleteCategory(category: Category) = categoryDao.deleteCategory(category)

    // ==================== 查询操作 ====================

    fun getAllTransactions(): Flow<List<Transaction>> = transactionDao.getAllTransactions()

    fun getTransactionsByAccount(accountId: Long): Flow<List<Transaction>> =
        transactionDao.getTransactionsByAccount(accountId)

    fun getTransactionsByDateRange(start: Long, end: Long): Flow<List<Transaction>> =
        transactionDao.getTransactionsByDateRange(start, end)

    suspend fun getMonthlyExpense(start: Long, end: Long): Double =
        transactionDao.getTotalExpense(start, end)

    suspend fun getMonthlyIncome(start: Long, end: Long): Double =
        transactionDao.getTotalIncome(start, end)

    suspend fun getIncomeTransactionsInRange(start: Long, end: Long): List<Transaction> =
        transactionDao.getIncomeTransactionsInRange(start, end)
}
package com.walletmaster.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.walletmaster.data.database.entity.*
import com.walletmaster.data.repository.WalletRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.*

class HomeViewModel(private val repository: WalletRepository) : ViewModel() {

    private val _accounts = MutableStateFlow<List<Account>>(emptyList())
    val accounts: StateFlow<List<Account>> = _accounts.asStateFlow()

    private val _totalBalance = MutableStateFlow(0.0)
    val totalBalance: StateFlow<Double> = _totalBalance.asStateFlow()

    private val _recentTransactions = MutableStateFlow<List<Transaction>>(emptyList())
    val recentTransactions: StateFlow<List<Transaction>> = _recentTransactions.asStateFlow()

    private val _monthlyIncome = MutableStateFlow(0.0)
    val monthlyIncome: StateFlow<Double> = _monthlyIncome.asStateFlow()

    private val _monthlyExpense = MutableStateFlow(0.0)
    val monthlyExpense: StateFlow<Double> = _monthlyExpense.asStateFlow()

    init {
        // 启动时先清理重复的银行卡账户
        viewModelScope.launch {
            repository.deduplicateBankAccounts()
        }
        
        viewModelScope.launch {
            repository.getAllAccounts().collect { _accounts.value = it }
        }
        viewModelScope.launch {
            repository.getTotalBalance().collect { _totalBalance.value = it ?: 0.0 }
        }
        viewModelScope.launch {
            repository.getAllTransactions().collect { transactions ->
                _recentTransactions.value = transactions.take(10)
            }
        }
        loadMonthlyStats()
    }

    private fun loadMonthlyStats() {
        viewModelScope.launch {
            val calendar = Calendar.getInstance()
            calendar.set(Calendar.DAY_OF_MONTH, 1)
            calendar.set(Calendar.HOUR_OF_DAY, 0)
            calendar.set(Calendar.MINUTE, 0)
            calendar.set(Calendar.SECOND, 0)
            calendar.set(Calendar.MILLISECOND, 0)
            val startDate = calendar.timeInMillis

            calendar.add(Calendar.MONTH, 1)
            val endDate = calendar.timeInMillis - 1

            _monthlyIncome.value = repository.getMonthlyIncome(startDate, endDate)
            _monthlyExpense.value = repository.getMonthlyExpense(startDate, endDate)
        }
    }

    fun deleteTransaction(transaction: Transaction) {
        viewModelScope.launch {
            repository.deleteTransaction(transaction)
            loadMonthlyStats()
        }
    }

    class Factory(private val repository: WalletRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return HomeViewModel(repository) as T
        }
    }
}
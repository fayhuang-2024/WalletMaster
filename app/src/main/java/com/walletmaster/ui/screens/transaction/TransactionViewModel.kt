package com.walletmaster.ui.screens.transaction

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.walletmaster.data.database.entity.*
import com.walletmaster.data.repository.WalletRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class TransactionViewModel(private val repository: WalletRepository) : ViewModel() {

    private val _accounts = MutableStateFlow<List<Account>>(emptyList())
    val accounts: StateFlow<List<Account>> = _accounts.asStateFlow()

    private val _categories = MutableStateFlow<List<Category>>(emptyList())
    val categories: StateFlow<List<Category>> = _categories.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getAllAccounts().collect { _accounts.value = it }
        }
    }

    fun loadCategories(type: CategoryType) {
        viewModelScope.launch {
            repository.getCategoriesByType(type).collect { _categories.value = it }
        }
    }

    fun addIncome(
        amount: Double,
        toAccountId: Long,
        categoryId: Long?,
        note: String,
        date: Long,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.addIncome(amount, toAccountId, categoryId, note, date)
            onSuccess()
        }
    }

    fun addExpense(
        amount: Double,
        fromAccountId: Long,
        categoryId: Long?,
        note: String,
        date: Long,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.addExpense(amount, fromAccountId, categoryId, note, date)
            onSuccess()
        }
    }

    fun addTransfer(
        amount: Double,
        fromAccountId: Long,
        toAccountId: Long,
        note: String,
        date: Long,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            repository.addTransfer(amount, fromAccountId, toAccountId, note, date)
            onSuccess()
        }
    }

    class Factory(private val repository: WalletRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TransactionViewModel(repository) as T
        }
    }
}
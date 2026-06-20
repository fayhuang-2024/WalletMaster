package com.walletmaster.ui.screens.accounts

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.walletmaster.data.database.entity.Account
import com.walletmaster.data.database.entity.AccountType
import com.walletmaster.data.repository.WalletRepository
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AccountsViewModel(private val repository: WalletRepository) : ViewModel() {

    private val _accounts = MutableStateFlow<List<Account>>(emptyList())
    val accounts: StateFlow<List<Account>> = _accounts.asStateFlow()

    private val _editingAccount = MutableStateFlow<Account?>(null)
    val editingAccount: StateFlow<Account?> = _editingAccount.asStateFlow()

    init {
        viewModelScope.launch {
            repository.getAllAccounts().collect { _accounts.value = it }
        }
    }

    fun loadAccount(accountId: Long) {
        viewModelScope.launch {
            if (accountId > 0) {
                _editingAccount.value = repository.getAccountById(accountId)
            } else {
                _editingAccount.value = null
            }
        }
    }

    fun saveAccount(
        name: String,
        type: AccountType,
        balance: Double,
        cardNumber: String,
        bankName: String,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            val account = _editingAccount.value?.copy(
                name = name,
                type = type,
                balance = balance,
                cardNumber = cardNumber,
                bankName = bankName
            ) ?: Account(
                name = name,
                type = type,
                balance = balance,
                cardNumber = cardNumber,
                bankName = bankName
            )
            if (account.id > 0) {
                repository.updateAccount(account)
            } else {
                repository.addAccount(account)
            }
            onSuccess()
        }
    }

    fun deleteAccount(id: Long) {
        viewModelScope.launch {
            repository.deleteAccount(id)
        }
    }

    class Factory(private val repository: WalletRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AccountsViewModel(repository) as T
        }
    }
}
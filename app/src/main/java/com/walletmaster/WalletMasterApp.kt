package com.walletmaster

import android.app.Application
import com.walletmaster.data.database.AppDatabase
import com.walletmaster.data.repository.WalletRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class WalletMasterApp : Application() {

    val database by lazy { AppDatabase.getDatabase(this) }
    val repository by lazy { WalletRepository(database) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // 启动时清理重复的银行卡账户
        appScope.launch {
            repository.deduplicateBankAccounts()
        }
    }
}
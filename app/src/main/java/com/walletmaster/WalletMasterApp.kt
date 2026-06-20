package com.walletmaster

import android.app.Application
import com.walletmaster.data.database.AppDatabase
import com.walletmaster.data.repository.WalletRepository

class WalletMasterApp : Application() {

    val database by lazy { AppDatabase.getDatabase(this) }
    val repository by lazy { WalletRepository(database) }
}
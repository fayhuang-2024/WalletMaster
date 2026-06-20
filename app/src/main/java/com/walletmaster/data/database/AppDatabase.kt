package com.walletmaster.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase
import com.walletmaster.data.database.dao.AccountDao
import com.walletmaster.data.database.dao.CategoryDao
import com.walletmaster.data.database.dao.TransactionDao
import com.walletmaster.data.database.entity.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [Account::class, Transaction::class, Category::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "wallet_master_db"
                )
                    .addCallback(DatabaseCallback())
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class DatabaseCallback : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                CoroutineScope(Dispatchers.IO).launch {
                    prepopulateCategories(database.categoryDao())
                }
            }
        }
    }
}

private suspend fun prepopulateCategories(categoryDao: CategoryDao) {
    val defaultExpenseCategories = listOf(
        Category(name = "餐饮", type = CategoryType.EXPENSE, icon = "restaurant", color = 0xFFFF7043, isSystem = true, sortOrder = 0),
        Category(name = "购物", type = CategoryType.EXPENSE, icon = "shopping_cart", color = 0xFFAB47BC, isSystem = true, sortOrder = 1),
        Category(name = "交通", type = CategoryType.EXPENSE, icon = "directions_car", color = 0xFF42A5F5, isSystem = true, sortOrder = 2),
        Category(name = "娱乐", type = CategoryType.EXPENSE, icon = "movie", color = 0xFFFFA726, isSystem = true, sortOrder = 3),
        Category(name = "居住", type = CategoryType.EXPENSE, icon = "home", color = 0xFF66BB6A, isSystem = true, sortOrder = 4),
        Category(name = "通讯", type = CategoryType.EXPENSE, icon = "phone", color = 0xFF26C6DA, isSystem = true, sortOrder = 5),
        Category(name = "医疗", type = CategoryType.EXPENSE, icon = "local_hospital", color = 0xFFEF5350, isSystem = true, sortOrder = 6),
        Category(name = "教育", type = CategoryType.EXPENSE, icon = "school", color = 0xFF5C6BC0, isSystem = true, sortOrder = 7),
        Category(name = "其他支出", type = CategoryType.EXPENSE, icon = "more_horiz", color = 0xFF9E9E9E, isSystem = true, sortOrder = 99)
    )
    val defaultIncomeCategories = listOf(
        Category(name = "工资", type = CategoryType.INCOME, icon = "work", color = 0xFF4CAF50, isSystem = true, sortOrder = 0),
        Category(name = "奖金", type = CategoryType.INCOME, icon = "card_giftcard", color = 0xFF8BC34A, isSystem = true, sortOrder = 1),
        Category(name = "投资", type = CategoryType.INCOME, icon = "trending_up", color = 0xFF009688, isSystem = true, sortOrder = 2),
        Category(name = "兼职", type = CategoryType.INCOME, icon = "build", color = 0xFF00BCD4, isSystem = true, sortOrder = 3),
        Category(name = "其他收入", type = CategoryType.INCOME, icon = "more_horiz", color = 0xFF9E9E9E, isSystem = true, sortOrder = 99)
    )

    (defaultExpenseCategories + defaultIncomeCategories).forEach { category ->
        categoryDao.insertCategory(category)
    }
}
package com.walletmaster.data.database.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    foreignKeys = [
        ForeignKey(
            entity = Account::class,
            parentColumns = ["id"],
            childColumns = ["fromAccountId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Account::class,
            parentColumns = ["id"],
            childColumns = ["toAccountId"],
            onDelete = ForeignKey.CASCADE
        ),
        ForeignKey(
            entity = Category::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [
        Index("fromAccountId"),
        Index("toAccountId"),
        Index("categoryId"),
        Index("date")
    ]
)
data class Transaction(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val type: TransactionType,       // 交易类型
    val amount: Double,              // 金额（均为正数）
    val fromAccountId: Long? = null, // 支出账户ID（支出/转账时有值）
    val toAccountId: Long? = null,   // 收入账户ID（收入/转账时有值）
    val categoryId: Long? = null,    // 分类ID
    val note: String = "",           // 备注
    val date: Long = System.currentTimeMillis(), // 交易日期
    val createdAt: Long = System.currentTimeMillis()
)

enum class TransactionType {
    INCOME,   // 收入（外部资金进入某个账户）
    EXPENSE,  // 支出（资金从某个账户流出到外部）
    TRANSFER  // 转账（资金在本人账户间流转，不算收入也不算支出）
}
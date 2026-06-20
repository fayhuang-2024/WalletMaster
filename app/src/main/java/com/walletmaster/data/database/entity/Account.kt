package com.walletmaster.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "accounts")
data class Account(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,           // 账户名称，如"工商银行储蓄卡"
    val type: AccountType,      // 账户类型
    val balance: Double = 0.0,  // 当前余额（单位：元）
    val cardNumber: String = "", // 银行卡号（仅银行卡类型）
    val bankName: String = "",   // 银行名称（仅银行卡类型）
    val icon: String = "",       // 图标标识
    val color: Long = 0xFF4CAF50, // 主题色
    val isActive: Boolean = true, // 是否启用
    val createdAt: Long = System.currentTimeMillis()
)

enum class AccountType {
    BANK_CARD,   // 银行卡
    WECHAT,      // 微信
    ALIPAY       // 支付宝
}
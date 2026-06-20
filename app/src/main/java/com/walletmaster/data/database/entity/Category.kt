package com.walletmaster.data.database.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "categories")
data class Category(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,              // 分类名称
    val type: CategoryType,        // 收入/支出分类
    val icon: String = "",         // 图标标识
    val color: Long = 0xFF9E9E9E,  // 分类颜色
    val isSystem: Boolean = false, // 是否系统预置（不可删除）
    val sortOrder: Int = 0         // 排序
)

enum class CategoryType {
    INCOME,   // 收入分类
    EXPENSE   // 支出分类
}
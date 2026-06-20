package com.walletmaster.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Accounts : Screen("accounts")
    object AddAccount : Screen("add_account?accountId={accountId}") {
        fun createRoute(accountId: Long? = null) =
            if (accountId != null) "add_account?accountId=$accountId" else "add_account?accountId=-1"
    }
    object AddTransaction : Screen("add_transaction/{type}") {
        fun createRoute(type: String) = "add_transaction/$type"
    }
    object Transfer : Screen("transfer")
    object TransactionList : Screen("transaction_list")
    object SmsMonitor : Screen("sms_monitor")
    object SmsScan : Screen("sms_scan")
    object Trend : Screen("trend")
}

data class BottomNavItem(
    val screen: Screen,
    val label: String,
    val icon: ImageVector
)

val bottomNavItems = listOf(
    BottomNavItem(Screen.Home, "首页", Icons.Default.Home),
    BottomNavItem(Screen.Accounts, "账户", Icons.Default.AccountBalance),
    BottomNavItem(Screen.TransactionList, "账单", Icons.Default.Receipt),
    BottomNavItem(Screen.Trend, "趋势", Icons.Default.TrendingUp)
)
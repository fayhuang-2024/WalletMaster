package com.walletmaster

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.walletmaster.ui.navigation.*
import com.walletmaster.ui.screens.accounts.*
import com.walletmaster.ui.screens.home.*
import com.walletmaster.ui.screens.settings.*
import com.walletmaster.ui.screens.transaction.*
import com.walletmaster.ui.screens.trend.*
import com.walletmaster.ui.theme.WalletMasterTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            WalletMasterTheme {
                MainApp()
            }
        }
    }
}

@Composable
fun MainApp() {
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as WalletMasterApp
    val repository = app.repository

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val bottomNavScreens = bottomNavItems.map { it.screen.route }

    Scaffold(
        bottomBar = {
            if (currentRoute in bottomNavScreens) {
                NavigationBar {
                    bottomNavItems.forEach { item ->
                        NavigationBarItem(
                            selected = currentRoute == item.screen.route,
                            onClick = {
                                navController.navigate(item.screen.route) {
                                    popUpTo(Screen.Home.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(item.icon, contentDescription = item.label) },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            // 首页
            composable(Screen.Home.route) {
                val viewModel: HomeViewModel = viewModel(
                    factory = HomeViewModel.Factory(repository)
                )
                HomeScreen(
                    viewModel = viewModel,
                    onNavigateToAddTransaction = { type ->
                        navController.navigate(Screen.AddTransaction.createRoute(type))
                    },
                    onNavigateToTransfer = {
                        navController.navigate(Screen.Transfer.route)
                    },
                    onNavigateToSmsMonitor = {
                        navController.navigate(Screen.SmsMonitor.route)
                    }
                )
            }

            // 账户列表
            composable(Screen.Accounts.route) {
                val viewModel: AccountsViewModel = viewModel(
                    factory = AccountsViewModel.Factory(repository)
                )
                AccountsScreen(
                    viewModel = viewModel,
                    onNavigateToAddAccount = { accountId ->
                        navController.navigate(Screen.AddAccount.createRoute(accountId))
                    }
                )
            }

            // 添加/编辑账户
            composable(
                Screen.AddAccount.route,
                arguments = listOf(navArgument("accountId") { type = NavType.LongType })
            ) { backStackEntry ->
                val accountId = backStackEntry.arguments?.getLong("accountId")?.takeIf { it > 0 }
                val viewModel: AccountsViewModel = viewModel(
                    factory = AccountsViewModel.Factory(repository)
                )
                AddAccountScreen(
                    viewModel = viewModel,
                    accountId = accountId,
                    onBack = { navController.popBackStack() }
                )
            }

            // 添加交易（收入/支出）
            composable(
                Screen.AddTransaction.route,
                arguments = listOf(navArgument("type") { type = NavType.StringType })
            ) { backStackEntry ->
                val type = backStackEntry.arguments?.getString("type") ?: "expense"
                val viewModel: TransactionViewModel = viewModel(
                    factory = TransactionViewModel.Factory(repository)
                )
                AddTransactionScreen(
                    viewModel = viewModel,
                    transactionType = type,
                    onBack = { navController.popBackStack() }
                )
            }

            // 转账
            composable(Screen.Transfer.route) {
                val viewModel: TransactionViewModel = viewModel(
                    factory = TransactionViewModel.Factory(repository)
                )
                TransferScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }

            // 账单列表
            composable(Screen.TransactionList.route) {
                TransactionListScreen(
                    repository = repository,
                    onNavigateToAddTransaction = { type ->
                        navController.navigate(Screen.AddTransaction.createRoute(type))
                    },
                    onNavigateToTransfer = {
                        navController.navigate(Screen.Transfer.route)
                    }
                )
            }

            // 短信监控设置
            composable(Screen.SmsMonitor.route) {
                SmsMonitorScreen(
                    onBack = { navController.popBackStack() },
                    onNavigateToScan = {
                        navController.navigate(Screen.SmsScan.route)
                    }
                )
            }

            // 自动扫描银行卡
            composable(Screen.SmsScan.route) {
                SmsScanScreen(
                    onBack = { navController.popBackStack() }
                )
            }

            // 工资趋势
            composable(Screen.Trend.route) {
                TrendScreen(repository = repository)
            }
        }
    }
}
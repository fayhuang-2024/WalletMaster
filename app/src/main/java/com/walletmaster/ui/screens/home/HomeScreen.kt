package com.walletmaster.ui.screens.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.walletmaster.data.database.entity.*
import com.walletmaster.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToAddTransaction: (String) -> Unit,
    onNavigateToTransfer: () -> Unit,
    onNavigateToSmsMonitor: () -> Unit
) {
    val accounts by viewModel.accounts.collectAsState()
    val totalBalance by viewModel.totalBalance.collectAsState()
    val recentTransactions by viewModel.recentTransactions.collectAsState()
    val monthlyIncome by viewModel.monthlyIncome.collectAsState()
    val monthlyExpense by viewModel.monthlyExpense.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("钱包管家", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Primary,
                    titleContentColor = Color.White
                ),
                actions = {
                    IconButton(onClick = onNavigateToSmsMonitor) {
                        Icon(
                            Icons.Default.Sms,
                            contentDescription = "短信监控",
                            tint = Color.White
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 总资产卡片
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Primary)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "总资产",
                            color = Color.White.copy(alpha = 0.8f),
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            "¥ %.2f".format(totalBalance),
                            color = Color.White,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            // 本月收支概览
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = IncomeGreenLight)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.TrendingUp,
                                contentDescription = null,
                                tint = IncomeGreen
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("本月收入", fontSize = 12.sp, color = OnSurfaceVariant)
                            Text(
                                "¥ %.2f".format(monthlyIncome),
                                fontWeight = FontWeight.Bold,
                                color = IncomeGreen,
                                fontSize = 16.sp
                            )
                        }
                    }
                    Card(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = ExpenseRedLight)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.TrendingDown,
                                contentDescription = null,
                                tint = ExpenseRed
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("本月支出", fontSize = 12.sp, color = OnSurfaceVariant)
                            Text(
                                "¥ %.2f".format(monthlyExpense),
                                fontWeight = FontWeight.Bold,
                                color = ExpenseRed,
                                fontSize = 16.sp
                            )
                        }
                    }
                }
            }

            // 快捷操作
            item {
                Text("快捷操作", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickActionButton(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Add,
                        label = "记收入",
                        color = IncomeGreen,
                        onClick = { onNavigateToAddTransaction("income") }
                    )
                    QuickActionButton(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.Remove,
                        label = "记支出",
                        color = ExpenseRed,
                        onClick = { onNavigateToAddTransaction("expense") }
                    )
                    QuickActionButton(
                        modifier = Modifier.weight(1f),
                        icon = Icons.Default.SwapHoriz,
                        label = "转账",
                        color = TransferBlue,
                        onClick = onNavigateToTransfer
                    )
                }
            }

            // 账户列表
            if (accounts.isNotEmpty()) {
                item {
                    Text("我的账户", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                }
                items(accounts) { account ->
                    AccountCard(account = account)
                }
            }

            // 最近交易
            item {
                Text("最近交易", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
            }
            if (recentTransactions.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("暂无交易记录", color = OnSurfaceVariant)
                        }
                    }
                }
            }
            items(recentTransactions) { transaction ->
                TransactionCard(
                    transaction = transaction,
                    accounts = accounts,
                    onDelete = { viewModel.deleteTransaction(transaction) }
                )
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
fun QuickActionButton(
    modifier: Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    color: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = color.copy(alpha = 0.1f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = color)
            Spacer(modifier = Modifier.height(4.dp))
            Text(label, color = color, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
fun AccountCard(account: Account) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val icon = when (account.type) {
                AccountType.BANK_CARD -> Icons.Default.AccountBalance
                AccountType.WECHAT -> Icons.Default.Chat
                AccountType.ALIPAY -> Icons.Default.Payments
            }
            val color = when (account.type) {
                AccountType.BANK_CARD -> BankCardColor
                AccountType.WECHAT -> WeChatColor
                AccountType.ALIPAY -> AlipayColor
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = color.copy(alpha = 0.1f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = color)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(account.name, fontWeight = FontWeight.Medium)
                Text(
                    when (account.type) {
                        AccountType.BANK_CARD -> account.bankName.ifEmpty { "银行卡" }
                        AccountType.WECHAT -> "微信"
                        AccountType.ALIPAY -> "支付宝"
                    },
                    fontSize = 12.sp,
                    color = OnSurfaceVariant
                )
            }
            Text(
                "¥ %.2f".format(account.balance),
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
    }
}

@Composable
fun TransactionCard(
    transaction: Transaction,
    accounts: List<Account>,
    onDelete: () -> Unit
) {
    val dateFormat = SimpleDateFormat("MM/dd HH:mm", Locale.getDefault())
    var showDeleteDialog by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { showDeleteDialog = true },
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (icon, color, prefix) = when (transaction.type) {
                TransactionType.INCOME -> Triple(Icons.Default.AddCircle, IncomeGreen, "+")
                TransactionType.EXPENSE -> Triple(Icons.Default.RemoveCircle, ExpenseRed, "-")
                TransactionType.TRANSFER -> Triple(Icons.Default.SwapHoriz, TransferBlue, "")
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = color.copy(alpha = 0.1f),
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = color)
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    when (transaction.type) {
                        TransactionType.INCOME -> "收入"
                        TransactionType.EXPENSE -> "支出"
                        TransactionType.TRANSFER -> {
                            val fromName = accounts.find { it.id == transaction.fromAccountId }?.name ?: "?"
                            val toName = accounts.find { it.id == transaction.toAccountId }?.name ?: "?"
                            "$fromName → $toName"
                        }
                    },
                    fontWeight = FontWeight.Medium
                )
                if (transaction.note.isNotEmpty()) {
                    Text(transaction.note, fontSize = 12.sp, color = OnSurfaceVariant)
                }
                Text(
                    dateFormat.format(Date(transaction.date)),
                    fontSize = 12.sp,
                    color = OnSurfaceVariant
                )
            }
            if (transaction.type != TransactionType.TRANSFER) {
                Text(
                    "$prefix¥ %.2f".format(transaction.amount),
                    fontWeight = FontWeight.Bold,
                    color = color,
                    fontSize = 16.sp
                )
            } else {
                Text(
                    "¥ %.2f".format(transaction.amount),
                    fontWeight = FontWeight.Bold,
                    color = TransferBlue,
                    fontSize = 16.sp
                )
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("删除确认") },
            text = { Text("确定要删除这条记录吗？账户余额将自动恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    onDelete()
                    showDeleteDialog = false
                }) {
                    Text("删除", color = ExpenseRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("取消")
                }
            }
        )
    }
}
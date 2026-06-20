package com.walletmaster.ui.screens.transaction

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.walletmaster.data.database.entity.*
import com.walletmaster.data.repository.WalletRepository
import com.walletmaster.ui.theme.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionListScreen(
    repository: WalletRepository,
    onNavigateToAddTransaction: (String) -> Unit,
    onNavigateToTransfer: () -> Unit
) {
    val transactions by repository.getAllTransactions()
        .collectAsState(initial = emptyList())
    val accounts by repository.getAllAccounts()
        .collectAsState(initial = emptyList())

    var showDeleteDialog by remember { mutableStateOf<Transaction?>(null) }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("账单明细", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Primary,
                    titleContentColor = androidx.compose.ui.graphics.Color.White
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (transactions.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(48.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Receipt,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = OnSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("暂无账单", color = OnSurfaceVariant)
                            Text("开始记录你的收支吧", fontSize = 12.sp, color = OnSurfaceVariant)
                        }
                    }
                }
            }

            // 按日期分组
            val groupedTransactions = transactions.groupBy {
                val cal = Calendar.getInstance()
                cal.timeInMillis = it.date
                SimpleDateFormat("yyyy年MM月dd日", Locale.getDefault()).format(cal.time)
            }

            groupedTransactions.forEach { (date, txList) ->
                item {
                    Text(
                        date,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        color = OnSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
                items(txList) { transaction ->
                    TransactionListItem(
                        transaction = transaction,
                        accounts = accounts,
                        onClick = { showDeleteDialog = transaction }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    showDeleteDialog?.let { tx ->
        AlertDialog(
            onDismissRequest = { showDeleteDialog = null },
            title = { Text("删除确认") },
            text = { Text("确定要删除这条记录吗？账户余额将自动恢复。") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        repository.deleteTransaction(tx)
                    }
                    showDeleteDialog = null
                }) {
                    Text("删除", color = ExpenseRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = null }) {
                    Text("取消")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TransactionListItem(
    transaction: Transaction,
    accounts: List<Account>,
    onClick: () -> Unit
) {
    val dateFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val (icon, color, label) = when (transaction.type) {
                TransactionType.INCOME -> Triple(Icons.Default.AddCircle, IncomeGreen, "收入")
                TransactionType.EXPENSE -> Triple(Icons.Default.RemoveCircle, ExpenseRed, "支出")
                TransactionType.TRANSFER -> Triple(Icons.Default.SwapHoriz, TransferBlue, "转账")
            }
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = color.copy(alpha = 0.1f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(label, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                    if (transaction.note.isNotEmpty()) {
                        Text(" - ${transaction.note}", fontSize = 13.sp, color = OnSurfaceVariant)
                    }
                }
                Text(
                    when (transaction.type) {
                        TransactionType.TRANSFER -> {
                            val from = accounts.find { it.id == transaction.fromAccountId }?.name ?: "?"
                            val to = accounts.find { it.id == transaction.toAccountId }?.name ?: "?"
                            "$from → $to"
                        }
                        else -> {
                            val acc = accounts.find {
                                it.id == (transaction.fromAccountId ?: transaction.toAccountId)
                            }?.name ?: "?"
                            acc
                        }
                    },
                    fontSize = 12.sp,
                    color = OnSurfaceVariant
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    when (transaction.type) {
                        TransactionType.INCOME -> "+¥%.2f".format(transaction.amount)
                        TransactionType.EXPENSE -> "-¥%.2f".format(transaction.amount)
                        TransactionType.TRANSFER -> "¥%.2f".format(transaction.amount)
                    },
                    fontWeight = FontWeight.Bold,
                    color = color,
                    fontSize = 14.sp
                )
                Text(
                    dateFormat.format(Date(transaction.date)),
                    fontSize = 11.sp,
                    color = OnSurfaceVariant
                )
            }
        }
    }
}
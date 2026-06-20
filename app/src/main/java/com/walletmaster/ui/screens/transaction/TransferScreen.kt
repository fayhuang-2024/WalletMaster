package com.walletmaster.ui.screens.transaction

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.walletmaster.data.database.entity.Account
import com.walletmaster.data.database.entity.AccountType
import com.walletmaster.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransferScreen(
    viewModel: TransactionViewModel,
    onBack: () -> Unit
) {
    val accounts by viewModel.accounts.collectAsState()

    var amount by remember { mutableStateOf("") }
    var fromAccountId by remember { mutableStateOf<Long?>(null) }
    var toAccountId by remember { mutableStateOf<Long?>(null) }
    var note by remember { mutableStateOf("") }
    var selectedDate by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("转账", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = TransferBlue,
                    titleContentColor = androidx.compose.ui.graphics.Color.White,
                    navigationIconContentColor = androidx.compose.ui.graphics.Color.White
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 说明卡片
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = TransferBlueLight)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Default.Info,
                        contentDescription = null,
                        tint = TransferBlue,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "转账是本人账户间的资产转移，不会计入收入或支出统计。",
                        fontSize = 13.sp,
                        color = TransferBlue
                    )
                }
            }

            // 金额输入
            OutlinedTextField(
                value = amount,
                onValueChange = { amount = it; errorMessage = null },
                label = { Text("转账金额") },
                placeholder = { Text("0.00") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                prefix = { Text("¥ ", fontSize = 20.sp, fontWeight = FontWeight.Bold) },
                maxLines = 1,
                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold)
            )

            // 转出账户
            Text("转出账户", fontWeight = FontWeight.Medium)
            AccountSelector(
                accounts = accounts.filter { it.id != toAccountId },
                selectedId = fromAccountId,
                onSelect = { fromAccountId = it; errorMessage = null }
            )

            // 双向箭头
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = TransferBlue.copy(alpha = 0.1f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.SwapVert,
                            contentDescription = null,
                            tint = TransferBlue
                        )
                    }
                }
            }

            // 转入账户
            Text("转入账户", fontWeight = FontWeight.Medium)
            AccountSelector(
                accounts = accounts.filter { it.id != fromAccountId },
                selectedId = toAccountId,
                onSelect = { toAccountId = it; errorMessage = null }
            )

            // 错误提示
            errorMessage?.let {
                Text(it, color = ExpenseRed, fontSize = 13.sp)
            }

            // 日期
            OutlinedTextField(
                value = formatDate(selectedDate),
                onValueChange = {},
                readOnly = true,
                label = { Text("日期") },
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showDatePicker = true },
                shape = RoundedCornerShape(12.dp),
                trailingIcon = { Icon(Icons.Default.CalendarMonth, contentDescription = null) }
            )

            // 备注
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("备注") },
                placeholder = { Text("如：转入余额宝...") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                maxLines = 2
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    val amt = amount.toDoubleOrNull()
                    if (amt == null || amt <= 0) {
                        errorMessage = "请输入有效的金额"
                        return@Button
                    }
                    val fromId = fromAccountId
                    val toId = toAccountId
                    if (fromId == null || toId == null) {
                        errorMessage = "请选择转出和转入账户"
                        return@Button
                    }
                    if (fromId == toId) {
                        errorMessage = "不能转账到同一个账户"
                        return@Button
                    }
                    viewModel.addTransfer(
                        amount = amt,
                        fromAccountId = fromId,
                        toAccountId = toId,
                        note = note.ifEmpty { "转账" },
                        date = selectedDate,
                        onSuccess = onBack
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TransferBlue),
                enabled = amount.isNotBlank() && fromAccountId != null && toAccountId != null
            ) {
                Text("确认转账", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = selectedDate
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { selectedDate = it }
                    showDatePicker = false
                }) {
                    Text("确定")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("取消")
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun AccountSelector(
    accounts: List<Account>,
    selectedId: Long?,
    onSelect: (Long) -> Unit
) {
    if (accounts.isEmpty()) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = CardDefaults.cardColors(containerColor = ExpenseRedLight)
        ) {
            Text(
                "请先添加至少两个账户才能进行转账",
                modifier = Modifier.padding(16.dp),
                color = ExpenseRed
            )
        }
    } else {
        accounts.forEach { account ->
            val isSelected = selectedId == account.id
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(account.id) },
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isSelected) TransferBlue.copy(alpha = 0.1f) else Surface
                ),
                border = if (isSelected) CardDefaults.outlinedCardBorder() else null
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = isSelected,
                        onClick = { onSelect(account.id) },
                        colors = RadioButtonDefaults.colors(selectedColor = TransferBlue)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(account.name, fontWeight = FontWeight.Medium)
                        Text(
                            when (account.type) {
                                AccountType.BANK_CARD -> account.bankName.ifEmpty { "银行卡" }
                                AccountType.WECHAT -> "微信"
                                AccountType.ALIPAY -> "支付宝"
                            } + " · 余额: ¥ %.2f".format(account.balance),
                            fontSize = 12.sp,
                            color = OnSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

private fun formatDate(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
    return sdf.format(Date(millis))
}
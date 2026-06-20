package com.walletmaster.ui.screens.accounts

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
import com.walletmaster.data.database.entity.AccountType
import com.walletmaster.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddAccountScreen(
    viewModel: AccountsViewModel,
    accountId: Long?,
    onBack: () -> Unit
) {
    val editingAccount by viewModel.editingAccount.collectAsState()
    val isEdit = accountId != null && accountId > 0

    var name by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(AccountType.BANK_CARD) }
    var balance by remember { mutableStateOf("") }
    var cardNumber by remember { mutableStateOf("") }
    var bankName by remember { mutableStateOf("") }

    LaunchedEffect(accountId) {
        if (isEdit) {
            viewModel.loadAccount(accountId!!)
        }
    }

    LaunchedEffect(editingAccount) {
        editingAccount?.let {
            name = it.name
            selectedType = it.type
            balance = if (it.balance == 0.0) "" else it.balance.toString()
            cardNumber = it.cardNumber
            bankName = it.bankName
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEdit) "编辑账户" else "添加账户", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Primary,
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
            // 账户类型选择
            Text("账户类型", fontWeight = FontWeight.Medium)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AccountType.values().forEach { type ->
                    val (label, icon) = when (type) {
                        AccountType.BANK_CARD -> "银行卡" to Icons.Default.AccountBalance
                        AccountType.WECHAT -> "微信" to Icons.Default.Chat
                        AccountType.ALIPAY -> "支付宝" to Icons.Default.Payments
                    }
                    val isSelected = selectedType == type
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (isSelected) Modifier else Modifier
                            ),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) Primary else Surface
                        ),
                        onClick = { selectedType = type }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                icon,
                                contentDescription = null,
                                tint = if (isSelected) androidx.compose.ui.graphics.Color.White else OnSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                label,
                                fontSize = 12.sp,
                                color = if (isSelected) androidx.compose.ui.graphics.Color.White else OnSurface
                            )
                        }
                    }
                }
            }

            // 账户名称
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("账户名称") },
                placeholder = { Text("如：工商银行储蓄卡") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            // 银行卡特有字段
            if (selectedType == AccountType.BANK_CARD) {
                OutlinedTextField(
                    value = bankName,
                    onValueChange = { bankName = it },
                    label = { Text("银行名称") },
                    placeholder = { Text("如：中国工商银行") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                OutlinedTextField(
                    value = cardNumber,
                    onValueChange = { cardNumber = it },
                    label = { Text("卡号后四位") },
                    placeholder = { Text("如：8888") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    maxLines = 1
                )
            }

            // 初始余额
            OutlinedTextField(
                value = balance,
                onValueChange = { balance = it },
                label = { Text("当前余额") },
                placeholder = { Text("0.00") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                prefix = { Text("¥ ") },
                maxLines = 1
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = {
                    viewModel.saveAccount(
                        name = name.ifEmpty { "未命名账户" },
                        type = selectedType,
                        balance = balance.toDoubleOrNull() ?: 0.0,
                        cardNumber = cardNumber,
                        bankName = bankName,
                        onSuccess = onBack
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                enabled = name.isNotBlank()
            ) {
                Text(if (isEdit) "保存修改" else "添加账户", fontWeight = FontWeight.Bold)
            }
        }
    }
}
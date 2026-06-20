package com.walletmaster.ui.screens.accounts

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.walletmaster.data.database.entity.Account
import com.walletmaster.data.database.entity.AccountType
import com.walletmaster.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountsScreen(
    viewModel: AccountsViewModel,
    onNavigateToAddAccount: (Long?) -> Unit
) {
    val accounts by viewModel.accounts.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("账户管理", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Primary,
                    titleContentColor = androidx.compose.ui.graphics.Color.White
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { onNavigateToAddAccount(null) },
                containerColor = Primary
            ) {
                Icon(Icons.Default.Add, contentDescription = "添加账户", tint = androidx.compose.ui.graphics.Color.White)
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (accounts.isEmpty()) {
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
                                Icons.Default.AccountBalance,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = OnSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("还没有账户", color = OnSurfaceVariant)
                            Text("点击右下角添加你的第一个账户", fontSize = 12.sp, color = OnSurfaceVariant)
                        }
                    }
                }
            }

            items(accounts) { account ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToAddAccount(account.id) },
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
                            shape = RoundedCornerShape(12.dp),
                            color = color.copy(alpha = 0.15f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(28.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(account.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                            Text(
                                when (account.type) {
                                    AccountType.BANK_CARD -> {
                                        val bank = account.bankName.ifEmpty { "银行卡" }
                                        if (account.cardNumber.isNotEmpty()) {
                                            "$bank · ${account.cardNumber.takeLast(4)}"
                                        } else bank
                                    }
                                    AccountType.WECHAT -> "微信钱包"
                                    AccountType.ALIPAY -> "支付宝"
                                },
                                fontSize = 13.sp,
                                color = OnSurfaceVariant
                            )
                        }
                        Text(
                            "¥ %.2f".format(account.balance),
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}
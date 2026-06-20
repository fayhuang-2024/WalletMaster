package com.walletmaster.ui.screens.settings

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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.walletmaster.WalletMasterApp
import com.walletmaster.data.database.entity.Account
import com.walletmaster.data.database.entity.AccountType
import com.walletmaster.data.sms.ScanResult
import com.walletmaster.data.sms.SmsScanner
import com.walletmaster.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmsScanScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val app = context.applicationContext as WalletMasterApp
    val repository = app.repository
    val scope = rememberCoroutineScope()

    var isScanning by remember { mutableStateOf(false) }
    var scanProgress by remember { mutableStateOf(0 to 0) }
    var scanResults by remember { mutableStateOf<List<ScanResult>>(emptyList()) }
    var hasScanned by remember { mutableStateOf(false) }
    
    // 跟踪正在处理和已处理的卡片（按尾号标识新卡，按ID标识旧卡）
    var processingNewCards by remember { mutableStateOf<Set<String>>(emptySet()) }
    var processedNewCards by remember { mutableStateOf<Set<String>>(emptySet()) }
    var processingExistingCards by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var processedExistingCards by remember { mutableStateOf<Set<Long>>(emptySet()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("自动扫描银行卡", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "返回")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Primary,
                    titleContentColor = Color.White,
                    navigationIconContentColor = Color.White
                )
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 说明卡片
            item {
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
                            "扫描手机短信收件箱，自动发现银行卡并计算最新余额。\n" +
                            "扫描结果中可一键同步余额到账户列表。",
                            fontSize = 13.sp,
                            color = TransferBlue,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            // 扫描按钮
            item {
                Button(
                    onClick = {
                        isScanning = true
                        hasScanned = false
                        scanResults = emptyList()
                        scanProgress = 0 to 0
                        scope.launch {
                            val existingAccounts = withContext(Dispatchers.IO) {
                                repository.getAllAccountsSnapshot()
                            }
                            val results = withContext(Dispatchers.IO) {
                                SmsScanner.scan(context, existingAccounts) { current, total ->
                                    scanProgress = current to total
                                }
                            }
                            scanResults = results
                            isScanning = false
                            hasScanned = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(12.dp),
                    enabled = !isScanning
                ) {
                    if (isScanning) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(24.dp),
                            color = Color.White,
                            strokeWidth = 2.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            "扫描中... ${scanProgress.first}/${scanProgress.second}",
                            fontWeight = FontWeight.Bold
                        )
                    } else {
                        Icon(Icons.Default.Search, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("开始自动扫描", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 扫描进度条
            if (isScanning && scanProgress.second > 0) {
                item {
                    LinearProgressIndicator(
                        progress = scanProgress.first.toFloat() / scanProgress.second.toFloat(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp),
                        color = Primary,
                        trackColor = Primary.copy(alpha = 0.1f)
                    )
                }
            }

            // 扫描结果
            if (hasScanned) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "发现 ${scanResults.size} 张银行卡",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 16.sp
                        )
                        if (scanResults.isNotEmpty()) {
                            var isSyncingAll by remember { mutableStateOf(false) }
                            TextButton(
                                onClick = {
                                    if (isSyncingAll) return@TextButton
                                    isSyncingAll = true
                                    scope.launch {
                                        for (result in scanResults) {
                                            if (!result.alreadyAdded) {
                                                // 添加新卡
                                                if (result.cardTail !in processedNewCards && result.cardTail !in processingNewCards) {
                                                    processingNewCards = processingNewCards + result.cardTail
                                                    withContext(Dispatchers.IO) {
                                                        repository.addAccount(
                                                            Account(
                                                                name = "${result.bankName}(${result.cardTail})",
                                                                type = AccountType.BANK_CARD,
                                                                balance = result.latestBalance,
                                                                cardNumber = result.cardTail,
                                                                bankName = result.bankName
                                                            )
                                                        )
                                                    }
                                                    processedNewCards = processedNewCards + result.cardTail
                                                    processingNewCards = processingNewCards - result.cardTail
                                                }
                                            } else if (result.needsUpdate) {
                                                // 更新现有卡
                                                val accountId = result.existingAccountId!!
                                                if (accountId !in processedExistingCards && accountId !in processingExistingCards) {
                                                    processingExistingCards = processingExistingCards + accountId
                                                    withContext(Dispatchers.IO) {
                                                        repository.updateAccountBalanceDirectly(accountId, result.latestBalance)
                                                    }
                                                    processedExistingCards = processedExistingCards + accountId
                                                    processingExistingCards = processingExistingCards - accountId
                                                }
                                            }
                                        }
                                        isSyncingAll = false
                                    }
                                },
                                enabled = !isSyncingAll
                            ) {
                                Text(
                                    if (isSyncingAll) "同步中..." else "一键同步全部",
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }

                if (scanResults.isEmpty()) {
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    Icons.Default.SearchOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp),
                                    tint = OnSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("未发现银行短信", color = OnSurfaceVariant)
                                Text(
                                    "请确保手机收到了银行发送的余额变动短信",
                                    fontSize = 12.sp,
                                    color = OnSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 结果列表
                items(scanResults) { result ->
                    val isProcessed = if (!result.alreadyAdded) {
                        result.cardTail in processedNewCards
                    } else {
                        result.existingAccountId in processedExistingCards || !result.needsUpdate
                    }
                    
                    val isProcessing = if (!result.alreadyAdded) {
                        result.cardTail in processingNewCards
                    } else {
                        result.existingAccountId in processingExistingCards
                    }

                    ScanResultCard(
                        result = result,
                        isProcessing = isProcessing,
                        isProcessed = isProcessed,
                        onSync = {
                            scope.launch {
                                if (!result.alreadyAdded) {
                                    processingNewCards = processingNewCards + result.cardTail
                                    withContext(Dispatchers.IO) {
                                        repository.addAccount(
                                            Account(
                                                name = "${result.bankName}(${result.cardTail})",
                                                type = AccountType.BANK_CARD,
                                                balance = result.latestBalance,
                                                cardNumber = result.cardTail,
                                                bankName = result.bankName
                                            )
                                        )
                                    }
                                    processedNewCards = processedNewCards + result.cardTail
                                    processingNewCards = processingNewCards - result.cardTail
                                } else {
                                    val accountId = result.existingAccountId!!
                                    processingExistingCards = processingExistingCards + accountId
                                    withContext(Dispatchers.IO) {
                                        repository.updateAccountBalanceDirectly(accountId, result.latestBalance)
                                    }
                                    processedExistingCards = processedExistingCards + accountId
                                    processingExistingCards = processingExistingCards - accountId
                                }
                            }
                        }
                    )
                }
            }

            // 未扫描时的提示
            if (!hasScanned && !isScanning) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Default.Sms,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = Primary.copy(alpha = 0.3f)
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "点击上方按钮开始扫描",
                                color = OnSurfaceVariant,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                "将自动扫描手机中的银行短信，\n发现银行卡并计算最新余额",
                                fontSize = 12.sp,
                                color = OnSurfaceVariant,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ScanResultCard(
    result: ScanResult,
    isProcessing: Boolean,
    isProcessed: Boolean,
    onSync: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isProcessed) IncomeGreenLight else Surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = BankCardColor.copy(alpha = 0.1f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.AccountBalance,
                            contentDescription = null,
                            tint = BankCardColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "${result.bankName} · 尾号${result.cardTail}",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "余额 ¥${"%.2f".format(result.latestBalance)}",
                            fontSize = 14.sp,
                            color = if (result.needsUpdate && !isProcessed) Primary else OnSurfaceVariant,
                            fontWeight = if (result.needsUpdate && !isProcessed) FontWeight.Bold else FontWeight.Normal
                        )
                        if (result.needsUpdate && !isProcessed) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                "(本地: ¥${"%.2f".format(result.existingBalance ?: 0.0)})",
                                fontSize = 11.sp,
                                color = OnSurfaceVariant.copy(alpha = 0.7f)
                            )
                        }
                    }
                }

                when {
                    isProcessed -> {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = IncomeGreen
                        ) {
                            Text(
                                "已同步",
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                    isProcessing -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp
                        )
                    }
                    result.needsUpdate -> {
                        Button(
                            onClick = onSync,
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Primary)
                        ) {
                            Icon(
                                Icons.Default.Sync,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("同步", fontSize = 12.sp)
                        }
                    }
                    else -> {
                        Button(
                            onClick = onSync,
                            shape = RoundedCornerShape(16.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Primary)
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("添加", fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // 详情行
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "相关短信 ${result.smsCount} 条",
                    fontSize = 12.sp,
                    color = OnSurfaceVariant
                )
                if (result.latestSmsDate > 0) {
                    Text(
                        formatSmsDate(result.latestSmsDate),
                        fontSize = 12.sp,
                        color = OnSurfaceVariant
                    )
                }
            }
        }
    }
}

private fun formatSmsDate(millis: Long): String {
    val sdf = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
    return sdf.format(Date(millis))
}
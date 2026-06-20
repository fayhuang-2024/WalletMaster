package com.walletmaster.ui.screens.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.walletmaster.data.sms.SmsMonitorPrefs
import com.walletmaster.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmsMonitorScreen(
    onBack: () -> Unit,
    onNavigateToScan: () -> Unit
) {
    val context = LocalContext.current
    var isEnabled by remember { mutableStateOf(SmsMonitorPrefs.isEnabled(context)) }
    var autoRecord by remember { mutableStateOf(SmsMonitorPrefs.isAutoRecordEnabled(context)) }
    val lastSmsTime = remember { SmsMonitorPrefs.getLastSmsTime(context) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("短信监控设置", fontWeight = FontWeight.Bold) },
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
            // 功能说明卡片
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
                        "开启后，系统会自动监听银行发送的账户变动短信，并自动更新对应银行卡的余额。" +
                        "当有交易发生时，还可自动记录收入/支出明细。",
                        fontSize = 13.sp,
                        color = TransferBlue,
                        lineHeight = 20.sp
                    )
                }
            }

            // 自动扫描按钮
            Button(
                onClick = onNavigateToScan,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Primary)
            ) {
                Icon(Icons.Default.Search, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("自动扫描银行卡", fontWeight = FontWeight.Bold)
            }

            // 总开关
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("短信监控", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                            Text(
                                "自动识别银行短信并更新余额",
                                fontSize = 13.sp,
                                color = OnSurfaceVariant
                            )
                        }
                        Switch(
                            checked = isEnabled,
                            onCheckedChange = {
                                isEnabled = it
                                SmsMonitorPrefs.setEnabled(context, it)
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = Primary)
                        )
                    }
                }
            }

            // 自动记录开关
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("自动记录交易", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                            Text(
                                "识别到交易短信时自动创建收入/支出记录",
                                fontSize = 13.sp,
                                color = OnSurfaceVariant
                            )
                        }
                        Switch(
                            checked = autoRecord,
                            onCheckedChange = {
                                autoRecord = it
                                SmsMonitorPrefs.setAutoRecord(context, it)
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = Primary),
                            enabled = isEnabled
                        )
                    }
                }
            }

            // 匹配规则说明
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("匹配规则", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "系统通过银行卡尾号（后4位）匹配您添加的银行卡。\n" +
                        "请确保在添加银行卡时填写了正确的卡号后四位。",
                        fontSize = 13.sp,
                        color = OnSurfaceVariant,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "支持的银行：\n" +
                        "工商银行、建设银行、农业银行、中国银行、\n" +
                        "招商银行、交通银行、邮储银行、中信银行、\n" +
                        "光大银行、浦发银行、民生银行、兴业银行、\n" +
                        "平安银行、广发银行、华夏银行",
                        fontSize = 12.sp,
                        color = OnSurfaceVariant,
                        lineHeight = 18.sp
                    )
                }
            }

            // 最近识别
            if (lastSmsTime > 0) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("最近识别", fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            formatTime(lastSmsTime),
                            fontSize = 13.sp,
                            color = OnSurfaceVariant
                        )
                    }
                }
            }

            // 权限提示
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = ExpenseRedLight)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        Icons.Default.Warning,
                        contentDescription = null,
                        tint = ExpenseRed,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            "权限说明",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp,
                            color = ExpenseRed
                        )
                        Text(
                            "首次使用短信监控功能时，需要授予「短信」权限。" +
                            "请在系统设置中允许本应用读取短信。",
                            fontSize = 12.sp,
                            color = ExpenseRed.copy(alpha = 0.8f),
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }
    }
}

private fun formatTime(millis: Long): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
    return sdf.format(Date(millis))
}
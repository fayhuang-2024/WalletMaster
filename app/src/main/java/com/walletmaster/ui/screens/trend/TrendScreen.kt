package com.walletmaster.ui.screens.trend

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.walletmaster.data.repository.WalletRepository
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrendScreen(
    repository: WalletRepository,
    viewModel: TrendViewModel = viewModel(
        factory = TrendViewModel.Factory(repository)
    )
) {
    val monthlyData by viewModel.monthlyData.collectAsState()
    val salaryDay by viewModel.salaryDay.collectAsState()
    val isLoading by viewModel.isLoading.collectAsState()

    var showDayPicker by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("工资趋势") },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    titleContentColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // 工资日选择器
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "工资日",
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(onClick = { showDayPicker = true }) {
                        Text(
                            text = "每月 ${salaryDay} 号",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            if (isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            } else if (monthlyData.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "暂无收入数据\n请先在工资日添加收入记录",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                // 趋势图表
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "收入趋势",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SalaryTrendChart(
                            data = monthlyData,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(280.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 月度明细列表
                Text(
                    text = "月度明细",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))

                monthlyData.forEach { data ->
                    MonthlyDetailCard(data = data)
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    // 工资日选择对话框
    if (showDayPicker) {
        SalaryDayPickerDialog(
            currentDay = salaryDay,
            onDismiss = { showDayPicker = false },
            onSelect = { day ->
                viewModel.setSalaryDay(day)
                showDayPicker = false
            }
        )
    }
}

@Composable
fun SalaryTrendChart(
    data: List<MonthlySalaryData>,
    modifier: Modifier = Modifier
) {
    val maxAmount = data.maxOfOrNull { it.salaryAmount } ?: 1.0
    val chartMax = if (maxAmount == 0.0) 1000.0 else maxAmount * 1.2
    val barColor = MaterialTheme.colorScheme.primary
    val lineColor = Color(0xFFFF9800)
    val growthUpColor = Color(0xFF4CAF50)
    val growthDownColor = Color(0xFFF44336)

    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.getDefault()) }

    Canvas(modifier = modifier) {
        val chartWidth = size.width
        val chartHeight = size.height
        val leftPadding = 60f
        val bottomPadding = 40f
        val topPadding = 30f
        val rightPadding = 16f

        val drawWidth = chartWidth - leftPadding - rightPadding
        val drawHeight = chartHeight - topPadding - bottomPadding
        val barWidth = drawWidth / 12f * 0.5f
        val barSpacing = drawWidth / 12f

        // 绘制Y轴网格线和标签
        val gridLines = 4
        for (i in 0..gridLines) {
            val y = topPadding + drawHeight - (drawHeight * i / gridLines)
            val value = chartMax * i / gridLines

            // 网格线
            drawLine(
                color = Color.LightGray.copy(alpha = 0.5f),
                start = Offset(leftPadding, y),
                end = Offset(chartWidth - rightPadding, y),
                strokeWidth = 1f
            )

            // Y轴标签
            val label = if (value >= 10000) {
                "${(value / 10000).toInt()}万"
            } else {
                numberFormat.format(value.toLong())
            }
            drawContext.canvas.nativeCanvas.drawText(
                label,
                leftPadding - 8f,
                y + 4f,
                android.graphics.Paint().apply {
                    textSize = 22f
                    this.color = android.graphics.Color.GRAY
                    textAlign = android.graphics.Paint.Align.RIGHT
                }
            )
        }

        // 绘制柱状图和折线
        val points = mutableListOf<Offset>()

        data.forEachIndexed { index, item ->
            val barX = leftPadding + barSpacing * index + barSpacing / 2f - barWidth / 2f
            val barHeight = if (chartMax > 0) {
                (item.salaryAmount / chartMax * drawHeight).toFloat()
            } else 0f
            val barY = topPadding + drawHeight - barHeight

            val centerX = leftPadding + barSpacing * index + barSpacing / 2f
            val topY = barY
            points.add(Offset(centerX, topY))

            // 绘制柱子
            drawRect(
                color = barColor.copy(alpha = 0.8f),
                topLeft = Offset(barX, barY),
                size = androidx.compose.ui.geometry.Size(barWidth, barHeight)
            )

            // X轴标签
            drawContext.canvas.nativeCanvas.drawText(
                item.monthLabel,
                centerX,
                topPadding + drawHeight + 30f,
                android.graphics.Paint().apply {
                    textSize = 24f
                    this.color = android.graphics.Color.DKGRAY
                    textAlign = android.graphics.Paint.Align.CENTER
                }
            )

            // 柱子上方显示金额
            if (item.salaryAmount > 0) {
                val amountText = if (item.salaryAmount >= 10000) {
                    "${(item.salaryAmount / 10000).toInt()}万"
                } else {
                    numberFormat.format(item.salaryAmount.toLong())
                }
                drawContext.canvas.nativeCanvas.drawText(
                    amountText,
                    centerX,
                    barY - 6f,
                    android.graphics.Paint().apply {
                        textSize = 20f
                        this.color = android.graphics.Color.DKGRAY
                        textAlign = android.graphics.Paint.Align.CENTER
                        isFakeBoldText = true
                    }
                )
            }

            // 环比增长率
            if (item.growthRate != null && item.salaryAmount > 0) {
                val growthText = if (item.growthRate >= 0) {
                    "+${String.format("%.1f", item.growthRate)}%"
                } else {
                    "${String.format("%.1f", item.growthRate)}%"
                }
                val growthColor = if (item.growthRate >= 0) growthUpColor else growthDownColor
                drawContext.canvas.nativeCanvas.drawText(
                    growthText,
                    centerX,
                    barY - 24f,
                    android.graphics.Paint().apply {
                        textSize = 18f
                        this.color = growthColor.toArgb()
                        textAlign = android.graphics.Paint.Align.CENTER
                    }
                )
            }
        }

        // 绘制折线连接各柱顶端
        if (points.size >= 2) {
            val path = Path()
            path.moveTo(points[0].x, points[0].y)
            for (i in 1 until points.size) {
                path.lineTo(points[i].x, points[i].y)
            }
            drawPath(
                path = path,
                color = lineColor,
                style = Stroke(width = 3f)
            )

            // 绘制数据点
            points.forEach { point ->
                drawCircle(
                    color = lineColor,
                    radius = 6f,
                    center = point
                )
                drawCircle(
                    color = Color.White,
                    radius = 3f,
                    center = point
                )
            }
        }
    }
}

@Composable
fun MonthlyDetailCard(data: MonthlySalaryData) {
    val isCurrentMonth = data.month == java.util.Calendar.getInstance().get(java.util.Calendar.MONTH) + 1
    val numberFormat = remember { NumberFormat.getNumberInstance(Locale.getDefault()) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isCurrentMonth)
                MaterialTheme.colorScheme.primaryContainer
            else
                MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = data.monthLabel,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = if (isCurrentMonth) FontWeight.Bold else FontWeight.Normal
                )
                if (isCurrentMonth) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "本月",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "¥${numberFormat.format(data.salaryAmount.toLong())}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (data.salaryAmount > 0) MaterialTheme.colorScheme.onSurface
                    else MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (data.growthRate != null) {
                    val growthColor = if (data.growthRate >= 0)
                        Color(0xFF4CAF50)
                    else
                        Color(0xFFF44336)
                    val growthText = if (data.growthRate >= 0) {
                        "↑ ${String.format("%.1f", data.growthRate)}%"
                    } else {
                        "↓ ${String.format("%.1f", kotlin.math.abs(data.growthRate))}%"
                    }
                    Text(
                        text = growthText,
                        style = MaterialTheme.typography.bodySmall,
                        color = growthColor
                    )
                } else {
                    Text(
                        text = "基准月",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun SalaryDayPickerDialog(
    currentDay: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("选择工资日") },
        text = {
            Column {
                Text("请选择每月发工资的日期：")
                Spacer(modifier = Modifier.height(16.dp))
                // 显示4行，每行8个按钮
                for (row in 0..3) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        for (col in 0..7) {
                            val day = row * 8 + col + 1
                            if (day <= 31) {
                                FilterChip(
                                    selected = day == currentDay,
                                    onClick = { onSelect(day) },
                                    label = { Text("$day") },
                                    modifier = Modifier.padding(2.dp)
                                )
                            } else {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}

// 扩展函数：将Compose Color转为Android int color
fun Color.toArgb(): Int {
    return android.graphics.Color.argb(
        (alpha * 255).toInt(),
        (red * 255).toInt(),
        (green * 255).toInt(),
        (blue * 255).toInt()
    )
}
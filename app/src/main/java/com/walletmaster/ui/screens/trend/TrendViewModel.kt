package com.walletmaster.ui.screens.trend

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.walletmaster.data.repository.WalletRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar

data class MonthlySalaryData(
    val month: Int,              // 1-12
    val monthLabel: String,      // "1月"
    val salaryAmount: Double,    // 工资日收入金额
    val growthRate: Double?      // 环比增长率，第一个月为null
)

class TrendViewModel(private val repository: WalletRepository) : ViewModel() {

    private val _monthlyData = MutableStateFlow<List<MonthlySalaryData>>(emptyList())
    val monthlyData: StateFlow<List<MonthlySalaryData>> = _monthlyData.asStateFlow()

    private val _salaryDay = MutableStateFlow(10) // 默认工资日10号
    val salaryDay: StateFlow<Int> = _salaryDay.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    init {
        loadTrendData()
    }

    fun setSalaryDay(day: Int) {
        _salaryDay.value = day
        loadTrendData()
    }

    fun loadTrendData() {
        viewModelScope.launch {
            _isLoading.value = true
            try {
                val calendar = Calendar.getInstance()
                val currentYear = calendar.get(Calendar.YEAR)
                val salaryDay = _salaryDay.value

                val monthlyList = mutableListOf<MonthlySalaryData>()

                for (month in 0..11) {
                    // 计算当月工资日的时间戳
                    calendar.set(currentYear, month, 1, 0, 0, 0)
                    calendar.set(Calendar.MILLISECOND, 0)

                    // 工资日
                    calendar.set(Calendar.DAY_OF_MONTH, salaryDay)
                    val salaryDate = calendar.timeInMillis

                    // 搜索窗口：工资日前后各3天
                    calendar.timeInMillis = salaryDate
                    calendar.add(Calendar.DAY_OF_MONTH, -3)
                    val windowStart = calendar.timeInMillis

                    calendar.timeInMillis = salaryDate
                    calendar.add(Calendar.DAY_OF_MONTH, 3)
                    calendar.set(Calendar.HOUR_OF_DAY, 23)
                    calendar.set(Calendar.MINUTE, 59)
                    calendar.set(Calendar.SECOND, 59)
                    val windowEnd = calendar.timeInMillis

                    // 查询该窗口内的收入交易
                    val incomeTransactions = repository.getIncomeTransactionsInRange(windowStart, windowEnd)

                    // 找最接近工资日的交易，取金额最大的
                    val salaryAmount = if (incomeTransactions.isNotEmpty()) {
                        // 按与工资日的时间差排序，取最近的
                        incomeTransactions.minByOrNull {
                            kotlin.math.abs(it.date - salaryDate)
                        }?.amount ?: 0.0
                    } else {
                        0.0
                    }

                    monthlyList.add(
                        MonthlySalaryData(
                            month = month + 1,
                            monthLabel = "${month + 1}月",
                            salaryAmount = salaryAmount
                        )
                    )
                }

                // 计算环比增长率
                val result = monthlyList.mapIndexed { index, data ->
                    if (index == 0) {
                        data.copy(growthRate = null)
                    } else {
                        val prevAmount = monthlyList[index - 1].salaryAmount
                        val growthRate = if (prevAmount > 0) {
                            ((data.salaryAmount - prevAmount) / prevAmount) * 100
                        } else if (data.salaryAmount > 0) {
                            null // 上月为0，无法计算增长率
                        } else {
                            0.0
                        }
                        data.copy(growthRate = growthRate)
                    }
                }

                _monthlyData.value = result
            } finally {
                _isLoading.value = false
            }
        }
    }

    class Factory(private val repository: WalletRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return TrendViewModel(repository) as T
        }
    }
}
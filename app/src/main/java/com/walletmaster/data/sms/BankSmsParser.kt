package com.walletmaster.data.sms

import android.util.Log

/**
 * 银行短信解析结果
 */
data class ParsedSms(
    val bankName: String,           // 识别的银行名称
    val cardTail: String,           // 银行卡尾号
    val currentBalance: Double,     // 当前余额
    val transactionAmount: Double?, // 交易金额（可为null，如果短信只显示余额）
    val isIncome: Boolean?,         // 是否为收入（可为null）
    val isExpense: Boolean?,        // 是否为支出（可为null）
    val transactionNote: String?    // 交易摘要
)

/**
 * 银行短信解析器
 *
 * 余额提取原则：
 * - 短信中可能出现「原余额」「交易金额」「可用额度」等多个数字，不能取第一个「余额」
 * - 优先识别「当前/可用/账户/现/交易后余额」，同优先级下取最后一次出现
 * - 排除「余额变动」「原余额」「可用额度」等误匹配
 */
object BankSmsParser {

    private const val TAG = "BankSmsParser"

    private val bankRules = listOf(
        BankRule(listOf("工商银行", "工行", "ICBC")),
        BankRule(listOf("建设银行", "建行", "CCB")),
        BankRule(listOf("农业银行", "农行", "ABC")),
        BankRule(listOf("中国银行", "中行", "BOC")),
        BankRule(listOf("招商银行", "招行", "CMB")),
        BankRule(listOf("交通银行", "交行", "BOCOM")),
        BankRule(listOf("邮储银行", "邮政", "PSBC")),
        BankRule(listOf("中信银行", "中信", "CITIC")),
        BankRule(listOf("浦发银行", "浦发", "SPDB")),
        BankRule(listOf("光大银行", "光大", "CEB")),
        BankRule(listOf("民生银行", "民生", "CMBC")),
        BankRule(listOf("兴业银行", "兴业", "CIB")),
        BankRule(listOf("平安银行", "平安", "PAB")),
        BankRule(listOf("广发银行", "广发", "CGB")),
        BankRule(listOf("华夏银行", "华夏", "HXB")),
        BankRule(listOf("银行"))
    )

    private val CARD_TAIL_PATTERN = Regex("(?:尾号|账户|账号|卡号|卡末四位|后四位|账户\\()(\\d{4})\\)?")

    private val HIGH_PRIORITY_BALANCE_PATTERN = Regex(
        "(?:当前|现|交易后|账户|可用|结余)余额(?:为|是|:|：)?([\\d\\.，,]+)(?:元|。|，|,|；|;|！|!|？|\\?|\\)|\\s|$)"
    )

    private val NORMAL_BALANCE_PATTERN = Regex(
        "(?<![原])余额(?!变动)([\\d\\.，,]+)(?:元|。|，|,|；|;|！|!|？|\\?|\\)|\\s|$)"
    )

    private val INCOME_AMOUNT_PATTERN = Regex(
        "(?:收入|存入|转入|汇入|到账|入账|收款|退款)(?:[^\\d]{0,12})([\\d\\.，,]+)(?:元|。|，|,|；|;|！|!|？|\\?|\\)|\\s|$)"
    )

    private val EXPENSE_AMOUNT_PATTERN = Regex(
        "(?:支出|消费|扣款|取款|转出|支付|缴费|付款|转账)(?:[^\\d]{0,12})([\\d\\.，,]+)(?:元|。|，|,|；|;|！|!|？|\\?|\\)|\\s|$)"
    )

    fun parse(sender: String, body: String): ParsedSms? {
        Log.d(TAG, "========== 开始解析短信 ==========")
        Log.d(TAG, "发送者: $sender")
        Log.d(TAG, "短信内容: $body")

        val cleaned = normalize(body)
        Log.d(TAG, "清理后内容: $cleaned")

        val matchedRule = bankRules.firstOrNull { rule ->
            rule.keywords.any { keyword ->
                sender.contains(keyword, ignoreCase = true) ||
                    cleaned.contains(keyword, ignoreCase = true)
            }
        } ?: run {
            Log.w(TAG, "未匹配到任何银行规则，解析失败")
            return null
        }

        Log.d(TAG, "匹配到银行规则: ${matchedRule.keywords.first()}")

        val cardTail = extractCardTail(cleaned) ?: run {
            Log.w(TAG, "未识别到卡号尾号")
            return null
        }

        val balance = extractBalance(cleaned) ?: run {
            Log.w(TAG, "未识别到有效余额")
            return null
        }

        val (transactionAmount, isIncome, isExpense) = extractTransaction(cleaned)
        val bankName = if (matchedRule.keywords.first() == "银行") {
            extractBankNameFromContent(cleaned) ?: "银行"
        } else {
            matchedRule.keywords.first()
        }

        val parsed = ParsedSms(
            bankName = bankName,
            cardTail = cardTail,
            currentBalance = balance,
            transactionAmount = transactionAmount,
            isIncome = isIncome,
            isExpense = isExpense,
            transactionNote = extractTransactionNote(cleaned)
        )

        Log.d(TAG, "========== 解析完成 ==========")
        Log.d(TAG, "最终结果: 银行=${parsed.bankName}, 尾号=${parsed.cardTail}, 余额=${parsed.currentBalance}, 交易金额=${parsed.transactionAmount}")
        return parsed
    }

    private fun normalize(text: String): String {
        return text
            .replace(" ", "")
            .replace("（", "(")
            .replace("）", ")")
    }

    private fun extractCardTail(text: String): String? {
        return CARD_TAIL_PATTERN.find(text)?.let { match ->
            match.groupValues[1]
        }
    }

    /**
     * 从短信中提取最终账户余额。
     * 同优先级下取最后一次出现，避免误取「原余额」或交易前的余额。
     */
    internal fun extractBalance(text: String): Double? {
        val candidates = mutableListOf<Pair<Int, Double>>()

        HIGH_PRIORITY_BALANCE_PATTERN.findAll(text).forEach { match ->
            if (isCreditLimitContext(text, match.range)) return@forEach
            parseAmount(match.groupValues[1])?.let { amount ->
                candidates.add(3 to amount)
            }
        }

        NORMAL_BALANCE_PATTERN.findAll(text).forEach { match ->
            if (isCreditLimitContext(text, match.range)) return@forEach
            parseAmount(match.groupValues[1])?.let { amount ->
                candidates.add(2 to amount)
            }
        }

        if (candidates.isEmpty()) {
            Log.w(TAG, "未找到任何余额候选")
            return null
        }

        val maxPriority = candidates.maxOf { it.first }
        val selected = candidates.filter { it.first == maxPriority }.last().second
        Log.d(TAG, "余额候选: $candidates, 选中: $selected")
        return selected
    }

    private fun isCreditLimitContext(text: String, matchRange: IntRange): Boolean {
        val start = (matchRange.first - 6).coerceAtLeast(0)
        val prefix = text.substring(start, matchRange.first)
        return prefix.contains("额度")
    }

    private fun extractTransaction(text: String): Triple<Double?, Boolean?, Boolean?> {
        val incomeMatch = INCOME_AMOUNT_PATTERN.find(text)
        val expenseMatch = EXPENSE_AMOUNT_PATTERN.find(text)

        val incomeAmount = incomeMatch?.let { parseAmount(it.groupValues[1]) }
        val expenseAmount = expenseMatch?.let { parseAmount(it.groupValues[1]) }

        return when {
            incomeAmount != null && expenseAmount == null ->
                Triple(incomeAmount, true, false)
            expenseAmount != null && incomeAmount == null ->
                Triple(expenseAmount, false, true)
            incomeAmount != null && expenseAmount != null -> {
                val incomeIndex = incomeMatch!!.range.first
                val expenseIndex = expenseMatch!!.range.first
                if (incomeIndex <= expenseIndex) {
                    Triple(incomeAmount, true, false)
                } else {
                    Triple(expenseAmount, false, true)
                }
            }
            else -> Triple(null, null, null)
        }
    }

    private fun extractTransactionNote(text: String): String? {
        val merchantPatterns = listOf(
            Regex("(?:在|向|给)([\\u4e00-\\u9fa5a-zA-Z0-9（）()]+?)(?:消费|支付|转账|汇款|存入)"),
            Regex("([\\u4e00-\\u9fa5a-zA-Z]+?)(?:消费|支付|转账)"),
            Regex("【([^】]+)】")
        )
        for (pattern in merchantPatterns) {
            val match = pattern.find(text)
            if (match != null && match.groupValues.size >= 2) {
                return match.groupValues[1].take(20)
            }
        }
        return null
    }

    private fun extractBankNameFromContent(content: String): String? {
        val bankPatterns = listOf(
            "工商银行" to listOf("工商银行", "工行", "ICBC"),
            "建设银行" to listOf("建设银行", "建行", "CCB"),
            "农业银行" to listOf("农业银行", "农行", "ABC"),
            "中国银行" to listOf("中国银行", "中行", "BOC"),
            "招商银行" to listOf("招商银行", "招行", "CMB"),
            "交通银行" to listOf("交通银行", "交行", "BOCOM"),
            "邮储银行" to listOf("邮储银行", "邮政", "PSBC"),
            "中信银行" to listOf("中信银行", "中信", "CITIC"),
            "浦发银行" to listOf("浦发银行", "浦发", "SPDB"),
            "光大银行" to listOf("光大银行", "光大", "CEB"),
            "民生银行" to listOf("民生银行", "民生", "CMBC"),
            "兴业银行" to listOf("兴业银行", "兴业", "CIB"),
            "平安银行" to listOf("平安银行", "平安", "PAB"),
            "广发银行" to listOf("广发银行", "广发", "CGB"),
            "华夏银行" to listOf("华夏银行", "华夏", "HXB")
        )

        for ((bankName, keywords) in bankPatterns) {
            for (keyword in keywords) {
                if (content.contains(keyword, ignoreCase = true)) {
                    return bankName
                }
            }
        }
        return null
    }

    internal fun parseAmount(raw: String): Double? {
        return try {
            raw.trim()
                .replace("，", ",")
                .replace(",", "")
                .toDoubleOrNull()
        } catch (_: Exception) {
            null
        }
    }

    private data class BankRule(
        val keywords: List<String>
    )
}

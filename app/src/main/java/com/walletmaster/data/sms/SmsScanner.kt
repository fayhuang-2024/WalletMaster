package com.walletmaster.data.sms

import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.Telephony
import android.util.Log
import com.walletmaster.data.database.entity.Account
import com.walletmaster.data.database.entity.AccountType

/**
 * 短信扫描结果 —— 发现的一张银行卡
 */
data class ScanResult(
    val bankName: String,           // 银行名称
    val cardTail: String,           // 卡号尾号（后4位）
    val latestBalance: Double,      // 最新余额（取自最新一条短信）
    val smsCount: Int,              // 该卡相关的短信数量
    val latestSmsDate: Long,        // 最新一条短信的时间
    val latestSmsBody: String,      // 最新一条短信内容（摘要）
    val existingAccountId: Long? = null, // 已存在账户的ID（如果已添加）
    val existingBalance: Double? = null  // 已存在账户的当前余额
) {
    val alreadyAdded: Boolean get() = existingAccountId != null
    val needsUpdate: Boolean get() = alreadyAdded && existingBalance != latestBalance
}

/**
 * 内部使用：带日期的解析结果
 */
private data class ScannedSms(
    val bankName: String,
    val cardTail: String,
    val currentBalance: Double,
    val transactionAmount: Double?,
    val isIncome: Boolean?,
    val isExpense: Boolean?,
    val smsDate: Long
)

/**
 * 短信扫描器
 *
 * 核心原则：以卡号尾号（后4位）为唯一标识分组，银行名称通过组内投票决定。
 *
 * 扫描手机短信收件箱，自动发现银行卡：
 * 1. 读取所有短信，用 BankSmsParser 解析
 * 2. 按「卡号尾号」分组（同一张卡的所有短信归为一组）
 * 3. 银行名称取组内出现最多的具体银行名（排除通用"银行"）
 * 4. 取最新一条短信的余额作为该卡当前余额
 * 5. 检查是否已添加到用户账户中
 */
object SmsScanner {

    private const val TAG = "SmsScanner"

    /**
     * 执行扫描
     */
    suspend fun scan(
        context: Context,
        existingAccounts: List<Account> = emptyList(),
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): List<ScanResult> {
        Log.d(TAG, "========== 开始扫描短信 ==========")
        
        // 分组键：只用卡号尾号，确保同一张卡的所有短信归为一组
        val groupMap = mutableMapOf<String, MutableList<ScannedSms>>()

        val uri: Uri = Telephony.Sms.Inbox.CONTENT_URI
        val projection = arrayOf(
            Telephony.Sms.ADDRESS,
            Telephony.Sms.BODY,
            Telephony.Sms.DATE
        )

        var cursor: Cursor? = null
        try {
            cursor = context.contentResolver.query(
                uri, projection, null, null, "date DESC"
            ) ?: return emptyList()

            val total = cursor.count
            Log.d(TAG, "短信总数: $total")
            var current = 0

            while (cursor.moveToNext()) {
                current++
                if (current % 50 == 0) {
                    onProgress(current, total)
                }

                val sender = cursor.getString(0) ?: continue
                val body = cursor.getString(1) ?: continue
                val date = cursor.getLong(2)

                val parsed = BankSmsParser.parse(sender, body) ?: continue

                // 按卡号尾号分组
                val groupKey = parsed.cardTail
                
                Log.d(TAG, "短信 #$current 解析成功: 银行=${parsed.bankName}, 尾号=${parsed.cardTail}, 余额=${parsed.currentBalance}, 分组键=$groupKey")

                val group = groupMap.getOrPut(groupKey) { mutableListOf() }
                group.add(
                    ScannedSms(
                        bankName = parsed.bankName,
                        cardTail = parsed.cardTail,
                        currentBalance = parsed.currentBalance,
                        transactionAmount = parsed.transactionAmount,
                        isIncome = parsed.isIncome,
                        isExpense = parsed.isExpense,
                        smsDate = date
                    )
                )
            }

            onProgress(total, total)
        } finally {
            cursor?.close()
        }

        Log.d(TAG, "分组完成: 共 ${groupMap.size} 个分组")
        
        // 对每个分组，取最新余额 + 最佳银行名称
        val results = groupMap.map { (cardTail, smsList) ->
            val smsCount = smsList.size

            Log.d(TAG, "处理卡尾号=$cardTail, 共 $smsCount 条短信")

            // 取日期最新的一条，余额以最新时间为准
            val latest = smsList.maxByOrNull { it.smsDate }!!
            
            Log.d(TAG, "  最新短信: 日期=${latest.smsDate}, 余额=${latest.currentBalance}, 银行=${latest.bankName}")

            // 银行名称：取组内出现最多的具体银行名（排除通用"银行"）
            val bestBankName = resolveBestBankName(smsList)
            Log.d(TAG, "  最佳银行名称: $bestBankName")
            
            // 检查是否已添加并记录现有余额
            val existingAccount = findExistingAccount(existingAccounts, cardTail)

            ScanResult(
                bankName = bestBankName,
                cardTail = cardTail,
                latestBalance = latest.currentBalance,
                smsCount = smsCount,
                latestSmsDate = latest.smsDate,
                latestSmsBody = formatSmsPreview(latest),
                existingAccountId = existingAccount?.id,
                existingBalance = existingAccount?.balance
            )
        }
            .filter { it.smsCount > 0 }
            .sortedByDescending { it.smsCount }
        
        Log.d(TAG, "扫描完成: 共发现 ${results.size} 张银行卡")
        results.forEach { result ->
            Log.d(TAG, "  结果: 银行=${result.bankName}, 尾号=${result.cardTail}, 余额=${result.latestBalance}, 已添加=${result.alreadyAdded}, 需更新=${result.needsUpdate}")
        }
        
        return results
    }

    /**
     * 从组内多条短信中解析出最佳银行名称
     * 优先取出现最多的具体银行名，排除通用"银行"
     */
    private fun resolveBestBankName(smsList: List<ScannedSms>): String {
        val nameCounts = smsList
            .map { it.bankName }
            .filter { it != "银行" }
            .groupingBy { it }
            .eachCount()

        if (nameCounts.isNotEmpty()) {
            return nameCounts.maxByOrNull { it.value }!!.key
        }

        // 所有都是通用"银行"，取第一个非空的
        return smsList.firstOrNull()?.bankName ?: "银行"
    }

    /**
     * 查找已存在的银行卡账户（仅按卡号尾号匹配）
     */
    private fun findExistingAccount(
        accounts: List<Account>,
        cardTail: String
    ): Account? {
        return accounts.find { account ->
            account.type == AccountType.BANK_CARD &&
            account.cardNumber.takeLast(4) == cardTail
        }
    }

    private fun formatSmsPreview(sms: ScannedSms): String {
        val sb = StringBuilder()
        sb.append("尾号${sms.cardTail}")
        if (sms.transactionAmount != null) {
            if (sms.isIncome == true) {
                sb.append(" 收入${sms.transactionAmount}元")
            } else if (sms.isExpense == true) {
                sb.append(" 支出${sms.transactionAmount}元")
            }
        }
        sb.append(" 余额${sms.currentBalance}元")
        return sb.toString()
    }
}

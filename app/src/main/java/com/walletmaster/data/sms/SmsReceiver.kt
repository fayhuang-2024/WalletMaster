package com.walletmaster.data.sms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony
import android.util.Log
import com.walletmaster.WalletMasterApp
import com.walletmaster.data.database.entity.AccountType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 短信广播接收器
 *
 * 监听系统收到的短信，自动识别银行短信并：
 * 1. 匹配用户已添加的银行卡（通过卡号尾号匹配）
 * 2. 直接用短信中的余额覆盖账户余额（短信余额是交易后的真实余额）
 *
 * 设计原则：
 * - 短信只负责更新余额，不创建交易记录
 * - 交易记录由用户手动记账产生
 * - 避免短信和手动记账同时影响余额导致重复计算
 */
class SmsReceiver : BroadcastReceiver() {

    companion object {
        private const val TAG = "SmsReceiver"
        // 去重：记住最近一条短信的哈希，防止重复处理
        private const val MAX_DEDUP_HISTORY = 10
        private val recentSmsHashes = LinkedHashSet<Int>(MAX_DEDUP_HISTORY)
    }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        if (!SmsMonitorPrefs.isEnabled(context)) return

        val messages = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        for (message in messages) {
            val sender = message.originatingAddress ?: continue
            val body = message.messageBody ?: continue

            // 去重：相同内容的短信只处理一次
            val hash = body.hashCode()
            var isDuplicate = false
            synchronized(recentSmsHashes) {
                if (hash in recentSmsHashes) {
                    isDuplicate = true
                } else {
                    // 限制去重历史大小
                    if (recentSmsHashes.size >= MAX_DEDUP_HISTORY) {
                        val iterator = recentSmsHashes.iterator()
                        iterator.next()
                        iterator.remove()
                    }
                    recentSmsHashes.add(hash)
                }
            }

            if (isDuplicate) {
                Log.d(TAG, "跳过重复短信: ${body.take(30)}...")
                continue
            }

            val parsed = BankSmsParser.parse(sender, body) ?: continue

            Log.d(TAG, "识别到银行短信: 银行=${parsed.bankName}, 尾号=${parsed.cardTail}, 余额=${parsed.currentBalance}")

            // 在后台线程处理
            CoroutineScope(Dispatchers.IO).launch {
                processSms(context, parsed)
            }
        }
    }

    private suspend fun processSms(context: Context, parsed: ParsedSms) {
        Log.d(TAG, "========== 处理短信 ==========")
        Log.d(TAG, "解析结果: 银行=${parsed.bankName}, 尾号=${parsed.cardTail}, 余额=${parsed.currentBalance}")
        
        val app = context.applicationContext as WalletMasterApp
        val repository = app.repository

        // 通过卡号尾号匹配用户的银行卡
        val accounts = repository.getAllAccountsSnapshot()
        Log.d(TAG, "当前账户列表: ${accounts.map { "${it.name}(尾号${it.cardNumber.takeLast(4)})" }}")
        
        val matchedAccount = accounts.find { account ->
            account.type == AccountType.BANK_CARD &&
            account.cardNumber.isNotEmpty() &&
            account.cardNumber.takeLast(4) == parsed.cardTail
        }

        if (matchedAccount == null) {
            Log.d(TAG, "未找到匹配的银行卡: 尾号=${parsed.cardTail}")
            return
        }

        Log.d(TAG, "匹配到账户: ${matchedAccount.name}, 当前余额=${matchedAccount.balance}")

        // 直接用短信中的余额覆盖账户余额
        // 短信余额是交易后的真实余额，作为权威数据源
        val oldBalance = matchedAccount.balance
        val newBalance = parsed.currentBalance
        
        if (oldBalance == newBalance) {
            Log.d(TAG, "余额未变化，跳过更新")
            return
        }
        
        repository.updateAccountBalanceDirectly(matchedAccount.id, newBalance)
        
        Log.d(TAG, "余额更新: $oldBalance → $newBalance (来自短信)")
        Log.d(TAG, "已更新账户[${matchedAccount.name}]余额: $newBalance")

        SmsMonitorPrefs.setLastSmsTime(context, System.currentTimeMillis())
    }
}
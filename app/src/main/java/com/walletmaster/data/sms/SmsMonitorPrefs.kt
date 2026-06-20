package com.walletmaster.data.sms

import android.content.Context
import android.content.SharedPreferences

/**
 * 短信监听开关配置
 */
object SmsMonitorPrefs {

    private const val PREFS_NAME = "sms_monitor_prefs"
    private const val KEY_ENABLED = "sms_monitor_enabled"
    private const val KEY_AUTO_RECORD = "auto_record_transaction"
    private const val KEY_LAST_SMS_TIME = "last_sms_time"

    private fun getPrefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun isEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_ENABLED, true)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun isAutoRecordEnabled(context: Context): Boolean {
        return getPrefs(context).getBoolean(KEY_AUTO_RECORD, true)
    }

    fun setAutoRecord(context: Context, enabled: Boolean) {
        getPrefs(context).edit().putBoolean(KEY_AUTO_RECORD, enabled).apply()
    }

    fun getLastSmsTime(context: Context): Long {
        return getPrefs(context).getLong(KEY_LAST_SMS_TIME, 0)
    }

    fun setLastSmsTime(context: Context, time: Long) {
        getPrefs(context).edit().putLong(KEY_LAST_SMS_TIME, time).apply()
    }
}
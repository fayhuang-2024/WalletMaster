package com.walletmaster.data.sms

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class BankSmsParserTest {

    @Test
    fun `extractBalance uses last balance not original balance`() {
        val text = "【余额变动】您尾号1234账户原余额25000.00元,消费20000.00元,当前余额5000.00元"
        assertEquals(5000.0, BankSmsParser.extractBalance(text.replace(" ", ""))!!, 0.001)
    }

    @Test
    fun `extractBalance ignores credit limit`() {
        val text = "【工商银行】尾号1234消费100.00元,可用额度25000.00元,当前余额5000.00元"
        assertEquals(5000.0, BankSmsParser.extractBalance(text)!!, 0.001)
    }

    @Test
    fun `parse prefers transaction amount over balance for transaction field`() {
        val sms = "【余额变动】【工商银行】您尾号1234账户12月21日消费20000.00元,当前余额5000.00元"
        val parsed = BankSmsParser.parse("95588", sms)
        assertNotNull(parsed)
        assertEquals(5000.0, parsed!!.currentBalance, 0.001)
        assertEquals(20000.0, parsed.transactionAmount!!, 0.001)
    }

    @Test
    fun `parse ignores balance change header`() {
        val sms = "【中国银行】余额变动提醒:您尾号5678的账户于12月01日收入5000.00元,余额5000.00元"
        val parsed = BankSmsParser.parse("95566", sms)
        assertNotNull(parsed)
        assertEquals(5000.0, parsed!!.currentBalance, 0.001)
    }

    @Test
    fun `parse returns null when no card tail`() {
        assertNull(BankSmsParser.parse("95588", "余额5000.00元"))
    }

    @Test
    fun `parse supports account prefix for card tail`() {
        val sms = "【建设银行】您账户5121于06月20日21:18支出34元,可用余额5029.98元。"
        val parsed = BankSmsParser.parse("95533", sms)
        assertNotNull(parsed)
        assertEquals("5121", parsed!!.cardTail)
        assertEquals(5029.98, parsed.currentBalance, 0.001)
    }

    @Test
    fun `parse supports CMB comma terminator`() {
        val sms = "【招商银行】您账户8605于6月12日他行实时转入人民币8000.00，余额8030.20，付方黄飞"
        val parsed = BankSmsParser.parse("95555", sms)
        assertNotNull(parsed)
        assertEquals("8605", parsed!!.cardTail)
        assertEquals(8030.20, parsed.currentBalance, 0.001)
    }

    @Test
    fun `parse supports period as balance terminator`() {
        val sms = "【中国农业银行】您尾号9474账户03月08日08:55交易人民币-35.00，余额798.10。"
        val parsed = BankSmsParser.parse("95599", sms)
        assertNotNull(parsed)
        assertEquals("9474", parsed!!.cardTail)
        assertEquals(798.10, parsed.currentBalance, 0.001)
    }

    @Test
    fun `parseAmount supports thousand separators`() {
        assertEquals(1234567.89, BankSmsParser.parseAmount("1,234,567.89"))
        assertEquals(5000.0, BankSmsParser.parseAmount("5,000.00"))
    }
}

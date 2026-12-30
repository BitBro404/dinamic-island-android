package com.d4viddf.hyperbridge.service.payment

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PaymentNoticeTest {
    private val wallet = "com.google.android.apps.walletnfcrel"

    @Test
    fun onlyWalletPurchaseChannelIsAPayment() {
        assertTrue(PaymentNotice.isPurchase(wallet, "tapandpay.transactions.low", false))
        assertFalse(PaymentNotice.isPurchase(wallet, "wallet.passes", false))
        assertFalse(PaymentNotice.isPurchase(wallet, "tapandpay.transactions.low", true))
        assertFalse(PaymentNotice.isPurchase("com.fake.wallet", "tapandpay.transactions.low", false))
    }

    @Test
    fun readsMerchantAndAmount() {
        val notice = PaymentNotice.parse("Tienda D1", "$ 25.900 con Visa •••• 1234")
        assertEquals("$ 25.900", notice.amount)
        assertTrue(notice.approved)
        assertEquals("COP 12.000", PaymentNotice.parse("Café", "COP\u00A012.000 con Visa").amount)
        assertEquals("12,50 €", PaymentNotice.parse("Café", "12,50 € con Visa").amount)
    }

    @Test
    fun cardDigitsAreNotAnAmount() {
        assertNull(PaymentNotice.parse("Tienda", "Visa •••• 1234").amount)
    }

    @Test
    fun rejectedRefundedOrUnclearIsNeverShownAsApproved() {
        assertFalse(PaymentNotice.parse("Tienda", "$ 5.000 rechazado").approved)
        assertFalse(PaymentNotice.parse("Store", "$5.00 declined").approved)
        assertFalse(PaymentNotice.parse("Tienda", "Reembolso de $ 5.000").approved)
        assertFalse(PaymentNotice.parse("Tienda", "Revisa tu tarjeta").approved)
    }
}

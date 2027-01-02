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

    private fun isMovement(text: String, packageName: String = "com.nequi.MobileApp", title: String = "Nequi", isSummary: Boolean = false) =
        PaymentNotice.isMovement(packageName, title, text, isSummary)

    @Test
    fun aMovementOfNequiIsInformed() {
        listOf("Recibiste $50.000 de Ana", "Ana te envió $ 20.000", "Enviaste $45.000 a Luis", "Pagaste $12.500 en Tienda D1",
            "Tu pago de $20.000 fue rechazado", "Recarga de $10.000 exitosa").forEach { assertTrue(it, isMovement(it)) }
        assertEquals("$50.000", PaymentNotice.parse("Nequi", "Recibiste $50.000 de Ana").amount)
        assertFalse(PaymentNotice.parse("Nequi", "Tu pago de $20.000 fue rechazado").approved)
    }

    @Test
    fun anAdOrAnotherAppIsNotAMovement() {
        listOf("Gana $50.000 invitando a tus amigos", "Recibiste un cupo de hasta $500.000", "¿Ya pagaste los $20.000?", "Ana te pidió $20.000",
            "Recibiste un mensaje", "Paga tus recibos desde $1.000").forEach { assertFalse(it, isMovement(it)) }
        listOf("com.whatsapp", "com.google.android.gm", "com.google.android.apps.messaging", "com.nequi.MobileApp.fake").forEach {
            assertFalse(it, isMovement("Recibiste $50.000 de Ana", packageName = it))
        }
        assertFalse(isMovement("Recibiste $50.000 de Ana", isSummary = true))
    }

    @Test
    fun theOtherWalletsAreInformedAndTheBankIsNot() {
        val wallets = listOf("com.nu.production", "com.davivienda.daviplataapp", "com.avalsolucionesdigitalessa.dale_app_embedded",
            "co.com.lulobank.production", "com.mercadopago.wallet", "com.paypal.android.p2pmobile")
        wallets.forEach {
            assertTrue(it, isMovement("Recibiste $50.000 de Ana", packageName = it))
            assertFalse(it, isMovement("Pide tu préstamo de $500.000", packageName = it))
        }
        assertFalse(isMovement("Recibiste $50.000 de Ana", packageName = "com.davivienda.daviviendaapp"))
    }

    @Test
    fun onlyAClearRefusalIsRejected() {
        listOf("Tu pago de $20.000 fue rechazado", "$5.00 declined", "Tu compra de $ 5.000 falló", "No se pudo pagar $ 5.000", "Payment of $5.00 failed")
            .forEach { assertTrue(it, PaymentNotice.parse("Nequi", it).rejected) }
        listOf("Recibiste $50.000 de Ana", "Reembolso de $ 5.000", "Pago de $ 5.000 pendiente", "Pagaste $12.500 en Falabella", "Revisa tu tarjeta")
            .forEach { assertFalse(it, PaymentNotice.parse("Nequi", it).rejected) }
    }
}

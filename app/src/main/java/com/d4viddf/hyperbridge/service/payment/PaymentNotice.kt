package com.d4viddf.hyperbridge.service.payment

/** What a payment that already happened says: a purchase of Google Wallet, or a movement of a digital wallet. Kept in memory only, never stored or logged. */
data class PaymentNotice(val merchant: String, val detail: String, val amount: String?, val approved: Boolean, val rejected: Boolean = false) {
    companion object {
        private const val WALLET_PACKAGE = "com.google.android.apps.walletnfcrel"
        private const val PURCHASES_CHANNEL = "tapandpay.transactions.low"

        /** They have one channel for everything, so the text tells a movement from an ad. */
        private val MOVEMENT_APPS = setOf(
            "com.nequi.MobileApp", "com.nu.production", "com.davivienda.daviplataapp", "com.avalsolucionesdigitalessa.dale_app_embedded",
            "co.com.lulobank.production", "com.mercadopago.wallet", "com.paypal.android.p2pmobile"
        )
        private val movement = Regex(
            "\\b(?:recibiste|enviaste|pagaste|compraste|transferiste|retiraste|recargaste|realizaste|hiciste|te (?:envi|transfiri|consign|pas|lleg)(?:ó|aron))(?!\\p{L})" +
                "|\\b(?:pago|compra|env[ií]o|retiro|recarga|transferencia)\\b.{0,60}(?:exitos|aprobad|rechazad|fall|realizad|recibid)",
            RegexOption.IGNORE_CASE
        )
        private val promotion = Regex("\\bgana|hasta|oferta|promo|descuent|sorteo|pr[eé]stam|regal|invita|\\?", RegexOption.IGNORE_CASE)

        private const val NUMBER = """\d[\d.,]*"""
        private const val GAP = """[\s\u00A0\u202F]?"""
        private val amountRegex = Regex(
            """(?:[A-Z]{0,3}[$€£¥]|\b[A-Z]{3})$GAP$NUMBER|$NUMBER$GAP(?:€|[A-Z]{3}\b)"""
        )
        private val notApproved = Regex(
            "rechaz|declin|denied|deneg|fall|fail|error|no se |not |n't |reembols|refund|devol|revers|cancel|pendiente|pending",
            RegexOption.IGNORE_CASE
        )

        /** A refund or a payment that waits is not approved, but it did not fail either. */
        private val refused = Regex("rechaz|declin|denied|deneg|\\bfall(?:ó|o|id)|\\bfailed|\\berror|no se pudo|could not|couldn't", RegexOption.IGNORE_CASE)

        fun isPurchase(packageName: String, channelId: String?, isGroupSummary: Boolean): Boolean =
            packageName == WALLET_PACKAGE && channelId == PURCHASES_CHANNEL && !isGroupSummary

        fun isWallet(packageName: String): Boolean = packageName == WALLET_PACKAGE

        /** Only from the app itself: anyone can write "you got $50.000" in a chat. */
        fun isMovement(packageName: String, title: String, text: String, isGroupSummary: Boolean): Boolean {
            val all = "$title\n$text"
            return packageName in MOVEMENT_APPS && !isGroupSummary && amountRegex.containsMatchIn(all) &&
                movement.containsMatchIn(all) && !promotion.containsMatchIn(all)
        }

        fun parse(title: String, text: String): PaymentNotice {
            val amount = (amountRegex.find(text) ?: amountRegex.find(title))
                ?.value?.replace('\u00A0', ' ')?.replace('\u202F', ' ')?.trimEnd('.', ',')
            // The merchant name is not checked: a shop may be called "Fallabella".
            return PaymentNotice(title, text, amount, approved = amount != null && !notApproved.containsMatchIn(text), rejected = amount != null && refused.containsMatchIn(text))
        }
    }
}

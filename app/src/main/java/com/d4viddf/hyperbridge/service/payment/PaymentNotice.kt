package com.d4viddf.hyperbridge.service.payment

/** What a Google Wallet purchase notification says. Kept in memory only, never stored or logged. */
data class PaymentNotice(val merchant: String, val detail: String, val amount: String?, val approved: Boolean) {
    companion object {
        private const val WALLET_PACKAGE = "com.google.android.apps.walletnfcrel"
        private const val PURCHASES_CHANNEL = "tapandpay.transactions.low"

        private const val NUMBER = """\d[\d.,]*"""
        private const val GAP = """[\s\u00A0\u202F]?"""
        private val amountRegex = Regex(
            """(?:[A-Z]{0,3}[$€£¥]|\b[A-Z]{3})$GAP$NUMBER|$NUMBER$GAP(?:€|[A-Z]{3}\b)"""
        )
        private val notApproved = Regex(
            "rechaz|declin|denied|deneg|fall|fail|error|no se |not |n't |reembols|refund|devol|revers|cancel|pendiente|pending",
            RegexOption.IGNORE_CASE
        )

        fun isPurchase(packageName: String, channelId: String?, isGroupSummary: Boolean): Boolean =
            packageName == WALLET_PACKAGE && channelId == PURCHASES_CHANNEL && !isGroupSummary

        fun parse(title: String, text: String): PaymentNotice {
            val amount = (amountRegex.find(text) ?: amountRegex.find(title))
                ?.value?.replace('\u00A0', ' ')?.replace('\u202F', ' ')?.trimEnd('.', ',')
            // The merchant name is not checked: a shop may be called "Fallabella".
            return PaymentNotice(title, text, amount, approved = amount != null && !notApproved.containsMatchIn(text))
        }
    }
}

package com.d4viddf.hyperbridge.service

import android.app.Notification

/** Routes, rides and orders on their way, told only by what their apps write in their notices. */
object Trip {
    /** Maps also sends likes, reviews and news, which do not stay and are not a route. */
    fun isRoute(packageName: String, category: String?, isOngoing: Boolean): Boolean =
        category == Notification.CATEGORY_NAVIGATION || isOngoing && (packageName.contains("maps") || packageName.contains("waze"))

    private val COMING = Regex("\\blleg(?:a|ará|an|ando|ada)(?!\\p{L})|camino|\\brecog|recogida|entrega|\\bfaltan?\\b|\\beta\\b|arriv(?:es|ing|al)|on (?:the|its) way|\\baway\\b|pick-?up|deliver(?:y|ing)", RegexOption.IGNORE_CASE)
    /** It is over, or it is an ad. */
    private val NOT_COMING = Regex("\\bllegó|entregado|entregó|\\bhace \\d|\\bago\\b|arrived|delivered|cancel|gratis|\\bfree\\b|oferta|descuento|promo|cupón|% ?(?:off|dto)", RegexOption.IGNORE_CASE)
    private val HOURS = Regex("(\\d{1,2})\\s?(?:h|hr|hrs|horas?|hours?)\\b(?:\\s?(?:y|and)?\\s?(\\d{1,2})\\s?(?:min|m\\b))?", RegexOption.IGNORE_CASE)
    private val MINUTES = Regex("(\\d{1,3}(?:\\s?[-–]\\s?\\d{1,3})?)\\s?min", RegexOption.IGNORE_CASE)
    private val CLOCK = Regex("\\b(?:[01]?\\d|2[0-3]):[0-5]\\d(?!\\d)")

    /** "4 min", "1 h 5 min" or "8:40": how long it takes or when it comes. Null when [text] does not say. */
    fun arrival(text: String): String? = text.split(Regex("[.!?]\\s+")).firstNotNullOfOrNull { sentence ->
        if (!COMING.containsMatchIn(sentence) || NOT_COMING.containsMatchIn(sentence)) return@firstNotNullOfOrNull null
        HOURS.find(sentence)?.let { (hours, minutes) -> listOf("$hours h", if (minutes.isEmpty()) "" else "$minutes min").joinToString(" ").trim() }
            ?: MINUTES.find(sentence)?.let { "${it.groupValues[1].replace(" ", "")} min" }
            ?: CLOCK.find(sentence)?.value
    }

    private operator fun MatchResult.component1() = groupValues[1]
    private operator fun MatchResult.component2() = groupValues[2]
}

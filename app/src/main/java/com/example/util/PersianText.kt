package com.example.util

/**
 * Converts ASCII digits to Persian digits (`۰`..`۹`) and formats integer scores
 * with Persian thousands separator (`٬`) without allocating on hot paths when avoided.
 */
object PersianText {
    private val PERSIAN_DIGITS = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun toPersianDigits(value: Int): String {
        if (value == 0) return "۰"
        val negative = value < 0
        var n = if (negative) -value.toLong() else value.toLong()
        val sb = StringBuilder(12)
        while (n > 0) {
            sb.append(PERSIAN_DIGITS[(n % 10).toInt()])
            n /= 10
        }
        if (negative) sb.append('−')
        return sb.reverse().toString()
    }

    fun formatScore(score: Int): String {
        if (score == 0) return "۰"
        val negative = score < 0
        var n = if (negative) -score.toLong() else score.toLong()
        val sb = StringBuilder(16)
        var groupCount = 0
        while (n > 0) {
            if (groupCount == 3) {
                sb.append('٬')
                groupCount = 0
            }
            sb.append(PERSIAN_DIGITS[(n % 10).toInt()])
            n /= 10
            groupCount++
        }
        if (negative) sb.append('−')
        return sb.reverse().toString()
    }

    fun comboLabel(combo: Int): String = "کمبو ×${toPersianDigits(combo)}"
}

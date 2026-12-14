package com.example.data

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale

object FormatUtils {
    private val bnMonths = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল",
        "মে", "জুন", "জুলাই", "আগস্ট",
        "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    private val bnShortMonths = listOf(
        "জানু", "ফেব্রু", "মার্চ", "এপ্রি",
        "মে", "জুন", "জুলা", "আগ",
        "সেপ্টে", "অক্টো", "নভে", "ডিসে"
    )

    private val enMonths = listOf(
        "January", "February", "March", "April",
        "May", "June", "July", "August",
        "September", "October", "November", "December"
    )

    private val enShortMonths = listOf(
        "Jan", "Feb", "Mar", "Apr",
        "May", "Jun", "Jul", "Aug",
        "Sep", "Oct", "Nov", "Dec"
    )

    fun toBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(('০'.code + (ch.code - '0'.code)).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun formatDigits(input: String, language: AppLanguage = AppLanguage.BN): String =
        if (language == AppLanguage.BN) toBengaliDigits(input) else input

    fun formatTaka(
        amount: Double,
        showSign: Boolean = false,
        language: AppLanguage = AppLanguage.BN
    ): String {
        val absVal = kotlin.math.abs(amount)
        val symbols = DecimalFormatSymbols(Locale.US)
        val pattern = if (absVal % 1.0 == 0.0) "#,##0" else "#,##0.##"
        val formatted = DecimalFormat(pattern, symbols).format(absVal)
        val localized = formatDigits(formatted, language)
        val prefix = when {
            amount < 0 -> "-৳"
            showSign && amount > 0 -> "+৳"
            else -> "৳"
        }
        return "$prefix$localized"
    }

    fun monthKeyFromMillis(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        return String.format(Locale.US, "%04d-%02d", year, month)
    }

    fun currentMonthKey(): String = monthKeyFromMillis(System.currentTimeMillis())

    fun lastSixMonthKeys(): List<String> {
        val cal = Calendar.getInstance()
        val keys = mutableListOf<String>()
        for (i in 0 until 6) {
            val c = cal.clone() as Calendar
            c.set(Calendar.DAY_OF_MONTH, 1)
            c.add(Calendar.MONTH, -i)
            val y = c.get(Calendar.YEAR)
            val m = c.get(Calendar.MONTH) + 1
            keys.add(String.format(Locale.US, "%04d-%02d", y, m))
        }
        return keys
    }

    fun formatMonthKeyBn(monthKey: String, shortLabel: Boolean = false): String =
        formatMonthKey(monthKey, AppLanguage.BN, shortLabel)

    fun formatMonthKey(
        monthKey: String,
        language: AppLanguage = AppLanguage.BN,
        shortLabel: Boolean = false
    ): String {
        val parts = monthKey.split("-")
        if (parts.size != 2) return monthKey
        val year = parts[0]
        val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
        val monthName = when {
            language == AppLanguage.BN && shortLabel -> bnShortMonths.getOrElse(monthIdx) { parts[1] }
            language == AppLanguage.BN -> bnMonths.getOrElse(monthIdx) { parts[1] }
            shortLabel -> enShortMonths.getOrElse(monthIdx) { parts[1] }
            else -> enMonths.getOrElse(monthIdx) { parts[1] }
        }
        return if (shortLabel) monthName else "$monthName ${formatDigits(year, language)}"
    }

    fun isSameDay(millisA: Long, millisB: Long): Boolean {
        val calA = Calendar.getInstance().apply { timeInMillis = millisA }
        val calB = Calendar.getInstance().apply { timeInMillis = millisB }
        return calA.get(Calendar.YEAR) == calB.get(Calendar.YEAR) &&
            calA.get(Calendar.DAY_OF_YEAR) == calB.get(Calendar.DAY_OF_YEAR)
    }

    fun isToday(millis: Long): Boolean = isSameDay(millis, System.currentTimeMillis())

    fun isYesterday(millis: Long): Boolean {
        val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
        return isSameDay(millis, yesterday.timeInMillis)
    }

    fun formatDateTimeBn(millis: Long): String = formatDateTime(millis, AppLanguage.BN)

    fun formatDateTime(millis: Long, language: AppLanguage = AppLanguage.BN): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = formatDigits(cal.get(Calendar.DAY_OF_MONTH).toString(), language)
        val hour12 = cal.get(Calendar.HOUR).let { if (it == 0) 12 else it }
        val minute = String.format(Locale.US, "%02d", cal.get(Calendar.MINUTE))
        val timeStr = "${formatDigits(hour12.toString(), language)}:${formatDigits(minute, language)}"

        return if (language == AppLanguage.BN) {
            val month = bnShortMonths.getOrElse(cal.get(Calendar.MONTH)) { "" }
            val amPm = if (cal.get(Calendar.AM_PM) == Calendar.AM) "সকাল" else "বিকাল/রাত"
            when {
                isToday(millis) -> "আজ, $timeStr ($amPm)"
                isYesterday(millis) -> "গতকাল, $timeStr"
                else -> "$day $month, $timeStr"
            }
        } else {
            val month = enShortMonths.getOrElse(cal.get(Calendar.MONTH)) { "" }
            val amPm = if (cal.get(Calendar.AM_PM) == Calendar.AM) "AM" else "PM"
            when {
                isToday(millis) -> "Today, $timeStr $amPm"
                isYesterday(millis) -> "Yesterday, $timeStr $amPm"
                else -> "$day $month, $timeStr $amPm"
            }
        }
    }

    fun formatShortDateBn(millis: Long): String = formatShortDate(millis, AppLanguage.BN)

    fun formatShortDate(millis: Long, language: AppLanguage = AppLanguage.BN): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = formatDigits(cal.get(Calendar.DAY_OF_MONTH).toString(), language)
        val month = if (language == AppLanguage.BN) {
            bnMonths.getOrElse(cal.get(Calendar.MONTH)) { "" }
        } else {
            enMonths.getOrElse(cal.get(Calendar.MONTH)) { "" }
        }
        val year = formatDigits(cal.get(Calendar.YEAR).toString(), language)
        return "$day $month $year"
    }
}

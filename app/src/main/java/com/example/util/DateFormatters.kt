package com.example.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Thread-safe, zero-allocation-per-recomposition DateFormatters cache.
 * Eliminates repeated SimpleDateFormat instantiation inside Jetpack Compose UI bodies.
 */
object DateFormatters {
    private val arabicLocale = Locale("ar")

    private val isoDateFormat = ThreadLocal.withInitial {
        SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }

    private val arabicFullDateFormat = ThreadLocal.withInitial {
        SimpleDateFormat("EEEE، d MMMM yyyy", arabicLocale)
    }

    private val arabicShortDateFormat = ThreadLocal.withInitial {
        SimpleDateFormat("d MMMM yyyy", arabicLocale)
    }

    private val arabicMonthYearFormat = ThreadLocal.withInitial {
        SimpleDateFormat("MMMM yyyy", arabicLocale)
    }

    private val time24Format = ThreadLocal.withInitial {
        SimpleDateFormat("HH:mm", Locale.US)
    }

    private val arabicTime12Format = ThreadLocal.withInitial {
        SimpleDateFormat("hh:mm a", arabicLocale)
    }

    private val fileTimestampFormat = ThreadLocal.withInitial {
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US)
    }

    fun todayIso(): String = isoDateFormat.get()!!.format(Date())

    fun formatIso(date: Date): String = isoDateFormat.get()!!.format(date)

    fun formatIso(millis: Long): String = isoDateFormat.get()!!.format(Date(millis))

    fun parseIso(dateStr: String): Date? = try {
        isoDateFormat.get()!!.parse(dateStr)
    } catch (_: Exception) {
        null
    }

    fun todayArabicFull(): String = arabicFullDateFormat.get()!!.format(Date())

    fun formatArabicFull(date: Date): String = arabicFullDateFormat.get()!!.format(date)

    fun formatArabicFullFromIso(isoDate: String): String {
        val parsed = parseIso(isoDate) ?: return isoDate
        return arabicFullDateFormat.get()!!.format(parsed)
    }

    fun formatArabicShort(date: Date): String = arabicShortDateFormat.get()!!.format(date)

    fun formatArabicMonthYear(date: Date): String = arabicMonthYearFormat.get()!!.format(date)

    fun currentTime24(): String = time24Format.get()!!.format(Date())

    fun formatTime12Arabic(date: Date): String = arabicTime12Format.get()!!.format(date)

    fun formatFileTimestamp(date: Date = Date()): String = fileTimestampFormat.get()!!.format(date)
}

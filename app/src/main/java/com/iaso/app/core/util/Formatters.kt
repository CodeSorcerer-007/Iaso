package com.iaso.app.core.util

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    private val formatter12h = DateTimeFormatter.ofPattern("h:mm a", Locale.getDefault())
    private val formatter24h = DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault())
    private val shortDateFormatter = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault())
    private val fullDateFormatter = DateTimeFormatter.ofPattern("EEEE, MMM d", Locale.getDefault())

    fun formatAmount(amount: Double): String {
        val rounded = amount.toLong()
        return if (amount == rounded.toDouble()) {
            rounded.toString()
        } else {
            String.format(Locale.US, "%.2f", amount).trimEnd('0').trimEnd('.')
        }
    }

    fun formatDoseDescription(amount: Double, unit: String, strength: String?): String {
        val base = "${formatAmount(amount)} ${unit.trim()}".trim()
        return if (!strength.isNullOrBlank()) "$base · ${strength.trim()}" else base
    }

    fun formatTime(time: LocalTime, use24Hour: Boolean): String =
        time.format(if (use24Hour) formatter24h else formatter12h)

    fun formatTime(dateTime: LocalDateTime, use24Hour: Boolean): String =
        dateTime.format(if (use24Hour) formatter24h else formatter12h)

    fun formatShortDate(date: LocalDate): String = date.format(shortDateFormatter)

    fun formatFullDate(date: LocalDate): String = date.format(fullDateFormatter)

    fun formatHistoryTimestamp(dateTime: LocalDateTime, use24Hour: Boolean): String =
        "${dateTime.format(shortDateFormatter)} · ${formatTime(dateTime, use24Hour)}"
}

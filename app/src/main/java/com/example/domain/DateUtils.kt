package com.example.domain

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateUtils {
    private val utcZone: TimeZone = TimeZone.getTimeZone("UTC")

    fun daysAgoIso(days: Int): String {
        val cal = Calendar.getInstance(utcZone)
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return formatIso(cal.time)
    }

    fun epochSecondsToIso(epochSeconds: Long): String {
        return formatIso(Date(epochSeconds * 1000L))
    }

    fun formatIso(date: Date): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        sdf.timeZone = utcZone
        return sdf.format(date)
    }

    fun parseIsoMillis(dateIso: String): Long? {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            sdf.timeZone = utcZone
            sdf.parse(dateIso)?.time
        } catch (_: Exception) {
            null
        }
    }

    fun formatTimestampLocal(millis: Long): String {
        if (millis <= 0L) return "--"
        val sdf = SimpleDateFormat("MM-dd HH:mm", Locale.getDefault())
        return sdf.format(Date(millis))
    }
}

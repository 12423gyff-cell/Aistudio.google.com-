package com.batoulapps.adhan2.data

import java.util.Calendar
import java.util.TimeZone

class DateComponents(val year: Int, val month: Int, val day: Int) {
  companion object {
    fun from(instant: AdhanInstant, timeZone: TimeZone = TimeZone.getDefault()): DateComponents {
      val cal = Calendar.getInstance(timeZone).apply {
        timeInMillis = instant.toEpochMilliseconds()
      }
      return DateComponents(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
      )
    }

    fun fromCalendar(calendar: Calendar): DateComponents {
      return DateComponents(
        calendar.get(Calendar.YEAR),
        calendar.get(Calendar.MONTH) + 1,
        calendar.get(Calendar.DAY_OF_MONTH)
      )
    }

    fun fromLocalDateTime(date: UtcDateTime): DateComponents {
      return DateComponents(date.year, date.month, date.day)
    }
  }
}

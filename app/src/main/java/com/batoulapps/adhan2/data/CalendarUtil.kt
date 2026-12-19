package com.batoulapps.adhan2.data

import com.batoulapps.adhan2.model.Rounding
import kotlin.math.ceil
import kotlin.math.roundToInt

object CalendarUtil {
  /**
   * Whether or not a year is a leap year (has 366 days)
   */
  fun isLeapYear(year: Int): Boolean {
    return year % 4 == 0 && !(year % 100 == 0 && year % 400 != 0)
  }

  /**
   * Date and time with a rounded minute
   */
  fun roundedMinute(localDateTime: UtcDateTime, rounding: Rounding = Rounding.NEAREST): UtcDateTime {
    val originalMinute = localDateTime.minute
    val (minute, second) = when (rounding) {
      Rounding.NEAREST -> originalMinute + (localDateTime.second / 60f).roundToInt() to 0
      Rounding.UP -> originalMinute + ceil(localDateTime.second / 60f).roundToInt() to 0
      Rounding.NONE -> originalMinute to localDateTime.second
    }
    val localDateTimeWithOldMinutes = UtcDateTime(
      year = localDateTime.year,
      month = localDateTime.month,
      day = localDateTime.day,
      hour = localDateTime.hour,
      minute = originalMinute,
      second = second
    )
    return if (originalMinute != minute) {
      val delta = minute - originalMinute
      add(localDateTimeWithOldMinutes, delta, AdhanDateTimeUnit.MINUTE)
    } else {
      localDateTimeWithOldMinutes
    }
  }

  fun resolveTime(components: DateComponents): UtcDateTime {
    return UtcDateTime(components.year, components.month, components.day, 0, 0, 0)
  }

  fun add(localDateTime: UtcDateTime, amount: Int, dateTimeUnit: AdhanDateTimeUnit): UtcDateTime {
    return add(localDateTime.toUtcInstant(), amount, dateTimeUnit)
  }

  fun add(instant: AdhanInstant, amount: Int, dateTimeUnit: AdhanDateTimeUnit): UtcDateTime {
    return instant.plus(amount, dateTimeUnit).toUtcDateTime()
  }
}

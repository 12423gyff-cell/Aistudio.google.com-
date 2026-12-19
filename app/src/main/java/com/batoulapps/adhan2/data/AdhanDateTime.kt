package com.batoulapps.adhan2.data

import java.util.Calendar
import java.util.GregorianCalendar
import java.util.TimeZone

/**
 * Pure JVM UTC instant & date-time wrapper for Batoul Apps Adhan Kotlin engine
 * (eliminates external kotlinx-datetime / Kotlin 2.2 Instant dependency mismatches on minSdk 24+).
 */
@JvmInline
value class AdhanInstant(val epochMilliseconds: Long) : Comparable<AdhanInstant> {
  fun toEpochMilliseconds(): Long = epochMilliseconds

  override fun compareTo(other: AdhanInstant): Int =
    epochMilliseconds.compareTo(other.epochMilliseconds)

  fun toUtcDateTime(): UtcDateTime {
    val cal = GregorianCalendar(UTC_TIME_ZONE).apply {
      timeInMillis = epochMilliseconds
    }
    return UtcDateTime(
      year = cal.get(Calendar.YEAR),
      month = cal.get(Calendar.MONTH) + 1,
      day = cal.get(Calendar.DAY_OF_MONTH),
      hour = cal.get(Calendar.HOUR_OF_DAY),
      minute = cal.get(Calendar.MINUTE),
      second = cal.get(Calendar.SECOND)
    )
  }

  fun plus(amount: Int, unit: AdhanDateTimeUnit): AdhanInstant {
    val cal = GregorianCalendar(UTC_TIME_ZONE).apply {
      timeInMillis = epochMilliseconds
    }
    when (unit) {
      AdhanDateTimeUnit.SECOND -> cal.add(Calendar.SECOND, amount)
      AdhanDateTimeUnit.MINUTE -> cal.add(Calendar.MINUTE, amount)
      AdhanDateTimeUnit.HOUR -> cal.add(Calendar.HOUR_OF_DAY, amount)
      AdhanDateTimeUnit.DAY -> cal.add(Calendar.DAY_OF_MONTH, amount)
    }
    return AdhanInstant(cal.timeInMillis)
  }

  companion object {
    internal val UTC_TIME_ZONE: TimeZone = TimeZone.getTimeZone("UTC")
  }
}

enum class AdhanDateTimeUnit {
  SECOND,
  MINUTE,
  HOUR,
  DAY
}

data class UtcDateTime(
  val year: Int,
  val month: Int,
  val day: Int,
  val hour: Int = 0,
  val minute: Int = 0,
  val second: Int = 0
) {
  val dayOfYear: Int
    get() {
      val cal = GregorianCalendar(AdhanInstant.UTC_TIME_ZONE).apply {
        clear()
        set(year, month - 1, day, hour, minute, second)
      }
      return cal.get(Calendar.DAY_OF_YEAR)
    }

  fun toUtcInstant(): AdhanInstant {
    val cal = GregorianCalendar(AdhanInstant.UTC_TIME_ZONE).apply {
      clear()
      set(year, month - 1, day, hour, minute, second)
    }
    return AdhanInstant(cal.timeInMillis)
  }
}

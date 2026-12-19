package com.batoulapps.adhan2.internal

import com.batoulapps.adhan2.data.AdhanInstant
import com.batoulapps.adhan2.data.UtcDateTime

object CalendricalHelper {
  fun julianDay(instant: AdhanInstant): Double {
    return julianDay(instant.toUtcDateTime())
  }

  fun julianDay(date: UtcDateTime): Double {
    return julianDay(
      date.year, date.month, date.day,
      date.hour + date.minute / 60.0
    )
  }

  fun julianDay(year: Int, month: Int, day: Int, hours: Double = 0.0): Double {
    /* Equation from Astronomical Algorithms page 60 */
    val Y = if (month > 2) year else year - 1
    val M = if (month > 2) month else month + 12
    val D = day + hours / 24
    val A = Y / 100
    val B = 2 - A + A / 4
    val i0 = (365.25 * (Y + 4716)).toInt()
    val i1 = (30.6001 * (M + 1)).toInt()
    return i0 + i1 + D + B - 1524.5
  }

  fun julianCentury(JD: Double): Double {
    /* Equation from Astronomical Algorithms page 163 */
    return (JD - 2451545.0) / 36525
  }
}

package com.batoulapps.adhan2

import com.batoulapps.adhan2.data.AdhanDateTimeUnit
import com.batoulapps.adhan2.data.AdhanInstant
import com.batoulapps.adhan2.data.CalendarUtil
import com.batoulapps.adhan2.data.CalendarUtil.add
import com.batoulapps.adhan2.data.CalendarUtil.roundedMinute
import com.batoulapps.adhan2.data.DateComponents

class SunnahTimes(prayerTimes: PrayerTimes) {
  /* The midpoint between Maghrib and Fajr */
  val middleOfTheNight: AdhanInstant

  /* The beginning of the last third of the period between Maghrib and Fajr,
     a recommended time to perform Qiyam */
  val lastThirdOfTheNight: AdhanInstant

  init {
    val currentPrayerTimesDate = CalendarUtil.resolveTime(prayerTimes.dateComponents)
    val tomorrowPrayerTimesDate = add(currentPrayerTimesDate, 1, AdhanDateTimeUnit.DAY)
    val tomorrowPrayerTimes = prayerTimes.copy(dateComponents = DateComponents.fromLocalDateTime(tomorrowPrayerTimesDate))

    val nightDurationInSeconds =
      (tomorrowPrayerTimes.fajr.toEpochMilliseconds() -
          prayerTimes.maghrib.toEpochMilliseconds()) / 1000
    val rounding = prayerTimes.calculationParameters.rounding

    middleOfTheNight = roundedMinute(
      add(prayerTimes.maghrib, (nightDurationInSeconds / 2.0).toInt(), AdhanDateTimeUnit.SECOND),
      rounding
    ).toUtcInstant()
    lastThirdOfTheNight = roundedMinute(
      add(
        prayerTimes.maghrib,
        (nightDurationInSeconds * (2.0 / 3.0)).toInt(),
        AdhanDateTimeUnit.SECOND
      ),
      rounding
    ).toUtcInstant()
  }
}

package com.batoulapps.adhan2

import com.batoulapps.adhan2.Prayer.ASR
import com.batoulapps.adhan2.Prayer.DHUHR
import com.batoulapps.adhan2.Prayer.FAJR
import com.batoulapps.adhan2.Prayer.ISHA
import com.batoulapps.adhan2.Prayer.MAGHRIB
import com.batoulapps.adhan2.Prayer.NONE
import com.batoulapps.adhan2.Prayer.SUNRISE
import com.batoulapps.adhan2.data.AdhanDateTimeUnit
import com.batoulapps.adhan2.data.AdhanInstant
import com.batoulapps.adhan2.data.CalendarUtil.add
import com.batoulapps.adhan2.data.CalendarUtil.isLeapYear
import com.batoulapps.adhan2.data.CalendarUtil.resolveTime
import com.batoulapps.adhan2.data.CalendarUtil.roundedMinute
import com.batoulapps.adhan2.data.DateComponents
import com.batoulapps.adhan2.data.TimeComponents
import com.batoulapps.adhan2.data.UtcDateTime
import com.batoulapps.adhan2.internal.SolarTime
import com.batoulapps.adhan2.model.Shafaq
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * High-precision astronomical PrayerTimes calculator powered by Batoul Apps Adhan Kotlin.
 */
data class PrayerTimes(
  val coordinates: Coordinates,
  val dateComponents: DateComponents,
  val calculationParameters: CalculationParameters
) {
  val fajr: AdhanInstant
  val sunrise: AdhanInstant
  val dhuhr: AdhanInstant
  val asr: AdhanInstant
  val maghrib: AdhanInstant
  val isha: AdhanInstant

  init {
    var tempFajr: UtcDateTime? = null
    val tempSunrise: UtcDateTime?
    val tempDhuhr: UtcDateTime?
    var tempAsr: UtcDateTime? = null
    val tempMaghrib: UtcDateTime?
    var tempIsha: UtcDateTime? = null
    val prayerDate: UtcDateTime = resolveTime(dateComponents)

    val dayOfYear: Int = prayerDate.dayOfYear

    val tomorrowDate: UtcDateTime = add(prayerDate, 1, AdhanDateTimeUnit.DAY)
    val tomorrow: DateComponents = DateComponents.fromLocalDateTime(tomorrowDate)

    val solarTime = SolarTime(dateComponents, coordinates)
    var timeComponents = TimeComponents.fromDouble(solarTime.transit)
    val transit = timeComponents?.dateComponents(dateComponents)

    timeComponents = TimeComponents.fromDouble(solarTime.sunrise)
    val sunriseComponents = timeComponents?.dateComponents(dateComponents)

    timeComponents = TimeComponents.fromDouble(solarTime.sunset)
    val sunsetComponents = timeComponents?.dateComponents(dateComponents)

    val tomorrowSolarTime = SolarTime(tomorrow, coordinates)
    val tomorrowSunriseComponents = TimeComponents.fromDouble(tomorrowSolarTime.sunrise)

    if (transit == null || sunriseComponents == null || sunsetComponents == null || tomorrowSunriseComponents == null) {
      tempSunrise = null
      tempDhuhr = null
      tempAsr = null
      tempMaghrib = null
    } else {
      tempDhuhr = transit
      tempSunrise = sunriseComponents
      tempMaghrib = sunsetComponents
      timeComponents = TimeComponents.fromDouble(
        solarTime.afternoon(calculationParameters.madhab.shadowLength)
      )

      if (timeComponents != null) {
        tempAsr = timeComponents.dateComponents(dateComponents)
      }

      // get night length
      val tomorrowSunrise = tomorrowSunriseComponents.dateComponents(tomorrow)
      val night = tomorrowSunrise.toUtcInstant().toEpochMilliseconds() -
          sunsetComponents.toUtcInstant().toEpochMilliseconds()

      timeComponents = TimeComponents.fromDouble(
        solarTime.timeForSolarAngle(-calculationParameters.fajrAngle, false)
      )
      if (timeComponents != null) {
        tempFajr = timeComponents.dateComponents(dateComponents)
      }

      // special case for moonsighting committee at or above latitude 55
      if (calculationParameters.method === CalculationMethod.MOON_SIGHTING_COMMITTEE &&
        coordinates.latitude >= 55
      ) {
        tempFajr = add(
          sunriseComponents, -1 * (night / 7000).toInt(), AdhanDateTimeUnit.SECOND
        )
      }

      val nightPortions = calculationParameters.nightPortions(coordinates)

      val safeFajr: UtcDateTime =
        if (calculationParameters.method === CalculationMethod.MOON_SIGHTING_COMMITTEE) {
          seasonAdjustedMorningTwilight(
            coordinates.latitude,
            dayOfYear,
            dateComponents.year,
            sunriseComponents
          )
        } else {
          val portion = nightPortions.fajr
          val nightFraction = (portion * night / 1000).toLong()
          add(
            sunriseComponents, -1 * nightFraction.toInt(), AdhanDateTimeUnit.SECOND
          )
        }

      if (tempFajr == null || tempFajr.before(safeFajr) || !timesInOrder(tempFajr, tempSunrise)) {
        tempFajr = safeFajr
      }

      // Isha calculation with check against safe value
      if (calculationParameters.ishaInterval > 0) {
        tempIsha = add(tempMaghrib, calculationParameters.ishaInterval * 60, AdhanDateTimeUnit.SECOND)
      } else {
        timeComponents = TimeComponents.fromDouble(
          solarTime.timeForSolarAngle(-calculationParameters.ishaAngle, true)
        )
        if (timeComponents != null) {
          tempIsha = timeComponents.dateComponents(dateComponents)
        }

        // special case for moonsighting committee at or above latitude 55
        if (calculationParameters.method === CalculationMethod.MOON_SIGHTING_COMMITTEE &&
          coordinates.latitude >= 55
        ) {
          val nightFraction = night / 7000
          tempIsha = add(sunsetComponents, nightFraction.toInt(), AdhanDateTimeUnit.SECOND)
        }

        val safeIsha: UtcDateTime = if (calculationParameters.method === CalculationMethod.MOON_SIGHTING_COMMITTEE) {
          seasonAdjustedEveningTwilight(
            coordinates.latitude, dayOfYear, dateComponents.year, sunsetComponents, calculationParameters.shafaq
          )
        } else {
          val portion = nightPortions.isha
          val nightFraction = (portion * night / 1000).toLong()
          add(sunsetComponents, nightFraction.toInt(), AdhanDateTimeUnit.SECOND)
        }

        if (tempIsha == null || !timesInOrder(tempMaghrib, tempIsha) || tempIsha.after(safeIsha)) {
          tempIsha = safeIsha
        }
      }
    }

    if (!timesInOrder(tempFajr, tempSunrise) ||
        !timesInOrder(tempSunrise, tempDhuhr) ||
        !timesInOrder(tempDhuhr, tempAsr) ||
        !timesInOrder(tempAsr, tempMaghrib) ||
        !timesInOrder(tempMaghrib, tempIsha)) {
      throw IllegalStateException()
    }

    if (tempFajr == null || tempSunrise == null || tempDhuhr == null || tempAsr == null || tempMaghrib == null || tempIsha == null) {
      throw IllegalStateException()
    } else {
      fajr = roundedMinute(
        add(
          add(tempFajr, calculationParameters.prayerAdjustments.fajr, AdhanDateTimeUnit.MINUTE),
          calculationParameters.methodAdjustments.fajr,
          AdhanDateTimeUnit.MINUTE
        ),
        rounding = calculationParameters.rounding
      ).toUtcInstant()
      sunrise = roundedMinute(
        add(
          add(tempSunrise, calculationParameters.prayerAdjustments.sunrise, AdhanDateTimeUnit.MINUTE),
          calculationParameters.methodAdjustments.sunrise,
          AdhanDateTimeUnit.MINUTE
        ),
        rounding = calculationParameters.rounding
      ).toUtcInstant()
      dhuhr = roundedMinute(
        add(
          add(tempDhuhr, calculationParameters.prayerAdjustments.dhuhr, AdhanDateTimeUnit.MINUTE),
          calculationParameters.methodAdjustments.dhuhr,
          AdhanDateTimeUnit.MINUTE
        ),
        rounding = calculationParameters.rounding
      ).toUtcInstant()
      asr = roundedMinute(
        add(
          add(tempAsr, calculationParameters.prayerAdjustments.asr, AdhanDateTimeUnit.MINUTE),
          calculationParameters.methodAdjustments.asr,
          AdhanDateTimeUnit.MINUTE
        ),
        rounding = calculationParameters.rounding
      ).toUtcInstant()
      maghrib = roundedMinute(
        add(
          add(tempMaghrib, calculationParameters.prayerAdjustments.maghrib, AdhanDateTimeUnit.MINUTE),
          calculationParameters.methodAdjustments.maghrib,
          AdhanDateTimeUnit.MINUTE
        ),
        rounding = calculationParameters.rounding
      ).toUtcInstant()
      isha = roundedMinute(
        add(
          add(tempIsha, calculationParameters.prayerAdjustments.isha, AdhanDateTimeUnit.MINUTE),
          calculationParameters.methodAdjustments.isha,
          AdhanDateTimeUnit.MINUTE
        ),
        rounding = calculationParameters.rounding
      ).toUtcInstant()
    }
  }

  fun currentPrayer(instant: AdhanInstant): Prayer {
    return when {
      instant >= isha -> ISHA
      instant >= maghrib -> MAGHRIB
      instant >= asr -> ASR
      instant >= dhuhr -> DHUHR
      instant >= sunrise -> SUNRISE
      instant >= fajr -> FAJR
      else -> NONE
    }
  }

  fun nextPrayer(instant: AdhanInstant): Prayer {
    return when {
      instant >= isha -> NONE
      instant >= maghrib -> ISHA
      instant >= asr -> MAGHRIB
      instant >= dhuhr -> ASR
      instant >= sunrise -> DHUHR
      instant >= fajr -> SUNRISE
      else -> FAJR
    }
  }

  fun timeForPrayer(prayer: Prayer): AdhanInstant? {
    return when (prayer) {
      FAJR -> fajr
      SUNRISE -> sunrise
      DHUHR -> dhuhr
      ASR -> asr
      MAGHRIB -> maghrib
      ISHA -> isha
      NONE -> null
    }
  }

  private fun UtcDateTime.before(other: UtcDateTime): Boolean {
    return toUtcInstant().toEpochMilliseconds() < other.toUtcInstant().toEpochMilliseconds()
  }

  private fun UtcDateTime.after(other: UtcDateTime): Boolean {
    return toUtcInstant().toEpochMilliseconds() > other.toUtcInstant().toEpochMilliseconds()
  }

  companion object {
    internal const val MIN_PRAYER_GAP_MS = 5 * 60 * 1000L

    internal fun timesInOrder(a: UtcDateTime?, b: UtcDateTime?): Boolean {
      if (a == null || b == null) { return false }
      return b.toUtcInstant().toEpochMilliseconds() -
          a.toUtcInstant().toEpochMilliseconds() >= MIN_PRAYER_GAP_MS
    }

    private fun seasonAdjustedMorningTwilight(
      latitude: Double, day: Int, year: Int, sunrise: UtcDateTime
    ): UtcDateTime {
      val a: Double = 75 + 28.65 / 55.0 * abs(latitude)
      val b: Double = 75 + 19.44 / 55.0 * abs(latitude)
      val c: Double = 75 + 32.74 / 55.0 * abs(latitude)
      val d: Double = 75 + 48.10 / 55.0 * abs(latitude)
      val dyy = daysSinceSolstice(day, year, latitude)
      val adjustment = when {
        dyy < 91 -> { a + (b - a) / 91.0 * dyy }
        dyy < 137 -> { b + (c - b) / 46.0 * (dyy - 91) }
        dyy < 183 -> { c + (d - c) / 46.0 * (dyy - 137) }
        dyy < 229 -> { d + (c - d) / 46.0 * (dyy - 183) }
        dyy < 275 -> { c + (b - c) / 46.0 * (dyy - 229) }
        else -> { b + (a - b) / 91.0 * (dyy - 275) }
      }
      return add(sunrise, -(adjustment * 60.0).roundToInt(), AdhanDateTimeUnit.SECOND)
    }

    private fun seasonAdjustedEveningTwilight(
      latitude: Double, day: Int, year: Int, sunset: UtcDateTime, shafaq: Shafaq
    ): UtcDateTime {
      val a: Double
      val b: Double
      val c: Double
      val d: Double
      when (shafaq) {
        Shafaq.GENERAL -> {
          a = 75 + 25.60 / 55.0 * abs(latitude)
          b = 75 + 2.050 / 55.0 * abs(latitude)
          c = 75 - 9.210 / 55.0 * abs(latitude)
          d = 75 + 6.140 / 55.0 * abs(latitude)
        }
        Shafaq.AHMER -> {
          a = 62 + ((17.40 / 55.0) * abs(latitude))
          b = 62 - ((7.160 / 55.0) * abs(latitude))
          c = 62 + ((5.120 / 55.0) * abs(latitude))
          d = 62 + ((19.44 / 55.0) * abs(latitude))
        }
        Shafaq.ABYAD -> {
          a = 75 + ((25.60 / 55.0) * abs(latitude))
          b = 75 + ((7.160 / 55.0) * abs(latitude))
          c = 75 + ((36.84 / 55.0) * abs(latitude))
          d = 75 + ((81.84 / 55.0) * abs(latitude))
        }
      }

      val dyy = daysSinceSolstice(day, year, latitude)
      val adjustment = when {
        dyy < 91 -> { a + (b - a) / 91.0 * dyy }
        dyy < 137 -> { b + (c - b) / 46.0 * (dyy - 91) }
        dyy < 183 -> { c + (d - c) / 46.0 * (dyy - 137) }
        dyy < 229 -> { d + (c - d) / 46.0 * (dyy - 183) }
        dyy < 275 -> { c + (b - c) / 46.0 * (dyy - 229) }
        else -> { b + (a - b) / 91.0 * (dyy - 275) }
      }
      return add(sunset, (adjustment * 60.0).roundToInt(), AdhanDateTimeUnit.SECOND)
    }

    fun daysSinceSolstice(dayOfYear: Int, year: Int, latitude: Double): Int {
      var daysSinceSolistice: Int
      val northernOffset = 10
      val isLeapYear = isLeapYear(year)
      val southernOffset = if (isLeapYear) 173 else 172
      val daysInYear = if (isLeapYear) 366 else 365
      if (latitude >= 0) {
        daysSinceSolistice = dayOfYear + northernOffset
        if (daysSinceSolistice >= daysInYear) {
          daysSinceSolistice -= daysInYear
        }
      } else {
        daysSinceSolistice = dayOfYear - southernOffset
        if (daysSinceSolistice < 0) {
          daysSinceSolistice += daysInYear
        }
      }
      return daysSinceSolistice
    }
  }
}

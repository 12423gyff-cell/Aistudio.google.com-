package com.example.prayer

import android.content.Context
import android.util.Log
import com.batoulapps.adhan2.CalculationMethod
import com.batoulapps.adhan2.CalculationParameters
import com.batoulapps.adhan2.Coordinates
import com.batoulapps.adhan2.HighLatitudeRule
import com.batoulapps.adhan2.Madhab
import com.batoulapps.adhan2.PrayerAdjustments

data class CalculationMethodOption(
    val id: Int,
    val titleAr: String,
    val subtitleAr: String
)

data class CalculationProfile(
    val methodId: Int,
    val methodName: String,
    val asrMadhhab: Int, // 0 = Shafi/Hanbali/Maliki (1x), 1 = Hanafi (2x)
    val fajrAngle: Double,
    val ishaAngle: Double,
    val ishaMinutesAfterMaghrib: Int? = null,
    val tuningMinutes: Map<String, Int> = emptyMap(),
    val latitudeAdjustment: String = "AUTO",
    val midnightMode: String = "STANDARD"
) {
    fun toAdhanParameters(coordinates: Coordinates): CalculationParameters {
        val baseParams = when (methodId) {
            4 -> CalculationMethod.UMM_AL_QURA.parameters
            5 -> CalculationMethod.EGYPTIAN.parameters
            3 -> CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
            1 -> CalculationMethod.KARACHI.parameters
            2 -> CalculationMethod.NORTH_AMERICA.parameters
            8 -> CalculationMethod.DUBAI.parameters
            9 -> CalculationMethod.KUWAIT.parameters
            10 -> CalculationMethod.QATAR.parameters
            11 -> CalculationMethod.SINGAPORE.parameters
            13 -> CalculationMethod.TURKEY.parameters
            15 -> CalculationMethod.MOON_SIGHTING_COMMITTEE.parameters
            0 -> CalculationParameters(
                fajrAngle = if (fajrAngle > 0.0) fajrAngle else 16.0,
                ishaAngle = if (ishaAngle > 0.0) ishaAngle else 14.0,
                method = CalculationMethod.OTHER
            )
            else -> CalculationMethod.UMM_AL_QURA.parameters
        }

        val resolvedMadhab = if (asrMadhhab == 1) Madhab.HANAFI else Madhab.SHAFI

        val resolvedHighLat = when (latitudeAdjustment.uppercase()) {
            "MID_NIGHT", "MIDDLE_OF_THE_NIGHT" -> HighLatitudeRule.MIDDLE_OF_THE_NIGHT
            "ONE_SEVENTH", "SEVENTH_OF_THE_NIGHT" -> HighLatitudeRule.SEVENTH_OF_THE_NIGHT
            "ANGLE_BASED", "TWILIGHT_ANGLE" -> HighLatitudeRule.TWILIGHT_ANGLE
            else -> HighLatitudeRule.recommendedFor(coordinates)
        }

        val adjustments = PrayerAdjustments(
            fajr = tuningMinutes["fajr"] ?: 0,
            sunrise = tuningMinutes["sunrise"] ?: 0,
            dhuhr = tuningMinutes["dhuhr"] ?: 0,
            asr = tuningMinutes["asr"] ?: 0,
            maghrib = tuningMinutes["maghrib"] ?: 0,
            isha = tuningMinutes["isha"] ?: 0
        )

        return baseParams.copy(
            madhab = resolvedMadhab,
            highLatitudeRule = resolvedHighLat,
            prayerAdjustments = adjustments
        )
    }
}

class CalculationProfileResolver(private val context: Context) {
    private val prefs = context.getSharedPreferences("prayer_settings", Context.MODE_PRIVATE)

    companion object {
        val availableMethods: List<CalculationMethodOption> = listOf(
            CalculationMethodOption(-1, "تلقائي حسب الموقع الجغرافي", "اختيار أدق معيار فلكي للبلد تلقائياً"),
            CalculationMethodOption(4, "أم القرى - مكة المكرمة", "الفجر 18.5° • العشاء +90 دقيقة بعد المغرب"),
            CalculationMethodOption(5, "الهيئة العامة المصرية للمساحة", "الفجر 19.5° • العشاء 17.5°"),
            CalculationMethodOption(3, "رابطة العالم الإسلامي", "الفجر 18° • العشاء 17°"),
            CalculationMethodOption(8, "المعيار الخليجي / دبي", "الفجر 18.2° • العشاء 18.2°"),
            CalculationMethodOption(9, "الكويت", "الفجر 18° • العشاء 17.5°"),
            CalculationMethodOption(10, "قطر", "الفجر 18° • العشاء +90 دقيقة بعد المغرب"),
            CalculationMethodOption(13, "رئاسة الشؤون الدينية التركية", "الفجر 18° • العشاء 17° بتعديلات ديانت"),
            CalculationMethodOption(1, "جامعة العلوم الإسلامية بكراتشي", "الفجر 18° • العشاء 18°"),
            CalculationMethodOption(15, "لجنة تحري الهلال العالمية", "تعديل موسمي دقيق للفجر والعشاء"),
            CalculationMethodOption(2, "الاتحاد الإسلامي لأمريكا الشمالية", "الفجر 15° • العشاء 15° (ISNA)"),
            CalculationMethodOption(11, "سنغافورة وجنوب شرق آسيا", "الفجر 20° • العشاء 18°"),
            CalculationMethodOption(0, "المعيار المحلي (العراق / طهران)", "الفجر 16° • العشاء 14°")
        )

        fun methodNameForId(methodId: Int): String = when (methodId) {
            4 -> "أم القرى - مكة المكرمة"
            5 -> "الهيئة العامة المصرية للمساحة"
            3 -> "رابطة العالم الإسلامي"
            1 -> "جامعة العلوم الإسلامية بكراتشي"
            2 -> "الاتحاد الإسلامي لأمريكا الشمالية"
            8 -> "المعيار الخليجي / دبي"
            9 -> "الكويت"
            10 -> "قطر"
            11 -> "سنغافورة"
            13 -> "رئاسة الشؤون الدينية التركية"
            15 -> "لجنة تحري الهلال العالمية"
            0 -> "المعيار المحلي (العراق)"
            else -> "أم القرى - مكة المكرمة"
        }
    }

    fun resolveProfile(
        countryCode: String?,
        latitude: Double,
        longitude: Double
    ): CalculationProfile {
        val userMethod = prefs.getInt("pref_calculation_method", -1)
        val userMadhhab = prefs.getInt("pref_asr_madhhab", -1)

        val baseProfile = when (countryCode?.uppercase()) {
            "IQ" -> CalculationProfile(
                methodId = 0,
                methodName = methodNameForId(0),
                asrMadhhab = 0,
                fajrAngle = 16.0,
                ishaAngle = 14.0
            )
            "SA", "YE" -> CalculationProfile(
                methodId = 4,
                methodName = methodNameForId(4),
                asrMadhhab = 0,
                fajrAngle = 18.5,
                ishaAngle = 0.0,
                ishaMinutesAfterMaghrib = 90
            )
            "EG" -> CalculationProfile(
                methodId = 5,
                methodName = methodNameForId(5),
                asrMadhhab = 0,
                fajrAngle = 19.5,
                ishaAngle = 17.5
            )
            "KW" -> CalculationProfile(
                methodId = 9,
                methodName = methodNameForId(9),
                asrMadhhab = 0,
                fajrAngle = 18.0,
                ishaAngle = 17.5
            )
            "QA" -> CalculationProfile(
                methodId = 10,
                methodName = methodNameForId(10),
                asrMadhhab = 0,
                fajrAngle = 18.0,
                ishaAngle = 0.0,
                ishaMinutesAfterMaghrib = 90
            )
            "AE", "OM", "BH" -> CalculationProfile(
                methodId = 8,
                methodName = methodNameForId(8),
                asrMadhhab = 0,
                fajrAngle = 18.2,
                ishaAngle = 18.2
            )
            "TR" -> CalculationProfile(
                methodId = 13,
                methodName = methodNameForId(13),
                asrMadhhab = 0,
                fajrAngle = 18.0,
                ishaAngle = 17.0
            )
            "JO", "PS", "SY", "LB" -> CalculationProfile(
                methodId = 3,
                methodName = methodNameForId(3),
                asrMadhhab = 0,
                fajrAngle = 18.0,
                ishaAngle = 17.0
            )
            "PK", "IN", "BD", "AF" -> CalculationProfile(
                methodId = 1,
                methodName = methodNameForId(1),
                asrMadhhab = 1,
                fajrAngle = 18.0,
                ishaAngle = 18.0
            )
            "SG", "MY", "ID" -> CalculationProfile(
                methodId = 11,
                methodName = methodNameForId(11),
                asrMadhhab = 0,
                fajrAngle = 20.0,
                ishaAngle = 18.0
            )
            "US", "CA" -> CalculationProfile(
                methodId = 2,
                methodName = methodNameForId(2),
                asrMadhhab = 0,
                fajrAngle = 15.0,
                ishaAngle = 15.0
            )
            else -> CalculationProfile(
                methodId = 4,
                methodName = methodNameForId(4),
                asrMadhhab = 0,
                fajrAngle = 18.5,
                ishaAngle = 0.0,
                ishaMinutesAfterMaghrib = 90
            )
        }

        val finalMethod = if (userMethod != -1) userMethod else baseProfile.methodId
        val finalMadhhab = if (userMadhhab != -1) userMadhhab else baseProfile.asrMadhhab
        val resolvedName = methodNameForId(finalMethod)

        val resolvedParams = CalculationProfile(
            methodId = finalMethod,
            methodName = resolvedName,
            asrMadhhab = finalMadhhab,
            fajrAngle = baseProfile.fajrAngle,
            ishaAngle = baseProfile.ishaAngle,
            ishaMinutesAfterMaghrib = baseProfile.ishaMinutesAfterMaghrib
        )

        Log.d(
            "CalculationProfileResolver",
            "ADHAN2_PROFILE: Method=$finalMethod ($resolvedName), Madhhab=$finalMadhhab (country=$countryCode)"
        )

        return resolvedParams
    }
}

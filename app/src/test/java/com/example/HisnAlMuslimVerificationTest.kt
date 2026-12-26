package com.example

import com.example.model.PropheticDuasRepository
import com.example.model.TasbeehRepository
import com.example.ui.MosqueBoardTheme
import com.example.ui.computeCounterProgress
import com.example.ui.computeIqamahTime12Hour
import com.example.ui.formatAdhanTime12Hour
import com.example.ui.from24Hour
import com.example.ui.to24Hour
import com.example.ui.theme.AppColorHarmonies
import com.example.ui.theme.Typography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Automated JVM verification suite validating:
 * 1. App name spelling (حصن المسلم) across Android resources.
 * 2. Expanded 3-level Duas Encyclopedia JSON integrity (4 sections, 25 sub-groups, 138+ verified duas).
 * 3. Tap counter progress ratio calculation (strict 0% start -> 100% completion).
 * 4. Enlarged Material 3 typography legibility & 10 wallpaper-harmonized color palettes.
 * 5. AndroidManifest & Network Security hardening (HTTPS-only, least-privilege permissions).
 */
class HisnAlMuslimVerificationTest {

    private fun resolveAppFile(relativePath: String): File {
        val candidates = listOf(
            File(relativePath),
            File("app/$relativePath")
        )
        return candidates.firstOrNull { it.exists() }
            ?: error("Could not locate $relativePath from ${File(".").absolutePath}")
    }

    @Test
    fun appName_isCorrectlySpelled_withoutTypo() {
        val stringsXml = resolveAppFile("src/main/res/values/strings.xml").readText(Charsets.UTF_8)
        assertTrue(
            "strings.xml must contain <string name=\"app_name\">حصن المؤمن ورفيقه</string>",
            stringsXml.contains("<string name=\"app_name\">حصن المؤمن ورفيقه</string>")
        )
        assertFalse("strings.xml must never contain speech-to-text typo", stringsXml.contains("حسن للمسلم"))
    }

    @Test
    fun duasEncyclopedia_hasValid3LevelHierarchy_andCompleteContent() {
        val rawJson = resolveAppFile("src/main/assets/prophetic_duas.json").readText(Charsets.UTF_8)
        val sections = PropheticDuasRepository.parseEncyclopediaJson(rawJson)

        assertEquals("Expected 4 main encyclopedia sections", 4, sections.size)

        val prophetsSection = sections.first { it.id == 1 }
        val quranRabbanaSection = sections.first { it.id == 2 }
        val sunnahSection = sections.first { it.id == 3 }
        val companionsSection = sections.first { it.id == 4 }

        // Ibrahim must have multiple nested individual supplications
        val ibrahimGroup = prophetsSection.subGroups.find { it.id == "sg_ibrahim" }
        assertNotNull("Ibrahim sub-group must exist", ibrahimGroup)
        assertTrue("Ibrahim must have at least 8 individual supplications", ibrahimGroup!!.items.size >= 8)

        // Musa must have multiple nested individual supplications
        val musaGroup = prophetsSection.subGroups.find { it.id == "sg_musa_harun" }
        assertNotNull("Musa sub-group must exist", musaGroup)
        assertTrue("Musa must have at least 7 individual supplications", musaGroup!!.items.size >= 7)

        // Quranic Rabbana, Prophetic Sunnah, and Companions sections must be rich
        assertTrue("Quran Rabbana section must have >= 20 supplications", quranRabbanaSection.items.size >= 20)
        assertTrue("Sunnah section must preserve >= 50 verified entries", sunnahSection.items.size >= 50)
        assertTrue("Companions section must have >= 14 supplications", companionsSection.items.size >= 14)

        val seenIds = mutableSetOf<String>()
        var totalDuas = 0
        for (section in sections) {
            assertTrue("Section ${section.id} must contain subGroups", section.subGroups.isNotEmpty())
            for (sg in section.subGroups) {
                assertTrue("SubGroup ${sg.id} must have items", sg.items.isNotEmpty())
                for (item in sg.items) {
                    totalDuas++
                    assertTrue("Duplicate dua id found: ${item.id}", seenIds.add(item.id))
                    assertTrue("Dua text empty for ${item.id}", item.duaText.isNotBlank())
                    assertTrue("Story empty for ${item.id}", item.story.isNotBlank())
                    assertTrue("Source empty for ${item.id}", item.sourceReference.isNotBlank())
                    val drawableRes = PropheticDuasRepository.resolveDrawableRes(item.imageKey)
                    assertTrue("Drawable resource invalid for ${item.imageKey}", drawableRes != 0)
                }
            }
        }
        assertTrue("Total verified duas should exceed 130 (actual=$totalDuas)", totalDuas >= 130)
    }

    @Test
    fun counterProgress_startsAtZero_andAdvancesAccuratelyToCompletion() {
        assertEquals(0f, computeCounterProgress(0, 33), 0.0001f)
        assertEquals(1f / 33f, computeCounterProgress(1, 33), 0.0001f)
        assertEquals(0.5f, computeCounterProgress(50, 100), 0.0001f)
        assertEquals(1f, computeCounterProgress(33, 33), 0.0001f)
        assertEquals(1f, computeCounterProgress(40, 33), 0.0001f)
        assertEquals(1f, computeCounterProgress(0, 0), 0.0001f)
    }

    @Test
    fun typographyAndHarmonies_meetLegibilityAndPaletteStandards() {
        assertTrue("titleLarge must be >= 22sp", Typography.titleLarge.fontSize.value >= 22f)
        assertTrue("bodyMedium must be >= 16sp", Typography.bodyMedium.fontSize.value >= 16f)
        assertTrue("bodySmall must be >= 15sp", Typography.bodySmall.fontSize.value >= 15f)
        assertTrue("labelSmall must be >= 13.5sp", Typography.labelSmall.fontSize.value >= 13.5f)

        assertEquals(10, AppColorHarmonies.all.size)
        for (i in 0 until 10) {
            assertEquals(i, AppColorHarmonies.byIndex(i).index)
        }
    }

    @Test
    fun manifestAndNetworkSecurity_areHardenedAndCompliant() {
        val manifest = resolveAppFile("src/main/AndroidManifest.xml").readText(Charsets.UTF_8)
        assertFalse("Restricted duplicate USE_EXACT_ALARM should be removed", manifest.contains("USE_EXACT_ALARM"))
        assertTrue("Cleartext traffic must be disabled", manifest.contains("android:usesCleartextTraffic=\"false\""))
        assertTrue("Network security config must be linked", manifest.contains("android:networkSecurityConfig=\"@xml/network_security_config\""))
        assertTrue("Data extraction rules must be linked", manifest.contains("android:dataExtractionRules=\"@xml/data_extraction_rules\""))

        val netSec = resolveAppFile("src/main/res/xml/network_security_config.xml").readText(Charsets.UTF_8)
        assertTrue("Network security config must disallow cleartext traffic", netSec.contains("cleartextTrafficPermitted=\"false\""))
    }

    @Test
    fun tasbeehListAsset_parsesCleanly_andContainsAuthenticEntries() {
        val rawJson = resolveAppFile("src/main/assets/tasbeeh_list.json").readText(Charsets.UTF_8)
        val items = TasbeehRepository.parseTasbeehJson(rawJson)
        assertTrue("Expected at least 10 tasbeeh items", items.size >= 10)
        assertTrue("First entry should be Istighfar", items.first().text.contains("أَسْتَغْفِرُ"))
        for (item in items) {
            assertTrue("Tasbeeh text must not be blank for ${item.id}", item.text.isNotBlank())
            assertTrue("Tasbeeh virtue must not be blank for ${item.id}", item.virtue.isNotBlank())
            assertTrue("Recommended count must be > 0 for ${item.id}", item.recommendedCount > 0)
        }
    }

    @Test
    fun tasbeehCalculations_handleCustomTargetsAndCyclesAccurately() {
        assertEquals(1000, TasbeehRepository.sanitizeTargetCount("1000"))
        assertEquals(1000, TasbeehRepository.sanitizeTargetCount("١٠٠٠"))
        assertEquals(33, TasbeehRepository.sanitizeTargetCount(" 33 "))
        assertNull(TasbeehRepository.sanitizeTargetCount("0"))
        assertNull(TasbeehRepository.sanitizeTargetCount(""))

        assertEquals(0f, TasbeehRepository.computeTasbeehProgress(0, 100), 0.0001f)
        assertEquals(0.33f, TasbeehRepository.computeTasbeehProgress(33, 100), 0.0001f)
        assertEquals(1f, TasbeehRepository.computeTasbeehProgress(100, 100), 0.0001f)
        assertEquals(0.25f, TasbeehRepository.computeTasbeehProgress(125, 100), 0.0001f)

        assertEquals(0, TasbeehRepository.computeDiamondLitCount(10, 100))
        assertEquals(1, TasbeehRepository.computeDiamondLitCount(33, 100))
        assertEquals(2, TasbeehRepository.computeDiamondLitCount(67, 100))
        assertEquals(3, TasbeehRepository.computeDiamondLitCount(100, 100))
    }

    @Test
    fun iosWheelTimeConversion_roundTripsAll24Hours() {
        assertEquals(0, to24Hour(12, isPm = false))
        assertEquals(12, to24Hour(12, isPm = true))
        assertEquals(6, to24Hour(6, isPm = false))
        assertEquals(23, to24Hour(11, isPm = true))

        for (h24 in 0..23) {
            val (h12, isPm) = from24Hour(h24)
            assertEquals("Round-trip failed for $h24", h24, to24Hour(h12, isPm))
        }
    }

    @Test
    fun scholarlyTasbeehLibrary_parsesAll9CategoriesAnd38Entries_withOpenCountSupport() {
        val rawJson = resolveAppFile("src/main/assets/adhkar_tasbih_library.json").readText(Charsets.UTF_8)
        val parsed = TasbeehRepository.parseLibraryJson(rawJson)

        assertEquals("Expected 9 structured categories", 9, parsed.categories.size)
        assertTrue("Expected at least 38 verified tasbeeh entries (actual=${parsed.items.size})", parsed.items.size >= 38)

        val disputedCat = parsed.categories.find { it.id == "disputed" }
        assertNotNull("Disputed category must exist and be separated", disputedCat)
        assertTrue("Disputed category must be flagged as isDisputed", disputedCat!!.isDisputed)

        val sunnahEntriesWithRefs = parsed.items.filter { it.sourceReferences.isNotEmpty() }
        assertTrue("Sources dictionary must resolve references onto entries", sunnahEntriesWithRefs.size >= 20)

        // Verify Open Count Mode (target == null) cycles cleanly every 33 taps
        assertEquals(0f, TasbeehRepository.computeTasbeehProgress(0, null), 0.0001f)
        assertEquals(11f / 33f, TasbeehRepository.computeTasbeehProgress(11, null), 0.0001f)
        assertEquals(1f, TasbeehRepository.computeTasbeehProgress(33, null), 0.0001f)
        assertEquals(1, TasbeehRepository.computeDiamondLitCount(11, null))
        assertEquals(3, TasbeehRepository.computeDiamondLitCount(33, null))
    }

    @Test
    fun mosqueBoard_iqamahTimeCalculationAndThemes_areAccurate() {
        // Fajr +20m, Dhuhr/Asr/Isha +15m, Maghrib +10m, midnight rollover
        assertEquals("4:42", computeIqamahTime12Hour("04:22", 20))
        assertEquals("12:30", computeIqamahTime12Hour("12:15", 15))
        assertEquals("3:50", computeIqamahTime12Hour("15:35", 15))
        assertEquals("6:28", computeIqamahTime12Hour("18:18", 10))
        assertEquals("7:55", computeIqamahTime12Hour("19:40", 15))
        assertEquals("12:05", computeIqamahTime12Hour("23:50", 15))
        assertEquals("6:05", formatAdhanTime12Hour("06:05"))

        assertEquals("All 7 Mosque Board themes must be available", 7, MosqueBoardTheme.entries.size)
        MosqueBoardTheme.entries.forEach { theme ->
            assertTrue("Theme ${theme.name} must have a valid backgroundResId", theme.backgroundResId != 0)
        }
        assertEquals(MosqueBoardTheme.MAROON_DARK_WINE, MosqueBoardTheme.resolveForPrayer("الفجر", hourOfDay = 1))
        assertEquals(MosqueBoardTheme.SAPPHIRE_NAVY, MosqueBoardTheme.resolveForPrayer("الفجر", hourOfDay = 4))
        assertEquals(MosqueBoardTheme.ROYAL_BLUE_WHITE, MosqueBoardTheme.resolveForPrayer("الشروق", hourOfDay = 6))
        assertEquals(MosqueBoardTheme.BEIGE_ROYAL_BLUE, MosqueBoardTheme.resolveForPrayer("الظهر", hourOfDay = 12))
        assertEquals(MosqueBoardTheme.SILVER_SLATE_TEAL, MosqueBoardTheme.resolveForPrayer("العصر", hourOfDay = 15))
        assertEquals(MosqueBoardTheme.CRIMSON_CREAM, MosqueBoardTheme.resolveForPrayer("المغرب", hourOfDay = 18))
        assertEquals(MosqueBoardTheme.EMERALD_BLACK, MosqueBoardTheme.resolveForPrayer("العشاء", hourOfDay = 20))
    }

    @Test
    fun homeScreenWidgets_allFourRegisteredAndResizable() {
        val manifest = resolveAppFile("src/main/AndroidManifest.xml").readText(Charsets.UTF_8)
        assertTrue(manifest.contains("AzkarDailyWidgetProvider"))
        assertTrue(manifest.contains("PrayerBoardWidgetProvider"))
        assertTrue(manifest.contains("TasbeehQuickWidgetProvider"))
        assertTrue(manifest.contains("AzkarAlarmWidgetProvider"))

        val widgetXmls = listOf(
            "src/main/res/xml/widget_info_azkar_daily.xml",
            "src/main/res/xml/widget_info_prayer_board.xml",
            "src/main/res/xml/widget_info_tasbeeh_quick.xml",
            "src/main/res/xml/widget_info_azkar_alarm.xml"
        )
        for (path in widgetXmls) {
            val content = resolveAppFile(path).readText(Charsets.UTF_8)
            assertTrue(
                "$path must allow horizontal|vertical resizing",
                content.contains("android:resizeMode=\"horizontal|vertical\"")
            )
        }
    }

    @Test
    fun countdownManager_resolvesNextPrayerAccuratelyAcrossNightAndTimezones() {
        val timings = com.example.prayer.CachedPrayerTimes(
            hijriDate = "10 شوال 1446 هـ",
            gregorianDate = "9 أبريل 2025",
            dayName = "الأربعاء",
            fajr = "04:49",
            sunrise = "06:06",
            dhuhr = "12:23",
            asr = "15:48",
            maghrib = "18:39",
            isha = "19:55",
            midnight = "23:44",
            lastThird = "01:25"
        )
        val iqamah = mapOf("الفجر" to 20, "الظهر" to 15, "العصر" to 15, "المغرب" to 10, "العشاء" to 15)
        val tzId = "Asia/Riyadh"
        val tz = java.util.TimeZone.getTimeZone(tzId)

        fun timeMs(hour: Int, minute: Int): Long {
            return java.util.Calendar.getInstance(tz).apply {
                clear()
                set(2025, java.util.Calendar.APRIL, 9, hour, minute, 0)
            }.timeInMillis
        }

        // Critical regression test: at 9:00 PM (21:00), next prayer MUST be Fajr (NEVER Dhuhr)
        val at9Pm = com.example.prayer.CountdownManager.calculateCountdownState(
            currentTimeMillis = timeMs(21, 0),
            timings = timings,
            iqamahMinutesMap = iqamah,
            timezoneId = tzId
        )
        assertEquals("الفجر", at9Pm.nextPrayerName)
        assertEquals("العشاء", at9Pm.currentPrayerName)
        assertEquals(com.example.prayer.PrayerState.COUNTDOWN, at9Pm.state)
        assertEquals("07:49:00", at9Pm.countdownText)

        // Late night 23:55 -> Fajr
        val atLateNight = com.example.prayer.CountdownManager.calculateCountdownState(
            currentTimeMillis = timeMs(23, 55),
            timings = timings,
            iqamahMinutesMap = iqamah,
            timezoneId = tzId
        )
        assertEquals("الفجر", atLateNight.nextPrayerName)

        // Post-midnight 01:30 -> Fajr
        val at130Am = com.example.prayer.CountdownManager.calculateCountdownState(
            currentTimeMillis = timeMs(1, 30),
            timings = timings,
            iqamahMinutesMap = iqamah,
            timezoneId = tzId
        )
        assertEquals("الفجر", at130Am.nextPrayerName)

        // Mid-morning 11:00 -> Dhuhr
        val at11Am = com.example.prayer.CountdownManager.calculateCountdownState(
            currentTimeMillis = timeMs(11, 0),
            timings = timings,
            iqamahMinutesMap = iqamah,
            timezoneId = tzId
        )
        assertEquals("الظهر", at11Am.nextPrayerName)

        // During Isha Iqamah (20:05) -> current is Isha, next is Fajr
        val duringIshaIqamah = com.example.prayer.CountdownManager.calculateCountdownState(
            currentTimeMillis = timeMs(20, 5),
            timings = timings,
            iqamahMinutesMap = iqamah,
            timezoneId = tzId
        )
        assertEquals("العشاء", duringIshaIqamah.currentPrayerName)
        assertEquals("الفجر", duringIshaIqamah.nextPrayerName)
        assertEquals(com.example.prayer.PrayerState.IQAMAH, duringIshaIqamah.state)

        // Arabic-Indic digits + timezone suffix robustness at 21:00
        val arabicTimings = timings.copy(
            fajr = "٠٤:٤٩ (+03)",
            isha = "١٩:٥٥ (+03)"
        )
        val robustAt9Pm = com.example.prayer.CountdownManager.calculateCountdownState(
            currentTimeMillis = timeMs(21, 0),
            timings = arabicTimings,
            iqamahMinutesMap = iqamah,
            timezoneId = tzId
        )
        assertEquals("الفجر", robustAt9Pm.nextPrayerName)
    }

    @Test
    fun compassMath_smoothsWraparoundAngles_andValidatesLevelTilt() {
        // Wraparound across 359° -> 2° must move clockwise through 0°, NEVER through 180°
        val blended = com.example.prayer.CompassMath.circularLowPassFilter(359f, 2f, 0.5f)
        assertTrue("Expected wraparound angle near 0.5° (actual=$blended)", blended < 5f || blended > 355f)

        val deltaRight = com.example.prayer.CompassMath.shortestSignedDeltaDegrees(targetDeg = 10.0, currentDeg = 350.0)
        assertEquals(20f, deltaRight, 0.01f)

        val deltaLeft = com.example.prayer.CompassMath.shortestSignedDeltaDegrees(targetDeg = 350.0, currentDeg = 10.0)
        assertEquals(-20f, deltaLeft, 0.01f)

        assertTrue(com.example.prayer.CompassMath.isLevelForCompass(pitchDeg = 4f, rollDeg = -6f))
        assertFalse(com.example.prayer.CompassMath.isLevelForCompass(pitchDeg = 38f, rollDeg = 2f))
        assertFalse(com.example.prayer.CompassMath.isLevelForCompass(pitchDeg = 3f, rollDeg = -32f))
    }

    @Test
    fun tasbeehWidgetGeometry_keepsAllBeadsInsideSafeBounds_andAdvancesPerTap() {
        val sizes = listOf(440f to 520f, 500f to 500f, 640f to 420f, 360f to 440f)
        for ((w, h) in sizes) {
            val beadSize = com.example.widget.WidgetCardRenderer.WidgetTasbeehGeometry.beadSizeFor(w, h)
            val halfBead = beadSize * 0.5f
            for (i in 0..40) {
                val t = i / 40f
                val (x, y, _) = com.example.widget.WidgetCardRenderer.WidgetTasbeehGeometry.sampleCradleArcPoint(t, w, h)
                assertTrue("Bead x=$x clips left on ($w x $h)", x - halfBead >= 0f)
                assertTrue("Bead x=$x clips right on ($w x $h)", x + halfBead <= w)
                assertTrue("Bead y=$y overlaps top buttons on ($w x $h)", y - halfBead >= h * 0.48f)
                assertTrue("Bead y=$y clips bottom on ($w x $h)", y + halfBead <= h)
            }
        }
        val p1 = com.example.widget.WidgetCardRenderer.WidgetTasbeehGeometry.activeBeadProgressForTap(1)
        val p2 = com.example.widget.WidgetCardRenderer.WidgetTasbeehGeometry.activeBeadProgressForTap(2)
        val p3 = com.example.widget.WidgetCardRenderer.WidgetTasbeehGeometry.activeBeadProgressForTap(3)
        val p4 = com.example.widget.WidgetCardRenderer.WidgetTasbeehGeometry.activeBeadProgressForTap(4)
        assertTrue("Consecutive taps must visibly advance active bead", p1 < p2 && p2 < p3 && p3 < p4)
    }

    @Test
    fun propheticDuas_newGeneratedStoryArtwork_keysAreValidAndMapped() {
        val expectedKeys = listOf(
            "ibrahim_sanctuary",
            "yaqub_yusuf",
            "prophets_desert",
            "kahf_light",
            "companions_lantern",
            "rabbana_quran",
            "angels_sky",
            "aisha_courtyard"
        )
        for (key in expectedKeys) {
            val res = PropheticDuasRepository.resolveDrawableRes(key)
            assertTrue("Expected valid drawable for key '$key'", res != 0)
        }
        val rawJson = resolveAppFile("src/main/assets/prophetic_duas.json").readText(Charsets.UTF_8)
        for (key in expectedKeys) {
            assertTrue("Expected '$key' to be used in prophetic_duas.json", rawJson.contains("\"$key\""))
        }
    }

    @Test
    fun weatherRepository_buildsHttpsUrl_mapsWmo_andChecksCacheFreshness() {
        val url = com.example.prayer.WeatherRepository.buildOpenMeteoUrl(12.7796, 45.0385)
        assertTrue(url.startsWith("https://api.open-meteo.com/v1/forecast?"))
        assertTrue(url.contains("latitude=12.7796"))
        assertTrue(url.contains("longitude=45.0385"))
        assertTrue(url.contains("current=temperature_2m,weather_code"))

        val (sunnyText, sunnySym) = com.example.prayer.WeatherRepository.mapWmoCode(0)
        assertEquals("صافٍ", sunnyText)
        assertEquals(com.example.prayer.WeatherSymbol.SUNNY, sunnySym)

        val (_, rainSym) = com.example.prayer.WeatherRepository.mapWmoCode(61)
        assertEquals(com.example.prayer.WeatherSymbol.RAIN, rainSym)

        val (_, stormSym) = com.example.prayer.WeatherRepository.mapWmoCode(95)
        assertEquals(com.example.prayer.WeatherSymbol.STORM, stormSym)

        val now = 1_700_000_000_000L
        val cached = com.example.prayer.WeatherInfo(
            temperatureC = 25,
            weatherCode = 0,
            conditionAr = "صافٍ",
            symbol = com.example.prayer.WeatherSymbol.SUNNY,
            latitude = 12.78,
            longitude = 45.04,
            updatedAtMillis = now - 5 * 60_000L
        )
        assertTrue(com.example.prayer.WeatherRepository.buildMetNoUrl(12.7796, 45.0385).startsWith("https://api.met.no/weatherapi/locationforecast/2.0/compact?"))
        assertTrue(com.example.prayer.WeatherRepository.buildWttrUrl(12.7796, 45.0385).startsWith("https://wttr.in/12.7796,45.0385?format=j1"))

        assertTrue(com.example.prayer.WeatherRepository.isCacheFresh(cached, 12.78, 45.04, now))
        assertFalse("Stale cache must refresh", com.example.prayer.WeatherRepository.isCacheFresh(cached, 12.78, 45.04, now + 60 * 60_000L))
        assertFalse("Moved city must refresh", com.example.prayer.WeatherRepository.isCacheFresh(cached, 24.71, 46.67, now))
        assertEquals("21 ديسمبر 2026", com.example.ui.toWesternDigits("٢١ ديسمبر ٢٠٢٦"))
    }

    @Test
    fun appFontChoice_defaultsToLateefExtraBold_andMapsAllFiveFonts() {
        assertEquals(5, com.example.model.AppFontChoice.entries.size)
        assertEquals(com.example.model.AppFontChoice.LATEEF_EXTRABOLD, com.example.model.AppFontChoice.fromKey(null))
        assertEquals(com.example.model.AppFontChoice.LATEEF_EXTRABOLD, com.example.model.AppFontChoice.fromKey("unknown"))
        assertEquals(com.example.model.AppFontChoice.LATEEF_EXTRABOLD, com.example.model.AppFontChoice.fromKey("lateef_extrabold"))
        assertEquals(com.example.model.AppFontChoice.FASEH, com.example.model.AppFontChoice.fromKey("faseh"))
        assertEquals(com.example.model.AppFontChoice.THICK_NASKH_SWASH, com.example.model.AppFontChoice.fromKey("thick_naskh_swash"))
        assertEquals(com.example.model.AppFontChoice.ARSENICA, com.example.model.AppFontChoice.fromKey("arsenica"))
        assertEquals(com.example.model.AppFontChoice.ALMARAI, com.example.model.AppFontChoice.fromKey("almarai"))
    }

    @Test
    fun smartAzkarReminderCalculator_schedulesPrayerAnchoredWindows_fridayAndRollover() {
        val tz = java.util.TimeZone.getTimeZone("Asia/Riyadh")
        val friday = java.util.Calendar.getInstance(tz).apply {
            set(2026, java.util.Calendar.DECEMBER, 18, 8, 0, 0) // Friday
            set(java.util.Calendar.MILLISECOND, 0)
        }
        val saturday = (friday.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_YEAR, 1) }

        val fridayList = com.example.prayer.SmartAzkarReminderCalculator.buildDailyCandidates(
            friday, "05:10", "06:30", "14:55", "18:35"
        )
        val saturdayList = com.example.prayer.SmartAzkarReminderCalculator.buildDailyCandidates(
            saturday, "05:11", "06:31", "14:56", "18:36"
        )

        assertTrue("Friday must include FRIDAY_SALAWAT slot", fridayList.any { it.slot == com.example.prayer.SmartReminderSlot.FRIDAY_SALAWAT })
        assertFalse("Saturday must not include FRIDAY_SALAWAT slot", saturdayList.any { it.slot == com.example.prayer.SmartReminderSlot.FRIDAY_SALAWAT })

        // At 08:00 on Friday -> next is FRIDAY_SALAWAT (10:30)
        val at8Am = com.example.prayer.SmartAzkarReminderCalculator.pickNextReminder(friday.timeInMillis, fridayList, saturdayList)
        assertEquals(com.example.prayer.SmartReminderSlot.FRIDAY_SALAWAT, at8Am?.slot)

        // At 23:30 on Friday -> rolls over cleanly to Saturday MORNING
        val lateFriday = (friday.clone() as java.util.Calendar).apply { set(java.util.Calendar.HOUR_OF_DAY, 23); set(java.util.Calendar.MINUTE, 30) }
        val atNight = com.example.prayer.SmartAzkarReminderCalculator.pickNextReminder(lateFriday.timeInMillis, fridayList, saturdayList)
        assertEquals(com.example.prayer.SmartReminderSlot.MORNING, atNight?.slot)
        assertTrue(atNight!!.triggerAtMillis > lateFriday.timeInMillis)
    }

    @Test
    fun alarmSoundPlayer_replacesAdhanAndIqamahWithNewSounds_andMigratesLegacyKeys() {
        val defaults = com.example.alarm.AlarmSoundPlayer.DEFAULT_SOUNDS
        assertEquals(3, defaults.size)
        assertEquals("صوت ١", defaults[0].displayName)
        assertEquals("raw:alarm_sound_1", defaults[0].key)
        assertEquals("صوت ٢", defaults[1].displayName)
        assertEquals("raw:alarm_sound_2", defaults[1].key)
        assertEquals("نغمة الجهاز الافتراضية", defaults[2].displayName)
        assertEquals("system_default", defaults[2].key)

        assertFalse(defaults.any { it.key.contains("adhan", ignoreCase = true) || it.key.contains("iqamah", ignoreCase = true) })

        // Legacy migrations
        assertEquals("raw:alarm_sound_1", com.example.alarm.AlarmSoundPlayer.normalizeLegacyAzkarSoundKey("raw:adhan"))
        assertEquals("raw:alarm_sound_1", com.example.alarm.AlarmSoundPlayer.normalizeLegacyAzkarSoundKey("raw:iqamah"))
        assertEquals("raw:alarm_sound_1", com.example.alarm.AlarmSoundPlayer.normalizeLegacyAzkarSoundKey("soft_bell.wav"))
        assertEquals("raw:alarm_sound_1", com.example.alarm.AlarmSoundPlayer.normalizeLegacyAzkarSoundKey(null))
        assertEquals("raw:alarm_sound_2", com.example.alarm.AlarmSoundPlayer.normalizeLegacyAzkarSoundKey("raw:alarm_sound_2"))
        assertEquals("system_default", com.example.alarm.AlarmSoundPlayer.normalizeLegacyAzkarSoundKey("system_default"))
        assertEquals("custom:/data/my_sound.mp3", com.example.alarm.AlarmSoundPlayer.normalizeLegacyAzkarSoundKey("custom:/data/my_sound.mp3"))
    }

    @Test
    fun rugWallpapers_existAtFullQuality_andAreRegistered() {
        val rugNames = listOf(
            "wp_rug_heritage_green",
            "wp_rug_turquoise_floral",
            "wp_rug_ivory_plum",
            "wp_rug_warm_amber"
        )
        val settingsManagerSrc = resolveAppFile("src/main/java/com/example/model/SettingsManager.kt").readText(Charsets.UTF_8)
        val settingsScreenSrc = resolveAppFile("src/main/java/com/example/ui/SettingsScreen.kt").readText(Charsets.UTF_8)

        rugNames.forEach { name ->
            val file = resolveAppFile("src/main/res/drawable-nodpi/$name.jpg")
            assertTrue("Wallpaper $name must remain full original quality (>900KB)", file.length() > 900_000L)
            assertTrue("SettingsManager must register $name", settingsManagerSrc.contains("R.drawable.$name"))
            assertTrue("SettingsScreen must display $name", settingsScreenSrc.contains("R.drawable.$name"))
        }
    }

    @Test
    fun azkarScrollController_calibratesSpeeds_andJumpsBetweenExactCards() {
        val speeds = com.example.ui.AzkarScrollSpeed.entries
        assertEquals(5, speeds.size)
        assertTrue("Speeds must be strictly ascending", speeds.zipWithNext().all { (a, b) -> b.dpPerSecond > a.dpPerSecond })

        // Normal 16ms frame at 2x density
        val normalStep = com.example.ui.computeFrameScrollDeltaPx(speedDpPerSec = 58f, density = 2f, frameDeltaNanos = 16_000_000L)
        assertEquals(58f * 2f * 0.016f, normalStep, 0.01f)

        // Frame spike (>50ms) must clamp to 50ms to prevent sudden jumps
        val clampedStep = com.example.ui.computeFrameScrollDeltaPx(speedDpPerSec = 58f, density = 2f, frameDeltaNanos = 400_000_000L)
        assertEquals(58f * 2f * 0.05f, clampedStep, 0.01f)

        // Active Zikr index maps header(0) -> 1, cards 1..12 -> 1..12
        assertEquals(1, com.example.ui.computeActiveZikrIndex(firstVisibleItemIndex = 0, totalAzkar = 12))
        assertEquals(4, com.example.ui.computeActiveZikrIndex(firstVisibleItemIndex = 4, totalAzkar = 12))
        assertEquals(12, com.example.ui.computeActiveZikrIndex(firstVisibleItemIndex = 15, totalAzkar = 12))

        // Next jump skips current card straight to next card index (clamped)
        assertEquals(1, com.example.ui.computeNextZikrLazyIndex(firstVisibleItemIndex = 0, totalAzkar = 12))
        assertEquals(4, com.example.ui.computeNextZikrLazyIndex(firstVisibleItemIndex = 3, totalAzkar = 12))
        assertEquals(12, com.example.ui.computeNextZikrLazyIndex(firstVisibleItemIndex = 12, totalAzkar = 12))

        // Previous jump snaps to top of current card if scrolled past threshold, else jumps to previous card
        assertEquals(3, com.example.ui.computePreviousZikrLazyIndex(firstVisibleItemIndex = 3, firstVisibleItemScrollOffset = 220, totalAzkar = 12))
        assertEquals(2, com.example.ui.computePreviousZikrLazyIndex(firstVisibleItemIndex = 3, firstVisibleItemScrollOffset = 20, totalAzkar = 12))
        assertEquals(1, com.example.ui.computePreviousZikrLazyIndex(firstVisibleItemIndex = 1, firstVisibleItemScrollOffset = 0, totalAzkar = 12))
    }

    @Test
    fun bundledFonts_andRotatingVerses_andSpotlightTour_areValidAndBounded() {
        val fontDir = resolveAppFile("src/main/res/font")
        listOf(
            "barlow_semi_condensed_regular.ttf",
            "barlow_semi_condensed_semibold.ttf",
            "barlow_semi_condensed_bold.ttf",
            "barlow_semi_condensed_extrabold.ttf",
            "almarai_regular.ttf",
            "almarai_bold.ttf",
            "almarai_extrabold.ttf",
            "quran_font.ttf",
            "lateef_extrabold.ttf"
        ).forEach { fileName ->
            val f = java.io.File(fontDir, fileName)
            assertTrue("Missing bundled font: $fileName", f.exists() && f.length() > 10_000L)
        }

        // Animated Quranic verses on the Mosque Prayer Board
        assertTrue("Expected at least 6 rotating Quranic verses", com.example.ui.MosqueBoardVerses.size >= 6)
        assertTrue(com.example.ui.MosqueBoardVerses.all { it.isNotBlank() && !it.contains("﴿") && !it.contains("﴾") })

        // Live Interactive Spotlight Tour covers all 5 real app screens with valid clamped rects
        val steps = com.example.ui.defaultSpotlightTourSteps
        assertEquals(5, steps.size)
        assertEquals(
            setOf("categories", "prayer", "tasbeeh", "settings"),
            steps.filter { it.id != com.example.ui.SpotlightTargetId.AZKAR_RAIL }.map { it.routeForNavigation }.toSet()
        )
        steps.forEach { step ->
            val r = com.example.ui.computeSpotlightCutoutRect(
                stepId = step.id,
                reportedRect = null,
                viewportWidthPx = 1080f,
                viewportHeightPx = 2400f,
                paddingPx = 16f
            )
            assertTrue("Cutout width must be positive for ${step.id}", r.width > 50f)
            assertTrue("Cutout height must be positive for ${step.id}", r.height > 50f)
            assertTrue("Cutout must stay inside screen bounds for ${step.id}", r.left >= 0f && r.right <= 1080f && r.top >= 0f && r.bottom <= 2400f)
        }
    }

    @Test
    fun prayerBoardFontMetrics_providesBoundedOpticalScalingForAllFonts() {
        val choices = com.example.model.AppFontChoice.entries
        assertEquals(5, choices.size)
        choices.forEach { choice ->
            val m = com.example.ui.theme.prayerBoardFontMetrics(choice)
            assertTrue("nameScale out of range for $choice", m.nameScale in 0.75f..1.35f)
            assertTrue("headerScale out of range for $choice", m.headerScale in 0.75f..1.35f)
            assertTrue("dateScale out of range for $choice", m.dateScale in 0.75f..1.35f)
            assertTrue("verseScale out of range for $choice", m.verseScale in 0.75f..1.35f)
        }
        val lateef = com.example.ui.theme.prayerBoardFontMetrics(com.example.model.AppFontChoice.LATEEF_EXTRABOLD)
        val naskh = com.example.ui.theme.prayerBoardFontMetrics(com.example.model.AppFontChoice.THICK_NASKH_SWASH)
        assertTrue("Lateef optical scale should exceed Thick Naskh Swash", lateef.nameScale > naskh.nameScale)
    }

    @Test
    fun widgetTasbeehGeometry_andDraggableRail_computeValidMotionAndBounds() {
        val swing0 = com.example.widget.WidgetCardRenderer.WidgetTasbeehGeometry.shamsaSwingDegrees(0)
        val swing1 = com.example.widget.WidgetCardRenderer.WidgetTasbeehGeometry.shamsaSwingDegrees(1)
        assertEquals(0f, swing0, 0.001f)
        assertTrue("Shamsa must swing visibly on tap", kotlin.math.abs(swing1) > 1f && kotlin.math.abs(swing1) <= 10f)

        val step = 0.088f
        val adv0 = com.example.widget.WidgetCardRenderer.WidgetTasbeehGeometry.beadChainAdvanceFraction(0, step)
        val adv1 = com.example.widget.WidgetCardRenderer.WidgetTasbeehGeometry.beadChainAdvanceFraction(1, step)
        assertEquals(0f, adv0, 0.0001f)
        assertTrue("Bead chain advance must stay strictly within slot step", adv1 in 0f..step)

        assertTrue(com.example.ui.computeRailSnapRight(centerX = 780f, containerWidth = 1080f))
        assertFalse(com.example.ui.computeRailSnapRight(centerX = 240f, containerWidth = 1080f))
        assertEquals(0.14f, com.example.ui.clampRailVerticalFraction(-0.5f), 0.0001f)
        assertEquals(0.84f, com.example.ui.clampRailVerticalFraction(1.4f), 0.0001f)
        assertEquals(0.56f, com.example.ui.clampRailVerticalFraction(0.56f), 0.0001f)
    }

    @Test
    fun composePainterResources_neverReferenceUnsupportedXmlDrawables() {
        val javaRoot = resolveAppFile("src/main/java")
        val drawableDir = resolveAppFile("src/main/res/drawable")
        val unsupportedXmlNames = drawableDir.listFiles()
            .orEmpty()
            .filter { it.extension == "xml" }
            .filter { xml ->
                val text = xml.readText(Charsets.UTF_8)
                text.contains("<layer-list") ||
                    text.contains("<shape") ||
                    text.contains("<selector") ||
                    text.contains("<ripple") ||
                    text.contains("<adaptive-icon")
            }
            .map { it.nameWithoutExtension }
            .toSet()

        assertTrue("Expected unsupported XML drawables scan to find ic_launcher_foreground", "ic_launcher_foreground" in unsupportedXmlNames)

        val painterRegex = Regex("""painterResource\(\s*(?:id\s*=\s*)?(?:com\.example\.)?R\.drawable\.([A-Za-z0-9_]+)\s*\)""")
        val offending = mutableListOf<String>()
        javaRoot.walkTopDown().filter { it.extension == "kt" }.forEach { file ->
            val content = file.readText(Charsets.UTF_8)
            painterRegex.findAll(content).forEach { match ->
                val resName = match.groupValues[1]
                if (resName in unsupportedXmlNames) {
                    offending.add("${file.name}: R.drawable.$resName")
                }
            }
        }
        assertTrue(
            "Compose painterResource must NEVER load <layer-list>/<shape>/<selector>/<ripple> XML drawables (causes black screen crash on launch!): $offending",
            offending.isEmpty()
        )
    }

    @Test
    fun prayerBoardWidget_andAdaptiveIcons_areProperlyConfigured() {
        val widgetXml = resolveAppFile("src/main/res/layout/widget_prayer_board.xml").readText(Charsets.UTF_8)
        assertFalse("Prayer Board widget must NOT use native TextClock (reverses Arabic digits)", widgetXml.contains("<TextClock"))
        assertTrue("Prayer Board widget must use dark high-contrast refresh pill", widgetXml.contains("@drawable/widget_prayer_refresh_pill"))
        assertTrue("Prayer Board widget must reserve safe bottom padding", widgetXml.contains("android:paddingBottom="))

        val bgXml = resolveAppFile("src/main/res/drawable/ic_launcher_background.xml").readText(Charsets.UTF_8)
        assertTrue("Adaptive icon background must match #000000 logo corner color", bgXml.contains("#000000"))

        val adaptiveXml = resolveAppFile("src/main/res/mipmap-anydpi-v26/ic_launcher.xml").readText(Charsets.UTF_8)
        assertTrue("Adaptive icon must reference @drawable/ic_launcher_foreground", adaptiveXml.contains("@drawable/ic_launcher_foreground"))

        val roundAdaptiveXml = resolveAppFile("src/main/res/mipmap-anydpi-v26/ic_launcher_round.xml").readText(Charsets.UTF_8)
        assertTrue("Round adaptive icon must reference @drawable/ic_launcher_foreground", roundAdaptiveXml.contains("@drawable/ic_launcher_foreground"))

        listOf("mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi").forEach { density ->
            val dir = resolveAppFile("src/main/res/mipmap-$density")
            assertTrue("Missing $density/ic_launcher.png", File(dir, "ic_launcher.png").exists())
            assertTrue("Missing $density/ic_launcher_round.png", File(dir, "ic_launcher_round.png").exists())
            assertFalse("Stale template $density/ic_launcher.webp must be removed", File(dir, "ic_launcher.webp").exists())
            assertFalse("Stale template $density/ic_launcher_round.webp must be removed", File(dir, "ic_launcher_round.webp").exists())
        }
    }
}

package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.model.ZikrData
import com.example.model.ZikrNarrativeParser
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExampleUnitTest {

    @Test
    fun testAdhkarLoadingAndAuthenticity() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        ZikrData.loadData(context)

        val categories = ZikrData.categoriesFlow.value
        assertFalse("Categories should not be empty", categories.isEmpty())

        val morningCat = categories.find { it.title.contains("الصباح") }
        assertNotNull("Morning category must exist", morningCat)

        val eveningCat = categories.find { it.title.contains("المساء") }
        assertNotNull("Evening category must exist", eveningCat)

        // 1. Verify 100-time Protection Dhikr in Morning
        val morningTahleel = morningCat!!.azkar.find { it.id == 1033 }
        assertNotNull("Morning 100x Tahleel must be present", morningTahleel)
        assertEquals("Count must be exactly 100", 100, morningTahleel!!.count)
        assertFalse("100x Tahleel is a prophetic supplication, not a Quran Surah", morningTahleel.isQuran)
        assertNull("Surah name must be null for 100x Tahleel", morningTahleel.surahName)
        assertTrue(morningTahleel.text.contains("لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ"))
        assertTrue(morningTahleel.text.contains("لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ"))

        // 2. Verify 100-time Protection Dhikr in Evening
        val eveningTahleel = eveningCat!!.azkar.find { it.id == 1182 }
        assertNotNull("Evening 100x Tahleel must be present", eveningTahleel)
        assertEquals("Count must be exactly 100", 100, eveningTahleel!!.count)
        assertFalse("100x Tahleel is a prophetic supplication, not a Quran Surah", eveningTahleel.isQuran)
        assertNull("Surah name must be null for 100x Tahleel", eveningTahleel.surahName)

        // 3. Verify Quranic verses are accurately classified
        val ayatAlKursi = morningCat.azkar.find { it.id == 311 }
        assertNotNull("Ayat Al-Kursi must exist in Morning Azkar", ayatAlKursi)
        assertTrue("Ayat Al-Kursi must be isQuran = true", ayatAlKursi!!.isQuran)
        assertEquals("آيَةُ الْكُرْسِيِّ", ayatAlKursi.surahName)
        assertEquals("سُورَةُ البَقَرَةِ - الآيَة: ٢٥٥", ayatAlKursi.surahSubtitle)

        // 4. Verify Evening Azkar has Khawateem Al-Baqarah immediately after Ayat Al-Kursi
        val eveningKursiIndex = eveningCat.azkar.indexOfFirst { it.surahName?.contains("الْكُرْسِيِّ") == true || it.id == 3102 }
        assertTrue("Ayat Al-Kursi must be present in Evening Azkar", eveningKursiIndex >= 0)
        val eveningNextZikr = eveningCat.azkar[eveningKursiIndex + 1]
        assertTrue("Khawateem Al-Baqarah must immediately follow Ayat Al-Kursi in Evening", 
            eveningNextZikr.surahSubtitle?.contains("خَوَاتِيمُ") == true || eveningNextZikr.text.contains("آمَنَ الرَّسُولُ"))
        assertTrue("Khawateem Al-Baqarah must be marked as Quran", eveningNextZikr.isQuran)

        // 5. Verify Sleep Azkar has full Surah Al-Mulk immediately after Ayat Al-Kursi
        val sleepCat = categories.find { it.title.contains("النوم") }
        assertNotNull("Sleep category must exist", sleepCat)
        val sleepKursiIndex = sleepCat!!.azkar.indexOfFirst { it.surahName?.contains("الْكُرْسِيِّ") == true || it.id == 2406 }
        assertTrue("Ayat Al-Kursi must be present in Sleep Azkar", sleepKursiIndex >= 0)
        val sleepNextZikr = sleepCat.azkar[sleepKursiIndex + 1]
        assertEquals("Surah Al-Mulk must immediately follow Ayat Al-Kursi in Sleep Azkar", "سُورَةُ المُلْكِ", sleepNextZikr.surahName)
        assertTrue("Surah Al-Mulk must be isQuran = true", sleepNextZikr.isQuran)
        assertTrue("Surah Al-Mulk must contain first verse", sleepNextZikr.text.contains("تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ"))
        assertTrue("Surah Al-Mulk must contain last verse", sleepNextZikr.text.contains("بِمَاءٍ مَّعِينٍ"))

        // 6. Verify Prophet Prayer (الصلاة على النبي بعد التشهد) has Hadith text & context (Issue reported by user)
        val prayerCat = categories.find { it.title.contains("الصلاة على النبي") }
        assertNotNull("Category for prayer upon Prophet must exist", prayerCat)
        val zikr2119 = prayerCat!!.azkar.find { it.id == 2119 }
        assertNotNull("Zikr 2119 must exist", zikr2119)
        assertFalse("Core text of 2119 must not be empty", zikr2119!!.text.isBlank())
        assertTrue("Core text should contain prophetic words", zikr2119.text.contains("اللَّهُمَّ صَلِّ عَلَى مُحَمَّدٍ"))
        assertNotNull("Hadith context must NOT be null for 2119", zikr2119.hadithContext)
        assertTrue("Hadith context should contain full companion narrative", zikr2119.hadithContext!!.contains("عَنْ أَبِي حُمَيْدٍ السَّاعِدِيِّ"))
        assertNotNull("Hadith source must NOT be null for 2119", zikr2119.hadithSource)
        assertTrue("Hadith source should reference Bukhari and Muslim", zikr2119.hadithSource!!.contains("البخاري") && zikr2119.hadithSource!!.contains("مسلم"))
        assertEquals("متفق عليه", zikr2119.hadithGrading)
    }
}

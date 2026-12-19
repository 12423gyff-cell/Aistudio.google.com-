package com.example.model

import android.content.Context
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Brightness2
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.FamilyRestroom
import androidx.compose.material.icons.outlined.Healing
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VolunteerActivism
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.InputStreamReader

object ZikrData {
    private val _categoriesFlow = MutableStateFlow<List<Category>>(emptyList())
    val categoriesFlow: StateFlow<List<Category>> = _categoriesFlow.asStateFlow()

    private val _isLoadingFlow = MutableStateFlow(false)
    val isLoadingFlow: StateFlow<Boolean> = _isLoadingFlow.asStateFlow()

    private val _errorFlow = MutableStateFlow<String?>(null)
    val errorFlow: StateFlow<String?> = _errorFlow.asStateFlow()

    private var isLoaded = false
    private val loadMutex = Mutex()

    fun getCategoryIcon(title: String): ImageVector {
        return when {
            title.contains("الصباح") -> Icons.Outlined.WbSunny
            title.contains("المساء") || title.contains("النوم") || title.contains("الليل") -> Icons.Outlined.Brightness2
            title.contains("الاستيقاظ") -> Icons.Outlined.WbSunny
            title.contains("المسجد") || title.contains("الصلاة") || title.contains("الأذان") || title.contains("آذان") -> Icons.Outlined.Mosque
            title.contains("المنزل") || title.contains("البيت") -> Icons.Outlined.Home
            title.contains("المرض") || title.contains("المريض") || title.contains("وجع") -> Icons.Outlined.Healing
            title.contains("الهم") || title.contains("الكرب") || title.contains("الخوف") || title.contains("الوسوسة") || title.contains("الشيطان") -> Icons.Outlined.Shield
            title.contains("السفر") -> Icons.Outlined.Notifications
            title.contains("الميت") || title.contains("قبر") || title.contains("عزاء") -> Icons.Outlined.AccountBalance
            title.contains("الريح") || title.contains("الرعد") || title.contains("مطر") -> Icons.Outlined.Cloud
            title.contains("طعام") || title.contains("شراب") || title.contains("صائم") || title.contains("إفطار") -> Icons.Outlined.Restaurant
            title.contains("تزوج") -> Icons.Outlined.FamilyRestroom
            title.contains("غضب") -> Icons.Outlined.WarningAmber
            title.contains("قرآن") -> Icons.AutoMirrored.Outlined.MenuBook
            title.contains("استغفار") || title.contains("توبة") || title.contains("تسبيح") -> Icons.Outlined.VolunteerActivism
            else -> Icons.AutoMirrored.Outlined.MenuBook
        }
    }

    suspend fun loadData(context: Context) {
        if (isLoaded && _categoriesFlow.value.isNotEmpty()) return

        loadMutex.withLock {
            if (isLoaded && _categoriesFlow.value.isNotEmpty()) return@withLock
            _isLoadingFlow.value = true

            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                try {
                    val inputStream = context.assets.open("hisn.json")
                    val isr = InputStreamReader(inputStream, "UTF-8")
                    val jsonString = isr.readText()
                    isr.close()

                    val jsonArray = org.json.JSONArray(jsonString)
                    val loadedCategories = mutableListOf<Category>()
                    var categoryId = 1

                    for (c in 0 until jsonArray.length()) {
                        val categoryObj = jsonArray.getJSONObject(c)
                        val categoryName = categoryObj.getString("title")
                        val array = categoryObj.getJSONArray("azkar")
                        val azkarList = mutableListOf<Zikr>()

                        if (categoryName.contains("الذكر بعد الفراغ من الوضوء")) {
                            // Authentic, complete Hadiths of Wudu with precise takhrij
                            azkarList.add(
                                Zikr(
                                    id = 1101,
                                    text = "أَشْهَدُ أَنْ لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، وَأَشْهَدُ أَنَّ مُحَمَّداً عَبْدُهُ وَرَسُولُهُ، اللَّهُمَّ اجْعَلْنِي مِنَ التَّوَّابِينَ وَاجْعَلْنِي مِنَ الْمُتَطَهِّرِينَ",
                                    count = 1,
                                    instructions = "يُقال مرّة واحدة عقب الفراغ من الوضوء",
                                    hadithPreamble = "عَنْ عُمَرَ بْنِ الْخَطَّابِ رَضِيَ اللَّهُ عَنْهُ قَالَ: قَالَ رَسُولُ اللَّهِ ﷺ:",
                                    hadithContext = "«مَا مِنْكُمْ مِنْ أَحَدٍ يَتَوَضَّأُ فَيُبْلِغُ - أَوْ فَيُسْبِغُ - الْوُضُوءَ ثُمَّ يَقُولُ: أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، وَأَشْهَدُ أَنَّ مُحَمَّدًا عَبْدُهُ وَرَسُولُهُ؛ إِلَّا فُتِحَتْ لَهُ أَبْوَابُ الْجَنَّةِ الثَّمَانِيَةُ يَدْخُلُ مِنْ أَيِّهَا شَاءَ» (رواه مسلم)، وزاد الترمذي: «اللَّهُمَّ اجْعَلْنِي مِنَ التَّوَّابِينَ وَاجْعَلْنِي مِنَ الْمُتَطَهِّرِينَ»",
                                    hadithSource = "رواه مسلم في صحيحه وزاد الترمذي وصححه الألباني",
                                    hadithGrading = "صحيح"
                                )
                            )
                            azkarList.add(
                                Zikr(
                                    id = 1102,
                                    text = "سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ، أَشْهَدُ أَنْ لاَ إِلَهَ إِلاَّ أَنْتَ، أَسْتَغْفِرُكَ وَأَتُوبُ إِلَيْكَ",
                                    count = 1,
                                    instructions = "يُقال مرّة واحدة عقب الفراغ من الوضوء",
                                    hadithPreamble = "عَنْ أَبِي سَعِيدٍ الْخُدْرِيِّ رَضِيَ اللَّهُ عَنْهُ قَالَ: قَالَ رَسُولُ اللَّهِ ﷺ:",
                                    hadithContext = "«مَنْ تَوَضَّأَ فَقَالَ: سُبْحَانَكَ اللَّهُمَّ وَبِحَمْدِكَ، أَشْهَدُ أَنْ لَا إِلَهَ إِلَّا أَنْتَ، أَسْتَغْفِرُكَ وَأَتُوبُ إِلَيْكَ؛ كُتِبَ فِي رَقٍّ، ثُمَّ طُبِعَ بِطَابَعٍ، فَلَمْ يُكْسَرْ إِلَى يَوْمِ الْقِيَامَةِ»",
                                    hadithSource = "رواه النسائي في «عمل اليوم والليلة» والحاكم وصححه الألباني",
                                    hadithGrading = "صحيح"
                                )
                            )
                        } else if (categoryName.contains("الذكر قبل الوضوء")) {
                            azkarList.add(
                                Zikr(
                                    id = 1001,
                                    text = "بِسْمِ اللَّهِ",
                                    count = 1,
                                    instructions = "يُقال عند ابتداء الوضوء",
                                    hadithPreamble = "عَنْ أَبِي هُرَيْرَةَ رَضِيَ اللَّهُ عَنْهُ قَالَ: قَالَ رَسُولُ اللَّهِ ﷺ:",
                                    hadithContext = "«لَا وُضُوءَ لِمَنْ لَمْ يَذْكُرِ اسْمَ اللَّهِ عَلَيْهِ» (رواه أبو داود وابن ماجه وأحمد)",
                                    hadithSource = "رواه أبو داود وابن ماجه وأحمد وصححه الألباني",
                                    hadithGrading = "حسن / صحيح"
                                )
                            )
                        } else {
                            for (i in 0 until array.length()) {
                                val item = array.getJSONObject(i)
                                val zikrId = item.optInt("Id", i)
                                val zekrText = item.optString("zekr", "")
                                val instructions = item.optString("reference", "").takeIf { it.isNotBlank() }
                                val jsonSource = item.optString("hadith_source", "").takeIf { it.isNotBlank() }
                                val jsonGrading = item.optString("hadith_grading", "").takeIf { it.isNotBlank() }
                                val jsonContext = item.optString("hadith_context", "").takeIf { it.isNotBlank() }
                                val jsonPreamble = item.optString("hadith_preamble", "").takeIf { it.isNotBlank() }

                                var count = 1
                                val countStr = item.optString("count", "1")
                                if (countStr.isNotEmpty()) {
                                    try {
                                        count = countStr.toInt()
                                    } catch (e: Exception) {
                                        count = 1
                                    }
                                }

                                // Parse and split composite/narrative adhkar with correct interactive counters and clean texts:
                                when {
                                    zikrId == 747 -> {
                                        // أذكار النوم: سُبْحَانَ اللَّهِ ٣٣، وَالْحَمْدُ لِلَّهِ ٣٣، وَاللَّهُ أَكْبَرُ ٣٤
                                        azkarList.add(Zikr(id = 7471, text = "سُبْحَانَ اللَّهِ", count = 33, instructions = "يُقال ٣٣ مرّة قبل النوم", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                        azkarList.add(Zikr(id = 7472, text = "الْحَمْدُ لِلَّهِ", count = 33, instructions = "يُقال ٣٣ مرّة قبل النوم", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                        azkarList.add(Zikr(id = 7473, text = "اللَّهُ أَكْبَرُ", count = 34, instructions = "يُقال ٣٤ مرّة قبل النوم", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                    }
                                    zikrId == 2607 -> {
                                        // التسبيح بعد الصلاة: سُبْحَانَ اللَّهِ ٣٣، وَالْحَمْدُ لِلَّهِ ٣٣، وَاللَّهُ أَكْبَرُ ٣٣، لا إله إلا الله ١
                                        azkarList.add(Zikr(id = 26071, text = "سُبْحَانَ اللَّهِ", count = 33, instructions = "عقب الصلاة - ٣٣ مرّة", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                        azkarList.add(Zikr(id = 26072, text = "الْحَمْدُ لِلَّهِ", count = 33, instructions = "عقب الصلاة - ٣٣ مرّة", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                        azkarList.add(Zikr(id = 26073, text = "اللَّهُ أَكْبَرُ", count = 33, instructions = "عقب الصلاة - ٣٣ مرّة", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                        azkarList.add(Zikr(id = 26074, text = "لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ", count = 1, instructions = "تمام المائة - مرّة واحدة", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                    }
                                    zikrId == 3665 -> {
                                        // لا إله إلا الله ٣ مرات + اللهم لا مانع لما أعطيت
                                        azkarList.add(Zikr(id = 36651, text = "لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ", count = 3, instructions = "عقب الصلاة - ٣ مرّات", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                        azkarList.add(Zikr(id = 36652, text = "اللَّهُمَّ لاَ مَانِعَ لِمَا أَعْطَيْتَ، وَلاَ مُعْطِيَ لِمَا مَنَعْتَ، وَلاَ يَنْفَعُ ذَا الْجَدِّ مِنْكَ الجَدُّ", count = 1, instructions = "مرّة واحدة", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                    }
                                    zikrId == 3953 -> {
                                        // دعاء الركوع
                                        azkarList.add(Zikr(id = 3953, text = "سُبْحَانَ رَبِّيَ الْعَظِيمِ", count = 3, instructions = "دعاء الركوع - ٣ مرّات", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                    }
                                    zikrId == 1732 && categoryName.contains("السجود") -> {
                                        // دعاء السجود
                                        azkarList.add(Zikr(id = 1732, text = "سُبْحَانَ رَبِّيَ الأَعْلَى", count = 3, instructions = "دعاء السجود - ٣ مرّات", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                    }
                                    zikrId == 602 -> {
                                        // عقب الوتر
                                        azkarList.add(Zikr(id = 602, text = "سُبْحَانَ المَلِكِ القُدُّوسِ", count = 3, instructions = "الثَّالِثَةُ يَجْهَرُ بها ويَمُدُّ بها صَوتَهُ: رَبِّ الْمَلَائِكَةِ وَالرُُّّوحِ", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                    }
                                    zikrId == 1986 -> {
                                        // من خاف ظلم السلطان
                                        val cleanText = zekrText.replace(" (ثلاثَ مرَّاتٍ).", "").replace(" (ثلاثَ مرَّاتٍ)", "").trim()
                                        azkarList.add(Zikr(id = 1986, text = cleanText, count = 3, instructions = instructions, hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                    }
                                    zikrId == 1743 -> {
                                        // دعاء الوسوسة
                                        azkarList.add(Zikr(id = 1743, text = "أَعُوذُ بِاللَّهِ مِنَ الشَّيطَانِ الرَّجِيمِ", count = 3, instructions = "وانفث (اتفل) على يسارك ثلاثاً", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                    }
                                    zikrId == 3742 -> {
                                        // أذكار بعد السلام: استغفر الله ٣ مرات + اللهم أنت السلام
                                        azkarList.add(Zikr(id = 37421, text = "أَسْتَغْفِرُ اللَّهَ", count = 3, instructions = "عقب الصلاة - ٣ مرّات", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                        azkarList.add(Zikr(id = 37422, text = "اللَّهُمَّ أَنْتَ السَّلاَمُ، وَمِنْكَ السَّلاَمُ، تَبَارَكْتَ يَا ذَا الْجَلاَلِ وَالإِكْرَامِ", count = 1, instructions = "مرّة واحدة", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                    }
                                    zikrId == 128 -> {
                                        // بعد الصبح والمغرب ١٠ مرات
                                        val cleanText = zekrText.replace(" (عَشْرَ مَرَّاتٍ بَعْدَ صَلاَةِ المَغْرِبِ وَالصُّبْحِ)", "").replace("(عَشْرَ مَرَّاتٍ بَعْدَ صَلاَةِ المَغْرِبِ وَالصُّبْحِ)", "").trim()
                                        azkarList.add(Zikr(id = 128, text = cleanText, count = 10, instructions = "عشر مرّات بعد صلاة الصبح والمغرب", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                    }
                                    zikrId == 1451 -> {
                                        // ما يفعل من رأى الرؤيا
                                        azkarList.add(Zikr(id = 14511, text = "يَنْفُثُ عَنْ يَسَارِهِ (ثَلاَثاً)", count = 3, instructions = "٣ مرّات", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                        azkarList.add(Zikr(id = 14512, text = "أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ، وَمِنْ شَرِّ مَا رَأَى", count = 3, instructions = "٣ مرّات", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                    }
                                    zikrId == 3239 -> {
                                        // ما يقول من أحس وجعا في جسده
                                        azkarList.add(Zikr(id = 32391, text = "بِسْمِ اللَّهِ", count = 3, instructions = "ضع يدك على الذي تألم من جسدك وقل ٣ مرّات", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                        azkarList.add(Zikr(id = 32392, text = "أَعُوذُ بِاللَّهِ وَقُدْرَتِهِ مِنْ شَرِّ مَا أَجِدُ وَأُحَاذِرُ", count = 7, instructions = "وقل ٧ مرّات", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                    }
                                    zikrId == 479 -> {
                                        // عيادة المريض ٧ مرات
                                        azkarList.add(Zikr(id = 479, text = zekrText, count = 7, instructions = "سَبْعَ مَرَّاتٍ", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                    }
                                    zikrId == 1911 -> {
                                        // دعاء الخوف من الشرك ٣ مرات
                                        azkarList.add(Zikr(id = 1911, text = zekrText, count = 3, instructions = "يُقال ٣ مرّات", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                    }
                                    zikrId == 3999 -> {
                                        // بين السجدتين
                                        azkarList.add(Zikr(id = 3999, text = "رَبِّ اغْفِرْ لِي، رَبِّ اغْفِرْ لِي", count = 3, instructions = "بين السجدتين - ٣ مرّات", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                    }
                                    zikrId == 2145 -> {
                                        // المعوذات قبل النوم
                                        azkarList.add(Zikr(id = 2145, text = zekrText, count = 3, instructions = "ينفث في كفيه ويقرأ الإخلاص والمعوذتين ثم يمسح ما استطاع من جسده - ٣ مرّات", hadithSource = jsonSource, hadithGrading = jsonGrading, hadithContext = jsonContext, hadithPreamble = jsonPreamble))
                                    }
                                    zikrId == 2110 -> {
                                        // أذكار النوم: اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ (٣ مرّات)
                                        azkarList.add(
                                            Zikr(
                                                id = 2110,
                                                text = "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ",
                                                count = 3,
                                                instructions = "يضع يده اليمنى تحت خده ويقولها ٣ مرّات",
                                                hadithPreamble = "عن حذيفة والبراء بن عازب رضي الله عنهما: كان رسول الله ﷺ إذا أراد أن يرقد وضع يده اليمنى تحت خده ثم قال:",
                                                hadithContext = "«اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ» (ثلاث مرّات - رواه أبو داود والترمذي)",
                                                hadithSource = jsonSource ?: "رواه أبو داود والترمذي وصححه الألباني",
                                                hadithGrading = jsonGrading ?: "صحيح"
                                            )
                                        )
                                    }
                                    else -> {
                                        val detectedCount = if (count <= 1) extractRepetitionCount(zekrText + " " + (instructions ?: "")) else count
                                        azkarList.add(
                                            Zikr(
                                                id = zikrId,
                                                text = zekrText,
                                                count = detectedCount,
                                                instructions = instructions,
                                                hadithPreamble = jsonPreamble,
                                                hadithContext = jsonContext,
                                                hadithSource = jsonSource,
                                                hadithGrading = jsonGrading
                                            )
                                        )
                                    }
                                }
                            }
                        }

                        loadedCategories.add(
                            Category(
                                id = categoryId++,
                                title = categoryName,
                                azkar = azkarList
                            )
                        )
                    }
                    val updatedCategories = loadedCategories.map { category ->
                        var parsedAzkar = category.azkar.map { ZikrNarrativeParser.parse(it, category.title) }

                        // 1. Morning Azkar: Canonical Quranic order
                        if (category.title.contains("أذكار الصباح")) {
                            val ikhlas = parsedAzkar.find { it.surahName == "سُورَةُ الإِخْلَاصِ" }
                            val falaq = parsedAzkar.find { it.surahName == "سُورَةُ الفَلَقِ" }
                            val nas = parsedAzkar.find { it.surahName == "سُورَةُ النَّاسِ" }
                            val kursi = parsedAzkar.find { it.surahSubtitle?.contains("الْكُرْسِيِّ") == true || it.surahName?.contains("الْكُرْسِيِّ") == true }

                            if (ikhlas != null && falaq != null && nas != null && kursi != null) {
                                val frontList = listOf(kursi, ikhlas, falaq, nas)
                                val remaining = parsedAzkar.filter { it !in frontList }
                                parsedAzkar = frontList + remaining
                            }
                        }

                        // 2. Evening Azkar: Khawateem Al-Baqarah placed right after Ayat Al-Kursi
                        if (category.title.contains("أذكار المساء")) {
                            var khawateem = parsedAzkar.find { it.surahSubtitle?.contains("خَوَاتِيمُ") == true || it.id == 171 || it.id == 1710 }
                            if (khawateem == null) {
                                khawateem = Zikr(
                                    id = 1710,
                                    text = ZikrNarrativeParser.KHAWATEEM_AL_BAQARAH_TEXT,
                                    count = 1,
                                    instructions = "الآيتان من آخر سورة البقرة، من قرأهما في ليلة كفتاه (رواه البخاري ومسلم)",
                                    hadithPreamble = "قَالَ رَسُولُ اللَّهِ ﷺ:",
                                    hadithContext = "«مَنْ قَرَأَ بِالآيَتَيْنِ مِنْ آخِرِ سُورَةِ البَقَرَةِ فِي لَيْلَةٍ كَفَتَاهُ» (متفق عليه)",
                                    isQuran = true,
                                    surahName = "سُورَةُ البَقَرَةِ",
                                    surahSubtitle = "خَوَاتِيمُ البَقَرَةِ - الآيَتَان: ٢٨٥ - ٢٨٦"
                                )
                            }

                            val kursi = parsedAzkar.find { it.surahSubtitle?.contains("الْكُرْسِيِّ") == true || it.surahName?.contains("الْكُرْسِيِّ") == true }
                            val ikhlas = parsedAzkar.find { it.surahName == "سُورَةُ الإِخْلَاصِ" }
                            val falaq = parsedAzkar.find { it.surahName == "سُورَةُ الفَلَقِ" }
                            val nas = parsedAzkar.find { it.surahName == "سُورَةُ النَّاسِ" }

                            if (kursi != null && ikhlas != null && falaq != null && nas != null) {
                                val frontList = listOf(kursi, khawateem, ikhlas, falaq, nas)
                                val remaining = parsedAzkar.filter { it !in frontList && it.id != 1710 && it.id != 171 }
                                parsedAzkar = frontList + remaining
                            }
                        }

                        // 3. Sleep Azkar: Full Surah Al-Mulk placed right after Ayat Al-Kursi
                        if (category.title.contains("أذكار النوم")) {
                            val kursi = parsedAzkar.find { it.surahSubtitle?.contains("الْكُرْسِيِّ") == true || it.surahName?.contains("الْكُرْسِيِّ") == true || it.id == 2406 }
                            val mulk = parsedAzkar.find { it.surahName?.contains("المُلْكِ") == true || it.surahName?.contains("الملك") == true || it.id == 3475 }
                            val khawateem = parsedAzkar.find { it.surahSubtitle?.contains("خَوَاتِيمُ") == true || it.id == 171 }
                            val muawwidhat = parsedAzkar.find { it.surahName?.contains("المُعَوِّذَاتُ") == true || it.id == 2145 }

                            if (kursi != null && mulk != null) {
                                val frontList = mutableListOf<Zikr>()
                                frontList.add(kursi)
                                frontList.add(mulk)
                                if (khawateem != null) frontList.add(khawateem)
                                if (muawwidhat != null) frontList.add(muawwidhat)

                                val remaining = parsedAzkar.filter { it !in frontList }
                                parsedAzkar = frontList + remaining
                            }
                        }

                        category.copy(azkar = parsedAzkar)
                    }

                    _categoriesFlow.value = updatedCategories.sortedBy { it.id }
                    isLoaded = true
                } catch (e: Exception) {
                    _errorFlow.value = e.stackTraceToString()
                    e.printStackTrace()
                } finally {
                    _isLoadingFlow.value = false
                }
            }
        }
    }

    private fun extractRepetitionCount(text: String): Int {
        val clean = text.replace(Regex("[\u0617-\u061A\u064B-\u0652]"), "").trim()
        return when {
            clean.contains("سبعين") || clean.contains("٧٠") -> 70
            clean.contains("مائة") || clean.contains("مائه") || clean.contains("مئة") || clean.contains("١٠٠") -> 100
            clean.contains("عشر مرات") || clean.contains("عشر مرار") || clean.contains("عشرا") || clean.contains("١٠") -> 10
            clean.contains("سبع مرات") || clean.contains("سبعا") || clean.contains("٧") -> 7
            clean.contains("اربع مرات") || clean.contains("اربعا") || clean.contains("٤") -> 4
            clean.contains("ثلاث وثلاثين") || clean.contains("٣٣") -> 33
            clean.contains("ثلاث مرات") || clean.contains("ثلاثا") || clean.contains("ثلاث مرار") || clean.contains("٣ مرات") -> 3
            else -> 1
        }
    }
}

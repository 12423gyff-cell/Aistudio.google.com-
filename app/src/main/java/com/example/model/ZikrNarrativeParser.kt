package com.example.model

/**
 * Intelligent Narrative Parser for Hisn Al-Muslim Azkar.
 * Accurately detects authentic Hadith preambles, Quranic verses/surahs, and counters,
 * ensuring no regular prophetic supplication (such as the 100x Tahleel) is ever mistakenly
 * classified as a Quran Surah.
 */
object ZikrNarrativeParser {

    fun parse(zikr: Zikr, categoryTitle: String = ""): Zikr {
        val initialParsed = internalParse(zikr, categoryTitle)

        // Apply Authoritative Hadith Takhrīj & Grading (تخريج الحديث ودرجة صحته) from HisnTakhrijCatalog
        val hadithMeta = HisnTakhrijCatalog.getHadithInfo(
            zikrId = initialParsed.id,
            categoryTitle = categoryTitle,
            text = initialParsed.text,
            existingInstructions = initialParsed.instructions
        )

        val resolvedContext = when {
            // If the parsed hadith context already contains a prophetic quote or is substantive, prefer it
            !initialParsed.hadithContext.isNullOrBlank() && 
                (initialParsed.hadithContext.contains("«") || initialParsed.hadithContext.length > (hadithMeta.virtue?.length ?: 0)) -> {
                initialParsed.hadithContext
            }
            !hadithMeta.virtue.isNullOrBlank() && hadithMeta.virtue.contains("«") -> {
                hadithMeta.virtue
            }
            !initialParsed.hadithContext.isNullOrBlank() -> {
                initialParsed.hadithContext
            }
            else -> hadithMeta.virtue
        }

        return initialParsed.copy(
            hadithSource = initialParsed.hadithSource?.takeIf { it.isNotBlank() } ?: hadithMeta.source,
            hadithGrading = initialParsed.hadithGrading?.takeIf { it.isNotBlank() } ?: hadithMeta.grading,
            hadithContext = resolvedContext
        )
    }

    private fun internalParse(zikr: Zikr, categoryTitle: String): Zikr {
        val rawText = zikr.text
        val instructions = zikr.instructions ?: ""

        // 1. Exact Special Hadiths and Known Azkar by ID
        when (zikr.id) {
            1033, 1182 -> {
                // The Great Protection Dhikr (الحرز) - 100 times in Morning and Evening
                return zikr.copy(
                    text = "لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
                    count = 100,
                    hadithPreamble = "حِرْزٌ مِنَ الشَّيْطَانِ فِي يَوْمِهِ:",
                    hadithContext = "«مَنْ قَالَ: لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، فِي يَوْمٍ مِائَةَ مَرَّةٍ، كَانَتْ لَهُ عَدْلَ عَشْرِ رِقَابٍ، وَكُتِبَتْ لَهُ مِائَةُ حَسَنَةٍ، وَمُحِيَتْ عَنْهُ مِائَةُ سَيِّئَةٍ، وَكَانَتْ لَهُ حِرْزاً مِنَ الشَّيْطَانِ يَوْمَهُ ذَلِكَ حَتَّى يُمْسِيَ» (متفق عليه)",
                    isQuran = false,
                    surahName = null,
                    surahSubtitle = null
                )
            }
            2145 -> {
                // Sleep Azkar: 3 Mu'awwidhat with prophetic blowing into hands
                return zikr.copy(
                    text = "قُلْ هُوَ اللَّهُ أَحَدٌ ﴿١﴾ اللَّهُ الصَّمَدُ ﴿٢﴾ لَمْ يَلِدْ وَلَمْ يُولَدْ ﴿٣﴾ وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ ﴿٤﴾\n\n" +
                           "قُلْ أَعُوذُ بِرَبِّ الْفَلَقِ ﴿١﴾ مِن شَرِّ مَا خَلَقَ ﴿٢﴾ وَمِن شَرِّ غَاسِقٍ إِذَا وَقَبَ ﴿٣﴾ وَمِن شَرِّ النَّفَّاثَاتِ فِي الْعُقَدِ ﴿٤﴾ وَمِن شَرِّ حَاسِدٍ إِذَا حَسَدَ ﴿٥﴾\n\n" +
                           "قُلْ أَعُوذُ بِرَبِّ النَّاسِ ﴿١﴾ مَلِكِ النَّاسِ ﴿٢﴾ إِلَهِ النَّاسِ ﴿٣﴾ مِن شَرِّ الْوَسْوَاسِ الْخَنَّاسِ ﴿٤﴾ الَّذِي يُوَسْوِسُ فِي صُدُورِ النَّاسِ ﴿٥﴾ مِنَ الْجِنَّةِ وَالنَّاسِ ﴿٦﴾",
                    count = 3,
                    hadithPreamble = "عَنْ عَائِشَةَ رَضِيَ اللَّهُ عَنْهَا: ((كَانَ النَّبِيُّ ﷺ إِذَا أَوَى إِلَى فِرَاشِهِ كُلَّ لَيْلَةٍ جَمَعَ كَفَّيْهِ ثُمَّ نَفَثَ فِيهِمَا فَقَرَأَ فِيهِمَا:))",
                    hadithContext = "«ثُمَّ يَمْسَحُ بِهِمَا مَا اسْتَطَاعَ مِنْ جَسَدِهِ، يَبْدَأُ بِهِمَا عَلَى رَأْسِهِ وَوَجْهِهِ وَمَا أَقْبَلَ مِنْ جَسَدِهِ، يَفْعَلُ ذَلِكَ ثَلاَثَ مَرَّاتٍ» (رواه البخاري)",
                    isQuran = true,
                    surahName = "المُعَوِّذَاتُ الثَّلَاثُ",
                    surahSubtitle = "الإِخْلَاصُ وَالفَلَقُ وَالنَّاسُ"
                )
            }
            171, 1710 -> {
                // Khawateem Surah Al-Baqarah (285-286)
                return zikr.copy(
                    text = KHAWATEEM_AL_BAQARAH_TEXT,
                    count = 1,
                    instructions = "الآيتان من آخر سورة البقرة، من قرأهما في ليلة كفتاه (رواه البخاري ومسلم)",
                    hadithPreamble = "قَالَ رَسُولُ اللَّهِ ﷺ:",
                    hadithContext = "«مَنْ قَرَأَ بِالآيَتَيْنِ مِنْ آخِرِ سُورَةِ البَقَرَةِ فِي لَيْلَةٍ كَفَتَاهُ» (متفق عليه)",
                    isQuran = true,
                    surahName = "سُورَةُ البَقَرَةِ",
                    surahSubtitle = "خَوَاتِيمُ البَقَرَةِ - الآيَتَان: ٢٨٥ - ٢٨٦"
                )
            }
            3475 -> {
                // Sleep Azkar: Full Surah Al-Mulk (30 Verses)
                return zikr.copy(
                    text = SURAH_AL_MULK_TEXT,
                    count = 1,
                    instructions = "سورة الملك كاملة، تمنع من عذاب القبر وتُقرأ كل ليلة قبل النوم",
                    hadithPreamble = "عَنْ جَابِرٍ رَضِيَ اللَّهُ عَنْهُ: «أَنَّ النَّبِيَّ ﷺ كَانَ لاَ يَنَامُ حَتَّى يَقْرَأَ تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ» (رواه الترمذي)",
                    hadithContext = "«سُورَةٌ مِنَ القُرْآنِ ثَلاَثُونَ آيَةً شَفَعَتْ لِرَجُلٍ حَتَّى غُفِرَ لَهُ: تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ» (صحيح أبي داود والترمذي)",
                    isQuran = true,
                    surahName = "سُورَةُ المُلْكِ",
                    surahSubtitle = "مَكِّيَّةٌ - ٣٠ آيَةً - المُنْجِيَةُ مِنْ عَذَابِ القَبْرِ"
                )
            }
            34751 -> {
                // Sleep Azkar: Full Surah As-Sajdah (30 Verses)
                return zikr.copy(
                    text = com.example.ui.getFullQuranicText("السجدة"),
                    count = 1,
                    instructions = "سورة السجدة كاملة، كان النبي ﷺ يقرؤها قبل أن ينام",
                    hadithPreamble = "عَنْ جَابِرٍ رَضِيَ اللَّهُ عَنْهُ: «أَنَّ النَّبِيَّ ﷺ كَانَ لاَ يَنَامُ حَتَّى يَقْرَأَ الم تَنْزِيلُ السَّجْدَةِ»",
                    hadithContext = "«كَانَ ﷺ لاَ يَنَامُ حَتَّى يَقْرَأَ الم تَنْزِيلُ السَّجْدَةِ، وَتَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ» (رواه الترمذي)",
                    isQuran = true,
                    surahName = "سُورَةُ السَّجْدَةِ",
                    surahSubtitle = "مَكِّيَّةٌ - ٣٠ آيَةً"
                )
            }
            2110 -> {
                // Sleep Azkar: 3 times with clear hadith distinction
                return zikr.copy(
                    text = "اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ",
                    count = 3,
                    instructions = "يضع يده اليمنى تحت خده ويقولها ٣ مرّات",
                    hadithPreamble = "عن حذيفة والبراء بن عازب رضي الله عنهما: كان رسول الله ﷺ إذا أراد أن يرقد وضع يده اليمنى تحت خده ثم قال:",
                    hadithContext = "«اللَّهُمَّ قِنِي عَذَابَكَ يَوْمَ تَبْعَثُ عِبَادَكَ» (ثلاث مرّات - رواه أبو داود والترمذي)"
                )
            }
            1439 -> {
                return zikr.copy(
                    text = "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ",
                    count = 70,
                    hadithPreamble = "قال رسول الله ﷺ:",
                    hadithContext = "«وَاللَّهِ إِنِّي لأَسْتَغفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ فِي الْيَوْمِ أَكْثَرَ مِنْ سَبْعِينَ مَرَّةٍ»"
                )
            }
            679, 1163, 1112 -> {
                return zikr.copy(
                    text = "أَسْتَغْفِرُ اللَّهَ وَأَتُوبُ إِلَيْهِ",
                    count = 100,
                    hadithPreamble = "قال رسول الله ﷺ:",
                    hadithContext = "«يَا أَيُّهَا النَّاسُ تُوبُوا إِلَى اللَّهِ فَإِنِّي أَتُوبُ فِي الْيَوْمِ إِلَيْهِ مِائَةَ مَرَّةٍ»"
                )
            }
            2562, 3185, 3791 -> {
                return zikr.copy(
                    text = "أَسْتَغْفِرُ اللَّهَ الْعَظِيمَ الَّذِي لاَ إِلَهَ إِلاَّ هُوَ الْحَيُّ الْقَيُّومُ وَأَتُوبُ إِلَيْهِ",
                    count = 3,
                    hadithPreamble = "قال رسول الله ﷺ: من قال:",
                    hadithContext = "«غَفَرَ اللَّهُ لَهُ وَإِنْ كَانَ فَرَّ مِنَ الزَّحْفِ»"
                )
            }
            1024, 2776, 613 -> {
                return zikr.copy(
                    text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ",
                    count = 100,
                    hadithPreamble = "قال رسول الله ﷺ: من قال:",
                    hadithContext = "«مَنْ قَالَ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ فِي يَوْمٍ مِائَةَ مَرَّةٍ حُطَّتْ خَطَايَاهُ وَلَوْ كَانَتْ مِثْلَ زَبَدِ الْبَحْرِ»"
                )
            }
            148 -> {
                return zikr.copy(
                    text = "لاَ إِلَهَ إِلاَّ اللَّهُ وَحْدَهُ لاَ شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ",
                    count = 10,
                    hadithPreamble = "قال رسول الله ﷺ: من قال:",
                    hadithContext = "«مَنْ قَالَهَا عَشْرَ مِرَارٍ، كَانَ كَمَنْ أَعْتَقَ أَرْبَعَةَ أَنْفُسٍ مِنْ وَلَدِ إِسْمَاعِيلَ»"
                )
            }
            336 -> {
                return zikr.copy(
                    text = "سُبْحَانَ اللَّهِ",
                    count = 100,
                    hadithPreamble = "قال رسول الله ﷺ: أيعجز أحدكم أن يكسب كل يوم ألف حسنة؟",
                    hadithContext = "«يُسَبِّحُ مِائَةَ تَسْبِيحَةٍ، فَيُكْتَبُ لَهُ أَلْفُ حَسَنَةٍ أَوْ يُحَطُّ عَنْهُ أَلْفُ خَطِيئَةٍ»"
                )
            }
            3378 -> {
                return zikr.copy(
                    text = "سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ",
                    count = 33,
                    hadithPreamble = "قال رسول الله ﷺ:",
                    hadithContext = "«كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي الْمِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَنِ»"
                )
            }
            1325 -> {
                return zikr.copy(
                    text = "لاَ حَوْلَ وَلاَ قُوَّةَ إِلاَّ بِاللَّهِ",
                    count = 10,
                    hadithPreamble = "قال رسول الله ﷺ لأبي موسى الأشعري رضي الله عنه:",
                    hadithContext = "«أَلاَ أَدُلُّكَ عَلَى كَنْزٍ مِنْ كُنُوزِ الْجَنَّةِ؟ قُلْ: لاَ حَوْلَ وَلاَ قُوَّةَ إِلاَّ بِاللَّهِ»"
                )
            }
            1155 -> {
                return zikr.copy(
                    text = "سُبْحَانَ اللَّهِ الْعَظِيمِ وَبِحَمْدِهِ",
                    count = 10,
                    hadithPreamble = "قال رسول الله ﷺ: من قال:",
                    hadithContext = "«غُرِسَتْ لَهُ نَخْلَةٌ فِي الْجَنَّةِ»"
                )
            }
            2645, 3012 -> {
                return zikr.copy(
                    text = "سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلاَ إِلَهَ إِلاَّ اللَّهُ، وَاللَّهُ أَكْبَرُ",
                    count = 1,
                    hadithPreamble = "قال رسول الله ﷺ:",
                    hadithContext = "«أَحَبُّ الْكَلاَمِ إِلَى اللَّهِ أَرْبَعٌ: سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلاَ إِلَهَ إِلاَّ اللَّهُ، وَاللَّهُ أَكْبَرُ»"
                )
            }
            3293 -> {
                return zikr.copy(
                    text = "اللَّهُمَّ اغْفِرْ لِي، وَارْحَمْنِي، وَاهْدِنِي، وَعَافِنِي، وَارْزُقْنِي",
                    count = 1,
                    hadithPreamble = "تعليم النبي ﷺ لمن أسلم:",
                    hadithContext = "«كَانَ الرَّجُلُ إِذَا أَسْلَمَ عَلَّمَهُ النَّبِيُّ صلى الله عليه وسلم الصَّلاَةَ ثُمَّ أَمَرَهُ أَنْ يَدْعُوَ بِهَؤُلاَءِ الْكَلِمَاتِ»"
                )
            }
            2947 -> {
                return zikr.copy(
                    text = "الْحَمْدُ لِلَّهِ، وَلاَ إِلَهَ إِلاَّ اللَّهُ",
                    count = 10,
                    hadithPreamble = "قال رسول الله ﷺ:",
                    hadithContext = "«إِنَّ أَفْضَلَ الدُّعَاءِ الْحَمْدُ لِلَّهِ، وَأَفْضَلَ الذِّكْرِ لاَ إِلَهَ إِلاَّ اللَّهُ»"
                )
            }
            680, 395, 3440, 1095, 2566 -> {
                return zikr.copy(
                    text = "اللَّهُمَّ صَلِّ وَسَلِّمْ عَلَى نَبِيِّنَا مُحَمَّدٍ",
                    count = 10,
                    hadithPreamble = "قال رسول الله ﷺ:",
                    hadithContext = "«مَنْ صَلَّى عَلَيَّ حِينَ يُصْبِحُ عَشْرًا، وَحِينَ يُمْسِي عَشْرًا، أَدْرَكَتْهُ شَفَاعَتِي يَوْمَ الْقِيَامَةِ»"
                )
            }
            // أذكار طرد الشيطان ووساوس الإيمان والرؤيا المكروهة التي وردت في الأصل كفعل أو إحالة فقط
            2811 -> {
                return zikr.copy(
                    text = "أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ",
                    count = 1,
                    hadithPreamble = "قال الله تعالى في سورة فصلت (الآية 36):",
                    hadithContext = "«وَإِمَّا يَنْزَغَنَّكَ مِنَ الشَّيْطَانِ نَزْغٌ فَاسْتَعِذْ بِاللَّهِ إِنَّهُ هُوَ السَّمِيعُ الْعَلِيمُ»"
                )
            }
            1513 -> {
                return zikr.copy(
                    text = "اللَّهُ أَكْبَرُ، اللَّهُ أَكْبَرُ (الأَذَانُ)",
                    count = 1,
                    hadithPreamble = "عن أبي هريرة رضي الله عنه أن رسول الله ﷺ قال:",
                    hadithContext = "«إِذَا نُودِيَ لِلصَّلَاةِ أَدْبَرَ الشَّيْطَانُ وَلَهُ ضُرَاطٌ حَتَّى لَا يَسْمَعَ التَّأْذِينَ، فَإِذَا قَضَى النِّدَاءَ أَقْبَلَ، حَتَّى إِذَا ثُوِّبَ بِالصَّلَاةِ أَدْبَرَ، فَإِذَا قَضَى التَّثْوِيبَ أَقْبَلَ...»"
                )
            }
            2341 -> {
                return zikr.copy(
                    text = "قِرَاءَةُ الْقُرْآنِ وَسُورَةِ الْبَقَرَةِ",
                    count = 1,
                    hadithPreamble = "قال رسول الله ﷺ في فضل قراءة القرآن وطرد الشياطين:",
                    hadithContext = "«لَا تَجْعَلُوا بُيُوتَكُمْ مَقَابِرَ، إِنَّ الشَّيْطَانَ يَنْفِرُ مِنَ الْبَيْتِ الَّذِي تُقْرَأُ فِيهِ سُورَةُ الْبَقَرَةِ»"
                )
            }
            2802 -> {
                return zikr.copy(
                    text = "آمَنْتُ بِاللَّهِ وَرُسُلِهِ (أَعُوذُ بِاللَّهِ مِنَ الشَّيْطَانِ الرَّجِيمِ)",
                    count = 1,
                    hadithPreamble = "عن أبي هريرة رضي الله عنه أن النبي ﷺ قال:",
                    hadithContext = "«يَأْتِي الشَّيْطَانُ أَحَدَكُمْ فَيَقُولُ: مَنْ خَلَقَ كَذَا؟ مَنْ خَلَقَ كَذَا؟ حَتَّى يَقُولَ: مَنْ خَلَقَ رَبَّكَ؟ فَإِذَا بَلَغَهُ فَلْيَسْتَعِذْ بِاللَّهِ وَلْيَنْتَهِ»"
                )
            }
            541 -> {
                return zikr.copy(
                    text = "يَتَحَوَّلُ عَنْ جَنْبِهِ وَيَقُومُ يُصَلِّي إِنْ أَرَادَ ذَلِكَ",
                    count = 1,
                    hadithPreamble = "عن جابر رضي الله عنه عن رسول الله ﷺ قال في الرؤيا المكروهة:",
                    hadithContext = "«إِذَا رَأَى أَحَدُكُمُ الرُّؤْيَا يَكْرَهُهَا فَلْيَبْصُقْ عَنْ يَسَارِهِ ثَلَاثًا، وَلْيَسْتَعِذْ بِاللَّهِ مِنَ الشَّيْطَانِ ثَلَاثًا، وَلْيَتَحَوَّلْ عَنْ جَنْبِهِ الَّذِي كَانَ عَلَيْهِ»، وَفِي رِوَايَةٍ: «وَلْيَقُمْ فَلْيُصَلِّ»"
                )
            }
            // رقية السنة النبوية
            428 -> {
                return zikr.copy(
                    text = "أَعُوذُ بِاللهِ مِنَ الشَّيْطَانِ الرَّجِيمِ، مِنْ هَمْزِهِ وَنَفْخِهِ وَنَفْثِهِ",
                    count = 1,
                    hadithPreamble = "عن أبي سعيد الخدري رضي الله عنه قال:",
                    hadithContext = "«كَانَ رَسُولُ اللَّهِ ﷺ يَتَعَوَّذُ مِنْ سَوْرَةِ الشَّيْطَانِ وَنَفْخِهِ وَنَفْثِهِ: هَمْزُهُ الْمُوتَةُ، وَنَفْخُهُ الْكِبْرُ، وَنَفْثُهُ الشِّعْرُ»"
                )
            }
            2492 -> {
                return zikr.copy(
                    text = "أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ الَّتِي لَا يُجَاوِزُهُنَّ بَرٌّ وَلَا فَاجِرٌ، مِنْ شَرِّ مَا خَلَقَ، وَبَرَأَ، وَذَرَأَ، وَمِنْ شَرِّ مَا يَنْزِلُ مِنَ السَّمَاءِ، وَمِنْ شَرِّ مَا يَعْرُجُ فِيهَا، وَمِنْ شَرِّ مَا ذَرَأَ فِي الْأَرْضِ، وَمِنْ شَرِّ مَا يَخْرُجُ مِنْهَا، وَمِنْ شَرِّ فِتَنِ اللَّيْلِ وَالنَّهَارِ، وَمِنْ شَرِّ كُلِّ طَارِقٍ إِلَّا طَارِقًا يَطْرُقُ بِخَيْرٍ يَا رَحْمَنُ",
                    count = 1,
                    hadithPreamble = "حديث عبد الرحمن بن خنبش رضي الله عنه أن النبي ﷺ جاءته الشياطين من الأودية فقال له جبريل: قل:",
                    hadithContext = "«قَالَ: قُلْ: أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ الَّتِي لَا يُجَاوِزُهُنَّ بَرٌّ وَلَا فَاجِرٌ... فَانْطَفَأَتْ نَارُ الشَّيَاطِينِ وَهَزَمَهُمُ اللَّهُ تَعَالَى»"
                )
            }
            130 -> {
                return zikr.copy(
                    text = "أَعُوذُ بِكَلِمَاتِ اللهِ التَّامَّةِ مِنْ غَضَبِهِ وَعِقَابِهِ، وَشَرِّ عِبَادِهِ، وَمِنْ هَمَزَاتِ الشَّيَاطِينِ، وَأَنْ يَحْضُرُونِ",
                    count = 1,
                    hadithPreamble = "عن عمرو بن شعيب عن أبيه عن جده رضي الله عنهم أن رسول الله ﷺ قال:",
                    hadithContext = "«إِذَا فَزِعَ أَحَدُكُمْ فِي النَّوْمِ فَلْيَقُلْ: أَعُوذُ بِكَلِمَاتِ اللَّهِ التَّامَّاتِ مِنْ غَضَبِهِ وَعِقَابِهِ وَشَرِّ عِبَادِهِ، وَمِنْ هَمَزَاتِ الشَّيَاطِينِ وَأَنْ يَحْضُرُونِ، فَإِنَّهَا لَنْ تَضُرَّهُ»"
                )
            }
            1806 -> {
                return zikr.copy(
                    text = "اللَّهُمَّ إِنِّي أَعُوذُ بِوَجْهِكَ الْكَرِيمِ وَكَلِمَاتِكَ التَّامَّةِ مِنْ شَرِّ مَا أَنْتَ آخِذٌ بِنَاصِيَتِهِ، اللَّهُمَّ أَنْتَ تَكْشِفُ الْمَغْرَمَ وَالْمَأْثَمَ، اللَّهُمَّ لَا يُهْزَمُ جُنْدُكَ، وَلَا يُخْلَفُ وَعْدُكَ، وَلَا يَنْفَعُ ذَا الْجَدِّ مِنْكَ الْجَدُّ، سُبْحَانَكَ وَبِحَمْدِكَ",
                    count = 1,
                    hadithPreamble = "عن علي بن أبي طالب رضي الله عنه عن النبي ﷺ:",
                    hadithContext = "«كَانَ رَسُولُ اللَّهِ ﷺ يَقُولُ عِنْدَ مَضْجَعِهِ: اللَّهُمَّ إِنِّي أَعُوذُ بِوَجْهِكَ الْكَرِيمِ وَكَلِمَاتِكَ التَّامَّةِ مِنْ شَرِّ مَا أَنْتَ آخِذٌ بِنَاصِيَتِهِ...»"
                )
            }
        }

        // 2. Exact Quranic Verses and Surahs Detection
        val quranSurahMeta = detectQuranSurah(rawText, instructions)
        if (quranSurahMeta != null) {
            val cleanedVerseText = cleanQuranVerseText(rawText)
            return zikr.copy(
                text = cleanedVerseText,
                isQuran = true,
                surahName = quranSurahMeta.first,
                surahSubtitle = quranSurahMeta.second
            )
        }

        // 3. Generic Narrative Hadith detection & Bracket Separation
        val hasDoubleBrackets = rawText.contains("((") && rawText.contains("))")
        if (hasDoubleBrackets) {
            val startBracket = rawText.indexOf("((")
            val endBracket = rawText.indexOf("))", startBracket)
            if (startBracket >= 0 && endBracket > startBracket) {
                val preamble = rawText.substring(0, startBracket).trim()
                val core = rawText.substring(startBracket + 2, endBracket).trim()
                val after = rawText.substring(endBracket + 2).trim()

                var calculatedCount = zikr.count
                if (calculatedCount <= 1) {
                    calculatedCount = extractCountFromText(rawText)
                }

                val context = when {
                    after.isNotBlank() && after != "." -> after.trimStart('.', ' ', '-').trim()
                    preamble.isNotBlank() && preamble.length > 10 -> preamble
                    else -> null
                }

                // If core is not empty, use core text for the main dhikr card
                if (core.isNotBlank()) {
                    return zikr.copy(
                        text = core,
                        count = calculatedCount,
                        hadithPreamble = zikr.hadithPreamble.takeIf { !it.isNullOrBlank() }
                            ?: (if (preamble.isNotBlank() && preamble.length > 6) preamble else null),
                        hadithContext = zikr.hadithContext.takeIf { !it.isNullOrBlank() }
                            ?: context,
                        isQuran = false,
                        surahName = null,
                        surahSubtitle = null
                    )
                }
            }
        }

        // Generic Count Detection fallback if not yet set
        if (zikr.count <= 1) {
            val autoCount = extractCountFromText(rawText + " " + (instructions ?: ""))
            if (autoCount > 1) {
                return zikr.copy(count = autoCount)
            }
        }

        return zikr
    }

    private fun normalizeArabicForMatch(text: String): String {
        return text
            .replace(Regex("[\u0610-\u061A\u064B-\u065F\u0670\u06D6-\u06ED]"), "") // Tashkeel, Dagger Alif, and Quranic signs
            .replace("ـ", "") // Tatweel
            .replace("ٱ", "ا") // Wasla
            .replace("أ", "ا")
            .replace("إ", "ا")
            .replace("آ", "ا")
            .replace("ء", "")
            .replace("ة", "ه")
            .replace("ى", "ي")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Authoritative Quran verse detector for Hisn Al-Muslim.
     * Prevents false positives by strictly checking authentic scripture patterns.
     */
    private fun detectQuranSurah(text: String, instructions: String): Pair<String, String?>? {
        val norm = normalizeArabicForMatch(text)

        return when {
            // Ayat Al-Kursi
            norm.contains("الله لا اله الا هو الحي القيوم") && (norm.contains("سنه ولا نوم") || norm.contains("وسع كرسيه") || norm.contains("العلي العظيم")) -> {
                Pair("آيَةُ الْكُرْسِيِّ", "سُورَةُ البَقَرَةِ - الآيَة: ٢٥٥")
            }
            // Khawateem Al-Baqarah (285-286)
            norm.contains("امن الرسول بما انزل اليه") -> {
                Pair("سُورَةُ البَقَرَةِ", "خَوَاتِيمُ البَقَرَةِ - الآيَتَان: ٢٨٥ - ٢٨٦")
            }
            // Surat Al-Ikhlas alone
            norm.contains("قل هو الله احد") && !norm.contains("قل اعوذ برب الفلق") && !norm.contains("قل اعوذ برب الناس") -> {
                Pair("سُورَةُ الإِخْلَاصِ", "مَكِّيَّةٌ - ٤ آيَاتٍ")
            }
            // Surat Al-Falaq alone
            norm.contains("قل اعوذ برب الفلق") && !norm.contains("قل هو الله احد") && !norm.contains("قل اعوذ برب الناس") -> {
                Pair("سُورَةُ الفَلَقِ", "مَكِّيَّةٌ - ٥ آيَاتٍ")
            }
            // Surat An-Nas alone
            norm.contains("قل اعوذ برب الناس") && !norm.contains("قل هو الله احد") && !norm.contains("قل اعوذ برب الفلق") -> {
                Pair("سُورَةُ النَّاسِ", "مَكِّيَّةٌ - ٦ آيَاتٍ")
            }
            // The 3 Mu'awwidhat together
            norm.contains("قل هو الله احد") && norm.contains("قل اعوذ برب الفلق") -> {
                Pair("المُعَوِّذَاتُ الثَّلَاثُ", "الإِخْلَاصُ وَالفَلَقُ وَالنَّاسُ")
            }
            // Surat Al-Kafirun
            norm.contains("قل يا ايها الكافرون") && norm.contains("لا اعبد ما تعبدون") -> {
                Pair("سُورَةُ الكَافِرُونَ", "مَكِّيَّةٌ - ٦ آيَاتٍ")
            }
            // Surat Al-Fatihah
            norm.contains("الحمد لله رب العالمين") && norm.contains("اياك نعبد") -> {
                Pair("سُورَةُ الفَاتِحَةِ", "أُمُّ القُرْآنِ - ٧ آيَاتٍ")
            }
            // Awail Al-Baqarah (1-5 in Ruqyah)
            norm.contains("ذلك الكتاب لا ريب فيه") && norm.contains("هدي للمتقين") -> {
                Pair("سُورَةُ البَقَرَةِ", "أَوَائِلُ البَقَرَةِ - الآيَات: ١ - ٥")
            }
            // Awakhir Al-Imran (190-200 in Waking)
            (norm.contains("ان في خلق السموات") || norm.contains("ان في خلق السماوات")) && norm.contains("واختلاف الليل والنهار") -> {
                Pair("سُورَةُ آلِ عِمْرَانَ", "الآيَات: ١٩٠ - ٢٠٠")
            }
            // Baqarah 284 in Ruqyah
            (norm.contains("لله ما في السماوات") || norm.contains("لله ما في السموات")) && norm.contains("وان تبدوا") -> {
                Pair("سُورَةُ البَقَرَةِ", "الآيَة: ٢٨٤")
            }
            // Surat Al-Mulk (full surah)
            norm.contains("تبارك الذي بيده الملك") || norm.contains("سوره الملك") -> {
                Pair("سُورَةُ المُلْكِ", "مَكِّيَّةٌ - ٣٠ آيَةً - المُنْجِيَةُ مِنْ عَذَابِ القَبْرِ")
            }
            else -> null
        }
    }

    private fun cleanQuranVerseText(text: String): String {
        var res = text.trim()

        // Strip outer double brackets if present from hadith wrappers
        if (res.startsWith("((") && res.endsWith("))")) {
            res = res.removeSurrounding("((", "))").trim()
        }

        // Remove leading Basmalah variations because it is rendered with the Surah Banner
        val basmalahVariations = listOf(
            "بِسْمِ اللهِ الرَّحْمنِ الرَّحِيمِ",
            "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ",
            "بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ",
            "بِسْمِ اللهِ الرَّحْمَنِ الرَّحِيمِ",
            "بِسْمِ اللهِ الرَّحْمنِ الرَّحِيم",
            "بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيم",
            "أَعُوذُ بِاللهِ مِنْ الشَّيْطَانِ الرَّجِيمِ"
        )
        for (b in basmalahVariations) {
            if (res.startsWith(b)) {
                res = res.removePrefix(b).trim()
            }
        }

        // Strip trailing bracketed reference tags like [البقرة 285 - 286]. or [سورة الملك...]
        res = res.replace(Regex("\\[[^\\]]+\\]\\.?\\s*$"), "").trim()

        return res
    }

    private fun extractCountFromText(text: String): Int {
        return when {
            text.contains("سبعين") || text.contains("سَبْعِينَ") -> 70
            text.contains("مائة") || text.contains("مِائَة") -> 100
            text.contains("عشر مرار") || text.contains("عَشْرَ مِرَارٍ") || text.contains("عشر مرات") -> 10
            text.contains("ثلاث") || text.contains("ثَلاَث") || text.contains("ثلاثا") -> 3
            text.contains("سبع") || text.contains("سَبْع") -> 7
            text.contains("أربع") || text.contains("أَرْبَع") -> 4
            text.contains("ثلاث وثلاثين") || text.contains("٣٣") -> 33
            else -> 1
        }
    }

    const val KHAWATEEM_AL_BAQARAH_TEXT = "آمَنَ الرَّسُولُ بِمَا أُنزِلَ إِلَيْهِ مِن رَّبِّهِ وَالْمُؤْمِنُونَ ۚ كُلٌّ آمَنَ بِاللَّهِ وَمَلَائِكَتِهِ وَكُتُبِهِ وَرُسُلِهِ لَا نُفَرِّقُ بَيْنَ أَحَدٍ مِّن رُّسُلِهِ ۚ وَقَالُوا سَمِعْنَا وَأَطَعْنَا ۖ غُفْرَانَكَ رَبَّنَا وَإِلَيْكَ الْمَصِيرُ ﴿٢٨٥﴾ لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا ۚ لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا اكْتَسَبَتْ ۗ رَبَّنَا لَا تُؤَاخِذْنَا إِن نَّسِينَا أَوْ أَخْطَأْنَا ۚ رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَا إِصْرًا كَمَا حَمَلْتَهُ عَلَى الَّذِينَ مِن قَبْلِنَا ۚ رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِ ۖ وَاعْفُ عَنَّا وَاغْفِرْ لَنَا وَارْحَمْنَا ۚ أَنتَ مَوْلَانَا فَانصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ ﴿٢٨٦﴾"

    const val SURAH_AL_MULK_TEXT = "تَبَارَكَ الَّذِي بِيَدِهِ الْمُلْكُ وَهُوَ عَلَىٰ كُلِّ شَيْءٍ قَدِيرٌ ﴿١﴾ الَّذِي خَلَقَ الْمَوْتَ وَالْحَيَاةَ لِيَبْلُوَكُمْ أَيُّكُمْ أَحْسَنُ عَمَلًا ۚ وَهُوَ الْعَزِيزُ الْغَفُورُ ﴿٢﴾ الَّذِي خَلَقَ سَبْعَ سَمَاوَاتٍ طِبَاقًا ۖ مَّا تَرَىٰ فِي خَلْقِ الرَّحْمَٰنِ مِن تَفَاوُتٍ ۖ فَارْجِعِ الْبَصَرَ هَلْ تَرَىٰ مِن فُطُورٍ ﴿٣﴾ ثُمَّ ارْجِعِ الْبَصَرَ كَرَّتَيْنِ يَنقَلِبْ إِلَيْكَ الْبَصَرُ خَاسِئًا وَهُوَ حَسِيرٌ ﴿٤﴾ وَلَقَدْ زَيَّنَّا السَّمَاءَ الدُّنْيَا بِمَصَابِيحَ وَجَعَلْنَاهَا رُجُومًا لِّلشَّيَاطِينِ ۖ وَأَعْتَدْنَا لَهُمْ عَذَابَ السَّعِيرِ ﴿٥﴾ وَلِلَّذِينَ كَفَرُوا بِرَبِّهِمْ عَذَابُ جَهَنَّمَ ۖ وَبِئْسَ الْمَصِيرُ ﴿٦﴾ إِذَا أُلْقُوا فِيهَا سَمِعُوا لَهَا شَهِيقًا وَهِيَ تَفُورُ ﴿٧﴾ تَكَادُ تَمَيَّزُ مِنَ الْغَيْظِ ۖ كُلَّمَا أُلْقِيَ فِيهَا فَوْجٌ سَأَلَهُمْ خَزَنَتُهَا أَلَمْ يَأْتِكُمْ نَذِيرٌ ﴿٨﴾ قَالُوا بَلَىٰ قَدْ جَاءَنَا نَذِيرٌ فَكَذَّبْنَا وَقُلْنَا مَا نَزَّلَ اللَّهُ مِن شَيْءٍ إِنْ أَنتُمْ إِلَّا فِي ضَلَالٍ كَبِيرٍ ﴿٩﴾ وَقَالُوا لَوْ كُنَّا نَسْمَعُ أَوْ نَعْقِلُ مَا كُنَّا فِي أَصْحَابِ السَّعِيرِ ﴿١٠﴾ فَاعْتَرَفُوا بِذَنبِهِمْ فَسُحْقًا لِّأَصْحَابِ السَّعِيرِ ﴿١١﴾ إِنَّ الَّذِينَ يَخْشَوْنَ رَبَّهُم بِالْغَيْبِ لَهُم مَّغْفِرَةٌ وَأَجْرٌ كَبِيرٌ ﴿١٢﴾ وَأَسِرُّوا قَوْلَكُمْ أَوِ اجْهَرُوا بِهِ ۖ إِنَّهُ عَلِيمٌ بِذَاتِ الصُّدُورِ ﴿١٣﴾ أَلَا يَعْلَمُ مَنْ خَلَقَ وَهُوَ اللَّطِيفُ الْخَبِيرُ ﴿١٤﴾ هُوَ الَّذِي جَعَلَ لَكُمُ الْأَرْضَ ذَلُولًا فَامْشُوا فِي مَنَاكِبِهَا وَكُلُوا مِن رِّزْقِهِ ۖ وَإِلَيْهِ النُّشُورُ ﴿١٥﴾ أَأَمِنتُم مَّن فِي السَّمَاءِ أَن يَخْسِفَ بِكُمُ الْأَرْضَ فَإِذَا هِيَ تَمُورُ ﴿١٦﴾ أَمْ أَمِنتُم مَّن فِي السَّمَاءِ أَن يُرْسِلَ عَلَيْكُمْ حَاصِبًا ۖ فَسَتَعْلَمُونَ كَيْفَ نَذِيرِ ﴿١٧﴾ وَلَقَدْ كَذَّبَ الَّذِينَ مِن قَبْلِهِمْ فَكَيْفَ كَانَ نَكِيرِ ﴿١٨﴾ أَوَلَمْ يَرَوْا إِلَى الطَّيْرِ فَوْقَهُمْ صَافَّاتٍ وَيَقْبِضْنَ ۚ مَا يُمْسِكُهُنَّ إِلَّا الرَّحْمَٰنُ ۚ إِنَّهُ بِكُلِّ شَيْءٍ بَصِيرٌ ﴿١٩﴾ أَمَّنْ هَٰذَا الَّذِي هُوَ جُندٌ لَّكُمْ يَنصُرُكُم مِّن دُونِ الرَّحْمَٰنِ ۚ إِنِ الْكَافِرُونَ إِلَّا فِي غُرُورٍ ﴿٢٠﴾ أَمَّنْ هَٰذَا الَّذِي يَرْزُقُكُمْ إِنْ أَمْسَكَ رِزْقَهُ ۚ بَل لَّجُّوا فِي عُتُوٍّ وَنُفُورٍ ﴿٢١﴾ أَفَمَن يَمْشِي مُكِبًّا عَلَىٰ وَجْهِهِ أَهْدَىٰ أَمَّن يَمْشِي سَوِيًّا عَلَىٰ صِرَاطٍ مُّسْتَقِيمٍ ﴿٢٢﴾ قُلْ هُوَ الَّذِي أَنشَأَكُمْ وَجَعَلَ لَكُمُ السَّمْعَ وَالْأَبْصَارَ وَالْأَفْئِدَةَ ۖ قَلِيلًا مَّا تَشْكُرُونَ ﴿٢٣﴾ قُلْ هُوَ الَّذِي ذَرَأَكُمْ فِي الْأَرْضِ وَإِلَيْهِ تُحْشَرُونَ ﴿٢٤﴾ وَيَقُولُونَ مَتَىٰ هَٰذَا الْوَعْدُ إِن كُنتُمْ صَادِقِينَ ﴿٢٥﴾ قُلْ إِنَّمَا الْعِلْمُ عِندَ اللَّهِ وَإِنَّمَا أَنَا نَذِيرٌ مُّبِينٌ ﴿٢٦﴾ فَلَمَّا رَأَوْهُ زُلْفَةً سِيئَتْ وُجُوهُ الَّذِينَ كَفَرُوا وَقِيلَ هَٰذَا الَّذِي كُنتُم بِهِ تَدَّعُونَ ﴿٢٧﴾ قُلْ أَرَأَيْتُمْ إِنْ أَهْلَكَنِيَ اللَّهُ وَمَن مَّعِيَ أَوْ رَحِمَنَا فَمَن يُجِيرُ الْكَافِرِينَ مِنْ عَذَابٍ أَلِيمٍ ﴿٢٨﴾ قُلْ هُوَ الرَّحْمَٰنُ آمَنَّا بِهِ وَعَلَيْهِ تَوَكَّلْنَا ۖ فَسَتَعْلَمُونَ مَنْ هُوَ فِي ضَلَالٍ مُّبِينٍ ﴿٢٩﴾ قُلْ أَرَأَيْتُمْ إِنْ أَصْبَحَ مَاؤُكُمْ غَوْرًا فَمَن يَأْتِيكُم بِمَاءٍ مَّعِينٍ ﴿٣٠﴾"
}

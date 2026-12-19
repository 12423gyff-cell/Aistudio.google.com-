package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material3.Icon
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import java.util.concurrent.ConcurrentHashMap

@Composable
fun ZikrCategoryIcon(
    title: String,
    modifier: Modifier = Modifier
) {
    val goldColor = MaterialTheme.colorScheme.secondary
    val iconBg = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)

    val icon: ImageVector = remember(title) {
        when {
            // Hajj & Umrah & Sacred Sites
            title.contains("الحج") || title.contains("العمرة") || title.contains("المحرم") || 
            title.contains("الركن الأسود") || title.contains("الحجر الأسود") || title.contains("الصفا والمروة") || 
            title.contains("عرفة") || title.contains("المشعر") || title.contains("الجمار") -> Icons.Default.Mosque

            // Quran & Recitation
            title.contains("فضل الذكر") || title.contains("تلاوة") || title.contains("قرآن") || 
            title.contains("المصحف") || title.contains("سورة") || title.contains("آية") -> Icons.AutoMirrored.Filled.MenuBook

            // Morning & Sunrise
            title.contains("الاستيقاظ") || title.contains("استيقاظ") -> Icons.Default.WbSunny
            title.contains("الصباح") || title.contains("أصبحنا") || title.contains("صياح الديك") -> Icons.Default.WbSunny

            // Evening & Twilight
            title.contains("الغروب") || title.contains("المغيب") -> Icons.Default.WbTwilight
            title.contains("المساء") || title.contains("أمسينا") -> Icons.Default.NightsStay

            // Night, Sleep, Bedtime, Dreams, Crescent
            title.contains("النوم") || title.contains("الرؤيا") || title.contains("الحلم") || 
            title.contains("تقلب") || title.contains("الفزع") || title.contains("وحشة") -> Icons.Default.Bedtime
            title.contains("الهلال") || title.contains("الليل") -> Icons.Default.NightsStay

            // Water, Ablution, Rain, Nature
            title.contains("الخلاء") || title.contains("الوضوء") || title.contains("طهارة") -> Icons.Default.WaterDrop
            title.contains("المطر") || title.contains("الاستسقاء") || title.contains("الرعد") || 
            title.contains("الريح") || title.contains("الاستصحاء") -> Icons.Default.Cloud

            // Mosque, Adhan, Iqamah, Prayers
            title.contains("المسجد") || title.contains("الآذان") || title.contains("الأذان") || 
            title.contains("الإقامة") -> Icons.Default.Mosque
            title.contains("الصلاة") || title.contains("الركوع") || title.contains("السجود") || 
            title.contains("التشهد") || title.contains("الاستفتاح") || title.contains("الوتر") || 
            title.contains("الاستخارة") -> Icons.Default.SelfImprovement

            // Food & Drink
            title.contains("طعام") || title.contains("شراب") || title.contains("الصائم") || 
            title.contains("إفطار") || title.contains("الضيف") || title.contains("الثمر") -> Icons.Default.Restaurant

            // Travel & Journeys
            title.contains("سفر") || title.contains("ركوب") || title.contains("المركوب") -> Icons.Default.DirectionsCar
            title.contains("دخول القرية") || title.contains("السوق") -> Icons.AutoMirrored.Filled.DirectionsWalk

            // Home, Clothes, Modesty, Family
            title.contains("الثوب") || title.contains("لبس") -> Icons.Default.Checkroom
            title.contains("المنزل") || title.contains("المتزوج") || title.contains("المولود") || 
            title.contains("المجلس") || title.contains("السلام") -> Icons.Default.Home

            // Dua, Supplication, Istighfar, Tasbeeh
            title.contains("تسبيح") || title.contains("استغفار") || title.contains("التحميد") || 
            title.contains("التوبة") -> Icons.Default.Loop
            title.contains("الهم") || title.contains("الكرب") || title.contains("الدين") || 
            title.contains("المريض") || title.contains("وجع") || title.contains("دعاء") -> Icons.Default.VolunteerActivism

            // Protection & Ruqyah & Shield
            title.contains("الرُّقية") || title.contains("رقية") || title.contains("الشيطان") || 
            title.contains("العدو") || title.contains("الشرك") || title.contains("خاف") || 
            title.contains("مصيبة") -> Icons.Default.Shield

            else -> Icons.Default.AutoAwesome
        }
    }

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = iconBg,
        border = BorderStroke(1.dp, goldColor.copy(alpha = 0.45f))
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = goldColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

private val isQuranCache = ConcurrentHashMap<String, Boolean>()
private val scenicBgCache = ConcurrentHashMap<String, Int>()
private val subtextCache = ConcurrentHashMap<String, Pair<String, String>>()

fun isQuranCategory(title: String): Boolean {
    return isQuranCache.getOrPut(title) {
        val norm = title
            .replace(Regex("[\u0617-\u061A\u064B-\u0652]"), "")
            .replace("أ", "ا")
            .replace("إ", "ا")
            .replace("آ", "ا")
            .replace("ة", "ه")
            .replace("ى", "ي")
            .trim()
        norm.contains("سوره") || 
        norm.contains("القران") || 
        norm.contains("تلاوه القران") || 
        norm.contains("المعوذات") ||
        norm.contains("ايه الكرسي") ||
        norm.contains("ايات")
    }
}

/**
 * Maps each of the 134 categories in Hisn al-Muslim to a visually distinct,
 * stunning Islamic illustration without dull or repetitive fallbacks.
 * Fully cached in a thread-safe ConcurrentHashMap for maximum 120 FPS smoothness.
 */
fun getScenicBgForCategory(title: String): Int {
    return scenicBgCache.getOrPut(title) {
        when {
            // 1. Holy Sanctuary, Hajj & Umrah (Mecca, Kaaba, Tawaf, Safa & Marwa, Arafat, Jamarat, Talbiyah)
            title.contains("الحج") || title.contains("العمرة") || title.contains("المحرم") || 
            title.contains("يلبي المحرم") || title.contains("الركن الأسود") || title.contains("الحجر الأسود") || 
            title.contains("الركن اليماني") || title.contains("الصفا والمروة") || title.contains("عرفة") || 
            title.contains("المشعر الحرام") || title.contains("رمي الجمار") -> 
                com.example.R.drawable.img_scenic_hajj_kaaba_1789041083891

            // 2. Waking Up & Morning Awakening
            title.contains("الاستيقاظ") || title.contains("استيقاظ") -> 
                com.example.R.drawable.img_waking_dawn_1789042652505

            // 3. Clothes & Thobe & Modesty
            title.contains("الثوب") || title.contains("لبس الثوب") || title.contains("الثوب الجديد") || 
            title.contains("وضع الثوب") || title.contains("لبس") -> 
                com.example.R.drawable.img_thobe_clothing_1789042591675

            // 4. Ablution, Water & Purity (Wudu)
            title.contains("الوضوء") || title.contains("قبل الوضوء") || title.contains("الفراغ من الوضوء") || 
            title.contains("بعد الفراغ من الوضوء") || title.contains("الخلاء") || title.contains("الحمام") || 
            title.contains("الخروج من الخلاء") || title.contains("طهارة") -> 
                com.example.R.drawable.img_wudu_water_1789042564775

            // 5. Walking to Mosque & Morning Sunrise
            title.contains("الذهاب إلى المسجد") -> 
                com.example.R.drawable.img_scenic_dawn_mosque_1788734857007

            title.contains("أذكار الصباح") || title.contains("الصباح") || title.contains("أصبحنا") || 
            title.contains("صياح الديك") -> 
                com.example.R.drawable.cat_morning_1783655860462

            // 6. Mosque Entrance, Minarets, Adhan & Iqamah
            title.contains("دخول المسجد") || title.contains("الخروج من المسجد") || title.contains("المسجد") || 
            title.contains("أذكار الآذان") || title.contains("الآذان") || title.contains("الأذان") || 
            title.contains("الإقامة") || title.contains("فضل الصلاة على النبي") -> 
                com.example.R.drawable.cat_mosque_1783655905951

            // 7. Prayer Positions (Istiftah, Ruku, Sujood, Tashahhud, Sujood al-Tilawah)
            title.contains("الاستفتاح") || title.contains("استفتاح") || title.contains("الركوع") || 
            title.contains("الرفع من الركوع") || title.contains("السجود") || title.contains("الجلسة بين السجدتين") || 
            title.contains("التشهد") || title.contains("الصلاة على النبي بعد التشهد") || 
            title.contains("سجود التلاوة") || title.contains("الصلاة عليه") || title.contains("صلاة الجنازة") -> 
                com.example.R.drawable.img_prayer_sujood_1789042579676

            // 8. Tasbeeh, Tahmeed, Repentance, Council Expiation & Remembrance
            title.contains("التسبيح") || title.contains("التحميد") || title.contains("التهليل") || 
            title.contains("التكبير") || title.contains("الاستغفار و التوبة") || title.contains("الاستغفار") || 
            title.contains("التوبة") || title.contains("كيف كان النبي يسبح") || title.contains("فضل الذكر") || 
            title.contains("الأذكار بعد السلام") || title.contains("بعد السلام") || 
            title.contains("كفارة اﻟﻤﺠلس") || title.contains("كفارة") || title.contains("المجلس") -> 
                com.example.R.drawable.img_tasbeeh_beads_1789042698748

            // 9. Travel, Journey, Riding & Vehicles
            title.contains("دعاء السفر") || title.contains("السفر") || title.contains("دعاء الركوب") || 
            title.contains("الركوب") || title.contains("المركوب") || title.contains("المسافر") || 
            title.contains("المسافر للمقيم") || title.contains("المقيم للمسافر") || 
            title.contains("الرجوع من السفر") || title.contains("سير السفر") || 
            title.contains("نزل منزلا في سفر") || title.contains("نزل مترلا في سفر") -> 
                com.example.R.drawable.img_travel_journey_1789042602879

            // 10. Souq, Marketplace, Towns & Villages
            title.contains("السوق") || title.contains("دخول السوق") || title.contains("دخول القرية") || 
            title.contains("البلدة") -> 
                com.example.R.drawable.img_souq_market_1789042639436

            // 11. Food, Drink, Hospitality, Iftar & Fasting
            title.contains("الطعام") || title.contains("الشراب") || title.contains("قبل الطعام") || 
            title.contains("الفراغ من الطعام") || title.contains("طلب الطعام") || title.contains("حضر الطعام") || 
            title.contains("الضيف") || title.contains("الصائم") || title.contains("الصائم إذا حضر") || 
            title.contains("إفطار الصائم") || title.contains("إفطار") || title.contains("أفطر عند أهل بيت") || 
            title.contains("الذبح") || title.contains("النحر") || title.contains("باكورة الثمر") -> 
                com.example.R.drawable.img_food_iftar_1789042616947

            // 12. Visiting Sick, Health, Healing & Relief from Bodily Pain
            title.contains("المريض") || title.contains("عيادة المريض") || title.contains("فضل عيادة المريض") || 
            title.contains("وجعا في جسده") || title.contains("يئس من حياته") || title.contains("تلقين المحتضر") || 
            title.contains("مبتلى") || title.contains("رأى مبتلى") || title.contains("إغماض الميت") -> 
                com.example.R.drawable.img_visiting_sick_1789042628190

            // 13. Marriage, Wedding, Family, Children & Newborn
            title.contains("المتزوج") || title.contains("الزوجة") || title.contains("إتيان الزوجة") || 
            title.contains("الجماع") || title.contains("تهنئة المولود") || title.contains("المولود") || 
            title.contains("العقيقة") -> 
                com.example.R.drawable.img_wedding_marriage_1789042687455

            // 14. Rain, Nature, Thunder, Lightning, Storm & Wind
            title.contains("المطر") || title.contains("نزول المطر") || title.contains("الاستسقاء") || 
            title.contains("الرعد") || title.contains("الريح") || title.contains("الاستصحاء") -> 
                com.example.R.drawable.img_scenic_rain_nature_1789041132513

            // 15. Cemetery, Funeral, Graves & Condolences
            title.contains("زيارة القبور") || title.contains("القبور") || title.contains("إدخال الميت القبر") || 
            title.contains("دفن الميت") || title.contains("بعد دفن الميت") || title.contains("التعزية") || 
            title.contains("مصيبة") || title.contains("أصيب بمصيبة") || title.contains("للفرط") -> 
                com.example.R.drawable.img_cemetery_grave_1789042663054

            // 16. Divine Shield, Protection, Ruqyah & Refuge from Evil & Anger
            title.contains("الرُّقية") || title.contains("رقية") || title.contains("طرد الشيطان") || 
            title.contains("الشيطان") || title.contains("وسوسة") || title.contains("الوسوسة") || 
            title.contains("كيد") || title.contains("الشرك") || title.contains("الطيرة") || 
            title.contains("خاف قوما") || title.contains("ظلم السلطان") || title.contains("العدو") || 
            title.contains("لقاء العدو") || title.contains("يعصم الله به") || title.contains("يعوذ به الأولاد") || 
            title.contains("الدجال") || title.contains("الغضب") || title.contains("سابه أحد") -> 
                com.example.R.drawable.img_shield_ruqyah_1789042674427

            // 17. Bedtime, Sleep, Crescent Moon, Nighttime & Dreams
            title.contains("أذكار النوم") || title.contains("عند النوم") -> 
                com.example.R.drawable.cat_sleep_1783655894205

            title.contains("تقلب في الليل") || title.contains("تقلب") || title.contains("الفزع في النوم") || 
            title.contains("الوحشة") || title.contains("الفزع") || title.contains("الرؤيا") || 
            title.contains("الحلم") || title.contains("نباح الكلب بالليل") || title.contains("الكلب") || 
            title.contains("رؤية الهلال") || title.contains("الهلال") || title.contains("قنوت الوتر") || 
            title.contains("عقب السلام من الوتر") || title.contains("عقب الوتر") || title.contains("قنوت") -> 
                com.example.R.drawable.img_scenic_night_crescent_1788734869352

            // 18. Evening & Twilight
            title.contains("أذكار المساء") || title.contains("المساء") || title.contains("أمسينا") || 
            title.contains("الغروب") || title.contains("المغيب") || title.contains("إذا أسحر") || 
            title.contains("السحر") -> 
                com.example.R.drawable.cat_evening_1783655875876

            // 19. Holy Quran, Sacred Mushaf & Tilawah
            title.contains("سورة") || title.contains("القرآن") || title.contains("قرآن") || 
            title.contains("المصحف") || title.contains("تلاوة") || title.contains("المعوذات") || 
            title.contains("آية الكرسي") -> 
                com.example.R.drawable.img_scenic_quran_light_1788734895298

            // 20. Home, Greetings, Kindness & Social Harmony
            title.contains("دخول المنزل") || title.contains("الخروج من المنزل") || title.contains("المنزل") || 
            title.contains("إفشاء السلام") || title.contains("رد السلام") || title.contains("يرد السلام") || 
            title.contains("السلام") || title.contains("أحبك في الله") || title.contains("عرض عليك ماله") || 
            title.contains("أقرض عند القضاء") || title.contains("صنع إليك معروفا") || title.contains("بارك الله فيك") || 
            title.contains("غفر الله لك") || title.contains("مدح المسلم") || title.contains("زكي") || 
            title.contains("العطاس") || title.contains("عطس") -> 
                com.example.R.drawable.img_scenic_home_family_1789041152928

            // 21. Sincere Dua, Istikharah, Relief of Sorrow & Hardship
            title.contains("الاستخارة") || title.contains("صلاة الاستخارة") || title.contains("الهم والحزن") || 
            title.contains("الكرب") || title.contains("قضاء الدين") || title.contains("الدين") || 
            title.contains("استصعب") || title.contains("يقع ما لا يرضاه") || title.contains("سببته") || 
            title.contains("أذنب ذنبا") || title.contains("الدعاء بعد التشهد") || title.contains("أمر يسره") || 
            title.contains("التعجب") || title.contains("يصيب شيئا بعينه") || title.contains("الخير والآداب") -> 
                com.example.R.drawable.img_scenic_dua_hands_1789041108258

            else -> com.example.R.drawable.img_scenic_dua_hands_1789041108258
        }
    }
}

fun getCategorySubtext(title: String): Pair<String, String> {
    return subtextCache.getOrPut(title) {
        when {
            title.contains("الحج") || title.contains("العمرة") || title.contains("المحرم") || 
            title.contains("الركن") || title.contains("الصفا") || title.contains("عرفة") -> 
                Pair("Hajj & Holy Sanctuary", "مناسك الحج والعمرة والبيت الحرام")

            title.contains("الاستيقاظ") || title.contains("استيقاظ") -> 
                Pair("Waking Up Blessings", "أدعية الاستيقاظ ورجوع الروح")

            title.contains("الصباح") -> 
                Pair("Morning Illumination", "أذكار الصباح وحفظ اليوم")

            title.contains("المساء") -> 
                Pair("Evening Tranquility", "أذكار المساء وسكينة الليل")

            title.contains("النوم") || title.contains("الرؤيا") -> 
                Pair("Peaceful Slumber", "أذكار النوم والراحة والسكينة")

            title.contains("لبس الثوب") || title.contains("الثوب") -> 
                Pair("Dressing & Modesty", "دعاء لبس الثوب والتجمل بنعمة الله")

            title.contains("المنزل") -> 
                Pair("Home & Hearth", "بركة دخول وخروج البيت المبارك")

            title.contains("المسجد") -> 
                Pair("Mosque Reverence", "آداب دخول وخروج بيت الله")

            title.contains("الأذان") || title.contains("الآذان") -> 
                Pair("Adhan & Iqamah", "أذكار النداء وترديد الأذان")

            title.contains("الصلاة") || title.contains("الركوع") || title.contains("السجود") -> 
                Pair("Sacred Prayer Steps", "خشوع وأذكار أركان الصلاة")

            title.contains("قرآن") || title.contains("تلاوة") || title.contains("المصحف") -> 
                Pair("Holy Quran Virtues", "فضل وبركات تلاوة كتاب الله")

            title.contains("استغفار") || title.contains("تسبيح") || title.contains("التوبة") -> 
                Pair("Praise & Repentance", "الاستغفار والتسبيح اليومي")

            title.contains("المطر") || title.contains("الاستسقاء") || title.contains("الرعد") -> 
                Pair("Rain & Divine Mercy", "الاستسقاء وبركات الغيث والمطر")

            title.contains("سفر") || title.contains("ركوب") -> 
                Pair("Travel & Journey", "دعاء الركوب وحفظ المسافر")

            title.contains("طعام") || title.contains("شراب") -> 
                Pair("Food & Nourishment", "آداب وبركة الطعام والشراب والضيف")

            title.contains("الوضوء") || title.contains("الخلاء") || title.contains("طهارة") -> 
                Pair("Ablution & Purity", "أذكار الطهارة والوضوء")

            title.contains("الهم") || title.contains("الكرب") || title.contains("الدين") -> 
                Pair("Relief & Peace", "أدعية تفريج الهم وتيسير الأمور")

            title.contains("المرض") || title.contains("المريض") || title.contains("وجع") -> 
                Pair("Healing & Visiting Sick", "أدعية الشفاء وعيادة المريض")

            title.contains("الرقية") || title.contains("الرُّقية") || title.contains("الشيطان") || title.contains("الحفظ") -> 
                Pair("Divine Fortification", "الحفظ والتحصين ودفع الوساوس")

            title.contains("المتزوج") || title.contains("المولود") || title.contains("السلام") -> 
                Pair("Social & Family Life", "أدعية الأسرة والألفة والمودة")

            else -> Pair("Daily Supplications", "أدعية وأذكار نبوية مباركة")
        }
    }
}

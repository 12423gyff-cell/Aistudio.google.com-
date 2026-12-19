package com.example.model

import android.content.Context
import android.util.Log
import com.example.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

data class PropheticDuaItem(
    val id: String,
    val number: Int = 1,
    val title: String,
    val prophetOrTopic: String = "",
    val duaText: String,
    val isQuran: Boolean = false,
    val story: String = "",
    val evidenceVerseOrHadith: String = "",
    val sourceReference: String = "",
    val meaningAndBenefit: String = "",
    val scholarlyNote: String = "",
    val imageKey: String = "madinah_arch"
)

data class PropheticSubGroup(
    val id: String,
    val title: String,
    val subtitle: String = "",
    val imageKey: String = "madinah_arch",
    val intro: String = "",
    val items: List<PropheticDuaItem> = emptyList()
)

data class PropheticChapter(
    val id: Int,
    val title: String,
    val subtitle: String = "",
    val filterTag: String = "",
    val imageKey: String = "madinah_arch",
    val intro: String = "",
    val items: List<PropheticDuaItem> = emptyList(),
    val subGroups: List<PropheticSubGroup> = emptyList()
)

private data class PropheticEncyclopediaRoot(
    val version: Int = 2,
    val title: String = "",
    val chapters: List<PropheticChapter> = emptyList()
)

object PropheticDuasRepository {
    private const val TAG = "PropheticDuasRepository"
    private const val PREFS_NAME = "prophetic_duas_prefs"
    private const val KEY_FAVORITES = "favorite_dua_ids"

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
    }

    private val _chaptersFlow = MutableStateFlow<List<PropheticChapter>>(emptyList())
    val chaptersFlow: StateFlow<List<PropheticChapter>> = _chaptersFlow.asStateFlow()

    private val _favoritesFlow = MutableStateFlow<Set<String>>(emptySet())
    val favoritesFlow: StateFlow<Set<String>> = _favoritesFlow.asStateFlow()

    private val _isLoadedFlow = MutableStateFlow(false)
    val isLoadedFlow: StateFlow<Boolean> = _isLoadedFlow.asStateFlow()

    fun parseEncyclopediaJson(jsonString: String): List<PropheticChapter> {
        val adapter = moshi.adapter(PropheticEncyclopediaRoot::class.java)
        val root = adapter.fromJson(jsonString) ?: return emptyList()
        return root.chapters.map { ch ->
            val resolvedItems = if (ch.subGroups.isNotEmpty()) {
                ch.subGroups.flatMap { it.items }
            } else {
                ch.items
            }
            ch.copy(items = resolvedItems)
        }
    }

    suspend fun loadIfNeeded(context: Context) {
        loadFavorites(context)
        if (_isLoadedFlow.value && _chaptersFlow.value.isNotEmpty()) return

        withContext(Dispatchers.IO) {
            try {
                val jsonString = context.assets
                    .open("prophetic_duas.json")
                    .bufferedReader(Charsets.UTF_8)
                    .use { it.readText() }

                _chaptersFlow.value = parseEncyclopediaJson(jsonString)
                _isLoadedFlow.value = true
            } catch (e: Exception) {
                Log.e(TAG, "Error loading prophetic_duas.json", e)
            }
        }
    }

    fun loadFavorites(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val saved = prefs.getStringSet(KEY_FAVORITES, emptySet())?.toSet() ?: emptySet()
        if (_favoritesFlow.value != saved) {
            _favoritesFlow.value = saved
        }
    }

    fun toggleFavorite(context: Context, duaId: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updated = _favoritesFlow.value.toMutableSet()
        if (updated.contains(duaId)) {
            updated.remove(duaId)
        } else {
            updated.add(duaId)
        }
        _favoritesFlow.value = updated
        prefs.edit().putStringSet(KEY_FAVORITES, updated).apply()
    }

    fun resolveDrawableRes(imageKey: String): Int {
        return when (imageKey) {
            "adam_eden" -> R.drawable.img_prophet_adam_eden_1796719447791
            "nuh_sea" -> R.drawable.img_prophet_nuh_sea_1796719677659
            "musa_sinai" -> R.drawable.img_prophet_musa_sinai_1796719679005
            "yunus_ocean" -> R.drawable.img_prophet_yunus_ocean_1796719676335
            "madinah_arch" -> R.drawable.img_prophet_madinah_arch_1796719677180
            "ayyub_oasis" -> R.drawable.img_prophet_ayyub_oasis_1796719756316
            "sulayman_palace" -> R.drawable.img_prophet_sulayman_palace_1796719756653
            "zakariyya_mihrab" -> R.drawable.img_prophet_zakariyya_mihrab_1796719757919
            "ibrahim_sanctuary" -> R.drawable.dua_ibrahim_sanctuary_1797712023156
            "yaqub_yusuf" -> R.drawable.dua_yaqub_yusuf_1797712021468
            "prophets_desert" -> R.drawable.dua_prophets_desert_1797712022331
            "kahf_light" -> R.drawable.dua_kahf_light_1797712024132
            "companions_lantern" -> R.drawable.dua_companions_lantern_1797712024810
            "rabbana_quran" -> R.drawable.dua_rabbana_quran_1797712046634
            "angels_sky" -> R.drawable.dua_angels_sky_1797712048672
            "aisha_courtyard" -> R.drawable.dua_aisha_courtyard_1797712050106
            "kaaba_lanterns" -> R.drawable.bg_kaaba_lanterns_1789062289146
            "makkah_clock" -> R.drawable.bg_makkah_clock_1789062274864
            "isfahan_dome" -> R.drawable.bg_isfahan_dome_1789062251088
            "arch_calligraphy" -> R.drawable.bg_arch_calligraphy_1789062262942
            "dawn_mosque" -> R.drawable.img_scenic_dawn_mosque_1788734857007
            "garden_fountain" -> R.drawable.img_scenic_garden_fountain_1788734882391
            "bg_prayer_1" -> R.drawable.bg_prayer_1
            "bg_prayer_2" -> R.drawable.bg_prayer_2
            "bg_prayer_3" -> R.drawable.bg_prayer_3
            else -> R.drawable.img_prophet_madinah_arch_1796719677180
        }
    }

    fun formatForShareOrCopy(dua: PropheticDuaItem): String {
        return buildString {
            appendLine("✦ ${dua.title} (${dua.prophetOrTopic})")
            appendLine()
            if (dua.isQuran) {
                appendLine("﴿ ${dua.duaText} ﴾")
            } else {
                appendLine("«${dua.duaText}»")
            }
            if (dua.story.isNotBlank()) {
                appendLine()
                appendLine("📖 قصة الدعاء:")
                appendLine(dua.story)
            }
            if (dua.evidenceVerseOrHadith.isNotBlank()) {
                appendLine()
                appendLine("🕌 الدليل والتوثيق:")
                appendLine(dua.evidenceVerseOrHadith)
            }
            if (dua.sourceReference.isNotBlank()) {
                appendLine("المصدر: ${dua.sourceReference}")
            }
            if (dua.meaningAndBenefit.isNotBlank()) {
                appendLine()
                appendLine("✨ المعنى والفائدة:")
                appendLine(dua.meaningAndBenefit)
            }
        }.trim()
    }
}

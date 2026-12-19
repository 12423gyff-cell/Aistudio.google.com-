package com.example.model

import android.content.Context
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TasbeehSequenceStep(
    val text: String,
    val count: Int
)

data class TasbeehSunnahCount(
    val value: Any? = null,
    val whenText: String? = null,
    val status: String? = null
) {
    val numericValue: Int?
        get() = when (value) {
            is Int -> value.takeIf { it > 0 }
            is Double -> value.toInt().takeIf { it > 0 }
            is Long -> value.toInt().takeIf { it > 0 }
            is String -> value.filter { it.isDigit() }.toIntOrNull()?.takeIf { it > 0 }
            else -> null
        }

    val displayBadge: String
        get() {
            val valStr = when (value) {
                is Double -> if (value % 1.0 == 0.0) value.toInt().toString() else value.toString()
                null -> null
                else -> value.toString()
            }
            return listOfNotNull(
                valStr?.let { "الوارد: $it" },
                whenText?.takeIf { it.isNotBlank() }
            ).joinToString(" • ").ifBlank { status.orEmpty() }
        }
}

data class TasbeehSourceInfo(
    val type: String = "",
    val reference: String = "",
    val url: String? = null
)

data class TasbeehCategory(
    val id: String,
    val name: String,
    val description: String = "",
    val isDisputed: Boolean = false
)

data class TasbeehItem(
    val id: String,
    val title: String,
    val text: String,
    val virtue: String = "",
    val recommendedCount: Int = 100,
    val categoryId: String = "tasbih",
    val category: String = "التسبيح",
    val sourceType: String = "general",
    val grade: String? = null,
    val context: String = "",
    val sunnahCount: TasbeehSunnahCount? = null,
    val sourceReferences: List<String> = emptyList(),
    val tags: List<String> = emptyList(),
    val sequence: List<TasbeehSequenceStep> = emptyList(),
    val isCustom: Boolean = false
) {
    val sourceTypeLabel: String
        get() = when (sourceType) {
            "quran" -> "قرآن كريم"
            "hadith" -> grade?.takeIf { it.length <= 24 } ?: "حديث مأثور"
            "disputed" -> "مسألة خلافية"
            else -> "صيغة عامة جائزة"
        }

    val sunnahSuggestedTarget: Int?
        get() = sunnahCount?.numericValue ?: sequence.sumOf { it.count }.takeIf { it > 0 }
}

// Raw JSON DTOs for adhkar_tasbih_library.json
private data class RawTasbeehLibrary(
    val schema: String? = null,
    val title: String? = null,
    val categories: List<RawTasbeehCategory> = emptyList(),
    val sources: Map<String, TasbeehSourceInfo> = emptyMap()
)

private data class RawTasbeehCategory(
    val id: String,
    val name: String,
    val description: String? = null,
    val entries: List<RawTasbeehEntry> = emptyList()
)

private data class RawSunnahCount(
    val value: Any? = null,
    @Json(name = "when") val whenText: String? = null,
    val status: String? = null
)

private data class RawTasbeehEntry(
    val id: String,
    val title: String,
    val text: String,
    @Json(name = "source_type") val sourceType: String? = "general",
    @Json(name = "source_refs") val sourceRefs: List<String>? = emptyList(),
    val grade: String? = null,
    val context: String? = null,
    @Json(name = "sunnah_count") val sunnahCount: RawSunnahCount? = null,
    val note: String? = null,
    val tags: List<String>? = emptyList(),
    val sequence: List<TasbeehSequenceStep>? = emptyList()
)

data class ParsedTasbeehLibrary(
    val categories: List<TasbeehCategory>,
    val items: List<TasbeehItem>
)

enum class BeadStyle(val key: String, val displayName: String) {
    AMBER("amber", "الكهرمان العسلي"),
    GALAXY_CYAN("galaxy_cyan", "المجرة السماوية"),
    GALAXY_GOLD("galaxy_gold", "المجرة الذهبية");

    companion object {
        fun fromKey(key: String?): BeadStyle =
            entries.firstOrNull { it.key == key } ?: AMBER
    }
}

data class TasbeehUiState(
    val categories: List<TasbeehCategory> = emptyList(),
    val items: List<TasbeehItem> = emptyList(),
    val selectedItem: TasbeehItem = DEFAULT_TASBEEH_ITEM,
    val currentCount: Int = 0,
    /**
     * Null = Open Count Mode (عداد مفتوح) respecting the scholarly library policy.
     * Non-null = User-selected custom target (e.g., 1000) or applied Sunnah count.
     */
    val targetCount: Int? = null,
    val completedCycles: Int = 0,
    val totalLifetimeCount: Long = 0L,
    val beadStyle: BeadStyle = BeadStyle.AMBER,
    val soundEnabled: Boolean = true,
    val hapticEnabled: Boolean = true
)

val DEFAULT_TASBEEH_ITEM = TasbeehItem(
    id = "istighfar_astaghfirullah",
    title = "أستغفر الله",
    text = "أَسْتَغْفِرُ اللَّهَ",
    virtue = "صيغة موجزة صحيحة المعنى، ويجوز الإكثار منها دون عدد محدد خارج المواضع التي ورد فيها عدد.",
    recommendedCount = 100,
    categoryId = "istighfar",
    category = "الاستغفار والتوبة",
    sourceType = "general",
    context = "ذكر مطلق؛ ويقال بعد الصلاة المكتوبة",
    sunnahCount = TasbeehSunnahCount(value = 3, whenText = "بعد الصلاة المكتوبة", status = "ثابت في صحيح مسلم")
)

object TasbeehRepository {
    private const val PREFS_NAME = "hisn_tasbeeh_prefs"
    private const val KEY_SELECTED_ID = "selected_id"
    private const val KEY_CURRENT_COUNT = "current_count"
    private const val KEY_TARGET_COUNT = "target_count_v2"
    private const val KEY_CYCLES = "completed_cycles"
    private const val KEY_LIFETIME = "lifetime_count"
    private const val KEY_BEAD_STYLE = "bead_style"
    private const val KEY_SOUND_ENABLED = "sound_enabled"
    private const val KEY_HAPTIC_ENABLED = "haptic_enabled"
    private const val KEY_CUSTOM_ITEMS = "custom_items_json"

    private const val OPEN_COUNT_SENTINEL = -1
    private const val OPEN_COUNT_RING_CYCLE = 33

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
    }

    private val libraryAdapter by lazy { moshi.adapter(RawTasbeehLibrary::class.java) }
    private val listType = Types.newParameterizedType(List::class.java, TasbeehItem::class.java)
    private val listAdapter by lazy { moshi.adapter<List<TasbeehItem>>(listType) }

    private val _state = MutableStateFlow(TasbeehUiState())
    val state: StateFlow<TasbeehUiState> = _state.asStateFlow()

    @Volatile
    private var loaded = false

    fun parseLibraryJson(json: String): ParsedTasbeehLibrary {
        return try {
            val raw = libraryAdapter.fromJson(json) ?: return ParsedTasbeehLibrary(emptyList(), emptyList())
            val categories = mutableListOf<TasbeehCategory>()
            val items = mutableListOf<TasbeehItem>()

            for (cat in raw.categories) {
                val isDisputed = cat.id == "disputed"
                categories.add(
                    TasbeehCategory(
                        id = cat.id,
                        name = cat.name,
                        description = cat.description.orEmpty(),
                        isDisputed = isDisputed
                    )
                )
                for (entry in cat.entries) {
                    if (entry.text.isBlank()) continue
                    val resolvedRefs = entry.sourceRefs.orEmpty().mapNotNull { refKey ->
                        raw.sources[refKey]?.reference
                    }
                    val sc = entry.sunnahCount?.let {
                        TasbeehSunnahCount(
                            value = it.value,
                            whenText = it.whenText,
                            status = it.status
                        )
                    }
                    val virtueText = buildString {
                        if (!entry.note.isNullOrBlank()) {
                            append(entry.note.trim())
                        } else if (!entry.context.isNullOrBlank()) {
                            append(entry.context.trim())
                        }
                    }
                    val recCount = sc?.numericValue
                        ?: entry.sequence.orEmpty().sumOf { it.count }.takeIf { it > 0 }
                        ?: 100

                    items.add(
                        TasbeehItem(
                            id = entry.id,
                            title = entry.title,
                            text = entry.text,
                            virtue = virtueText,
                            recommendedCount = recCount,
                            categoryId = cat.id,
                            category = cat.name,
                            sourceType = entry.sourceType ?: "general",
                            grade = entry.grade,
                            context = entry.context.orEmpty(),
                            sunnahCount = sc,
                            sourceReferences = resolvedRefs,
                            tags = entry.tags.orEmpty(),
                            sequence = entry.sequence.orEmpty(),
                            isCustom = false
                        )
                    )
                }
            }
            ParsedTasbeehLibrary(categories, items)
        } catch (_: Exception) {
            ParsedTasbeehLibrary(emptyList(), emptyList())
        }
    }

    fun parseTasbeehJson(json: String): List<TasbeehItem> {
        return try {
            listAdapter.fromJson(json).orEmpty().filter { it.text.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun sanitizeTargetCount(rawInput: String): Int? {
        val normalized = buildString {
            for (ch in rawInput.trim()) {
                when (ch) {
                    in '0'..'9' -> append(ch)
                    in '٠'..'٩' -> append(('0'.code + (ch.code - '٠'.code)).toChar())
                    in '۰'..'۹' -> append(('0'.code + (ch.code - '۰'.code)).toChar())
                }
            }
        }
        val parsed = normalized.toIntOrNull() ?: return null
        if (parsed <= 0) return null
        return parsed.coerceIn(1, 1_000_000)
    }

    /**
     * Computes progress ring ratio [0f..1f].
     * In Open Count mode (target == null or <= 0), cycles gracefully every 33 taps.
     */
    fun computeTasbeehProgress(count: Int, target: Int?): Float {
        if (count <= 0) return 0f
        val effectiveTarget = if (target != null && target > 0) target else OPEN_COUNT_RING_CYCLE
        if (count >= effectiveTarget) {
            val rem = count % effectiveTarget
            return if (rem == 0) 1f else (rem.toFloat() / effectiveTarget.toFloat()).coerceIn(0f, 1f)
        }
        return (count.toFloat() / effectiveTarget.toFloat()).coerceIn(0f, 1f)
    }

    fun computeDiamondLitCount(count: Int, target: Int?): Int {
        if (count <= 0) return 0
        val ratio = computeTasbeehProgress(count, target)
        return when {
            ratio >= 0.999f -> 3
            ratio >= 0.66f -> 2
            ratio >= 0.33f -> 1
            else -> 0
        }
    }

    fun loadIfNeeded(context: Context, forceReload: Boolean = false) {
        if (loaded && !forceReload && _state.value.items.isNotEmpty()) return
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val parsedLib = try {
            appCtx.assets.open("adhkar_tasbih_library.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
                .let { parseLibraryJson(it) }
        } catch (_: Exception) {
            ParsedTasbeehLibrary(emptyList(), emptyList())
        }

        val bundledItems = if (parsedLib.items.isNotEmpty()) {
            parsedLib.items
        } else {
            try {
                appCtx.assets.open("tasbeeh_list.json").bufferedReader(Charsets.UTF_8).use { it.readText() }
                    .let { parseTasbeehJson(it) }
            } catch (_: Exception) {
                listOf(DEFAULT_TASBEEH_ITEM)
            }.ifEmpty { listOf(DEFAULT_TASBEEH_ITEM) }
        }

        val customJson = prefs.getString(KEY_CUSTOM_ITEMS, null)
        val customItems = if (!customJson.isNullOrBlank()) {
            parseTasbeehJson(customJson).map { it.copy(isCustom = true, categoryId = "custom", category = "تسبيحاتي") }
        } else {
            emptyList()
        }

        val allItems = bundledItems + customItems
        val savedId = prefs.getString(KEY_SELECTED_ID, bundledItems.first().id)
        val selected = allItems.firstOrNull { it.id == savedId } ?: allItems.first()

        // Default is OPEN COUNT (null) per scholarly counter_policy and user preference!
        val savedTargetRaw = prefs.getInt(KEY_TARGET_COUNT, OPEN_COUNT_SENTINEL)
        val savedTarget: Int? = if (savedTargetRaw <= 0) null else savedTargetRaw.coerceIn(1, 1_000_000)

        val savedCount = prefs.getInt(KEY_CURRENT_COUNT, 0).coerceAtLeast(0)
        val savedCycles = prefs.getInt(KEY_CYCLES, 0).coerceAtLeast(0)
        val savedLifetime = prefs.getLong(KEY_LIFETIME, 0L).coerceAtLeast(0L)
        val savedBeadStyle = BeadStyle.fromKey(prefs.getString(KEY_BEAD_STYLE, BeadStyle.AMBER.key))
        val soundEnabled = prefs.getBoolean(KEY_SOUND_ENABLED, true)
        val hapticEnabled = prefs.getBoolean(KEY_HAPTIC_ENABLED, true)

        _state.value = TasbeehUiState(
            categories = parsedLib.categories,
            items = allItems,
            selectedItem = selected,
            currentCount = savedCount,
            targetCount = savedTarget,
            completedCycles = savedCycles,
            totalLifetimeCount = savedLifetime,
            beadStyle = savedBeadStyle,
            soundEnabled = soundEnabled,
            hapticEnabled = hapticEnabled
        )
        loaded = true
    }

    /**
     * Increments count by 1. Returns true ONLY when an explicit targetCount is set and just reached.
     */
    fun increment(context: Context): Boolean {
        loadIfNeeded(context)
        val current = _state.value
        val nextCount = current.currentCount + 1
        val target = current.targetCount
        val hitTarget = target != null && target > 0 && nextCount == target
        val cycleBase = if (target != null && target > 0) target else OPEN_COUNT_RING_CYCLE
        val nextCycles = if (nextCount % cycleBase == 0) current.completedCycles + 1 else current.completedCycles
        val nextLifetime = current.totalLifetimeCount + 1L
        val updated = current.copy(
            currentCount = nextCount,
            completedCycles = nextCycles,
            totalLifetimeCount = nextLifetime
        )
        _state.value = updated
        persist(context, updated)
        return hitTarget
    }

    fun resetCurrentCount(context: Context) {
        loadIfNeeded(context)
        val updated = _state.value.copy(currentCount = 0)
        _state.value = updated
        persist(context, updated)
    }

    /**
     * Sets a custom target count, or passes null to activate Open Count Mode (عداد مفتوح).
     */
    fun setTargetCount(context: Context, newTarget: Int?) {
        loadIfNeeded(context)
        val safeTarget = newTarget?.coerceIn(1, 1_000_000)
        val updated = _state.value.copy(targetCount = safeTarget)
        _state.value = updated
        persist(context, updated)
    }

    /**
     * Selects a tasbeeh item. Defaults to Open Count Mode (null) unless an explicit target is requested.
     */
    fun selectTasbeeh(context: Context, item: TasbeehItem, explicitTarget: Int? = null) {
        loadIfNeeded(context)
        val current = _state.value
        val updated = current.copy(
            selectedItem = item,
            currentCount = 0,
            targetCount = explicitTarget?.coerceIn(1, 1_000_000)
        )
        _state.value = updated
        persist(context, updated)
    }

    fun selectNextTasbeeh(context: Context) {
        loadIfNeeded(context)
        val current = _state.value
        if (current.items.isEmpty()) return
        val nonDisputed = current.items.filter { it.sourceType != "disputed" }.ifEmpty { current.items }
        val idx = nonDisputed.indexOfFirst { it.id == current.selectedItem.id }
        val nextItem = nonDisputed[(idx + 1) % nonDisputed.size]
        selectTasbeeh(context, nextItem, explicitTarget = current.targetCount)
    }

    fun addCustomTasbeeh(context: Context, text: String, virtue: String, optionalTarget: Int?) {
        loadIfNeeded(context)
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        val newItem = TasbeehItem(
            id = "custom_${System.currentTimeMillis()}",
            title = "تسبيح مخصص",
            text = trimmed,
            virtue = virtue.trim(),
            recommendedCount = optionalTarget?.coerceIn(1, 1_000_000) ?: 100,
            categoryId = "custom",
            category = "تسبيحاتي",
            sourceType = "general",
            context = "ذكر مخصص",
            isCustom = true
        )
        val current = _state.value
        val updatedItems = current.items + newItem
        val updated = current.copy(
            items = updatedItems,
            selectedItem = newItem,
            currentCount = 0,
            targetCount = optionalTarget?.coerceIn(1, 1_000_000)
        )
        _state.value = updated
        persist(context, updated)
        persistCustomItems(context, updatedItems.filter { it.isCustom })
    }

    fun deleteCustomTasbeeh(context: Context, id: String) {
        loadIfNeeded(context)
        val current = _state.value
        val remaining = current.items.filterNot { it.id == id && it.isCustom }
        if (remaining.isEmpty()) return
        val nextSelected = if (current.selectedItem.id == id) remaining.first() else current.selectedItem
        val updated = current.copy(
            items = remaining,
            selectedItem = nextSelected,
            currentCount = if (current.selectedItem.id == id) 0 else current.currentCount
        )
        _state.value = updated
        persist(context, updated)
        persistCustomItems(context, remaining.filter { it.isCustom })
    }

    fun setBeadStyle(context: Context, style: BeadStyle) {
        loadIfNeeded(context)
        val updated = _state.value.copy(beadStyle = style)
        _state.value = updated
        persist(context, updated)
    }

    fun toggleSound(context: Context) {
        loadIfNeeded(context)
        val updated = _state.value.copy(soundEnabled = !_state.value.soundEnabled)
        _state.value = updated
        persist(context, updated)
    }

    fun toggleHaptic(context: Context) {
        loadIfNeeded(context)
        val updated = _state.value.copy(hapticEnabled = !_state.value.hapticEnabled)
        _state.value = updated
        persist(context, updated)
    }

    private fun persist(context: Context, s: TasbeehUiState) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SELECTED_ID, s.selectedItem.id)
            .putInt(KEY_CURRENT_COUNT, s.currentCount)
            .putInt(KEY_TARGET_COUNT, s.targetCount ?: OPEN_COUNT_SENTINEL)
            .putInt(KEY_CYCLES, s.completedCycles)
            .putLong(KEY_LIFETIME, s.totalLifetimeCount)
            .putString(KEY_BEAD_STYLE, s.beadStyle.key)
            .putBoolean(KEY_SOUND_ENABLED, s.soundEnabled)
            .putBoolean(KEY_HAPTIC_ENABLED, s.hapticEnabled)
            .apply()
        // Notify Tasbeeh home screen widget if placed
        try {
            val intent = android.content.Intent("com.example.widget.ACTION_TASBEEH_SYNC").apply {
                setPackage(context.packageName)
            }
            context.sendBroadcast(intent)
        } catch (_: Exception) {}
    }

    private fun persistCustomItems(context: Context, customItems: List<TasbeehItem>) {
        val json = try {
            listAdapter.toJson(customItems)
        } catch (_: Exception) {
            "[]"
        }
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CUSTOM_ITEMS, json)
            .apply()
    }
}

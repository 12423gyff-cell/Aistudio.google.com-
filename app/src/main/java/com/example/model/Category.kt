package com.example.model

data class Zikr(
    val id: Int,
    val text: String,
    val count: Int,
    val instructions: String? = null,
    val hadithPreamble: String? = null,
    val hadithContext: String? = null,
    val hadithSource: String? = null,
    val hadithGrading: String? = null,
    val isQuran: Boolean = false,
    val surahName: String? = null,
    val surahSubtitle: String? = null
)

data class Category(
    val id: Int,
    val title: String,
    val azkar: List<Zikr>,
    val displayTitle: String = ChapterTitleHelper.getShortTitle(id, title)
)

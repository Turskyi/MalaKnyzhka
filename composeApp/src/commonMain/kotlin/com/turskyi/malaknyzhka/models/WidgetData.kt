package com.turskyi.malaknyzhka.models

data class WidgetData(
    val pageNumber: Int,
    val excerpt: String,
    val language: String = "uk"
)

data class RandomVerseData(
    val pageNumber: Int,
    val snippet: String
)

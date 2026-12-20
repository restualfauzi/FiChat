package com.visentastudio.fichat.domain.model

import androidx.compose.runtime.Immutable

@Immutable
data class ArticleSection(
    val title: String,
    val body: String,
    val bulletPoints: List<String> = emptyList(),
    val warningNote: String? = null
)

@Immutable
data class Article(
    val id: String,
    val title: String,
    val category: String,
    val readTimeMinutes: Int,
    val summary: String,
    val sections: List<ArticleSection>,
    val iconName: String = "Medical",
    val isEmergency: Boolean = false
)

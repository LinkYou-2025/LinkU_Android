package com.linku.core.domain.model.link

data class RecommendationPage(
    val items: List<LinkSimpleInfo>,
    val nextCursor: String?,
    val hasNext: Boolean,
)
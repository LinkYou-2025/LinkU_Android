package com.linku.core.domain.model.aiarticle

data class AiArticle(
    val id: Long,
    val userLinkuId: Long,
    val emotionId: Long,
    val emotionName: String,
    val categoryName: String,
    val summary: String,
    val imgUrl: String?,
    val memo: String?,
    val tags: List<String>,
    val title: String
)

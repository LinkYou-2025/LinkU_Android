package com.linku.home.presentation.model

data class RecommendationRequest(
    val situationId: Long,
    val emotionId: Long,
    val pageSize: Int,
    val requestId: Long,
)
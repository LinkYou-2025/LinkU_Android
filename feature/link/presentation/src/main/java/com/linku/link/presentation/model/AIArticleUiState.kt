package com.linku.link.presentation.model

import com.linku.core.domain.model.AiArticle

data class AIArticleUiState(
    val isLoading: Boolean = false,
    val aiArticle: AiArticle? = null,
    val displayTags: List<String> = emptyList(),
    val displaySummary: String = "",
    val errorMessage: String? = null
)
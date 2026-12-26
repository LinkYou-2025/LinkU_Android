package com.linku.curation.presentation.viewModel.intent

import com.linku.curation.domain.model.RecommendLink

sealed interface CurationDetailedIntent {
    data class ClickLink(val link: RecommendLink) : CurationDetailedIntent
    data object Retry : CurationDetailedIntent
}
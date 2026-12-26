package com.linku.curation.presentation.viewModel.sideeffect

sealed interface CurationKeywordLinksSideEffect {
    data class ShowToast(val message: String) : CurationKeywordLinksSideEffect
    data class NavigateToLinkDetail(val linkId: Long) : CurationKeywordLinksSideEffect
}

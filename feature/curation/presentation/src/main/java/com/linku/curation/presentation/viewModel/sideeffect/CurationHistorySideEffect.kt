package com.linku.curation.presentation.viewModel.sideeffect

sealed interface CurationHistorySideEffect {
    data class ShowToast(val message: String) : CurationHistorySideEffect
    data class NavigateToCurationDetail(val curationId: Long, val month: String) : CurationHistorySideEffect
}

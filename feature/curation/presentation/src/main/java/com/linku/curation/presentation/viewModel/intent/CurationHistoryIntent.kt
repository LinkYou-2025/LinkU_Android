package com.linku.curation.presentation.viewModel.intent

interface CurationHistoryIntent {
    data class ClickCurationHistory(val curationId: Long, val month: String) : CurationHistoryIntent
    object ClickPrev : CurationHistoryIntent
    object ClickNext : CurationHistoryIntent
}

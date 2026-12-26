package com.linku.curation.presentation.viewModel.intent

sealed interface CurationKeyWordIntent {
    data class ClickCurationKeyword(val keyword: String) : CurationKeyWordIntent
}
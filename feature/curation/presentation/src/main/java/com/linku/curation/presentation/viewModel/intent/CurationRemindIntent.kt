package com.linku.curation.presentation.viewModel.intent

sealed interface CurationRemindIntent {
    data class ClickLink(val userLinkuId: Long) : CurationRemindIntent
}

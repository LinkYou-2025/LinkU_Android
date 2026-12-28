package com.linku.curation.presentation.viewModel.state

import com.linku.curation.domain.model.UnreadLink

data class CurationRemindState(
    val links: List<UnreadLink> = emptyList(),
    val isLoading: Boolean = false,
    val isError: Boolean = false,
)

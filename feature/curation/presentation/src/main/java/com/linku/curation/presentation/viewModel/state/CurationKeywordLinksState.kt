package com.linku.curation.presentation.viewModel.state

import com.linku.curation.domain.model.LinkByKeyWord

data class CurationKeywordLinksState(
    val keyword: String = "",
    val nickname: String = "",
    val links: List<LinkByKeyWord> = emptyList(),
    val isLoading: Boolean = false,
    val isError: Boolean = false,
)

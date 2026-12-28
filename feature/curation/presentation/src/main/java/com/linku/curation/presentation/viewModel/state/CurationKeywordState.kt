package com.linku.curation.presentation.viewModel.state

import com.linku.curation.domain.model.KeyWord

data class CurationKeywordState(
    val nickname: String = "",
    val jobName: String = "",
    val keywords: List<KeyWord> = emptyList(),
    val isLoading: Boolean = false,
    val isError: Boolean = false,
)

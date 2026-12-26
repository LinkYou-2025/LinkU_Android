package com.linku.curation.presentation.viewModel.state

import com.linku.curation.domain.usecase.CurationMain

data class CurationState(
    val curationMain: CurationMain? = null,
    val isLoading: Boolean = false,
    val errorMessage: String = ""
)
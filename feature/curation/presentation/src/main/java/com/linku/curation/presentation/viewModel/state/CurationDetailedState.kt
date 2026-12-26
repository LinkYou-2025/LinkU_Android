package com.linku.curation.presentation.viewModel.state

import com.linku.curation.domain.usecase.MonthlyCurationDetail

data class CurationDetailedState(
    val monthlyCurationDetail: MonthlyCurationDetail? = null,
    val nickname: String = "",
    val isLoading: Boolean = false,
    val errorMessage: String = ""
)

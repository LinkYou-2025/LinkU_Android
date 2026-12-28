package com.linku.curation.presentation.viewModel.state

import com.linku.curation.domain.model.History

data class CurationHistoryState(
    val curationHistory: List<History> = emptyList(),
    val isLoading: Boolean = false,
    val year: Int = 0,
    val startYear: Int = 0,
    val currentYear: Int = 0,
) {
    val hasPrev: Boolean get() = year > startYear
    val hasNext: Boolean get() = year < currentYear
}

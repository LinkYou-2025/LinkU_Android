package com.linku.curation.presentation.viewModel.intent

import com.linku.curation.domain.model.LinkByKeyWord

sealed interface CurationKeywordLinksIntent {
    data class ClickLink(val linkId: Long) : CurationKeywordLinksIntent
}

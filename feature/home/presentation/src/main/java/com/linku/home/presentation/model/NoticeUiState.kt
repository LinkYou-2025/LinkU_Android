package com.linku.home.presentation.model

import com.linku.core.domain.model.alarm.AlarmDetail

data class NoticeUiState(
    val isLoading: Boolean = false,
    val detail: AlarmDetail = AlarmDetail(),
    val error: String? = null
)

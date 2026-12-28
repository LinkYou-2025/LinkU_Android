package com.linku.home.presentation.model

import com.linku.core.domain.model.alarm.AlarmDetail

/**
 * 공지 상세 화면의 상태
 *
 * @property isLoading 공지 조회 중 여부
 * @property detail 공지 내용. 조회 전이거나 실패하면 빈 값
 */
data class NoticeState(
    val isLoading: Boolean = false,
    val detail: AlarmDetail = AlarmDetail(),
)

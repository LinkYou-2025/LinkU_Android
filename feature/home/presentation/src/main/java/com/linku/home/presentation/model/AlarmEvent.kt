package com.linku.home.presentation.model

/** 알림을 눌렀을 때 알림함 화면이 한 번만 처리하는 이동 이벤트입니다. */
internal sealed interface AlarmEvent {

    /**
     * 링크 상세로 이동합니다.
     *
     * @property targetId 사용자 링크 ID
     */
    data class NavigateToLinkDetail(val targetId: Long) : AlarmEvent

    /**
     * 큐레이션 상세로 이동합니다.
     *
     * @property targetId 큐레이션 ID
     */
    data class NavigateToCuration(val targetId: Long) : AlarmEvent

    /**
     * 공지 상세로 이동합니다.
     *
     * @property targetId 공지 ID. 공지 알림은 알림 ID와 같음
     */
    data class NavigateToNotice(val targetId: Long) : AlarmEvent
}

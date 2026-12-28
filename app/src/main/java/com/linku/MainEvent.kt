package com.linku

import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.domain.session.SessionEndReason
import com.linku.core.presentation.text.UiText

/** 앱의 틀이 한 번만 처리하는 전역 이벤트입니다. */
sealed interface MainEvent {

    /**
     * 로그인 세션이 끝나 로그인 화면으로 이동해야 합니다.
     *
     * @property reason 세션이 끝난 이유. 완료 안내를 정할 때 사용
     */
    data class SessionEnded(val reason: SessionEndReason) : MainEvent

    /** 푸시 알림을 허용할지 묻는 안내창을 띄웁니다. */
    data object ShowPushAlarmDialog : MainEvent

    /**
     * 토스트를 띄웁니다.
     *
     * @property message 표시할 문구
     */
    data class ShowToast(val message: UiText) : MainEvent

    /**
     * 외부 공유 본문을 링크 저장에 사용할 수 없습니다.
     *
     * @property error 사용할 수 없는 원인
     */
    data class ShowSharedUrlError(val error: SharedUrlError) : MainEvent

    /**
     * 푸시 알림이 가리키는 화면으로 이동합니다.
     *
     * @property type 알림 종류
     * @property targetId 이동할 대상의 ID
     */
    data class NavigateByNotification(val type: AlarmType, val targetId: Long) : MainEvent
}

/** 외부 앱이 전달한 공유 본문을 링크 저장에 사용할 수 없는 원인입니다. */
enum class SharedUrlError {
    /** 공유 본문에 지원하는 URL이 없습니다. */
    MISSING_URL,

    /** 공유 본문에 URL이 여러 개 있어 저장 대상을 하나로 정할 수 없습니다. */
    MULTIPLE_URLS,
}

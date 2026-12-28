package com.linku

import com.linku.core.domain.model.alarm.AlarmType

/**
 * 앱 전역에서 함께 보는 상태입니다.
 *
 * @property isAuthenticated 이번 실행에서 로그인을 확인했는지 여부. 저장된 로그인 정보가 있어도 자동 로그인이
 * 끝나기 전에는 `false`
 * @property nickname 화면에 보일 닉네임. 저장된 값도 서버 응답도 아직 없으면 `null`이며, 이 동안 화면은
 * 기본값 대신 스켈레톤을 보여 줌
 * @property pendingSharedUrl 외부 앱에서 공유받아 아직 저장 화면에 전달하지 않은 URL. 없으면 `null`
 * @property isShareIntentEntry 이번 앱 진입이 외부 공유로 시작됐는지 여부. `true`면 클립보드를 읽지 않음
 */
data class MainState(
    val isAuthenticated: Boolean = false,
    val nickname: String? = null,
    val pendingSharedUrl: String? = null,
    val isShareIntentEntry: Boolean = false,
)

/**
 * 로그인을 마칠 때까지 보류한 푸시 알림입니다.
 *
 * @property type 알림 종류
 * @property targetId 이동할 대상의 ID
 * @property alarmId 읽음으로 바꿀 알림 ID. 알 수 없으면 `null`
 */
data class PendingNotification(
    val type: AlarmType,
    val targetId: Long,
    val alarmId: Long?
)

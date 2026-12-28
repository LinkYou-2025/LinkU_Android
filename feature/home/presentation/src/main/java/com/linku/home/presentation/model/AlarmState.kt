package com.linku.home.presentation.model

/**
 * 알림함 화면이 표시하는 상태입니다. 알림 목록은 종류별 페이징 데이터로 따로 제공합니다.
 *
 * @property isPushAlarmEnabled 푸시 알림을 허용했는지 여부. `false`면 목록 대신 설정 안내를 표시
 * @property readAlarmIds 이 화면에서 누른 알림의 ID. 서버 목록을 다시 받기 전에도 읽음으로 표시하는 데 사용
 */
internal data class AlarmState(
    val isPushAlarmEnabled: Boolean = true,
    val readAlarmIds: Set<Long> = emptySet(),
)

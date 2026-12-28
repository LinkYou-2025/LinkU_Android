package com.linku.core.navigation.key

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

/** 홈 탭의 첫 화면 */
@Serializable
data object HomeKey : TabKey

/** 알림 목록 화면. 홈과 마이페이지에서 엶 */
@Serializable
data object AlarmListKey : NavKey

/** 알림 목록에서 여는 알림 설정 화면. 마이페이지에서 여는 [MyPageAlarmSettingKey]와 별개임 */
@Serializable
data object AlarmSettingKey : NavKey

/**
 * 공지 알림이 가리키는 공지 상세 화면
 *
 * @property targetId 보여 줄 공지 ID
 */
@Serializable
data class NoticeKey(val targetId: Long) : NavKey

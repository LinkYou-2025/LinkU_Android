package com.linku.navigation

import androidx.navigation3.runtime.NavKey
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.navigation.AppNavigator
import com.linku.core.navigation.key.LinkDetailKey
import com.linku.core.navigation.key.NoticeKey
import com.linku.core.navigation.key.currentMonthCurationKey

/**
 * 푸시 알림이 가리키는 화면을 홈 위에 엽니다. 갈 화면이 없는 알림이면 보던 화면을 유지합니다.
 *
 * @param type 알림 종류
 * @param targetId 알림 대상 ID
 */
internal fun AppNavigator.openNotificationTarget(type: AlarmType, targetId: Long) {
    notificationKeyOf(type, targetId)?.let(::openFromNotification)
}

/**
 * 알림의 종류와 대상을 화면의 키로 바꿉니다.
 *
 * @param type 알림 종류
 * @param targetId 알림 대상 ID
 * @return 열 화면. 갈 화면이 없는 알림이면 `null`
 */
internal fun notificationKeyOf(type: AlarmType, targetId: Long): NavKey? = when (type) {
    AlarmType.NOTICE -> NoticeKey(targetId)
    AlarmType.LINK -> LinkDetailKey(targetId)
    AlarmType.CURATION -> currentMonthCurationKey(targetId)
    AlarmType.FOLDER -> null // TODO: 폴더 알림이 열 화면이 아직 없음
    AlarmType.ALL -> null
}

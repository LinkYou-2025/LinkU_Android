package com.linku.core.data.mapper

import com.linku.core.domain.model.alarm.AlarmDetail
import com.linku.core.domain.model.alarm.AlarmList
import com.linku.core.domain.model.alarm.AlarmSetting
import com.linku.core.domain.model.alarm.AlarmSummary
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.data.api.dto.alarm.AlarmDetailDTO
import com.linku.core.data.api.dto.alarm.AlarmSettingDTO
import com.linku.core.data.api.dto.alarm.AlarmSummaryDTO
import com.linku.core.data.api.dto.alarm.AlarmsDTO

/**
 * 서버 계층의 알람 관련 데이터 전송 객체(DTO)를 도메인 모델로 변환하는 유틸리티 객체입니다.
 *
 * 이 매퍼는 DTO를 애플리케이션의 도메인 계층에서 사용할 수 있는 형식으로 매핑하는 역할을 수행합니다.
 */
object AlarmMapper {
    fun AlarmsDTO.toDomain(): AlarmList = AlarmList(
        alarms = alarmList.map { it.toDomain() },
        nextCursor = nextCursor,
        hasNext = hasNext
    )

    private fun AlarmSummaryDTO.toDomain(): AlarmSummary = AlarmSummary(
        id = alarmId,
        alarmType = AlarmType.from(alarmType),
        whenSubmitted = createAt.toRelativeTime(),
        message = message,
        targetId = targetId,
        isRead = isRead
    )

    fun AlarmSettingDTO.toDomain(): AlarmSetting = AlarmSetting(
        isAllEnabled = isAllEnabled,
        isLinkEnabled = isLinkEnabled,
        isFolderEnabled = isFolderEnabled,
        isCurationEnabled = isCurationEnabled,
        isNoticeEnabled = isNoticeEnabled
    )

    fun AlarmDetailDTO.toDomain(): AlarmDetail = AlarmDetail(
        title = title,
        content = content,
        noticeDate = createdAt.toDate()
    )

}

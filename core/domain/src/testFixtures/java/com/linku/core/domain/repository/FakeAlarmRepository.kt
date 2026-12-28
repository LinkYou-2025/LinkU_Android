package com.linku.core.domain.repository

import androidx.paging.PagingData
import com.linku.core.domain.model.alarm.AlarmDetail
import com.linku.core.domain.model.alarm.AlarmSetting
import com.linku.core.domain.model.alarm.AlarmSummary
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.domain.usecase.unused
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/** 요청을 기록하고 미리 정한 결과를 돌려주는 테스트용 [AlarmRepository]입니다. */
class FakeAlarmRepository : AlarmRepository {
    /** 읽음으로 바꾸도록 요청한 알림 ID 목록입니다. */
    val readRequests = mutableListOf<Long>()

    /** 목록을 요청한 알림 종류입니다. */
    val listRequests = mutableListOf<AlarmType>()

    /** 설정을 바꾸도록 요청한 알림 종류입니다. */
    val settingRequests = mutableListOf<AlarmType>()
    val registeredTokens = mutableListOf<String>()
    val deletedTokens = mutableListOf<String>()

    var fcmTokenResult: Result<String> = Result.success("fcm-token")
    var registerResult: Result<Unit> = Result.success(Unit)
    var setting = AlarmSetting()
    var unreadResult: Result<Boolean> = Result.success(false)
    var onReadAlarm: suspend (alarmId: Long) -> Result<Unit> = { Result.success(Unit) }

    override fun getAlarms(type: AlarmType): Flow<PagingData<AlarmSummary>> {
        listRequests += type
        return flowOf(PagingData.empty())
    }

    override suspend fun updateAlarmSetting(type: AlarmType): Result<AlarmSetting> {
        settingRequests += type
        return Result.success(setting)
    }

    override suspend fun getAlarmSetting(): Result<AlarmSetting> = Result.success(setting)
    override suspend fun getFCMTokenFromFCM(): Result<String> = fcmTokenResult

    override suspend fun registerFCMToken(token: String): Result<Unit> {
        registeredTokens += token
        return registerResult
    }

    override suspend fun getAlarmDetail(alarmId: Long): Result<AlarmDetail> = unused()

    override suspend fun readAlarm(alarmId: Long): Result<Unit> {
        readRequests += alarmId
        return onReadAlarm(alarmId)
    }

    override suspend fun getUnreadAlarmExists(): Result<Boolean> = unreadResult

    override suspend fun deleteFcmToken(token: String): Result<Unit> {
        deletedTokens += token
        return Result.success(Unit)
    }
}

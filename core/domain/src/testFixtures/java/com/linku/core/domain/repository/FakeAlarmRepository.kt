package com.linku.core.domain.repository

import androidx.paging.PagingData
import com.linku.core.domain.model.alarm.AlarmDetail
import com.linku.core.domain.model.alarm.AlarmSetting
import com.linku.core.domain.model.alarm.AlarmSummary
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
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

    var fcmTokenResult: AppResult<String, DataError.Network> = AppResult.Success("fcm-token")
    var registerResult: EmptyResult<DataError.Network> = AppResult.Success(Unit)
    var setting = AlarmSetting()
    var unreadResult: AppResult<Boolean, DataError.Network> = AppResult.Success(false)
    var onReadAlarm: suspend (alarmId: Long) -> EmptyResult<DataError.Network> = { AppResult.Success(Unit) }

    override fun getAlarms(type: AlarmType): Flow<PagingData<AlarmSummary>> {
        listRequests += type
        return flowOf(PagingData.empty())
    }

    override suspend fun updateAlarmSetting(type: AlarmType): AppResult<AlarmSetting, DataError.Network> {
        settingRequests += type
        return AppResult.Success(setting)
    }

    override suspend fun getAlarmSetting(): AppResult<AlarmSetting, DataError.Network> = AppResult.Success(setting)
    override suspend fun getFCMTokenFromFCM(): AppResult<String, DataError.Network> = fcmTokenResult

    override suspend fun registerFCMToken(token: String): EmptyResult<DataError.Network> {
        registeredTokens += token
        return registerResult
    }

    override suspend fun getAlarmDetail(alarmId: Long): AppResult<AlarmDetail, DataError.Network> = unused()

    override suspend fun readAlarm(alarmId: Long): EmptyResult<DataError.Network> {
        readRequests += alarmId
        return onReadAlarm(alarmId)
    }

    override suspend fun getUnreadAlarmExists(): AppResult<Boolean, DataError.Network> = unreadResult

    override suspend fun deleteFcmToken(token: String): EmptyResult<DataError.Network> {
        deletedTokens += token
        return AppResult.Success(Unit)
    }
}

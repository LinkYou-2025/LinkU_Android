package com.linku.core.domain.repository

import androidx.paging.PagingData
import com.linku.core.domain.model.alarm.AlarmDetail
import com.linku.core.domain.model.alarm.AlarmSetting
import com.linku.core.domain.model.alarm.AlarmSummary
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
import kotlinx.coroutines.flow.Flow

interface AlarmRepository {
    fun getAlarms(
        type: AlarmType
    ): Flow<PagingData<AlarmSummary>>

    suspend fun updateAlarmSetting(
        type: AlarmType
    ): AppResult<AlarmSetting, DataError.Network>

    suspend fun getAlarmSetting(): AppResult<AlarmSetting, DataError.Network>

    suspend fun getFCMTokenFromFCM(): AppResult<String, DataError.Network>

    suspend fun registerFCMToken(token: String): EmptyResult<DataError.Network>

    suspend fun getAlarmDetail(alarmId: Long): AppResult<AlarmDetail, DataError.Network>

    suspend fun readAlarm(alarmId: Long): EmptyResult<DataError.Network>

    suspend fun getUnreadAlarmExists(): AppResult<Boolean, DataError.Network>

    suspend fun deleteFcmToken(
        token: String
    ): EmptyResult<DataError.Network>

}
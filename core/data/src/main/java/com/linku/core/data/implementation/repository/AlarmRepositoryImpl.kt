package com.linku.core.data.implementation.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.google.firebase.messaging.FirebaseMessaging
import com.linku.core.data.network.requireResult
import com.linku.core.data.network.requireSuccess
import com.linku.core.data.network.safeApiCall
import com.linku.core.data.network.safeLocalCall
import com.linku.core.domain.model.alarm.AlarmDetail
import com.linku.core.domain.model.alarm.AlarmSetting
import com.linku.core.domain.model.alarm.AlarmSummary
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.domain.repository.AlarmRepository
import com.linku.core.domain.preference.NotificationPreference
import com.linku.core.data.api.alarm.AlarmApi
import com.linku.core.data.api.dto.alarm.AlarmSettingRequest
import com.linku.core.data.api.dto.alarm.FcmTokenRequest
import com.linku.core.data.mapper.AlarmMapper.toDomain
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
import com.linku.core.domain.result.onSuccess
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import timber.log.Timber


class AlarmRepositoryImpl @Inject constructor(
    private val alarmApi: AlarmApi,
    private val notificationPreference: NotificationPreference,
) : AlarmRepository {

    // 알람 타입에 따라 페이징 처리된 알람 목록을 반환
    override fun getAlarms(
        type: AlarmType
    ): Flow<PagingData<AlarmSummary>> {
        return Pager(
            config = PagingConfig(
                pageSize = 20,
                initialLoadSize = 20,
                enablePlaceholders = false
            ),
            pagingSourceFactory = {
                AlarmPagingSource(
                    alarmApi = alarmApi,
                    type = type
                )
            }
        ).flow
    }

    override suspend fun updateAlarmSetting(
        type: AlarmType
    ): AppResult<AlarmSetting, DataError.Network> =
        safeApiCall {
            alarmApi.updateAlarmSetting(AlarmSettingRequest(type.name)).requireResult().toDomain()
        }.onSuccess { saveMasterSetting(it) }

    override suspend fun getAlarmSetting(): AppResult<AlarmSetting, DataError.Network> =
        safeApiCall { alarmApi.getAlarmSetting().requireResult().toDomain() }
            .onSuccess { saveMasterSetting(it) }

    override suspend fun getFCMTokenFromFCM(): AppResult<String, DataError.Network> =
        // 공식문서 보고 구현했습니당
        safeApiCall { FirebaseMessaging.getInstance().token.await() }

    override suspend fun registerFCMToken(token: String): EmptyResult<DataError.Network> =
        safeApiCall { alarmApi.registerFcmToken(FcmTokenRequest(token)).requireSuccess() }
            .onSuccess {
                // 서버 등록이 끝났으므로 등록 여부를 기기에 보관하지 못해도 성공으로 둠
                safeLocalCall { notificationPreference.setFcmTokenRegistered(true) }
                Timber.tag("FCM").d("fcm 토큰 서버 전송 완료")
            }

    override suspend fun getAlarmDetail(alarmId: Long): AppResult<AlarmDetail, DataError.Network> =
        safeApiCall { alarmApi.getAlarmDetail(alarmId).requireResult().toDomain() }

    override suspend fun readAlarm(alarmId: Long): EmptyResult<DataError.Network> =
        safeApiCall { alarmApi.readAlarm(alarmId).requireSuccess() }

    override suspend fun getUnreadAlarmExists(): AppResult<Boolean, DataError.Network> =
        safeApiCall { alarmApi.getUnreadAlarmExists().requireResult().hasUnread }

    override suspend fun deleteFcmToken(token: String): EmptyResult<DataError.Network> =
        safeApiCall { alarmApi.deleteFcmToken(FcmTokenRequest(token)).requireSuccess() }
            .onSuccess {
                // 서버에서 이미 지웠으므로 기기의 알림 상태를 바꾸지 못해도 성공으로 둠
                safeLocalCall {
                    notificationPreference.setFcmTokenRegistered(false)
                    notificationPreference.setPushPermissionRequested(false)
                    notificationPreference.setMasterNotificationEnabled(false)
                }
                Timber.tag("FCM").d("fcm 토큰 삭제 완료")
            }

    /** 전체 알림 설정을 기기에 보관합니다. 기준은 서버의 값이므로 보관하지 못해도 결과를 버립니다. */
    private suspend fun saveMasterSetting(setting: AlarmSetting) {
        safeLocalCall { notificationPreference.setMasterNotificationEnabled(setting.isAllEnabled) }
        Timber.tag("FCM").d("푸시 활성화 여부 ${setting.isAllEnabled}")
    }

}

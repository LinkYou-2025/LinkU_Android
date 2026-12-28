package com.linku.core.data.api.alarm

import com.linku.core.domain.model.alarm.AlarmDetail
import com.linku.core.data.api.dto.BaseResponse
import com.linku.core.data.api.dto.alarm.AlarmDetailDTO
import com.linku.core.data.api.dto.alarm.AlarmSettingDTO
import com.linku.core.data.api.dto.alarm.AlarmSettingRequest
import com.linku.core.data.api.dto.alarm.AlarmsDTO
import com.linku.core.data.api.dto.alarm.FcmTokenRequest
import com.linku.core.data.api.dto.alarm.UnreadAlarmExistDTO
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface AlarmApi {

    @GET("alarm/list")
    suspend fun getAlarms(
        @Query("alarmType") alarmType: String = "ALL",
        @Query("cursor") cursor: Long? = null,
        @Query("size") size: Int
    ): BaseResponse<AlarmsDTO>


    @PATCH("alarm/settings")
    suspend fun updateAlarmSetting(
        @Body body: AlarmSettingRequest
    ): BaseResponse<AlarmSettingDTO>

    @GET("alarm/settings")
    suspend fun getAlarmSetting(): BaseResponse<AlarmSettingDTO>

    @POST("alarm/fcmtoken")
    suspend fun registerFcmToken(
        @Body body: FcmTokenRequest
    ): BaseResponse<Map<String, Any?>?>

    @GET("alarm/detail/{alarmId}")
    suspend fun getAlarmDetail(
        @Path("alarmId") alarmId: Long
    ): BaseResponse<AlarmDetailDTO>

    @PATCH("alarm/{alarmId}/read")
    suspend fun readAlarm(
        @Path("alarmId") alarmId: Long,
    ): BaseResponse<Map<String, Any?>?>

    @GET("alarm/unread")
    suspend fun getUnreadAlarmExists(): BaseResponse<UnreadAlarmExistDTO>

    @HTTP(method = "DELETE", path = "alarm/fcmtoken", hasBody = true)
    suspend fun deleteFcmToken(
        @Body body: FcmTokenRequest
    ): BaseResponse<Map<String, Any?>?>


}
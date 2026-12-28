package com.linku.core.data.implementation.repository

import com.linku.core.data.api.alarm.AlarmApi
import com.linku.core.data.api.dto.BaseResponse
import com.linku.core.data.api.dto.alarm.AlarmSettingDTO
import com.linku.core.data.api.dto.alarm.AlarmSettingRequest
import com.linku.core.data.api.dto.alarm.FcmTokenRequest
import com.linku.core.domain.model.alarm.AlarmSetting
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.domain.preference.FakeNotificationPreference
import com.linku.core.domain.preference.NotificationPreference
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.testing.unsupported
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/** [AlarmRepositoryImpl]이 서버의 결과를 기준으로 삼고, 기기 보관의 실패로 요청을 실패시키지 않는지 검증합니다. */
class AlarmRepositoryImplTest {

    @Test
    fun `알림 설정을 바꾸면 전체 알림 여부를 기기에 보관한다`() = runTest {
        val preference = FakeNotificationPreference()

        val result = repository(preference).updateAlarmSetting(AlarmType.entries.first())

        assertEquals(AppResult.Success(SETTING), result)
        assertFalse(preference.masterNotificationEnabled.value)
    }

    @Test
    fun `알림 설정을 기기에 보관하지 못해도 서버의 설정을 돌려준다`() = runTest {
        val repository = repository(FailingNotificationPreference)

        assertEquals(AppResult.Success(SETTING), repository.updateAlarmSetting(AlarmType.entries.first()))
        assertEquals(AppResult.Success(SETTING), repository.getAlarmSetting())
    }

    @Test
    fun `토큰의 등록과 삭제를 기기에 보관하지 못해도 성공으로 둔다`() = runTest {
        val repository = repository(FailingNotificationPreference)

        assertEquals(AppResult.Success(Unit), repository.registerFCMToken("token"))
        assertEquals(AppResult.Success(Unit), repository.deleteFcmToken("token"))
    }

    @Test
    fun `토큰을 등록하지 못하면 등록했다고 보관하지 않는다`() = runTest {
        val preference = FakeNotificationPreference()
        val repository = AlarmRepositoryImpl(FakeAlarmApi { throw IOException("offline") }, preference)

        assertEquals(AppResult.Failure(DataError.Network.NO_INTERNET), repository.registerFCMToken("token"))
        assertFalse(preference.fcmTokenRegistered)
        assertTrue(preference.masterNotificationEnabled.value)
    }

    private fun repository(preference: NotificationPreference) = AlarmRepositoryImpl(FakeAlarmApi(), preference)

    /**
     * 정한 알림 설정을 돌려주는 [AlarmApi]입니다.
     *
     * @param beforeResponse 응답하기 전에 실행할 동작. 요청 실패를 재현할 때 예외를 던짐
     */
    private class FakeAlarmApi(private val beforeResponse: () -> Unit = {}) : AlarmApi by unsupported() {
        override suspend fun updateAlarmSetting(body: AlarmSettingRequest) = respond(SETTING_DTO)
        override suspend fun getAlarmSetting() = respond(SETTING_DTO)
        override suspend fun registerFcmToken(body: FcmTokenRequest) = respond<Map<String, Any?>?>(null)
        override suspend fun deleteFcmToken(body: FcmTokenRequest) = respond<Map<String, Any?>?>(null)

        private fun <T> respond(result: T): BaseResponse<T> {
            beforeResponse()
            return BaseResponse(isSuccess = true, code = "COMMON200", message = "OK", result = result)
        }
    }

    /** 값을 저장할 때마다 실패하는 [NotificationPreference]입니다. */
    private object FailingNotificationPreference : NotificationPreference by unsupported() {
        override suspend fun setMasterNotificationEnabled(enabled: Boolean) = throw IOException("disk")
        override suspend fun setFcmTokenRegistered(registered: Boolean) = throw IOException("disk")
        override suspend fun setPushPermissionRequested(requested: Boolean) = throw IOException("disk")
    }

    private companion object {
        /** 전체 알림을 끈 서버의 설정입니다. 기기의 기본값과 달라 보관 여부를 확인할 수 있습니다. */
        val SETTING_DTO = AlarmSettingDTO(
            isAllEnabled = false,
            isLinkEnabled = true,
            isFolderEnabled = false,
            isCurationEnabled = false,
            isNoticeEnabled = false,
        )
        val SETTING = AlarmSetting(isAllEnabled = false, isLinkEnabled = true)
    }
}

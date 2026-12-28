package com.linku.mypage.presentation

import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ApplicationInfo
import androidx.paging.PagingData
import com.linku.core.domain.model.alarm.AlarmDetail
import com.linku.core.domain.model.alarm.AlarmSetting
import com.linku.core.domain.model.alarm.AlarmSummary
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.domain.preference.NotificationPreference
import com.linku.core.domain.repository.AlarmRepository
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.result.EmptyResult
import com.linku.core.domain.usecase.FirstPushAlarmAllowedUseCase
import com.linku.core.domain.usecase.unused
import com.linku.core.presentation.text.toUiText
import com.linku.mypage.presentation.action.ToggleAll
import com.linku.mypage.presentation.action.ToggleFolder
import com.linku.mypage.presentation.action.ToggleLink
import com.linku.mypage.presentation.system.PermissionChecker
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** [SharedNotificationViewModel]이 알림 설정을 순서대로 저장하고 실패하면 되돌리는지 검증합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class SharedNotificationViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var repository: GatedAlarmRepository

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = GatedAlarmRepository()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `연달아 바꾸면 앞선 요청이 끝난 뒤 다음 요청을 보낸다`() = runTest(testDispatcher) {
        val viewModel = loadedViewModel()

        viewModel.onAction(ToggleLink(enabled = false))
        viewModel.onAction(ToggleFolder(enabled = false))
        runCurrent()

        // 첫 요청이 끝나지 않았으므로 폴더 알림은 화면에도 반영하지 않음
        assertEquals(listOf(AlarmType.LINK), repository.requestedTypes)
        assertEquals(ALL_ENABLED.copy(isLinkEnabled = false), viewModel.state.value.alarmToggleUiState)

        repository.updates[0].complete(AppResult.Success(ALL_ENABLED.copy(isLinkEnabled = false)))
        runCurrent()
        assertEquals(listOf(AlarmType.LINK, AlarmType.FOLDER), repository.requestedTypes)

        val finalSetting = ALL_ENABLED.copy(isLinkEnabled = false, isFolderEnabled = false)
        assertEquals(finalSetting, viewModel.state.value.alarmToggleUiState)

        repository.updates[1].complete(AppResult.Success(finalSetting))
        runCurrent()
        assertEquals(finalSetting, viewModel.state.value.alarmToggleUiState)
    }

    @Test
    fun `저장에 실패하면 이전 값으로 되돌리고 알린다`() = runTest(testDispatcher) {
        val viewModel = loadedViewModel()
        val events = collectEvents(viewModel)
        val error = DataError.Network.TIMEOUT

        viewModel.onAction(ToggleLink(enabled = false))
        runCurrent()
        repository.updates.single().complete(AppResult.Failure(error))
        runCurrent()

        assertEquals(ALL_ENABLED, viewModel.state.value.alarmToggleUiState)
        assertEquals(listOf(NotificationEvent.ShowToast(error.toUiText())), events)
    }

    @Test
    fun `앞선 요청이 실패해도 다음 요청을 이어서 처리한다`() = runTest(testDispatcher) {
        val viewModel = loadedViewModel()

        viewModel.onAction(ToggleLink(enabled = false))
        viewModel.onAction(ToggleFolder(enabled = false))
        runCurrent()
        repository.updates[0].complete(AppResult.Failure(DataError.Network.TIMEOUT))
        runCurrent()

        // 되돌린 값을 기준으로 다음 변경을 반영함
        assertEquals(listOf(AlarmType.LINK, AlarmType.FOLDER), repository.requestedTypes)
        assertEquals(ALL_ENABLED.copy(isFolderEnabled = false), viewModel.state.value.alarmToggleUiState)
    }

    @Test
    fun `푸시 토큰이 없으면 전체 알림을 켜지 않고 동의 다이얼로그를 띄운다`() = runTest(testDispatcher) {
        repository.setting = AlarmSetting()
        val viewModel = loadedViewModel()
        val events = collectEvents(viewModel)

        viewModel.onAction(ToggleAll(enabled = true))
        runCurrent()

        assertTrue(repository.requestedTypes.isEmpty())
        assertEquals(AlarmSetting(), viewModel.state.value.alarmToggleUiState)
        assertEquals(listOf(NotificationEvent.ShowPushAlarmDialog), events)
    }

    /** 서버의 알림 설정을 불러온 ViewModel을 만듭니다. */
    private fun TestScope.loadedViewModel(): SharedNotificationViewModel {
        val viewModel = SharedNotificationViewModel(
            alarmRepository = repository,
            checker = PermissionChecker(FakeContext()),
            notificationPreference = UnregisteredNotificationPreference,
            firstPushAlarmAllowedUseCase = FirstPushAlarmAllowedUseCase(repository),
        )
        runCurrent()
        assertEquals(repository.setting, viewModel.state.value.alarmToggleUiState)
        return viewModel
    }

    /** 테스트가 끝날 때까지 받은 이벤트를 순서대로 모읍니다. */
    private fun TestScope.collectEvents(viewModel: SharedNotificationViewModel): List<NotificationEvent> {
        val events = mutableListOf<NotificationEvent>()
        backgroundScope.launch { viewModel.events.collect { events += it } }
        return events
    }

    /** 설정 저장의 응답 시점을 테스트가 정하는 [AlarmRepository]입니다. */
    private class GatedAlarmRepository : AlarmRepository {
        var setting = ALL_ENABLED
        val requestedTypes = mutableListOf<AlarmType>()

        /** 받은 순서대로 쌓인 저장 요청. 완료하면 응답이 돌아감 */
        val updates = mutableListOf<CompletableDeferred<AppResult<AlarmSetting, DataError.Network>>>()

        override suspend fun getAlarmSetting(): AppResult<AlarmSetting, DataError.Network> = AppResult.Success(setting)

        override suspend fun updateAlarmSetting(type: AlarmType): AppResult<AlarmSetting, DataError.Network> {
            requestedTypes += type
            return CompletableDeferred<AppResult<AlarmSetting, DataError.Network>>().also { updates += it }.await()
        }

        override fun getAlarms(type: AlarmType): Flow<PagingData<AlarmSummary>> = unused()
        override suspend fun getFCMTokenFromFCM(): AppResult<String, DataError.Network> = unused()
        override suspend fun registerFCMToken(token: String): EmptyResult<DataError.Network> = unused()
        override suspend fun getAlarmDetail(alarmId: Long): AppResult<AlarmDetail, DataError.Network> = unused()
        override suspend fun readAlarm(alarmId: Long): EmptyResult<DataError.Network> = unused()
        override suspend fun getUnreadAlarmExists(): AppResult<Boolean, DataError.Network> = unused()
        override suspend fun deleteFcmToken(token: String): EmptyResult<DataError.Network> = unused()
    }

    /** FCM 토큰을 아직 등록하지 않은 사용자의 [NotificationPreference]입니다. */
    private object UnregisteredNotificationPreference : NotificationPreference {
        override val masterNotificationEnabled: Flow<Boolean> = flowOf(false)
        override suspend fun isFcmTokenRegistered(): Boolean = false

        override suspend fun isMasterNotificationEnabled(): Boolean = unused()
        override suspend fun setMasterNotificationEnabled(enabled: Boolean) = unused()
        override suspend fun setFcmTokenRegistered(registered: Boolean) = unused()
        override suspend fun isSystemPermissionRequested(): Boolean = unused()
        override suspend fun setSystemPermissionRequested(requested: Boolean) = unused()
        override suspend fun isPushPermissionRequested(): Boolean = unused()
        override suspend fun setPushPermissionRequested(requested: Boolean) = unused()
    }

    /** 기기 알림 허용 여부를 조회할 때 필요한 값만 돌려주는 Context입니다. */
    private class FakeContext : ContextWrapper(null) {
        override fun getApplicationContext(): Context = this
        override fun getApplicationInfo(): ApplicationInfo = ApplicationInfo()
        override fun getPackageName(): String = "com.linku.test"
    }

    private companion object {
        val ALL_ENABLED = AlarmSetting(
            isAllEnabled = true,
            isLinkEnabled = true,
            isFolderEnabled = true,
            isCurationEnabled = true,
            isNoticeEnabled = true,
        )
    }
}

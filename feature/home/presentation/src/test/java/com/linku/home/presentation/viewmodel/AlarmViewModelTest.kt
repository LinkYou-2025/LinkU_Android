package com.linku.home.presentation.viewmodel

import com.linku.core.domain.model.alarm.AlarmSummary
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.domain.preference.FakeNotificationPreference
import com.linku.core.domain.repository.FakeAlarmRepository
import com.linku.core.domain.result.AppResult
import com.linku.core.domain.result.DataError
import com.linku.core.domain.testing.MainDispatcherRule
import com.linku.core.domain.testing.collectValues
import com.linku.home.presentation.model.AlarmAction
import com.linku.home.presentation.model.AlarmEvent
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/** [AlarmViewModel]의 읽음 표시와 알림 종류별 이동, 목록 새로고침을 확인합니다. */
@OptIn(ExperimentalCoroutinesApi::class)
class AlarmViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val alarmRepository = FakeAlarmRepository()
    private val notificationPreference = FakeNotificationPreference()

    private fun TestScope.createViewModel() =
        AlarmViewModel(alarmRepository, notificationPreference).also { runCurrent() }

    // ===== 읽음 표시 =====

    @Test
    fun `알림을 누르면 응답을 기다리지 않고 읽음으로 표시하고 이동한다`() = runTest {
        alarmRepository.onReadAlarm = { awaitCancellation() }
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        viewModel.onAction(AlarmAction.OnAlarmClick(alarm(id = 1L, targetId = 10L)))
        runCurrent()

        assertEquals(setOf(1L), viewModel.state.value.readAlarmIds)
        assertEquals(listOf(1L), alarmRepository.readRequests)
        assertEquals(listOf<AlarmEvent>(AlarmEvent.NavigateToLinkDetail(10L)), events)
    }

    @Test
    fun `읽음으로 바꾸지 못하면 그 알림의 표시만 되돌린다`() = runTest {
        alarmRepository.onReadAlarm = { alarmId ->
            if (alarmId == 1L) AppResult.Failure(DataError.Network.NO_INTERNET) else AppResult.Success(Unit)
        }
        val viewModel = createViewModel()

        viewModel.onAction(AlarmAction.OnAlarmClick(alarm(id = 1L)))
        viewModel.onAction(AlarmAction.OnAlarmClick(alarm(id = 2L)))
        assertEquals(setOf(1L, 2L), viewModel.state.value.readAlarmIds)
        runCurrent()

        assertEquals(setOf(2L), viewModel.state.value.readAlarmIds)
    }

    // ===== 이동 =====

    @Test
    fun `알림 종류에 맞는 화면으로 이동하고 이동할 곳이 없으면 읽음 처리만 한다`() = runTest {
        val viewModel = createViewModel()
        val events = collectValues(viewModel.events)

        AlarmType.entries.forEachIndexed { index, type ->
            viewModel.onAction(AlarmAction.OnAlarmClick(alarm(index.toLong(), type, targetId = 10L)))
        }
        runCurrent()

        assertEquals(
            listOf(
                AlarmEvent.NavigateToLinkDetail(10L),
                AlarmEvent.NavigateToCuration(10L),
                AlarmEvent.NavigateToNotice(10L),
            ),
            events,
        )
        assertEquals(AlarmType.entries.size, alarmRepository.readRequests.size)
    }

    // ===== 목록과 설정 =====

    @Test
    fun `새로고침하면 읽음 표시를 비우고 보고 있는 종류를 다시 조회한다`() = runTest {
        val viewModel = createViewModel()
        backgroundScope.launch { viewModel.getAlarms(AlarmType.LINK).collect {} }
        runCurrent()
        viewModel.onAction(AlarmAction.OnAlarmClick(alarm(id = 1L)))
        runCurrent()

        viewModel.onAction(AlarmAction.OnRefresh)
        runCurrent()

        assertTrue(viewModel.state.value.readAlarmIds.isEmpty())
        assertEquals(listOf(AlarmType.LINK, AlarmType.LINK), alarmRepository.listRequests)
    }

    @Test
    fun `설정에서 바꾼 푸시 알림 허용 여부를 바로 반영한다`() = runTest {
        val viewModel = createViewModel()
        assertTrue(viewModel.state.value.isPushAlarmEnabled)

        notificationPreference.setMasterNotificationEnabled(false)
        runCurrent()

        assertFalse(viewModel.state.value.isPushAlarmEnabled)
    }

    private fun alarm(id: Long, type: AlarmType = AlarmType.LINK, targetId: Long = 0L) = AlarmSummary(
        id = id,
        alarmType = type,
        whenSubmitted = "방금",
        message = "알림 $id",
        targetId = targetId,
        isRead = false,
    )
}

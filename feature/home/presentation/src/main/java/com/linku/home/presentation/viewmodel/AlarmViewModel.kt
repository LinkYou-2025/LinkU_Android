package com.linku.home.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.linku.core.domain.model.alarm.AlarmSummary
import com.linku.core.domain.model.alarm.AlarmType
import com.linku.core.domain.preference.NotificationPreference
import com.linku.core.domain.repository.AlarmRepository
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.home.presentation.model.AlarmAction
import com.linku.home.presentation.model.AlarmEvent
import com.linku.home.presentation.model.AlarmState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import timber.log.Timber

/**
 * 알림함의 목록과 읽음 표시, 알림을 눌렀을 때의 이동을 관리하는 ViewModel입니다.
 *
 * @param alarmRepository 알림 목록을 조회하고 읽음으로 바꿈
 * @param notificationPreference 푸시 알림 허용 여부를 제공
 */
@HiltViewModel
internal class AlarmViewModel @Inject constructor(
    private val alarmRepository: AlarmRepository,
    private val notificationPreference: NotificationPreference,
) : BaseViewModel<AlarmState, AlarmAction, AlarmEvent>(AlarmState()) {

    // flatMapLatest를 통해 각 알람 타입의 Pager를 다시 생성하기 위한 트리거
    private val refreshTrigger = MutableStateFlow(0)

    /**
     * [AlarmType]별 페이징된 알람 Flow를 관리합니다.
     *
     * [refreshTrigger]가 변경될 때마다 새로운 Pager를 생성해 최신 데이터를 조회합니다. 생성된 PagingData는
     * [viewModelScope]에서 캐싱하여 화면 회전 등 구성 변경 시에도 데이터를 재사용합니다.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private val alarmFlows = AlarmType.entries.associateWith { type ->
        refreshTrigger
            .flatMapLatest {
                alarmRepository.getAlarms(type)
            }
            .cachedIn(viewModelScope)
    }

    init {
        // 설정 화면에서 허용 여부를 바꾸고 돌아와도 바로 반영
        viewModelScope.launch {
            notificationPreference.masterNotificationEnabled.collect { isEnabled ->
                updateState { copy(isPushAlarmEnabled = isEnabled) }
            }
        }
    }

    /**
     * 종류에 해당하는 알림 목록을 제공합니다.
     *
     * @param type 조회할 알림 종류
     * @return 페이지 단위로 불러오는 알림 목록
     */
    fun getAlarms(type: AlarmType): Flow<PagingData<AlarmSummary>> = alarmFlows.getValue(type)

    override fun onAction(action: AlarmAction) {
        when (action) {
            AlarmAction.OnEnter -> refreshPaging()
            AlarmAction.OnRefresh -> {
                // 서버의 읽음 상태를 새로 받으므로 화면에서 먼저 표시한 읽음은 비움
                updateState { copy(readAlarmIds = emptySet()) }
                refreshPaging()
            }

            is AlarmAction.OnAlarmClick -> onAlarmClicked(action.alarm)
        }
    }

    /** 모든 종류의 목록을 처음부터 다시 조회합니다. */
    private fun refreshPaging() {
        refreshTrigger.update { it + 1 }
    }

    /**
     * 알림을 읽음으로 바꾸고 종류에 맞는 화면으로 이동합니다.
     *
     * @param alarm 누른 알림
     */
    private fun onAlarmClicked(alarm: AlarmSummary) {
        // 서버 응답을 기다리지 않고 즉시 읽음으로 표시
        updateState { copy(readAlarmIds = readAlarmIds + alarm.id) }

        viewModelScope.launch {
            alarmRepository.readAlarm(alarm.id)
                .onFailure {
                    // 서버에는 읽지 않은 상태로 남아 있으므로 표시를 되돌림
                    updateState { copy(readAlarmIds = readAlarmIds - alarm.id) }
                    Timber.tag("AlarmList").e(it, "알람 읽음 처리 실패")
                }
        }

        // 읽음 처리의 응답을 기다리지 않고 바로 이동
        when (alarm.alarmType) {
            AlarmType.LINK -> sendEvent(AlarmEvent.NavigateToLinkDetail(alarm.targetId))
            AlarmType.CURATION -> sendEvent(AlarmEvent.NavigateToCuration(alarm.targetId))
            AlarmType.NOTICE -> sendEvent(AlarmEvent.NavigateToNotice(alarm.targetId))
            // 읽음 처리만 하고 이동하지 않음
            AlarmType.FOLDER, AlarmType.ALL -> Unit
        }
    }
}

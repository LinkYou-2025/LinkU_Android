package com.linku.mypage.presentation

import androidx.lifecycle.viewModelScope
import com.linku.core.domain.error.AppError
import com.linku.core.domain.model.alarm.AlarmSetting
import com.linku.core.domain.repository.AlarmRepository
import com.linku.mypage.presentation.system.PermissionChecker
import com.linku.core.domain.usecase.FirstPushAlarmAllowedUseCase
import com.linku.core.domain.preference.NotificationPreference
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.mypage.presentation.action.ConfirmFirstPushPermission
import com.linku.mypage.presentation.action.LinkuNotificationAction
import com.linku.mypage.presentation.action.NotificationAction
import com.linku.mypage.presentation.action.RefreshSystemAlarm
import com.linku.mypage.presentation.action.ToggleAll
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 기기의 알림 허용 여부와 서버의 알림 수신 설정을 조회하고 바꾸는 ViewModel입니다.
 *
 * @param alarmRepository 알림 수신 설정을 조회하고 저장
 * @param checker 기기의 알림 허용 여부를 확인
 * @param notificationPreference FCM 토큰 등록 여부를 보관
 * @param firstPushAlarmAllowedUseCase 푸시 알림을 처음 허용할 때 FCM 토큰을 등록
 */
@HiltViewModel
internal class SharedNotificationViewModel @Inject constructor(
    private val alarmRepository: AlarmRepository,
    private val checker: PermissionChecker,
    private val notificationPreference: NotificationPreference,
    private val firstPushAlarmAllowedUseCase: FirstPushAlarmAllowedUseCase
) : BaseViewModel<NotificationState, NotificationAction, NotificationEvent>(NotificationState()) {

    // 사용자 입력을 들어온 순서대로 하나씩 처리하는 큐
    // ViewModel 내부에서만 consumeAsFlow로 처리되는 내부 전용 구조
    private val actionChannel = Channel<NotificationAction>(Channel.BUFFERED)

    init {
        loadAlarmSetting()
        processActions()
    }

    /**
     * UI에서 발생한 액션을 Channel에 전달하는 진입 함수.
     *
     * 연타한 요청이 겹치면 화면과 서버의 값이 어긋날 수 있어 큐에 넣기만 한다.
     * 실제 처리는 [processActions] → [handleAction] 흐름으로 이어진다.
     */
    override fun onAction(action: NotificationAction) {
        actionChannel.trySend(action)
    }

    private fun processActions() {
        viewModelScope.launch {
            actionChannel.consumeAsFlow()
                .collect { handleAction(it) }
        }
    }

    private suspend fun handleAction(
        action: NotificationAction
    ) = when (action) {
        is RefreshSystemAlarm -> refreshSystemAlarm()

        is LinkuNotificationAction ->
            handleLinkuNotificationAction(action)

        is ConfirmFirstPushPermission ->
            handleConfirmFirstPushPermission()
    }

    private fun refreshSystemAlarm() {
        updateState {
            copy(
                isSystemAlarmAllowed =
                    checker.isNotificationEnabled()
            )
        }
    }

    private suspend fun handleLinkuNotificationAction(
        action: LinkuNotificationAction
    ) {
        // 전체 알람을 off → on으로 켜는 경우에 fcm 토큰이 등록되었는지 여부 체크
        if (action is ToggleAll && action.enabled) {
            if (!notificationPreference.isFcmTokenRegistered()) {
                sendEvent(NotificationEvent.ShowPushAlarmDialog)
                return
            }
        }

        optimisticUpdate(action)
    }

    // 푸시 알림 최초 수신 동의를 처리
    // 성공 시 FCM 토큰을 등록 완료 상태로 저장하고 알림 설정을 갱신
    // 실패 시 에러 메시지를 토스트로 노출
    private suspend fun handleConfirmFirstPushPermission() {
        firstPushAlarmAllowedUseCase().fold(
            onSuccess = {
                loadAlarmSetting()
                sendEvent(
                    NotificationEvent.ShowToast("푸시 알림이 설정되었어요.")
                )

            },
            onFailure = { throwable ->
                sendEvent(
                    NotificationEvent.ShowToast(
                        (throwable as? AppError)?.displayMessage
                            ?: "푸시 알림 설정에 실패했어요. 잠시 후에 다시 시도해주세요."
                    )
                )
            }
        )
    }

    private suspend fun optimisticUpdate(
        action: LinkuNotificationAction
    ) {
        // 실패 시 롤백할 값 저장
        val previous = state.value

        // 낙관적 업데이트 수행
        updateState {
            val updated = action.reduce(alarmToggleUiState)

            copy(
                // updated로 모든 서브알람이 꺼진다면 전체알람도 꺼지게 한다.
                alarmToggleUiState = if (updated.areAllSubDisabled()) {
                    updated.copy(isAllEnabled = false)
                } else {
                    updated
                }
            )
        }

        // 서버 응답 최종반영
        alarmRepository.updateAlarmSetting(action.alarmType).fold(
            onSuccess = { setting ->
                updateState {
                    copy(alarmToggleUiState = setting)
                }
            },
            onFailure = { throwable ->
                updateState {
                    copy(
                        alarmToggleUiState = previous.alarmToggleUiState
                    )
                }

                val message = (throwable as AppError).displayMessage
                sendEvent(NotificationEvent.ShowToast(message))
            }
        )
    }

    // 화면 진입 시 초기 알람 설정 상태를 load
    private fun loadAlarmSetting() {
        viewModelScope.launch {
            updateState {
                copy(
                    isLoading = true,
                    isSystemAlarmAllowed = checker.isNotificationEnabled()
                )
            }

            alarmRepository.getAlarmSetting()
                .fold(
                    onSuccess = { setting ->
                        updateState { copy(isLoading = false, alarmToggleUiState = setting) }
                    },
                    onFailure = { throwable ->
                        updateState { copy(isLoading = false) }

                        // 토스트 메세지 발행
                        val message = (throwable as AppError).displayMessage
                        sendEvent(NotificationEvent.ShowToast(message))
                    }
                )
        }
    }

}

/** 알림 설정 화면에서 한 번만 처리할 이벤트입니다. */
internal sealed interface NotificationEvent {
    /** 처리 결과를 토스트로 알림 */
    data class ShowToast(val message: String) : NotificationEvent

    /** FCM 토큰이 등록되지 않아 푸시 알림 수신 동의 다이얼로그를 표시 */
    data object ShowPushAlarmDialog : NotificationEvent
}

/**
 * 알림 설정 화면의 상태
 *
 * @property isLoading 알림 수신 설정 조회 중 여부
 * @property isSystemAlarmAllowed 기기 설정에서 앱 알림을 허용했는지 여부
 * @property alarmToggleUiState 서버에 저장된 종류별 알림 수신 설정
 */
internal data class NotificationState(
    val isLoading: Boolean = false,
    val isSystemAlarmAllowed: Boolean = false,
    val alarmToggleUiState: AlarmSetting = AlarmSetting(),
)

package com.linku.mypage.presentation

import androidx.lifecycle.viewModelScope
import com.linku.core.domain.repository.UserRepository
import com.linku.core.domain.result.onFailure
import com.linku.core.domain.result.onSuccess
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.core.presentation.text.UiText
import com.linku.mypage.presentation.action.MarketingAgreeAction
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.consumeAsFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 마케팅 수신 동의 상태를 조회하고 바꾸는 ViewModel입니다.
 *
 * @param userRepository 마케팅 수신 동의 상태를 조회하고 저장
 */
@HiltViewModel
internal class SharedMarketingAgreeViewModel @Inject constructor(
    private val userRepository: UserRepository,
) : BaseViewModel<MarketingAgreeState, MarketingAgreeAction, MarketingAgreeEvent>(MarketingAgreeState()) {

    // 사용자 입력을 들어온 순서대로 하나씩 처리하는 큐
    private val actionChannel = Channel<MarketingAgreeAction>(Channel.BUFFERED)

    init {
        processActions()
    }

    override fun onAction(action: MarketingAgreeAction) {
        if (action is MarketingAgreeAction.InitialLoad) {
            // 마이페이지 첫 화면으로 돌아올 때마다 요청하므로 이미 불러왔거나 불러오는 중이면 무시
            if (state.value.isLoaded || state.value.isLoading) return

            // 큐에서 처리되기 전에 들어온 중복 요청도 걸러지도록 미리 표시
            updateState { copy(isLoading = true) }
        }

        // 연타한 요청이 겹치면 화면과 서버의 값이 어긋날 수 있어 큐에 넣기만 함
        actionChannel.trySend(action)
    }

    private fun processActions() {
        viewModelScope.launch {
            actionChannel.consumeAsFlow()
                .collect { handleAction(it) }
        }
    }

    private suspend fun handleAction(action: MarketingAgreeAction) = when (action) {
        is MarketingAgreeAction.InitialLoad -> loadMarketingStatus()
        is MarketingAgreeAction.ToggleMarketingAgree -> toggleMarketingAgree()
    }

    private suspend fun loadMarketingStatus() {
        updateState { copy(isLoading = true) }

        userRepository.checkMarketingTermsAgreed()
            .onSuccess { isAgreed ->
                updateState {
                    copy(isLoading = false, isLoaded = true, isAgreed = isAgreed)
                }
            }
            .onFailure {
                updateState { copy(isLoading = false, isLoaded = false) }
                sendEvent(
                    MarketingAgreeEvent.LoadFailed(UiText.StringResource(R.string.mypage_marketing_load_failed))
                )
            }
    }

    private suspend fun toggleMarketingAgree() {
        if (!state.value.isLoaded) {
            loadMarketingStatus()
            if (!state.value.isLoaded) return
        }

        // 낙관적 업데이트 후 실패 시 롤백
        val previous = state.value.isAgreed
        val toggled = !previous

        updateState { copy(isAgreed = toggled) }

        userRepository.updateMarketingTerms()
            .onSuccess {
                val messageRes =
                    if (toggled) R.string.mypage_marketing_agreed else R.string.mypage_marketing_revoked
                sendEvent(MarketingAgreeEvent.ShowToast(UiText.StringResource(messageRes)))
            }
            .onFailure {
                updateState { copy(isAgreed = previous) }
                sendEvent(
                    MarketingAgreeEvent.ShowToast(UiText.StringResource(R.string.mypage_marketing_update_failed))
                )
            }
    }
}

/**
 * 마케팅 수신 동의 화면의 상태
 *
 * @property isLoading 동의 상태 조회 중 여부
 * @property isLoaded 조회 성공 여부. `false`면 동의 상태를 바꾸기 전에 다시 조회함
 * @property isAgreed 마케팅 수신 동의 여부
 */
internal data class MarketingAgreeState(
    val isLoading: Boolean = false,
    val isLoaded: Boolean = false,
    val isAgreed: Boolean = false,
)

/** 마케팅 수신 동의 화면에서 한 번만 처리할 이벤트입니다. */
internal sealed interface MarketingAgreeEvent {
    /** 저장 결과를 토스트로 알림 */
    data class ShowToast(val message: UiText) : MarketingAgreeEvent

    /** 조회 실패를 알림. 동의 화면을 열 때 다시 조회하므로 첫 화면에서는 알리지 않음 */
    data class LoadFailed(val message: UiText) : MarketingAgreeEvent
}

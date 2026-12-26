package com.linku.curation.presentation.viewModel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.linku.curation.domain.model.LinkType
import com.linku.curation.domain.model.RecommendLink
import com.linku.core.domain.repository.UserRepository
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.curation.domain.usecase.MonthlyCurationDetailedUseCase
import com.linku.curation.presentation.viewModel.action.CurationDetailAction
import com.linku.curation.presentation.viewModel.event.CurationDetailEvent
import com.linku.curation.presentation.viewModel.state.CurationDetailState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 월간 큐레이션 상세를 조회하고 추천 링크를 여는 방법을 정하는 ViewModel입니다.
 *
 * @param monthlyCurationDetailedUseCase 월간 큐레이션 상세를 조회
 * @param userRepository 상세를 조회하지 않을 때 표시할 닉네임을 조회
 * @param savedStateHandle 이동 경로로 전달받은 `month`와 `curationId`
 */
@HiltViewModel
class CurationDetailViewModel @Inject constructor(
    private val monthlyCurationDetailedUseCase: MonthlyCurationDetailedUseCase,
    private val userRepository: UserRepository,
    savedStateHandle: SavedStateHandle
) : BaseViewModel<CurationDetailState, CurationDetailAction, CurationDetailEvent>(
    // 로딩 중에도 제목을 그릴 수 있도록 월을 초기 상태에 넣음
    CurationDetailState(month = savedStateHandle.get<String>("month").orEmpty())
) {

    private val curationId = savedStateHandle.get<Long>("curationId") ?: 0L

    init {
        loadCurationDetail(curationId, state.value.month)
    }

    override fun onAction(action: CurationDetailAction) {
        when (action) {
            is CurationDetailAction.Retry -> loadCurationDetail(curationId, state.value.month)
            is CurationDetailAction.ClickLink -> openLink(action.link)
        }
    }

    /** 사용자가 저장한 링크는 앱의 상세 화면으로, 외부 링크는 브라우저로 여는 이벤트를 보냅니다. */
    private fun openLink(link: RecommendLink) {
        when (val type = link.type) {
            is LinkType.Internal ->
                sendEvent(CurationDetailEvent.NavigateToLinkDetail(type.userLinkuId))

            is LinkType.External -> {
                // 스킴이 없는 주소는 브라우저를 열 수 없으므로 https를 붙임
                val url = if (type.url.startsWith("http://") || type.url.startsWith("https://")) {
                    type.url
                } else {
                    "https://${type.url}"
                }
                sendEvent(CurationDetailEvent.OpenBrowser(url))
            }
        }
    }

    private fun loadCurationDetail(curationId: Long, month: String) {
        if (curationId == 0L) {
            viewModelScope.launch {
                updateState { copy(isLoading = true) }
                userRepository.getNickname()
                    .onSuccess { nickname ->
                        updateState {
                            copy(
                                nickname = nickname,
                                isLoading = false
                            )
                        }
                    }
                    .onFailure {
                        updateState { copy(isLoading = false) }
                    }
            }
            return
        }

        viewModelScope.launch {
            updateState { copy(isLoading = true, errorMessage = "") }

            monthlyCurationDetailedUseCase(curationId, month)
                .fold(
                    onSuccess = { detail ->
                        updateState {
                            copy(
                                monthlyCurationDetail = detail,
                                isLoading = false
                            )
                        }
                    },
                    onFailure = {
                        updateState {
                            copy(
                                isLoading = false,
                                errorMessage = "월간 큐레이션을 불러오지 못했어요"
                            )
                        }
                    }
                )
        }
    }

}

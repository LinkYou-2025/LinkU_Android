package com.linku.curation.presentation.viewModel

import androidx.lifecycle.viewModelScope
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.curation.domain.usecase.CurationMainUseCase
import com.linku.curation.presentation.viewModel.action.CurationAction
import com.linku.curation.presentation.viewModel.state.CurationState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 큐레이션 메인 화면에 보여 줄 최신 큐레이션을 조회하는 ViewModel입니다.
 *
 * 카드와 연도 기록의 이동은 추가 판단이 필요 없어 화면에서 바로 요청하므로 이벤트가 없습니다.
 *
 * @param curationMainUseCase 최신 큐레이션과 카드 문구를 조회
 */
@HiltViewModel
internal class CurationViewModel @Inject constructor(
    private val curationMainUseCase: CurationMainUseCase
) : BaseViewModel<CurationState, CurationAction, Nothing>(CurationState()) {

    init {
        loadCurationMain()
    }

    override fun onAction(action: CurationAction) {
        when (action) {
            CurationAction.Retry -> loadCurationMain()
        }
    }

    private fun loadCurationMain() {
        viewModelScope.launch {
            updateState { copy(isLoading = true, errorMessage = "") }
            curationMainUseCase().fold(
                onSuccess = { data ->
                    updateState {
                        copy(
                            curationMain = data,
                            isLoading = false
                        )
                    }
                },
                onFailure = {
                    updateState {
                        copy(
                            isLoading = false,
                            errorMessage = "큐레이션을 불러오지 못했어요"
                        )
                    }
                }
            )
        }
    }
}





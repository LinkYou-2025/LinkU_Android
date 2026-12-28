package com.linku.curation.presentation.viewModel

import androidx.lifecycle.viewModelScope
import com.linku.core.domain.result.onFailure
import com.linku.core.domain.result.onSuccess
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.core.presentation.text.UiText
import com.linku.curation.domain.usecase.CurationMainUseCase
import com.linku.curation.presentation.R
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
            updateState { copy(isLoading = true, errorMessage = null) }
            curationMainUseCase()
                .onSuccess { data ->
                    updateState {
                        copy(
                            curationMain = data,
                            isLoading = false
                        )
                    }
                }
                .onFailure {
                    updateState {
                        copy(
                            isLoading = false,
                            errorMessage = UiText.StringResource(R.string.curation_main_load_failed)
                        )
                    }
                }
        }
    }
}





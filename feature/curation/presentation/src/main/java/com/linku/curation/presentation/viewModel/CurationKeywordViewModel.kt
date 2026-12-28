package com.linku.curation.presentation.viewModel

import androidx.lifecycle.viewModelScope
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.curation.domain.usecase.CurationKeywordUseCase
import com.linku.curation.presentation.viewModel.event.CurationKeywordEvent
import com.linku.curation.presentation.viewModel.state.CurationKeywordState
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch

/**
 * 이번 달 관심 키워드를 조회하는 ViewModel입니다.
 *
 * @param curationKeywordUseCase 월별 관심 키워드를 조회
 * @param month 키워드를 조회할 월 (`yyyy-MM` 형식)
 */
@HiltViewModel(assistedFactory = CurationKeywordViewModel.Factory::class)
internal class CurationKeywordViewModel @AssistedInject constructor(
    private val curationKeywordUseCase: CurationKeywordUseCase,
    @Assisted month: String,
) : BaseViewModel<CurationKeywordState, Nothing, CurationKeywordEvent>(CurationKeywordState()) {

    init {
        loadKeyWords(month)
    }

    // 화면에서 처리를 맡길 입력이 없음
    override fun onAction(action: Nothing) = Unit

    private fun loadKeyWords(month: String) {
        if (month.isEmpty()) return

        viewModelScope.launch {
            updateState { copy(isLoading = true) }
            curationKeywordUseCase(month)
                .fold(
                    onSuccess = { result ->
                        updateState {
                            copy(
                                nickname = result.nickname,
                                jobName = result.jobName,
                                keywords = result.keywords,
                                isLoading = false
                            )
                        }
                    },
                    onFailure = {
                        updateState { copy(isLoading = false, isError = true) }
                        sendEvent(CurationKeywordEvent.ShowToast("큐레이션 키워드를 불러오지 못했어요."))
                    }
                )
        }
    }

    /** 이동 인자를 받아 ViewModel을 만드는 팩토리입니다. */
    @AssistedFactory
    interface Factory {
        fun create(month: String): CurationKeywordViewModel
    }
}

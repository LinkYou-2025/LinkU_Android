package com.linku.curation.presentation.viewModel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.curation.domain.usecase.GetKeywordLinksUseCase
import com.linku.curation.presentation.viewModel.event.CurationKeywordLinksEvent
import com.linku.curation.presentation.viewModel.state.CurationKeywordLinksState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 키워드 하나에 해당하는 링크 목록을 조회하는 ViewModel입니다.
 *
 * @param getKeywordLinksUseCase 키워드별 링크 목록을 조회
 * @param savedStateHandle 이동 경로로 전달받은 `keyword`
 */
@HiltViewModel
class CurationKeywordLinksViewModel @Inject constructor(
    private val getKeywordLinksUseCase: GetKeywordLinksUseCase,
    savedStateHandle: SavedStateHandle
) : BaseViewModel<CurationKeywordLinksState, Nothing, CurationKeywordLinksEvent>(
    CurationKeywordLinksState(keyword = savedStateHandle.get<String>("keyword").orEmpty())
) {

    init {
        loadLinksByKeyword(keyword = state.value.keyword)
    }

    // 화면에서 처리를 맡길 입력이 없음
    override fun onAction(action: Nothing) = Unit

    private fun loadLinksByKeyword(keyword: String) {
        viewModelScope.launch {
            updateState { copy(isLoading = true) }
            getKeywordLinksUseCase(keyword)
                .fold(
                    onSuccess = { result ->
                        updateState {
                            copy(
                                nickname = result.nickname,
                                links = result.links,
                                isLoading = false,
                                isError = false,
                            )
                        }
                    },
                    onFailure = {
                        updateState { copy(isLoading = false, isError = true) }
                        sendEvent(CurationKeywordLinksEvent.ShowToast("관련 링크를 불러오지 못했어요"))
                    }
                )
        }
    }

}
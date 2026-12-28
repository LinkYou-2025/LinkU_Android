package com.linku.curation.presentation.viewModel

import androidx.lifecycle.viewModelScope
import com.linku.core.domain.result.onFailure
import com.linku.core.domain.result.onSuccess
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.core.presentation.text.UiText
import com.linku.curation.domain.usecase.GetKeywordLinksUseCase
import com.linku.curation.presentation.R
import com.linku.curation.presentation.viewModel.event.CurationKeywordLinksEvent
import com.linku.curation.presentation.viewModel.state.CurationKeywordLinksState
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch

/**
 * 키워드 하나에 해당하는 링크 목록을 조회하는 ViewModel입니다.
 *
 * @param getKeywordLinksUseCase 키워드별 링크 목록을 조회
 * @param keyword 링크를 조회할 키워드
 */
@HiltViewModel(assistedFactory = CurationKeywordLinksViewModel.Factory::class)
internal class CurationKeywordLinksViewModel @AssistedInject constructor(
    private val getKeywordLinksUseCase: GetKeywordLinksUseCase,
    @Assisted keyword: String,
) : BaseViewModel<CurationKeywordLinksState, Nothing, CurationKeywordLinksEvent>(
    CurationKeywordLinksState(keyword = keyword)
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
                .onSuccess { result ->
                    updateState {
                        copy(
                            nickname = result.nickname,
                            links = result.links,
                            isLoading = false,
                            isError = false,
                        )
                    }
                }
                .onFailure {
                    updateState { copy(isLoading = false, isError = true) }
                    sendEvent(
                        CurationKeywordLinksEvent.ShowToast(UiText.StringResource(R.string.curation_keyword_links_load_failed))
                    )
                }
        }
    }

    /** 이동 인자를 받아 ViewModel을 만드는 팩토리입니다. */
    @AssistedFactory
    interface Factory {
        fun create(keyword: String): CurationKeywordLinksViewModel
    }
}

package com.linku.curation.presentation.viewModel

import androidx.lifecycle.viewModelScope
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.curation.domain.repository.CurationRepository
import com.linku.curation.presentation.viewModel.event.CurationRemindEvent
import com.linku.curation.presentation.viewModel.state.CurationRemindState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 저장만 하고 열어보지 않은 링크 목록을 조회하는 ViewModel입니다.
 *
 * @param curationRepository 미열람 링크를 조회
 */
@HiltViewModel
internal class CurationRemindViewModel @Inject constructor(
    private val curationRepository: CurationRepository,
) : BaseViewModel<CurationRemindState, Nothing, CurationRemindEvent>(CurationRemindState()) {

    init {
        loadLinks()
    }

    // 화면에서 처리를 맡길 입력이 없음
    override fun onAction(action: Nothing) = Unit

    private fun loadLinks() {
        viewModelScope.launch {
            updateState { copy(isLoading = true) }
            curationRepository.getUnreadLink()
                .fold(
                    onSuccess = { links ->
                        updateState { copy(links = links, isLoading = false, isError = false) }
                    },
                    onFailure = {
                        updateState { copy(isLoading = false, isError = true) }
                        sendEvent(CurationRemindEvent.ShowToast("미열람 링크를 불러오지 못했어요."))
                    }
                )
        }
    }

}

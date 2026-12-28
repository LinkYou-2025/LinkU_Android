package com.linku.curation.presentation.viewModel

import androidx.lifecycle.viewModelScope
import com.linku.core.domain.result.onFailure
import com.linku.core.domain.result.onSuccess
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.core.presentation.text.UiText
import com.linku.curation.domain.repository.CurationRepository
import com.linku.curation.domain.usecase.GetCurationStartYearUseCase
import com.linku.curation.presentation.R
import com.linku.curation.presentation.viewModel.action.CurationHistoryAction
import com.linku.curation.presentation.viewModel.event.CurationHistoryEvent
import com.linku.curation.presentation.viewModel.state.CurationHistoryState
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.time.LocalDate

/**
 * 연도별로 월간 큐레이션 기록을 조회하는 ViewModel입니다. MonthlyCurationScreen에서 사용합니다.
 *
 * @param curationRepository 연도별 큐레이션 기록을 조회
 * @param getCurationStartYear 이전 연도로 이동할 수 있는 한계를 조회
 * @param year 처음 보여 줄 연도
 */
@HiltViewModel(assistedFactory = CurationHistoryViewModel.Factory::class)
internal class CurationHistoryViewModel @AssistedInject constructor(
    private val curationRepository: CurationRepository,
    private val getCurationStartYear: GetCurationStartYearUseCase,
    @Assisted year: Int,
) : BaseViewModel<CurationHistoryState, CurationHistoryAction, CurationHistoryEvent>(CurationHistoryState()) {

    /** 진행 중인 월별 큐레이션 조회. 새 조회를 시작할 때 취소한다. */
    private var loadJob: Job? = null

    init {
        val currentYear = LocalDate.now().year

        viewModelScope.launch {
            val startYear = getCurationStartYear(currentYear)

            updateState {
                copy(
                    year = year,
                    startYear = startYear,
                    currentYear = currentYear
                )
            }
            loadHistories(year)
        }
    }


    override fun onAction(action: CurationHistoryAction) {
        when (action) {
            // 화면에서 화살표를 숨겨도 범위 밖 연도를 조회하지 않도록 ViewModel에서도 한 번 더 막는다
            CurationHistoryAction.ClickPrev -> {
                val current = state.value
                if (current.hasPrev) changeYear(current.year - 1)
            }

            CurationHistoryAction.ClickNext -> {
                val current = state.value
                if (current.hasNext) changeYear(current.year + 1)
            }
        }
    }

    /**
     * 화면에 보여 줄 연도를 바꾸고 해당 연도의 월별 큐레이션을 다시 조회합니다.
     *
     * @param newYear 새로 보여 줄 연도. ex) 2025
     */
    private fun changeYear(newYear: Int) {
        updateState { copy(year = newYear) }
        loadHistories(newYear)
    }

    /**
     * 해당 연도의 월별 큐레이션을 조회합니다.
     *
     * 화살표를 연타하면 조회가 겹치므로, 이전 조회를 취소해 늦게 도착한 옛 연도 응답이
     * 현재 연도의 데이터를 덮어쓰지 않게 합니다.
     *
     * @param year 조회할 연도. ex) 2025
     */
    private fun loadHistories(year: Int) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            updateState { copy(isLoading = true) }
            curationRepository.getHistory(year)
                .onSuccess { histories ->
                    updateState {
                        copy(curationHistory = histories, isLoading = false)
                    }
                }
                .onFailure {
                    updateState { copy(isLoading = false) }
                    sendEvent(
                        CurationHistoryEvent.ShowToast(UiText.StringResource(R.string.curation_history_load_failed))
                    )
                }
        }
    }

    /** 이동 인자를 받아 ViewModel을 만드는 팩토리입니다. */
    @AssistedFactory
    interface Factory {
        fun create(year: Int): CurationHistoryViewModel
    }
}

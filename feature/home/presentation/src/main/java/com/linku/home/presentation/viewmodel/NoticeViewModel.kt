package com.linku.home.presentation.viewmodel

import androidx.lifecycle.viewModelScope
import com.linku.core.domain.repository.AlarmRepository
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.home.presentation.model.NoticeState
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch

/**
 * 공지 알림의 상세 내용을 조회하는 ViewModel입니다.
 *
 * @param repository 알림 상세를 조회
 * @param targetId 상세를 조회할 공지 ID
 */
@HiltViewModel(assistedFactory = NoticeViewModel.Factory::class)
internal class NoticeViewModel @AssistedInject constructor(
    private val repository: AlarmRepository,
    @Assisted targetId: Long,
) : BaseViewModel<NoticeState, Nothing, Nothing>(NoticeState()) {

    init {
        loadNoticeDetail(targetId)
    }

    // 화면에서 처리를 맡길 입력이 없음
    override fun onAction(action: Nothing) = Unit

    private fun loadNoticeDetail(alarmId: Long) {
        viewModelScope.launch {
            updateState { copy(isLoading = true) }

            repository.getAlarmDetail(alarmId)
                .fold(
                    onSuccess = { detail ->
                        updateState { copy(isLoading = false, detail = detail) }
                    },
                    onFailure = { e ->
                        updateState { copy(isLoading = false, error = e.message) }
                    }
                )
        }

    }

    /** 이동 인자를 받아 ViewModel을 만드는 팩토리입니다. */
    @AssistedFactory
    interface Factory {
        fun create(targetId: Long): NoticeViewModel
    }
}

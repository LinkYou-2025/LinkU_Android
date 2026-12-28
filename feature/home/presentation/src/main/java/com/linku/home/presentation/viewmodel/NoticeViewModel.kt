package com.linku.home.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.linku.core.domain.repository.AlarmRepository
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.home.presentation.model.NoticeState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * 공지 알림의 상세 내용을 조회하는 ViewModel입니다.
 *
 * @param repository 알림 상세를 조회
 * @param savedStateHandle 이동 경로로 전달받은 `targetId`
 */
@HiltViewModel
internal class NoticeViewModel @Inject constructor(
    private val repository: AlarmRepository,
    savedStateHandle: SavedStateHandle
) : BaseViewModel<NoticeState, Nothing, Nothing>(NoticeState()) {

    init {
        val alarmId = savedStateHandle.get<Long>("targetId") ?: 0L
        loadNoticeDetail(alarmId)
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
}
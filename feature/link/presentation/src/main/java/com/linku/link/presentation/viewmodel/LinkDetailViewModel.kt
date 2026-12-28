package com.linku.link.presentation.viewmodel

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.domain.repository.CategoryRepository
import com.linku.core.domain.repository.LinkuRepository
import com.linku.core.domain.repository.UserRepository
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.link.presentation.navigation.LinkRoute
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * 링크 하나의 상세를 조회하고 수정하거나 삭제하는 ViewModel입니다.
 *
 * 상세 화면의 백스택 항목마다 하나씩 만들어지며, 이동 인자로 받은 링크만 다룹니다.
 *
 * @param savedStateHandle 이동 인자인 사용자 링크 ID를 제공
 * @param linkuRepository 링크를 조회, 수정, 삭제
 * @param userRepository 상황 후보를 정할 사용자의 직업을 조회
 * @param authPreference 직업을 조회할 사용자 ID를 제공
 * @param categoryRepository 수정할 때 고를 카테고리를 조회
 */
@HiltViewModel
internal class LinkDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val linkuRepository: LinkuRepository,
    private val userRepository: UserRepository,
    private val authPreference: AuthPreference,
    private val categoryRepository: CategoryRepository,
) : BaseViewModel<LinkDetailState, LinkDetailAction, LinkDetailEvent>(LinkDetailState()) {

    private val userLinkuId: Long = checkNotNull(savedStateHandle[LinkRoute.ARG_USER_LINKU_ID])

    private var detailJob: Job? = null

    init {
        loadLinkDetail()
        loadUserJob()
        loadCategories()
    }

    override fun onAction(action: LinkDetailAction) {
        when (action) {
            LinkDetailAction.OnRetryClick -> loadLinkDetail()
            is LinkDetailAction.OnEditSubmit -> updateLink(action)
            LinkDetailAction.OnImageReadFail -> sendEvent(LinkDetailEvent.UpdateFailed)
            LinkDetailAction.OnDeleteConfirm -> deleteLink()
        }
    }

    // ===== 조회 =====

    /** 링크 상세를 불러옵니다. 오류 화면에서 다시 시도할 때도 사용하며, 이미 불러오는 중이면 무시합니다. */
    private fun loadLinkDetail() {
        if (detailJob?.isActive == true) return

        updateState { copy(isLoadFailed = false) }
        detailJob = viewModelScope.launch {
            try {
                val detail = linkuRepository.getLinkDetail(userLinkuId)
                updateState { copy(linkDetail = detail) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.tag("LinkDetailViewModel").e(error, "load detail failed")
                updateState { copy(isLoadFailed = true) }
            }
        }
    }

    /**
     * 사용자의 최신 직업을 조회합니다.
     *
     * 예전 직업의 상황을 고르지 못하도록 보관된 값을 쓰지 않고, 실패하면 상황을 고를 수 없는 상태로 둡니다.
     */
    private fun loadUserJob() {
        viewModelScope.launch {
            try {
                val userId = authPreference.getUserId()?.takeIf { it > 0L } ?: return@launch
                val userInfo = userRepository.getUserInfo(userId).getOrThrow()
                updateState { copy(jobId = userInfo.jobId) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.tag("LinkDetailViewModel").e(error, "loadUserJob failed")
            }
        }
    }

    /** 수정할 때 고를 카테고리를 불러옵니다. 실패하면 카테고리를 고를 수 없는 상태로 둡니다. */
    private fun loadCategories() {
        viewModelScope.launch {
            try {
                val categories = categoryRepository.getCategoryColor()
                updateState { copy(categories = categories) }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.tag("LinkDetailViewModel").e(error, "load categories failed")
            }
        }
    }

    // ===== 수정과 삭제 =====

    /**
     * 사용자가 실제로 바꾼 항목만 서버에 반영합니다. 바꾼 항목이 없으면 요청 없이 성공으로 다룹니다.
     *
     * @param edit 편집한 내용
     */
    private fun updateLink(edit: LinkDetailAction.OnEditSubmit) {
        val currentState = state.value
        val current = currentState.linkDetail ?: run {
            sendEvent(LinkDetailEvent.UpdateFailed)
            return
        }

        if (currentState.isUpdating) return

        // 직업을 확인하지 못했거나 지금 직업에 없는 상황은 서버에 보내지 않음
        if (!isLinkSituationUpdateAllowed(edit.situationIdToUpdate, currentState.jobId)) {
            sendEvent(LinkDetailEvent.UpdateFailed)
            return
        }

        // 저장된 값과 비교해 바뀐 항목만 추출
        val changedTitle = edit.title.trim().takeIf { it != current.title }
        val changedMemo = edit.memo?.trim()?.takeIf { it != current.memo.orEmpty() }
        val changedCategoryId = edit.categoryId.takeIf { it != current.categoryId }
        val changedEmotionId = edit.emotionId.takeIf { it != current.emotionId }
        val changedSituationId = edit.situationIdToUpdate?.takeIf { it != current.situationId }

        val hasChanges = edit.image != null ||
            changedTitle != null ||
            changedMemo != null ||
            changedCategoryId != null ||
            changedEmotionId != null ||
            changedSituationId != null

        if (!hasChanges) {
            sendEvent(LinkDetailEvent.Updated)
            return
        }

        updateState { copy(isUpdating = true) }

        viewModelScope.launch {
            try {
                val updated = linkuRepository.updateLink(
                    userLinkuId = userLinkuId,
                    image = edit.image,
                    memo = changedMemo,
                    emotionId = changedEmotionId,
                    situationId = changedSituationId,
                    categoryId = changedCategoryId,
                    title = changedTitle,
                )
                updateState { copy(linkDetail = updated) }
                sendEvent(LinkDetailEvent.Updated)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.tag("LinkDetailViewModel").e(error, "update link failed")
                sendEvent(LinkDetailEvent.UpdateFailed)
            } finally {
                updateState { copy(isUpdating = false) }
            }
        }
    }

    /** 보고 있는 링크를 삭제합니다. 이미 삭제하는 중이면 무시합니다. */
    private fun deleteLink() {
        if (state.value.isDeleting) return

        updateState { copy(isDeleting = true) }

        viewModelScope.launch {
            try {
                linkuRepository.deleteLink(userLinkuId)
                sendEvent(LinkDetailEvent.Deleted)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.tag("LinkDetailViewModel").e(error, "delete link failed")
                sendEvent(LinkDetailEvent.DeleteFailed)
            } finally {
                updateState { copy(isDeleting = false) }
            }
        }
    }
}

package com.linku.mypage.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import com.linku.core.domain.model.AiArticleLink
import com.linku.core.domain.model.CategoryType
import com.linku.core.domain.model.link.LinkChange
import com.linku.core.domain.repository.LinkuRepository
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.mypage.domain.usecase.GetAiArticleLinksUseCase
import com.linku.mypage.presentation.action.AILinkuListAction
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import timber.log.Timber

/**
 * AI 요약이 생성된 링크를 선택한 카테고리 기준으로 제공합니다.
 *
 * `null` 카테고리는 미선택 상태가 아니라 "전체" 필터를 나타냅니다. 따라서 화면에서
 * [aiArticleLinks]를 처음 수집하는 즉시 전체 목록 요청이 시작됩니다.
 *
 * @property getAiArticleLinksUseCase 카테고리별 AI 요약 링크 목록 조회 유스케이스
 * @property linkuRepository 링크를 삭제하고 다른 화면의 링크 변경을 전달받는 저장소
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class AILinkuListViewModel @Inject constructor(
    private val getAiArticleLinksUseCase: GetAiArticleLinksUseCase,
    private val linkuRepository: LinkuRepository,
) : BaseViewModel<AILinkuListState, AILinkuListAction, AILinkuListEvent>(AILinkuListState()) {

    /** 삭제가 완료된 링크가 서버 재조회 결과에 남아 있어도 다시 노출하지 않는 세션 오버레이입니다. */
    private val _deletedUserLinkuIds = MutableStateFlow<Set<Long>>(emptySet())

    /** 목록을 새로 고친 횟수. 값이 바뀌면 선택한 카테고리의 첫 페이지부터 다시 조회합니다. */
    private val refreshCount = MutableStateFlow(0)

    /**
     * 삭제 오버레이 변경 시 같은 원본 [PagingData]를 다시 변환해도 페이지 이벤트를 안전하게
     * 재수집할 수 있도록 카테고리별 Pager 스트림을 먼저 캐시합니다.
     */
    private val pagedAiArticleLinks: Flow<PagingData<AiArticleLink>> =
        combine(
            state.map { it.selectedCategory }.distinctUntilChanged(),
            refreshCount,
        ) { category, _ -> category }
            .flatMapLatest(getAiArticleLinksUseCase::invoke)
            .cachedIn(viewModelScope)

    /**
     * 현재 필터의 AI 요약 링크 목록입니다.
     *
     * 필터가 바뀌면 [flatMapLatest]가 이전 Pager 수집을 취소하고 최신 필터 요청만 유지합니다.
     * 삭제 성공으로 기록된 양수 사용자 링크 ID는 현재 목록에서 즉시 제외하며, 이후 다른
     * 카테고리로 전환해 새 페이지를 받아도 다시 노출하지 않습니다. 최종 Paging 데이터는
     * ViewModel 생명주기 동안 캐싱합니다.
     */
    val aiArticleLinks: Flow<PagingData<AiArticleLink>> =
        combine(
            pagedAiArticleLinks,
            _deletedUserLinkuIds,
        ) { pagingData, deletedUserLinkuIds ->
            pagingData.filter { link ->
                link.userLinkuId !in deletedUserLinkuIds
            }
        }.cachedIn(viewModelScope)

    init {
        // 링크 상세나 다른 탭에서 바뀐 링크도 이 목록에 반영함
        viewModelScope.launch {
            linkuRepository.linkChanges.collect { change ->
                if (change is LinkChange.Deleted) hideDeletedLink(change.userLinkuId)
                refreshCount.update { it + 1 }
            }
        }
    }

    override fun onAction(action: AILinkuListAction) {
        when (action) {
            is AILinkuListAction.OnCategorySelect -> updateState { copy(selectedCategory = action.category) }
            is AILinkuListAction.OnLinkDelete -> deleteLink(action.userLinkuId)
        }
    }

    /**
     * 링크를 삭제합니다. 성공하면 저장소의 변경 알림을 받아 목록에서 제외합니다.
     *
     * @param userLinkuId 삭제할 사용자 저장 링크 ID
     */
    private fun deleteLink(userLinkuId: Long) {
        // 모달의 연속 확인이나 다른 카드 삭제가 진행 중일 때 중복 요청하지 않음
        if (state.value.deletingLinkId != null) return
        updateState { copy(deletingLinkId = userLinkuId) }

        viewModelScope.launch {
            try {
                linkuRepository.deleteLink(userLinkuId)
                sendEvent(AILinkuListEvent.LinkDeleted)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.tag("AILinkuListViewModel").e(e, "링크 삭제 실패")
                sendEvent(AILinkuListEvent.LinkDeleteFailed)
            } finally {
                updateState { copy(deletingLinkId = null) }
            }
        }
    }

    /**
     * 삭제된 링크를 현재와 이후 목록에서 제외합니다.
     *
     * 삭제 전에 시작한 조회가 늦게 끝나거나 카테고리를 바꿔 새 페이지를 받아도 다시 보이지 않습니다.
     *
     * @param userLinkuId 삭제된 사용자 저장 링크 ID
     */
    private fun hideDeletedLink(userLinkuId: Long) {
        _deletedUserLinkuIds.update { deletedUserLinkuIds ->
            deletedUserLinkuIds + userLinkuId
        }
    }
}

/**
 * AI 요약 링크 목록 화면의 상태입니다. 목록은 [AILinkuListViewModel.aiArticleLinks]로 따로 제공합니다.
 *
 * @property selectedCategory 고른 카테고리. `null`이면 전체 목록
 * @property deletingLinkId 삭제를 요청 중인 사용자 저장 링크 ID. 요청 중이 아니면 `null`
 */
internal data class AILinkuListState(
    val selectedCategory: CategoryType? = null,
    val deletingLinkId: Long? = null,
)

/** AI 요약 링크 목록 화면이 한 번만 처리하는 삭제 결과입니다. */
internal sealed interface AILinkuListEvent {

    /** 링크를 삭제했습니다. */
    data object LinkDeleted : AILinkuListEvent

    /** 링크를 삭제하지 못했습니다. */
    data object LinkDeleteFailed : AILinkuListEvent
}

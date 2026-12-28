package com.linku.home.presentation

import androidx.lifecycle.viewModelScope
import androidx.paging.InvalidatingPagingSourceFactory
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import com.linku.core.domain.analytics.AnalyticsEmotionType
import com.linku.core.domain.analytics.AnalyticsEvent
import com.linku.core.domain.analytics.AnalyticsSituationType
import com.linku.core.domain.analytics.situationAnalyticsTypeOf
import com.linku.core.domain.analytics.toAnalyticsType
import com.linku.core.domain.model.EmotionType
import com.linku.core.domain.model.LinkSimpleInfo
import com.linku.core.domain.model.link.LinkChange
import com.linku.home.presentation.model.RecommendationRequest
import com.linku.core.presentation.util.UrlValidationResult
import com.linku.core.presentation.util.validateUrlInput
import com.linku.core.domain.repository.AlarmRepository
import com.linku.core.domain.repository.LinkuRepository
import com.linku.core.domain.repository.UserRepository
import com.linku.core.domain.analytics.AnalyticsLogger
import com.linku.core.domain.preference.AuthPreference
import com.linku.home.presentation.model.ClipboardLinkCandidate
import com.linku.home.presentation.model.RecentLinksLoadStatus
import com.linku.home.presentation.model.RecentLinksUiState
import com.linku.home.presentation.paging.RecommendationPagingSource
import com.linku.core.presentation.mvi.BaseViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject
import timber.log.Timber

/**
 * 홈 화면의 최근 링크와 추천 링크, 클립보드 안내 배너를 관리하는 ViewModel입니다.
 *
 * 홈의 백스택 항목에 묶이므로 세션이 끝나 항목이 사라지면 사용자의 정보도 함께 사라집니다.
 *
 * @param linkuRepository 링크를 조회하거나 삭제하고, 다른 화면에서 삭제하거나 수정한 링크를 알림
 * @param userRepository 직업과 저장한 링크 수를 조회
 * @param authPreference 사용자 ID를 제공하고 이미 안내한 클립보드 링크를 기록
 * @param alarmRepository 읽지 않은 알림이 있는지 조회
 * @param analyticsLogger 추천 조건의 선택과 추천 링크의 노출, 클릭을 기록
 */
@HiltViewModel
internal class HomeViewModel @Inject constructor(
    private val linkuRepository: LinkuRepository,
    private val userRepository: UserRepository,
    private val authPreference: AuthPreference,
    private val alarmRepository: AlarmRepository,
    private val analyticsLogger: AnalyticsLogger,
) : BaseViewModel<HomeState, HomeAction, HomeEvent>(HomeState()) {

    // ===== 클립보드 안내 =====

    /** 새 앱 진입 후보가 들어왔을 때 이전 준비 작업을 취소하기 위한 작업입니다. */
    private var clipboardPreparationJob: Job? = null

    /** 취소 시점과 겹쳐 완료된 이전 준비 결과 반영을 차단하는 요청 식별자입니다. */
    private var clipboardPreparationRequestId = 0L

    /** 앱이 포그라운드로 진입하면서 읽은 가장 최신의 유효한 클립보드 후보입니다. */
    private var currentClipboardCandidate: ClipboardLinkCandidate? = null

    // ===== 추천 링크 =====

    /** 사용자가 저장한 링크 수. 아직 조회하지 못했으면 `null` */
    private var myLinkuCount: Long? = null

    /**
     * 추천 요청을 시작하거나 해제하기 위한 상태입니다.
     *
     * [RecommendationRequest.requestId]가 있으므로 동일한 감정과 상황으로 다시 요청해도
     * 새로운 [RecommendationPagingSource]가 생성됩니다.
     */
    private val recommendationRequestState =
        MutableStateFlow<RecommendationRequest?>(null)

    /** 마지막으로 노출 이벤트를 기록한 추천 요청입니다. 같은 요청의 재조회로 노출이 중복 집계되지 않게 합니다. */
    private var lastShownRecommendationRequestId: Long? = null

    /** 삭제한 링크의 ID. 삭제하기 전에 시작한 조회의 결과가 늦게 도착해도 목록에서 빼는 데 사용 */
    private val deletedLinkIds = MutableStateFlow<Set<Long>>(emptySet())

    /** 진행 중인 추천 요청의 페이징 소스. 링크가 바뀌면 무효로 만들어 같은 조건으로 다시 조회함 */
    private var recommendationSourceFactory: InvalidatingPagingSourceFactory<String, LinkSimpleInfo>? = null

    /**
     * 활성 추천 요청의 원본 페이징 데이터를 ViewModel 생명주기 동안 캐시합니다.
     *
     * 추천 모드를 종료하면 빈 [PagingData]를 방출해 수집 중인 목록을 즉시 초기화합니다.
     * 삭제 오버레이가 바뀔 때 같은 [PagingData]를 다시 변환하므로, 원본 스트림을 먼저 캐시해
     * 페이지 이벤트를 안전하게 재수집할 수 있도록 합니다.
     */
    private val pagedRecommendedLinks: Flow<PagingData<LinkSimpleInfo>> =
        recommendationRequestState
            .flatMapLatest { request ->
                recommendationSourceFactory = null
                if (request == null) {
                    flowOf(PagingData.empty())
                } else {
                    val sourceFactory = InvalidatingPagingSourceFactory {
                        RecommendationPagingSource(
                            linkuRepository = linkuRepository,
                            situationId = request.situationId,
                            emotionId = request.emotionId,
                            pageSize = request.pageSize,
                        )
                    }
                    recommendationSourceFactory = sourceFactory

                    Pager(
                        config = PagingConfig(
                            pageSize = request.pageSize,
                            initialLoadSize = request.pageSize,
                            prefetchDistance = RECOMMENDATION_PREFETCH_DISTANCE,
                            enablePlaceholders = false,
                        ),
                        pagingSourceFactory = sourceFactory,
                    ).flow
                }
            }
            .cachedIn(viewModelScope)

    /**
     * 홈 화면에 노출할 추천 링크의 페이징 데이터입니다.
     *
     * 홈 또는 다른 화면에서 삭제가 완료된 사용자 링크 ID를 원본 페이지에서 즉시 제외합니다.
     * 이후 추천 조건을 다시 요청해 서버가 삭제 전 항목을 반환하더라도 현재 사용자 세션에서는
     * 다시 표시하지 않으며, 변환된 최종 스트림도 ViewModel 생명주기 동안 캐시합니다.
     */
    val recommendedLinks: Flow<PagingData<LinkSimpleInfo>> =
        combine(
            pagedRecommendedLinks,
            deletedLinkIds,
        ) { pagingData, deletedLinkIds ->
            pagingData.filter { link -> link.userLinkuId !in deletedLinkIds }
        }.cachedIn(viewModelScope)

    // ===== 최근 링크 =====

    /** 동시에 실행되는 최근 조회 링크 요청을 하나로 제한하기 위한 작업입니다. */
    private var recentLinksLoadJob: Job? = null

    /** 취소 이후 늦게 도착한 이전 요청 결과를 무시하기 위한 요청 식별자입니다. */
    private var recentLinksRequestId = 0L

    init {
        observeLinkChanges()
    }

    override fun onAction(action: HomeAction) {
        when (action) {
            HomeAction.OnEnter -> refreshUnreadAlarm()
            HomeAction.OnResume -> {
                loadUserBasics()
                loadRecentLinks()
            }

            is HomeAction.OnClipboardCandidateChange -> prepareClipboardBannerCandidate(action.candidate)
            is HomeAction.OnClipboardBannerDismiss -> dismissClipboardBannerCandidate(action.candidate)

            is HomeAction.OnEmotionSelect -> onEmotionSelected(action.emotionId)
            is HomeAction.OnSituationSelect -> onSituationSelected(action.situationId)
            is HomeAction.OnRecommendClick -> fetchRecommendations(action.situationId, action.emotionId)
            HomeAction.OnRecommendModeExit -> exitRecommendMode()
            HomeAction.OnRecommendationShow -> onRecommendationShown()
            HomeAction.OnRecommendedLinkClick -> onRecommendedLinkClicked()

            HomeAction.OnRecentLinksRetry -> loadRecentLinks()
            is HomeAction.OnLinkDelete -> deleteLink(action.userLinkuId)
        }
    }

    // ===== 사용자와 알림 =====

    /** 직업과 저장한 링크 수를 조회합니다. 로그인하기 전이거나 조회에 실패하면 이전 값을 유지합니다. */
    private fun loadUserBasics() {
        viewModelScope.launch {
            val userId = authPreference.getUserId()
            // 로그인 전이므로 조용히 무시. 화면이 다시 보일 때 다시 호출됨
            if (userId == null || userId <= 0L) return@launch

            userRepository.getUserInfo(userId)
                .onSuccess { userInfo ->
                    myLinkuCount = userInfo.myLinku
                    updateState {
                        copy(
                            jobId = userInfo.jobId,
                            needMoreForRecommendation = userInfo.myLinku < MIN_RECOMMENDATION_LINK_COUNT,
                        )
                    }
                }
                .onFailure { e ->
                    Timber.tag("HomeVM").e(e, "loadUserBasics failed")
                }
        }
    }

    /** 읽지 않은 알림이 있는지 조회합니다. 실패하면 이전 표시를 유지합니다. */
    private fun refreshUnreadAlarm() {
        viewModelScope.launch {
            alarmRepository.getUnreadAlarmExists()
                .onSuccess { exists -> updateState { copy(hasUnreadAlarm = exists) } }
        }
    }

    // ===== 클립보드 안내 처리 =====

    /**
     * 앱 진입 시 읽은 클립보드 URL을 홈 말풍선 표시 후보로 준비합니다.
     *
     * URL과 복사 시각이 모두 같은 항목을 이전 앱 진입에서 이미 처리했거나, 해당 항목을 복사한 뒤 같은
     * URL 저장에 성공했다면 말풍선을 표시하지 않습니다. 새 후보는 사용자별로 먼저 영속화한 뒤 공개하므로
     * 화면 전환이나 앱 재실행이 발생해도 같은 복사 이벤트가 반복 처리되지 않습니다. 네트워크 검사는
     * 저장 버튼을 누르는 기존 흐름에서 수행하여 앱 진입 직후 화면 이동을 지연시키지 않습니다.
     *
     * @param candidate 시스템 클립보드에서 읽은 URL과 복사 시각. 후보가 없으면 `null`
     */
    private fun prepareClipboardBannerCandidate(candidate: ClipboardLinkCandidate?) {
        // 다른 화면에 다녀와 같은 후보를 다시 받으면 보이던 배너를 그대로 유지
        val normalizedCandidate = candidate?.copy(url = candidate.url.trim())
        if (normalizedCandidate != null && normalizedCandidate == currentClipboardCandidate) return

        clipboardPreparationJob?.cancel()
        clipboardPreparationJob = null
        updateState { copy(clipboardCandidate = null) }

        val requestId = ++clipboardPreparationRequestId
        val frontendValidationResult = validateUrlInput(normalizedCandidate?.url.orEmpty())

        if (normalizedCandidate == null || frontendValidationResult != UrlValidationResult.Valid) {
            currentClipboardCandidate = null
            return
        }

        currentClipboardCandidate = normalizedCandidate

        clipboardPreparationJob = viewModelScope.launch {
            try {
                val userId = authPreference.getUserId() ?: return@launch

                if (!isCurrentClipboardPreparation(requestId, normalizedCandidate)) {
                    return@launch
                }

                val wasPresented = authPreference.wasClipboardLinkPresented(
                    url = normalizedCandidate.url,
                    copiedAtMillis = normalizedCandidate.copiedAtMillis,
                    userId = userId,
                )
                if (!isCurrentClipboardPreparation(requestId, normalizedCandidate)) {
                    return@launch
                }

                val wasSavedAfterCopy = authPreference.wasLinkSavedAfterClipboardCopy(
                    url = normalizedCandidate.url,
                    copiedAtMillis = normalizedCandidate.copiedAtMillis,
                    userId = userId,
                )
                if (!isCurrentClipboardPreparation(requestId, normalizedCandidate)) {
                    return@launch
                }

                if (wasPresented || wasSavedAfterCopy) {
                    return@launch
                }

                val isPresentationSaved = authPreference.savePresentedClipboardLink(
                    url = normalizedCandidate.url,
                    copiedAtMillis = normalizedCandidate.copiedAtMillis,
                    userId = userId,
                )

                if (
                    isPresentationSaved &&
                    isCurrentClipboardPreparation(requestId, normalizedCandidate)
                ) {
                    updateState { copy(clipboardCandidate = normalizedCandidate) }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.tag("HomeVM").e(error, "clipboard banner preparation failed")
            }
        }
    }

    /**
     * 현재 클립보드 후보의 말풍선 표시가 사용자 동작으로 끝났음을 반영합니다.
     *
     * URL과 복사 시각 중 하나라도 최신 후보와 다르면 다른 복사 이벤트로 판단해 현재 상태를 변경하지
     * 않습니다. 일치하는 후보는 일회성 이동이 끝났으므로 메모리 상태에서도 제거합니다.
     *
     * @param candidate 사용자가 닫거나 저장 화면으로 전달한 정확한 클립보드 후보
     */
    private fun dismissClipboardBannerCandidate(candidate: ClipboardLinkCandidate) {
        val normalizedCandidate = candidate.copy(url = candidate.url.trim())
        if (currentClipboardCandidate != normalizedCandidate) {
            return
        }

        clipboardPreparationJob?.cancel()
        clipboardPreparationJob = null
        clipboardPreparationRequestId++
        updateState { copy(clipboardCandidate = null) }
        currentClipboardCandidate = null
    }

    /** 요청 식별자와 후보 전체가 모두 최신 앱 진입 클립보드 항목을 가리키는지 확인합니다. */
    private fun isCurrentClipboardPreparation(
        requestId: Long,
        candidate: ClipboardLinkCandidate,
    ): Boolean =
        requestId == clipboardPreparationRequestId && currentClipboardCandidate == candidate

    // ===== 추천 처리 =====

    /**
     * 추천 모드로 바꾸고 고른 조건의 추천 링크를 조회합니다.
     *
     * 저장한 링크가 부족하면 조회하지 않고 안내만 표시합니다.
     *
     * @param situationId 고른 상황 ID
     * @param emotionId 고른 감정 ID
     */
    private fun fetchRecommendations(situationId: Long, emotionId: Long) {
        val linkCount = myLinkuCount
        val needMoreLinks = linkCount != null && linkCount < MIN_RECOMMENDATION_LINK_COUNT

        updateState { copy(isRecommendMode = true, needMoreForRecommendation = needMoreLinks) }
        recommendationRequestState.value = if (needMoreLinks) {
            null
        } else {
            RecommendationRequest(
                situationId = situationId,
                emotionId = emotionId,
                pageSize = RECOMMENDATION_PAGE_SIZE,
                requestId = System.nanoTime(),
            )
        }
    }

    /** 추천 목록을 비우고 최근 링크로 돌아갑니다. */
    private fun exitRecommendMode() {
        updateState { copy(isRecommendMode = false, needMoreForRecommendation = false) }
        recommendationRequestState.value = null
    }

    /** 감정 버튼을 선택했을 때 호출합니다. 선택 해제(`null`)는 기록하지 않습니다. */
    private fun onEmotionSelected(emotionId: Long) {
        val emotionType = EmotionType.fromValue(emotionId) ?: return
        analyticsLogger.log(AnalyticsEvent.EmotionSelected(emotionType.toAnalyticsType()))
    }

    /** 상황 버튼을 선택했을 때 호출합니다. 선택 해제(`null`)는 기록하지 않습니다. */
    private fun onSituationSelected(situationId: Long) {
        val situationType = situationAnalyticsTypeOf(situationId) ?: return
        analyticsLogger.log(AnalyticsEvent.SituationSelected(situationType))
    }

    /**
     * 추천 링크 목록이 화면에 표시됐을 때 호출합니다.
     *
     * 삭제 후 새로고침이나 재시도로 같은 추천 요청의 목록이 다시 로드되어도 요청당 한 번만 기록해
     * 추천 노출 수와 클릭률이 왜곡되지 않게 합니다.
     */
    private fun onRecommendationShown() {
        val request = recommendationRequestState.value ?: return
        if (lastShownRecommendationRequestId == request.requestId) return

        val (emotionType, situationType) = request.toAnalyticsTypes() ?: return
        lastShownRecommendationRequestId = request.requestId
        analyticsLogger.log(AnalyticsEvent.RecommendationShown(emotionType, situationType))
    }

    /** 추천 목록의 링크를 클릭했을 때 호출합니다. */
    private fun onRecommendedLinkClicked() {
        val request = recommendationRequestState.value ?: return
        val (emotionType, situationType) = request.toAnalyticsTypes() ?: return
        analyticsLogger.log(AnalyticsEvent.RecommendedLinkClick(emotionType, situationType))
    }

    private fun RecommendationRequest.toAnalyticsTypes():
        Pair<AnalyticsEmotionType, AnalyticsSituationType>? {
        val emotionType = EmotionType.fromValue(emotionId)?.toAnalyticsType() ?: return null
        val situationType = situationAnalyticsTypeOf(situationId) ?: return null

        return emotionType to situationType
    }

    // ===== 최근 링크와 삭제 =====

    /**
     * 최근 조회 링크를 갱신합니다.
     *
     * 이미 요청이 실행 중이면 중복 요청을 시작하지 않습니다. 재조회 중에는 기존 링크를 유지하며,
     * 요청 실패 시에도 마지막 성공 목록을 보존해 화면이 빈 상태로 되돌아가지 않도록 합니다.
     */
    private fun loadRecentLinks() {
        if (recentLinksLoadJob?.isActive == true) {
            return
        }

        val requestId = ++recentLinksRequestId

        // 기존 링크는 유지하고 요청 단계만 갱신해 재조회 중 카드가 사라지지 않게 합니다.
        updateState { copy(recentLinks = recentLinks.copy(loadStatus = RecentLinksLoadStatus.Loading)) }

        recentLinksLoadJob = viewModelScope.launch {
            try {
                val links = linkuRepository.getRecentLinks(limit = 10)

                if (requestId != recentLinksRequestId) {
                    return@launch
                }

                updateState {
                    copy(
                        recentLinks = RecentLinksUiState(
                            links = links.filterNot { link -> link.userLinkuId in deletedLinkIds.value },
                            loadStatus = RecentLinksLoadStatus.Success,
                        ),
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.tag("HomeVM").e(error, "loadRecentLinks failed")

                if (requestId == recentLinksRequestId) {
                    updateState {
                        copy(recentLinks = recentLinks.copy(loadStatus = RecentLinksLoadStatus.Error))
                    }
                }
            }
        }
    }

    /**
     * 홈에서 링크를 삭제합니다. 한 번에 하나만 처리하며, 목록에서 빼는 일은 [onLinkDeleted]가 맡습니다.
     *
     * @param userLinkuId 삭제할 사용자 링크 ID
     */
    private fun deleteLink(userLinkuId: Long) {
        if (state.value.deletingLinkId != null) return
        updateState { copy(deletingLinkId = userLinkuId) }

        viewModelScope.launch {
            try {
                linkuRepository.deleteLink(userLinkuId)
                sendEvent(HomeEvent.LinkDeleted)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                Timber.tag("HomeVM").e(error, "deleteLink failed")
                sendEvent(HomeEvent.LinkDeleteFailed)
            } finally {
                updateState { copy(deletingLinkId = null) }
            }
        }
    }

    /** 어느 화면에서 삭제하거나 수정하든 홈의 목록에 같은 방식으로 반영합니다. */
    private fun observeLinkChanges() {
        viewModelScope.launch {
            linkuRepository.linkChanges.collect { change ->
                when (change) {
                    is LinkChange.Deleted -> onLinkDeleted(change.userLinkuId)
                    is LinkChange.Updated -> onLinkUpdated()
                }
            }
        }
    }

    /**
     * 삭제된 링크를 최근 링크와 추천 링크에서 바로 빼고, 바뀐 목록과 저장한 링크 수를 다시 조회합니다.
     *
     * @param userLinkuId 삭제된 사용자 링크 ID
     */
    private fun onLinkDeleted(userLinkuId: Long) {
        deletedLinkIds.update { ids -> ids + userLinkuId }
        updateState {
            copy(
                recentLinks = recentLinks.copy(
                    links = recentLinks.links.filterNot { link -> link.userLinkuId == userLinkuId },
                ),
            )
        }

        loadUserBasics()
        reloadRecentLinks()
        recommendationSourceFactory?.invalidate()
    }

    /** 링크를 수정하면 바뀐 제목과 분류가 보이도록 최근 링크와 추천 링크를 다시 조회합니다. */
    private fun onLinkUpdated() {
        reloadRecentLinks()
        recommendationSourceFactory?.invalidate()
    }

    /** 바뀌기 전에 시작한 조회의 결과가 남지 않도록 진행 중인 요청을 취소하고 새로 조회합니다. */
    private fun reloadRecentLinks() {
        recentLinksLoadJob?.cancel()
        recentLinksLoadJob = null
        loadRecentLinks()
    }

    private companion object {
        const val MIN_RECOMMENDATION_LINK_COUNT = 3L
        const val RECOMMENDATION_PAGE_SIZE = 5
        const val RECOMMENDATION_PREFETCH_DISTANCE = 2
    }
}

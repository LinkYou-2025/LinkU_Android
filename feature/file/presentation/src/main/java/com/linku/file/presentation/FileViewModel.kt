package com.linku.file.presentation

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import com.linku.core.domain.analytics.AnalyticsEvent
import com.linku.core.domain.analytics.ShareMethod
import com.linku.file.presentation.error.SameNameException
import com.linku.file.presentation.error.UserIdNullException
import com.linku.core.domain.model.AiArticle
import com.linku.core.domain.model.CategoryColorList
import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.file.domain.model.InvitationInfo
import com.linku.core.domain.model.LinkItemInfo
import com.linku.core.domain.model.LinkResultInfo
import com.linku.file.domain.model.OwnedSharedFolderInfo
import com.linku.file.domain.model.ParentFolderSort
import com.linku.file.domain.model.SharedFolderInfo
import com.linku.core.domain.repository.AIArticleRepository
import com.linku.core.domain.repository.CategoryRepository
import com.linku.file.domain.repository.FolderRepository
import com.linku.file.domain.repository.InvitationRepository
import com.linku.core.domain.repository.LinkuRepository
import com.linku.core.domain.repository.UserRepository
import com.linku.file.domain.usecase.AcceptSharedFolderInvitationResult
import com.linku.file.domain.usecase.AcceptSharedFolderInvitationUseCase
import com.linku.file.domain.usecase.GetFolderLinksUseCase
import com.linku.core.domain.analytics.AnalyticsLogger
import com.linku.core.domain.preference.AuthPreference
import com.linku.core.designsystem.category.toCategoryColorStyleMap
import com.linku.core.designsystem.theme.color.CategoryColorStyle
import com.linku.file.presentation.viewmodel.folder.state.SharedFolderScope
import com.linku.file.presentation.viewmodel.folder.state.SharedFolderTarget
import com.linku.file.presentation.viewmodel.shared.state.SharedFolderDetailState
import com.linku.file.presentation.viewmodel.shared.state.SharedFolderGroupsContent
import com.linku.file.presentation.viewmodel.shared.state.SharedFolderGroupsState
import com.linku.file.presentation.viewmodel.shared.state.SharedFolderLeaveState
import com.linku.file.presentation.viewmodel.shared.state.SharedFolderListState
import com.linku.file.presentation.viewmodel.shared.state.SharedFolderLoadState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import retrofit2.HttpException
import javax.inject.Inject
import timber.log.Timber

/**
 * 파일 화면에서 폴더, 링크, 공유 상태와 관련 비동기 작업을 관리하는 ViewModel입니다.
 *
 * @property acceptSharedFolderInvitationUseCase 초대 토큰을 사용해 공유 폴더 초대를 수락하고
 * 최신 공유 폴더 목록을 함께 반환하는 UseCase입니다.
 * @property getFolderLinksUseCase 선택한 소분류 폴더의 링크를 커서 Paging 스트림으로 조회합니다.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FileViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository,
    private val folderRepository: FolderRepository,
    private val invitationRepository: InvitationRepository,
    private val userRepository: UserRepository,
    private val authPreference: AuthPreference,

    private val linkuRepository: LinkuRepository,

    private val aiArticleRepository: AIArticleRepository,
    private val acceptSharedFolderInvitationUseCase: AcceptSharedFolderInvitationUseCase,
    private val getFolderLinksUseCase: GetFolderLinksUseCase,
    private val analyticsLogger: AnalyticsLogger,
) : ViewModel() {

    // ---------- field ----------
    // *닉네임*
    private val _nickname = MutableStateFlow<String?>(null)
    val nickname: StateFlow<String?> = _nickname.asStateFlow()

    // 공유 폴더 리스트
    private val _sharedTopFolders = MutableStateFlow<List<SharedFolderInfo>>(emptyList())
    val sharedTopFolders: StateFlow<List<SharedFolderInfo>> = _sharedTopFolders.asStateFlow()

    private val _sharedBottomFolders = MutableStateFlow<List<FolderSimpleInfo>>(emptyList())
    val sharedBottomFolders: StateFlow<List<FolderSimpleInfo>> = _sharedBottomFolders.asStateFlow()

    private val _sharedFolderGroupsState = MutableStateFlow<SharedFolderGroupsState>(
        SharedFolderLoadState.Initial,
    )
    val sharedFolderGroupsState: StateFlow<SharedFolderGroupsState> =
        _sharedFolderGroupsState.asStateFlow()

    private val _sharedFolderListState = MutableStateFlow<SharedFolderListState>(
        SharedFolderLoadState.Initial,
    )
    val sharedFolderListState: StateFlow<SharedFolderListState> =
        _sharedFolderListState.asStateFlow()

    private val _sharedFolderDetailState = MutableStateFlow<SharedFolderDetailState>(
        SharedFolderLoadState.Initial,
    )
    val sharedFolderDetailState: StateFlow<SharedFolderDetailState> =
        _sharedFolderDetailState.asStateFlow()

    private val _sharedFolderLeaveState = MutableStateFlow<SharedFolderLeaveState>(
        SharedFolderLeaveState.Idle,
    )
    val sharedFolderLeaveState: StateFlow<SharedFolderLeaveState> =
        _sharedFolderLeaveState.asStateFlow()

    private val _invitationInfo = MutableStateFlow<InvitationInfo?>(null)
    val invitationInfo: StateFlow<InvitationInfo?> = _invitationInfo.asStateFlow()

    // 카테고리 리스트
    private val _categoryList = MutableStateFlow<List<CategoryColorList>>(emptyList())
    val categoryList: StateFlow<List<CategoryColorList>> = _categoryList.asStateFlow()

    // 색깔 리스트
    private val _categoryColorMap = MutableStateFlow<Map<String, CategoryColorStyle>>(emptyMap())
    val categoryColorMap: StateFlow<Map<String, CategoryColorStyle>> = _categoryColorMap.asStateFlow()

    // 내 폴더 트리
    private val _folderTree = MutableStateFlow<List<FolderSimpleInfo>>(emptyList())
    val folderTree: StateFlow<List<FolderSimpleInfo>> = _folderTree.asStateFlow()

    // 상위 폴더 리스트
    private val _parentFolders = MutableStateFlow<List<FolderSimpleInfo>>(emptyList())

    /** 서버가 정렬한 순서를 각 그룹 안에서 유지하면서 북마크 폴더를 먼저 노출합니다. */
    val parentFolders: StateFlow<List<FolderSimpleInfo>> =
        _parentFolders.asStateFlow()
            .map { list ->
                list.sortedByDescending { it.isBookmarked }
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )

    private val _parentFolderSort = MutableStateFlow(ParentFolderSort.NAME)

    /** 현재 상위 폴더 목록과 기기에 적용된 정렬 기준입니다. */
    val parentFolderSort: StateFlow<ParentFolderSort> = _parentFolderSort.asStateFlow()

    // 하위 폴더 리스트
    private val _subFolders = MutableStateFlow<List<FolderSimpleInfo>>(emptyList())
    val subFolders: StateFlow<List<FolderSimpleInfo>> = _subFolders.asStateFlow()

    private val _shareBottomSheetSubFolders = MutableStateFlow<List<FolderSimpleInfo>>(emptyList())
    val shareBottomSheetSubFolders: StateFlow<List<FolderSimpleInfo>> = _shareBottomSheetSubFolders.asStateFlow()

    // 하위 폴더 요청 커서
    private val _subFoldersCursor = MutableStateFlow<String?>(null)
    val subFoldersCursor: StateFlow<String?> = _subFoldersCursor.asStateFlow()

    /** 폴더 ID가 같아도 재진입과 명시적 갱신을 새 Pager 요청으로 구분하는 조회 조건입니다. */
    internal data class FolderLinksRequest(
        val folderId: Long,
        val generation: Long,
    )

    private val _folderLinksRequest = MutableStateFlow<FolderLinksRequest?>(null)

    /** 화면의 탐색 폴더와 실제 Paging 요청 대상을 대조하기 위한 현재 조회 조건입니다. */
    internal val folderLinksRequest: StateFlow<FolderLinksRequest?> =
        _folderLinksRequest.asStateFlow()

    /** 서버에서 삭제된 링크가 Paging 새로고침 실패로 다시 노출되지 않게 하는 세션 오버레이입니다. */
    private val _deletedFolderLinkIds = MutableStateFlow<Set<Long>>(emptySet())

    /** 분류 성공 직후 서버 재조회 결과와 무관하게 대상 폴더에 표시할 링크 오버레이입니다. */
    private val _categorizedFolderLinks =
        MutableStateFlow<Map<Long, List<LinkItemInfo>>>(emptyMap())

    /** 서버 페이지에서 확인되기 전까지 UI가 먼저 표시할 폴더별 분류 성공 링크입니다. */
    internal val categorizedFolderLinks: StateFlow<Map<Long, List<LinkItemInfo>>> =
        _categorizedFolderLinks.asStateFlow()

    /**
     * 삭제 오버레이 변경으로 동일한 원본 PagingData가 다시 제출되어도 페이지 이벤트를 안전하게
     * 재수집할 수 있도록 Pager 스트림을 먼저 캐시합니다.
     */
    private val pagedFolderLinks: Flow<PagingData<LinkItemInfo>> =
        _folderLinksRequest
            .flatMapLatest { request ->
                request?.let { getFolderLinksUseCase(it.folderId) }
                    ?: flowOf(PagingData.empty())
            }
            .cachedIn(viewModelScope)

    /**
     * 현재 선택한 하위 폴더의 분류 링크 Paging 스트림입니다.
     *
     * 폴더 또는 [FolderLinksRequest.generation]이 바뀌면 이전 Pager 수집을 취소합니다. 조회 대상이
     * 없을 때는 빈 PagingData를 내보냅니다. 삭제 성공 ID는 이후 서버 페이지에서도 걸러
     * 새로고침 실패 시 삭제된 카드가 다시 나타나지 않게 합니다. 분류 성공 항목은
     * [categorizedFolderLinks]를 통해 UI가 서버 응답과 조정합니다.
     */
    val links: Flow<PagingData<LinkItemInfo>> =
        combine(
            pagedFolderLinks,
            _deletedFolderLinkIds,
        ) { pagingData, deletedIds ->
            pagingData.filter { link ->
                link.userLinkuId !in deletedIds
            }
        }.cachedIn(viewModelScope)

    // 분류되지않은 링크 리스트
    private val _notCategorizationLinks = MutableStateFlow<List<LinkItemInfo>>(emptyList())
    val notCategorizationLinks: StateFlow<List<LinkItemInfo>> = _notCategorizationLinks.asStateFlow()

    // 누른 링크 정보
    private val _linkDetail = MutableStateFlow<LinkResultInfo?>(null)
    val linkDetail: StateFlow<LinkResultInfo?> = _linkDetail.asStateFlow()

    private val _aiArticleDetail = MutableStateFlow<AiArticle?>(null)
    val aiArticleDetail: StateFlow<AiArticle?> = _aiArticleDetail.asStateFlow()

    // 로딩/에러 상태
    private val _loadingCount = MutableStateFlow(0)

    fun startLoading() {
        _loadingCount.update { it + 1 }
    }

    fun stopLoading() {
        _loadingCount.update { count -> (count - 1).coerceAtLeast(0) }
    }

    // 로딩중
    private val _loading = _loadingCount
        .map { it > 0 } // 카운트가 0보다 크면 true
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val loading: StateFlow<Boolean> = _loading

    // 에러 메시지
    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    // ==== [로딩 상태: 상세/AI 분리] ====
    private val _isLoadingLinkDetail = MutableStateFlow(false)
    val isLoadingLinkDetail: StateFlow<Boolean> = _isLoadingLinkDetail.asStateFlow()

    private val _isLoadingAiArticle = MutableStateFlow(false)
    val isLoadingAiArticle: StateFlow<Boolean> = _isLoadingAiArticle.asStateFlow()

    // ==== [AI 진행률] ====
    private val _aiProgress = MutableStateFlow(0f)
    val aiProgress: StateFlow<Float> = _aiProgress.asStateFlow()

    private var aiJob: Job? = null
    private var aiProgressJob: Job? = null

    /** 새 공유 바텀시트 조회가 시작될 때 이전 폴더 트리 응답이 상태를 덮지 않도록 추적합니다. */
    private var folderTreeLoadJob: Job? = null

    /** 새 링크 생성 요청이 시작될 때 이전 결과가 현재 바텀시트 상태를 덮지 않도록 추적합니다. */
    private var invitationLinkCreateJob: Job? = null

    /** 진행 중인 상위 폴더 정렬 조회 작업입니다. */
    private var parentFoldersLoadJob: Job? = null

    /** 화면에 적용된 정렬 기준을 순서대로 저장하는 작업입니다. */
    private var parentFolderSortSaveJob: Job? = null

    /** 연속 선택 시 마지막으로 요청된 정렬 기준입니다. */
    private var requestedParentFolderSort = ParentFolderSort.NAME

    /** DataStore에 마지막으로 기록된 정렬 기준입니다. */
    private var persistedParentFolderSort = ParentFolderSort.NAME

    /**
     * 현재 진행 중인 공유 폴더 초대 수락 요청입니다.
     *
     * 새 요청이 시작되거나 공유 폴더 상태가 초기화되면 기존 요청을 취소하기 위해 사용합니다.
     */
    private var receiveSharedFolderInvitationJob: Deferred<AcceptSharedFolderInvitationResult>? = null

    private var sharedFolderGroupsJob: Job? = null
    private var sharedFolderListJob: Job? = null
    private var sharedFolderDetailJob: Job? = null
    private var sharedFolderLeaveJob: Job? = null
    // ---------- field ----------

    // ==== [AI 요약 호출] ====
    fun loadAiArticle(userLinkuId: Long) {
        Timber.tag("FileVM").d("loadAiArticle 진입: userLinkuId=$userLinkuId, 현재 isLoading=${_isLoadingAiArticle.value}")
        if (_isLoadingAiArticle.value) {
            Timber.tag("FileVM").d("이미 로딩중 → 리턴")
            return
        }

        _isLoadingAiArticle.value = true
        _aiProgress.value = 0.1f

        // 진행률 타이머 (0.85f까지 서서히 상승)
        aiProgressJob?.cancel()
        aiProgressJob = viewModelScope.launch {
            val cap = 0.85f
            while (isActive && _aiProgress.value < cap) {
                delay(100)
                _aiProgress.value = (_aiProgress.value + 0.02f).coerceAtMost(cap)
            }
        }

        aiJob?.cancel()
        aiJob = viewModelScope.launch {
            runCatching { aiArticleRepository.getAiArticle(userLinkuId) }
                .onSuccess { article ->
                    Timber.tag("FileVM").d("AI API 성공: $article")
                    _aiArticleDetail.value = article
                }
                .onFailure { e ->
                    Timber.tag("FileVM").e(e, "AI API 실패")
                    _aiArticleDetail.value = null
                    _errorMessage.value = e.message
                }

            // 완료 처리
            aiProgressJob?.cancel()
            _aiProgress.value = 1f
            _isLoadingAiArticle.value = false

            // 100% 잠깐 보여준 뒤 초기화(선택)
            launch {
                delay(300)
                _aiProgress.value = 0f
            }
        }
    }

    // ==== [AI 작업 취소] ====
    fun cancelAiArticleJob() {
        Timber.tag("FileVM").d("cancelAiArticleJob 호출")
        aiJob?.cancel()
        aiProgressJob?.cancel()
        _isLoadingAiArticle.value = false
        _aiProgress.value = 0f
    }

    // ==== [링크 수정] ====
    private var isUpdatingLink = false
    fun updateLink(
        title: String,
        memo: String?,
        categoryId: Long?,
        emotionId: Long?,
        situationId: Long? = null,  // TODO: 도메인 모델과 DTO 수정하면서 상황이 추가가 되어 넣었습니다. 지민님께서 확인 후 수정 부탁드립니다.
        onSucceed: (LinkResultInfo) -> Unit = {},
        onFailed: (Throwable) -> Unit = {},
    ) {
        val current = _linkDetail.value ?: run {
            onFailed(IllegalStateException("링크 상세가 없습니다."))
            return
        }
        if (isUpdatingLink) return

        val fixedUserLinkuId = current.userLinkuId

        viewModelScope.launch {
            isUpdatingLink = true
            try {
                val updated = linkuRepository.updateLink(
                    userLinkuId = fixedUserLinkuId,
                    image = null,
                    memo = memo,
                    emotionId = emotionId ?: current.emotionId,
                    situationId = situationId ?: current.situationId,
                    categoryId = categoryId ?: current.categoryId,
                    title = title.ifBlank { current.title },
                )
                _linkDetail.value = updated
                onSucceed(updated)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                onFailed(e)
                _errorMessage.value = e.message
            } finally {
                isUpdatingLink = false
            }
        }
    }

    // ---------- get method ----------
    fun setLinkDetail(userLinkuId: Long){
        Timber.tag("FileViewModel").d("setLinkDetail")

        viewModelScope.launch {
            Timber.tag("FileViewModel").d("setLinkDetail launch")

            startLoading()
            _errorMessage.value = null

            try {
                Timber.tag("FileViewModel").d("상세 요청 -> userLinkuId = $userLinkuId")

                // 상세만 로드 (AI 자동 호출 제거)
                val detail = linkuRepository.getLinkDetail(userLinkuId)
                Timber.tag("FileViewModel").d("상세 응답 -> $detail")
                _linkDetail.value = detail

                // 이전 AI 결과는 초기화 (버튼 눌렀을 때만 따로 호출)
                _aiArticleDetail.value = null

            } catch (e: Exception) {
                Timber.tag("FileViewModel").e(e, "상세 조회 실패")
                _linkDetail.value = null
                _errorMessage.value = e.message
            } finally {
                Timber.tag("FileViewModel").d("setLinkDetail finally")
                stopLoading()
            }
        }
        Timber.tag("FileViewModel").d("setLinkDetail return")
    }

    // 유저 닉네임 가져오기
    fun loadNickname() {
        Timber.tag("FileViewModel").d("loadNickname")

        viewModelScope.launch {
            Timber.tag("FileViewModel").d("loadNickname launch")

            startLoading()
            _errorMessage.value = null

            try{
                val userId = authPreference.getUserId() ?: throw UserIdNullException()

                val userInfo = userRepository.getUserInfo(userId).getOrThrow()
                _nickname.value = userInfo.nickname
            }catch (e: Exception){
                Timber.tag("FileViewModel").d(e, "loadNickname catch")

                _errorMessage.value = e.message
            }finally {
                Timber.tag("FileViewModel").d("loadNickname finally")

                stopLoading()
            }

            Timber.tag("FileViewModel").d("loadNickname end")
        }
        Timber.tag("FileViewModel").d("loadNickname return")
    }

    /**
     * 선택한 서버 정렬 쿼리로 상위 폴더를 조회해 화면 목록을 교체합니다.
     *
     * @param sort 조회에 적용할 상위 폴더 정렬 기준입니다.
     * @return 목록 교체에 성공했으면 `true`, 기존 목록을 유지했으면 `false`입니다.
     * @throws CancellationException 더 최신 정렬 요청으로 현재 조회가 취소된 경우 발생합니다.
     */
    private suspend fun loadParentFolders(sort: ParentFolderSort): Boolean {
        Timber.tag("FileViewModel").d("loadParentFolders sort: ${sort.query}")

        startLoading()
        _errorMessage.value = null

        try {
            val folders = folderRepository.getParentFoldersBySort(sort)
            currentCoroutineContext().ensureActive()
            _parentFolders.value = folders
            return true
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.tag("FileViewModel").e(e, "loadParentFolders catch")
            _errorMessage.value = e.message
            return false
        } finally {
            stopLoading()
        }
    }

    /**
     * 파일 화면 진입 시 기기에 저장된 정렬 기준을 먼저 읽고 상위 폴더를 조회합니다.
     *
     * 저장값을 읽기 전에 기본 정렬로 요청하지 않으므로 화면 진입마다 API는 한 번만 호출됩니다.
     */
    fun loadParentFoldersBySavedSort() {
        val pendingSaveJob = parentFolderSortSaveJob
        parentFoldersLoadJob?.cancel()
        parentFoldersLoadJob = viewModelScope.launch {
            try {
                pendingSaveJob?.join()
                val savedSort = folderRepository.parentFolderSort.first()
                persistedParentFolderSort = savedSort
                requestedParentFolderSort = savedSort
                if (loadParentFolders(savedSort)) {
                    _parentFolderSort.value = savedSort
                } else if (requestedParentFolderSort == savedSort) {
                    requestedParentFolderSort = _parentFolderSort.value
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.tag("FileViewModel").e(e, "loadParentFoldersBySavedSort catch")
                _errorMessage.value = e.message
            }
        }
    }

    /**
     * 화면에 적용된 정렬 기준을 이전 저장 작업 다음에 이어서 기기에 기록합니다.
     *
     * 네트워크 요청과 저장 작업의 생명주기를 분리해 이후 요청이 실패하더라도 이미 적용된
     * 정렬 기준의 저장이 취소되지 않도록 합니다.
     *
     * @param sort 화면 목록에 성공적으로 적용된 정렬 기준입니다.
     */
    private fun persistParentFolderSort(sort: ParentFolderSort) {
        val previousSaveJob = parentFolderSortSaveJob
        parentFolderSortSaveJob = viewModelScope.launch {
            previousSaveJob?.join()

            try {
                folderRepository.setParentFolderSort(sort)
                persistedParentFolderSort = sort
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.tag("FileViewModel").e(e, "persistParentFolderSort catch")
                if (
                    _parentFolderSort.value == sort &&
                    requestedParentFolderSort == sort
                ) {
                    _errorMessage.value = e.message
                }
            }
        }
    }

    /**
     * 선택한 기준으로 상위 폴더를 조회하고, 성공한 기준을 기기에 저장합니다.
     *
     * API 요청이 실패하면 기존 목록과 적용 중인 정렬 표시는 유지합니다. 새 선택이 들어오면
     * 진행 중인 이전 요청을 취소해 오래된 응답이 화면 상태를 덮어쓰지 않도록 합니다.
     *
     * @param sort 사용자가 선택한 상위 폴더 정렬 기준입니다.
     */
    fun updateParentFolderSort(sort: ParentFolderSort) {
        if (sort == _parentFolderSort.value) {
            if (sort != requestedParentFolderSort) {
                requestedParentFolderSort = sort
                parentFoldersLoadJob?.cancel()
            }
            if (
                sort != persistedParentFolderSort &&
                parentFolderSortSaveJob?.isActive != true
            ) {
                parentFoldersLoadJob?.cancel()
                _errorMessage.value = null
                persistParentFolderSort(sort)
            }
            return
        }

        if (sort == requestedParentFolderSort) return

        requestedParentFolderSort = sort
        parentFoldersLoadJob?.cancel()

        parentFoldersLoadJob = viewModelScope.launch {
            if (loadParentFolders(sort)) {
                _parentFolderSort.value = sort
                persistParentFolderSort(sort)
            } else if (requestedParentFolderSort == sort) {
                requestedParentFolderSort = _parentFolderSort.value
            }
        }
    }

    // 중분류 전체 불러오기
    fun getParentfolders() {
        Timber.tag("FileViewModel").d("getParentfolders")

        viewModelScope.launch {
            Timber.tag("FileViewModel").d("getParentfolders launch")

            startLoading()
            _errorMessage.value = null

            try {
                Timber.tag("FileViewModel").d("getParentfolders try")

                val result = folderRepository.getParentfolders()

                Timber.tag("FileViewModel").d("getParentfolders try result: $result")

                _parentFolders.value = result

            } catch (e: Exception) {
                Timber.tag("FileViewModel").d(e, "getParentfolders catch")

                _errorMessage.value = e.message

            } finally {
                Timber.tag("FileViewModel").d("getParentfolders finally")

                stopLoading()

            }

            Timber.tag("FileViewModel").d("getParentfolders end")
        }
        Timber.tag("FileViewModel").d("getParentfolders return")
    }

    // 중분류 색상 리스트 불러오기
    fun getCategoryColor(){
        Timber.tag("FileViewModel").d("getCategoryColor")

        viewModelScope.launch {
            Timber.tag("FileViewModel").d("getCategoryColor launch")

            startLoading()
            _errorMessage.value = null

            try {
                Timber.tag("FileViewModel").d("getCategoryColor try")

                _categoryColorMap.value = categoryRepository.getCategoryColor().toCategoryColorStyleMap()

                Timber.tag("FileViewModel").d("getCategoryColor try result: ${_categoryColorMap.value}")

            }catch (e: Exception){
                Timber.tag("FileViewModel").d(e, "getCategoryColor catch")

                _errorMessage.value = e.message
            }finally {
                Timber.tag("FileViewModel").d("getCategoryColor finally")

                stopLoading()
            }
        }

        Timber.tag("FileViewModel").d("getCategoryColor return")
    }

    // 하위 폴더 전체 불러오기
    fun getSubfolders(parentFolderId: Long) {
        Timber.tag("FileViewModel").d("getSubfolders")

        viewModelScope.launch {
            Timber.tag("FileViewModel").d("getSubfolders launch")

            startLoading()
            _errorMessage.value = null

            try {
                Timber.tag("FileViewModel").d("getSubfolders try")

                val result = folderRepository.getSubfolders(parentFolderId)

                Timber.tag("FileViewModel").d("getSubfolders try result: $result")

                _subFolders.value = result

            } catch (e: Exception) {
                Timber.tag("FileViewModel").d(e, "getSubfolders catch")

                _errorMessage.value = e.message

            } finally {
                Timber.tag("FileViewModel").d("getSubfolders finally")

                stopLoading()
            }
        }
        Timber.tag("FileViewModel").d("getSubfolders return")
    }

    /**
     * 선택한 하위 폴더의 링크 Pager를 첫 커서부터 새로 시작합니다.
     *
     * 동일한 폴더에 다시 진입해도 [FolderLinksRequest.generation]을 증가시켜 서버의 최신 첫
     * 페이지를 조회합니다. 실제 로딩·오류 상태는 Paging 스트림이 소유합니다.
     */
    fun getLinks(folderId: Long) {
        _folderLinksRequest.update { current ->
            FolderLinksRequest(
                folderId = folderId,
                generation = (current?.generation ?: 0L) + 1L,
            )
        }
    }

    /**
     * [folderId]가 현재 표시 중인 폴더일 때만 새 Pager를 생성합니다.
     *
     * 삭제나 분류 요청 도중 사용자가 다른 폴더로 이동했을 경우, 완료가 늦은 이전 작업이 현재
     * 화면의 Pager를 불필요하게 교체하지 않도록 폴더 ID를 함께 검사합니다.
     */
    fun refreshLinks(folderId: Long) {
        _folderLinksRequest.update { current ->
            if (current?.folderId == folderId) {
                current.copy(generation = current.generation + 1L)
            } else {
                current
            }
        }
    }

    /**
     * 서버 페이지에 도착한 링크는 optimistic 분류 목록에서 제거합니다.
     *
     * 이후 렌더링은 서버 모델과 서버 정렬 순서를 사용합니다. 다른 폴더의 이전 snapshot을 현재
     * 폴더 데이터로 오인하지 않도록 호출자는 snapshot 소속을 먼저 확인해야 합니다.
     */
    internal fun reconcileCategorizedFolderLinks(
        folderId: Long,
        loadedLinkIds: Set<Long>,
    ) {
        if (loadedLinkIds.isEmpty()) return

        _categorizedFolderLinks.update { linksByFolder ->
            val currentLinks = linksByFolder[folderId].orEmpty()
            val remainingLinks = currentLinks.filterNot { link ->
                link.userLinkuId in loadedLinkIds
            }

            when {
                remainingLinks.size == currentLinks.size -> linksByFolder
                remainingLinks.isEmpty() -> linksByFolder - folderId
                else -> linksByFolder + (folderId to remainingLinks)
            }
        }
    }

    // 링크, 폴더 불러오기
    fun getFoldersAndNotCategorizationLinks(folderId: Long) {
        Timber.tag("FileViewModel").d("getNotCategorizationLinks")

        viewModelScope.launch {
            Timber.tag("FileViewModel").d("getNotCategorizationLinks launch")

            startLoading()
            _errorMessage.value = null

            try {
                Timber.tag("FileViewModel").d("getNotCategorizationLinks try")

                _subFoldersCursor.value = folderRepository.getLinksFolders(
                    folderId = folderId,
                    limit = null,
                    cursor = _subFoldersCursor.value,
                    onGetFolders = { list -> _subFolders.value = list.map { it.copy() } },
                    onGetLinks = { list -> _notCategorizationLinks.value = list.map { it.copy() } }
                )

                Timber.tag("FileViewModel").d("getNotCategorizationLinks try result: ${_subFolders.value}")

                Timber.tag("FileViewModel").d("getNotCategorizationLinks try result: ${_notCategorizationLinks.value}")

            } catch (e: Exception) {
                Timber.tag("FileViewModel").d(e, "getNotCategorizationLinks catch")

                _errorMessage.value = e.message

            } finally {
                Timber.tag("FileViewModel").d("getNotCategorizationLinks finally")

                stopLoading()
            }
        }
        Timber.tag("FileViewModel").d("getNotCategorizationLinks return")
    }

    /**
     * 소유 공유폴더와 공유받은 사용자 그룹을 서로 다른 API에서 함께 조회합니다.
     *
     * 두 결과가 모두 비어도 `나의 폴더` 그룹 진입점은 항상 존재하므로 성공 상태는
     * [SharedFolderLoadState.Content]로 유지합니다.
     */
    fun loadSharedFolderGroups() {
        sharedFolderGroupsJob?.cancel()
        sharedFolderGroupsJob = viewModelScope.launch {
            _sharedFolderGroupsState.value = SharedFolderLoadState.Loading
            try {
                val content = coroutineScope {
                    val ownedFolders = async { folderRepository.getOwnedSharedFolders() }
                    val receivedGroups = async { folderRepository.getSharedFolders() }
                    SharedFolderGroupsContent(
                        ownedFolders = ownedFolders.await(),
                        receivedGroups = receivedGroups.await(),
                    )
                }
                _sharedTopFolders.value = content.receivedGroups
                _sharedFolderGroupsState.value = SharedFolderLoadState.Content(content)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _sharedFolderGroupsState.value = SharedFolderLoadState.Error(e.message)
            }
        }
    }

    /** 선택한 소유 관계에 해당하는 공유폴더 목록을 서버에서 다시 조회합니다. */
    fun loadSharedFolderList(scope: SharedFolderScope) {
        sharedFolderListJob?.cancel()
        sharedFolderListJob = viewModelScope.launch {
            _sharedFolderListState.value = SharedFolderLoadState.Loading
            try {
                applySharedFolderList(fetchSharedFolderList(scope))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _sharedFolderListState.value = SharedFolderLoadState.Error(e.message)
            }
        }
    }

    /** 공유 상세의 링크를 개인 링크 목록과 분리된 상태로 조회합니다. */
    fun loadSharedFolderDetail(target: SharedFolderTarget) {
        sharedFolderDetailJob?.cancel()
        sharedFolderDetailJob = viewModelScope.launch {
            _sharedFolderDetailState.value = SharedFolderLoadState.Loading
            try {
                var loadedLinks = emptyList<LinkItemInfo>()
                folderRepository.getLinksFolders(
                    folderId = target.folderId,
                    limit = null,
                    cursor = null,
                    onGetFolders = {},
                    onGetLinks = { loadedLinks = it },
                )
                _sharedFolderDetailState.value = if (loadedLinks.isEmpty()) {
                    SharedFolderLoadState.Empty
                } else {
                    SharedFolderLoadState.Content(loadedLinks)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _sharedFolderDetailState.value = SharedFolderLoadState.Error(e.message)
            }
        }
    }

    /**
     * 현재 범위에 맞는 API를 한 번만 호출하고, 성공하면 같은 범위 목록을 재조회합니다.
     *
     * API 성공 뒤 재조회만 실패한 경우에는 대상이 제거된 낙관적 목록을 보존하고 별도 결과로
     * 전달합니다. [CancellationException]은 실패 상태로 변환하지 않습니다.
     */
    fun leaveSharedFolder(
        scope: SharedFolderScope,
        target: SharedFolderTarget,
    ) {
        if (_sharedFolderLeaveState.value is SharedFolderLeaveState.InProgress) return

        _sharedFolderLeaveState.value = SharedFolderLeaveState.InProgress(scope, target)
        sharedFolderLeaveJob = viewModelScope.launch {
            try {
                when (scope) {
                    SharedFolderScope.SharedByMe ->
                        folderRepository.leaveOwnedSharedFolder(target.folderId)
                    is SharedFolderScope.SharedWithMeBy ->
                        folderRepository.leaveReceivedSharedFolder(target.folderId)
                }

                removeSharedFolderOptimistically(target.folderId)

                try {
                    val refreshedFolders = fetchSharedFolderList(scope)
                    check(refreshedFolders.none { it.folderId == target.folderId }) {
                        "나가기 후 재조회 목록에 대상 폴더가 남아 있습니다: ${target.folderId}"
                    }
                    applySharedFolderList(refreshedFolders)
                    _sharedFolderLeaveState.value = SharedFolderLeaveState.Succeeded(scope, target)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _sharedFolderLeaveState.value =
                        SharedFolderLeaveState.SucceededButRefreshFailed(
                            scope = scope,
                            target = target,
                            message = e.message,
                        )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _sharedFolderLeaveState.value = SharedFolderLeaveState.Failed(
                    scope = scope,
                    target = target,
                    message = e.message,
                )
            }
        }
    }

    fun consumeSharedFolderLeaveState() {
        if (_sharedFolderLeaveState.value !is SharedFolderLeaveState.InProgress) {
            _sharedFolderLeaveState.value = SharedFolderLeaveState.Idle
        }
    }

    private suspend fun fetchSharedFolderList(
        scope: SharedFolderScope,
    ): List<FolderSimpleInfo> = when (scope) {
        SharedFolderScope.SharedByMe -> folderRepository.getOwnedSharedFolders().map {
            it.toFolderSimpleInfo()
        }
        is SharedFolderScope.SharedWithMeBy -> folderRepository.getSharedFolders()
            .firstOrNull { it.userId == scope.ownerUserId }
            ?.folders
            .orEmpty()
    }

    private fun OwnedSharedFolderInfo.toFolderSimpleInfo() = FolderSimpleInfo(
        folderId = folderId,
        folderName = folderName,
        parentFolderId = 0L,
        isBookmarked = false,
        isSharing = "SHARED",
    )

    private fun applySharedFolderList(folders: List<FolderSimpleInfo>) {
        _sharedBottomFolders.value = folders
        _sharedFolderListState.value = if (folders.isEmpty()) {
            SharedFolderLoadState.Empty
        } else {
            SharedFolderLoadState.Content(folders)
        }
    }

    private fun removeSharedFolderOptimistically(folderId: Long) {
        val current = _sharedFolderListState.value
        if (current is SharedFolderLoadState.Content) {
            applySharedFolderList(current.value.filterNot { it.folderId == folderId })
        }
    }

    fun resetSharedFolderState() {
        cancelShareBottomSheetSession()
        receiveSharedFolderInvitationJob?.cancel()
        receiveSharedFolderInvitationJob = null
        sharedFolderGroupsJob?.cancel()
        sharedFolderGroupsJob = null
        sharedFolderListJob?.cancel()
        sharedFolderListJob = null
        sharedFolderDetailJob?.cancel()
        sharedFolderDetailJob = null
        sharedFolderLeaveJob?.cancel()
        sharedFolderLeaveJob = null
        _sharedTopFolders.value = emptyList()
        _sharedBottomFolders.value = emptyList()
        _sharedFolderGroupsState.value = SharedFolderLoadState.Initial
        _sharedFolderListState.value = SharedFolderLoadState.Initial
        _sharedFolderDetailState.value = SharedFolderLoadState.Initial
        _sharedFolderLeaveState.value = SharedFolderLeaveState.Idle
        _invitationInfo.value = null
        _folderLinksRequest.value = null
        _deletedFolderLinkIds.value = emptySet()
        _categorizedFolderLinks.value = emptyMap()
        _notCategorizationLinks.value = emptyList()
        _subFoldersCursor.value = null
        _errorMessage.value = null
    }

    /**
     * 공유 바텀시트에 표시할 내 폴더 트리를 갱신합니다.
     *
     * 조회 진행·실패 상태는 이 요청을 시작한 바텀시트가 표시하므로 파일 화면 전체의 로딩·오류
     * 상태는 변경하지 않습니다. 요청 생명주기만 [viewModelScope]이 소유합니다.
     *
     * @param onSuccess 폴더 트리 갱신이 완료되었을 때 결과와 함께 호출되는 콜백입니다.
     * @param onFailure 폴더 트리 조회가 실패했을 때 원인과 함께 호출되는 콜백입니다.
     */
    fun getFolderTree(
        onSuccess: (List<FolderSimpleInfo>) -> Unit,
        onFailure: (Throwable) -> Unit,
    ) {
        Timber.tag("FileViewModel").d("getFolderTree")

        folderTreeLoadJob?.cancel()
        val request = viewModelScope.launch {
            Timber.tag("FileViewModel").d("getFolderTree launch")

            try {
                Timber.tag("FileViewModel").d("getFolderTree try")

                val loadedFolderTree = folderRepository.getMyFolderTree()
                _folderTree.value = loadedFolderTree
                onSuccess(loadedFolderTree)

                Timber.tag("FileViewModel").d("getFolderTree try result: ${folderTree.value}")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.tag("FileViewModel").d(e, "getFolderTree catch")
                onFailure(e)
            }
        }
        folderTreeLoadJob = request
        request.invokeOnCompletion {
            if (folderTreeLoadJob === request) {
                folderTreeLoadJob = null
            }
        }
        Timber.tag("FileViewModel").d("getFolderTree return")
    }
    // ---------- get method ----------

    // ---------- fetch method ----------
    // 외부로 소분류 폴더들을 반환하는 메소드
    fun fetchSubfolders(parentFolderId: Long){
        Timber.tag("FileViewModel").d("fetchSubfolders")

        viewModelScope.launch {
            Timber.tag("FileViewModel").d("fetchSubfolders launch")

            startLoading()
            _errorMessage.value = null

            try {
                Timber.tag("FileViewModel").d("fetchSubfolders try")

                _shareBottomSheetSubFolders.value = folderRepository.getSubfolders(parentFolderId)

                Timber.tag("FileViewModel").d("fetchSubfolders try result: $_shareBottomSheetSubFolders")

            }catch (e: Exception){
                Timber.tag("FileViewModel").d(e, "fetchSubfolders catch")

                _errorMessage.value = e.message
            }
            finally {
                Timber.tag("FileViewModel").d("fetchSubfolders finally")

                stopLoading()
            }
        }
        Timber.tag("FileViewModel").d("fetchSubfolders return")
    }
    // ---------- fetch method ----------

    // ---------- create method ----------
    // 소분류 생성
    fun createSubfolder(
        parentFolderId: Long,
        folderName: String
    ) = viewModelScope.async {
        Timber.tag("FileViewModel").d("createSubfolderAsync start")

        startLoading()
        _errorMessage.value = null

        try {
            val normalized = folderName.trim()
            require(normalized.isNotEmpty()) { "폴더 이름은 비어 있을 수 없습니다." }

            // 1) 로컬 선제 중복 체크 (같은 부모 폴더 내에서만 비교)
            val snapshot = _subFolders.value
            if (snapshot.any {
                    it.parentFolderId == parentFolderId &&
                            it.folderName.equals(normalized, ignoreCase = true)
                }) {
                throw SameNameException()
            }

            // 2) 서버 생성 (여기서 409 가능)
            val created = folderRepository.createSubfolder(parentFolderId, normalized)

            // 3) 로컬 상태 반영 (원자적 업데이트)
            val newFolder = FolderSimpleInfo(
                folderId = created.folderId,
                folderName = created.folderName,
                parentFolderId = created.parentFolderId,
                isBookmarked = false
            )

            _subFolders.update { list -> list + newFolder }

            Timber.tag("FileViewModel").d("createSubfolderAsync success: $newFolder")

            // Unit 반환 → await() 성공 시 아무 것도 안 던짐
        } catch (e: SameNameException) {
            Timber.tag("FileViewModel").d(e, "createSubfolderAsync SameName")
            // ✅ 로컬 중복은 호출자가 처리하게 전파
            throw e

        } catch (e: HttpException) {
            Timber.tag("FileViewModel").d(e, "createSubfolderAsync HttpException: code=${e.code()}")
            if (e.code() == 409) {
                // ✅ 409만 상위로 전파 → 호출자가 await()에서 잡음
                throw e
            } else {
                // 그 외 HTTP 에러는 내부 처리
                _errorMessage.value = e.message()
            }

        } catch (e: Exception) {
            Timber.tag("FileViewModel").d(e, "createSubfolderAsync Exception")
            _errorMessage.value = e.message

        } finally {
            stopLoading()
            Timber.tag("FileViewModel").d("createSubfolderAsync finally")
        }
    }
    // ---------- create method ----------

    // ---------- update method ----------
    /**
     * 중분류 폴더의 대표 색상을 수정합니다.
     *
     * @param onFinished 성공 또는 실패로 요청 처리가 끝난 뒤 호출되는 완료 콜백입니다.
     */
    fun updateCategoryColor(
        categoryName: String,
        colorId: Long,
        colorStyle: CategoryColorStyle,
        onFinished: () -> Unit = {},
    ){
        Timber.tag("FileViewModel").d("updateCategoryColor")

        val categoryId = (categoryColorMap.value.keys.indexOf(categoryName)+1).toLong()

        viewModelScope.launch {
            Timber.tag("FileViewModel").d("updateCategoryColor launch")

            startLoading()
            _errorMessage.value = null

            try {
                Timber.tag("FileViewModel").d("updateCategoryColor try")

                categoryRepository.updateCategoryColor(categoryId, colorId)

                _categoryColorMap.update { map ->
                    map.mapValues { (key, value) ->
                        if (key == categoryName) {
                            colorStyle
                        } else {
                            value
                        }
                    }
                }

                Timber.tag("FileViewModel").d("updateCategoryColor try result")

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception){
                Timber.tag("FileViewModel").d(e, "updateCategoryColor catch")

                _errorMessage.value = e.message
            }finally {
                Timber.tag("FileViewModel").d("updateCategoryColor finally")

                stopLoading()
                onFinished()
            }
        }
        Timber.tag("FileViewModel").d("updateCategoryColor return")
    }

    // 북마크 등록/해제
    fun updateBookmark(
        folderId: Long,
        updateBookmarked: Boolean
    ): Boolean {
        Timber.tag("FileViewModel").d("updateBookmark")

        var result = updateBookmarked

        viewModelScope.launch {
            Timber.tag("FileViewModel").d("updateBookmark launch")

            _errorMessage.value = null

            try {
                Timber.tag("FileViewModel").d("updateBookmark try")

                result = folderRepository.updateBookmark(folderId, updateBookmarked)

                Timber.tag("FileViewModel").d("updateBookmark try result: $result")

                _parentFolders.update { list ->
                    list.map { folder ->
                        if (folder.folderId == folderId) {
                            folder.copy(isBookmarked = updateBookmarked)
                        } else {
                            folder
                        }
                    }
                }

                Timber.tag("FileViewModel").d("updateBookmark update well _parentFolders")

            } catch (e: Exception) {
                Timber.tag("FileViewModel").d(e, "updateBookmark catch")

                _errorMessage.value = e.message

                result = updateBookmarked
            }

            Timber.tag("FileViewModel").d("updateBookmark end")
        }
        Timber.tag("FileViewModel").d("updateBookmark return")

        return result
    }

    /**
     * 소분류 폴더 이름을 수정하고 호출자가 결과를 기다릴 수 있는 작업을 반환합니다.
     *
     * [onFinished]는 요청을 소유한 [viewModelScope]에서 작업이 종료될 때 호출되므로,
     * 화면의 대기 코루틴이 먼저 취소되더라도 실제 요청 종료 시점과 어긋나지 않습니다.
     *
     * @param onFinished 요청 작업이 종료될 때 호출되는 완료 콜백입니다.
     */
    fun updateSubfolder(
        folderId: Long,
        folderName: String,
        onFinished: () -> Unit = {},
    ) = viewModelScope.async {
        Timber.tag("FileViewModel").d("updateSubfolderAsync start")
        startLoading()
        _errorMessage.value = null

        try {
            val normalized = folderName.trim()
            require(normalized.isNotEmpty()) { "폴더 이름은 비어 있을 수 없습니다." }

            // 1) 로컬 선제 체크 (UX 개선용)
            val snapshot = _subFolders.value
            if (snapshot.any { it.folderId != folderId && it.folderName.equals(normalized, ignoreCase = true) }) {
                throw SameNameException()
            }

            // 2) 서버 변경 (여기서 409 가능)
            folderRepository.updateSubfolder(folderId, normalized)

            // 3) 로컬 상태 반영 + 마지막 방어선
            _subFolders.update { list ->
                if (list.any { it.folderId != folderId && it.folderName.equals(normalized, ignoreCase = true) }) {
                    throw SameNameException()
                }
                list.map { f -> if (f.folderId == folderId) f.copy(folderName = normalized) else f }
            }

            Timber.tag("FileViewModel").d("updateSubfolderAsync success")
            // 반환값이 없다면 Unit로 끝 (await() 성공)
        } catch (e: SameNameException) {
            Timber.tag("FileViewModel").d(e, "updateSubfolderAsync SameNameException")
            // ✅ 비즈니스 예외는 상위에서 처리하도록 그대로 전파
            throw e
        } catch (e: retrofit2.HttpException) {
            Timber.tag("FileViewModel").d(e, "updateSubfolderAsync HttpException: code=${e.code()}")
            if (e.code() == 409) {
                // ✅ 409만 상위로 전파 (호출자가 await()에서 catch)
                throw SameNameException()
            } else {
                // 그 외 HTTP 에러는 내부에서 메시지 처리 (전파하지 않음)
                _errorMessage.value = e.message()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.tag("FileViewModel").d(e, "updateSubfolderAsync Exception")
            _errorMessage.value = e.message
            // 필요하면 전파하지 않고 내부 처리로 끝냄
        } finally {
            stopLoading()
            onFinished()
            Timber.tag("FileViewModel").d("updateSubfolderAsync finally")
        }
    }

    // 링크 소분류
    suspend fun updateLinkFolder(link: LinkItemInfo, folderId: Long){
        Timber.tag("FileViewModel").d("updateLinkFolder")

        Timber.tag("FileViewModel").d("updateLinkFolder launch")

        startLoading()
        _errorMessage.value = null

        try {
            Timber.tag("FileViewModel").d("updateLinkFolder try")

            folderRepository.updateLinkFolder(link, folderId)

            _categorizedFolderLinks.update { linksByFolder ->
                val categorizedLink = link.copy(parentFolderId = folderId)
                val updatedFolderLinks = linksByFolder[folderId]
                    .orEmpty()
                    .filterNot { existing ->
                        existing.userLinkuId == categorizedLink.userLinkuId
                    } + categorizedLink
                linksByFolder + (folderId to updatedFolderLinks)
            }

            _notCategorizationLinks.value = _notCategorizationLinks.value.filter {
                it.userLinkuId != link.userLinkuId
            }

            Timber.tag("FileViewModel").d("updateLinkFolder try result")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.tag("FileViewModel").d(e, "updateLinkFolder catch")

            _errorMessage.value = e.message
        } finally {
            Timber.tag("FileViewModel").d("updateLinkFolder finally")

            stopLoading()
        }

        Timber.tag("FileViewModel").d("updateLinkFolder return")
    }
    // ---------- update method ----------

    // ---------- delete method ----------
    /**
     * 소분류 폴더를 삭제합니다.
     *
     * @param onFinished 성공 또는 실패로 요청 처리가 끝난 뒤 호출되는 완료 콜백입니다.
     */
    fun deleteSubfolder(
        folderId: Long,
        onFinished: () -> Unit = {},
    ) {
        Timber.tag("FileViewModel").d("deleteSubfolder")

        viewModelScope.launch {
            Timber.tag("FileViewModel").d("deleteSubfolder launch")

            startLoading()
            _errorMessage.value = null

            try {
                Timber.tag("FileViewModel").d("deleteSubfolder try")

                folderRepository.deleteSubfolder(folderId)
                _subFolders.value = _subFolders.value.filterIndexed { i, folder -> folder.folderId != folderId }

                Timber.tag("FileViewModel").d("deleteSubfolder try result")

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.tag("FileViewModel").d(e, "deleteSubfolder catch")

                _errorMessage.value = e.message

            } finally {
                Timber.tag("FileViewModel").d("deleteSubfolder finally")

                stopLoading()
                onFinished()
            }

            Timber.tag("FileViewModel").d("deleteSubfolder end")
            }
        Timber.tag("FileViewModel").d("deleteSubfolder return")
    }

    fun deleteLink(userLinkuId: Long) {
        Timber.tag("FileViewModel").d("deleteLink")

        val requestedFolderId = _folderLinksRequest.value?.folderId

        startLoading()
        _errorMessage.value = null

        viewModelScope.launch {
            Timber.tag("FileViewModel").d("deleteLink launch")

            try {
                Timber.tag("FileViewModel").d("deleteLink try")

                folderRepository.deleteLink(userLinkuId)

                _deletedFolderLinkIds.update { deletedIds -> deletedIds + userLinkuId }
                _categorizedFolderLinks.update { linksByFolder ->
                    linksByFolder
                        .mapValues { (_, links) ->
                            links.filterNot { link -> link.userLinkuId == userLinkuId }
                        }
                        .filterValues { links -> links.isNotEmpty() }
                }
                requestedFolderId?.let(::refreshLinks)

                Timber.tag("FileViewModel").d("deleteLink try result")

            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.tag("FileViewModel").d(e, "deleteLink catch")

                _errorMessage.value = e.message

            } finally {
                Timber.tag("FileViewModel").d("deleteLink finally")

                stopLoading()
            }
        }

        Timber.tag("FileViewModel").d("deleteLink return")
    }


    fun deleteNotCategorizationLink(userLinkuId: Long) {
        Timber.tag("FileViewModel").d("deleteLink")

        startLoading()
        _errorMessage.value = null

        viewModelScope.launch {
            Timber.tag("FileViewModel").d("deleteLink launch")

            try {
                Timber.tag("FileViewModel").d("deleteLink try")

                folderRepository.deleteLink(userLinkuId)

                _notCategorizationLinks.update {
                    it.filter { it.userLinkuId != userLinkuId }
                }

                Timber.tag("FileViewModel").d("deleteLink try result")

            } catch (e: Exception) {
                Timber.tag("FileViewModel").d(e, "deleteLink catch")

                _errorMessage.value = e.message

            } finally {
                Timber.tag("FileViewModel").d("deleteLink finally")

                stopLoading()
            }
        }
    }
    // ---------- delete method ----------

    // ---------- share method ----------
    // 폴더 공유하기
    /**
     * 서버가 반환한 초대 토큰 또는 소문자 `http://`·`https://` 접두사의 초대 링크를
     * 앱에서 공유할 HTTPS 링크로 정규화합니다.
     *
     * 최종 링크는 [BuildConfig.SERVER_HOST]의 `/open` 경로에 URL 인코딩된 `token`
     * 쿼리 파라미터를 포함합니다.
     *
     * @param tokenOrLink 원시 초대 토큰 또는 소문자 `http://`·`https://` 접두사로 시작하고
     * `token` 쿼리 파라미터가 포함된 링크입니다.
     * @return 앱에서 공유할 수 있는 완전한 HTTPS 초대 링크입니다.
     * @throws IllegalArgumentException 입력에서 추출한 초대 토큰이 빈 문자열인 경우 발생합니다.
     */
    private fun buildInvitationLink(tokenOrLink: String): String {
        val invitationToken = extractInvitationToken(tokenOrLink)
        require(invitationToken.isNotBlank()) {
            "Invitation token must not be blank."
        }

        return Uri.Builder()
            .scheme("https")
            .authority(BuildConfig.SERVER_HOST)
            .path("open")
            .appendQueryParameter("token", invitationToken)
            .build()
            .toString()
    }

    /**
     * 원시 초대 토큰과 소문자 `http://`·`https://` 접두사의 기존 초대 링크를 구분해
     * 초대 토큰만 추출합니다.
     *
     * @param tokenOrLink 원시 초대 토큰 또는 소문자 `http://`·`https://` 접두사로 시작하고
     * `token` 쿼리 파라미터가 포함된 링크입니다.
     * @return 링크 입력이면 `token` 쿼리 값, 그 외에는 앞뒤 공백을 제거한 입력값입니다.
     * 링크에 `token` 쿼리 파라미터가 없으면 빈 문자열을 반환합니다.
     */
    private fun extractInvitationToken(tokenOrLink: String): String {
        val trimmed = tokenOrLink.trim()

        return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            Uri.parse(trimmed).getQueryParameter("token").orEmpty()
        } else {
            trimmed
        }
    }

    /**
     * 지정한 폴더의 초대 링크 생성 요청을 시작하고 현재 링크 값을 즉시 반환합니다.
     *
     * 이 함수는 [viewModelScope]에서 시작한 비동기 요청의 완료를 기다리지 않습니다. 따라서 반환
     * 시점에 링크 생성이 완료된다고 보장할 수 없으며, 완료 전에는 `null`이 반환될 수 있습니다.
     * 완료된 링크가 필요한 호출자는 [createInvitationLink]의 콜백을 사용해야 합니다.
     *
     * @param folderId 초대 링크를 생성할 폴더 ID입니다.
     * @return 반환 시점까지 생성된 초대 링크이며, 아직 생성되지 않았거나 실패하면 `null`입니다.
     */
    fun makeInvitationLink(folderId: Long): String? {
        Timber.tag("FileViewModel").d("makeInvitationLink")

        var link: String? = null

        viewModelScope.launch {
            Timber.tag("FileViewModel").d("makeInvitationLink launch")

            startLoading()
            _errorMessage.value = null

            try {

                Timber.tag("FileViewModel").d("makeInvitationLink try")

                val token = folderRepository.makeInvitationLink(folderId)
                link = buildInvitationLink(token)

                Timber.tag("FileViewModel").d("makeInvitationLink try result: true")

            } catch (e: Exception) {
                Timber.tag("FileViewModel").e(e, "makeInvitationLink catch")
                _errorMessage.value = e.message
                link = null

            } finally {
                Timber.tag("FileViewModel").d("makeInvitationLink finally")
                stopLoading()
            }
        }

        Timber.tag("FileViewModel").d("makeInvitationLink return")

        return link
    }

    /**
     * 지정한 폴더의 초대 토큰을 발급받아 공유 가능한 HTTPS 초대 링크를 비동기로 생성합니다.
     *
     * 링크 생성 진행·실패 상태는 이 요청을 시작한 공유 바텀시트가 표시하므로 파일 화면 전체의
     * 로딩·오류 상태는 변경하지 않습니다. 요청 생명주기만 [viewModelScope]이 소유합니다.
     *
     * @param folderId 초대 링크를 생성할 폴더 ID입니다.
     * @param onSuccess 완성된 HTTPS 초대 링크와 함께 호출되는 콜백입니다.
     * @param onFailure 토큰 발급 또는 링크 정규화에 실패했을 때 원인과 함께 호출되는 콜백입니다.
     */
    fun createInvitationLink(
        folderId: Long,
        onSuccess: (String) -> Unit,
        onFailure: (Throwable) -> Unit = {}
    ) {
        Timber.tag("FileViewModel").d("createInvitationLink")

        invitationLinkCreateJob?.cancel()
        val request = viewModelScope.launch {
            Timber.tag("FileViewModel").d("createInvitationLink launch")

            try {
                val link = buildInvitationLink(folderRepository.makeInvitationLink(folderId))
                analyticsLogger.log(AnalyticsEvent.FolderShared(ShareMethod.DEEPLINK))
                onSuccess(link)

                Timber.tag("FileViewModel").d("createInvitationLink result: true")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.tag("FileViewModel").e(e, "createInvitationLink catch")
                onFailure(e)
            }
        }
        invitationLinkCreateJob = request
        request.invokeOnCompletion {
            if (invitationLinkCreateJob === request) {
                invitationLinkCreateJob = null
            }
        }
    }

    /** 닫힌 공유 바텀시트 세션으로 폴더 트리나 초대 링크 결과가 전달되지 않게 합니다. */
    fun cancelShareBottomSheetSession() {
        folderTreeLoadJob?.cancel()
        folderTreeLoadJob = null
        invitationLinkCreateJob?.cancel()
        invitationLinkCreateJob = null
        _invitationInfo.value = null
    }

    fun deactivateInvitationLink(folderId: Long) {
        Timber.tag("FileViewModel").d("deactivateInvitationLink")

        viewModelScope.launch {
            startLoading()
            _errorMessage.value = null

            try {
                folderRepository.deactivateInvitationLink(folderId)
            } catch (e: Exception) {
                Timber.tag("FileViewModel").e(e, "deactivateInvitationLink catch")
                _errorMessage.value = e.message
            } finally {
                stopLoading()
            }
        }
    }

    fun getInvitationInfo(token: String) {
        Timber.tag("FileViewModel").d("getInvitationInfo")

        viewModelScope.launch {
            startLoading()
            _errorMessage.value = null

            try {
                val userId = authPreference.getUserId()

                if (userId == null) {
                    throw UserIdNullException()
                }

                _invitationInfo.value = invitationRepository.getInvitationInfo(token)
            } catch (e: Exception) {
                Timber.tag("FileViewModel").e(e, "getInvitationInfo catch")
                _errorMessage.value = e.message
            } finally {
                stopLoading()
            }
        }
    }

    // 폴더 공유 받기
    fun receiveSharedFolder(folderId: Long){
        Timber.tag("FileViewModel").d("receiveSharedFolder")

        viewModelScope.launch {
            Timber.tag("FileViewModel").d("receiveSharedFolder launch")

            startLoading()
            _errorMessage.value = null

            try {
                Timber.tag("FileViewModel").d("receiveSharedFolder try")

                val userId = authPreference.getUserId()

                if(userId == null){
                    throw UserIdNullException()
                }

                folderRepository.setFolderViewerPermission(folderId)

                _sharedTopFolders.value = folderRepository.getSharedFolders()

                Timber.tag("FileViewModel").d("receiveSharedFolder well done")
            }catch (e: Exception){
                Timber.tag("FileViewModel").d(e, "receiveSharedFolder catch")

                _errorMessage.value = e.message
            }finally {
                Timber.tag("FileViewModel").d("receiveSharedFolder finally")

                stopLoading()
            }
        }
        Timber.tag("FileViewModel").d("receiveSharedFolder return")
    }

    /**
     * 로그인한 사용자의 공유 폴더 초대를 수락하고 결과를 파일 화면 상태에 반영합니다.
     *
     * 새 요청이 시작되면 이전 초대 수락 요청을 취소합니다. 수락에 성공하면 최신 공유 폴더 목록을
     * 갱신하고, 실패 결과는 화면에 노출할 오류 메시지로 반영합니다.
     *
     * @param token 수락할 공유 폴더 초대 토큰입니다.
     * @return 초대 수락과 공유 폴더 목록 갱신 결과를 구분한 [AcceptSharedFolderInvitationResult]입니다.
     * @throws CancellationException 호출이 취소되거나 새 요청으로 기존 요청이 취소된 경우 발생합니다.
     */
    suspend fun receiveSharedFolderInvitation(
        token: String,
    ): AcceptSharedFolderInvitationResult {
        Timber.tag("FileViewModel").d("receiveSharedFolderInvitation")

        receiveSharedFolderInvitationJob?.cancel()
        val request = viewModelScope.async(start = CoroutineStart.LAZY) {
            Timber.tag("FileViewModel").d("receiveSharedFolderInvitation launch")

            startLoading()
            _errorMessage.value = null

            try {
                val userId = authPreference.getUserId()

                val result = if (userId == null) {
                    AcceptSharedFolderInvitationResult.AuthenticationRequired(
                        UserIdNullException()
                    )
                } else {
                    acceptSharedFolderInvitationUseCase(token)
                }

                result.updateSharedFolderInvitationState()

                Timber.tag("FileViewModel").d("receiveSharedFolderInvitation well done")
                result
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.tag("FileViewModel").d(e, "receiveSharedFolderInvitation catch")
                _errorMessage.value = e.message
                AcceptSharedFolderInvitationResult.Failure(e)
            } finally {
                stopLoading()
            }
        }

        receiveSharedFolderInvitationJob = request
        request.invokeOnCompletion {
            if (receiveSharedFolderInvitationJob === request) {
                receiveSharedFolderInvitationJob = null
            }
        }
        request.start()

        return request.await()
    }

    /**
     * 공유 폴더 초대 수락 결과를 파일 화면의 공유 폴더 목록 또는 오류 상태에 반영합니다.
     *
     * @receiver 화면 상태에 반영할 [AcceptSharedFolderInvitationResult]입니다.
     */
    private fun AcceptSharedFolderInvitationResult.updateSharedFolderInvitationState() {
        when (this) {
            is AcceptSharedFolderInvitationResult.Accepted -> {
                _sharedTopFolders.value = sharedFolders
            }

            is AcceptSharedFolderInvitationResult.AcceptedButRefreshFailed -> {
                _errorMessage.value = cause.message
            }

            is AcceptSharedFolderInvitationResult.AuthenticationRequired -> {
                _errorMessage.value = cause.message
            }

            is AcceptSharedFolderInvitationResult.Failure -> {
                _errorMessage.value = cause.message
            }

            is AcceptSharedFolderInvitationResult.InvalidInvitation -> {
                _errorMessage.value = cause?.message
            }

            is AcceptSharedFolderInvitationResult.NetworkFailure -> {
                _errorMessage.value = cause.message
            }
        }
    }
    // 공개 전환
    fun folderToShare(folder: FolderSimpleInfo){
        Timber.tag("FileViewModel").d("folderToShare")

        viewModelScope.launch {
            Timber.tag("FileViewModel").d("folderToShare launch")

            startLoading()
            _errorMessage.value = null

            try {
                Timber.tag("FileViewModel").d("folderToShare try")

                val isPrivate = folder.isSharing == "private"

                if (isPrivate) {
                    Timber.tag("FileViewModel").d("folderToShare isPrivate true")

                    //folderRepository.setFolderPublicPermission(folder.folderId)

                    _subFolders.update { list ->
                        list.map {
                            if (it.folderId == folder.folderId) {
                                it.copy(isSharing = "share")
                            } else {
                                it
                            }
                        }
                    }
                }
                Timber.tag("FileViewModel").d("folderToShare try result")
            } catch (e: Exception) {
                Timber.tag("FileViewModel").d(e, "folderToShare catch")

                _errorMessage.value = e.message
            } finally {
                Timber.tag("FileViewModel").d("folderToShare finally")

                stopLoading()
            }
        }
        Timber.tag("FileViewModel").d("folderToShare return")

    }
    /**
     * 공유 중인 소분류 폴더를 비공개 상태로 전환합니다.
     *
     * @param onFinished 성공 또는 실패로 요청 처리가 끝난 뒤 호출되는 완료 콜백입니다.
     */
    fun folderToPrivate(
        folder: FolderSimpleInfo,
        onFinished: () -> Unit = {},
    ){
        Timber.tag("FileViewModel").d("folderToPrivate")

        viewModelScope.launch {
            Timber.tag("FileViewModel").d("folderToPrivate launch")

            startLoading()
            _errorMessage.value = null

            try{
                Timber.tag("FileViewModel").d("folderToPrivate try")

                val isSharing = folder.isSharing == "share"

                if(isSharing){
                    Timber.tag("FileViewModel").d("folderToPrivate isSharing true")

                    folderRepository.setFolderPrivatePermission(folder.folderId)

                    _subFolders.update { list ->
                        list.map {
                            if (it.folderId == folder.folderId) {
                                it.copy(isSharing = "private")
                            } else {
                                it
                            }
                        }
                    }
                }

                Timber.tag("FileViewModel").d("folderToPrivate try result")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception){
                Timber.tag("FileViewModel").d(e, "folderToPrivate catch")

                _errorMessage.value = e.message
            }finally {
                Timber.tag("FileViewModel").d("folderToPrivate finally")

                stopLoading()
                onFinished()
            }
        }
        Timber.tag("FileViewModel").d("folderToPrivate return")
    }

    // ---------- share method ----------

}

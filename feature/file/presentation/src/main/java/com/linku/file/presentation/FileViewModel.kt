package com.linku.file.presentation

import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.filter
import com.linku.core.designsystem.category.toCategoryColorStyleMap
import com.linku.core.designsystem.theme.color.CategoryColorStyle
import com.linku.core.domain.analytics.AnalyticsEvent
import com.linku.core.domain.analytics.AnalyticsLogger
import com.linku.core.domain.analytics.ShareMethod
import com.linku.core.domain.error.ApiError
import com.linku.core.domain.model.LinkItemInfo
import com.linku.core.domain.model.link.LinkChange
import com.linku.core.domain.coroutine.ApplicationScope
import com.linku.core.domain.repository.CategoryRepository
import com.linku.core.domain.repository.LinkuRepository
import com.linku.core.domain.repository.UserRepository
import com.linku.core.domain.result.onFailure
import com.linku.core.domain.result.onSuccess
import com.linku.core.presentation.mvi.BaseViewModel
import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.file.domain.model.OwnedSharedFolderInfo
import com.linku.file.domain.model.ParentFolderSort
import com.linku.file.domain.repository.FolderRepository
import com.linku.file.domain.usecase.GetFolderLinksUseCase
import com.linku.file.presentation.deeplink.buildInvitationLink
import com.linku.file.presentation.navigation.FileInitialLocation
import com.linku.file.presentation.viewmodel.ParentFolderSortSaver
import com.linku.file.presentation.viewmodel.folder.state.FileNavigationState
import com.linku.file.presentation.viewmodel.folder.state.SharedFolderScope
import com.linku.file.presentation.viewmodel.folder.state.SharedFolderTarget
import com.linku.file.presentation.viewmodel.shared.state.SharedFolderGroupsContent
import com.linku.file.presentation.viewmodel.shared.state.SharedFolderLoadState
import com.linku.file.presentation.viewmodel.state.FileAction
import com.linku.file.presentation.viewmodel.state.FileEvent
import com.linku.file.presentation.viewmodel.state.FileOverlayState
import com.linku.file.presentation.viewmodel.state.FileSheet
import com.linku.file.presentation.viewmodel.state.FileState
import com.linku.file.presentation.viewmodel.state.FolderLinksRequest
import com.linku.file.presentation.viewmodel.state.FolderMode
import com.linku.file.presentation.viewmodel.state.PersonalFolderState
import com.linku.file.presentation.viewmodel.state.ShareFolderTreeStatus
import com.linku.file.presentation.viewmodel.state.ShareLinkState
import com.linku.file.presentation.viewmodel.state.ShareSheetState
import com.linku.file.presentation.viewmodel.state.SharedFolderLeaveTarget
import com.linku.file.presentation.viewmodel.state.SharedFolderState
import com.linku.file.presentation.viewmodel.state.closeLeaveDialog
import com.linku.file.presentation.viewmodel.state.endUnavailableMode
import com.linku.file.presentation.viewmodel.state.goBack
import com.linku.file.presentation.viewmodel.state.moveTo
import com.linku.file.presentation.viewmodel.state.returnToPersonalTop
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import timber.log.Timber
import javax.inject.Inject

/**
 * 파일 화면의 폴더 위치, 모드, 데이터와 폴더, 링크 요청을 관리하는 ViewModel입니다. [FileScreen]에서 사용합니다.
 *
 * 파일 탭의 백스택 항목에 묶이므로 다른 탭에 다녀와도 보던 위치를 유지하고, 세션이 끝나 항목이 사라지면
 * 사용자의 정보와 진행 중인 요청도 함께 사라집니다.
 *
 * @param categoryRepository 상위 폴더의 색상을 조회하고 변경
 * @param folderRepository 폴더와 폴더 안의 링크를 조회하고 변경
 * @param linkuRepository 링크를 삭제하고, 다른 화면에서 삭제하거나 수정한 링크를 알림
 * @param userRepository 공유폴더 상세에 표시할 닉네임을 제공
 * @param getFolderLinksUseCase 하위 폴더의 링크를 페이지 단위로 조회
 * @param analyticsLogger 폴더 공유를 기록
 * @param applicationScope 화면이 사라져도 정렬 저장과 링크 분류를 끝까지 처리할 앱 전역 스코프
 */
@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
internal class FileViewModel @Inject constructor(
    private val categoryRepository: CategoryRepository,
    private val folderRepository: FolderRepository,
    private val linkuRepository: LinkuRepository,
    userRepository: UserRepository,
    private val getFolderLinksUseCase: GetFolderLinksUseCase,
    private val analyticsLogger: AnalyticsLogger,
    @param:ApplicationScope private val applicationScope: CoroutineScope,
) : BaseViewModel<FileState, FileAction, FileEvent>(FileState()) {

    // 정렬은 기기 설정이므로 저장 직후 로그아웃해도 끝까지 저장하도록 viewModelScope를 쓰지 않음
    private val parentFolderSortSaver = ParentFolderSortSaver(folderRepository, applicationScope)

    /** 서버에서 불러오는 원본 링크 목록. 삭제한 ID가 바뀌어 다시 걸러도 새로 요청하지 않도록 먼저 캐시함 */
    private val pagedFolderLinks: Flow<PagingData<LinkItemInfo>> = state
        .map { it.personal.linksRequest }
        .distinctUntilChanged()
        .flatMapLatest { request ->
            request?.let { getFolderLinksUseCase(it.folderId) }
                ?: flowOf(PagingData.empty())
        }
        .cachedIn(viewModelScope)

    /**
     * 현재 하위 폴더의 링크를 페이지 단위로 제공합니다. 조회할 폴더가 없으면 빈 목록입니다.
     *
     * 폴더나 [FolderLinksRequest.generation]이 바뀌면 이전 조회를 취소합니다. 삭제한 링크는 새로고침에
     * 실패해도 다시 나타나지 않게 걸러 냅니다. 방금 분류한 링크는 [PersonalFolderState.categorizedLinks]에
     * 따로 있습니다.
     */
    val links: Flow<PagingData<LinkItemInfo>> = combine(
        pagedFolderLinks,
        state.map { it.personal.deletedLinkIds }.distinctUntilChanged(),
    ) { pagingData, deletedIds ->
        pagingData.filter { link -> link.userLinkuId !in deletedIds }
    }.cachedIn(viewModelScope)

    /** 진행 중인 요청의 식별자. 비어 있지 않으면 로딩으로 표시함 */
    private val loadingRequests = mutableSetOf<Any>()

    /** 진행 중인 상위 폴더 조회. 새 정렬을 고르면 취소함 */
    private var parentFoldersJob: Job? = null

    /** 연달아 고른 정렬 가운데 마지막으로 요청한 정렬 */
    private var requestedParentFolderSort = ParentFolderSort.NAME

    /** 진행 중인 하위 폴더 조회. 다른 상위 폴더를 열면 취소함 */
    private var subFoldersJob: Job? = null

    /** 하위 폴더와 미분류 링크를 마지막으로 조회한 상위 폴더 ID. 조회한 적이 없으면 `null` */
    private var openedParentFolderId: Long? = null

    private var sharedGroupsJob: Job? = null
    private var sharedListJob: Job? = null
    private var sharedDetailJob: Job? = null
    private var sharedLeaveJob: Job? = null

    /** 상세에서 나가며 이미 갱신한 목록을 다시 불러오지 않도록 다음 조회를 한 번 건너뛸지 여부 */
    private var skipNextSharedListLoad = false

    /** 진행 중인 폴더 트리 조회. 시트를 닫거나 다시 조회하면 취소함 */
    private var folderTreeJob: Job? = null

    /** 진행 중인 공유 링크 생성. 시트를 닫거나 다른 폴더를 고르면 취소함 */
    private var shareLinkJob: Job? = null

    init {
        // 저장소의 닉네임 반영. 모르는 동안에는 화면이 기본 문구를 대신 사용
        viewModelScope.launch {
            userRepository.nickname.collect { nickname -> updateState { copy(nickname = nickname) } }
        }

        // 어느 화면에서 바꾸든 같은 방식으로 반영하도록, 이 화면에서 삭제한 링크도 여기서 처리
        viewModelScope.launch {
            linkuRepository.linkChanges.collect { change ->
                when (change) {
                    is LinkChange.Deleted -> removeDeletedLink(change.userLinkuId)
                    is LinkChange.Updated -> reloadShownLinks()
                }
            }
        }
    }

    override fun onAction(action: FileAction) {
        when (action) {
            // 화면과 위치
            FileAction.OnScreenShown -> {
                loadParentFoldersBySavedSort()
                loadCategoryColors()
            }
            FileAction.OnLocationShown -> showLocation()
            FileAction.OnBack -> handleBack()
            FileAction.OnPersonalScopeClick -> updateState {
                copy(mode = FolderMode.None).moveTo(FileNavigationState.PersonalTop)
            }
            FileAction.OnSharedScopeClick -> updateState {
                copy(mode = FolderMode.None).moveTo(FileNavigationState.SharedFolderGroups)
            }
            is FileAction.OnParentFolderClick -> {
                loadSubFolders(action.folder.folderId)
                updateState { moveTo(FileNavigationState.PersonalBottom(action.folder)) }
            }
            is FileAction.OnSubFolderClick -> updateState {
                selectedParentFolder?.let { parentFolder ->
                    moveTo(FileNavigationState.PersonalLinks(parentFolder, action.folder))
                } ?: this
            }
            is FileAction.OnSharedGroupClick -> updateState {
                moveTo(FileNavigationState.SharedFolderList(action.scope))
            }
            is FileAction.OnSharedFolderClick -> updateState {
                (location as? FileNavigationState.SharedFolderList)?.let { list ->
                    moveTo(FileNavigationState.SharedFolderDetail(list.scope, action.folder))
                } ?: this
            }
            FileAction.OnSharedRetryClick -> loadLocation(state.value.location)
            FileAction.OnSearchOpen -> updateState {
                closeLeaveDialog().copy(
                    mode = if (mode == FolderMode.Leave) FolderMode.None else mode,
                )
            }

            // 메뉴와 모드
            is FileAction.OnTopMenuExpandedChange ->
                updateOverlay { copy(topMenuExpanded = action.expanded) }
            is FileAction.OnBottomMenuExpandedChange ->
                updateOverlay { copy(bottomMenuExpanded = action.expanded) }
            is FileAction.OnModeSelect ->
                updateState { copy(mode = action.mode).endUnavailableMode() }

            // 나의 폴더
            is FileAction.OnParentFolderSortSelect -> updateParentFolderSort(action.sort)
            is FileAction.OnBookmarkClick -> updateBookmark(action.folder)
            is FileAction.OnCategoryEditClick -> updateOverlay {
                copy(openSheet = FileSheet.CategoryEdit, folderToEdit = action.folder)
            }
            is FileAction.OnSubFolderEditClick -> updateOverlay {
                copy(openSheet = FileSheet.FolderEdit, folderToEdit = action.folder)
            }
            FileAction.OnAddFolderClick -> updateOverlay { copy(openSheet = FileSheet.NewFolder) }
            FileAction.OnLinkCategorizationClick ->
                updateOverlay { copy(openSheet = FileSheet.LinkCategorization) }
            FileAction.OnSheetDismiss -> updateOverlay { copy(openSheet = null) }
            is FileAction.OnCategoryColorConfirm ->
                updateCategoryColor(action.colorId, action.colorStyle)
            is FileAction.OnNewFolderConfirm -> createSubFolder(action.name)
            is FileAction.OnFolderNameConfirm -> updateSubFolderName(action.name)
            is FileAction.OnLinksCategorizeConfirm -> categorizeLinks(action.links)
            FileAction.OnSameNameNoticeDismiss ->
                updateOverlay { copy(isSameNameNoticeVisible = false) }
            is FileAction.OnFolderToPrivate -> changeFolderToPrivate(action.folder)
            is FileAction.OnFolderDelete -> deleteSubFolder(action.folder.folderId)
            is FileAction.OnLinkDelete -> deleteLink(action.userLinkuId)
            is FileAction.OnNotCategorizationLinkDelete ->
                deleteNotCategorizationLink(action.userLinkuId)
            is FileAction.OnLinksLoaded ->
                removeLoadedCategorizedLinks(action.folderId, action.loadedLinkIds)

            // 공유
            is FileAction.OnLeaveClick -> openLeaveDialog(action.folder)
            FileAction.OnLeaveConfirm -> leaveSharedFolder()
            FileAction.OnLeaveDismiss -> updateState { closeLeaveDialog() }
            FileAction.OnShareClick -> openShareSheet()
            FileAction.OnShareSheetDismiss -> closeShareSheet()
            FileAction.OnShareFolderTreeRetryClick -> loadFolderTree()
            is FileAction.OnShareLinkCreateClick -> createShareLink(action.folderId)
            FileAction.OnShareFolderChange,
            FileAction.OnShareLinkFailureDismiss,
            -> resetShareLink()

            // 앱의 화면 이동
            FileAction.OnTabReselect -> returnToPersonalFolders()
            is FileAction.OpenInitialLocation -> openInitialLocation(action.location)
        }
    }

    // ===== 위치 =====

    /** 화면에 나타난 위치에 맞게 모드를 정리하고 데이터를 불러옵니다. */
    private fun showLocation() {
        // 다른 화면에 다녀온 사이 남은 확인창과 모드 정리
        updateState { closeLeaveDialog().endUnavailableMode() }

        // 위치가 목록이 아니어도 표시를 지워, 나중에 연 다른 목록의 조회를 건너뛰지 않게 함
        val skipSharedList = skipNextSharedListLoad
        skipNextSharedListLoad = false

        val location = state.value.location
        if (skipSharedList && location is FileNavigationState.SharedFolderList) return
        loadLocation(location)
    }

    /**
     * 위치에 필요한 데이터를 불러옵니다. 상위 폴더는 화면에 처음 들어올 때, 하위 폴더는 상위 폴더를 누를 때
     * 불러오므로 여기서 다시 요청하지 않습니다.
     *
     * @param location 데이터를 불러올 위치
     */
    private fun loadLocation(location: FileNavigationState) {
        when (location) {
            FileNavigationState.PersonalTop,
            is FileNavigationState.PersonalBottom,
            -> Unit

            is FileNavigationState.PersonalLinks -> loadLinks(location.folder.folderId)
            FileNavigationState.SharedFolderGroups -> loadSharedGroups()
            is FileNavigationState.SharedFolderList -> loadSharedList(location.scope)
            is FileNavigationState.SharedFolderDetail -> loadSharedDetail(location.folder)
        }
    }

    /** 뒤로 가기를 한 단계 처리합니다. */
    private fun handleBack() {
        updateState { goBack() }

        // 뒤로 가기로 공유 시트가 닫혔으면 시트의 요청도 취소
        if (state.value.shareSheet == null) cancelShareSheetRequests()
    }

    /** 데이터는 그대로 두고 상위 폴더 목록으로 돌아갑니다. */
    private fun returnToPersonalFolders() {
        cancelShareSheetRequests()
        updateState { returnToPersonalTop() }
    }

    /**
     * 초대를 수락한 뒤 정해진 위치를 엽니다.
     *
     * @param location 앱이 전달한 처음 위치
     */
    private fun openInitialLocation(location: FileInitialLocation) {
        val destination = when (location) {
            FileInitialLocation.SharedFolderGroups -> FileNavigationState.SharedFolderGroups
            is FileInitialLocation.SharedFolder -> FileNavigationState.SharedFolderDetail(
                scope = SharedFolderScope.SharedWithMeBy(
                    ownerUserId = location.ownerUserId,
                    ownerNickname = location.ownerNickname,
                ),
                folder = SharedFolderTarget(
                    folderId = location.folderId,
                    folderName = location.folderName,
                ),
            )
        }
        updateState { moveTo(destination) }
    }

    // ===== 상위 폴더 =====

    /** 상위 폴더의 색상을 불러옵니다. 실패하면 화면이 기본 색상을 대신 사용합니다. */
    private fun loadCategoryColors() {
        launchRequest("loadCategoryColors", notifyFailure = false) {
            categoryRepository.getCategoryColor().onSuccess { colors ->
                updatePersonal { copy(categoryColorMap = colors.toCategoryColorStyleMap()) }
            }
        }
    }

    /**
     * 기기에 저장된 정렬로 상위 폴더를 불러옵니다.
     *
     * 저장된 정렬을 먼저 읽어, 화면에 들어올 때마다 기본 정렬로 한 번 더 요청하지 않게 합니다.
     */
    private fun loadParentFoldersBySavedSort() {
        parentFoldersJob?.cancel()
        parentFoldersJob = viewModelScope.launch {
            val savedSort = try {
                parentFolderSortSaver.read()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "정렬 읽기 실패")
                sendEvent(FileEvent.RequestFailed)
                return@launch
            }

            requestedParentFolderSort = savedSort
            loadParentFolders(savedSort)
        }
    }

    /**
     * 고른 정렬로 상위 폴더를 다시 불러오고, 성공하면 정렬을 기기에 저장합니다.
     *
     * 실패하면 이전 정렬과 목록을 유지합니다. 연달아 고르면 이전 요청을 취소해 늦은 응답이 마지막 선택을
     * 덮지 않게 합니다.
     *
     * @param sort 고른 정렬 기준
     */
    private fun updateParentFolderSort(sort: ParentFolderSort) {
        if (sort == state.value.personal.parentFolderSort) {
            // 다른 정렬을 요청하는 중에 지금 적용된 정렬을 다시 고르면 그 요청만 취소
            if (sort != requestedParentFolderSort) {
                requestedParentFolderSort = sort
                parentFoldersJob?.cancel()
            }

            // 앞선 저장에 실패했으면 다시 저장. 옛 정렬을 읽어 조회하는 중이면 함께 취소
            if (parentFolderSortSaver.needsSave(sort)) {
                parentFoldersJob?.cancel()
                parentFolderSortSaver.save(sort)
            }
            return
        }

        // 이미 요청 중인 정렬을 다시 고른 경우
        if (sort == requestedParentFolderSort) return

        requestedParentFolderSort = sort
        parentFoldersJob?.cancel()
        parentFoldersJob = viewModelScope.launch {
            if (loadParentFolders(sort)) parentFolderSortSaver.save(sort)
        }
    }

    /**
     * 상위 폴더를 불러와 목록과 정렬을 함께 바꿉니다. 실패하면 둘 다 유지합니다.
     *
     * @param sort 조회에 적용할 정렬 기준
     * @return 목록을 바꿨으면 `true`
     */
    private suspend fun loadParentFolders(sort: ParentFolderSort): Boolean = try {
        withLoading {
            val folders = folderRepository.getParentFoldersBySort(sort)
            updatePersonal { copy(serverParentFolders = folders, parentFolderSort = sort) }
        }
        true
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Timber.tag(TAG).e(e, "loadParentFolders 실패")
        sendEvent(FileEvent.RequestFailed)

        // 같은 정렬을 다시 고르면 새로 요청할 수 있도록 되돌림
        if (requestedParentFolderSort == sort) {
            requestedParentFolderSort = state.value.personal.parentFolderSort
        }
        false
    }

    /**
     * 상위 폴더의 즐겨찾기를 켜거나 끕니다. 요청이 성공한 뒤에 순서를 바꿉니다.
     *
     * @param folder 즐겨찾기 버튼을 누른 상위 폴더
     */
    private fun updateBookmark(folder: FolderSimpleInfo) {
        val isBookmarked = !folder.isBookmarked

        launchRequest("updateBookmark", showLoading = false) {
            folderRepository.updateBookmark(folder.folderId, isBookmarked)
            updatePersonal {
                copy(
                    serverParentFolders = serverParentFolders.map {
                        if (it.folderId == folder.folderId) it.copy(isBookmarked = isBookmarked) else it
                    },
                )
            }
        }
    }

    /**
     * 수정하려고 고른 상위 폴더의 색상을 바꿉니다. 결과와 관계없이 수정 모드를 끝냅니다.
     *
     * @param colorId 서버에 저장할 색상 ID
     * @param colorStyle 화면에 바로 적용할 색상
     */
    private fun updateCategoryColor(colorId: Long, colorStyle: CategoryColorStyle) {
        val categoryName = state.value.overlay.folderToEdit?.folderName ?: return

        // 서버의 카테고리 ID는 1부터 색상 목록의 순서대로 매겨짐
        val categoryId =
            (state.value.personal.categoryColorMap.keys.indexOf(categoryName) + 1).toLong()

        launchRequest("updateCategoryColor", endsEditing = true) {
            categoryRepository.updateCategoryColor(categoryId, colorId).onSuccess {
                updatePersonal {
                    copy(
                        categoryColorMap = categoryColorMap.mapValues { (name, style) ->
                            if (name == categoryName) colorStyle else style
                        },
                    )
                }
            }.onFailure { sendEvent(FileEvent.RequestFailed) }
        }
    }

    // ===== 하위 폴더 =====

    /**
     * 상위 폴더에 담긴 하위 폴더와 미분류 링크를 처음부터 불러옵니다.
     *
     * @param parentFolderId 조회할 상위 폴더 ID
     */
    private fun loadSubFolders(parentFolderId: Long) {
        // 앞서 연 폴더의 응답이 늦게 도착해 새 폴더의 목록을 덮지 않게 함
        subFoldersJob?.cancel()

        // 같은 폴더를 다시 열 때만 불러오는 동안 이전 목록을 유지
        if (openedParentFolderId != parentFolderId) {
            openedParentFolderId = parentFolderId
            updatePersonal {
                copy(subFolders = emptyList(), notCategorizationLinks = emptyList())
            }
        }

        subFoldersJob = launchRequest("loadSubFolders") {
            folderRepository.getLinksFolders(
                folderId = parentFolderId,
                limit = null,
                cursor = null,
                onGetFolders = { folders -> updatePersonal { copy(subFolders = folders) } },
                onGetLinks = { links ->
                    updatePersonal { copy(notCategorizationLinks = links.withoutDeleted(deletedLinkIds)) }
                },
            )
        }
    }

    /**
     * 현재 상위 폴더에 하위 폴더를 추가합니다. 이미 있는 이름이면 중복 안내창을 엽니다.
     *
     * @param name 입력한 폴더 이름. 앞뒤 공백은 뺌
     */
    private fun createSubFolder(name: String) {
        val parentFolderId = state.value.selectedParentFolder?.folderId ?: return
        val folderName = name.trim()
        if (folderName.isEmpty()) return

        // 목록에 있는 이름이면 요청하지 않고 바로 안내
        val isDuplicated = state.value.personal.subFolders.any {
            it.parentFolderId == parentFolderId && it.folderName.equals(folderName, ignoreCase = true)
        }
        if (isDuplicated) {
            showSameNameNotice()
            return
        }

        launchRequest("createSubFolder") {
            val created = folderRepository.createSubfolder(parentFolderId, folderName)
            val newFolder = FolderSimpleInfo(
                folderId = created.folderId,
                folderName = created.folderName,
                parentFolderId = created.parentFolderId,
                isBookmarked = false,
            )

            // 요청하는 사이 다른 상위 폴더를 열었으면 그 폴더의 목록에 넣지 않음
            if (openedParentFolderId == parentFolderId) {
                updatePersonal { copy(subFolders = subFolders + newFolder) }
            }
        }
    }

    /**
     * 수정하려고 고른 하위 폴더의 이름을 바꿉니다. 결과와 관계없이 수정 모드를 끝내고, 이미 있는 이름이면
     * 중복 안내창을 엽니다.
     *
     * @param name 입력한 폴더 이름. 앞뒤 공백은 뺌
     */
    private fun updateSubFolderName(name: String) {
        val folderId = state.value.overlay.folderToEdit?.folderId ?: return
        val folderName = name.trim()

        // 목록에 있는 이름이면 요청하지 않고 바로 안내
        val isDuplicated = state.value.personal.subFolders.any {
            it.folderId != folderId && it.folderName.equals(folderName, ignoreCase = true)
        }
        if (folderName.isEmpty() || isDuplicated) {
            if (isDuplicated) showSameNameNotice()
            endFolderEditing()
            return
        }

        launchRequest("updateSubFolderName", endsEditing = true) {
            folderRepository.updateSubfolder(folderId, folderName)
            updatePersonal {
                copy(
                    subFolders = subFolders.map {
                        if (it.folderId == folderId) it.copy(folderName = folderName) else it
                    },
                )
            }
        }
    }

    /**
     * 공유 중인 하위 폴더를 비공개로 바꿉니다. 결과와 관계없이 수정 모드를 끝냅니다.
     *
     * @param folder 비공개로 바꿀 폴더. 공유 중이 아니면 요청하지 않음
     */
    private fun changeFolderToPrivate(folder: FolderSimpleInfo) {
        launchRequest("changeFolderToPrivate", endsEditing = true) {
            if (folder.isSharing != "share") return@launchRequest

            folderRepository.setFolderPrivatePermission(folder.folderId)
            updatePersonal {
                copy(
                    subFolders = subFolders.map {
                        if (it.folderId == folder.folderId) it.copy(isSharing = "private") else it
                    },
                )
            }
        }
    }

    /**
     * 하위 폴더를 삭제합니다. 결과와 관계없이 삭제 모드를 끝냅니다.
     *
     * @param folderId 삭제할 하위 폴더 ID
     */
    private fun deleteSubFolder(folderId: Long) {
        launchRequest("deleteSubFolder", endsEditing = true) {
            folderRepository.deleteSubfolder(folderId)
            updatePersonal {
                copy(subFolders = subFolders.filterNot { it.folderId == folderId })
            }
        }
    }

    /** 이미 있는 폴더 이름이라는 안내창을 엽니다. */
    private fun showSameNameNotice() {
        updateOverlay { copy(isSameNameNoticeVisible = true) }
    }

    /** 수정이나 삭제 모드를 끝냅니다. 요청 중에 다른 위치에서 켠 나가기 모드는 유지합니다. */
    private fun endFolderEditing() {
        updateState {
            if (mode == FolderMode.Edit || mode == FolderMode.Delete) {
                copy(mode = FolderMode.None)
            } else {
                this
            }
        }
    }

    // ===== 링크 =====

    /**
     * 하위 폴더의 링크를 첫 페이지부터 새로 불러옵니다. 같은 폴더에 다시 들어와도 새로 조회합니다.
     *
     * @param folderId 링크를 조회할 하위 폴더 ID
     */
    private fun loadLinks(folderId: Long) {
        updatePersonal {
            copy(
                linksRequest = FolderLinksRequest(
                    folderId = folderId,
                    generation = (linksRequest?.generation ?: 0L) + 1L,
                ),
            )
        }
    }

    /**
     * 링크 목록을 새로고침합니다. 요청하는 사이 다른 폴더로 옮겼으면 그 폴더의 목록은 건드리지 않습니다.
     *
     * @param folderId 새로고침할 하위 폴더 ID
     */
    private fun refreshLinks(folderId: Long) {
        if (state.value.personal.linksRequest?.folderId == folderId) loadLinks(folderId)
    }

    /**
     * 고른 미분류 링크를 현재 하위 폴더에 차례로 추가합니다. 화면을 떠나도 끝까지 처리합니다.
     *
     * @param links 추가할 링크 목록
     */
    private fun categorizeLinks(links: List<LinkItemInfo>) {
        val folderId = state.value.selectedSubFolder?.folderId ?: return

        applicationScope.launch {
            var hasFailure = false

            // 하나가 실패해도 나머지는 계속 분류
            links.forEach { link ->
                try {
                    withLoading { categorizeLink(link, folderId) }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.tag(TAG).d(e, "categorizeLink 실패")
                    hasFailure = true
                }
            }

            // 링크마다 새로고침하거나 알리지 않고 모두 처리한 뒤 한 번만 실행
            refreshLinks(folderId)
            if (hasFailure) sendEvent(FileEvent.RequestFailed)
        }
    }

    /**
     * 링크 하나를 하위 폴더로 옮기고, 서버 목록을 새로 받기 전에도 보이도록 따로 보관합니다.
     *
     * @param link 옮길 미분류 링크
     * @param folderId 링크를 넣을 하위 폴더 ID
     */
    private suspend fun categorizeLink(link: LinkItemInfo, folderId: Long) {
        folderRepository.updateLinkFolder(link, folderId)

        updatePersonal {
            val folderLinks = categorizedLinks[folderId].orEmpty()
                .filterNot { it.userLinkuId == link.userLinkuId } +
                link.copy(parentFolderId = folderId)
            copy(
                categorizedLinks = categorizedLinks + (folderId to folderLinks),
                notCategorizationLinks = notCategorizationLinks
                    .filterNot { it.userLinkuId == link.userLinkuId },
            )
        }
    }

    /**
     * 서버 목록에 도착한 링크를 방금 분류한 링크에서 뺍니다. 이후에는 서버의 내용과 순서로 보입니다.
     *
     * @param folderId 링크가 담긴 하위 폴더 ID
     * @param loadedLinkIds 서버에서 불러온 링크 ID
     */
    private fun removeLoadedCategorizedLinks(folderId: Long, loadedLinkIds: Set<Long>) {
        updatePersonal {
            val currentLinks = categorizedLinks[folderId].orEmpty()
            val remainingLinks = currentLinks.filterNot { it.userLinkuId in loadedLinkIds }

            when {
                remainingLinks.size == currentLinks.size -> this
                remainingLinks.isEmpty() -> copy(categorizedLinks = categorizedLinks - folderId)
                else -> copy(categorizedLinks = categorizedLinks + (folderId to remainingLinks))
            }
        }
    }

    /**
     * 하위 폴더에 담긴 링크를 삭제합니다. 삭제한 링크는 [removeDeletedLink]가 목록에서 뺍니다.
     *
     * @param userLinkuId 삭제할 사용자 링크 ID
     */
    private fun deleteLink(userLinkuId: Long) {
        val requestedFolderId = state.value.personal.linksRequest?.folderId

        launchRequest("deleteLink") {
            linkuRepository.deleteLink(userLinkuId)
                .onSuccess { requestedFolderId?.let(::refreshLinks) }
                .onFailure { sendEvent(FileEvent.RequestFailed) }
        }
    }

    /**
     * 미분류 링크를 삭제합니다. 삭제한 링크는 [removeDeletedLink]가 목록에서 뺍니다.
     *
     * @param userLinkuId 삭제할 사용자 링크 ID
     */
    private fun deleteNotCategorizationLink(userLinkuId: Long) {
        launchRequest("deleteNotCategorizationLink") {
            linkuRepository.deleteLink(userLinkuId)
                .onFailure { sendEvent(FileEvent.RequestFailed) }
        }
    }

    /**
     * 삭제된 링크를 모든 목록에서 뺍니다. 늦게 도착한 조회 결과에서도 뺄 수 있도록 ID를 기억합니다.
     *
     * @param userLinkuId 삭제된 사용자 링크 ID
     */
    private fun removeDeletedLink(userLinkuId: Long) {
        updatePersonal {
            copy(
                deletedLinkIds = deletedLinkIds + userLinkuId,
                categorizedLinks = categorizedLinks
                    .mapValues { (_, links) -> links.filterNot { it.userLinkuId == userLinkuId } }
                    .filterValues { it.isNotEmpty() },
                notCategorizationLinks = notCategorizationLinks
                    .filterNot { it.userLinkuId == userLinkuId },
            )
        }
        updateShared {
            val detailLinks = (detail as? SharedFolderLoadState.Content)?.value
                ?: return@updateShared this
            copy(detail = detailLinks.withoutDeleted(setOf(userLinkuId)).toLoadState())
        }
    }

    /** 다른 화면에서 링크를 수정했을 때 보고 있던 링크 목록을 다시 불러옵니다. */
    private fun reloadShownLinks() {
        when (val location = state.value.location) {
            // 하위 폴더 목록에는 미분류 링크가 함께 보임
            is FileNavigationState.PersonalBottom -> loadSubFolders(location.parentFolder.folderId)

            // 뒤로 가면 보이는 미분류 링크와 하위 폴더도 함께 갱신. 카테고리를 바꾸면 폴더가 달라짐
            is FileNavigationState.PersonalLinks -> {
                loadSubFolders(location.parentFolder.folderId)
                loadLinks(location.folder.folderId)
            }

            is FileNavigationState.SharedFolderDetail -> loadSharedDetail(location.folder)

            // 링크를 보여 주지 않는 위치. 링크 목록을 열 때 새로 불러옴
            FileNavigationState.PersonalTop,
            FileNavigationState.SharedFolderGroups,
            is FileNavigationState.SharedFolderList,
            -> Unit
        }
    }

    /** 삭제한 링크를 뺀 목록을 만듭니다. */
    private fun List<LinkItemInfo>.withoutDeleted(deletedIds: Set<Long>): List<LinkItemInfo> =
        filterNot { it.userLinkuId in deletedIds }

    // ===== 공유폴더 =====

    /** 내가 공유한 폴더와 공유받은 사용자별 그룹을 함께 불러옵니다. */
    private fun loadSharedGroups() {
        sharedGroupsJob?.cancel()
        sharedGroupsJob = viewModelScope.launch {
            updateShared { copy(groups = SharedFolderLoadState.Loading) }
            val groups = try {
                val content = coroutineScope {
                    val ownedFolders = async { folderRepository.getOwnedSharedFolders() }
                    val receivedGroups = async { folderRepository.getSharedFolders() }
                    SharedFolderGroupsContent(
                        ownedFolders = ownedFolders.await(),
                        receivedGroups = receivedGroups.await(),
                    )
                }
                // 둘 다 비어도 내가 공유한 폴더의 그룹은 항상 보이므로 빈 상태로 바꾸지 않음
                SharedFolderLoadState.Content(content)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SharedFolderLoadState.Error(e.message)
            }
            updateShared { copy(groups = groups) }
        }
    }

    /**
     * 한 그룹에 속한 공유폴더 목록을 불러옵니다.
     *
     * @param scope 조회할 폴더의 소유 관계
     */
    private fun loadSharedList(scope: SharedFolderScope) {
        sharedListJob?.cancel()
        sharedListJob = viewModelScope.launch {
            updateShared { copy(list = SharedFolderLoadState.Loading) }
            val list = try {
                fetchSharedList(scope).toLoadState()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SharedFolderLoadState.Error(e.message)
            }
            updateShared { copy(list = list) }
        }
    }

    /**
     * 공유폴더에 담긴 링크를 불러옵니다.
     *
     * @param folder 조회할 공유폴더
     */
    private fun loadSharedDetail(folder: SharedFolderTarget) {
        sharedDetailJob?.cancel()
        sharedDetailJob = viewModelScope.launch {
            updateShared { copy(detail = SharedFolderLoadState.Loading) }
            val detail = try {
                var loadedLinks = emptyList<LinkItemInfo>()
                folderRepository.getLinksFolders(
                    folderId = folder.folderId,
                    limit = null,
                    cursor = null,
                    onGetFolders = {},
                    onGetLinks = { loadedLinks = it },
                )
                loadedLinks.withoutDeleted(state.value.personal.deletedLinkIds).toLoadState()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                SharedFolderLoadState.Error(e.message)
            }
            updateShared { copy(detail = detail) }
        }
    }

    /**
     * 나가기 확인창을 엽니다.
     *
     * @param folder 나가려는 공유폴더. 소유 관계는 현재 위치에서 가져옴
     */
    private fun openLeaveDialog(folder: SharedFolderTarget) {
        val scope = when (val location = state.value.location) {
            is FileNavigationState.SharedFolderList -> location.scope
            is FileNavigationState.SharedFolderDetail -> location.scope
            else -> return
        }
        updateShared { copy(leaveTarget = SharedFolderLeaveTarget(scope, folder)) }
    }

    /**
     * 확인창에 띄운 공유폴더에서 나가고 폴더 목록을 갱신합니다.
     *
     * 요청이 실패하면 확인창과 폴더를 유지합니다. 나간 뒤 목록 갱신만 실패하면 나간 폴더를 뺀 이전 목록을
     * 보여 줍니다.
     */
    private fun leaveSharedFolder() {
        val target = state.value.shared.leaveTarget ?: return

        // 확인 버튼을 연달아 눌러도 한 번만 요청
        if (state.value.shared.isLeaving) return
        updateShared { copy(isLeaving = true) }

        sharedLeaveJob = viewModelScope.launch {
            try {
                when (target.scope) {
                    SharedFolderScope.SharedByMe ->
                        folderRepository.leaveOwnedSharedFolder(target.folder.folderId)
                    is SharedFolderScope.SharedWithMeBy ->
                        folderRepository.leaveReceivedSharedFolder(target.folder.folderId)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.tag(TAG).d(e, "leaveSharedFolder 실패")
                updateShared { copy(isLeaving = false) }
                sendEvent(FileEvent.LeaveFailed)
                return@launch
            }

            val isRefreshed = refreshListAfterLeaving(target)
            finishLeaving(target)
            if (!isRefreshed) sendEvent(FileEvent.LeaveRefreshFailed)
        }
    }

    /**
     * 나간 폴더를 목록에서 먼저 빼고 서버에서 목록을 다시 받습니다.
     *
     * @param target 방금 나간 공유폴더
     * @return 서버 목록으로 갱신했으면 `true`. 요청이 실패하거나 나간 폴더가 아직 남아 있으면 `false`
     */
    private suspend fun refreshListAfterLeaving(target: SharedFolderLeaveTarget): Boolean {
        updateShared {
            val currentFolders = (list as? SharedFolderLoadState.Content)?.value
                ?: return@updateShared this
            copy(
                list = currentFolders
                    .filterNot { it.folderId == target.folder.folderId }
                    .toLoadState(),
            )
        }

        return try {
            val folders = fetchSharedList(target.scope)
            val isRemoved = folders.none { it.folderId == target.folder.folderId }
            if (isRemoved) updateShared { copy(list = folders.toLoadState()) }
            isRemoved
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Timber.tag(TAG).d(e, "refreshListAfterLeaving 실패")
            false
        }
    }

    /**
     * 확인창과 나가기 모드를 닫고, 나간 폴더의 상세를 보고 있었으면 폴더 목록으로 돌아갑니다.
     *
     * @param target 방금 나간 공유폴더
     */
    private fun finishLeaving(target: SharedFolderLeaveTarget) {
        updateState {
            copy(
                mode = if (mode == FolderMode.Leave) FolderMode.None else mode,
                shared = shared.copy(leaveTarget = null, isLeaving = false),
            )
        }

        val location = state.value.location
        if (location is FileNavigationState.SharedFolderDetail && location.folder == target.folder) {
            // 방금 갱신한 목록을 로딩 없이 바로 보여 주기 위해 다음 조회를 건너뜀.
            // 초대로 상세에 바로 들어와 받아 둔 목록이 없으면 평소처럼 조회
            val list = state.value.shared.list
            skipNextSharedListLoad =
                list is SharedFolderLoadState.Content || list == SharedFolderLoadState.Empty
            updateState { moveTo(FileNavigationState.SharedFolderList(target.scope)) }
        }
    }

    /** 소유 관계에 맞는 API로 공유폴더 목록을 조회합니다. */
    private suspend fun fetchSharedList(scope: SharedFolderScope): List<FolderSimpleInfo> =
        when (scope) {
            SharedFolderScope.SharedByMe -> folderRepository.getOwnedSharedFolders()
                .map { it.toFolderSimpleInfo() }
            is SharedFolderScope.SharedWithMeBy -> folderRepository.getSharedFolders()
                .firstOrNull { it.userId == scope.ownerUserId }
                ?.folders
                .orEmpty()
        }

    /** 내가 공유한 폴더를 공유받은 폴더와 같은 목록에 표시할 수 있게 바꿉니다. */
    private fun OwnedSharedFolderInfo.toFolderSimpleInfo() = FolderSimpleInfo(
        folderId = folderId,
        folderName = folderName,
        parentFolderId = 0L,
        isBookmarked = false,
        isSharing = "SHARED",
    )

    /** 조회에 성공한 목록을 빈 상태와 내용으로 구분합니다. */
    private fun <T> List<T>.toLoadState(): SharedFolderLoadState<List<T>> =
        if (isEmpty()) SharedFolderLoadState.Empty else SharedFolderLoadState.Content(this)

    // ===== 공유 시트 =====

    /** 모드와 메뉴를 닫고 공유 시트를 새로 열어 폴더 트리를 불러옵니다. */
    private fun openShareSheet() {
        cancelShareSheetRequests()
        updateState {
            closeLeaveDialog().copy(
                mode = FolderMode.None,
                overlay = overlay.copy(topMenuExpanded = false, bottomMenuExpanded = false),
                shareSheet = ShareSheetState(folderTree = personal.folderTree),
            )
        }
        loadFolderTree()
    }

    /** 공유 시트를 닫고 시트에서 시작한 요청을 취소합니다. */
    private fun closeShareSheet() {
        cancelShareSheetRequests()
        updateState { copy(shareSheet = null) }
    }

    /** 닫힌 시트의 결과가 다음에 연 시트에 나타나지 않도록 시트의 요청을 취소합니다. */
    private fun cancelShareSheetRequests() {
        folderTreeJob?.cancel()
        shareLinkJob?.cancel()
    }

    /** 공유할 폴더를 고를 폴더 트리를 불러옵니다. 실패하면 마지막으로 불러온 트리를 대신 사용합니다. */
    private fun loadFolderTree() {
        folderTreeJob?.cancel()
        folderTreeJob = viewModelScope.launch {
            updateShareSheet { copy(folderTreeStatus = ShareFolderTreeStatus.Loading) }
            try {
                val folderTree = folderRepository.getMyFolderTree()
                updatePersonal { copy(folderTree = folderTree) }
                updateShareSheet {
                    copy(folderTree = folderTree, folderTreeStatus = ShareFolderTreeStatus.Loaded)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.tag(TAG).d(e, "loadFolderTree 실패")
                updateShareSheet {
                    copy(
                        folderTreeStatus = if (folderTree.isEmpty()) {
                            ShareFolderTreeStatus.Failed
                        } else {
                            ShareFolderTreeStatus.Loaded
                        },
                    )
                }
            }
        }
    }

    /**
     * 폴더의 공유 링크를 만듭니다. 이미 만드는 중이면 다시 요청하지 않습니다.
     *
     * @param folderId 공유할 하위 폴더 ID
     */
    private fun createShareLink(folderId: Long) {
        if (state.value.shareSheet?.link == ShareLinkState.Creating) return
        updateShareSheet { copy(link = ShareLinkState.Creating) }

        shareLinkJob = viewModelScope.launch {
            val link = try {
                val createdLink = buildInvitationLink(folderRepository.makeInvitationLink(folderId))
                analyticsLogger.log(AnalyticsEvent.FolderShared(ShareMethod.DEEPLINK))
                ShareLinkState.Created(createdLink)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.tag(TAG).e(e, "createShareLink 실패")
                ShareLinkState.Failed
            }
            updateShareSheet { copy(link = link) }
        }
    }

    /** 이전에 고른 폴더의 링크가 나타나지 않도록 요청을 취소하고 만들기 전으로 되돌립니다. */
    private fun resetShareLink() {
        shareLinkJob?.cancel()
        updateShareSheet { copy(link = ShareLinkState.None) }
    }

    // ===== 공통 =====

    /**
     * 나의 폴더 요청을 실행합니다. 실패하면 화면의 데이터를 그대로 두고 토스트로 알립니다. 서버에 이미 있는
     * 폴더 이름이면 토스트 대신 중복 안내창을 엽니다.
     *
     * @param name 실패 로그에 남길 요청 이름
     * @param notifyFailure 실패를 토스트로 알릴지 여부. 기본 표시로 대신할 수 있는 조회만 `false`
     * @param showLoading 요청하는 동안 로딩 자리표시자를 보여 줄지 여부
     * @param endsEditing 결과와 관계없이 수정이나 삭제 모드를 끝낼지 여부
     * @param block 요청과 결과 반영
     */
    private fun launchRequest(
        name: String,
        notifyFailure: Boolean = true,
        showLoading: Boolean = true,
        endsEditing: Boolean = false,
        block: suspend () -> Unit,
    ): Job = viewModelScope.launch {
        try {
            if (showLoading) withLoading(block) else block()
        } catch (e: CancellationException) {
            throw e
        } catch (_: ApiError.Folder.NameConflict) {
            showSameNameNotice()
        } catch (e: Exception) {
            Timber.tag(TAG).d(e, "%s 실패", name)
            if (notifyFailure) sendEvent(FileEvent.RequestFailed)
        }

        if (endsEditing) endFolderEditing()
    }

    /**
     * 요청하는 동안 로딩을 표시합니다. 여러 요청이 겹치면 모두 끝난 뒤 로딩을 끕니다.
     *
     * @param block 로딩을 표시할 요청
     */
    private suspend fun withLoading(block: suspend () -> Unit) {
        val request = Any()
        loadingRequests += request
        updatePersonal { copy(isLoading = true) }

        try {
            block()
        } finally {
            loadingRequests -= request
            updatePersonal { copy(isLoading = loadingRequests.isNotEmpty()) }
        }
    }

    /** 나의 폴더 영역의 상태만 바꿉니다. */
    private fun updatePersonal(reducer: PersonalFolderState.() -> PersonalFolderState) {
        updateState { copy(personal = personal.reducer()) }
    }

    /** 공유폴더 영역의 상태만 바꿉니다. */
    private fun updateShared(reducer: SharedFolderState.() -> SharedFolderState) {
        updateState { copy(shared = shared.reducer()) }
    }

    /** 공유 시트의 상태만 바꿉니다. 시트가 닫혀 있으면 아무것도 바꾸지 않습니다. */
    private fun updateShareSheet(reducer: ShareSheetState.() -> ShareSheetState) {
        updateState { copy(shareSheet = shareSheet?.reducer()) }
    }

    /** 메뉴와 시트의 열림 상태만 바꿉니다. */
    private fun updateOverlay(reducer: FileOverlayState.() -> FileOverlayState) {
        updateState { copy(overlay = overlay.reducer()) }
    }

    private companion object {
        const val TAG = "FileViewModel"
    }
}

package com.linku.file.presentation

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.LoadStates
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.linku.core.designsystem.component.ModalWindow
import com.linku.core.designsystem.component.TimedCustomToastMessage
import com.linku.core.designsystem.modifier.noRippleClickable
import com.linku.core.designsystem.theme.LinkuPreview
import com.linku.core.designsystem.theme.color.CategoryColorStyle
import com.linku.core.designsystem.theme.linkuColors
import com.linku.core.domain.model.LinkItemInfo
import com.linku.file.domain.model.FolderSimpleInfo
import com.linku.file.domain.model.SharedFolderInfo
import com.linku.file.presentation.ui.FileFab
import com.linku.file.presentation.ui.FileFabItem
import com.linku.file.presentation.ui.bottom.sheet.CategoryEditBottomSheet
import com.linku.file.presentation.ui.bottom.sheet.LinkCategorizationBottomSheet
import com.linku.file.presentation.ui.bottom.sheet.MyFolderEditBottomSheet
import com.linku.file.presentation.ui.bottom.sheet.NewMyFolderBottomSheet
import com.linku.file.presentation.ui.bottom.sheet.ShareBottomSheet
import com.linku.file.presentation.ui.content.CategoryGrid
import com.linku.file.presentation.ui.content.ClassifiedLinksGrid
import com.linku.file.presentation.ui.content.LoadingFoldersGrid
import com.linku.file.presentation.ui.content.MyFoldersGrid
import com.linku.file.presentation.ui.content.SharedFolderEmptyState
import com.linku.file.presentation.ui.content.SharedFolderErrorState
import com.linku.file.presentation.ui.content.SharedFoldersGrid
import com.linku.file.presentation.ui.content.SharedLinksGrid
import com.linku.file.presentation.ui.content.SharedUsersGrid
import com.linku.file.presentation.ui.modal.SharedFolderLeaveDialog
import com.linku.file.presentation.ui.top.bar.FileTopBar
import com.linku.file.presentation.ui.top.bar.SharedFolderDetailTopBar
import com.linku.file.presentation.viewmodel.folder.state.FileNavigationState
import com.linku.file.presentation.viewmodel.folder.state.SharedFolderScope
import com.linku.file.presentation.viewmodel.folder.state.SharedFolderTarget
import com.linku.file.presentation.viewmodel.folder.state.toSharedFolderTarget
import com.linku.file.presentation.viewmodel.shared.state.SharedFolderGroupsContent
import com.linku.file.presentation.viewmodel.shared.state.SharedFolderLoadState
import com.linku.file.presentation.viewmodel.state.FileAction
import com.linku.file.presentation.viewmodel.state.FileOverlayState
import com.linku.file.presentation.viewmodel.state.FileSheet
import com.linku.file.presentation.viewmodel.state.FileState
import com.linku.file.presentation.viewmodel.state.FolderLinksRequest
import com.linku.file.presentation.viewmodel.state.FolderMode
import com.linku.file.presentation.viewmodel.state.PersonalFolderState
import com.linku.file.presentation.viewmodel.state.SharedFolderState
import com.linku.file.presentation.viewmodel.state.canHandleBack
import kotlinx.coroutines.flow.MutableStateFlow
import com.linku.core.designsystem.R as DesignR

/** 플로팅 메뉴 항목을 구분하는 ID입니다. */
private const val FILE_FAB_EDIT_FOLDER_ID = "edit-folder"
private const val FILE_FAB_SHARE_FOLDER_ID = "share-folder"
private const val FILE_FAB_DELETE_FOLDER_ID = "delete-folder"
private const val FILE_FAB_LEAVE_FOLDER_ID = "leave-folder"

/**
 * 파일 화면의 상단 바, 폴더와 링크 목록, 플로팅 메뉴, 편집 시트를 그리는 컴포저블입니다.
 *
 * 플로팅 메뉴와 상세 메뉴의 펼침은 화면을 떠나면 사라져도 되므로 여기서 기억합니다.
 *
 * @param state 그릴 상태
 * @param links 현재 하위 폴더의 링크 목록
 * @param onAction 사용자 입력을 전달하는 콜백
 * @param onLinkClick 나의 폴더 링크 클릭 콜백. 사용자 링크 ID를 전달함
 * @param onSharedLinkClick 공유폴더 링크의 상세 화면으로 이동하는 콜백
 * @param onSearchOpen 검색 화면을 여는 콜백
 */
@Composable
internal fun FileContent(
    state: FileState,
    links: LazyPagingItems<LinkItemInfo>,
    onAction: (FileAction) -> Unit,
    onLinkClick: (Long) -> Unit,
    onSharedLinkClick: () -> Unit,
    onSearchOpen: () -> Unit,
) {
    val location = state.location

    // 위치를 옮기면 펼친 메뉴와 안내가 남지 않도록 처음 상태로 되돌림
    var fileFabExpanded by remember(location) { mutableStateOf(false) }
    var detailMenuExpanded by remember(location) { mutableStateOf(false) }
    var noLeaveNotice by remember(location) { mutableStateOf<String?>(null) }

    val openShareSheet = {
        noLeaveNotice = null
        onAction(FileAction.OnShareClick)
    }

    // 확인창, 공유 시트, 상세 메뉴, 플로팅 메뉴, 상단 메뉴, 모드, 위치의 순서로 하나씩 처리.
    // 화면이 기억하는 두 메뉴의 차례가 아니면 ViewModel에 맡김
    BackHandler(enabled = detailMenuExpanded || fileFabExpanded || state.canHandleBack) {
        when {
            state.shared.leaveTarget != null || state.shareSheet != null ->
                onAction(FileAction.OnBack)
            detailMenuExpanded -> detailMenuExpanded = false
            fileFabExpanded -> fileFabExpanded = false
            else -> onAction(FileAction.OnBack)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            modifier = Modifier
                .fillMaxSize()
                .noRippleClickable { },
            containerColor = MaterialTheme.linkuColors.white,
            topBar = {
                if (location is FileNavigationState.SharedFolderDetail) {
                    SharedDetailTopBar(
                        location = location,
                        nickname = state.nickname,
                        menuExpanded = detailMenuExpanded,
                        onMenuExpandedChange = { detailMenuExpanded = it },
                        onBack = { onAction(FileAction.OnBack) },
                        onShare = openShareSheet,
                        onLeave = { onAction(FileAction.OnLeaveClick(location.folder)) },
                    )
                } else {
                    FolderTopBar(
                        location = location,
                        personal = state.personal,
                        overlay = state.overlay,
                        onAction = onAction,
                        onSearchClick = {
                            onAction(FileAction.OnSearchOpen)
                            onSearchOpen()
                        },
                    )
                }
            },
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        start = innerPadding.calculateStartPadding(LocalLayoutDirection.current),
                        top = innerPadding.calculateTopPadding(),
                        end = innerPadding.calculateEndPadding(LocalLayoutDirection.current),
                        bottom = 0.dp,
                    ),
            ) {
                // 위치별 폴더나 링크 목록
                when (location) {
                    FileNavigationState.PersonalTop -> ParentFoldersContent(
                        personal = state.personal,
                        isEditMode = state.mode == FolderMode.Edit,
                        onAction = onAction,
                    )
                    is FileNavigationState.PersonalBottom -> SubFoldersContent(
                        parentFolder = location.parentFolder,
                        personal = state.personal,
                        mode = state.mode,
                        onAction = onAction,
                        onLinkClick = onLinkClick,
                    )
                    is FileNavigationState.PersonalLinks -> key(location.folder.folderId) {
                        FolderLinksContent(
                            folderId = location.folder.folderId,
                            personal = state.personal,
                            links = links,
                            onAction = onAction,
                            onLinkClick = onLinkClick,
                        )
                    }
                    FileNavigationState.SharedFolderGroups -> SharedGroupsContent(
                        shared = state.shared,
                        onAction = onAction,
                    )
                    is FileNavigationState.SharedFolderList -> SharedListContent(
                        shared = state.shared,
                        isLeaveMode = state.mode == FolderMode.Leave,
                        onAction = onAction,
                    )
                    is FileNavigationState.SharedFolderDetail -> SharedDetailContent(
                        shared = state.shared,
                        onAction = onAction,
                        onSharedLinkClick = onSharedLinkClick,
                    )
                }

                // 플로팅 메뉴
                FolderFab(
                    location = location,
                    shared = state.shared,
                    expanded = fileFabExpanded,
                    onExpandedChange = { fileFabExpanded = it },
                    onModeSelect = { mode -> onAction(FileAction.OnModeSelect(mode)) },
                    onShareClick = openShareSheet,
                    onNoFolderToLeave = { notice -> noLeaveNotice = notice },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 20.dp, bottom = 10.dp),
                )
            }
        }

        // 나갈 공유폴더가 없다는 안내
        TimedCustomToastMessage(
            visible = noLeaveNotice != null,
            toastMessage = noLeaveNotice.orEmpty(),
            onDismiss = { noLeaveNotice = null },
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 94.dp),
        )
    }

    FileSheets(
        overlay = state.overlay,
        parentFolderName = state.selectedParentFolder?.folderName.orEmpty(),
        notCategorizationLinks = state.personal.notCategorizationLinks,
        onAction = onAction,
    )

    // 하위 폴더 추가와 이름 변경의 이름 중복 안내창
    ModalWindow(
        visible = state.overlay.isSameNameNoticeVisible,
        onDismiss = { onAction(FileAction.OnSameNameNoticeDismiss) },
        title = "이미 존재하는 폴더명입니다.",
        positiveText = "확인"
    ) {}

    // 공유폴더 나가기 확인창
    SharedFolderLeaveDialog(
        visible = state.shared.leaveTarget != null,
        isLeaving = state.shared.isLeaving,
        title = stringResource(R.string.shared_folder_leave_dialog_title),
        message = stringResource(R.string.shared_folder_leave_dialog_message),
        confirmLabel = stringResource(R.string.shared_folder_leave_dialog_confirm),
        dismissLabel = stringResource(R.string.shared_folder_leave_dialog_cancel),
        onConfirm = { onAction(FileAction.OnLeaveConfirm) },
        onDismiss = { onAction(FileAction.OnLeaveDismiss) },
    )

    // 폴더 공유 시트
    state.shareSheet?.let { shareSheet ->
        ShareBottomSheet(
            state = shareSheet,
            onFolderTreeRetry = { onAction(FileAction.OnShareFolderTreeRetryClick) },
            onFolderChange = { onAction(FileAction.OnShareFolderChange) },
            onLinkCreate = { folderId -> onAction(FileAction.OnShareLinkCreateClick(folderId)) },
            onLinkFailureDismiss = { onAction(FileAction.OnShareLinkFailureDismiss) },
            onDismissRequest = { onAction(FileAction.OnShareSheetDismiss) },
        )
    }
}

/**
 * 공유폴더 상세의 상단 바에 문구를 연결하는 컴포저블입니다.
 *
 * @param location 보고 있는 공유폴더와 소유 관계
 * @param nickname 내가 공유한 폴더의 소유자로 표시할 닉네임. 없으면 기본 문구를 표시
 * @param menuExpanded 상세 메뉴가 펼쳐졌는지 여부
 * @param onMenuExpandedChange 상세 메뉴의 펼침 변경 콜백
 * @param onBack 폴더 목록으로 돌아가는 콜백
 * @param onShare 폴더 공유하기 선택 콜백
 * @param onLeave 폴더 나가기 선택 콜백
 */
@Composable
private fun SharedDetailTopBar(
    location: FileNavigationState.SharedFolderDetail,
    nickname: String?,
    menuExpanded: Boolean,
    onMenuExpandedChange: (Boolean) -> Unit,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onLeave: () -> Unit,
) {
    val ownedGroupLabel = stringResource(R.string.shared_folder_owned_group)

    SharedFolderDetailTopBar(
        folderName = location.folder.folderName,
        title = stringResource(R.string.shared_folder_detail_title),
        scopeLabel = when (val scope = location.scope) {
            SharedFolderScope.SharedByMe -> nickname.orEmpty().ifBlank { ownedGroupLabel }
            is SharedFolderScope.SharedWithMeBy -> scope.ownerNickname
        },
        menuExpanded = menuExpanded,
        backContentDescription = stringResource(R.string.shared_folder_detail_back_description),
        moreContentDescription = stringResource(R.string.shared_folder_detail_more_description),
        shareLabel = stringResource(R.string.file_floating_menu_share_folder),
        leaveLabel = stringResource(R.string.shared_folder_leave),
        onMenuExpandedChange = onMenuExpandedChange,
        onBack = onBack,
        onShare = onShare,
        onLeave = onLeave,
    )
}

/**
 * 공유폴더 상세를 뺀 나머지 위치의 상단 바에 상태와 문구를 연결하는 컴포저블입니다.
 *
 * @param location 보고 있는 폴더 위치
 * @param personal 메뉴에 표시할 폴더, 색상, 정렬
 * @param overlay 상단 메뉴의 펼침 상태
 * @param onAction 메뉴 선택을 전달하는 콜백
 * @param onSearchClick 검색 영역 클릭 콜백
 */
@Composable
private fun FolderTopBar(
    location: FileNavigationState,
    personal: PersonalFolderState,
    overlay: FileOverlayState,
    onAction: (FileAction) -> Unit,
    onSearchClick: () -> Unit,
) {
    FileTopBar(
        location = location,
        parentFolders = personal.parentFolders,
        subFolders = personal.subFolders,
        categoryColorMap = personal.categoryColorMap,
        topMenuExpanded = overlay.topMenuExpanded,
        bottomMenuExpanded = overlay.bottomMenuExpanded,
        parentFolderSort = personal.parentFolderSort,
        personalScopeLabel = stringResource(R.string.file_scope_personal),
        sharedScopeLabel = stringResource(R.string.file_scope_shared),
        sharedListScopeLabel = (location as? FileNavigationState.SharedFolderList)?.let { list ->
            when (val scope = list.scope) {
                SharedFolderScope.SharedByMe -> stringResource(R.string.shared_folder_owned_group)
                is SharedFolderScope.SharedWithMeBy ->
                    stringResource(R.string.shared_folder_received_group, scope.ownerNickname)
            }
        },
        onTopMenuExpandedChange = { onAction(FileAction.OnTopMenuExpandedChange(it)) },
        onBottomMenuExpandedChange = { onAction(FileAction.OnBottomMenuExpandedChange(it)) },
        onParentFolderClick = { onAction(FileAction.OnParentFolderClick(it)) },
        onSubFolderClick = { onAction(FileAction.OnSubFolderClick(it)) },
        onParentFolderSortSelected = { onAction(FileAction.OnParentFolderSortSelect(it)) },
        onSearchClick = onSearchClick,
        onSelectPersonalScope = { onAction(FileAction.OnPersonalScopeClick) },
        onSelectSharedScope = { onAction(FileAction.OnSharedScopeClick) },
    )
}

/**
 * 나의 폴더의 상위 폴더 목록을 그리는 컴포저블입니다.
 *
 * @param personal 상위 폴더, 색상, 로딩 여부
 * @param isEditMode 수정 모드인지 여부
 * @param onAction 폴더 클릭과 수정 입력을 전달하는 콜백
 */
@Composable
private fun ParentFoldersContent(
    personal: PersonalFolderState,
    isEditMode: Boolean,
    onAction: (FileAction) -> Unit,
) {
    if (personal.isLoading) {
        LoadingFoldersGrid(modifier = Modifier.fillMaxSize())
        return
    }

    CategoryGrid(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(
            top = 20.dp,
            start = 20.dp,
            end = 20.dp,
            bottom = 60.dp,
        ),
        categories = personal.parentFolders,
        categoryColorMap = personal.categoryColorMap,
        isEditMode = isEditMode,
        onFolderClick = { onAction(FileAction.OnParentFolderClick(it)) },
        onFolderEditClick = { onAction(FileAction.OnCategoryEditClick(it)) },
        onBookmarkClick = { onAction(FileAction.OnBookmarkClick(it)) },
    )
}

/**
 * 상위 폴더에 담긴 하위 폴더와 미분류 링크를 그리는 컴포저블입니다.
 *
 * @param parentFolder 열어 본 상위 폴더. 폴더 색상을 정하는 데 사용
 * @param personal 하위 폴더, 미분류 링크, 색상, 로딩 여부
 * @param mode 켜져 있는 모드. 수정이나 삭제에 따라 폴더 카드의 모양과 동작이 달라짐
 * @param onAction 폴더와 링크 입력을 전달하는 콜백
 * @param onLinkClick 미분류 링크 클릭 콜백. 사용자 링크 ID를 전달함
 */
@Composable
private fun SubFoldersContent(
    parentFolder: FolderSimpleInfo,
    personal: PersonalFolderState,
    mode: FolderMode,
    onAction: (FileAction) -> Unit,
    onLinkClick: (Long) -> Unit,
) {
    if (personal.isLoading) {
        LoadingFoldersGrid(modifier = Modifier.fillMaxSize())
        return
    }

    MyFoldersGrid(
        folders = personal.subFolders,
        notCategorizationLinks = personal.notCategorizationLinks,
        selectedTopFolderColorStyle = personal.categoryColorMap[parentFolder.folderName]
            ?: CategoryColorStyle.categoryStyleList[0],
        isEditMode = mode == FolderMode.Edit,
        isDeleteMode = mode == FolderMode.Delete,
        onAddFolderClick = { onAction(FileAction.OnAddFolderClick) },
        onFolderClick = { onAction(FileAction.OnSubFolderClick(it)) },
        onFolderEditClick = { onAction(FileAction.OnSubFolderEditClick(it)) },
        onChangeSharingClick = { onAction(FileAction.OnFolderToPrivate(it)) },
        onDeleteFolder = { onAction(FileAction.OnFolderDelete(it)) },
        onLinkClick = onLinkClick,
        onDeleteNotCategorizationLink = {
            onAction(FileAction.OnNotCategorizationLinkDelete(it))
        },
    )
}

/**
 * 하위 폴더에 담긴 링크 목록을 그리는 컴포저블입니다.
 *
 * 방금 분류한 링크는 서버 목록에 도착하기 전까지 먼저 보여 줍니다.
 *
 * @param folderId 열어 본 하위 폴더 ID
 * @param personal 링크 요청, 방금 분류한 링크, 로딩 여부
 * @param links 서버에서 페이지 단위로 불러온 링크 목록
 * @param onAction 링크 추가와 삭제 입력을 전달하는 콜백
 * @param onLinkClick 링크 클릭 콜백. 사용자 링크 ID를 전달함
 */
@Composable
private fun FolderLinksContent(
    folderId: Long,
    personal: PersonalFolderState,
    links: LazyPagingItems<LinkItemInfo>,
    onAction: (FileAction) -> Unit,
    onLinkClick: (Long) -> Unit,
) {
    val linksRequest = personal.linksRequest
    val refreshState = links.loadState.refresh

    // 새 폴더의 첫 페이지가 도착하기 전까지 이전 폴더의 목록이 남아 있으므로 소속을 먼저 확인
    val loadedServerLinks = links.itemSnapshotList.items
    val snapshotBelongsToCurrentFolder = loadedServerLinks.all { link ->
        link.parentFolderId == folderId
    }
    val loadedServerLinkIds = loadedServerLinks.mapTo(mutableSetOf()) { link -> link.userLinkuId }

    // 방금 분류한 링크 가운데 서버 목록에 아직 없는 것만 따로 표시
    val categorizedLinks = personal.categorizedLinks[folderId].orEmpty()
    val categorizedLinkIds = categorizedLinks.mapTo(mutableSetOf()) { link -> link.userLinkuId }
    val optimisticLinks = categorizedLinks
        .filterNot { link -> link.userLinkuId in loadedServerLinkIds }
    val hasVisibleLinks = links.itemCount > 0 || optimisticLinks.isNotEmpty()

    // 서버 목록이나 방금 분류한 링크가 바뀔 때마다 서버에 도착한 링크를 알림
    LaunchedEffect(
        folderId,
        linksRequest?.generation,
        snapshotBelongsToCurrentFolder,
        loadedServerLinkIds,
        categorizedLinkIds,
    ) {
        if (linksRequest?.folderId == folderId && snapshotBelongsToCurrentFolder) {
            onAction(FileAction.OnLinksLoaded(folderId, loadedServerLinkIds))
        }
    }

    when {
        linksRequest?.folderId != folderId || personal.isLoading -> {
            LoadingFoldersGrid(modifier = Modifier.fillMaxSize())
        }
        refreshState is LoadState.Error &&
            (!snapshotBelongsToCurrentFolder || !hasVisibleLinks) -> {
            SharedFolderErrorState(
                title = stringResource(R.string.classified_links_load_failed),
                retryLabel = stringResource(R.string.classified_links_retry),
                onRetry = links::retry,
                modifier = Modifier.fillMaxSize(),
            )
        }
        !snapshotBelongsToCurrentFolder ||
            refreshState is LoadState.Loading && !hasVisibleLinks -> {
            LoadingFoldersGrid(modifier = Modifier.fillMaxSize())
        }
        else -> {
            ClassifiedLinksGrid(
                links = links,
                optimisticLinks = optimisticLinks,
                hasNotCategorizationLinks = personal.notCategorizationLinks.isNotEmpty(),
                onLinkCategorizationClick = { onAction(FileAction.OnLinkCategorizationClick) },
                onLinkClick = onLinkClick,
                onDeleteLink = { onAction(FileAction.OnLinkDelete(it)) },
            )
        }
    }
}

/**
 * 공유폴더의 그룹을 그리는 컴포저블입니다.
 *
 * @param shared 그룹의 조회 상태
 * @param onAction 그룹 클릭과 다시 시도를 전달하는 콜백
 */
@Composable
private fun SharedGroupsContent(
    shared: SharedFolderState,
    onAction: (FileAction) -> Unit,
) {
    val context = LocalContext.current

    when (val groups = shared.groups) {
        SharedFolderLoadState.Initial,
        SharedFolderLoadState.Loading,
        -> LoadingFoldersGrid(modifier = Modifier.fillMaxSize())
        is SharedFolderLoadState.Content -> SharedUsersGrid(
            receivedGroups = groups.value.receivedGroups,
            ownedGroupLabel = stringResource(R.string.shared_folder_owned_group),
            receivedSectionTitle = stringResource(R.string.shared_folder_received_section),
            receivedCountText = groups.value.receivedGroups.size.toString(),
            receivedGroupLabel = { group ->
                context.getString(R.string.shared_folder_received_group, group.nickname)
            },
            emptyTitle = stringResource(R.string.shared_folder_groups_empty_title),
            emptySubtitle = stringResource(R.string.shared_folder_groups_empty_subtitle),
            onOwnedGroupClick = {
                onAction(FileAction.OnSharedGroupClick(SharedFolderScope.SharedByMe))
            },
            onReceivedGroupClick = { group ->
                onAction(
                    FileAction.OnSharedGroupClick(
                        SharedFolderScope.SharedWithMeBy(
                            ownerUserId = group.userId,
                            ownerNickname = group.nickname,
                        ),
                    ),
                )
            },
            modifier = Modifier.fillMaxSize(),
        )
        SharedFolderLoadState.Empty -> SharedFolderEmptyState(
            title = stringResource(R.string.shared_folder_groups_empty_title),
            subtitle = stringResource(R.string.shared_folder_groups_empty_subtitle),
            modifier = Modifier.fillMaxSize(),
        )
        is SharedFolderLoadState.Error -> SharedErrorContent(onAction = onAction)
    }
}

/**
 * 한 그룹에 속한 공유폴더 목록을 그리는 컴포저블입니다.
 *
 * @param shared 폴더 목록의 조회 상태
 * @param isLeaveMode 나가기 모드인지 여부. 켜져 있으면 폴더를 길게 눌러 나감
 * @param onAction 폴더 클릭, 나가기, 다시 시도를 전달하는 콜백
 */
@Composable
private fun SharedListContent(
    shared: SharedFolderState,
    isLeaveMode: Boolean,
    onAction: (FileAction) -> Unit,
) {
    val context = LocalContext.current

    when (val list = shared.list) {
        SharedFolderLoadState.Initial,
        SharedFolderLoadState.Loading,
        -> LoadingFoldersGrid(modifier = Modifier.fillMaxSize())
        is SharedFolderLoadState.Content -> SharedFoldersGrid(
            folderList = list.value,
            isLeaveMode = isLeaveMode,
            onFolderClick = { folder ->
                onAction(FileAction.OnSharedFolderClick(folder.toSharedFolderTarget()))
            },
            onFolderLongClick = { folder ->
                onAction(FileAction.OnLeaveClick(folder.toSharedFolderTarget()))
            },
            onLongClickLabel = { folder ->
                context.getString(R.string.shared_folder_leave_select_action, folder.folderName)
            },
            modifier = Modifier.fillMaxSize(),
        )
        SharedFolderLoadState.Empty -> SharedFolderEmptyState(
            title = stringResource(R.string.shared_folder_list_empty_title),
            subtitle = stringResource(R.string.shared_folder_list_empty_subtitle),
            modifier = Modifier.fillMaxSize(),
        )
        is SharedFolderLoadState.Error -> SharedErrorContent(onAction = onAction)
    }
}

/**
 * 공유폴더에 담긴 링크 목록을 그리는 컴포저블입니다.
 *
 * @param shared 링크 목록의 조회 상태
 * @param onAction 링크 클릭과 다시 시도를 전달하는 콜백
 * @param onSharedLinkClick 링크 상세 화면으로 이동하는 콜백. 누른 링크를 먼저 [onAction]으로 저장한 뒤 호출함
 */
@Composable
private fun SharedDetailContent(
    shared: SharedFolderState,
    onAction: (FileAction) -> Unit,
    onSharedLinkClick: () -> Unit,
) {
    when (val detail = shared.detail) {
        SharedFolderLoadState.Initial,
        SharedFolderLoadState.Loading,
        -> LoadingFoldersGrid(modifier = Modifier.fillMaxSize())
        is SharedFolderLoadState.Content -> SharedLinksGrid(
            links = detail.value,
            onLinkClick = { link ->
                // 상세 화면은 저장된 링크를 바로 읽으므로 이동보다 먼저 저장
                onAction(FileAction.OnSharedLinkClick(link))
                onSharedLinkClick()
            },
            modifier = Modifier.fillMaxSize(),
        )
        SharedFolderLoadState.Empty -> SharedFolderEmptyState(
            title = stringResource(R.string.shared_folder_detail_empty_title),
            subtitle = stringResource(R.string.shared_folder_detail_empty_subtitle),
            modifier = Modifier.fillMaxSize(),
        )
        is SharedFolderLoadState.Error -> SharedErrorContent(onAction = onAction)
    }
}

/**
 * 공유폴더를 불러오지 못했을 때의 안내와 다시 시도 버튼을 그리는 컴포저블입니다.
 *
 * @param onAction 다시 시도를 전달하는 콜백
 */
@Composable
private fun SharedErrorContent(onAction: (FileAction) -> Unit) {
    SharedFolderErrorState(
        title = stringResource(R.string.shared_folder_load_failed),
        retryLabel = stringResource(R.string.shared_folder_retry),
        onRetry = { onAction(FileAction.OnSharedRetryClick) },
    )
}

/**
 * 위치에 맞는 항목을 담은 플로팅 메뉴를 그리는 컴포저블입니다. 링크 목록과 공유폴더 그룹에는 표시하지 않습니다.
 *
 * @param location 메뉴 항목을 정할 폴더 위치
 * @param shared 나갈 수 있는 폴더가 있는지 확인할 공유폴더 상태
 * @param expanded 메뉴가 펼쳐졌는지 여부
 * @param onExpandedChange 메뉴의 펼침 변경 콜백
 * @param onModeSelect 수정, 삭제, 나가기 모드 선택 콜백
 * @param onShareClick 폴더 공유하기 선택 콜백
 * @param onNoFolderToLeave 나갈 폴더가 없을 때 호출되는 콜백. 안내 문구를 전달함
 * @param modifier 버튼의 배치에 적용할 Modifier
 */
@Composable
private fun FolderFab(
    location: FileNavigationState,
    shared: SharedFolderState,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onModeSelect: (FolderMode) -> Unit,
    onShareClick: () -> Unit,
    onNoFolderToLeave: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val items = remember(location) { fileFabItems(location) } ?: return

    FileFab(
        items = items,
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        onItemClick = { item ->
            when (item.id) {
                FILE_FAB_EDIT_FOLDER_ID -> onModeSelect(FolderMode.Edit)
                FILE_FAB_SHARE_FOLDER_ID -> onShareClick()
                FILE_FAB_DELETE_FOLDER_ID -> {
                    onModeSelect(FolderMode.Delete)
                    Toast.makeText(
                        context,
                        R.string.file_delete_folder_long_press_guide,
                        Toast.LENGTH_SHORT,
                    ).show()
                }
                FILE_FAB_LEAVE_FOLDER_ID -> when (shared.list) {
                    is SharedFolderLoadState.Content -> {
                        onModeSelect(FolderMode.Leave)
                        Toast.makeText(
                            context,
                            R.string.shared_folder_leave_long_press_guide,
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                    // 나갈 폴더가 없으면 모드를 켜지 않고 안내만 표시
                    SharedFolderLoadState.Empty -> {
                        val isOwned = (location as? FileNavigationState.SharedFolderList)?.scope ==
                            SharedFolderScope.SharedByMe
                        onNoFolderToLeave(
                            context.getString(
                                if (isOwned) {
                                    R.string.shared_folder_owned_none_to_leave
                                } else {
                                    R.string.shared_folder_received_none_to_leave
                                },
                            ),
                        )
                    }
                    else -> Unit
                }
            }
        },
        modifier = modifier,
    )
}

/**
 * 위치에서 쓸 수 있는 플로팅 메뉴 항목을 반환합니다.
 *
 * @param location 폴더 위치
 * @return 위에서부터 보여 줄 항목. 플로팅 메뉴가 없는 위치면 `null`
 */
private fun fileFabItems(location: FileNavigationState): List<FileFabItem>? {
    val editItem = FileFabItem(
        id = FILE_FAB_EDIT_FOLDER_ID,
        labelRes = R.string.file_floating_menu_edit_folder,
        iconRes = DesignR.drawable.ic_file_floating_menu_edit,
        iconSize = DpSize(18.001.dp, 18.001.dp),
    )
    val shareItem = FileFabItem(
        id = FILE_FAB_SHARE_FOLDER_ID,
        labelRes = R.string.file_floating_menu_share_folder,
        iconRes = DesignR.drawable.ic_file_floating_menu_share,
        iconSize = DpSize(19.dp, 19.dp),
        rotationDegrees = -90f,
    )

    return when (location) {
        FileNavigationState.PersonalTop -> listOf(editItem, shareItem)
        is FileNavigationState.PersonalBottom -> listOf(
            editItem,
            shareItem,
            FileFabItem(
                id = FILE_FAB_DELETE_FOLDER_ID,
                labelRes = R.string.file_floating_menu_delete_folder,
                iconRes = DesignR.drawable.ic_file_floating_menu_delete,
                iconSize = DpSize(17.5.dp, 21.dp),
            ),
        )
        is FileNavigationState.SharedFolderList -> listOf(
            shareItem,
            FileFabItem(
                id = FILE_FAB_LEAVE_FOLDER_ID,
                labelRes = R.string.shared_folder_leave,
                iconRes = DesignR.drawable.ic_file_floating_menu_leave,
                iconSize = DpSize(19.dp, 19.dp),
            ),
        )
        is FileNavigationState.PersonalLinks,
        FileNavigationState.SharedFolderGroups,
        is FileNavigationState.SharedFolderDetail,
        -> null
    }
}

/**
 * 나의 폴더의 편집 시트 4개를 연결하는 컴포저블입니다. 열려 있는 시트 하나만 보입니다.
 *
 * @param overlay 열려 있는 시트와 수정할 폴더
 * @param parentFolderName 링크 추가 시트에 표시할 상위 폴더 이름
 * @param notCategorizationLinks 링크 추가 시트에서 고를 미분류 링크 목록
 * @param onAction 시트의 확인과 닫기를 전달하는 콜백
 */
@Composable
private fun FileSheets(
    overlay: FileOverlayState,
    parentFolderName: String,
    notCategorizationLinks: List<LinkItemInfo>,
    onAction: (FileAction) -> Unit,
) {
    val dismissSheet = { onAction(FileAction.OnSheetDismiss) }

    // 상위 폴더 색상 변경
    CategoryEditBottomSheet(
        visible = overlay.openSheet == FileSheet.CategoryEdit,
        onConfirm = { colorId, colorStyle ->
            onAction(FileAction.OnCategoryColorConfirm(colorId, colorStyle))
        },
        onDismiss = dismissSheet,
    )

    // 하위 폴더 추가
    NewMyFolderBottomSheet(
        visible = overlay.openSheet == FileSheet.NewFolder,
        onConfirm = { name -> onAction(FileAction.OnNewFolderConfirm(name)) },
        onDismiss = dismissSheet,
    )

    // 하위 폴더 이름 변경
    MyFolderEditBottomSheet(
        visible = overlay.openSheet == FileSheet.FolderEdit,
        folder = overlay.folderToEdit,
        onConfirm = { name -> onAction(FileAction.OnFolderNameConfirm(name)) },
        onDismiss = dismissSheet,
    )

    // 미분류 링크를 하위 폴더에 추가
    LinkCategorizationBottomSheet(
        visible = overlay.openSheet == FileSheet.LinkCategorization,
        parentFolderName = parentFolderName,
        links = notCategorizationLinks,
        onConfirm = { selectedLinks ->
            onAction(FileAction.OnLinksCategorizeConfirm(selectedLinks))
        },
        onDismiss = dismissSheet,
    )
}

// ===== 프리뷰 =====

private val previewParentFolders = listOf(
    FolderSimpleInfo(1L, "여행", 0L, isBookmarked = true),
    FolderSimpleInfo(2L, "맛집", 0L, isBookmarked = false),
    FolderSimpleInfo(3L, "개발", 0L, isBookmarked = false),
    FolderSimpleInfo(4L, "인테리어", 0L, isBookmarked = false),
)

private val previewSubFolders = listOf(
    FolderSimpleInfo(11L, "제주도", 1L, isBookmarked = false, isSharing = "share"),
    FolderSimpleInfo(12L, "교토 봄 여행 준비", 1L, isBookmarked = false),
    FolderSimpleInfo(13L, "캠핑", 1L, isBookmarked = false),
)

private val previewLinks = listOf(
    previewLink(id = 101L, title = "제주도 3박 4일 여행 코스"),
    previewLink(id = 102L, title = "렌터카 없이 다니는 제주 여행지 모음"),
    previewLink(id = 103L, title = "협재 해수욕장 근처 카페"),
)

private val previewPersonal = PersonalFolderState(
    serverParentFolders = previewParentFolders,
    categoryColorMap = previewParentFolders
        .zip(CategoryColorStyle.categoryStyleList)
        .associate { (folder, style) -> folder.folderName to style },
    subFolders = previewSubFolders,
    notCategorizationLinks = previewLinks.take(2),
    linksRequest = FolderLinksRequest(folderId = 11L, generation = 1L),
)

private val previewSubFolderLocation =
    FileNavigationState.PersonalBottom(previewParentFolders[0])

private val previewLinksLocation =
    FileNavigationState.PersonalLinks(previewParentFolders[0], previewSubFolders[0])

private val previewSharedScope =
    SharedFolderScope.SharedWithMeBy(ownerUserId = 42L, ownerNickname = "세나")

private val previewSharedListLocation = FileNavigationState.SharedFolderList(previewSharedScope)

private val previewSharedDetailLocation = FileNavigationState.SharedFolderDetail(
    scope = previewSharedScope,
    folder = SharedFolderTarget(folderId = 11L, folderName = "제주도"),
)

/** 프리뷰에 쓸 제주도 폴더의 링크를 만듭니다. */
private fun previewLink(id: Long, title: String) = LinkItemInfo(
    userLinkuId = id,
    parentFolderId = 11L,
    title = title,
    url = "https://example.com/$id",
    tags = listOf("여행", "제주"),
    linkuImageUrl = null,
    createdAt = null,
)

/**
 * 프리뷰의 상태만 바꿔 가며 파일 화면을 그리는 컴포저블입니다.
 *
 * @param state 그릴 상태
 * @param pagedLinks 하위 폴더의 링크 목록에 보여 줄 첫 페이지
 */
@Composable
private fun FileContentPreview(
    state: FileState,
    pagedLinks: PagingData<LinkItemInfo> = PagingData.empty(),
) {
    LinkuPreview {
        FileContent(
            state = state,
            links = remember { MutableStateFlow(pagedLinks) }.collectAsLazyPagingItems(),
            onAction = {},
            onLinkClick = {},
            onSharedLinkClick = {},
            onSearchOpen = {},
        )
    }
}

/** 첫 페이지의 조회 상태만 정한 빈 링크 목록을 만듭니다. */
private fun previewEmptyPage(refresh: LoadState) = PagingData.empty<LinkItemInfo>(
    sourceLoadStates = LoadStates(
        refresh = refresh,
        prepend = LoadState.NotLoading(endOfPaginationReached = true),
        append = LoadState.NotLoading(endOfPaginationReached = true),
    ),
)

@Preview(name = "상위 폴더 - 로딩", widthDp = 412, heightDp = 915)
@Composable
private fun ParentFoldersLoadingPreview() {
    FileContentPreview(FileState(personal = PersonalFolderState(isLoading = true)))
}

@Preview(name = "상위 폴더 - 목록", widthDp = 412, heightDp = 915)
@Composable
private fun ParentFoldersPreview() {
    FileContentPreview(FileState(personal = previewPersonal))
}

@Preview(name = "상위 폴더 - 빈 목록", widthDp = 412, heightDp = 915)
@Composable
private fun ParentFoldersEmptyPreview() {
    FileContentPreview(FileState())
}

@Preview(name = "상위 폴더 - 수정 모드", widthDp = 412, heightDp = 915)
@Composable
private fun ParentFoldersEditPreview() {
    FileContentPreview(FileState(mode = FolderMode.Edit, personal = previewPersonal))
}

@Preview(name = "하위 폴더 - 로딩", widthDp = 412, heightDp = 915)
@Composable
private fun SubFoldersLoadingPreview() {
    FileContentPreview(
        FileState(
            location = previewSubFolderLocation,
            personal = previewPersonal.copy(isLoading = true),
        ),
    )
}

@Preview(name = "하위 폴더 - 목록", widthDp = 412, heightDp = 915)
@Composable
private fun SubFoldersPreview() {
    FileContentPreview(
        FileState(location = previewSubFolderLocation, personal = previewPersonal),
    )
}

@Preview(name = "하위 폴더 - 빈 목록", widthDp = 412, heightDp = 915)
@Composable
private fun SubFoldersEmptyPreview() {
    FileContentPreview(
        FileState(
            location = previewSubFolderLocation,
            personal = previewPersonal.copy(
                subFolders = emptyList(),
                notCategorizationLinks = emptyList(),
            ),
        ),
    )
}

@Preview(name = "하위 폴더 - 수정 모드", widthDp = 412, heightDp = 915)
@Composable
private fun SubFoldersEditPreview() {
    FileContentPreview(
        FileState(
            location = previewSubFolderLocation,
            mode = FolderMode.Edit,
            personal = previewPersonal,
        ),
    )
}

@Preview(name = "하위 폴더 - 삭제 모드", widthDp = 412, heightDp = 915)
@Composable
private fun SubFoldersDeletePreview() {
    FileContentPreview(
        FileState(
            location = previewSubFolderLocation,
            mode = FolderMode.Delete,
            personal = previewPersonal,
        ),
    )
}

@Preview(name = "폴더 링크 - 로딩", widthDp = 412, heightDp = 915)
@Composable
private fun FolderLinksLoadingPreview() {
    FileContentPreview(
        state = FileState(location = previewLinksLocation, personal = previewPersonal),
        pagedLinks = previewEmptyPage(refresh = LoadState.Loading),
    )
}

@Preview(name = "폴더 링크 - 목록", widthDp = 412, heightDp = 915)
@Composable
private fun FolderLinksPreview() {
    FileContentPreview(
        state = FileState(location = previewLinksLocation, personal = previewPersonal),
        pagedLinks = PagingData.from(previewLinks),
    )
}

@Preview(name = "폴더 링크 - 빈 목록", widthDp = 412, heightDp = 915)
@Composable
private fun FolderLinksEmptyPreview() {
    FileContentPreview(
        state = FileState(location = previewLinksLocation, personal = previewPersonal),
        pagedLinks = previewEmptyPage(
            refresh = LoadState.NotLoading(endOfPaginationReached = true),
        ),
    )
}

@Preview(name = "폴더 링크 - 오류", widthDp = 412, heightDp = 915)
@Composable
private fun FolderLinksErrorPreview() {
    FileContentPreview(
        state = FileState(location = previewLinksLocation, personal = previewPersonal),
        pagedLinks = previewEmptyPage(refresh = LoadState.Error(IllegalStateException())),
    )
}

@Preview(name = "공유폴더 그룹 - 로딩", widthDp = 412, heightDp = 915)
@Composable
private fun SharedGroupsLoadingPreview() {
    FileContentPreview(
        FileState(
            location = FileNavigationState.SharedFolderGroups,
            shared = SharedFolderState(groups = SharedFolderLoadState.Loading),
        ),
    )
}

@Preview(name = "공유폴더 그룹 - 목록", widthDp = 412, heightDp = 915)
@Composable
private fun SharedGroupsPreview() {
    FileContentPreview(
        FileState(
            location = FileNavigationState.SharedFolderGroups,
            shared = SharedFolderState(
                groups = SharedFolderLoadState.Content(
                    SharedFolderGroupsContent(
                        ownedFolders = emptyList(),
                        receivedGroups = listOf(
                            SharedFolderInfo(42L, "세나", previewSubFolders),
                            SharedFolderInfo(43L, "여행을 좋아하는 사람", emptyList()),
                        ),
                    ),
                ),
            ),
        ),
    )
}

@Preview(name = "공유폴더 그룹 - 공유받은 폴더 없음", widthDp = 412, heightDp = 915)
@Composable
private fun SharedGroupsEmptyPreview() {
    FileContentPreview(
        FileState(
            location = FileNavigationState.SharedFolderGroups,
            shared = SharedFolderState(
                groups = SharedFolderLoadState.Content(
                    SharedFolderGroupsContent(
                        ownedFolders = emptyList(),
                        receivedGroups = emptyList(),
                    ),
                ),
            ),
        ),
    )
}

@Preview(name = "공유폴더 그룹 - 오류", widthDp = 412, heightDp = 915)
@Composable
private fun SharedGroupsErrorPreview() {
    FileContentPreview(
        FileState(
            location = FileNavigationState.SharedFolderGroups,
            shared = SharedFolderState(groups = SharedFolderLoadState.Error(message = null)),
        ),
    )
}

@Preview(name = "공유폴더 목록 - 로딩", widthDp = 412, heightDp = 915)
@Composable
private fun SharedListLoadingPreview() {
    FileContentPreview(
        FileState(
            location = previewSharedListLocation,
            shared = SharedFolderState(list = SharedFolderLoadState.Loading),
        ),
    )
}

@Preview(name = "공유폴더 목록 - 목록", widthDp = 412, heightDp = 915)
@Composable
private fun SharedListPreview() {
    FileContentPreview(
        FileState(
            location = previewSharedListLocation,
            shared = SharedFolderState(list = SharedFolderLoadState.Content(previewSubFolders)),
        ),
    )
}

@Preview(name = "공유폴더 목록 - 빈 목록", widthDp = 412, heightDp = 915)
@Composable
private fun SharedListEmptyPreview() {
    FileContentPreview(
        FileState(
            location = previewSharedListLocation,
            shared = SharedFolderState(list = SharedFolderLoadState.Empty),
        ),
    )
}

@Preview(name = "공유폴더 목록 - 오류", widthDp = 412, heightDp = 915)
@Composable
private fun SharedListErrorPreview() {
    FileContentPreview(
        FileState(
            location = previewSharedListLocation,
            shared = SharedFolderState(list = SharedFolderLoadState.Error(message = null)),
        ),
    )
}

@Preview(name = "공유폴더 목록 - 나가기 모드", widthDp = 412, heightDp = 915)
@Composable
private fun SharedListLeavePreview() {
    FileContentPreview(
        FileState(
            location = previewSharedListLocation,
            mode = FolderMode.Leave,
            shared = SharedFolderState(list = SharedFolderLoadState.Content(previewSubFolders)),
        ),
    )
}

@Preview(name = "공유폴더 링크 - 로딩", widthDp = 412, heightDp = 915)
@Composable
private fun SharedDetailLoadingPreview() {
    FileContentPreview(
        FileState(
            location = previewSharedDetailLocation,
            shared = SharedFolderState(detail = SharedFolderLoadState.Loading),
        ),
    )
}

@Preview(name = "공유폴더 링크 - 목록", widthDp = 412, heightDp = 915)
@Composable
private fun SharedDetailPreview() {
    FileContentPreview(
        FileState(
            location = previewSharedDetailLocation,
            shared = SharedFolderState(detail = SharedFolderLoadState.Content(previewLinks)),
        ),
    )
}

@Preview(name = "공유폴더 링크 - 빈 목록", widthDp = 412, heightDp = 915)
@Composable
private fun SharedDetailEmptyPreview() {
    FileContentPreview(
        FileState(
            location = previewSharedDetailLocation,
            shared = SharedFolderState(detail = SharedFolderLoadState.Empty),
        ),
    )
}

@Preview(name = "공유폴더 링크 - 오류", widthDp = 412, heightDp = 915)
@Composable
private fun SharedDetailErrorPreview() {
    FileContentPreview(
        FileState(
            location = previewSharedDetailLocation,
            shared = SharedFolderState(detail = SharedFolderLoadState.Error(message = null)),
        ),
    )
}

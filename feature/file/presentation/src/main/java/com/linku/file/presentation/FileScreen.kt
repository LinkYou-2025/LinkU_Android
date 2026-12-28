package com.linku.file.presentation

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import com.linku.core.domain.model.link.LinkItemInfo
import com.linku.core.presentation.mvi.ObserveAsEvents
import com.linku.file.presentation.navigation.FileInitialLocation
import com.linku.file.presentation.viewmodel.state.FileAction
import com.linku.file.presentation.viewmodel.state.FileEvent
import kotlinx.coroutines.flow.Flow

/**
 * 파일 탭의 화면입니다. [FileViewModel]의 상태와 이벤트를 수집해 [FileContent]에 연결합니다.
 *
 * @param fileViewModel 파일 화면의 상태를 제공하고 입력을 처리하는 ViewModel
 * @param tabReselections 파일 탭이 선택된 상태에서 탭을 다시 누를 때마다 값을 보내는 흐름
 * @param consumeInitialLocation 처음 열 위치를 꺼내는 함수. 정해진 위치가 없으면 `null`을 받음
 * @param onFolderMenuExpandedChange 폴더 메뉴의 펼침 변경 콜백. 화면을 떠날 때도 `false`를 전달함
 * @param onLinkClick 링크 상세 화면으로 이동하는 콜백. 사용자 링크 ID를 전달함
 * @param onSharedLinkClick 공유폴더 링크의 상세 화면으로 이동하는 콜백. 누른 링크를 전달함
 * @param onSearchOpen 검색 화면을 여는 콜백
 */
@Composable
internal fun FileScreen(
    fileViewModel: FileViewModel,
    tabReselections: Flow<Unit>,
    consumeInitialLocation: () -> FileInitialLocation?,
    onFolderMenuExpandedChange: (Boolean) -> Unit,
    onLinkClick: (Long) -> Unit,
    onSharedLinkClick: (LinkItemInfo) -> Unit,
    onSearchOpen: () -> Unit,
) {
    val context = LocalContext.current
    val state by fileViewModel.state.collectAsStateWithLifecycle()
    val links = fileViewModel.links.collectAsLazyPagingItems()

    // 화면에 들어올 때 한 번 상위 폴더와 색상을 조회하고, 초대로 열었으면 그 위치로 이동
    LaunchedEffect(Unit) {
        fileViewModel.onAction(FileAction.OnScreenShown)
        consumeInitialLocation()?.let { location ->
            fileViewModel.onAction(FileAction.OpenInitialLocation(location))
        }
    }

    LaunchedEffect(tabReselections) {
        tabReselections.collect { fileViewModel.onAction(FileAction.OnTabReselect) }
    }

    // 메뉴를 펼친 채 화면을 떠나도 앱의 하단 바에 딤이 남지 않게 함
    val currentOnFolderMenuExpandedChange by rememberUpdatedState(onFolderMenuExpandedChange)
    DisposableEffect(state.isFolderMenuExpanded) {
        currentOnFolderMenuExpandedChange(state.isFolderMenuExpanded)
        onDispose { currentOnFolderMenuExpandedChange(false) }
    }

    // 위치가 바뀌거나 다른 화면에서 돌아올 때마다 그 위치의 데이터 조회
    LaunchedEffect(state.location) {
        fileViewModel.onAction(FileAction.OnLocationShown)
    }

    ObserveAsEvents(fileViewModel.events) { event ->
        Toast.makeText(context, event.messageRes, Toast.LENGTH_SHORT).show()
    }

    FileContent(
        state = state,
        links = links,
        onAction = fileViewModel::onAction,
        onLinkClick = onLinkClick,
        onSharedLinkClick = onSharedLinkClick,
        onSearchOpen = onSearchOpen,
    )
}

/** 이벤트를 토스트로 알릴 때 쓰는 문구입니다. */
@get:StringRes
private val FileEvent.messageRes: Int
    get() = when (this) {
        FileEvent.RequestFailed -> R.string.file_request_failed
        FileEvent.LeaveFailed -> R.string.shared_folder_leave_failed
        FileEvent.LeaveRefreshFailed -> R.string.shared_folder_leave_refresh_failed
    }

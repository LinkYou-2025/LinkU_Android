package com.linku.file.presentation

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.collectAsLazyPagingItems
import com.linku.core.presentation.mvi.ObserveAsEvents
import com.linku.file.presentation.ui.bottom.sheet.ShareBottomSheet
import com.linku.file.presentation.viewmodel.state.FileAction
import com.linku.file.presentation.viewmodel.state.FileEvent

/**
 * 파일 탭의 화면입니다. [FileViewModel]의 상태와 이벤트를 수집해 [FileContent]에 연결합니다.
 *
 * @param fileViewModel 파일 화면의 상태를 제공하고 입력을 처리하는 ViewModel
 * @param onLinkClick 링크 상세 화면으로 이동하는 콜백. 사용자 링크 ID를 전달함
 * @param onSharedLinkClick 공유폴더 링크의 상세 화면으로 이동하는 콜백. 누른 링크는 이동하기 전에
 * [fileViewModel]의 상태에 저장됨
 * @param onSearchOpen 검색 화면을 여는 콜백
 */
@Composable
fun FileScreen(
    fileViewModel: FileViewModel,
    onLinkClick: (Long) -> Unit,
    onSharedLinkClick: () -> Unit,
    onSearchOpen: () -> Unit,
) {
    val context = LocalContext.current
    val state by fileViewModel.state.collectAsStateWithLifecycle()
    val links = fileViewModel.links.collectAsLazyPagingItems()

    // 화면에 들어올 때 한 번 상위 폴더, 닉네임, 색상 조회
    LaunchedEffect(Unit) {
        fileViewModel.onAction(FileAction.OnScreenShown)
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

    // 폴더 공유 시트
    ShareBottomSheet(
        modifier = Modifier.fillMaxWidth(),
        visible = state.shareSheet != null,
        sessionId = state.shareSheet?.sessionId ?: 0L,
        folderTree = state.personal.folderTree,
        onLoadFolderTree = fileViewModel::getFolderTree,
        onDismissRequest = { fileViewModel.onAction(FileAction.OnShareSheetDismiss) },
        onLinkGenerate = fileViewModel::createInvitationLink,
    )
}

/** 이벤트를 토스트로 알릴 때 쓰는 문구입니다. */
@get:StringRes
private val FileEvent.messageRes: Int
    get() = when (this) {
        FileEvent.LeaveFailed -> R.string.shared_folder_leave_failed
        FileEvent.LeaveRefreshFailed -> R.string.shared_folder_leave_refresh_failed
    }

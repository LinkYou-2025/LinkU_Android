package com.linku.file.presentation.viewmodel.state

import com.linku.file.presentation.viewmodel.folder.state.FileNavigationState

/**
 * 뒤로 가기로 닫거나 되돌릴 것이 남아 있는지 여부입니다.
 *
 * `false`면 상위 폴더 목록이나 공유폴더 그룹에 있고 열린 것도 없으므로 뒤로 가기를 앱에 맡깁니다.
 */
internal val FileState.canHandleBack: Boolean
    get() = shared.leaveTarget != null ||
        shareSheet != null ||
        overlay.topMenuExpanded ||
        overlay.bottomMenuExpanded ||
        mode != FolderMode.None ||
        location.parentLocation() != null

/**
 * 뒤로 가기 한 번으로 바뀔 상태를 만듭니다.
 *
 * 나가기 확인창, 공유 시트, 상단 메뉴, 모드, 폴더 위치의 순서로 가장 앞의 것 하나만 처리합니다.
 * 나가기 요청이 진행 중이면 확인창을 닫지 않습니다.
 */
internal fun FileState.goBack(): FileState = when {
    shared.leaveTarget != null -> if (shared.isLeaving) this else closeLeaveDialog()
    shareSheet != null -> copy(shareSheet = null)
    overlay.topMenuExpanded -> copy(overlay = overlay.copy(topMenuExpanded = false))
    overlay.bottomMenuExpanded -> copy(overlay = overlay.copy(bottomMenuExpanded = false))
    mode != FolderMode.None -> copy(mode = FolderMode.None)
    else -> location.parentLocation()?.let(::moveTo) ?: this
}

/**
 * 폴더 위치를 옮깁니다. 상단 메뉴와 나가기 확인창을 닫고, 옮긴 위치에서 쓸 수 없는 모드를 끝냅니다.
 *
 * @param newLocation 새로 보여 줄 위치
 */
internal fun FileState.moveTo(newLocation: FileNavigationState): FileState = copy(
    location = newLocation,
    shared = shared.copy(leaveTarget = null),
    overlay = overlay.copy(topMenuExpanded = false, bottomMenuExpanded = false),
).endUnavailableMode()

/** 현재 위치에서 쓸 수 없는 모드를 끝냅니다. */
internal fun FileState.endUnavailableMode(): FileState =
    if (mode.isAvailableAt(location)) this else copy(mode = FolderMode.None)

/** 나가기 확인창을 닫습니다. */
internal fun FileState.closeLeaveDialog(): FileState =
    copy(shared = shared.copy(leaveTarget = null))

/**
 * 상위 폴더 목록으로 돌아가고 열려 있던 메뉴와 시트를 모두 닫습니다. 불러온 데이터는 유지합니다.
 */
internal fun FileState.returnToPersonalTop(): FileState = copy(
    shared = shared.copy(selectedLink = null),
    overlay = FileOverlayState(),
    shareSheet = null,
).moveTo(FileNavigationState.PersonalTop)

/** 한 단계 위의 위치를 반환합니다. 가장 위의 위치면 `null`을 반환합니다. */
private fun FileNavigationState.parentLocation(): FileNavigationState? = when (this) {
    FileNavigationState.PersonalTop,
    FileNavigationState.SharedFolderGroups,
    -> null

    is FileNavigationState.PersonalBottom -> FileNavigationState.PersonalTop
    is FileNavigationState.PersonalLinks -> FileNavigationState.PersonalBottom(parentFolder)
    is FileNavigationState.SharedFolderList -> FileNavigationState.SharedFolderGroups
    is FileNavigationState.SharedFolderDetail -> FileNavigationState.SharedFolderList(scope)
}

/** 모드를 [location]에서 유지할 수 있는지 확인합니다. */
private fun FolderMode.isAvailableAt(location: FileNavigationState): Boolean = when (this) {
    FolderMode.None -> true
    FolderMode.Edit -> location == FileNavigationState.PersonalTop ||
        location is FileNavigationState.PersonalBottom
    FolderMode.Delete -> location is FileNavigationState.PersonalBottom
    FolderMode.Leave -> location is FileNavigationState.SharedFolderList
}
